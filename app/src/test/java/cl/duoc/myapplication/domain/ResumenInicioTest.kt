package cl.duoc.myapplication.domain

import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.model.TipoFirma
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ResumenInicioTest {

    private fun tramite(id: String, estado: ProcedureStatus, creado: Long?, actualizado: Long? = null) = Procedure(
        id = id, rut = "11111111-1", nombreCompleto = "Demo Prueba", tipoPersona = "Persona natural",
        tipoFirma = TipoFirma.SIMPLE, estado = estado, creadoEn = creado, actualizadoEn = actualizado
    )

    @Test
    fun todoEstadoPerteneceAUnSoloGrupo() {
        ProcedureStatus.entries.forEach { estado ->
            assertEquals(1, GrupoTramites.entries.count { estado in it.estados })
        }
    }

    @Test
    fun sinTramites_contadoresEnCeroYListasVacias() {
        val resumen = ResumenInicio.desde(emptyList())

        assertEquals(0, resumen.total)
        assertTrue(resumen.requierenAtencion.isEmpty())
        assertTrue(resumen.ultimos.isEmpty())
        assertEquals(GrupoTramites.entries.toSet(), resumen.contadores.keys)
        assertTrue(resumen.contadores.values.all { it == 0 })
    }

    @Test
    fun cuentaPorGrupoYSeparaLosQueRequierenAtencion() {
        val resumen = ResumenInicio.desde(
            listOf(
                tramite("1", ProcedureStatus.OBSERVADO, 10),
                tramite("2", ProcedureStatus.PENDIENTE_FIRMA, 20),
                tramite("3", ProcedureStatus.ENVIADO, 30),
                tramite("4", ProcedureStatus.EN_REVISION, 40),
                tramite("5", ProcedureStatus.FINALIZADO, 50),
                tramite("6", ProcedureStatus.CANCELADO, 60),
                tramite("7", ProcedureStatus.BORRADOR, 70)
            )
        )

        assertEquals(7, resumen.total)
        assertEquals(2, resumen.contadores[GrupoTramites.REQUIEREN_ACCION])
        assertEquals(2, resumen.contadores[GrupoTramites.EN_CURSO])
        assertEquals(1, resumen.contadores[GrupoTramites.BORRADORES])
        assertEquals(2, resumen.contadores[GrupoTramites.FINALIZADOS])
        assertEquals(listOf("2", "1"), resumen.requierenAtencion.map { it.id })
    }

    @Test
    fun ultimos_sonLosTresConMovimientoMasReciente() {
        val resumen = ResumenInicio.desde(
            listOf(
                tramite("viejo", ProcedureStatus.ENVIADO, creado = 1),
                tramite("actualizado", ProcedureStatus.OBSERVADO, creado = 2, actualizado = 100),
                tramite("sinFecha", ProcedureStatus.ENVIADO, creado = null),
                tramite("nuevo", ProcedureStatus.ENVIADO, creado = 50),
                tramite("medio", ProcedureStatus.ENVIADO, creado = 10)
            )
        )

        assertEquals(listOf("actualizado", "nuevo", "medio"), resumen.ultimos.map { it.id })
    }
}
