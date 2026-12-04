package cl.duoc.myapplication.data.repository

import com.google.gson.JsonSyntaxException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.SocketTimeoutException

/** F7-T2: nunca se muestra un detalle técnico; los errores conocidos llevan su mensaje. */
class MensajesDeErrorTest {

    @Test
    fun mensajesEscritosPorLaApp_pasanTalCual() {
        assertEquals("Este correo ya está registrado", mensajeParaUsuario(Exception("Este correo ya está registrado")))
        assertEquals(SinPermisoException().message, mensajeParaUsuario(SinPermisoException()))
        assertEquals("No se pudo descargar el documento (500)", mensajeParaUsuario(IOException("No se pudo descargar el documento (500)")))
    }

    @Test
    fun erroresTecnicos_seReemplazanPorUnTextoComprensible() {
        assertEquals("No se pudo cargar", mensajeParaUsuario(JsonSyntaxException("Expected BEGIN_OBJECT but was STRING"), "No se pudo cargar"))
        assertEquals("Ocurrió un error inesperado. Intenta de nuevo", mensajeParaUsuario(NullPointerException("x was null")))
        assertEquals("Ocurrió un error inesperado. Intenta de nuevo", mensajeParaUsuario(null))
    }

    @Test
    fun erroresDeRed_seMuestranComoSinConexion() {
        assertEquals("Sin conexión con el servidor", mensajeParaUsuario(SocketTimeoutException("timeout")))
    }

    @Test
    fun codigosHttpComunes_tienenSuError() {
        assertTrue(errorHttpComun(401) is SesionExpiradaException)
        assertTrue(errorHttpComun(429) is DemasiadasSolicitudesException)
        assertTrue(errorHttpComun(503) is ServidorNoDisponibleException)
        assertEquals(null, errorHttpComun(400))
    }

    @Test
    fun soloRedYServidor_sonReintentables() {
        assertTrue(esReintentable(SinConexionException()))
        assertTrue(esReintentable(ServidorNoDisponibleException()))
        assertFalse(esReintentable(SinPermisoException()))
        assertFalse(esReintentable(Exception("Motivo inválido")))
    }
}
