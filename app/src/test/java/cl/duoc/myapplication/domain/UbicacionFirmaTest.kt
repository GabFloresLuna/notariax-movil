package cl.duoc.myapplication.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** F9-T2: ubicación y tamaño de la firma sobre la página. */
class UbicacionFirmaTest {

    // Página A4 vertical (595 x 842) y firma de proporción 2,5
    private val pagina = 595f / 842f
    private val firma = 2.5f

    @Test
    fun elAltoSaleDelAnchoSinDeformarLaFirma() {
        val u = UbicacionFirma(0.1f, 0.1f, 0.5f)
        // 0,5 del ancho = 297,5 pt → 119 pt de alto → 119 / 842 del alto
        assertEquals(119f / 842f, u.alto(pagina, firma), 0.0001f)
    }

    @Test
    fun moverNoDejaSalirLaFirmaDeLaPagina() {
        val u = UbicacionFirma(0.5f, 0.5f, 0.3f).movida(1f, 1f, pagina, firma)

        assertEquals(0.7f, u.x, 0.0001f)
        assertEquals(1f - u.alto(pagina, firma), u.y, 0.0001f)

        val arriba = u.movida(-5f, -5f, pagina, firma)
        assertEquals(0f, arriba.x)
        assertEquals(0f, arriba.y)
    }

    @Test
    fun cambiarElTamanoMantieneElCentroYRespetaLosLimites() {
        val u = UbicacionFirma(0.4f, 0.4f, 0.2f)
        val centroX = u.x + u.ancho / 2
        val centroY = u.y + u.alto(pagina, firma) / 2

        val grande = u.conAncho(0.4f, pagina, firma)
        assertEquals(centroX, grande.x + grande.ancho / 2, 0.0001f)
        assertEquals(centroY, grande.y + grande.alto(pagina, firma) / 2, 0.0001f)

        assertEquals(UbicacionFirma.ANCHO_MAXIMO, u.conAncho(5f, pagina, firma).ancho)
        assertEquals(UbicacionFirma.ANCHO_MINIMO, u.conAncho(0f, pagina, firma).ancho)
    }

    @Test
    fun unaFirmaMuyAltaSeAchicaHastaCaberEnLaPagina() {
        // Firma casi cuadrada en una página apaisada muy baja
        val u = UbicacionFirma(0f, 0f, 0.7f).ajustada(proporcionPagina = 4f, proporcionFirma = 1f)

        assertTrue(u.alto(4f, 1f) <= 1f + 0.0001f)
    }

    @Test
    fun sobreRecuadro_quedaCentradaYApoyadaEnLaLinea() {
        // Recuadro de 220 x 44 centrado en la página A4, arriba en 600
        val u = UbicacionFirma.sobreRecuadro(187.5f, 600f, 220f, 44f, 595f, 842f, proporcionFirma = 2.5f)

        // La firma mide 110 x 44 (limita el alto): centrada en lo ancho y apoyada abajo
        assertEquals(110f / 595f, u.ancho, 0.0001f)
        assertEquals((187.5f + 55f) / 595f, u.x, 0.0001f)
        assertEquals(600f / 842f, u.y, 0.0001f)
    }
}
