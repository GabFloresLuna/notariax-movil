package cl.duoc.myapplication.viewmodel

import cl.duoc.myapplication.data.borrador.FakeBorradorLocal
import cl.duoc.myapplication.data.repository.AuthRepository
import cl.duoc.myapplication.data.repository.FakeProcedureRepository
import cl.duoc.myapplication.data.repository.SinConexionException
import cl.duoc.myapplication.data.session.FakeSessionManager
import cl.duoc.myapplication.domain.GrupoTramites
import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.model.TipoFirma
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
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
class MainViewModelTest {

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
        tipoFirma = TipoFirma.SIMPLE, estado = estado, creadoEn = id.toLong()
    )

    private fun auth(correo: String?): AuthRepository = mockk(relaxed = true) {
        coEvery { getUsuarioLogueado() } returns correo
    }

    @Test
    fun notario_veSuInicioSinCargarTramitesDeCliente() {
        val sesion = FakeSessionManager("t").apply { rol = cl.duoc.myapplication.model.Rol.NOTARIO }
        val vm = MainViewModel(auth("notario.demo@notariax.test"), FakeProcedureRepository(), sesion, FakeBorradorLocal())

        vm.cargarSesion()

        assertEquals(cl.duoc.myapplication.model.Rol.NOTARIO, vm.uiState.value.rol)
        assertEquals(0, vm.uiState.value.resumen.total)
    }

    @Test
    fun sinSesion_noCargaTramites() {
        val vm = MainViewModel(auth(null), FakeProcedureRepository(), FakeSessionManager(), FakeBorradorLocal())

        vm.cargarSesion()

        val estado = vm.uiState.value
        assertFalse(estado.estaLogueado)
        assertEquals(0, estado.resumen.total)
    }

    @Test
    fun conSesion_armaElResumenYSaludaConElInicioDelCorreo() {
        val repositorio = FakeProcedureRepository(
            remoto = Result.success(
                listOf(
                    tramite("1", ProcedureStatus.OBSERVADO),
                    tramite("2", ProcedureStatus.EN_REVISION),
                    tramite("3", ProcedureStatus.FINALIZADO)
                )
            )
        )
        val vm = MainViewModel(auth("ana.prueba@notariax.test"), repositorio, FakeSessionManager("t"), FakeBorradorLocal())

        vm.cargarSesion()

        val estado = vm.uiState.value
        assertTrue(estado.estaLogueado)
        assertEquals("ana.prueba", estado.nombreUsuario)
        assertEquals(3, estado.resumen.total)
        assertEquals(listOf("1"), estado.resumen.requierenAtencion.map { it.id })
        assertEquals(1, estado.resumen.contadores[GrupoTramites.FINALIZADOS])
        assertFalse(estado.isLoading)
        assertNull(estado.errorMessage)
    }

    @Test
    fun conSesionYSinTramites_resumenVacioSinError() {
        val vm = MainViewModel(auth("ana@notariax.test"), FakeProcedureRepository(), FakeSessionManager("t"), FakeBorradorLocal())

        vm.cargarSesion()

        val estado = vm.uiState.value
        assertTrue(estado.estaLogueado)
        assertEquals(0, estado.resumen.total)
        assertNull(estado.errorMessage)
    }

    @Test
    fun sinInternetConListaGuardada_muestraElResumenGuardadoConAviso() {
        val repositorio = FakeProcedureRepository(
            guardados = listOf(tramite("5", ProcedureStatus.PENDIENTE_FIRMA)),
            remoto = Result.failure(SinConexionException())
        )
        val vm = MainViewModel(auth("ana@notariax.test"), repositorio, FakeSessionManager("t"), FakeBorradorLocal())

        vm.cargarSesion()

        val estado = vm.uiState.value
        assertEquals(1, estado.resumen.total)
        assertTrue(estado.aviso!!.contains("Sin conexión"))
    }

    @Test
    fun cerrarSesion_limpiaElEstado() {
        val auth = auth("ana@notariax.test")
        val vm = MainViewModel(
            auth,
            FakeProcedureRepository(remoto = Result.success(listOf(tramite("1", ProcedureStatus.ENVIADO)))),
            FakeSessionManager("t"),
            FakeBorradorLocal()
        )
        vm.cargarSesion()

        vm.onLogoutClick()

        coVerify { auth.logout() }
        assertFalse(vm.uiState.value.estaLogueado)
        assertEquals(0, vm.uiState.value.resumen.total)
    }
}
