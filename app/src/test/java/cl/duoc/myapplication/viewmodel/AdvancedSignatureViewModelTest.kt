package cl.duoc.myapplication.viewmodel

import cl.duoc.myapplication.data.firma.MockProveedorFirma
import cl.duoc.myapplication.domain.ResultadoFirmaAvanzada
import cl.duoc.myapplication.model.EstadoEToken
import cl.duoc.myapplication.model.MecanismoFirma
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Firma avanzada (F4-T2) con el proveedor simulado y tiempo virtual. */
@OptIn(ExperimentalCoroutinesApi::class)
class AdvancedSignatureViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before fun usarDispatcherDePrueba() = Dispatchers.setMain(dispatcher)

    @After fun restaurarDispatcher() = Dispatchers.resetMain()

    // El proveedor usa el reloj virtual de la prueba: las pausas y la confirmación no esperan de verdad
    private fun TestScope.nuevoViewModel(): AdvancedSignatureViewModel {
        val proveedor = MockProveedorFirma(
            ahora = { testScheduler.currentTime },
            pausa = { delay(it) },
            generarCodigo = { "482-913" }
        )
        return AdvancedSignatureViewModel(proveedor).also { advanceUntilIdle() }
    }

    @Test
    fun alAbrir_cargaLosCertificados_yEligeElPrimeroVigente() = runTest(dispatcher) {
        val vm = nuevoViewModel()
        val estado = vm.uiState.value
        assertFalse(estado.cargandoCertificados)
        assertEquals(3, estado.certificados.size)
        assertEquals("cert-cliente", estado.certificadoId)
        assertEquals(MecanismoFirma.CERTIFICADO, estado.mecanismo)
    }

    @Test
    fun sinVerificar_noSePuedeFirmar() = runTest(dispatcher) {
        val vm = nuevoViewModel()
        assertFalse(vm.validarVerificacion())
        assertEquals("Primero verifica tu certificado con el PIN", vm.uiState.value.errorMessage)
    }

    @Test
    fun pinIncompleto_avisaSinLlamarAlProveedor() = runTest(dispatcher) {
        val vm = nuevoViewModel()
        vm.onPinChange("12")
        vm.onVerificarCertificado()
        assertEquals("Ingresa el PIN de 4 dígitos", vm.uiState.value.errorPin)
        assertFalse(vm.uiState.value.isVerificando)
    }

    @Test
    fun pinCorrecto_verificaYPermiteFirmar() = runTest(dispatcher) {
        val vm = nuevoViewModel()
        vm.onPinChange("1234")
        vm.onVerificarCertificado()
        runCurrent()
        assertTrue(vm.uiState.value.isVerificando)

        advanceUntilIdle()
        assertTrue(vm.uiState.value.verificacionExitosa)
        assertTrue(vm.validarVerificacion())
        assertEquals("Certificado digital (simulado)", vm.mecanismoFirmado())
    }

    @Test
    fun pinIncorrecto_muestraIntentosYBorraElPin() = runTest(dispatcher) {
        val vm = nuevoViewModel()
        vm.onPinChange("9999")
        vm.onVerificarCertificado()
        advanceUntilIdle()
        val estado = vm.uiState.value
        assertEquals(ResultadoFirmaAvanzada.PinIncorrecto(2), estado.resultado)
        assertEquals("PIN incorrecto. Te quedan 2 intentos", estado.mensajeFallo)
        assertEquals("", estado.pin)
        assertFalse(estado.verificacionExitosa)
    }

    @Test
    fun certificadoVencido_avisa() = runTest(dispatcher) {
        val vm = nuevoViewModel()
        vm.onCertificadoElegido("cert-vencido")
        vm.onPinChange("1234")
        vm.onVerificarCertificado()
        advanceUntilIdle()
        assertEquals(ResultadoFirmaAvanzada.CertificadoVencido, vm.uiState.value.resultado)
    }

    @Test
    fun eToken_muestraElCodigo_cuentaHaciaAtras_yElComputadorConfirma() = runTest(dispatcher) {
        val vm = nuevoViewModel()
        vm.onMecanismoChange(MecanismoFirma.E_TOKEN)
        vm.onGenerarCodigo()
        advanceTimeBy(MockProveedorFirma.PAUSA_CORTA_MS + 1)
        assertEquals(EstadoEToken.ESPERANDO, vm.uiState.value.estadoEToken)
        assertEquals("482-913", vm.uiState.value.vinculacion?.codigo)

        advanceTimeBy(3_000)
        assertEquals(57, vm.uiState.value.segundosRestantes)

        advanceUntilIdle() // el simulador confirma a los 7 s
        val estado = vm.uiState.value
        assertEquals(EstadoEToken.CONFIRMADO, estado.estadoEToken)
        assertTrue(estado.verificacionExitosa)
        assertEquals("E-token (simulado)", vm.mecanismoFirmado())
    }

    @Test
    fun eToken_sinConfirmar_expiraPorTiempo() = runTest(dispatcher) {
        // Proveedor que nunca confirma: el código expira al terminar la cuenta regresiva
        val proveedor = MockProveedorFirma(
            ahora = { testScheduler.currentTime }, pausa = { delay(it) }, confirmaTrasMs = Long.MAX_VALUE
        )
        val vm = AdvancedSignatureViewModel(proveedor)
        advanceUntilIdle()
        vm.onMecanismoChange(MecanismoFirma.E_TOKEN)
        vm.onGenerarCodigo()
        advanceUntilIdle()
        val estado = vm.uiState.value
        assertEquals(EstadoEToken.EXPIRADO, estado.estadoEToken)
        assertEquals(ResultadoFirmaAvanzada.TiempoAgotado, estado.resultado)
        assertFalse(vm.validarVerificacion())
        assertEquals("Primero confirma el e-token en tu computador", vm.uiState.value.errorMessage)
    }

    @Test
    fun eToken_simularTiempoAgotado_yGenerarOtroCodigo() = runTest(dispatcher) {
        val vm = nuevoViewModel()
        vm.onMecanismoChange(MecanismoFirma.E_TOKEN)
        vm.onGenerarCodigo()
        advanceTimeBy(2_000)
        vm.onSimularTiempoAgotado()
        assertEquals(EstadoEToken.EXPIRADO, vm.uiState.value.estadoEToken)
        assertEquals(ResultadoFirmaAvanzada.TiempoAgotado, vm.uiState.value.resultado)

        vm.onGenerarCodigo()
        runCurrent()
        assertNull(vm.uiState.value.resultado)
        advanceUntilIdle()
        assertEquals(EstadoEToken.CONFIRMADO, vm.uiState.value.estadoEToken)
    }

    @Test
    fun cambiarDeMecanismo_cancelaLaVinculacion_yReiniciaElResultado() = runTest(dispatcher) {
        val vm = nuevoViewModel()
        vm.onMecanismoChange(MecanismoFirma.E_TOKEN)
        vm.onGenerarCodigo()
        advanceTimeBy(2_000)
        vm.onMecanismoChange(MecanismoFirma.ADQUIRIR)
        advanceUntilIdle()
        val estado = vm.uiState.value
        assertEquals(EstadoEToken.SIN_CODIGO, estado.estadoEToken)
        assertNull(estado.resultado)
    }

    @Test
    fun adquirir_simularCompra_permiteFirmar() = runTest(dispatcher) {
        val vm = nuevoViewModel()
        vm.onMecanismoChange(MecanismoFirma.ADQUIRIR)
        assertFalse(vm.validarVerificacion())
        assertEquals("Primero simula la compra de la firma", vm.uiState.value.errorMessage)

        vm.onSimularCompra()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.verificacionExitosa)
        assertEquals("Adquirir firma electrónica avanzada (simulado)", vm.mecanismoFirmado())
    }
}
