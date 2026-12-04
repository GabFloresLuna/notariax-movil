package cl.duoc.myapplication.demo

import cl.duoc.myapplication.data.repository.AdminRepositoryImpl
import cl.duoc.myapplication.model.Rol
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Panel de administración en la demo (F5-T4): solo el admin, sin claves ni RUT. */
class DemoAdminTest {

    private val sesion = DemoSessionManager()
    private val auth = DemoAuthRepository(sesion)
    private val tramites = DemoProcedureRepository(sesion, esperaMs = 0)
    private val admin = DemoAdminRepository(sesion, tramites, auth, esperaMs = 0)

    private fun entrarComo(usuario: String) = runBlocking {
        auth.login("$usuario.demo@notariax.test", DemoData.PASSWORD_DEMO)
    }

    @Test
    fun elAdmin_veTodosLosTramitesYLasCuatroCuentas() = runBlocking {
        entrarComo("admin")
        assertEquals(15, admin.getTodosLosTramites().getOrThrow().size)
        val usuarios = admin.getUsuarios().getOrThrow()
        assertEquals(4, usuarios.size)
        assertEquals(setOf(Rol.CLIENTE, Rol.NOTARIO, Rol.ADMIN), usuarios.map { it.rol }.toSet())
        assertTrue(usuarios.all { it.correo.endsWith("@notariax.test") })
    }

    @Test
    fun unaCuentaRegistrada_apareceComoCliente() = runBlocking {
        auth.registerUser("Nueva", "Demo", DemoData.rut(30303030), "nueva.demo@notariax.test", "demo1234")
        entrarComo("admin")
        val nueva = admin.getUsuarios().getOrThrow().single { it.correo == "nueva.demo@notariax.test" }
        assertEquals("Nueva Demo", nueva.nombre)
        assertEquals(Rol.CLIENTE, nueva.rol)
    }

    @Test
    fun clienteONotario_noPuedenVerElPanel() = runBlocking {
        entrarComo("cliente")
        assertEquals(AdminRepositoryImpl.SOLO_ADMIN, admin.getTodosLosTramites().exceptionOrNull()?.message)
        entrarComo("notario")
        assertEquals(AdminRepositoryImpl.SOLO_ADMIN, admin.getUsuarios().exceptionOrNull()?.message)
    }
}
