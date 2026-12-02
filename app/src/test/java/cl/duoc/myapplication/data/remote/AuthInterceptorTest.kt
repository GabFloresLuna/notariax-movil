package cl.duoc.myapplication.data.remote

import cl.duoc.myapplication.data.session.FakeSessionManager
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class AuthInterceptorTest {

    private val servidor = MockWebServer()
    private val sesion = FakeSessionManager()
    private val cliente = OkHttpClient.Builder().addInterceptor(AuthInterceptor(sesion)).build()

    @Before
    fun iniciarServidor() {
        servidor.start()
    }

    @After
    fun detenerServidor() {
        servidor.shutdown()
    }

    private fun llamar(ruta: String): Int {
        val peticion = Request.Builder().url(servidor.url(ruta)).build()
        return cliente.newCall(peticion).execute().use { it.code }
    }

    @Test
    fun conToken_agregaEncabezadoBearer() {
        sesion.token = "abc"
        servidor.enqueue(MockResponse().setResponseCode(200).setBody("[]"))

        llamar("/procedure")

        assertEquals("Bearer abc", servidor.takeRequest().getHeader("Authorization"))
    }

    @Test
    fun sinToken_enviaLaPeticionSinEncabezado() {
        servidor.enqueue(MockResponse().setResponseCode(200).setBody("[]"))

        llamar("/procedure")

        assertNull(servidor.takeRequest().getHeader("Authorization"))
    }

    @Test
    fun endpointPublico_noEnviaElToken() {
        sesion.token = "abc"
        servidor.enqueue(MockResponse().setResponseCode(200).setBody("{}"))

        llamar("/auth/login")

        assertNull(servidor.takeRequest().getHeader("Authorization"))
    }

    @Test
    fun respuesta401_cierraLaSesionYAvisa() {
        sesion.token = "vencido"
        servidor.enqueue(MockResponse().setResponseCode(401))

        val codigo = llamar("/procedure")

        assertEquals(401, codigo)
        assertNull(sesion.token)
        assertEquals(1, sesion.vecesExpirada)
        assertEquals(true, sesion.ultimoNotificar)
    }

    @Test
    fun respuesta401EnAuthMe_cierraLaSesionSinAvisar() {
        sesion.token = "vencido"
        servidor.enqueue(MockResponse().setResponseCode(401))

        llamar("/auth/me")

        assertNull(sesion.token)
        assertEquals(false, sesion.ultimoNotificar)
    }

    @Test
    fun respuesta401EnLogin_noCierraLaSesion() {
        sesion.token = "abc"
        servidor.enqueue(MockResponse().setResponseCode(401))

        llamar("/auth/login")

        assertEquals("abc", sesion.token)
        assertEquals(0, sesion.vecesExpirada)
    }
}
