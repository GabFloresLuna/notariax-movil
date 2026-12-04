package cl.duoc.myapplication.domain

import cl.duoc.myapplication.model.ProcedureUiState
import cl.duoc.myapplication.model.TipoFirma
import cl.duoc.myapplication.model.TipoPersona
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Contenido del PDF que NotariaX arma desde un formato (F3-T4). */
class DocumentoFormatoTest {

    private val poder = Formato(
        id = "2", codigo = "PODER-SIMPLE", nombre = "Poder simple", categoria = "Personal", descripcion = "",
        campos = listOf(
            CampoFormato("mandatario", "Nombre del mandatario", TipoCampo.TEXTO),
            CampoFormato("nota", "Nota", TipoCampo.TEXTO, obligatorio = false),
            CampoFormato("rut_mandatario", "RUT del mandatario", TipoCampo.RUT)
        ),
        tiposFirmaPermitidos = TipoFirma.entries.toSet(), precioReferencia = 2_990
    )

    private val conFormato = ProcedureUiState(
        origen = OrigenTramite.FORMATO,
        formato = poder,
        rut = "11.111.111-1",
        nombre = " Cliente ",
        apellido = "Demo",
        tipoFirma = TipoFirma.AVANZADA,
        datosFormato = mapOf("rut_mandatario" to "12.345.678-5", "mandatario" to " Mandatario Demo ", "nota" to "  ")
    )

    // 03-12-2026 15:30 UTC = 12:30 en Chile (UTC-3 en verano)
    private val ahora = Instant.parse("2026-12-03T15:30:00Z")

    @Test
    fun persona_incluyeSolicitanteYCamposEnElOrdenDelFormato() {
        val contenido = DocumentoFormato.armar(conFormato, ahora)!!

        assertEquals("Poder simple", contenido.titulo)
        assertEquals("PODER-SIMPLE", contenido.codigoFormato)
        assertEquals(listOf("Nombre" to "Cliente Demo", "RUT" to "11.111.111-1"), contenido.solicitante)
        // Sin espacios sobrantes y sin el campo opcional vacío
        assertEquals(
            listOf("Nombre del mandatario" to "Mandatario Demo", "RUT del mandatario" to "12.345.678-5"),
            contenido.campos
        )
        assertEquals("Avanzada", contenido.tipoFirma)
        assertEquals("Cliente Demo", contenido.firmante)
        assertEquals("03-12-2026 12:30", contenido.fechaGeneracion)
        assertEquals("Poder simple.pdf", contenido.nombreArchivo)
    }

    @Test
    fun empresa_firmaElRepresentante() {
        val empresa = conFormato.copy(
            tipoPersona = TipoPersona.EMPRESA, razonSocial = "Empresa Demo SpA", direccion = "Calle Ficticia 123",
            representante = "Representante Demo", nombre = "", apellido = ""
        )

        val contenido = DocumentoFormato.armar(empresa, ahora)!!

        assertEquals(listOf("Razón social", "RUT de la empresa", "Dirección", "Representante legal"), contenido.solicitante.map { it.first })
        assertEquals("Representante Demo", contenido.firmante)
    }

    @Test
    fun sinFormatoODocumentosPropios_noHayDocumentoQueArmar() {
        assertNull(DocumentoFormato.armar(conFormato.copy(origen = OrigenTramite.PROPIO), ahora))
        assertNull(DocumentoFormato.armar(conFormato.copy(formato = null), ahora))
    }

    @Test
    fun nombreArchivo_quitaCaracteresQueRompenUnaRuta() {
        assertEquals("Contrato compraventa.pdf", DocumentoFormato.nombreArchivo("Contrato / compraventa"))
        assertEquals("Documento.pdf", DocumentoFormato.nombreArchivo("  "))
    }
}
