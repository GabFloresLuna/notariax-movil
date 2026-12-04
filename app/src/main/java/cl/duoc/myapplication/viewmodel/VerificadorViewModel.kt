package cl.duoc.myapplication.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.myapplication.data.repository.ProcedureRepository
import cl.duoc.myapplication.data.repository.mensajeParaUsuario
import cl.duoc.myapplication.domain.CodigoVerificacion
import cl.duoc.myapplication.model.ResultadoVerificacion
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Qué encontró el verificador para un código. */
enum class TipoResultado {
    /** El trámite existe y está finalizado: el documento es válido. */
    VALIDO,

    /** El trámite existe pero todavía no termina (en revisión, observado, rechazado…). */
    NO_FINALIZADO,

    /** Ningún trámite tiene ese código. */
    NO_EXISTE
}

/** Estado del verificador público de documentos (F6-T1). */
data class VerificadorUiState(
    val codigo: String = "",
    val errorCodigo: String? = null,
    val verificando: Boolean = false,
    val resultado: ResultadoVerificacion? = null,
    val errorServidor: String? = null
) {
    val tipoResultado: TipoResultado?
        get() = resultado?.let {
            when {
                it.valido -> TipoResultado.VALIDO
                it.estado != null -> TipoResultado.NO_FINALIZADO
                else -> TipoResultado.NO_EXISTE
            }
        }
}

class VerificadorViewModel(private val repositorio: ProcedureRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(VerificadorUiState())
    val uiState: StateFlow<VerificadorUiState> = _uiState.asStateFlow()

    private var consulta: Job? = null

    /** Se escribe en mayúsculas, sin espacios y con 9 caracteres como máximo ("NX-" + 6). */
    fun onCodigoChange(texto: String) {
        val limpio = texto.uppercase().filter { !it.isWhitespace() }.take(LARGO_MAXIMO)
        consulta?.cancel()
        _uiState.update {
            it.copy(codigo = limpio, errorCodigo = null, resultado = null, errorServidor = null, verificando = false)
        }
    }

    fun onVerificar() {
        val normalizado = CodigoVerificacion.normalizar(_uiState.value.codigo)
        if (_uiState.value.codigo.isBlank()) {
            _uiState.update { it.copy(errorCodigo = "Escribe el código que aparece en el documento") }
            return
        }
        if (!CodigoVerificacion.esValido(normalizado)) {
            _uiState.update { it.copy(errorCodigo = FORMATO_INVALIDO) }
            return
        }
        verificar(normalizado)
    }

    /** Texto leído de un QR: puede ser el código solo o una URL que lo contenga. */
    fun onQrLeido(texto: String) {
        val codigo = CodigoVerificacion.desdeQr(texto)
        if (codigo == null) {
            _uiState.update { it.copy(resultado = null, errorServidor = null, errorCodigo = "Ese QR no trae un código NotariaX válido") }
            return
        }
        verificar(codigo)
    }

    /** El lector de QR no se pudo abrir (ej: sin Google Play services). */
    fun onEscaneoFallido(mensaje: String) {
        _uiState.update { it.copy(errorServidor = mensaje) }
    }

    private fun verificar(codigo: String) {
        consulta?.cancel()
        _uiState.update { it.copy(codigo = codigo, errorCodigo = null, errorServidor = null, resultado = null, verificando = true) }
        consulta = viewModelScope.launch {
            val respuesta = repositorio.verificar(codigo)
            _uiState.update {
                it.copy(
                    verificando = false,
                    resultado = respuesta.getOrNull(),
                    errorServidor = respuesta.exceptionOrNull()?.let { e -> mensajeParaUsuario(e, "No se pudo verificar el código") }
                )
            }
        }
    }

    companion object {
        const val LARGO_MAXIMO = 9
        const val FORMATO_INVALIDO = "El código tiene la forma NX- y 6 letras o números (ej: NX-4K7Q2M)"
    }
}
