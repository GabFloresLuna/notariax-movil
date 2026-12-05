package cl.duoc.myapplication.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.myapplication.data.preferences.PreferenciasApp
import cl.duoc.myapplication.data.session.SessionManager
import cl.duoc.myapplication.model.PreferenciaTema
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Pantalla con la que parte la app: sin sesión guardada siempre se pide ingresar o crear cuenta. */
enum class DestinoInicial { MOSTRAR_ONBOARDING, IR_AL_LOGIN, IR_AL_MENU }

/**
 * Decide con qué pantalla parte la app. Mientras no lo sabe (valor null) se mantiene el splash,
 * así no hay una pantalla intermedia con espera fija.
 */
class InicioViewModel(
    private val preferencias: PreferenciasApp,
    private val sesion: SessionManager
) : ViewModel() {

    private val _destino = MutableStateFlow<DestinoInicial?>(null)
    val destino: StateFlow<DestinoInicial?> = _destino.asStateFlow()

    /** Tema elegido en el perfil (F3-T7). null mientras se lee: el splash espera para no parpadear. */
    val tema: StateFlow<PreferenciaTema?> = preferencias.tema
        .map<PreferenciaTema, PreferenciaTema?> { it }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    init {
        viewModelScope.launch {
            val visto = preferencias.onboardingVisto.first()
            _destino.value = when {
                !visto -> DestinoInicial.MOSTRAR_ONBOARDING
                sesion.haySesion() -> DestinoInicial.IR_AL_MENU
                else -> DestinoInicial.IR_AL_LOGIN
            }
        }
    }
}
