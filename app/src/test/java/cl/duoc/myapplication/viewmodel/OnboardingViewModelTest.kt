package cl.duoc.myapplication.viewmodel

import app.cash.turbine.test
import cl.duoc.myapplication.data.preferences.FakePreferenciasApp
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
        val viewModel = InicioViewModel(FakePreferenciasApp(visto = false))

        assertEquals(DestinoInicial.MOSTRAR_ONBOARDING, viewModel.destino.value)
    }

    @Test
    fun onboardingYaVisto_laAppParteEnElMenu() {
        val viewModel = InicioViewModel(FakePreferenciasApp(visto = true))

        assertEquals(DestinoInicial.IR_AL_MENU, viewModel.destino.value)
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
    fun despuesDeTerminar_laSiguienteAperturaVaDirectoAlMenu() = runTest {
        val preferencias = FakePreferenciasApp(visto = false)
        OnboardingViewModel(preferencias).onTerminar()

        val inicio = InicioViewModel(preferencias)

        assertEquals(DestinoInicial.IR_AL_MENU, inicio.destino.value)
    }
}
