package cl.duoc.myapplication.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.myapplication.domain.VerificacionIdentidad
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class EtapaIdentidad {
    /** Explicación antes de empezar. */
    INICIO,

    /** La guía animada recorre las instrucciones. */
    GUIA,

    /** Terminó la guía: quien hace la demo elige el resultado. */
    ELEGIR_RESULTADO,
    VERIFICADA,
    FALLIDA,

    /** Se agotaron los intentos. */
    BLOQUEADA
}

data class VerificacionIdentidadUiState(
    val etapa: EtapaIdentidad = EtapaIdentidad.INICIO,
    val pasoActual: Int = 0,
    val intentosFallidos: Int = 0,
    val mensaje: String? = null
) {
    val instruccion: String get() = VerificacionIdentidad.PASOS[pasoActual.coerceIn(0, VerificacionIdentidad.PASOS.lastIndex)]
}

/** Validación de identidad simulada (F4-T3): guía animada sin cámara y resultado elegido en la demo. */
class VerificacionIdentidadViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(VerificacionIdentidadUiState())
    val uiState: StateFlow<VerificacionIdentidadUiState> = _uiState.asStateFlow()

    private var guia: Job? = null

    fun onComenzar() {
        val etapa = _uiState.value.etapa
        if (etapa != EtapaIdentidad.INICIO && etapa != EtapaIdentidad.FALLIDA) return
        guia?.cancel()
        _uiState.update { it.copy(etapa = EtapaIdentidad.GUIA, pasoActual = 0, mensaje = null) }
        guia = viewModelScope.launch {
            VerificacionIdentidad.PASOS.indices.forEach { paso ->
                _uiState.update { it.copy(pasoActual = paso) }
                delay(VerificacionIdentidad.DURACION_PASO_MS)
            }
            _uiState.update { it.copy(etapa = EtapaIdentidad.ELEGIR_RESULTADO) }
        }
    }

    fun onSimularExito() {
        if (_uiState.value.etapa != EtapaIdentidad.ELEGIR_RESULTADO) return
        _uiState.update { it.copy(etapa = EtapaIdentidad.VERIFICADA, mensaje = null) }
    }

    fun onSimularFallo() {
        if (_uiState.value.etapa != EtapaIdentidad.ELEGIR_RESULTADO) return
        _uiState.update {
            val fallidos = it.intentosFallidos + 1
            val restantes = VerificacionIdentidad.MAX_INTENTOS - fallidos
            it.copy(
                etapa = if (restantes <= 0) EtapaIdentidad.BLOQUEADA else EtapaIdentidad.FALLIDA,
                intentosFallidos = fallidos,
                mensaje = VerificacionIdentidad.mensajeFallo(restantes)
            )
        }
    }
}
