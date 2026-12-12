package cl.duoc.myapplication.viewmodel

import app.cash.turbine.test
import cl.duoc.myapplication.data.avisos.FakeEstadosConocidos
import cl.duoc.myapplication.data.avisos.ResultadoRevision
import cl.duoc.myapplication.data.avisos.ResumenRevision
import cl.duoc.myapplication.data.avisos.RevisorDeTramites
import cl.duoc.myapplication.data.preferences.FakePreferenciasApp
import cl.duoc.myapplication.data.repository.AuthRepository
import cl.duoc.myapplication.data.repository.FakeProcedureRepository
import cl.duoc.myapplication.data.repository.SesionExpiradaException
import cl.duoc.myapplication.data.repository.SinConexionException
import cl.duoc.myapplication.data.session.FakeSessionManager
import cl.duoc.myapplication.model.PerfilUsuario
import cl.duoc.myapplication.model.PreferenciaTema
import cl.duoc.myapplication.model.Rol
import cl.duoc.myapplication.model.TipoCuenta
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Perfil (F3-T7): datos, preferencias y cierre de sesión. */
@OptIn(ExperimentalCoroutinesApi::class)
class PerfilViewModelTest {

    @Before fun usarDispatcherDePrueba() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun restaurarDispatcher() = Dispatchers.resetMain()

    private val cliente = PerfilUsuario("Cliente", "Demo", "11111111-1", "cliente.demo@notariax.test", Rol.CLIENTE, TipoCuenta.PERSONA)
    private val auth = mockk<AuthRepository>(relaxed = true) { coEvery { getPerfil() } returns Result.success(cliente) }
    private val preferencias = FakePreferenciasApp(visto = true)
    private val sesion = FakeSessionManager()
    private val tramites = FakeProcedureRepository()
    private val revisor = RevisorDeTramites(sesion, tramites, preferencias, FakeEstadosConocidos()) { it.size }
    private val vm by lazy { PerfilViewModel(auth, preferencias, revisor) }

    @Test
    fun muestraLosDatosDelUsuarioYLasPreferenciasGuardadas() {
        preferencias.tema.value = PreferenciaTema.CLARO
        preferencias.notificaciones.value = false

        val estado = vm.uiState.value

        assertEquals(cliente, estado.perfil)
        assertFalse(estado.cargando)
        assertEquals(PreferenciaTema.CLARO, estado.tema)
        assertFalse(estado.notificaciones)
        assertFalse(estado.desbloqueoBiometrico)
    }

    @Test
    fun cambiarPreferencias_quedaGuardado() {
        vm.onTema(PreferenciaTema.SISTEMA)
        vm.onNotificaciones(false)
        vm.onDesbloqueoBiometrico(true)

        assertEquals(PreferenciaTema.SISTEMA, preferencias.tema.value)
        assertFalse(preferencias.notificaciones.value)
        assertTrue(preferencias.desbloqueoBiometrico.value)
        assertEquals(PreferenciaTema.SISTEMA, vm.uiState.value.tema)
        assertTrue(vm.uiState.value.desbloqueoBiometrico)
    }

    @Test
    fun sinSesion_invitaAIniciarSesionSinMostrarError() {
        coEvery { auth.getPerfil() } returns Result.failure(SesionExpiradaException())

        assertTrue(vm.uiState.value.sinSesion)
        assertNull(vm.uiState.value.error)
    }

    @Test
    fun sinConexion_muestraElErrorYReintentarLoCarga() {
        coEvery { auth.getPerfil() } returns Result.failure(SinConexionException())
        assertEquals("Sin conexión con el servidor", vm.uiState.value.error)

        coEvery { auth.getPerfil() } returns Result.success(cliente)
        vm.cargarPerfil()

        assertEquals(cliente, vm.uiState.value.perfil)
        assertNull(vm.uiState.value.error)
    }

    @Test
    fun cerrarSesion_haceLogoutYAvisa_peroConservaLasPreferencias() = runTest {
        preferencias.tema.value = PreferenciaTema.CLARO

        vm.eventos.test {
            vm.onCerrarSesion()
            assertEquals(PerfilEvento.SesionCerrada, awaitItem())
        }

        coVerify(exactly = 1) { auth.logout() }
        assertNull(vm.uiState.value.perfil)
        assertTrue(vm.uiState.value.sinSesion)
        assertEquals(PreferenciaTema.CLARO, vm.uiState.value.tema)
    }

    @Test
    fun buscarNovedades_muestraElResultado() = kotlinx.coroutines.runBlocking {
        sesion.iniciarSesion("cliente.demo@notariax.test", "token", Rol.CLIENTE, "Cliente Demo")
        vm.onBuscarNovedades()
        assertEquals(revisor.mensaje(ResumenRevision(ResultadoRevision.PRIMERA_REVISION)), vm.uiState.value.mensajeNovedades)
        assertFalse(vm.uiState.value.buscandoNovedades)
    }

    @Test
    fun permisoDeAvisos_seReflejaEnElEstado() {
        vm.onPermisoAvisos(true)
        assertTrue(vm.uiState.value.faltaPermisoAvisos)
    }
}
