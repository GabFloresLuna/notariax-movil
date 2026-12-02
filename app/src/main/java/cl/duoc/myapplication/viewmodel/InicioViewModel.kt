package cl.duoc.myapplication.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.myapplication.data.preferences.PreferenciasApp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Pantalla con la que parte la app. */
enum class DestinoInicial { MOSTRAR_ONBOARDING, IR_AL_MENU }

/**
 * Decide con qué pantalla parte la app. Mientras no lo sabe (valor null) se mantiene el splash,
 * así no hay una pantalla intermedia con espera fija.
 */
class InicioViewModel(
    private val preferencias: PreferenciasApp
) : ViewModel() {

    private val _destino = MutableStateFlow<DestinoInicial?>(null)
    val destino: StateFlow<DestinoInicial?> = _destino.asStateFlow()

    init {
        viewModelScope.launch {
            val visto = preferencias.onboardingVisto.first()
            _destino.value = if (visto) DestinoInicial.IR_AL_MENU else DestinoInicial.MOSTRAR_ONBOARDING
        }
    }
}
