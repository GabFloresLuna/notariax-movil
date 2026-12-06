package cl.duoc.myapplication.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.myapplication.data.archivos.ArchivosRepository
import cl.duoc.myapplication.data.repository.ProcedureRepository
import cl.duoc.myapplication.data.repository.mensajeParaUsuario
import cl.duoc.myapplication.domain.CorreccionTramite
import cl.duoc.myapplication.domain.DocumentoFormato
import cl.duoc.myapplication.domain.Formato
import cl.duoc.myapplication.domain.ValidadorArchivos
import cl.duoc.myapplication.domain.ValidadorCampo
import cl.duoc.myapplication.model.DatosTramite
import cl.duoc.myapplication.model.Documento
import cl.duoc.myapplication.model.Observacion
import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.model.ReemplazoDocumento
import cl.duoc.myapplication.model.TipoPersona
import cl.duoc.myapplication.validation.Validators
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Claves de error de los campos del solicitante (los del formato usan la clave del campo). */
object CampoCorreccion {
    const val RUT = "rut"
    const val NOMBRE = "nombre"
    const val DIRECCION = "direccion"
    const val REPRESENTANTE = "representante"
}

data class CorreccionUiState(
    val cargando: Boolean = true,
    val errorCarga: String? = null,
    val tramite: Procedure? = null,
    val formato: Formato? = null,
    /** Solo las observaciones pendientes: son las que el cliente debe atender. */
    val observaciones: List<Observacion> = emptyList(),
    val atendidas: Set<String> = emptySet(),
    val reemplazos: List<ReemplazoDocumento> = emptyList(),
    // Datos editables (empiezan con lo que tiene el trámite)
    val rut: String = "",
    val nombre: String = "",
    val direccion: String = "",
    val representante: String = "",
    val datosFormato: Map<String, String> = emptyMap(),
    val errores: Map<String, String> = emptyMap(),
    val errorDocumento: String? = null,
    val enviando: Boolean = false,
    val errorEnvio: String? = null
) {
    val esEmpresa: Boolean get() = tramite?.tipoPersona == TipoPersona.EMPRESA
    val sinAtender: Int get() = observaciones.count { it.id !in atendidas }
    val faltantes: String? get() = CorreccionTramite.textoFaltantes(sinAtender)
    val puedeReenviar: Boolean get() = tramite != null && sinAtender == 0 && !enviando

    fun reemplazoDe(documento: Documento): ReemplazoDocumento? = reemplazos.firstOrNull { it.anterior == documento }
}

sealed interface CorreccionEvento {
    data object Reenviado : CorreccionEvento
}

/**
 * Corrección de un trámite OBSERVADO (F3-T6): el cliente reemplaza documentos o edita datos,
 * marca cada observación como atendida y reenvía. No se puede reenviar con observaciones sin atender.
 */
