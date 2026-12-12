package cl.duoc.myapplication.viewmodel

import cl.duoc.myapplication.data.preferences.FakePreferenciasApp
import cl.duoc.myapplication.data.session.FakeSessionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Candado de la app con huella simulada (F6-T3). */
@OptIn(ExperimentalCoroutinesApi::class)
class CandadoAppViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val escenario = TestScope(dispatcher)

    @Before fun usarDispatcherDePrueba() = Dispatchers.setMain(dispatcher)

    @After fun restaurarDispatcher() = Dispatchers.resetMain()

    private val preferencias = FakePreferenciasApp(visto = true)
    private val sesion = FakeSessionManager(token = "token-demo")
    private var reloj = 0L
    private val vm by lazy { CandadoAppViewModel(preferencias, sesion) { reloj } }

    @Test
    fun conLaOpcionActivaYSesionAbiertaBloqueaAlAbrir() = escenario.runTest {
        preferencias.desbloqueoBiometrico.value = true
        vm
        advanceUntilIdle()

        assertTrue(vm.uiState.value.evaluado)
        assertTrue(vm.uiState.value.bloqueada)
    }

    @Test
    fun sinLaOpcionNoBloquea() = escenario.runTest {
        vm
        advanceUntilIdle()

        assertTrue(vm.uiState.value.evaluado)
        assertFalse(vm.uiState.value.bloqueada)
    }

    @Test
    fun sinSesionNoBloqueaAunqueLaOpcionEsteActiva() = escenario.runTest {
        preferencias.desbloqueoBiometrico.value = true
        sesion.token = null
        vm
        advanceUntilIdle()

        assertFalse(vm.uiState.value.bloqueada)
    }

    @Test
    fun simularHuellaVerificaYLuegoDesbloquea() = escenario.runTest {
        preferencias.desbloqueoBiometrico.value = true
        vm
        advanceUntilIdle()

        vm.simularHuella()
        runCurrent()
        assertTrue(vm.uiState.value.verificando)
        assertTrue(vm.uiState.value.bloqueada)

        advanceTimeBy(CandadoAppViewModel.DURACION_VERIFICACION_MS + 1)
        assertFalse(vm.uiState.value.verificando)
        assertFalse(vm.uiState.value.bloqueada)
    }

    @Test
    fun volverDespuesDelTiempoDeGraciaBloqueaDeNuevo() = escenario.runTest {
        preferencias.desbloqueoBiometrico.value = true
        vm
        advanceUntilIdle()
        vm.simularHuella()
        advanceUntilIdle()

        vm.alPasarASegundoPlano()
        reloj += CandadoAppViewModel.TIEMPO_GRACIA_MS
        vm.alVolver()
        advanceUntilIdle()

        assertTrue(vm.uiState.value.bloqueada)
    }

    @Test
    fun unaSalidaBreveNoBloquea() = escenario.runTest {
        preferencias.desbloqueoBiometrico.value = true
        vm
        advanceUntilIdle()
        vm.simularHuella()
        advanceUntilIdle()

        vm.alPasarASegundoPlano()
        reloj += CandadoAppViewModel.TIEMPO_GRACIA_MS - 1
        vm.alVolver()
        advanceUntilIdle()

        assertFalse(vm.uiState.value.bloqueada)
    }

    @Test
    fun siSeDesactivaLaOpcionNoVuelveABloquear() = escenario.runTest {
        preferencias.desbloqueoBiometrico.value = true
        vm
        advanceUntilIdle()
        vm.simularHuella()
        advanceUntilIdle()
        preferencias.desbloqueoBiometrico.value = false

        vm.alPasarASegundoPlano()
        reloj += CandadoAppViewModel.TIEMPO_GRACIA_MS * 2
        vm.alVolver()
        advanceUntilIdle()

        assertFalse(vm.uiState.value.bloqueada)
    }
}
