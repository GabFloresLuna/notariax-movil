package cl.duoc.myapplication.viewmodel

import cl.duoc.myapplication.data.repository.esReintentable
import cl.duoc.myapplication.data.repository.mensajeParaUsuario
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.myapplication.data.archivos.ArchivosRepository
import cl.duoc.myapplication.data.repository.ProcedureRepository
import cl.duoc.myapplication.domain.Comprobante
import cl.duoc.myapplication.domain.DocumentoFinal
import java.io.File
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
    val accionEnCurso: Boolean = false,
    val preparandoDocumento: Boolean = false // F6-T5: generando el PDF con el código y el QR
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

    /** F6-T5: el documento finalizado (con código y QR en el pie) se puede descargar y compartir. */
    val puedeDescargarDocumento: Boolean
        get() = tramite?.let { DocumentoFinal.disponible(it) } ?: false

    val puedeCompartirCodigo: Boolean
        get() = !tramite?.codigoVerificacion.isNullOrBlank()

    val observacionesPendientes: List<Observacion>
        get() = observaciones.filter { !it.resuelta }

    /** Cuándo se firmó: el primer paso a ENVIADO del historial. */
    val firmadoEn: Long?
        get() = eventos.firstOrNull { it.estadoNuevo == ProcedureStatus.ENVIADO }?.creadoEn
}

sealed interface DetalleEvento {
    /** F7-T2: con [reintentar] el Snackbar muestra la acción "Reintentar" (errores de red o servidor). */
    data class Mensaje(val texto: String, val reintentar: (() -> Unit)? = null) : DetalleEvento

    /** F6-T5: abrir el selector "Guardar como" con este nombre sugerido. */
    data class ElegirDondeGuardar(val nombreArchivo: String) : DetalleEvento

    /** F6-T5: abrir el menú de compartir con este archivo (ruta en la caché) y un texto. */
    data class CompartirArchivo(val ruta: String, val texto: String) : DetalleEvento
}

class DetalleTramiteViewModel(
    private val repository: ProcedureRepository,
    private val sessionManager: SessionManager,
    private val archivos: ArchivosRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DetalleTramiteUiState())
    val uiState: StateFlow<DetalleTramiteUiState> = _uiState.asStateFlow()

    private val _eventos = Channel<DetalleEvento>(Channel.BUFFERED)
    val eventos = _eventos.receiveAsFlow()

    private var idCargado: String? = null

    // F6-T5: último documento sellado, esperando que el usuario elija dónde guardarlo
    private var documentoListo: File? = null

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
                        mensajeParaUsuario(error, "No se pudo cargar el trámite")
                    } else {
                        null
                    },
                    aviso = when {
                        tramite.isSuccess -> null
                        error is SinConexionException -> "Sin conexión: mostrando la última información guardada"
                        else -> error?.let { mensajeParaUsuario(it) }
                    },
                    avisoHistorial = (historialResultado.exceptionOrNull() ?: observacionesResultado.exceptionOrNull())
                        ?.let { e -> "El historial no está disponible: ${mensajeParaUsuario(e).replaceFirstChar { it.lowercase() }}" }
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

    // --- F6-T5: documento finalizado ---

    /** Genera el PDF sellado y pide al usuario dónde guardarlo. */
    fun descargarDocumento() = prepararDocumento { archivo, _ ->
        documentoListo = archivo
        _eventos.send(DetalleEvento.ElegirDondeGuardar(archivo.name))
    }

    /** El usuario eligió dónde guardar (null = canceló el selector). */
    fun guardarDocumentoEn(destinoUri: String?) {
        val archivo = documentoListo ?: return
        if (destinoUri == null) return
        viewModelScope.launch {
            val resultado = runCatching { archivos.copiarA(archivo, destinoUri) }
            _eventos.send(
                DetalleEvento.Mensaje(if (resultado.isSuccess) "Documento guardado en tu teléfono" else "No se pudo guardar el documento. Intenta de nuevo.")
            )
        }
    }

    /** Genera el PDF sellado y abre el menú de compartir del teléfono. */
    fun compartirDocumento() = prepararDocumento { archivo, codigo ->
        _eventos.send(DetalleEvento.CompartirArchivo(archivo.path, DocumentoFinal.textoCompartir(codigo)))
    }

    private fun prepararDocumento(listo: suspend (File, String) -> Unit) {
        val tramite = _uiState.value.tramite ?: return
        if (_uiState.value.preparandoDocumento) return
        val documento = DocumentoFinal.principal(tramite)
        val codigo = Comprobante.codigoDe(tramite)
        if (!DocumentoFinal.disponible(tramite) || documento == null || codigo == null) {
            viewModelScope.launch { _eventos.send(DetalleEvento.Mensaje("El documento estará disponible cuando el trámite finalice")) }
            return
        }
        _uiState.update { it.copy(preparandoDocumento = true) }
        viewModelScope.launch {
            val archivo = runCatching {
                archivos.generarDocumentoSellado(
                    documento, codigo, DocumentoFinal.lineasPie(tramite, codigo), DocumentoFinal.nombreArchivo(codigo, documento.nombre)
                )
            }
            _uiState.update { it.copy(preparandoDocumento = false) }
            archivo.onSuccess { listo(it, codigo) }
                .onFailure { _eventos.send(DetalleEvento.Mensaje("No se pudo preparar el documento. Revisa tu conexión e intenta de nuevo.")) }
        }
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
                val error = resultado.exceptionOrNull()
                _eventos.send(
                    DetalleEvento.Mensaje(
                        mensajeParaUsuario(error, "No se pudo completar la acción"),
                        reintentar = if (esReintentable(error)) ({ ejecutar(exito, accion) }) else null
                    )
                )
            }
        }
    }
}