class CorreccionTramiteViewModel(
    private val repository: ProcedureRepository,
    private val archivos: ArchivosRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CorreccionUiState())
    val uiState: StateFlow<CorreccionUiState> = _uiState.asStateFlow()

    private val _eventos = Channel<CorreccionEvento>(Channel.BUFFERED)
    val eventos = _eventos.receiveAsFlow()

    private var idCargado: String? = null

    fun cargar(id: String) {
        if (id == idCargado) return
        idCargado = id
        recargar()
    }

    fun recargar() {
        val id = idCargado ?: return
        _uiState.update { it.copy(cargando = true, errorCarga = null) }
        viewModelScope.launch {
            val observaciones = async { repository.getObservaciones(id) }
            val formatos = async { repository.getFormatos() }
            val tramite = repository.getProcedure(id)
            val tramiteCargado = tramite.getOrNull()
            val observacionesCargadas = observaciones.await()

            val error = when {
                tramiteCargado == null -> mensajeParaUsuario(tramite.exceptionOrNull(), "No se pudo cargar el trámite")
                tramiteCargado.estado != ProcedureStatus.OBSERVADO -> "Este trámite ya no tiene observaciones por corregir"
                observacionesCargadas.isFailure ->
                    mensajeParaUsuario(observacionesCargadas.exceptionOrNull(), "No se pudieron cargar las observaciones")
                else -> null
            }
            if (error != null || tramiteCargado == null) {
                _uiState.update { it.copy(cargando = false, errorCarga = error) }
                return@launch
            }
            // Sin catálogo se corrige igual: solo no se muestran los campos del formato
            val formato = formatos.await().getOrNull()?.firstOrNull { it.id == tramiteCargado.formatoId }
            _uiState.update {
                CorreccionUiState(
                    cargando = false,
                    tramite = tramiteCargado,
                    formato = formato,
                    observaciones = observacionesCargadas.getOrThrow().filter { o -> !o.resuelta },
                    rut = tramiteCargado.rut,
                    nombre = tramiteCargado.nombreCompleto,
                    direccion = tramiteCargado.direccion,
                    representante = tramiteCargado.representante,
                    datosFormato = tramiteCargado.datosFormato
                )
            }
        }
    }

    fun onAtendida(observacion: Observacion, atendida: Boolean) {
        _uiState.update {
            it.copy(
                atendidas = if (atendida) it.atendidas + observacion.id else it.atendidas - observacion.id,
                errorEnvio = null
            )
        }
    }

    /** El cliente eligió el archivo que reemplaza a [anterior]: se valida y se guarda una copia local. */
    fun onReemplazoElegido(anterior: Documento, uri: String) {
        viewModelScope.launch {
            val nuevo = archivos.describir(uri, nombrePorDefecto = anterior.nombre)
            val error = ValidadorArchivos.validar(nuevo.nombre, nuevo.mimeType, nuevo.tamanoBytes)
            if (error != null) {
                _uiState.update { it.copy(errorDocumento = error) }
                return@launch
            }
            val copia = runCatching { archivos.guardarCopiaLocal(nuevo) }.getOrDefault(nuevo)
            _uiState.update { estado ->
                // Las observaciones sobre ese documento quedan atendidas (el cliente puede desmarcarlas)
                val sobreElDocumento = estado.observaciones.filter { it.documentoNombre == anterior.nombre }.map { it.id }
                estado.copy(
                    reemplazos = estado.reemplazos.filter { it.anterior != anterior } + ReemplazoDocumento(anterior, copia),
                    atendidas = estado.atendidas + sobreElDocumento,
                    errorDocumento = null,
                    errorEnvio = null
                )
            }
        }
    }

    fun onDeshacerReemplazo(anterior: Documento) {
        _uiState.update { it.copy(reemplazos = it.reemplazos.filter { r -> r.anterior != anterior }) }
    }

    fun onRutChange(valor: String) = editar(CampoCorreccion.RUT) { it.copy(rut = valor) }
    fun onNombreChange(valor: String) = editar(CampoCorreccion.NOMBRE) { it.copy(nombre = valor) }
    fun onDireccionChange(valor: String) = editar(CampoCorreccion.DIRECCION) { it.copy(direccion = valor) }
    fun onRepresentanteChange(valor: String) = editar(CampoCorreccion.REPRESENTANTE) { it.copy(representante = valor) }
    fun onCampoFormatoChange(clave: String, valor: String) = editar(clave) { it.copy(datosFormato = it.datosFormato + (clave to valor)) }

    private fun editar(clave: String, cambio: (CorreccionUiState) -> CorreccionUiState) {
        _uiState.update { cambio(it).copy(errores = it.errores - clave, errorEnvio = null) }
    }

    fun onReenviar() {
        val estado = _uiState.value
        val tramite = estado.tramite ?: return
        if (estado.enviando) return
        estado.faltantes?.let { faltan ->
            _uiState.update { it.copy(errorEnvio = "$faltan antes de reenviar") }
            return
        }

        val datos = datosDe(estado, tramite)
        val cambios = CorreccionTramite.camposCambiados(tramite, datos, estado.formato)
        val errores = erroresDe(estado, cambios)
        if (errores.isNotEmpty()) {
            _uiState.update { it.copy(errores = errores, errorEnvio = "Revisa los datos marcados en rojo") }
            return
        }

        _uiState.update { it.copy(enviando = true, errorEnvio = null) }
        viewModelScope.launch {
            val intento = if (cambios.isEmpty()) null else documentoRearmado(estado, tramite, datos)
            val rearmado = intento?.getOrElse {
                _uiState.update { it.copy(enviando = false, errorEnvio = ERROR_REARMAR) }
                return@launch
            }
            val resumen = CorreccionTramite.resumen(cambios, estado.reemplazos, estado.observaciones.size, rearmado)
            val resultado = repository.reenviarCorregido(
                tramite.id, datos.takeIf { cambios.isNotEmpty() }, estado.reemplazos + listOfNotNull(rearmado), resumen
            )
            _uiState.update {
                val error = resultado.exceptionOrNull()?.let { e -> mensajeParaUsuario(e, "No se pudo reenviar") }
                it.copy(enviando = false, errorEnvio = error)
            }
            if (resultado.isSuccess) _eventos.send(CorreccionEvento.Reenviado)
        }
    }

    /**
     * Si el trámite se armó desde un formato y el cliente editó datos, NotariaX vuelve a armar ese
     * documento con los datos nuevos (versión siguiente). null si no corresponde: sin formato, o el
     * cliente ya reemplazó ese documento a mano.
     */
    private suspend fun documentoRearmado(estado: CorreccionUiState, tramite: Procedure, datos: DatosTramite): Result<ReemplazoDocumento>? {
        val formato = estado.formato ?: return null
        val anterior = DocumentoFormato.documentoDelFormato(tramite.documentos, formato) ?: return null
        if (estado.reemplazoDe(anterior) != null) return null
        val contenido = DocumentoFormato.armarCorregido(tramite, datos, formato) ?: return null
        return runCatching { ReemplazoDocumento(anterior, archivos.generarDocumentoFormato(contenido)) }
    }

    private fun datosDe(estado: CorreccionUiState, tramite: Procedure) = DatosTramite(
        rut = estado.rut.trim(),
        nombreCompleto = estado.nombre.trim(),
        tipoPersona = tramite.tipoPersona,
        tipoFirma = tramite.tipoFirma,
        direccion = estado.direccion.trim(),
        representante = estado.representante.trim(),
        formatoId = tramite.formatoId,
        datosFormato = estado.datosFormato.mapValues { it.value.trim() }.filterValues { it.isNotEmpty() }
    )

    // Solo se validan los campos que el cliente cambió: lo demás ya lo aceptó el servidor
    private fun erroresDe(estado: CorreccionUiState, cambios: List<String>): Map<String, String> {
        val errores = mutableMapOf<String, String>()
        fun revisar(clave: String, etiqueta: String, error: String?) {
            if (etiqueta in cambios && error != null) errores[clave] = error
        }
        if (estado.esEmpresa) {
            revisar(CampoCorreccion.RUT, "RUT de la empresa", Validators.validarRut(estado.rut))
            revisar(CampoCorreccion.NOMBRE, "Razón social", Validators.validarRazonSocial(estado.nombre))
            revisar(CampoCorreccion.DIRECCION, "Dirección", Validators.validarDireccion(estado.direccion))
            revisar(CampoCorreccion.REPRESENTANTE, "Representante legal", Validators.validarNombre(estado.representante))
        } else {
            revisar(CampoCorreccion.RUT, "RUT", Validators.validarRut(estado.rut))
            revisar(CampoCorreccion.NOMBRE, "Nombre completo", Validators.validarNombre(estado.nombre))
        }
        estado.formato?.campos?.forEach { campo ->
            revisar(campo.clave, campo.etiqueta, ValidadorCampo.validar(campo, estado.datosFormato[campo.clave]))
        }
        return errores
    }

    private companion object {
        const val ERROR_REARMAR = "No se pudo actualizar el documento con los datos corregidos. Intenta de nuevo."
    }
}
