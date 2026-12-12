package cl.duoc.myapplication.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.myapplication.data.archivos.ArchivosRepository
import cl.duoc.myapplication.data.borrador.BorradorLocal
import cl.duoc.myapplication.data.repository.NoEncontradoException
import cl.duoc.myapplication.data.repository.ProcedureRepository
import cl.duoc.myapplication.data.repository.mensajeParaUsuario
import cl.duoc.myapplication.domain.AsistenteTramite
import cl.duoc.myapplication.domain.BorradorAsistente
import cl.duoc.myapplication.domain.DatosDeLaCuenta
import cl.duoc.myapplication.domain.DocumentoFormato
import cl.duoc.myapplication.domain.FirmaDibujada
import cl.duoc.myapplication.domain.Formato
import cl.duoc.myapplication.domain.MultiFirma
import cl.duoc.myapplication.domain.OrigenTramite
import cl.duoc.myapplication.domain.PasoAsistente
import cl.duoc.myapplication.domain.UbicacionFirma
import cl.duoc.myapplication.domain.ValidadorArchivos
import cl.duoc.myapplication.model.DatosTramite
import cl.duoc.myapplication.model.Documento
import cl.duoc.myapplication.model.EstadoGuardado
import cl.duoc.myapplication.model.MecanismoFirma
import cl.duoc.myapplication.model.PerfilUsuario
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.model.ProcedureUiState
import cl.duoc.myapplication.model.TipoFirma
import cl.duoc.myapplication.model.TipoPersona
import cl.duoc.myapplication.model.VistaPreviaFirma
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

sealed interface NuevoTramiteEvento {
    /** El resumen está confirmado: hay que pasar a la pantalla de firma. */
    data class IrAFirmar(val tipoFirma: TipoFirma) : NuevoTramiteEvento
}

/**
 * Asistente "Nuevo trámite" en 5 pasos (F3-T3): origen → antecedentes → documentos →
 * tipo de firma → resumen. Cada paso se valida antes de avanzar y volver atrás no borra nada.
 * Lo comparten el asistente y las pantallas de firma (ViewModel del sub-grafo NuevoTramiteGraph).
 */
