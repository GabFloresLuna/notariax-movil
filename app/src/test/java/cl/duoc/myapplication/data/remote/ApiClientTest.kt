package cl.duoc.myapplication.data.remote

import cl.duoc.myapplication.data.session.FakeSessionManager
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ApiClientTest {

    private val servidor = MockWebServer()

    @Before
    fun iniciarServidor() {
        servidor.start()
    }

    @After
    fun detenerServidor() {
        servidor.shutdown()
    }

    @Test
    fun getProcedures_enviaElTokenSinPasarloALaFuncion() = runBlocking {
        val api = ApiClient.crear(FakeSessionManager("tok"), esDebug = false, baseUrl = servidor.url("/").toString())
        servidor.enqueue(MockResponse().setResponseCode(200).setBody("[]"))

        val tramites = api.getProcedures()

        val peticion = servidor.takeRequest()
        assertTrue(tramites.isEmpty())
        assertEquals("/procedure", peticion.path)
        assertEquals("Bearer tok", peticion.getHeader("Authorization"))
    }
}
