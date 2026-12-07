package cl.duoc.myapplication.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FirmaManuscritaTest {

    // Recuadro de 1000 x 400 píxeles (proporción 2,5)
    private fun firma(vararg trazos: List<Pair<Float, Float>>) =
        FirmaManuscrita.desdePixeles(trazos.toList(), 1000f, 400f, GrosorTrazo.MEDIO, ColorTinta.AZUL)

    @Test
    fun firmaVacia_seRechaza() {
        assertEquals("Dibuja tu firma para continuar", FirmaManuscrita.validar(firma()))
    }

    @Test
    fun unSoloPunto_oUnaRayaCorta_seRechazan() {
        val mensaje = "La firma es muy corta: dibuja tu firma completa, no solo un punto o una raya"
        assertEquals(mensaje, FirmaManuscrita.validar(firma(listOf(500f to 200f))))
        assertEquals(mensaje, FirmaManuscrita.validar(firma(listOf(500f to 200f, 520f to 205f))))
    }

    @Test
    fun unaFirmaDeVerdad_esValida() {
        val zigzag = listOf(100f to 300f, 300f to 100f, 500f to 300f, 700f to 100f)
        assertNull(FirmaManuscrita.validar(firma(zigzag)))
    }

    @Test
    fun variosTrazosCortos_sumanSuLargo() {
        val corto1 = listOf(100f to 200f, 220f to 200f) // 0,3 altos
        val corto2 = listOf(300f to 200f, 420f to 200f) // 0,3 altos
        val corto3 = listOf(500f to 200f, 620f to 200f)
        assertNull(FirmaManuscrita.validar(firma(corto1, corto2, corto3)))
    }

    @Test
    fun losPuntosQuedanRelativosAlRecuadro_yRecortados() {
        val f = firma(listOf(500f to 200f, 1200f to -50f))
        assertEquals(PuntoFirma(0.5f, 0.5f), f.trazos[0][0])
        assertEquals(PuntoFirma(1f, 0f), f.trazos[0][1])
        assertEquals(2.5f, f.proporcion)
    }

    @Test
    fun sinTamanoDeRecuadro_noHayFirma() {
        val f = FirmaManuscrita.desdePixeles(listOf(listOf(1f to 1f)), 0f, 0f, GrosorTrazo.FINO, ColorTinta.NEGRA)
        assertEquals("Dibuja tu firma para continuar", FirmaManuscrita.validar(f))
    }

    // --- F9-T1: cargar una firma guardada en el recuadro ---

    @Test
    fun aPixeles_conLaMismaProporcion_devuelveLosPuntosOriginales() {
        val original = listOf(100f to 300f, 300f to 100f, 900f to 350f)
        val pixeles = FirmaManuscrita.aPixeles(firma(original), 1000f, 400f)
        pixeles[0].zip(original).forEach { (obtenido, esperado) ->
            assertEquals(esperado.first, obtenido.first, 0.01f)
            assertEquals(esperado.second, obtenido.second, 0.01f)
        }
    }

    @Test
    fun aPixeles_enUnRecuadroMasAngosto_seAjustaSinDeformarYCentrada() {
        // Firma de 2,5:1 en un recuadro de 500 x 400: ocupa 500 x 200, centrada en el alto
        val pixeles = FirmaManuscrita.aPixeles(firma(listOf(0f to 0f, 1000f to 400f)), 500f, 400f)
        assertEquals(0f to 100f, pixeles[0][0])
        assertEquals(500f to 300f, pixeles[0][1])
    }

    @Test
    fun aPixeles_sinTamano_noDevuelveTrazos() {
        assertEquals(emptyList<List<Pair<Float, Float>>>(), FirmaManuscrita.aPixeles(firma(listOf(1f to 1f)), 0f, 400f))
    }

    @Test
    fun nombreFirmado_agregaLaMarcaUnaSolaVez() {
        assertEquals("Contrato (firmado).pdf", FirmaManuscrita.nombreFirmado("Contrato.pdf"))
        assertEquals("Contrato (firmado).pdf", FirmaManuscrita.nombreFirmado("Contrato (firmado).pdf"))
        assertEquals("scan (firmado).pdf", FirmaManuscrita.nombreFirmado("scan"))
    }
}
