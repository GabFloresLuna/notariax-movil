package cl.duoc.myapplication.data.remote

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/** F7-T2: reintentos con espera creciente para 429 y 5xx. */
class ReintentoInterceptorTest {

    private val servidor = MockWebServer()
    private val esperas = mutableListOf<Long>()
    private val cliente = OkHttpClient.Builder()
        .addInterceptor(ReintentoInterceptor(esperar = { esperas += it }))
        .build()

    @Before fun iniciar() = servidor.start()

    @After fun detener() = servidor.shutdown()

    private fun llamar(post: Boolean = false): Int {
        val peticion = Request.Builder().url(servidor.url("/procedure")).apply {
            if (post) post("{}".toRequestBody("application/json".toMediaType()))
        }.build()
        return cliente.newCall(peticion).execute().use { it.code }
    }

    @Test
    fun error503_seReintentaConEsperaCreciente_hastaQueResponde() {
        servidor.enqueue(MockResponse().setResponseCode(503))
        servidor.enqueue(MockResponse().setResponseCode(503))
        servidor.enqueue(MockResponse().setResponseCode(200))

        assertEquals(200, llamar())
        assertEquals(listOf(500L, 1_000L), esperas)
        assertEquals(3, servidor.requestCount)
    }

    @Test
    fun error500Persistente_seRindeTrasTresReintentos() {
        repeat(4) { servidor.enqueue(MockResponse().setResponseCode(500)) }

        assertEquals(500, llamar())
        assertEquals(listOf(500L, 1_000L, 2_000L), esperas)
    }

    @Test
    fun error429_respetaRetryAfter_inclusoEnUnPost() {
        servidor.enqueue(MockResponse().setResponseCode(429).setHeader("Retry-After", "2"))
        servidor.enqueue(MockResponse().setResponseCode(201))

        assertEquals(201, llamar(post = true))
        assertEquals(listOf(2_000L), esperas)
    }

    @Test
    fun error500EnUnPost_noSeReintentaParaNoDuplicar() {
        servidor.enqueue(MockResponse().setResponseCode(500))

        assertEquals(500, llamar(post = true))
        assertEquals(1, servidor.requestCount)
    }

    @Test
    fun error400_noSeReintenta() {
        servidor.enqueue(MockResponse().setResponseCode(400))

        assertEquals(400, llamar())
        assertEquals(emptyList<Long>(), esperas)
    }
}
