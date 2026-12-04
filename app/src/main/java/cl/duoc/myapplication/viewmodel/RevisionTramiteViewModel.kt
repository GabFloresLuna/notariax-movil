package cl.duoc.myapplication.viewmodel

import cl.duoc.myapplication.data.repository.mensajeParaUsuario
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.myapplication.data.repository.ProcedureRepository
import cl.duoc.myapplication.domain.Formato
import cl.duoc.myapplication.domain.PuntoRevision
import cl.duoc.myapplication.domain.RevisionTramite
import cl.duoc.myapplication.model.EventoTramite
import cl.duoc.myapplication.model.NuevaObservacion
import cl.duoc.myapplication.model.Observacion
import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.ProcedureStatus
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Diálogo abierto en la revisión (uno a la vez). */
enum class DialogoRevision { APROBAR, RECHAZAR }

data class RevisionUiState(
    val cargando: Boolean = true,
    val errorCarga: String? = null,
    val tramite: Procedure? = null,
    val formato: Formato? = null,
    val eventos: List<EventoTramite> = emptyList(),
    val observacionesAnteriores: List<Observacion> = emptyList(),
    val checklist: List<PuntoRevision> = emptyList(),
    val marcados: Set<String> = emptySet(),
    // Devolver con observaciones
    val devolviendo: Boolean = false,
    val nuevasObservaciones: List<NuevaObservacion> = emptyList(),
    val errorDevolucion: String? = null,
    // Aprobar / rechazar
    val dialogo: DialogoRevision? = null,
    val comentarioAprobacion: String = "",
    val motivoRechazo: String = "",
    val errorRechazo: String? = null,
    val accionEnCurso: Boolean = false,
    val errorAccion: String? = null
) {
    val puedeTomar: Boolean get() = tramite?.estado == ProcedureStatus.ENVIADO
    val enRevision: Boolean get() = tramite?.estado == ProcedureStatus.EN_REVISION
    val checklistCompleto: Boolean get() = checklist.isNotEmpty() && checklist.all { it.id in marcados }
    val pendientesChecklist: Int get() = checklist.count { it.id !in marcados }
}

sealed interface RevisionEvento {
    data class Mensaje(val texto: String) : RevisionEvento
}

/**
 * Revisión de un trámite por el notario (F5-T3): lo toma, verifica con la lista y lo aprueba,
 * lo devuelve con observaciones (al menos una) o lo rechaza (motivo obligatorio).
 */
