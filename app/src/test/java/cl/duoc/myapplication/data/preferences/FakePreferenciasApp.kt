package cl.duoc.myapplication.data.preferences

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Preferencias falsas en memoria para las pruebas. */
class FakePreferenciasApp(visto: Boolean = false) : PreferenciasApp {

    private val _onboardingVisto = MutableStateFlow(visto)
    override val onboardingVisto = _onboardingVisto.asStateFlow()

    override suspend fun marcarOnboardingVisto() {
        _onboardingVisto.value = true
    }
}
