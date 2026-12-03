// app/src/test/java/cl/duoc/myapplication/data/repository/AuthRepositoryImplTest.kt
package cl.duoc.myapplication.data.repository

import cl.duoc.myapplication.data.local.UsuarioDao
import cl.duoc.myapplication.data.local.UsuarioEntity
import cl.duoc.myapplication.data.remote.ApiService
import cl.duoc.myapplication.data.session.FakeSessionManager
import cl.duoc.myapplication.model.AuthResponse
import cl.duoc.myapplication.model.LoginRequest
import cl.duoc.myapplication.model.MeResponse
import cl.duoc.myapplication.model.Rol
import cl.duoc.myapplication.model.TipoCuenta
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import okhttp3.ResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class AuthRepositoryImplTest {

    // API y DAO simulados: no se usa internet ni Room. La sesión es una versión falsa en memoria
    private val api = mockk<ApiService>()
    private val usuarioDao = mockk<UsuarioDao>()
    private val sesion = FakeSessionManager()
    private val repository = AuthRepositoryImpl(api, usuarioDao, sesion)

    // Crea un error HTTP como el que lanza Retrofit
    private fun errorHttp(codigo: Int): HttpException {
        val respuesta = Response.error<Any>(codigo, ResponseBody.create(null, "{}"))
        return HttpException(respuesta)
    }

    @Test
    fun login_correcto_guardaLaSesionConElToken() = runBlocking {
        coEvery { api.login(LoginRequest("a@a.cl", "clave1234")) } returns AuthResponse("tok")
        // Si auth/me falla, la sesión queda abierta igual, como cliente
        coEvery { api.me() } throws errorHttp(500)

        val resultado = repository.login("a@a.cl", "clave1234")

        assertTrue(resultado.isSuccess)
        assertEquals("tok", sesion.token)
        assertEquals(Rol.CLIENTE, sesion.rol)
    }

    @Test
    fun login_guardaElRolQueEntregaAuthMe() = runBlocking {
        coEvery { api.login(any()) } returns AuthResponse("tok")
        coEvery { api.me() } returns MeResponse("notario.demo@notariax.test", 3, "Notario", "Demo", "22.222.222-2", "NOTARIO", "PERSONA")

        repository.login("notario.demo@notariax.test", "demo1234")

        assertEquals(Rol.NOTARIO, sesion.rol)
        assertEquals("Notario Demo", sesion.nombre)
    }

    @Test
    fun login_conCredencialesMalas_devuelveError() = runBlocking {
        coEvery { api.login(any()) } throws errorHttp(403)

        val resultado = repository.login("a@a.cl", "mala")

        assertEquals("Correo o contraseña incorrectos", resultado.exceptionOrNull()?.message)
        assertNull(sesion.token)
    }

    @Test
    fun registerUser_correoRepetido_devuelveError403() = runBlocking {
        coEvery { api.signup(any()) } throws errorHttp(403)

        val resultado = repository.registerUser("Ana", "Soto", "12345678-5", "a@a.cl", "clave1234")

        assertEquals("Este correo ya está registrado", resultado.exceptionOrNull()?.message)
    }

    @Test
    fun getUsuarioLogueado_tokenVencido_devuelveNull() = runBlocking {
        coEvery { usuarioDao.obtenerLogueado() } returns
            UsuarioEntity(correo = "a@a.cl", password = "", logueado = true, token = "abc")
        // El 401 lo detecta AuthInterceptor, que ya cierra la sesión; el repositorio solo devuelve null
        coEvery { api.me() } throws errorHttp(401)

        assertNull(repository.getUsuarioLogueado())
    }

    @Test
    fun getUsuarioLogueado_tokenValido_devuelveElCorreo() = runBlocking {
        coEvery { usuarioDao.obtenerLogueado() } returns
            UsuarioEntity(correo = "a@a.cl", password = "", logueado = true, token = "abc")
        coEvery { api.me() } returns MeResponse(email = "a@a.cl")

        assertEquals("a@a.cl", repository.getUsuarioLogueado())
    }

    @Test
    fun logout_cierraLaSesion() = runBlocking {
        sesion.token = "abc"

        repository.logout()

        assertNull(sesion.token)
    }

    @Test
    fun getPerfil_traeLosDatosDeAuthMe() = runBlocking {
        sesion.token = "tok"
        coEvery { api.me() } returns MeResponse(
            email = "empresa.demo@notariax.test", id = 2, name = "Empresa Demo SpA", apellidos = "",
            rut = "76123456-0", role = "CLIENTE", tipo = "EMPRESA"
        )

        val perfil = repository.getPerfil().getOrThrow()

        assertEquals("Empresa Demo SpA", perfil.nombreCompleto)
        assertEquals(TipoCuenta.EMPRESA, perfil.tipo)
        assertEquals(Rol.CLIENTE, perfil.rol)
        assertEquals("76123456-0", perfil.rut)
    }

    @Test
    fun getPerfil_rolNotario_yServidorAntiguoSinTipo() = runBlocking {
        sesion.token = "tok"
        coEvery { api.me() } returns MeResponse(email = "notario.demo@notariax.test", name = "Notario", apellidos = "Demo", role = "notario")

        val perfil = repository.getPerfil().getOrThrow()

        assertEquals(Rol.NOTARIO, perfil.rol)
        assertEquals(TipoCuenta.PERSONA, perfil.tipo)
        assertEquals("ND", perfil.iniciales)
    }

    @Test
    fun getPerfil_sinSesion_oToken401_esSesionExpirada() = runBlocking {
        assertTrue(repository.getPerfil().exceptionOrNull() is SesionExpiradaException)

        sesion.token = "tok"
        coEvery { api.me() } throws errorHttp(401)
        assertTrue(repository.getPerfil().exceptionOrNull() is SesionExpiradaException)
    }
}
