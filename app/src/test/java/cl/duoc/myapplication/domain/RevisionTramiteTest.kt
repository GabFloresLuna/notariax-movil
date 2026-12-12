package cl.duoc.myapplication.domain

import cl.duoc.myapplication.model.Documento
import cl.duoc.myapplication.model.NuevaObservacion
import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.model.TipoFirma
import cl.duoc.myapplication.model.TipoPersona
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RevisionTramiteTest {

    private val persona = Procedure(
        "1", "11.111.111-1", "Cliente Demo", TipoPersona.NATURAL, TipoFirma.SIMPLE, ProcedureStatus.EN_REVISION, 0L,
        documentos = listOf(Documento(uri = "", nombre = "a.pdf"))
    )
    private val poder = Formato("2", "PODER-SIMPLE", "Poder simple", "Personal", "", emptyList(), TipoFirma.entries.toSet(), 0)

    @Test
    fun personaConFirmaSimple_verificaLoBasico() {
        assertEquals(listOf("rut", "documentos", "firma"), RevisionTramite.checklist(persona, null).map { it.id })
    }

    @Test
    fun empresaConFormatoYFirmaNotariada_agregaSusPuntos() {
        val empresa = persona.copy(tipoPersona = TipoPersona.EMPRESA, tipoFirma = TipoFirma.NOTARIADA)
        val puntos = RevisionTramite.checklist(empresa, poder)
        assertEquals(listOf("rut", "representante", "formato", "documentos", "firma", "identidad"), puntos.map { it.id })
        assertEquals("Los datos del formato «Poder simple» están completos y son coherentes", puntos[2].texto)
    }

    @Test
    fun sinDocumentos_seRevisaQueNoFalten() {
        val punto = RevisionTramite.checklist(persona.copy(documentos = emptyList()), null).first { it.id == "documentos" }
        assertEquals("No faltan documentos para este tipo de trámite", punto.texto)
    }

    @Test
    fun noSeDevuelveSinAlMenosUnaObservacionConTexto() {
        assertEquals(
            "Escribe al menos una observación para devolver el trámite",
            RevisionTramite.errorDevolucion(listOf(NuevaObservacion("  ", "a.pdf")))
        )
        assertNull(RevisionTramite.errorDevolucion(listOf(NuevaObservacion(" Falta la firma "))))
        assertEquals(
            listOf("Falta la firma"),
            RevisionTramite.validas(listOf(NuevaObservacion(" Falta la firma "), NuevaObservacion(""))).map {
                it.texto
            }
        )
    }

    @Test
    fun noSeRechazaSinMotivoNiConUnoMuyCorto() {
        assertEquals("El motivo del rechazo es obligatorio", RevisionTramite.errorRechazo(" "))
        assertEquals("Explica el motivo con al menos 10 caracteres", RevisionTramite.errorRechazo("No va"))
        assertNull(RevisionTramite.errorRechazo("Documento adulterado"))
    }
}
