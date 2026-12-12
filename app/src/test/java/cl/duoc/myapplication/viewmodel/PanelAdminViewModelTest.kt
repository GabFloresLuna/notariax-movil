package cl.duoc.myapplication.viewmodel

import cl.duoc.myapplication.data.repository.FakeAdminRepository
import cl.duoc.myapplication.data.repository.FakeProcedureRepository
import cl.duoc.myapplication.domain.Formato
import cl.duoc.myapplication.domain.UsuarioResumen
import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.model.Rol
import cl.duoc.myapplication.model.TipoCuenta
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
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

/** Panel de administración (F5-T4): carga las tres secciones y cada error queda en la suya. */
@OptIn(ExperimentalCoroutinesApi::class)
class PanelAdminViewModelTest {

    @Before fun usarDispatcherDePrueba() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun restaurarDispatcher() = Dispatchers.resetMain()

    private val tramite = Procedure("1", "", "Demo", TipoPersona.NATURAL, TipoFirma.SIMPLE, ProcedureStatus.ENVIADO, 0L)
    private fun formato(id: String, categoria: String, nombre: String) =
        Formato(id, "C-$id", nombre, categoria, "", emptyList(), setOf(TipoFirma.SIMPLE), 2_990)
    private val usuarios = listOf(
        UsuarioResumen("1", "Notario Demo", "notario.demo@notariax.test", Rol.NOTARIO, TipoCuenta.PERSONA),
        UsuarioResumen("2", "Cliente Demo", "cliente.demo@notariax.test", Rol.CLIENTE, TipoCuenta.PERSONA),
        UsuarioResumen("3", "Admin Demo", "admin.demo@notariax.test", Rol.ADMIN, TipoCuenta.PERSONA)
    )

    private val admin = FakeAdminRepository(Result.success(listOf(tramite)), Result.success(usuarios))
    private val procedimientos = FakeProcedureRepository(
        formatos = Result.success(listOf(formato("2", "Personal", "Poder simple"), formato("1", "Arriendo", "Contrato"), formato("3", "Personal", "Declaración")))
    )

    @Test
    fun alAbrir_cargaMetricasFormatosYUsuarios_ordenados() {
        val estado = PanelAdminViewModel(admin, procedimientos, ahora = { 0L }).uiState.value
        assertFalse(estado.cargando)
        assertEquals(1, estado.metricas?.total)
        assertEquals(listOf("Contrato", "Declaración", "Poder simple"), estado.formatos.map { it.nombre })
        assertEquals(listOf(Rol.CLIENTE, Rol.NOTARIO, Rol.ADMIN), estado.usuarios.map { it.rol })
        assertEquals(mapOf(Rol.CLIENTE to 1, Rol.NOTARIO to 1, Rol.ADMIN to 1), estado.usuariosPorRol)
    }

    @Test
    fun siFallanLasMetricas_formatosYUsuariosSeMuestranIgual() {
        admin.tramites = Result.failure(Exception("Solo el administrador puede ver este panel"))
        val estado = PanelAdminViewModel(admin, procedimientos).uiState.value
        assertNull(estado.metricas)
        assertEquals("Solo el administrador puede ver este panel", estado.errorMetricas)
        assertEquals(3, estado.formatos.size)
        assertEquals(3, estado.usuarios.size)
        assertNull(estado.errorUsuarios)
    }

    @Test
    fun recargar_conservaLoAnteriorSiAhoraFalla() {
        val vm = PanelAdminViewModel(admin, procedimientos)
        admin.usuarios = Result.failure(Exception("Sin conexión con el servidor"))
        vm.cargar()
        assertEquals(3, vm.uiState.value.usuarios.size)
        assertEquals("Sin conexión con el servidor", vm.uiState.value.errorUsuarios)
        assertEquals(2, admin.pedidos)
    }

    @Test
    fun filtrosDeUsuarios_seCombinanYSeLimpian() {
        val vm = PanelAdminViewModel(admin, procedimientos)
        vm.onFiltroRol(Rol.CLIENTE)
        assertEquals(listOf("Cliente Demo"), vm.uiState.value.usuariosVisibles.map { it.nombre })
        vm.onFiltroRol(Rol.CLIENTE) // elegirlo de nuevo lo quita
        assertNull(vm.uiState.value.filtroRol)

        vm.onBusquedaUsuario("admin")
        assertEquals(listOf("Admin Demo"), vm.uiState.value.usuariosVisibles.map { it.nombre })
        vm.onLimpiarFiltrosUsuario()
        assertEquals(3, vm.uiState.value.usuariosVisibles.size)
    }

    @Test
    fun cambiarDePestana() {
        val vm = PanelAdminViewModel(admin, procedimientos)
        vm.onPestana(PestanaAdmin.USUARIOS)
        assertEquals(PestanaAdmin.USUARIOS, vm.uiState.value.pestana)
    }
}
