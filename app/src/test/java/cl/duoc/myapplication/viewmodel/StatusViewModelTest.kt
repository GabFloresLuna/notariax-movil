package cl.duoc.myapplication.viewmodel

import cl.duoc.myapplication.data.repository.FakeProcedureRepository
import cl.duoc.myapplication.data.repository.SesionExpiradaException
import cl.duoc.myapplication.data.repository.SinConexionException
import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.ProcedureStatus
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

@OptIn(ExperimentalCoroutinesApi::class)
class StatusViewModelTest {

    @Before
    fun usarDispatcherDePrueba() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun restaurarDispatcher() {
        Dispatchers.resetMain()
    }

    private fun tramite(id: String, estado: ProcedureStatus) = Procedure(
        id = id, rut = "11111111-1", nombreCompleto = "Demo Prueba", tipoPersona = "Persona natural",
        tipoFirma = TipoFirma.SIMPLE, estado = estado, creadoEn = 0L
    )

    @Test
    fun conInternet_muestraSoloLosTramitesEnCursoDelServidor() {
        val repositorio = FakeProcedureRepository(
            remoto = Result.success(
                listOf(tramite("1", ProcedureStatus.ENVIADO), tramite("2", ProcedureStatus.APROBADO))
            )
        )

        val estado = StatusViewModel(repositorio).uiState.value

        assertEquals(listOf("1"), estado.procedures.map { it.id })
        assertFalse(estado.isLoading)
        assertNull(estado.aviso)
        assertNull(estado.errorMessage)
    }

    @Test
    fun sinInternetConListaGuardada_laMuestraConAviso() {
        val repositorio = FakeProcedureRepository(
            guardados = listOf(tramite("1", ProcedureStatus.EN_REVISION)),
            remoto = Result.failure(SinConexionException())
        )

        val estado = StatusViewModel(repositorio).uiState.value

        assertEquals(listOf("1"), estado.procedures.map { it.id })
        assertTrue(estado.aviso!!.startsWith("Sin conexión"))
        assertNull(estado.errorMessage)
    }

    @Test
    fun sinInternetYSinListaGuardada_muestraElError() {
        val repositorio = FakeProcedureRepository(remoto = Result.failure(SinConexionException()))

        val estado = StatusViewModel(repositorio).uiState.value

        assertTrue(estado.procedures.isEmpty())
        assertEquals("Sin conexión con el servidor", estado.errorMessage)
        assertFalse(estado.isLoading)
    }

    @Test
    fun sesionExpirada_noMuestraLaListaGuardada() {
        val repositorio = FakeProcedureRepository(remoto = Result.failure(SesionExpiradaException()))

        val estado = OldStatusViewModel(repositorio).uiState.value

        assertEquals("Tu sesión expiró, inicia sesión nuevamente", estado.errorMessage)
    }

    @Test
    fun historial_muestraSoloLosTramitesFinalizados() {
        val repositorio = FakeProcedureRepository(
            remoto = Result.success(
                listOf(tramite("1", ProcedureStatus.ENVIADO), tramite("2", ProcedureStatus.RECHAZADO))
            )
        )

        val estado = OldStatusViewModel(repositorio).uiState.value

        assertEquals(listOf("2"), estado.procedures.map { it.id })
    }

    @Test
    fun refrescar_conInternet_reemplazaLaListaYTerminaElIndicador() {
        val repositorio = FakeProcedureRepository(
            remoto = Result.success(listOf(tramite("1", ProcedureStatus.ENVIADO)))
        )
        val viewModel = StatusViewModel(repositorio)
        repositorio.remoto = Result.success(
            listOf(tramite("1", ProcedureStatus.ENVIADO), tramite("3", ProcedureStatus.EN_REVISION))
        )

        viewModel.refrescar()

        val estado = viewModel.uiState.value
        assertEquals(listOf("1", "3"), estado.procedures.map { it.id })
        assertFalse(estado.isRefreshing)
        assertNull(estado.aviso)
    }

    @Test
    fun refrescar_sinInternet_mantieneLaListaVisibleConAviso() {
        val repositorio = FakeProcedureRepository(
            remoto = Result.success(listOf(tramite("1", ProcedureStatus.ENVIADO)))
        )
        val viewModel = StatusViewModel(repositorio)
        repositorio.remoto = Result.failure(SinConexionException())

        viewModel.refrescar()

        val estado = viewModel.uiState.value
        assertEquals(listOf("1"), estado.procedures.map { it.id })
        assertFalse(estado.isRefreshing)
        assertTrue(estado.aviso!!.startsWith("Sin conexión"))
        assertNull(estado.errorMessage)
    }

    @Test
    fun refrescarHistorial_soloIncluyeLosFinalizados() {
        val repositorio = FakeProcedureRepository(
            remoto = Result.success(listOf(tramite("2", ProcedureStatus.APROBADO)))
        )
        val viewModel = OldStatusViewModel(repositorio)
        repositorio.remoto = Result.success(
            listOf(tramite("2", ProcedureStatus.APROBADO), tramite("4", ProcedureStatus.ENVIADO))
        )

        viewModel.refrescar()

        assertEquals(listOf("2"), viewModel.uiState.value.procedures.map { it.id })
    }
}
