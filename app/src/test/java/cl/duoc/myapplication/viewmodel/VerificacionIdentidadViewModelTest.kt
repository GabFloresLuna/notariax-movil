package cl.duoc.myapplication.viewmodel

import cl.duoc.myapplication.domain.VerificacionIdentidad
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

/** Validación de identidad simulada de la firma notariada (F4-T3). */
@OptIn(ExperimentalCoroutinesApi::class)
class VerificacionIdentidadViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before fun usarDispatcherDePrueba() = Dispatchers.setMain(dispatcher)

    @After fun restaurarDispatcher() = Dispatchers.resetMain()

    private fun terminarGuia(vm: VerificacionIdentidadViewModel, scope: kotlinx.coroutines.test.TestScope) {
        vm.onComenzar()
        scope.advanceUntilIdle()
    }

    @Test
    fun empiezaConLaExplicacion_ySinResultado() {
        val estado = VerificacionIdentidadViewModel().uiState.value
        assertEquals(EtapaIdentidad.INICIO, estado.etapa)
        assertNull(estado.mensaje)
    }

    @Test
    fun laGuiaRecorreLasInstruccionesEnOrden_yLuegoPideElResultado() = runTest(dispatcher) {
        val vm = VerificacionIdentidadViewModel()
        vm.onComenzar()
        advanceTimeBy(1)
        assertEquals(EtapaIdentidad.GUIA, vm.uiState.value.etapa)
        assertEquals(VerificacionIdentidad.PASOS[0], vm.uiState.value.instruccion)

        advanceTimeBy(VerificacionIdentidad.DURACION_PASO_MS)
        assertEquals(VerificacionIdentidad.PASOS[1], vm.uiState.value.instruccion)

        advanceUntilIdle()
        assertEquals(EtapaIdentidad.ELEGIR_RESULTADO, vm.uiState.value.etapa)
    }

    @Test
    fun noSePuedeElegirResultadoAntesDeTerminarLaGuia() = runTest(dispatcher) {
        val vm = VerificacionIdentidadViewModel()
        vm.onSimularExito()
        assertEquals(EtapaIdentidad.INICIO, vm.uiState.value.etapa)
        vm.onComenzar()
        advanceTimeBy(1)
        vm.onSimularExito()
        assertEquals(EtapaIdentidad.GUIA, vm.uiState.value.etapa)
    }

    @Test
    fun exito_dejaLaIdentidadVerificada() = runTest(dispatcher) {
        val vm = VerificacionIdentidadViewModel()
        terminarGuia(vm, this)
        vm.onSimularExito()
        assertEquals(EtapaIdentidad.VERIFICADA, vm.uiState.value.etapa)
    }

    @Test
    fun fallo_avisaLosIntentos_yPermiteReintentar() = runTest(dispatcher) {
        val vm = VerificacionIdentidadViewModel()
        terminarGuia(vm, this)
        vm.onSimularFallo()
        val estado = vm.uiState.value
        assertEquals(EtapaIdentidad.FALLIDA, estado.etapa)
        assertEquals(VerificacionIdentidad.mensajeFallo(2), estado.mensaje)

        terminarGuia(vm, this)
        vm.onSimularExito()
        assertEquals(EtapaIdentidad.VERIFICADA, vm.uiState.value.etapa)
    }

    @Test
    fun tresFallos_bloqueanLaValidacion() = runTest(dispatcher) {
        val vm = VerificacionIdentidadViewModel()
        repeat(VerificacionIdentidad.MAX_INTENTOS) {
            terminarGuia(vm, this)
            vm.onSimularFallo()
        }
        val estado = vm.uiState.value
        assertEquals(EtapaIdentidad.BLOQUEADA, estado.etapa)
        assertEquals(VerificacionIdentidad.mensajeFallo(0), estado.mensaje)

        // Bloqueada: ya no se puede volver a empezar
        vm.onComenzar()
        assertEquals(EtapaIdentidad.BLOQUEADA, vm.uiState.value.etapa)
    }

    @Test
    fun mensajesDeFallo() {
        assertEquals(true, VerificacionIdentidad.mensajeFallo(2).endsWith("te quedan 2 intentos"))
        assertEquals(true, VerificacionIdentidad.mensajeFallo(1).endsWith("te queda 1 intento"))
        assertEquals(true, "3 intentos" in VerificacionIdentidad.mensajeFallo(0))
    }
}
