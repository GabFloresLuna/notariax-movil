package cl.duoc.myapplication.viewmodel

import app.cash.turbine.test
import cl.duoc.myapplication.data.preferences.FakePreferenciasApp
import cl.duoc.myapplication.data.session.FakeSessionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {

    @Before
    fun usarDispatcherDePrueba() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun restaurarDispatcher() {
        Dispatchers.resetMain()
    }

    @Test
    fun primeraVez_laAppPartePorElOnboarding() {
        val viewModel = InicioViewModel(FakePreferenciasApp(visto = false), FakeSessionManager())

        assertEquals(DestinoInicial.MOSTRAR_ONBOARDING, viewModel.destino.value)
    }

    @Test
    fun onboardingYaVistoYSesionGuardada_laAppParteEnElMenu() {
        val viewModel = InicioViewModel(FakePreferenciasApp(visto = true), FakeSessionManager(token = "token"))

        assertEquals(DestinoInicial.IR_AL_MENU, viewModel.destino.value)
    }

    @Test
    fun onboardingYaVistoSinSesion_laAppPideIngresar() {
        val viewModel = InicioViewModel(FakePreferenciasApp(visto = true), FakeSessionManager())

        assertEquals(DestinoInicial.IR_AL_LOGIN, viewModel.destino.value)
    }

    @Test
    fun terminarOSaltar_loMarcaComoVistoYAvisaParaNavegar() = runTest {
        val preferencias = FakePreferenciasApp(visto = false)
        val viewModel = OnboardingViewModel(preferencias)

        viewModel.eventos.test {
            viewModel.onTerminar()

            assertEquals(OnboardingEvento.Terminado, awaitItem())
        }
        assertTrue(preferencias.onboardingVisto.first())
    }

    @Test
    fun despuesDeTerminar_laSiguienteAperturaNoRepiteElOnboarding() = runTest {
        val preferencias = FakePreferenciasApp(visto = false)
        OnboardingViewModel(preferencias).onTerminar()

        val inicio = InicioViewModel(preferencias, FakeSessionManager())

        assertEquals(DestinoInicial.IR_AL_LOGIN, inicio.destino.value)
    }
}
