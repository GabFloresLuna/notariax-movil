package cl.duoc.myapplication.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ValidadorArchivosTest {

    private val mb = 1024L * 1024

    @Test
    fun pdfJpgYPng_bajoElLimite_sonValidos() {
        assertNull(ValidadorArchivos.validar("a.pdf", "application/pdf", 1 * mb))
        assertNull(ValidadorArchivos.validar("b.jpg", "image/jpeg", 5 * mb))
        assertNull(ValidadorArchivos.validar("c.png", "image/png", null))
    }

    @Test
    fun sinTipoInformado_seDeduceDeLaExtension() {
        assertEquals("application/pdf", ValidadorArchivos.tipoDe("hoja.PDF", null))
        assertEquals("image/jpeg", ValidadorArchivos.tipoDe("foto.jpeg", "application/octet-stream"))
    }

    @Test
    fun otroTipo_seRechazaConElNombre() {
        assertEquals("\"carta.docx\" no es PDF, JPG ni PNG", ValidadorArchivos.validar("carta.docx", "application/msword", mb))
        assertEquals("\"anim.gif\" no es PDF, JPG ni PNG", ValidadorArchivos.validar("anim.gif", "image/gif", mb))
    }

    @Test
    fun masDe5Mb_seRechazaIndicandoElPeso() {
        assertEquals(
            "\"grande.pdf\" pesa 7,5 MB; el máximo es 5 MB",
            ValidadorArchivos.validar("grande.pdf", "application/pdf", 7 * mb + mb / 2)
        )
    }

    @Test
    fun archivoVacio_seRechaza() {
        assertEquals("\"vacio.pdf\" está vacío", ValidadorArchivos.validar("vacio.pdf", "application/pdf", 0))
    }

    @Test
    fun cantidad_maximo3PorTramite() {
        assertNull(ValidadorArchivos.validarCantidad(2, 1))
        assertEquals("Puedes adjuntar hasta 3 documentos por trámite", ValidadorArchivos.validarCantidad(3, 1))
        assertEquals("Puedes adjuntar hasta 3 documentos por trámite", ValidadorArchivos.validarCantidad(0, 4))
    }

    @Test
    fun factorDeReduccion_dejaLaFotoCercaDe2048() {
        assertEquals(1, ValidadorArchivos.factorDeReduccion(1600, 1200))
        assertEquals(1, ValidadorArchivos.factorDeReduccion(4000, 3000)) // 4000/2 = 2000 < 2048: se ajusta después
        assertEquals(2, ValidadorArchivos.factorDeReduccion(4096, 3072))
        assertEquals(4, ValidadorArchivos.factorDeReduccion(3000, 8192))
    }
}