class RevisionTramiteViewModel(private val repository: ProcedureRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(RevisionUiState())
    val uiState: StateFlow<RevisionUiState> = _uiState.asStateFlow()

    private val _eventos = Channel<RevisionEvento>(Channel.BUFFERED)
    val eventos = _eventos.receiveAsFlow()

    private var idCargado: String? = null

    fun cargar(id: String) {
        if (id == idCargado) return
        idCargado = id
        recargar()
    }

    fun recargar() {
        val id = idCargado ?: return
        _uiState.update { it.copy(cargando = it.tramite == null, errorCarga = null) }
        viewModelScope.launch {
            val eventos = async { repository.getEventos(id) }
            val observaciones = async { repository.getObservaciones(id) }
            val formatos = async { repository.getFormatos() }
            val resultado = repository.getProcedure(id)
            val tramite = resultado.getOrNull()
            if (tramite == null) {
                _uiState.update {
                    it.copy(cargando = false, errorCarga = mensajeParaUsuario(resultado.exceptionOrNull(), "No se pudo cargar el trámite"))
                }
                return@launch
            }
            val formato = formatos.await().getOrNull()?.firstOrNull { it.id == tramite.formatoId }
            _uiState.update {
                it.copy(
                    cargando = false,
                    tramite = tramite,
                    formato = formato,
                    eventos = eventos.await().getOrDefault(it.eventos),
                    observacionesAnteriores = observaciones.await().getOrDefault(it.observacionesAnteriores),
                    checklist = RevisionTramite.checklist(tramite, formato),
                    // Si el trámite cambió de estado, la verificación empieza de cero
                    marcados = if (tramite.estado == it.tramite?.estado) it.marcados else emptySet()
                )
            }
        }
    }

    fun onTomar() = ejecutar("Trámite en revisión") { repository.tomar(it) }

    fun onMarcar(punto: PuntoRevision, marcado: Boolean) = _uiState.update {
        it.copy(marcados = if (marcado) it.marcados + punto.id else it.marcados - punto.id)
    }

    // --- Devolver con observaciones ---

    fun onAbrirDevolucion() = _uiState.update {
        it.copy(devolviendo = true, nuevasObservaciones = it.nuevasObservaciones.ifEmpty { listOf(NuevaObservacion("")) }, errorDevolucion = null)
    }

    fun onCerrarDevolucion() = _uiState.update { it.copy(devolviendo = false, errorDevolucion = null) }

    fun onAgregarObservacion() = _uiState.update { it.copy(nuevasObservaciones = it.nuevasObservaciones + NuevaObservacion("")) }

    fun onTextoObservacion(indice: Int, texto: String) = cambiarObservacion(indice) { it.copy(texto = texto) }

    /** Elegir el mismo documento otra vez lo quita (la observación queda general). */
    fun onDocumentoObservacion(indice: Int, documento: String) =
        cambiarObservacion(indice) { it.copy(documentoNombre = if (it.documentoNombre == documento) null else documento) }

    fun onQuitarObservacion(indice: Int) = _uiState.update {
        it.copy(nuevasObservaciones = it.nuevasObservaciones.filterIndexed { i, _ -> i != indice })
    }

    private fun cambiarObservacion(indice: Int, cambio: (NuevaObservacion) -> NuevaObservacion) = _uiState.update {
        it.copy(
            nuevasObservaciones = it.nuevasObservaciones.mapIndexed { i, o -> if (i == indice) cambio(o) else o },
            errorDevolucion = null
        )
    }

    fun onEnviarDevolucion() {
        val estado = _uiState.value
        RevisionTramite.errorDevolucion(estado.nuevasObservaciones)?.let { error ->
            _uiState.update { it.copy(errorDevolucion = error) }
            return
        }
        val validas = RevisionTramite.validas(estado.nuevasObservaciones)
        ejecutar(if (validas.size == 1) "Trámite devuelto con 1 observación" else "Trámite devuelto con ${validas.size} observaciones") {
            repository.devolver(it, validas)
        }
    }

    // --- Aprobar / rechazar ---

    fun onPedirAprobacion() {
        if (!_uiState.value.checklistCompleto) {
            _uiState.update { it.copy(errorAccion = "Completa la verificación antes de aprobar") }
            return
        }
        _uiState.update { it.copy(dialogo = DialogoRevision.APROBAR, errorAccion = null) }
    }

    fun onComentarioAprobacion(texto: String) = _uiState.update { it.copy(comentarioAprobacion = texto) }

    fun onConfirmarAprobacion() {
        val comentario = _uiState.value.comentarioAprobacion.trim().ifEmpty { null }
        ejecutar("Trámite aprobado y finalizado") { repository.aprobar(it, comentario) }
    }

    fun onPedirRechazo() = _uiState.update { it.copy(dialogo = DialogoRevision.RECHAZAR, errorRechazo = null, errorAccion = null) }

    fun onMotivoRechazo(texto: String) = _uiState.update { it.copy(motivoRechazo = texto, errorRechazo = null) }

    fun onConfirmarRechazo() {
        val motivo = _uiState.value.motivoRechazo
        RevisionTramite.errorRechazo(motivo)?.let { error ->
            _uiState.update { it.copy(errorRechazo = error) }
            return
        }
        ejecutar("Trámite rechazado") { repository.rechazar(it, motivo.trim()) }
    }

    fun onCerrarDialogo() = _uiState.update { it.copy(dialogo = null) }

    private fun ejecutar(exito: String, accion: suspend (String) -> Result<Procedure>) {
        val id = _uiState.value.tramite?.id ?: return
        if (_uiState.value.accionEnCurso) return
        _uiState.update { it.copy(accionEnCurso = true, errorAccion = null) }
        viewModelScope.launch {
            val resultado = accion(id)
            val error = resultado.exceptionOrNull()?.let { mensajeParaUsuario(it, "No se pudo completar la acción") }
            _uiState.update { estado ->
                if (error != null) {
                    estado.copy(accionEnCurso = false, errorAccion = error, dialogo = null)
                } else {
                    // Terminada la acción se limpia lo escrito; los datos se vuelven a pedir (historial incluido)
                    estado.copy(
                        accionEnCurso = false, dialogo = null, devolviendo = false, nuevasObservaciones = emptyList(),
                        comentarioAprobacion = "", motivoRechazo = "", tramite = resultado.getOrNull() ?: estado.tramite
                    )
                }
            }
            if (error == null) {
                val codigo = resultado.getOrNull()?.codigoVerificacion
                _eventos.send(RevisionEvento.Mensaje(if (codigo != null) "$exito. Código $codigo" else exito))
                recargar()
            }
        }
    }
}
