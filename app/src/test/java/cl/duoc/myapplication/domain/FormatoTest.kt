package cl.duoc.myapplication.domain

import cl.duoc.myapplication.data.repository.toDomain
import cl.duoc.myapplication.model.CampoFormatoResponse
import cl.duoc.myapplication.model.FormatoResponse
import cl.duoc.myapplication.model.TipoFirma
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FormatoTest {

    private fun campo(tipo: TipoCampo, obligatorio: Boolean = true, opciones: List<String> = emptyList()) =
        CampoFormato("clave", "Campo", tipo, obligatorio, opciones)

    @Test
    fun obligatorioVacio_pideCompletarlo_yOpcionalVacio_estaBien() {
        assertEquals("Completa \"Campo\"", ValidadorCampo.validar(campo(TipoCampo.TEXTO), "  "))
        assertNull(ValidadorCampo.validar(campo(TipoCampo.FECHA, obligatorio = false), ""))
    }

    @Test
    fun rut_usaElValidadorDeRut() {
        assertNull(ValidadorCampo.validar(campo(TipoCampo.RUT), "11.111.111-1"))
        assertEquals("El dígito verificador no corresponde", ValidadorCampo.validar(campo(TipoCampo.RUT), "11111111-2"))
    }

    @Test
    fun fecha_debeExistirEnElCalendario() {
        assertNull(ValidadorCampo.validar(campo(TipoCampo.FECHA), "29-02-2028"))
        assertNull(ValidadorCampo.validar(campo(TipoCampo.FECHA), "05/12/2026"))
        assertNotNull(ValidadorCampo.validar(campo(TipoCampo.FECHA), "29-02-2027"))
        assertNotNull(ValidadorCampo.validar(campo(TipoCampo.FECHA), "2026-12-05"))
        assertNotNull(ValidadorCampo.validar(campo(TipoCampo.FECHA), "mañana"))
    }

    @Test
    fun monto_soloNumerosMayoresQueCero() {
        assertNull(ValidadorCampo.validar(campo(TipoCampo.MONTO), "$350.000"))
        assertEquals("El monto debe ser mayor que 0", ValidadorCampo.validar(campo(TipoCampo.MONTO), "000"))
        assertNotNull(ValidadorCampo.validar(campo(TipoCampo.MONTO), "12,5"))
    }

    @Test
    fun seleccion_debeSerUnaDeLasOpciones() {
        val jornada = campo(TipoCampo.SELECCION, opciones = listOf("Completa", "Parcial"))
        assertNull(ValidadorCampo.validar(jornada, "Parcial"))
        assertEquals("Elige una de las opciones", ValidadorCampo.validar(jornada, "Otra"))
    }

    @Test
    fun formatearPesos_usaPuntosDeMiles() {
        assertEquals("$2.990", formatearPesos(2_990))
        assertEquals("$1.250.000", formatearPesos(1_250_000))
        assertEquals("$990", formatearPesos(990))
    }

    @Test
    fun formatoDesdeXano_completaLoQueFaltaConValoresSeguros() {
        val formato = FormatoResponse(
            id = 5, codigo = "ARRIENDO", nombre = "Contrato de arriendo", categoria = null, descripcion = null,
            tiposFirmaPermitidos = listOf("Avanzada", "NOTARIADA"), precioReferencia = 3990,
            campos = listOf(
                CampoFormatoResponse("renta", "Renta", "monto", true),
                CampoFormatoResponse(null, "Sin clave", "TEXTO", true),
                CampoFormatoResponse("duracion", null, "SELECCION", null, listOf("1 año"))
            )
        ).toDomain()

        assertEquals("5", formato.id)
        assertEquals("Otros", formato.categoria)
        assertEquals(setOf(TipoFirma.AVANZADA, TipoFirma.NOTARIADA), formato.tiposFirmaPermitidos)
        assertEquals(listOf("renta", "duracion"), formato.campos.map { it.clave })
        assertEquals(TipoCampo.MONTO, formato.campos[0].tipo)
        assertEquals("duracion", formato.campos[1].etiqueta)
        assertTrue(formato.campos[1].obligatorio)
    }

    @Test
    fun formatoSinTiposDeFirma_permiteTodos() {
        val formato = FormatoResponse(1, "X", "X", "Personal", "", null, null).toDomain()
        assertEquals(TipoFirma.entries.toSet(), formato.tiposFirmaPermitidos)
        assertTrue(formato.campos.isEmpty())
    }

    @Test
    fun coincide_buscaEnNombreDescripcionYCategoria() {
        val formato = FormatoResponse(1, "PODER", "Poder simple", "Personal", "Autoriza a otra persona", null, 0).toDomain()
        assertTrue(formato.coincide("poder"))
        assertTrue(formato.coincide("autoriza"))
        assertTrue(formato.coincide("personal"))
        assertFalse(formato.coincide("arriendo"))
    }
}
