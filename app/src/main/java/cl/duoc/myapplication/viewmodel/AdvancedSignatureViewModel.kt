package cl.duoc.myapplication.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.myapplication.domain.EstadoVinculacion
import cl.duoc.myapplication.domain.FirmaAvanzada
import cl.duoc.myapplication.domain.ProveedorFirmaAvanzada
import cl.duoc.myapplication.domain.ResultadoFirmaAvanzada
import cl.duoc.myapplication.model.AdvancedSignatureUiState
import cl.duoc.myapplication.model.EstadoEToken
import cl.duoc.myapplication.model.MecanismoFirma
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Firma avanzada simulada (F4-T2): certificado de prueba + PIN, e-token vinculado al computador
 * con un código que expira, o compra simulada de una FEA. Solo se puede firmar tras un éxito.
 */
class AdvancedSignatureViewModel(
    private val proveedor: ProveedorFirmaAvanzada
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdvancedSignatureUiState())
    val uiState: StateFlow<AdvancedSignatureUiState> = _uiState.asStateFlow()

    private var vinculacionJob: Job? = null

    init {
        viewModelScope.launch {
            val lista = runCatching { proveedor.certificados() }.getOrDefault(emptyList())
            _uiState.update { estado ->
                estado.copy(
                    certificados = lista,
                    cargandoCertificados = false,
                    certificadoId = estado.certificadoId ?: lista.firstOrNull { it.vigente }?.id
                )
            }
        }
    }

    fun onMecanismoChange(mecanismo: String) {
        if (mecanismo == _uiState.value.mecanismo) return
        vinculacionJob?.cancel()
        _uiState.update {
            it.copy(
                mecanismo = mecanismo, pin = "", errorPin = null, vinculacion = null,
                estadoEToken = EstadoEToken.SIN_CODIGO, segundosRestantes = 0,
                isVerificando = false, resultado = null, errorMessage = null
            )
        }
    }

    // ---------- Certificado digital ----------

    fun onCertificadoElegido(id: String) {
        _uiState.update { it.copy(certificadoId = id, pin = "", errorPin = null, resultado = null, errorMessage = null) }
    }

    fun onPinChange(texto: String) {
        _uiState.update { it.copy(pin = FirmaAvanzada.limpiarPin(texto), errorPin = null, errorMessage = null) }
    }

    fun onVerificarCertificado() {
        val estado = _uiState.value
        if (estado.isVerificando) return
        val certificado = estado.certificadoId
        if (certificado == null) {
            _uiState.update { it.copy(errorMessage = "Elige un certificado de prueba") }
            return
        }
        FirmaAvanzada.validarPin(estado.pin)?.let { error ->
            _uiState.update { it.copy(errorPin = error) }
            return
        }
        _uiState.update { it.copy(isVerificando = true, resultado = null, errorMessage = null) }
        viewModelScope.launch {
            val resultado = proveedor.firmarConCertificado(certificado, estado.pin)
            _uiState.update {
                it.copy(
                    isVerificando = false,
                    resultado = resultado,
                    // Tras un PIN incorrecto se borra para que lo escriba de nuevo
                    pin = if (resultado is ResultadoFirmaAvanzada.Exito) it.pin else ""
                )
            }
        }
    }

    // ---------- E-token ----------

    fun onGenerarCodigo() {
        vinculacionJob?.cancel()
        _uiState.update {
            it.copy(estadoEToken = EstadoEToken.GENERANDO, vinculacion = null, resultado = null, errorMessage = null)
        }
        vinculacionJob = viewModelScope.launch {
            val vinculacion = proveedor.iniciarVinculacion()
            _uiState.update {
                it.copy(vinculacion = vinculacion, estadoEToken = EstadoEToken.ESPERANDO, segundosRestantes = vinculacion.duracionSegundos)
            }
            while (true) {
                delay(1_000)
                val restantes = _uiState.value.segundosRestantes - 1
                val estado = proveedor.estadoVinculacion(vinculacion.codigo)
                when {
                    estado == EstadoVinculacion.CONFIRMADA -> {
                        _uiState.update {
                            it.copy(
                                estadoEToken = EstadoEToken.CONFIRMADO, segundosRestantes = restantes,
                                resultado = ResultadoFirmaAvanzada.Exito("e-token confirmado en el computador")
                            )
                        }
                        return@launch
                    }
                    estado == EstadoVinculacion.EXPIRADA || restantes <= 0 -> {
                        expirar()
                        return@launch
                    }
                    else -> _uiState.update { it.copy(segundosRestantes = restantes) }
                }
            }
        }
    }

    /** Para la demostración: el usuario no confirma en el computador y el código expira. */
    fun onSimularTiempoAgotado() {
        if (_uiState.value.estadoEToken != EstadoEToken.ESPERANDO) return
        vinculacionJob?.cancel()
        expirar()
    }

    private fun expirar() {
        _uiState.update {
            it.copy(estadoEToken = EstadoEToken.EXPIRADO, segundosRestantes = 0, resultado = ResultadoFirmaAvanzada.TiempoAgotado)
        }
    }

    // ---------- Adquirir FEA ----------

    fun onSimularCompra() {
        if (_uiState.value.isVerificando || _uiState.value.verificacionExitosa) return
        _uiState.update { it.copy(isVerificando = true, resultado = null, errorMessage = null) }
        viewModelScope.launch {
            val resultado = proveedor.comprarFirma()
            _uiState.update { it.copy(isVerificando = false, resultado = resultado) }
        }
    }

    // ---------- Firmar ----------

    /** true si ya se puede firmar; si no, deja el mensaje de qué falta. */
    fun validarVerificacion(): Boolean {
        if (_uiState.value.verificacionExitosa) return true
        val falta = when (_uiState.value.mecanismo) {
            MecanismoFirma.CERTIFICADO -> "Primero verifica tu certificado con el PIN"
            MecanismoFirma.E_TOKEN -> "Primero confirma el e-token en tu computador"
            else -> "Primero simula la compra de la firma"
        }
        _uiState.update { it.copy(errorMessage = falta) }
        return false
    }

    /** Texto que queda en el trámite como mecanismo de firma. */
    fun mecanismoFirmado(): String = "${_uiState.value.mecanismo} (simulado)"
}
