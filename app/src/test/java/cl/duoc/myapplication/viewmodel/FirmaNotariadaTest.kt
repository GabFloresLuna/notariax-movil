package cl.duoc.myapplication.viewmodel

import cl.duoc.myapplication.data.archivos.FakeArchivos
import cl.duoc.myapplication.data.borrador.FakeBorradorLocal
import cl.duoc.myapplication.data.repository.FakeProcedureRepository
import cl.duoc.myapplication.domain.CampoFormato
import cl.duoc.myapplication.domain.Formato
import cl.duoc.myapplication.domain.TipoCampo
import cl.duoc.myapplication.model.MecanismoFirma
import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.model.TipoFirma
import cl.duoc.myapplication.model.TipoPersona
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Firma notariada (F4-T3): solo se firma con la identidad validada y queda registrado en el trámite. */
@OptIn(ExperimentalCoroutinesApi::class)
class FirmaNotariadaTest {

    @Before fun usarDispatcherDePrueba() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun restaurarDispatcher() = Dispatchers.resetMain()

    private val poder = Formato(
        id = "2", codigo = "PODER-SIMPLE", nombre = "Poder simple", categoria = "Personal", descripcion = "",
        campos = listOf(CampoFormato("mandatario", "Nombre del mandatario", TipoCampo.TEXTO)),
        tiposFirmaPermitidos = TipoFirma.entries.toSet(), precioReferencia = 2_990
    )
    private val repositorio = FakeProcedureRepository(formatos = Result.success(listOf(poder))).apply {
        respuestaEnviarBorrador = Result.success(
            Procedure("50", "11.111.111-1", "Cliente Demo", TipoPersona.NATURAL, TipoFirma.NOTARIADA, ProcedureStatus.ENVIADO, 0L)
        )
    }
    private val vm by lazy { NewProcedureViewModel(repositorio, FakeArchivos(), FakeBorradorLocal(), ahora = { 1_000L }) }

    private fun prepararNotariada(tipo: TipoFirma = TipoFirma.NOTARIADA) {
        vm.onFormatoElegido(poder)
        vm.onContinuar()
        vm.onRutChange("11.111.111-1")
        vm.onNombreChange("Cliente")
        vm.onApellidoChange("Demo")
        vm.onCampoFormatoChange("mandatario", "Mandatario Demo")
        vm.onContinuar()
        vm.onTipoFirmaChange(tipo)
    }

    @Test
    fun sinValidarLaIdentidad_noSeFirma() {
        prepararNotariada()
        vm.onFirmaCompletada(MecanismoFirma.MANUSCRITA)

        assertEquals("Primero valida tu identidad para la firma notariada", vm.uiState.value.errorMessage)
        assertTrue(repositorio.borradoresEnviados.isEmpty())
        assertTrue(repositorio.creados.isEmpty())
        assertFalse(vm.uiState.value.isSuccess)
    }

    @Test
    fun conLaIdentidadValidada_seEnvia_yQuedaRegistradaEnElMecanismo() {
        prepararNotariada()
        vm.onIdentidadVerificada()
        vm.onFirmaCompletada(MecanismoFirma.MANUSCRITA)

        val (_, _, mecanismo) = repositorio.borradoresEnviados.single()
        assertEquals(MecanismoFirma.MANUSCRITA_CON_IDENTIDAD, mecanismo)
        assertTrue(vm.uiState.value.isSuccess)
        // F4-T4: el comprobante muestra el trámite tal como lo devolvió el servidor
        assertEquals("50", vm.uiState.value.tramiteEnviado?.id)
    }

    @Test
    fun cambiarElTipoDeFirma_obligaAValidarDeNuevo() {
        prepararNotariada()
        vm.onIdentidadVerificada()
        vm.onTipoFirmaChange(TipoFirma.SIMPLE)
        vm.onTipoFirmaChange(TipoFirma.NOTARIADA)

        assertFalse(vm.uiState.value.identidadVerificada)
    }

    @Test
    fun laFirmaSimple_noPideIdentidad_niCambiaElMecanismo() {
        prepararNotariada(TipoFirma.SIMPLE)
        vm.onFirmaCompletada(MecanismoFirma.MANUSCRITA)

        val (_, _, mecanismo) = repositorio.borradoresEnviados.single()
        assertEquals(MecanismoFirma.MANUSCRITA, mecanismo)
    }
}
