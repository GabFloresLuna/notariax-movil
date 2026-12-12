package cl.duoc.myapplication.ui.format

import org.junit.Assert.assertEquals
import org.junit.Test

class FechasTest {

    // 2026-12-02 17:35 UTC = 14:35 en Santiago (verano, UTC-3)
    private val verano = 1_796_232_900_000L

    // 2026-07-01 16:00 UTC = 12:00 en Santiago (invierno, UTC-4)
    private val invierno = 1_782_921_600_000L

    @Test
    fun fechaHora_usaLaHoraDeChileEnVerano() {
        assertEquals("02-12-2026 14:35", formatearFechaHora(verano))
    }

    @Test
    fun fechaHora_usaLaHoraDeChileEnInvierno() {
        assertEquals("01-07-2026 12:00", formatearFechaHora(invierno))
    }

    @Test
    fun fecha_sinHora() {
        assertEquals("02-12-2026", formatearFecha(verano))
    }

    @Test
    fun sinFecha_muestraTextoClaro() {
        assertEquals("Sin fecha", formatearFechaHora(null))
        assertEquals("Sin fecha", formatearFecha(null))
    }
}
