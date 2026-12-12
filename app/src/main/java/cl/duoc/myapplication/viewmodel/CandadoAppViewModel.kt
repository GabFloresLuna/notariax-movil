package cl.duoc.myapplication.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.myapplication.data.preferences.PreferenciasApp
import cl.duoc.myapplication.data.session.SessionManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Estado del candado de la app (F6-T3).
 *
 * @param evaluado false mientras se decide si hay que bloquear al abrir (el splash espera).
 * @param bloqueada true si se debe tapar la app hasta "simular huella".
 * @param verificando true durante la animación de verificación simulada.
 */
data class CandadoUiState(
    val evaluado: Boolean = false,
    val bloqueada: Boolean = false,
    val verificando: Boolean = false
)

/**
 * Candado de la app con desbloqueo biométrico **simulado** (F6-T3, decisión del dueño 03-12-2026:
 * solo un botón "Simular huella", sin BiometricPrompt). No se lee ni se guarda ningún dato biométrico.
 *
 * Bloquea al abrir la app y al volver después de [TIEMPO_GRACIA_MS] en segundo plano, siempre que
 * el usuario haya activado la opción en su perfil y tenga una sesión abierta.
 *
 * @param ahora reloj en milisegundos; las pruebas pasan uno propio.
 */
class CandadoAppViewModel(
    private val preferencias: PreferenciasApp,
    private val sessionManager: SessionManager,
    private val ahora: () -> Long = { System.currentTimeMillis() }
) : ViewModel() {

    private val _uiState = MutableStateFlow(CandadoUiState())
    val uiState: StateFlow<CandadoUiState> = _uiState.asStateFlow()

    // Momento en que la app pasó a segundo plano (null si está a la vista)
    private var salioEn: Long? = null

    init {
        viewModelScope.launch {
            val bloquear = debeBloquear()
            _uiState.update { it.copy(evaluado = true, bloqueada = bloquear) }
        }
    }

    /** La app dejó de verse (onStop de la actividad). */
    fun alPasarASegundoPlano() {
        salioEn = ahora()
    }

    /** La app volvió a verse (onStart). Un giro de pantalla o un selector breve no bloquean. */
    fun alVolver() {
        val desde = salioEn ?: return
        salioEn = null
        if (_uiState.value.bloqueada || ahora() - desde < TIEMPO_GRACIA_MS) return
        viewModelScope.launch {
            if (debeBloquear()) _uiState.update { it.copy(bloqueada = true, verificando = false) }
        }
    }

    /** Botón "Simular huella": muestra una verificación breve y desbloquea. */
    fun simularHuella() {
        if (!_uiState.value.bloqueada || _uiState.value.verificando) return
        _uiState.update { it.copy(verificando = true) }
        viewModelScope.launch {
            delay(DURACION_VERIFICACION_MS)
            _uiState.update { it.copy(bloqueada = false, verificando = false) }
        }
    }

    private suspend fun debeBloquear(): Boolean =
        preferencias.desbloqueoBiometrico.first() && sessionManager.haySesion()

    companion object {
        /** Tiempo en segundo plano tras el cual se vuelve a pedir la huella. */
        const val TIEMPO_GRACIA_MS = 30_000L

        /** Duración de la verificación simulada. */
        const val DURACION_VERIFICACION_MS = 1_200L
    }
}
