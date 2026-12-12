package cl.duoc.myapplication.domain

import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.model.Rol
import cl.duoc.myapplication.model.TipoCuenta
import cl.duoc.myapplication.model.TipoFirma
import cl.duoc.myapplication.model.TipoPersona
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Métricas y filtros del panel de administración (F5-T4). */
class PanelAdminTest {

    private val hora = 60L * 60 * 1000
    private val dia = 24 * hora
    private val ahora = 100 * dia

    private fun t(id: Int, estado: ProcedureStatus, firma: TipoFirma = TipoFirma.SIMPLE, creadoHaceDias: Long = 1, duracionH: Long = 1) =
        Procedure(
            id = id.toString(), rut = "", nombreCompleto = "Demo $id", tipoPersona = TipoPersona.NATURAL,
            tipoFirma = firma, estado = estado, creadoEn = ahora - creadoHaceDias * dia,
            actualizadoEn = ahora - creadoHaceDias * dia + duracionH * hora
        )

    private val tramites = listOf(
        t(1, ProcedureStatus.BORRADOR),
        t(2, ProcedureStatus.ENVIADO, TipoFirma.AVANZADA),
        t(3, ProcedureStatus.EN_REVISION, TipoFirma.NOTARIADA),
        t(4, ProcedureStatus.OBSERVADO),
        t(5, ProcedureStatus.FINALIZADO, TipoFirma.SIMPLE, creadoHaceDias = 10, duracionH = 24),
        t(6, ProcedureStatus.FINALIZADO, TipoFirma.NOTARIADA, creadoHaceDias = 20, duracionH = 48),
        t(7, ProcedureStatus.RECHAZADO, creadoHaceDias = 30),
        t(8, ProcedureStatus.CANCELADO, creadoHaceDias = 8)
    )

    @Test
    fun cuentaPorEstado_yLosNueveEstadosAparecen() {
        val m = PanelAdmin.metricas(tramites, ahora)
        assertEquals(8, m.total)
        assertEquals(ProcedureStatus.entries.toList(), m.porEstado.keys.toList())
        assertEquals(0, m.porEstado[ProcedureStatus.PENDIENTE_FIRMA])
        assertEquals(2, m.porEstado[ProcedureStatus.FINALIZADO])
        assertEquals(2, m.pendientesNotario)
        assertEquals(1, m.observados)
        assertEquals(2, m.finalizados)
    }

    @Test
    fun porTipoDeFirma_noCuentaLosBorradores() {
        val m = PanelAdmin.metricas(tramites, ahora)
        // 7 firmados: simple (4, 5, 7, 8), avanzada (2), notariada (3, 6)
        assertEquals(mapOf(TipoFirma.SIMPLE to 4, TipoFirma.AVANZADA to 1, TipoFirma.NOTARIADA to 2), m.porTipoFirma)
    }

    @Test
    fun rendimiento_semana_tasa_promedio_yMonto() {
        val m = PanelAdmin.metricas(tramites, ahora)
        assertEquals(4, m.creadosUltimaSemana) // los creados hace 1 día
        assertEquals(50, m.tasaFinalizacion) // 2 finalizados de 4 cerrados
        assertEquals(36.0, m.horasPromedioCierre!!, 0.001) // (24 + 48) / 2
        assertEquals(2_990 + 6_990, m.montoReferencial)
    }

    @Test
    fun sinTramites_noHayDivisionPorCero() {
        val m = PanelAdmin.metricas(emptyList(), ahora)
        assertEquals(0, m.total)
        assertNull(m.tasaFinalizacion)
        assertNull(m.horasPromedioCierre)
        assertEquals(0, m.montoReferencial)
    }

    @Test
    fun formatearDuracion() {
        assertEquals("Sin datos", PanelAdmin.formatearDuracion(null))
        assertEquals("18 h", PanelAdmin.formatearDuracion(18.2))
        assertEquals("2 días", PanelAdmin.formatearDuracion(48.0))
        assertEquals("2,5 días", PanelAdmin.formatearDuracion(60.0))
    }

    @Test
    fun filtrarUsuarios_porTextoYRol() {
        val usuarios = listOf(
            UsuarioResumen("1", "Cliente Demo", "cliente.demo@notariax.test", Rol.CLIENTE, TipoCuenta.PERSONA),
            UsuarioResumen("2", "Empresa Demo SpA", "empresa.demo@notariax.test", Rol.CLIENTE, TipoCuenta.EMPRESA),
            UsuarioResumen("3", "Notario Demo", "notario.demo@notariax.test", Rol.NOTARIO, TipoCuenta.PERSONA)
        )
        assertEquals(3, PanelAdmin.filtrarUsuarios(usuarios, "  ", null).size)
        assertEquals(listOf("2"), PanelAdmin.filtrarUsuarios(usuarios, "EMPRESA", null).map { it.id })
        assertEquals(listOf("3"), PanelAdmin.filtrarUsuarios(usuarios, "", Rol.NOTARIO).map { it.id })
        assertEquals(emptyList<UsuarioResumen>(), PanelAdmin.filtrarUsuarios(usuarios, "notario", Rol.CLIENTE))
    }
}
