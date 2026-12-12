package cl.duoc.myapplication.data.preferences

import cl.duoc.myapplication.model.PreferenciaTema
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Preferencias falsas en memoria para las pruebas. */
class FakePreferenciasApp(visto: Boolean = false) : PreferenciasApp {

    private val _onboardingVisto = MutableStateFlow(visto)
    override val onboardingVisto = _onboardingVisto.asStateFlow()

    override suspend fun marcarOnboardingVisto() {
        _onboardingVisto.value = true
    }

    override val tema = MutableStateFlow(PreferenciaTema.OSCURO)
    override suspend fun cambiarTema(tema: PreferenciaTema) { this.tema.value = tema }

    override val notificaciones = MutableStateFlow(true)
    override suspend fun cambiarNotificaciones(activas: Boolean) { notificaciones.value = activas }

    override val desbloqueoBiometrico = MutableStateFlow(false)
    override suspend fun cambiarDesbloqueoBiometrico(activo: Boolean) { desbloqueoBiometrico.value = activo }
}
