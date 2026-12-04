package cl.duoc.myapplication.viewmodel

import cl.duoc.myapplication.data.repository.FakeProcedureRepository
import cl.duoc.myapplication.data.repository.SinConexionException
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.model.ResultadoVerificacion
import cl.duoc.myapplication.model.TipoFirma
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Verificador público de documentos (F6-T1). */
@OptIn(ExperimentalCoroutinesApi::class)
class VerificadorViewModelTest {

    @Before fun usarDispatcherDePrueba() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun restaurarDispatcher() = Dispatchers.resetMain()

    private val repositorio = FakeProcedureRepository()
    private val vm by lazy { VerificadorViewModel(repositorio) }

    @Test
    fun codigoValido_yFinalizado_esDocumentoValido() {
        repositorio.respuestaVerificar = {
            Result.success(ResultadoVerificacion(it, true, ProcedureStatus.FINALIZADO, TipoFirma.SIMPLE, 1L))
        }
        vm.onCodigoChange("nx-4k7q2m")
        vm.onVerificar()

        val estado = vm.uiState.value
        assertEquals(listOf("NX-4K7Q2M"), repositorio.codigosVerificados)
        assertEquals(TipoResultado.VALIDO, estado.tipoResultado)
        assertFalse(estado.verificando)
    }

    @Test
    fun codigoDeTramiteEnRevision_noEsFinal() {
        repositorio.respuestaVerificar = { Result.success(ResultadoVerificacion(it, false, ProcedureStatus.EN_REVISION, TipoFirma.SIMPLE, 1L)) }
        vm.onCodigoChange("NX-4K7Q2M")
        vm.onVerificar()
        assertEquals(TipoResultado.NO_FINALIZADO, vm.uiState.value.tipoResultado)
    }

    @Test
    fun codigoInexistente() {
        vm.onCodigoChange("NX-4K7Q2M")
        vm.onVerificar()
        assertEquals(TipoResultado.NO_EXISTE, vm.uiState.value.tipoResultado)
    }

    @Test
    fun sinPrefijo_seAgregaNX() {
        vm.onCodigoChange("4k7q2m")
        vm.onVerificar()
        assertEquals(listOf("NX-4K7Q2M"), repositorio.codigosVerificados)
    }

    @Test
    fun formatoInvalido_oVacio_noConsultaAlServidor() {
        vm.onVerificar()
        assertEquals("Escribe el código que aparece en el documento", vm.uiState.value.errorCodigo)

        vm.onCodigoChange("NX-12")
        vm.onVerificar()
        assertEquals(VerificadorViewModel.FORMATO_INVALIDO, vm.uiState.value.errorCodigo)
        assertTrue(repositorio.codigosVerificados.isEmpty())
    }

    @Test
    fun escribir_limpiaMayusculasEspaciosYLargo() {
        vm.onCodigoChange(" nx-4k 7q2m-extra")
        assertEquals("NX-4K7Q2M", vm.uiState.value.codigo)
    }

    @Test
    fun cambiarElCodigo_borraElResultadoAnterior() {
        vm.onCodigoChange("NX-4K7Q2M")
        vm.onVerificar()
        vm.onCodigoChange("NX-4K7Q2")
        assertNull(vm.uiState.value.resultado)
    }

    @Test
    fun qrConUrl_verificaElCodigoQueTrae() {
        vm.onQrLeido("https://notariax.cl/verificar/NX-4K7Q2M")
        assertEquals(listOf("NX-4K7Q2M"), repositorio.codigosVerificados)
        assertEquals("NX-4K7Q2M", vm.uiState.value.codigo)
    }

    @Test
    fun qrAjeno_avisaSinConsultar() {
        vm.onQrLeido("https://otra-pagina.test")
        assertEquals("Ese QR no trae un código NotariaX válido", vm.uiState.value.errorCodigo)
        assertTrue(repositorio.codigosVerificados.isEmpty())
    }

    @Test
    fun sinConexion_muestraElMensaje() {
        repositorio.respuestaVerificar = { Result.failure(SinConexionException()) }
        vm.onCodigoChange("NX-4K7Q2M")
        vm.onVerificar()
        assertEquals("Sin conexión con el servidor", vm.uiState.value.errorServidor)
        assertNull(vm.uiState.value.resultado)
    }
}