class NewProcedureViewModel(
    private val repository: ProcedureRepository,
    private val archivos: ArchivosRepository,
    private val borradorLocal: BorradorLocal,
    private val ahora: () -> Long = System::currentTimeMillis,
    // F9-T3: datos de la cuenta con sesión abierta, para completar al solicitante
    private val perfilCuenta: suspend () -> PerfilUsuario? = { null }
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProcedureUiState())
    val uiState: StateFlow<ProcedureUiState> = _uiState.asStateFlow()

    private val _eventos = Channel<NuevoTramiteEvento>(Channel.BUFFERED)
    val eventos = _eventos.receiveAsFlow()

    // Un solo guardado en el servidor a la vez: así no se crean dos borradores del mismo trámite
    private val candadoServidor = Mutex()

    // Cambia al descartar o terminar el trámite: un guardado que responda tarde ya no aplica
    private var generacion = 0

    private var cuenta: PerfilUsuario? = null

    init {
        cargarFormatos()
        recuperarBorradorLocal()
        viewModelScope.launch { cuenta = runCatching { perfilCuenta() }.getOrNull() }
    }

    // --- Borrador (F3-T5) ---

    // Si la app se cerró con un trámite a medias, se retoma donde quedó
    private fun recuperarBorradorLocal() {
        viewModelScope.launch {
            val borrador = borradorLocal.leer() ?: return@launch
            if (hayDatosIngresados()) return@launch
            _uiState.update { borrador.aplicarA(it).copy(guardado = guardadoDe(borrador)) }
        }
    }

    /**
     * Abre un borrador del servidor ("Mis trámites" › Borradores), quizá creado en otro dispositivo.
     * Si este teléfono tiene una copia del mismo borrador, se usa esa (guarda el paso y los documentos).
     */
    fun abrirBorrador(id: String) {
        if (_uiState.value.idBorrador == id) return
        _uiState.update { it.copy(cargandoBorrador = true, errorBorrador = null) }
        viewModelScope.launch {
            val local = borradorLocal.leer()
            if (local?.idServidor == id) {
                _uiState.update { local.aplicarA(it).copy(cargandoBorrador = false, guardado = EstadoGuardado.EN_SERVIDOR) }
                return@launch
            }
            val formatos = _uiState.value.formatos.ifEmpty { repository.getFormatos().getOrDefault(emptyList()) }
            repository.getProcedure(id)
                .onSuccess { tramite ->
                    if (tramite.estado != ProcedureStatus.BORRADOR) {
                        _uiState.update { it.copy(cargandoBorrador = false, errorBorrador = "Este trámite ya no es un borrador") }
                        return@onSuccess
                    }
                    val borrador = BorradorAsistente.desdeServidor(tramite, formatos, ahora())
                    _uiState.update {
                        borrador.aplicarA(it).copy(formatos = formatos, cargandoBorrador = false, guardado = EstadoGuardado.EN_SERVIDOR)
                    }
                    borradorLocal.guardar(borrador)
                }
                .onFailure { error ->
                    _uiState.update { it.copy(cargandoBorrador = false, errorBorrador = mensajeParaUsuario(error, "No se pudo abrir el borrador")) }
                }
        }
    }

    /** La app pasa a segundo plano (puede cerrarse): se guarda lo escrito aunque no se haya avanzado. */
    fun onPausa() = guardarAvance()

    /** "Empezar de nuevo": borra el borrador del teléfono y del servidor y deja el asistente limpio. */
    fun onDescartarBorrador() {
        val id = _uiState.value.idBorrador
        generacion++
        _uiState.update { ProcedureUiState(formatos = it.formatos) }
        viewModelScope.launch {
            borradorLocal.borrar()
            if (id != null) candadoServidor.withLock { repository.eliminarBorrador(id) }
        }
    }

    /**
     * Guarda el avance: siempre en el teléfono y, desde que los antecedentes están completos (el
     * servidor los exige), también en el servidor, para poder seguir desde otro dispositivo.
     */
    private fun guardarAvance() {
        if (_uiState.value.isSuccess || !hayDatosIngresados()) return
        val miGeneracion = generacion
        viewModelScope.launch {
            borradorLocal.guardar(BorradorAsistente.desde(_uiState.value, ahora()))
            if (_uiState.value.guardado == EstadoGuardado.SIN_GUARDAR) {
                _uiState.update { it.copy(guardado = EstadoGuardado.EN_TELEFONO) }
            }
            if (_uiState.value.paso.ordinal > PasoAsistente.ANTECEDENTES.ordinal) sincronizarConServidor(miGeneracion)
        }
    }

    private suspend fun sincronizarConServidor(miGeneracion: Int) = candadoServidor.withLock {
        val estado = _uiState.value
        if (miGeneracion != generacion || estado.isSuccess || AsistenteTramite.erroresSolicitante(estado).isNotEmpty()) {
            return@withLock
        }
        _uiState.update { it.copy(guardado = EstadoGuardado.GUARDANDO) }
        val resultado = repository.guardarBorrador(estado.idBorrador, BorradorAsistente.datosDe(estado))

        if (miGeneracion != generacion) {
            // Se descartó o se envió mientras tanto: no se deja un borrador nuevo huérfano
            resultado.getOrNull()?.takeIf { estado.idBorrador == null }?.let { repository.eliminarBorrador(it.id) }
            return@withLock
        }
        resultado
            .onSuccess { tramite ->
                _uiState.update { it.copy(idBorrador = tramite.id, guardado = EstadoGuardado.EN_SERVIDOR) }
                borradorLocal.guardar(BorradorAsistente.desde(_uiState.value, ahora()))
            }
            .onFailure { error ->
                // Sin red se queda en el teléfono; si el borrador ya no existe, el próximo guardado lo crea de nuevo
                val perdido = error is NoEncontradoException
                _uiState.update {
                    it.copy(guardado = EstadoGuardado.EN_TELEFONO, idBorrador = if (perdido) null else it.idBorrador)
                }
            }
    }

    private fun guardadoDe(borrador: BorradorAsistente) =
        if (borrador.idServidor != null) EstadoGuardado.EN_SERVIDOR else EstadoGuardado.EN_TELEFONO

    // --- Paso 1: origen y catálogo ---

    fun cargarFormatos() {
        _uiState.update { it.copy(cargandoFormatos = true, errorFormatos = null) }
        viewModelScope.launch {
            val resultado = repository.getFormatos()
            _uiState.update {
                it.copy(
                    cargandoFormatos = false,
                    formatos = resultado.getOrDefault(it.formatos),
                    errorFormatos = resultado.exceptionOrNull()?.let { mensajeParaUsuario(it, "No se pudo cargar el catálogo") }
                )
            }
        }
    }

    fun onOrigenElegido(origen: OrigenTramite) {
        _uiState.update {
            if (origen == OrigenTramite.PROPIO) {
                it.copy(origen = origen, formato = null, datosFormato = emptyMap(), erroresFormato = emptyMap(), intentoAvanzar = false)
            } else {
                it.copy(origen = origen, intentoAvanzar = false)
            }
        }
    }

    fun onBusquedaFormato(texto: String) = _uiState.update { it.copy(busquedaFormato = texto) }

    fun onCategoriaFormato(categoria: String?) = _uiState.update { it.copy(categoriaFormato = categoria) }

    /** Elegir otro formato reinicia sus campos; si la firma elegida no está permitida, se cambia a la primera que sí. */
    fun onFormatoElegido(formato: Formato) {
        _uiState.update { estado ->
            val mismo = estado.formato?.id == formato.id
            val firma = if (estado.tipoFirma in formato.tiposFirmaPermitidos) {
                estado.tipoFirma
            } else {
                TipoFirma.entries.first { it in formato.tiposFirmaPermitidos }
            }
            estado.copy(
                origen = OrigenTramite.FORMATO,
                formato = formato,
                datosFormato = if (mismo) estado.datosFormato else emptyMap(),
                erroresFormato = if (mismo) estado.erroresFormato else emptyMap(),
                tipoFirma = firma,
                intentoAvanzar = false
            )
        }
    }

    // --- Paso 2: antecedentes ---

    /** Cambia entre persona y empresa: borra solo los datos del otro tipo, no el resto del asistente. */
    fun onTipoPersonaChange(tipo: String) {
        if (tipo == _uiState.value.tipoPersona) return
        _uiState.update {
            it.copy(
                tipoPersona = tipo, rut = "", nombre = "", apellido = "", razonSocial = "", direccion = "", representante = "",
                rutError = null, nombreError = null, apellidoError = null, razonSocialError = null,
                direccionError = null, representanteError = null,
                firmantes = emptyList(), nombreFirmante = "", correoFirmante = "",
                nombreFirmanteError = null, correoFirmanteError = null, solicitanteDeLaCuenta = null
            ).let { limpio -> DatosDeLaCuenta.aplicar(limpio, cuenta, cambiarTipo = false) }
        }
    }

    fun onRutChange(rut: String) = _uiState.update { it.copy(rut = rut, rutError = null) }

    fun onNombreChange(nombre: String) = _uiState.update { it.copy(nombre = nombre, nombreError = null) }

    fun onApellidoChange(apellido: String) = _uiState.update { it.copy(apellido = apellido, apellidoError = null) }

    fun onRazonSocialChange(razonSocial: String) = _uiState.update { it.copy(razonSocial = razonSocial, razonSocialError = null) }

    fun onDireccionChange(direccion: String) = _uiState.update { it.copy(direccion = direccion, direccionError = null) }

    fun onRepresentanteChange(representante: String) =
        _uiState.update { it.copy(representante = representante, representanteError = null) }

    // --- F6-T4: otros firmantes (solo empresas) ---

    fun onNombreFirmanteChange(nombre: String) = _uiState.update { it.copy(nombreFirmante = nombre, nombreFirmanteError = null) }

    fun onCorreoFirmanteChange(correo: String) = _uiState.update { it.copy(correoFirmante = correo, correoFirmanteError = null) }

    fun onAgregarFirmante() {
        val estado = _uiState.value
        val (errorNombre, errorCorreo) = MultiFirma.validarNuevo(estado.nombreFirmante, estado.correoFirmante, estado.firmantes)
        if (errorNombre != null || errorCorreo != null) {
            _uiState.update { it.copy(nombreFirmanteError = errorNombre, correoFirmanteError = errorCorreo) }
            return
        }
        _uiState.update {
            it.copy(
                firmantes = it.firmantes + MultiFirma.nuevo(it.nombreFirmante, it.correoFirmante),
                nombreFirmante = "", correoFirmante = "", nombreFirmanteError = null, correoFirmanteError = null
            )
        }
    }

    fun onQuitarFirmante(correo: String) = _uiState.update { estado ->
        estado.copy(
            firmantes = estado.firmantes.filterNot {
                it.correo == correo
            }
        )
    }

    fun onCampoFormatoChange(clave: String, valor: String) {
        _uiState.update { it.copy(datosFormato = it.datosFormato + (clave to valor), erroresFormato = it.erroresFormato - clave) }
    }

    // --- Paso 3: documentos ---

    /** Archivos elegidos con el selector del sistema: se describen (nombre, tipo, peso) y se validan. */
    fun onArchivosElegidos(uris: List<String>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            agregarValidados(uris.map { archivos.describir(it) })
            guardarAvance()
        }
    }

    /** Foto recién tomada con la cámara: se comprime antes de validarla. */
    fun onFotoTomada(uri: String) {
        viewModelScope.launch {
            val foto = archivos.describir(uri, nombrePorDefecto = "Foto del trámite.jpg")
            agregarValidados(listOf(archivos.comprimirFoto(foto)))
            guardarAvance()
        }
    }

    // Agrega los que cumplen las reglas (tipo, peso, cantidad) y explica por qué se dejó fuera el resto.
    // Los aceptados se copian dentro de la app: el permiso sobre un archivo elegido no dura si la app se cierra
    private suspend fun agregarValidados(nuevos: List<Documento>) {
        val actuales = _uiState.value.documentos
        val errores = mutableListOf<String>()
        val aceptados = mutableListOf<Documento>()
        nuevos.filter { nuevo -> actuales.none { it.uri == nuevo.uri } }.forEach { documento ->
            val error = ValidadorArchivos.validar(documento.nombre, documento.mimeType, documento.tamanoBytes)
                ?: ValidadorArchivos.validarCantidad(actuales.size + aceptados.size, 1, AsistenteTramite.maximoAdjuntos(_uiState.value))
            if (error == null) aceptados += documento else if (error !in errores) errores += error
        }
        val copiados = aceptados.map { runCatching { archivos.guardarCopiaLocal(it) }.getOrDefault(it) }

        _uiState.update {
            it.copy(documentos = actuales + copiados, documentosError = errores.joinToString("\n").ifEmpty { null })
        }
    }

    fun onDocumentoQuitado(documento: Documento) {
        _uiState.update { it.copy(documentos = it.documentos - documento, documentosError = null) }
        guardarAvance()
    }

    /** Sube o baja un documento en la lista (el primero es el principal). */
    fun onDocumentoMovido(documento: Documento, haciaArriba: Boolean) {
        _uiState.update { estado ->
            val lista = estado.documentos.toMutableList()
            val desde = lista.indexOf(documento)
            val hasta = if (haciaArriba) desde - 1 else desde + 1
            if (desde < 0 || hasta !in lista.indices) return@update estado
            lista.add(hasta, lista.removeAt(desde))
            estado.copy(documentos = lista)
        }
        guardarAvance()
    }

    // --- Paso 4: tipo de firma ---

    /** Solo acepta tipos permitidos por el formato elegido (la UI además los deshabilita). */
    fun onTipoFirmaChange(firma: TipoFirma) {
        val permitidos = _uiState.value.formato?.tiposFirmaPermitidos
        if (permitidos != null && firma !in permitidos) return
        // Cambiar el tipo de firma obliga a validar la identidad de nuevo si vuelve a ser notariada
        _uiState.update { it.copy(tipoFirma = firma, identidadVerificada = it.identidadVerificada && firma == it.tipoFirma) }
    }

    /** F4-T3: la validación de identidad (simulada) terminó bien; ya se puede firmar la notariada. */
    fun onIdentidadVerificada() {
        _uiState.update { it.copy(identidadVerificada = true) }
    }

    // --- Paso 5: resumen ---

    fun onDeclaracionChange(aceptada: Boolean) =
        _uiState.update { it.copy(declaracionAceptada = aceptada, declaracionError = null) }

    /** Desde el resumen: vuelve a una sección para editarla. */
    fun irAPaso(paso: PasoAsistente) {
        if (paso.ordinal >= _uiState.value.paso.ordinal) return // solo hacia atrás: los siguientes aún no se validan
        _uiState.update { it.copy(paso = paso, intentoAvanzar = false) }
        guardarAvance()
    }

    // --- Navegación entre pasos ---

    /**
     * Valida el paso actual. Si falta algo, marca los errores y no avanza; si está completo,
     * pasa al siguiente. En el resumen, en vez de avanzar, pide ir a firmar.
     */
    fun onContinuar() {
        val estado = _uiState.value
        val pendientes = AsistenteTramite.pendientes(estado)
        if (pendientes.isNotEmpty()) {
            _uiState.value = conErroresVisibles(estado)
            return
        }
        val siguiente = estado.paso.siguiente
        if (siguiente == null) {
            _eventos.trySend(NuevoTramiteEvento.IrAFirmar(estado.tipoFirma))
        } else {
            val avanzado = estado.copy(paso = siguiente, intentoAvanzar = false, borradorRecuperado = false)
            // F9-T3: el solicitante parte con los datos de la cuenta (solo si está vacío)
            _uiState.value = if (siguiente == PasoAsistente.ANTECEDENTES) DatosDeLaCuenta.aplicar(avanzado, cuenta) else avanzado
        }
        guardarAvance()
    }

    /** Atrás dentro del asistente. Devuelve false en el primer paso (entonces se sale del asistente). */
    fun onAtras(): Boolean {
        val anterior = _uiState.value.paso.anterior ?: return false
        _uiState.update { it.copy(paso = anterior, intentoAvanzar = false) }
        guardarAvance()
        return true
    }

    /** true si ya se ingresó algo (para confirmar antes de salir y perderlo). */
    fun hayDatosIngresados(): Boolean {
        val e = _uiState.value
        return e.origen != null || e.documentos.isNotEmpty() || e.rut.isNotBlank() || e.datosFormato.isNotEmpty()
    }

    // Copia el estado con el mensaje de error de cada campo que impide avanzar
    private fun conErroresVisibles(estado: ProcedureUiState): ProcedureUiState {
        val conMarca = estado.copy(intentoAvanzar = true)
        return when (estado.paso) {
            PasoAsistente.ANTECEDENTES -> {
                val solicitante = AsistenteTramite.erroresSolicitante(estado)
                val esEmpresa = estado.tipoPersona == TipoPersona.EMPRESA
                conMarca.copy(
                    rutError = solicitante[if (esEmpresa) "RUT de la empresa" else "RUT"],
                    nombreError = solicitante["Nombre"],
                    apellidoError = solicitante["Apellido"],
                    razonSocialError = solicitante["Razón social"],
                    direccionError = solicitante["Dirección"],
                    representanteError = solicitante["Representante legal"],
                    erroresFormato = AsistenteTramite.erroresFormato(estado)
                )
            }
            PasoAsistente.DOCUMENTOS -> {
                val maximo = AsistenteTramite.maximoAdjuntos(estado)
                conMarca.copy(
                    documentosError = when {
                        estado.origen == OrigenTramite.PROPIO && estado.documentos.isEmpty() -> "Adjunta o fotografía al menos un documento"
                        estado.documentos.size > maximo -> "Con un formato puedes adjuntar hasta $maximo documentos de respaldo; quita alguno"
                        else -> estado.documentosError
                    }
                )
            }
            PasoAsistente.RESUMEN -> conMarca.copy(
                declaracionError = if (estado.declaracionAceptada) null else "Debes aceptar la declaración para continuar"
            )
            else -> conMarca
        }
    }

    // --- Firma y creación ---

    /**
     * @param firma F4-T1: firma manuscrita de la firma simple. Se estampa en el PDF del formato y se
     *   adjunta al trámite como PNG (null en los demás mecanismos).
     */
    fun onFirmaCompletada(mecanismoFirma: String, firma: FirmaDibujada? = null) {
        val estado = _uiState.value
        val notariada = estado.tipoFirma == TipoFirma.NOTARIADA
        if (notariada && !estado.identidadVerificada) {
            _uiState.update { it.copy(errorMessage = "Primero valida tu identidad para la firma notariada", vistaPreviaFirma = null) }
            return
        }
        // La notariada se firma a mano tras validar la identidad: así queda registrado en el trámite
        val mecanismo = if (notariada && mecanismoFirma == MecanismoFirma.MANUSCRITA) MecanismoFirma.MANUSCRITA_CON_IDENTIDAD else mecanismoFirma
        _uiState.update { it.copy(isLoading = true, errorMessage = null, vistaPreviaFirma = null) }

        viewModelScope.launch {
            val formato = estado.formato.takeIf { estado.origen == OrigenTramite.FORMATO }

            // Con formato, NotariaX arma el PDF con los datos del paso 2 y lo deja como primer documento
            val conFormato = if (formato == null) {
                estado.documentos
            } else {
                val generado = DocumentoFormato.armar(estado)?.let { contenido ->
                    val conFirma = contenido.copy(firma = firma, ubicacionFirma = estado.ubicacionFirma.takeIf { firma != null })
                    runCatching { archivos.generarDocumentoFormato(conFirma) }.getOrNull()
                }
                if (generado == null) {
                    _uiState.update { it.copy(isLoading = false, errorMessage = "No se pudo generar el documento del formato. Intenta de nuevo.") }
                    return@launch
                }
                listOf(generado) + estado.documentos
            }.let { docs -> if (formato == null && firma != null) conFirmaEstampada(docs, firma, estado.ubicacionFirma) else docs }

            // La firma queda solo dentro del trámite ficticio, como un documento más
            val documentos = if (firma == null) conFormato else {
                val png = runCatching { archivos.guardarFirma(firma) }.getOrNull()
                if (png == null) {
                    _uiState.update { it.copy(isLoading = false, errorMessage = "No se pudo guardar la firma. Intenta de nuevo.") }
                    return@launch
                }
                conFormato + png
            }

            // Solo los campos del formato, sin espacios sobrantes ni campos opcionales vacíos
            val datos = BorradorAsistente.datosDe(estado)
            val result = candadoServidor.withLock {
                val idBorrador = _uiState.value.idBorrador
                // Si ya hay borrador en el servidor se firma ese; si se borró en otro dispositivo, se crea de nuevo
                val enviado = idBorrador?.let { repository.enviarBorrador(it, datos, documentos, mecanismo) }
                if (enviado == null || enviado.exceptionOrNull() is NoEncontradoException) {
                    crear(datos, documentos, mecanismo)
                } else {
                    enviado
                }
            }

            if (result.isSuccess) {
                generacion++
                borradorLocal.borrar()
            }
            _uiState.update {
                if (result.isSuccess) {
                    it.copy(
                        isLoading = false, isSuccess = true, idBorrador = null, guardado = EstadoGuardado.SIN_GUARDAR,
                        tramiteEnviado = result.getOrNull()
                    )
                } else {
                    it.copy(isLoading = false, errorMessage = mensajeParaUsuario(result.exceptionOrNull(), "Error al crear el trámite"))
                }
            }
        }
    }

    /**
     * F4-T1: muestra cómo queda la firma sobre la última página. Con formato se usa el PDF que
     * arma NotariaX; con documentos propios, la última página del primer PDF.
     * F9-T2: la firma aparece donde el usuario la dejó la vez anterior o, si es la primera vez,
     * sobre la línea de firma del formato o abajo a la derecha del documento.
     */
    fun onVistaPreviaFirma(firma: FirmaDibujada) {
        val estado = _uiState.value
        _uiState.update { it.copy(vistaPreviaFirma = VistaPreviaFirma()) }
        viewModelScope.launch {
            val contenido = DocumentoFormato.armar(estado).takeIf { estado.origen == OrigenTramite.FORMATO }
            val primerPdf = if (contenido == null) primerPdf(estado.documentos) else null
            val pagina = when {
                contenido != null -> runCatching { archivos.paginaParaFirmarFormato(contenido, firma.proporcion) }.getOrNull()
                primerPdf != null -> runCatching { archivos.paginaParaFirmar(primerPdf) }.getOrNull()
                else -> null
            }
            val vista = VistaPreviaFirma(
                cargando = false,
                imagenPagina = pagina?.imagen,
                nombreDocumento = contenido?.nombreArchivo ?: primerPdf?.nombre,
                proporcionPagina = pagina?.proporcion ?: 1f,
                proporcionFirma = firma.proporcion,
                sugerida = pagina?.sugerida
            )
            // Si el usuario la cerró mientras se generaba, no se vuelve a abrir
            _uiState.update {
                if (it.vistaPreviaFirma == null) {
                    it
                } else {
                    val ubicacion = pagina?.let { p -> (it.ubicacionFirma ?: p.sugerida).ajustada(p.proporcion, firma.proporcion) }
                    it.copy(vistaPreviaFirma = vista, ubicacionFirma = ubicacion ?: it.ubicacionFirma)
                }
            }
        }
    }

    /** F9-T2: arrastre de la firma en la vista previa ([dx], [dy] en fracciones de la página). */
    fun onMoverFirma(dx: Float, dy: Float) = actualizarUbicacion { u, vista ->
        u.movida(dx, dy, vista.proporcionPagina, vista.proporcionFirma)
    }

    /** F9-T2: nuevo ancho de la firma (fracción del ancho de la página), sin mover su centro. */
    fun onTamanoFirma(ancho: Float) = actualizarUbicacion { u, vista ->
        u.conAncho(ancho, vista.proporcionPagina, vista.proporcionFirma)
    }

    /** F9-T2: vuelve a la ubicación sugerida (sobre la línea o abajo a la derecha). */
    fun onRestablecerUbicacionFirma() = actualizarUbicacion { _, vista ->
        vista.sugerida?.ajustada(vista.proporcionPagina, vista.proporcionFirma)
    }

    private fun actualizarUbicacion(cambio: (UbicacionFirma, VistaPreviaFirma) -> UbicacionFirma?) = _uiState.update {
        val vista = it.vistaPreviaFirma ?: return@update it
        val actual = it.ubicacionFirma ?: vista.sugerida ?: return@update it
        it.copy(ubicacionFirma = cambio(actual, vista) ?: actual)
    }

    private fun primerPdf(documentos: List<Documento>): Documento? =
        documentos.firstOrNull { it.mimeType == "application/pdf" || it.nombre.endsWith(".pdf", true) }

    /**
     * F9-T2: con documentos propios, el primer PDF se reemplaza por su copia "(firmado)" con la
     * firma donde la dejó el usuario. Si no se puede (por ejemplo, la copia pesa más de 2 MB), se
     * envía el original: la firma igual va como imagen en el trámite.
     */
    private suspend fun conFirmaEstampada(documentos: List<Documento>, firma: FirmaDibujada, ubicacion: UbicacionFirma?): List<Documento> {
        val pdf = primerPdf(documentos) ?: return documentos
        val firmado = runCatching { archivos.estamparFirma(pdf, firma, ubicacion ?: UbicacionFirma.SUGERIDA_DOCUMENTO) }.getOrNull()
            ?: return documentos
        return documentos.map { if (it == pdf) firmado else it }
    }

    fun onCerrarVistaPrevia() = _uiState.update { it.copy(vistaPreviaFirma = null) }

    private suspend fun crear(datos: DatosTramite, documentos: List<Documento>, mecanismoFirma: String) =
        repository.createProcedure(
            rut = datos.rut,
            nombreCompleto = datos.nombreCompleto,
            tipoPersona = datos.tipoPersona,
            tipoFirma = datos.tipoFirma,
            direccion = datos.direccion,
            representante = datos.representante,
            documentos = documentos,
            mecanismoFirma = mecanismoFirma,
            formatoId = datos.formatoId,
            datosFormato = datos.datosFormato,
            firmantes = datos.firmantes
        )

    /** Tras el mensaje de éxito: el asistente queda limpio (conserva el catálogo ya cargado). */
    fun onTramiteConfirmado() {
        generacion++
        _uiState.update { ProcedureUiState(formatos = it.formatos) }
    }
}
