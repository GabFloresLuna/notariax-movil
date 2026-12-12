package cl.duoc.myapplication.domain

import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.model.TipoFirma
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BandejaNotarioTest {

    private val zona = ZoneId.of("America/Santiago")
    private fun millis(dia: Int, hora: Int) = LocalDateTime.of(2026, 12, dia, hora, 0).atZone(zona).toInstant().toEpochMilli()
    private val ahora = millis(3, 10)

    private fun tramite(id: String, estado: ProcedureStatus, creado: Long?, firma: TipoFirma = TipoFirma.SIMPLE) =
        Procedure(id, "11.111.111-1", "Cliente $id", "Persona natural", firma, estado, creado)

    private val lista = listOf(
        tramite("1", ProcedureStatus.ENVIADO, millis(3, 9)),
        tramite("2", ProcedureStatus.EN_REVISION, millis(1, 9), TipoFirma.NOTARIADA),
        tramite("3", ProcedureStatus.OBSERVADO, millis(2, 23)),
        tramite("4", ProcedureStatus.ENVIADO, millis(1, 8), TipoFirma.AVANZADA)
    )

    @Test
    fun losMasAntiguosVanPrimero() {
        assertEquals(listOf("4", "2", "3", "1"), BandejaNotario.filtrar(lista, FiltroBandeja.TODOS, null).map { it.id })
    }

    @Test
    fun filtraPorEstadoYPorFirma() {
        assertEquals(listOf("4", "1"), BandejaNotario.filtrar(lista, FiltroBandeja.POR_REVISAR, null).map { it.id })
        assertEquals(listOf("4"), BandejaNotario.filtrar(lista, FiltroBandeja.POR_REVISAR, TipoFirma.AVANZADA).map { it.id })
        assertTrue(BandejaNotario.filtrar(lista, FiltroBandeja.OBSERVADOS, TipoFirma.NOTARIADA).isEmpty())
    }

    @Test
    fun resumenCuentaPorEstadoYLosRecibidosHoyEnHoraDeChile() {
        val resumen = BandejaNotario.resumen(lista, ahora, zona)
        assertEquals(ResumenBandeja(porRevisar = 2, enRevision = 1, observados = 1, recibidosHoy = 1), resumen)
    }

    @Test
    fun antiguedadEnDiasDeCalendario() {
        assertEquals(0L, BandejaNotario.diasEsperando(lista[0], ahora, zona))
        assertEquals(1L, BandejaNotario.diasEsperando(lista[2], ahora, zona)) // ayer a las 23:00 ya es "hace 1 día"
        assertEquals("Recibido hoy", BandejaNotario.textoAntiguedad(0))
        assertEquals("Hace 1 día", BandejaNotario.textoAntiguedad(1))
        assertEquals("Hace 4 días", BandejaNotario.textoAntiguedad(4))
        assertEquals("Sin fecha", BandejaNotario.textoAntiguedad(null))
    }

    @Test
    fun desdeTresDiasEsPrioritario() {
        assertFalse(BandejaNotario.esAntiguo(2))
        assertTrue(BandejaNotario.esAntiguo(3))
        assertFalse(BandejaNotario.esAntiguo(null))
    }
}
