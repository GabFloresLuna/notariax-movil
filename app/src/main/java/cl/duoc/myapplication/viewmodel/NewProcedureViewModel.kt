package cl.duoc.myapplication.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.myapplication.data.archivos.ArchivosRepository
import cl.duoc.myapplication.data.repository.ProcedureRepository
import cl.duoc.myapplication.domain.AsistenteTramite
import cl.duoc.myapplication.domain.DocumentoFormato
import cl.duoc.myapplication.domain.Formato
import cl.duoc.myapplication.domain.OrigenTramite
import cl.duoc.myapplication.domain.PasoAsistente
import cl.duoc.myapplication.domain.ValidadorArchivos
import cl.duoc.myapplication.model.Documento
import cl.duoc.myapplication.model.ProcedureUiState
import cl.duoc.myapplication.model.TipoFirma
import cl.duoc.myapplication.model.TipoPersona
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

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
    private val archivos: ArchivosRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProcedureUiState())
    val uiState: StateFlow<ProcedureUiState> = _uiState.asStateFlow()

    private val _eventos = Channel<NuevoTramiteEvento>(Channel.BUFFERED)
    val eventos = _eventos.receiveAsFlow()

    init {
        cargarFormatos()
    }

    // --- Paso 1: origen y catálogo ---

    fun cargarFormatos() {
        _uiState.update { it.copy(cargandoFormatos = true, errorFormatos = null) }
        viewModelScope.launch {
            val resultado = repository.getFormatos()
            _uiState.update {
                it.copy(
                    cargandoFormatos = false,
                    formatos = resultado.getOrDefault(it.formatos),
                    errorFormatos = resultado.exceptionOrNull()?.message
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
                direccionError = null, representanteError = null
            )
        }
    }

    fun onRutChange(rut: String) = _uiState.update { it.copy(rut = rut, rutError = null) }

    fun onNombreChange(nombre: String) = _uiState.update { it.copy(nombre = nombre, nombreError = null) }

    fun onApellidoChange(apellido: String) = _uiState.update { it.copy(apellido = apellido, apellidoError = null) }

    fun onRazonSocialChange(razonSocial: String) = _uiState.update { it.copy(razonSocial = razonSocial, razonSocialError = null) }

    fun onDireccionChange(direccion: String) = _uiState.update { it.copy(direccion = direccion, direccionError = null) }

    fun onRepresentanteChange(representante: String) =
        _uiState.update { it.copy(representante = representante, representanteError = null) }

    fun onCampoFormatoChange(clave: String, valor: String) {
        _uiState.update { it.copy(datosFormato = it.datosFormato + (clave to valor), erroresFormato = it.erroresFormato - clave) }
    }

    // --- Paso 3: documentos ---

    /** Archivos elegidos con el selector del sistema: se describen (nombre, tipo, peso) y se validan. */
    fun onArchivosElegidos(uris: List<String>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            agregarValidados(uris.map { archivos.describir(it) })
        }
    }

    /** Foto recién tomada con la cámara: se comprime antes de validarla. */
    fun onFotoTomada(uri: String) {
        viewModelScope.launch {
            val foto = archivos.describir(uri, nombrePorDefecto = "Foto del trámite.jpg")
            agregarValidados(listOf(archivos.comprimirFoto(foto)))
        }
    }

    // Agrega los que cumplen las reglas (tipo, peso, cantidad) y explica por qué se dejó fuera el resto
    private fun agregarValidados(nuevos: List<Documento>) {
        val actuales = _uiState.value.documentos
        val errores = mutableListOf<String>()
        val aceptados = mutableListOf<Documento>()
        nuevos.filter { nuevo -> actuales.none { it.uri == nuevo.uri } }.forEach { documento ->
            val error = ValidadorArchivos.validar(documento.nombre, documento.mimeType, documento.tamanoBytes)
                ?: ValidadorArchivos.validarCantidad(actuales.size + aceptados.size, 1, AsistenteTramite.maximoAdjuntos(_uiState.value))
            if (error == null) aceptados += documento else if (error !in errores) errores += error
        }

        _uiState.update {
            it.copy(documentos = actuales + aceptados, documentosError = errores.joinToString("\n").ifEmpty { null })
        }
    }

    fun onDocumentoQuitado(documento: Documento) {
        _uiState.update { it.copy(documentos = it.documentos - documento, documentosError = null) }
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
    }

    // --- Paso 4: tipo de firma ---

    /** Solo acepta tipos permitidos por el formato elegido (la UI además los deshabilita). */
    fun onTipoFirmaChange(firma: TipoFirma) {
        val permitidos = _uiState.value.formato?.tiposFirmaPermitidos
        if (permitidos != null && firma !in permitidos) return
        _uiState.update { it.copy(tipoFirma = firma) }
    }

    // --- Paso 5: resumen ---

    fun onDeclaracionChange(aceptada: Boolean) =
        _uiState.update { it.copy(declaracionAceptada = aceptada, declaracionError = null) }

    /** Desde el resumen: vuelve a una sección para editarla. */
    fun irAPaso(paso: PasoAsistente) {
        if (paso.ordinal >= _uiState.value.paso.ordinal) return // solo hacia atrás: los siguientes aún no se validan
        _uiState.update { it.copy(paso = paso, intentoAvanzar = false) }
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
            _uiState.value = estado.copy(paso = siguiente, intentoAvanzar = false)
        }
    }

    /** Atrás dentro del asistente. Devuelve false en el primer paso (entonces se sale del asistente). */
    fun onAtras(): Boolean {
        val anterior = _uiState.value.paso.anterior ?: return false
        _uiState.update { it.copy(paso = anterior, intentoAvanzar = false) }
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

    fun onFirmaCompletada(mecanismoFirma: String) {
        val estado = _uiState.value
        val esEmpresa = estado.tipoPersona == TipoPersona.EMPRESA
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            val nombreCompleto = if (esEmpresa) estado.razonSocial else "${estado.nombre} ${estado.apellido}"
            val formato = estado.formato.takeIf { estado.origen == OrigenTramite.FORMATO }

            // Con formato, NotariaX arma el PDF con los datos del paso 2 y lo deja como primer documento
            val documentos = if (formato == null) {
                estado.documentos
            } else {
                val generado = DocumentoFormato.armar(estado)?.let { contenido ->
                    runCatching { archivos.generarDocumentoFormato(contenido) }.getOrNull()
                }
                if (generado == null) {
                    _uiState.update { it.copy(isLoading = false, errorMessage = "No se pudo generar el documento del formato. Intenta de nuevo.") }
                    return@launch
                }
                listOf(generado) + estado.documentos
            }

            val result = repository.createProcedure(
                rut = estado.rut,
                nombreCompleto = nombreCompleto.trim(),
                tipoPersona = estado.tipoPersona,
                tipoFirma = estado.tipoFirma,
                direccion = estado.direccion,
                representante = estado.representante,
                documentos = documentos,
                mecanismoFirma = mecanismoFirma,
                formatoId = formato?.id,
                // Solo los campos del formato, sin espacios sobrantes ni campos opcionales vacíos
                datosFormato = formato?.campos.orEmpty()
                    .mapNotNull { campo -> estado.datosFormato[campo.clave]?.trim()?.takeIf { it.isNotEmpty() }?.let { campo.clave to it } }
                    .toMap()
            )

            _uiState.update {
                if (result.isSuccess) {
                    it.copy(isLoading = false, isSuccess = true)
                } else {
                    it.copy(isLoading = false, errorMessage = result.exceptionOrNull()?.message ?: "Error al crear el trámite")
                }
            }
        }
    }

    /** Tras el mensaje de éxito: el asistente queda limpio (conserva el catálogo ya cargado). */
    fun onTramiteConfirmado() {
        _uiState.update { ProcedureUiState(formatos = it.formatos) }
    }
}
