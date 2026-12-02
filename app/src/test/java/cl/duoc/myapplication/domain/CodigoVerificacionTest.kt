package cl.duoc.myapplication.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class CodigoVerificacionTest {

    @Test
    fun generar_siempreTieneElFormatoNx() {
        val random = Random(42)
        repeat(200) { assertTrue(CodigoVerificacion.esValido(CodigoVerificacion.generar(random))) }
    }

    @Test
    fun generar_noUsaCaracteresConfusos() {
        val random = Random(7)
        val usados = (1..500).joinToString("") { CodigoVerificacion.generar(random).removePrefix("NX-") }
        listOf('0', 'O', '1', 'I', 'L').forEach { assertFalse("No debería usar $it", it in usados) }
    }

    @Test
    fun normalizar_aceptaLoQueEscribeLaPersona() {
        assertEquals("NX-4K7Q2M", CodigoVerificacion.normalizar(" nx-4k7q2m "))
        assertEquals("NX-4K7Q2M", CodigoVerificacion.normalizar("nx4k7q2m"))
        assertEquals("NX-4K7Q2M", CodigoVerificacion.normalizar("4K7 Q2M"))
    }

    @Test
    fun esValido_rechazaFormatosIncorrectos() {
        assertFalse(CodigoVerificacion.esValido("NX-12345"))
        assertFalse(CodigoVerificacion.esValido("NX-4K7Q2MM"))
        assertFalse(CodigoVerificacion.esValido("AB-4K7Q2M"))
        assertFalse(CodigoVerificacion.esValido("NX-4K7Q2O"))
    }
}
