package cl.duoc.myapplication.domain

import cl.duoc.myapplication.model.Documento
import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.model.TipoFirma
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** F6-T5: qué documento se sella, cuándo se puede descargar y qué dice el pie. */
class DocumentoFinalTest {

    private val pdf = Documento("demo://documento/Poder simple demo.pdf", "Poder simple demo.pdf")
    private val foto = Documento("file:///foto.jpg", "Respaldo.jpg", "image/jpeg")
    private val firma = Documento("file:///firma.png", FirmaManuscrita.NOMBRE_ARCHIVO, "image/png")

    private fun tramite(
        estado: ProcedureStatus = ProcedureStatus.FINALIZADO,
        codigo: String? = "NX-4K7Q2M",
        documentos: List<Documento> = listOf(pdf)
    ) = Procedure(
        id = "4", rut = "21212121-6", nombreCompleto = "Rosa Ficticia", tipoPersona = "Persona natural",
        tipoFirma = TipoFirma.SIMPLE, estado = estado, creadoEn = 0L, documentos = documentos,
        // 04-12-2026 15:00 UTC = 12:00 en Chile
        actualizadoEn = 1_796_396_400_000, codigoVerificacion = codigo
    )

    @Test
    fun disponible_soloFinalizadoConCodigoYDocumento() {
        assertTrue(DocumentoFinal.disponible(tramite()))
        assertFalse(DocumentoFinal.disponible(tramite(estado = ProcedureStatus.APROBADO)))
        assertFalse(DocumentoFinal.disponible(tramite(codigo = null)))
        assertFalse(DocumentoFinal.disponible(tramite(codigo = "NX-000000")))
        assertFalse(DocumentoFinal.disponible(tramite(documentos = emptyList())))
    }

    @Test
    fun principal_prefiereElPdf_yNuncaLaFirma() {
        assertEquals(pdf, DocumentoFinal.principal(tramite(documentos = listOf(firma, foto, pdf))))
        assertEquals(foto, DocumentoFinal.principal(tramite(documentos = listOf(firma, foto))))
        assertNull(DocumentoFinal.principal(tramite(documentos = listOf(firma))))
    }

    @Test
    fun nombreArchivo_llevaElCodigoYTerminaEnPdf() {
        assertEquals("NX-4K7Q2M_Poder simple demo.pdf", DocumentoFinal.nombreArchivo("NX-4K7Q2M", "Poder simple demo.pdf"))
        assertEquals("NX-4K7Q2M_Respaldo.pdf", DocumentoFinal.nombreArchivo("NX-4K7Q2M", "Respaldo.jpg"))
        assertEquals("NX-4K7Q2M_a_b.pdf", DocumentoFinal.nombreArchivo("NX-4K7Q2M", "a/b.pdf"))
    }

    @Test
    fun lineasPie_traenCodigoFechaDeChileYAvisoDeSimulacion() {
        val lineas = DocumentoFinal.lineasPie(tramite(), "NX-4K7Q2M")

        assertTrue(lineas[0].contains("NX-4K7Q2M"))
        assertEquals("Firma simple · Finalizado el 04-12-2026", lineas[1])
        assertTrue(lineas.last().startsWith("Simulación — MVP académico"))
    }

    @Test
    fun textoCompartir_noIncluyeDatosPersonales() {
        val texto = DocumentoFinal.textoCompartir("NX-4K7Q2M")

        assertTrue(texto.contains("NX-4K7Q2M"))
        assertFalse(texto.contains("Rosa"))
    }
}
