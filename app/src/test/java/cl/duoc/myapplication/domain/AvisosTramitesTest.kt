package cl.duoc.myapplication.domain

import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.model.TipoFirma
import cl.duoc.myapplication.model.TipoPersona
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Detección de cambios de estado para las notificaciones (F6-T2). */
class AvisosTramitesTest {

    private fun t(id: String, estado: ProcedureStatus, codigo: String? = null) =
        Procedure(id, "", "Demo", TipoPersona.NATURAL, TipoFirma.SIMPLE, estado, 0L, codigoVerificacion = codigo)

    @Test
    fun laPrimeraRevision_noAvisaNada() {
        assertTrue(AvisosTramites.detectar(null, listOf(t("1", ProcedureStatus.OBSERVADO))).isEmpty())
    }

    @Test
    fun avisaSoloLosCambiosQueHaceElNotario() {
        val antes = mapOf(
            "1" to ProcedureStatus.ENVIADO, // → observado: avisa
            "2" to ProcedureStatus.EN_REVISION, // → finalizado: avisa
            "3" to ProcedureStatus.ENVIADO, // sigue igual: no
            "4" to ProcedureStatus.ENVIADO // → cancelado por el propio cliente: no
        )
        val ahora = listOf(
            t("1", ProcedureStatus.OBSERVADO),
            t("2", ProcedureStatus.FINALIZADO, "NX-4K7Q2M"),
            t("3", ProcedureStatus.ENVIADO),
            t("4", ProcedureStatus.CANCELADO),
            t("5", ProcedureStatus.ENVIADO) // nuevo: no
        )

        val avisos = AvisosTramites.detectar(antes, ahora)

        assertEquals(listOf("1", "2"), avisos.map { it.tramiteId })
        assertEquals("Trámite observado", avisos[0].titulo)
        assertEquals("Tu trámite N.º 2 fue aprobado y finalizado. Código de verificación NX-4K7Q2M.", avisos[1].texto)
    }

    @Test
    fun mensajesDeCadaEstado() {
        assertTrue("rechazado" in AvisosTramites.aviso(t("7", ProcedureStatus.RECHAZADO)).texto)
        assertTrue("en revisión" in AvisosTramites.aviso(t("7", ProcedureStatus.EN_REVISION)).texto)
        assertEquals("Tu trámite N.º 7 fue aprobado y finalizado.", AvisosTramites.aviso(t("7", ProcedureStatus.FINALIZADO)).texto)
    }

    @Test
    fun laFotoSeGuardaYSeLeeComoTexto() {
        val foto = mapOf("1" to ProcedureStatus.ENVIADO, "12" to ProcedureStatus.OBSERVADO)
        val texto = AvisosTramites.codificar(foto)
        assertEquals("1:ENVIADO;12:OBSERVADO", texto)
        assertEquals(foto, AvisosTramites.decodificar(texto))
        // Lo dañado o desconocido se ignora
        assertEquals(mapOf("1" to ProcedureStatus.ENVIADO), AvisosTramites.decodificar("1:ENVIADO;x;2:NO_EXISTE"))
        assertEquals(emptyMap<String, ProcedureStatus>(), AvisosTramites.decodificar(""))
    }
}
