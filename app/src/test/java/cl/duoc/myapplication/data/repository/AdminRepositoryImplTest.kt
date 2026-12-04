package cl.duoc.myapplication.data.repository

import cl.duoc.myapplication.data.remote.ApiService
import cl.duoc.myapplication.data.session.FakeSessionManager
import cl.duoc.myapplication.model.ProcedureResponse
import cl.duoc.myapplication.model.Rol
import cl.duoc.myapplication.model.TipoCuenta
import cl.duoc.myapplication.model.UsuarioAdminResponse
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

/** Panel de administración contra Xano (F5-T4): mapeo de datos y mensajes de error. */
class AdminRepositoryImplTest {

    private val api = mockk<ApiService>()
    private val sesion = FakeSessionManager().apply { token = "abc" }
    private val repositorio = AdminRepositoryImpl(api, sesion)

    private fun http(codigo: Int) = HttpException(Response.error<Any>(codigo, "{}".toResponseBody(null)))

    @Test
    fun usuarios_seMapeanSinDatosSensibles() = runBlocking {
        coEvery { api.getUsuariosAdmin() } returns listOf(
            UsuarioAdminResponse(4, "Empresa Demo SpA", "", "empresa.demo@notariax.test", "cliente", "EMPRESA"),
            UsuarioAdminResponse(7, null, null, "notario.demo@notariax.test", "NOTARIO", null)
        )

        val usuarios = repositorio.getUsuarios().getOrThrow()

        assertEquals("Empresa Demo SpA", usuarios[0].nombre)
        assertEquals(Rol.CLIENTE, usuarios[0].rol)
        assertEquals(TipoCuenta.EMPRESA, usuarios[0].tipo)
        assertEquals("notario.demo@notariax.test", usuarios[1].nombre) // sin nombre, se muestra el correo
        assertEquals(Rol.NOTARIO, usuarios[1].rol)
    }

    @Test
    fun tramites_seMapeanComoEnLaLista() = runBlocking {
        coEvery { api.getTramitesAdmin() } returns listOf(
            ProcedureResponse(
                id = 3, createdAt = 1L, rut = "11.111.111-1", nombreCompleto = "Cliente Demo", tipoPersona = "Persona natural",
                tipoFirma = "Notariada", estado = "FINALIZADO", direccion = null, representante = null, mecanismoFirma = null
            )
        )

        val tramite = repositorio.getTodosLosTramites().getOrThrow().single()

        assertEquals("3", tramite.id)
        assertEquals(cl.duoc.myapplication.model.ProcedureStatus.FINALIZADO, tramite.estado)
    }

    @Test
    fun errores_conMensajesComprensibles() = runBlocking {
        coEvery { api.getTramitesAdmin() } throws http(404)
        assertEquals(AdminRepositoryImpl.SIN_ENDPOINT, repositorio.getTodosLosTramites().exceptionOrNull()?.message)

        coEvery { api.getTramitesAdmin() } throws http(403)
        assertEquals(AdminRepositoryImpl.SOLO_ADMIN, repositorio.getTodosLosTramites().exceptionOrNull()?.message)

        coEvery { api.getUsuariosAdmin() } throws http(401)
        assertTrue(repositorio.getUsuarios().exceptionOrNull() is SesionExpiradaException)

        coEvery { api.getUsuariosAdmin() } throws IOException()
        assertTrue(repositorio.getUsuarios().exceptionOrNull() is SinConexionException)
    }

    @Test
    fun sinSesion_noLlamaAlServidor() = runBlocking {
        sesion.token = null
        assertTrue(repositorio.getUsuarios().exceptionOrNull() is SesionExpiradaException)
    }
}
