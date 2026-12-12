package cl.duoc.myapplication.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

/** URL del servidor configurable por flavor: se valida antes de crear Retrofit. */
class NetworkConfigTest {

    @Test
    fun `agrega la barra final que Retrofit exige`() {
        assertEquals("https://api.notariax.test/v1/", NetworkConfig.urlServidor("https://api.notariax.test/v1"))
    }

    @Test
    fun `deja igual una URL que ya termina en barra y quita espacios`() {
        assertEquals("https://api.notariax.test/", NetworkConfig.urlServidor("  https://api.notariax.test/ "))
    }

    @Test
    fun `rechaza http sin cifrar`() {
        assertThrows(IllegalArgumentException::class.java) { NetworkConfig.urlServidor("http://api.notariax.test/") }
    }

    @Test
    fun `rechaza una URL vacia o sin dominio`() {
        assertThrows(IllegalArgumentException::class.java) { NetworkConfig.urlServidor("") }
        assertThrows(IllegalArgumentException::class.java) { NetworkConfig.urlServidor("https:///api/") }
    }
}
