package cl.duoc.myapplication.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.myapplication.data.repository.ProcedureRepository
import cl.duoc.myapplication.data.repository.SinConexionException
import cl.duoc.myapplication.data.session.SessionManager
import cl.duoc.myapplication.domain.ProcedureStateMachine
import cl.duoc.myapplication.model.EventoTramite
import cl.duoc.myapplication.model.Observacion
import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.model.Rol
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DetalleTramiteUiState(
    val tramite: Procedure? = null,
    val eventos: List<EventoTramite> = emptyList(),
    val observaciones: List<Observacion> = emptyList(),
    val rol: Rol = Rol.CLIENTE,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,       // No se pudo cargar el trámite (pantalla de error)
    val aviso: String? = null,              // Se ve, pero con algo que avisar (ej: sin conexión)
    val avisoHistorial: String? = null,     // El historial u observaciones no se pudieron cargar
    val accionEnCurso: Boolean = false
) {
    private val estado: ProcedureStatus? get() = tramite?.estado

    /** F3-T5: un borrador se continúa en el asistente (aunque se haya empezado en otro dispositivo). */
    val puedeContinuarBorrador: Boolean
        get() = estado == ProcedureStatus.BORRADOR && rol == Rol.CLIENTE

    /** Acciones del cliente que la máquina de estados permite en el estado actual. */
    val puedeCancelar: Boolean
        get() = estado?.let { ProcedureStateMachine.puedeTransicionar(it, ProcedureStatus.CANCELADO, rol) } ?: false

    val puedeReenviar: Boolean
        get() = estado == ProcedureStatus.OBSERVADO &&
            ProcedureStateMachine.puedeTransicionar(ProcedureStatus.OBSERVADO, ProcedureStatus.ENVIADO, rol)

    /**
     * F6-T4: el representante ya firmó y faltan otros firmantes; su firma se simula desde aquí
     * (en la vida real cada uno firmaría desde el enlace de su correo).
     */
    val puedeSimularFirmas: Boolean
        get() = estado == ProcedureStatus.PENDIENTE_FIRMA && rol == Rol.CLIENTE &&
            tramite?.mecanismoFirma?.isNotBlank() == true && tramite.firmantes.any { !it.firmo }

    val puedeCompartirCodigo: Boolean
        get() = !tramite?.codigoVerificacion.isNullOrBlank()

    val observacionesPendientes: List<Observacion>
        get() = observaciones.filter { !it.resuelta }

    /** Cuándo se firmó: el primer paso a ENVIADO del historial. */
    val firmadoEn: Long?
        get() = eventos.firstOrNull { it.estadoNuevo == ProcedureStatus.ENVIADO }?.creadoEn
}

sealed interface DetalleEvento {
    data class Mensaje(val texto: String) : DetalleEvento
}

class DetalleTramiteViewModel(
    private val repository: ProcedureRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(DetalleTramiteUiState())
    val uiState: StateFlow<DetalleTramiteUiState> = _uiState.asStateFlow()

    private val _eventos = Channel<DetalleEvento>(Channel.BUFFERED)
    val eventos = _eventos.receiveAsFlow()

    private var idCargado: String? = null

    /** Carga el trámite, su historial y sus observaciones (en paralelo). Solo la primera vez por id. */
    fun cargar(id: String) {
        if (id == idCargado) return
        idCargado = id
        recargar()
    }

    fun recargar() {
        val id = idCargado ?: return
        _uiState.update { it.copy(isLoading = it.tramite == null, errorMessage = null) }
        viewModelScope.launch {
            val rol = sessionManager.rolActual()
            val historial = async { repository.getEventos(id) }
            val observaciones = async { repository.getObservaciones(id) }
            val tramite = repository.getProcedure(id)

            // Sin servidor: se muestra lo guardado en el teléfono, si existe
            val guardado = if (tramite.isFailure) repository.getCachedProcedures().firstOrNull { it.id == id } else null
            val error = tramite.exceptionOrNull()
            val historialResultado = historial.await()
            val observacionesResultado = observaciones.await()

            _uiState.update {
                it.copy(
                    tramite = tramite.getOrNull() ?: guardado ?: it.tramite,
                    eventos = historialResultado.getOrNull() ?: it.eventos,
                    observaciones = observacionesResultado.getOrNull() ?: it.observaciones,
                    rol = rol,
                    isLoading = false,
                    errorMessage = if (tramite.isFailure && guardado == null && it.tramite == null) {
                        error?.message ?: "No se pudo cargar el trámite"
                    } else {
                        null
                    },
                    aviso = when {
                        tramite.isSuccess -> null
                        error is SinConexionException -> "Sin conexión: mostrando la última información guardada"
                        else -> error?.message
                    },
                    avisoHistorial = (historialResultado.exceptionOrNull() ?: observacionesResultado.exceptionOrNull())
                        ?.let { e -> "El historial no está disponible: ${e.message}" }
                )
            }
        }
    }

    fun cancelar(motivo: String? = null) = ejecutar("Trámite cancelado") { repository.cancelar(it, motivo) }

    /** F6-T4: simula la firma del firmante con ese correo; con la del último se envía al notario. */
    fun simularFirma(correo: String) {
        val nombre = _uiState.value.tramite?.firmantes?.firstOrNull { it.correo == correo }?.nombre ?: "el firmante"
        ejecutar({ tramite ->
            if (tramite.estado == ProcedureStatus.ENVIADO) "Firmaron todos: el trámite se envió al notario"
            else "Firma de $nombre registrada (simulada)"
        }) { repository.firmarComoFirmante(it, correo) }
    }

    /** Volvió de la pantalla de corrección ya reenviado (F3-T6): se avisa y se recarga. */
    fun onTramiteCorregido() {
        viewModelScope.launch { _eventos.send(DetalleEvento.Mensaje("Trámite corregido y reenviado al notario")) }
        recargar()
    }

    // Acción que cambia el estado: al terminar se recarga para traer el nuevo evento del historial
    private fun ejecutar(exito: String, accion: suspend (String) -> Result<Procedure>) = ejecutar({ exito }, accion)

    private fun ejecutar(exito: (Procedure) -> String, accion: suspend (String) -> Result<Procedure>) {
        val id = idCargado ?: return
        if (_uiState.value.accionEnCurso) return
        _uiState.update { it.copy(accionEnCurso = true) }
        viewModelScope.launch {
            val resultado = accion(id)
            _uiState.update { it.copy(accionEnCurso = false, tramite = resultado.getOrNull() ?: it.tramite) }
            if (resultado.isSuccess) {
                _eventos.send(DetalleEvento.Mensaje(exito(resultado.getOrThrow())))
                recargar()
            } else {
                _eventos.send(DetalleEvento.Mensaje(resultado.exceptionOrNull()?.message ?: "No se pudo completar la acción"))
            }
        }
    }
}
