package cl.duoc.myapplication.domain

import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.model.Rol
import cl.duoc.myapplication.model.TipoCuenta
import cl.duoc.myapplication.model.TipoFirma
import kotlin.math.roundToInt

/** Usuario tal como lo ve el administrador (F5-T4): sin clave ni RUT. */
data class UsuarioResumen(
    val id: String,
    val nombre: String,
    val correo: String,
    val rol: Rol,
    val tipo: TipoCuenta
)

/** Métricas generales del panel de administración (F5-T4). */
data class MetricasAdmin(
    val total: Int,
    /** Los 9 estados en el orden del ciclo de vida, con 0 si no hay trámites en ese estado. */
    val porEstado: Map<ProcedureStatus, Int>,
    /** Trámites ya firmados (sin borradores ni pendientes de firma), por tipo de firma. */
    val porTipoFirma: Map<TipoFirma, Int>,
    /** Enviados o en revisión: lo que tienen que atender los notarios. */
    val pendientesNotario: Int,
    val observados: Int,
    val finalizados: Int,
    /** Trámites creados en los últimos 7 días. */
    val creadosUltimaSemana: Int,
    /** % de finalizados sobre los trámites ya cerrados (finalizados, rechazados y cancelados); null si no hay cerrados. */
    val tasaFinalizacion: Int?,
    /** Horas promedio desde la creación hasta la finalización; null si no hay finalizados con fechas. */
    val horasPromedioCierre: Double?,
    /** Suma de los precios referenciales de los trámites finalizados (demo, no son cobros reales). */
    val montoReferencial: Int
)

object PanelAdmin {

    private const val HORA_MS = 60L * 60 * 1000
    private const val SEMANA_MS = 7 * 24 * HORA_MS

    private val SIN_FIRMAR = setOf(ProcedureStatus.BORRADOR, ProcedureStatus.PENDIENTE_FIRMA)
    private val CERRADOS = setOf(ProcedureStatus.FINALIZADO, ProcedureStatus.RECHAZADO, ProcedureStatus.CANCELADO)

    fun metricas(tramites: List<Procedure>, ahora: Long): MetricasAdmin {
        val porEstado = ProcedureStatus.entries.associateWith { estado -> tramites.count { it.estado == estado } }
        val firmados = tramites.filter { it.estado !in SIN_FIRMAR }
        val finalizados = tramites.filter { it.estado == ProcedureStatus.FINALIZADO }
        val cerrados = tramites.count { it.estado in CERRADOS }
        val duraciones = finalizados.mapNotNull { t ->
            val inicio = t.creadoEn ?: return@mapNotNull null
            val fin = t.actualizadoEn ?: return@mapNotNull null
            (fin - inicio).takeIf { it >= 0 }
        }
        return MetricasAdmin(
            total = tramites.size,
            porEstado = porEstado,
            porTipoFirma = TipoFirma.entries.associateWith { tipo -> firmados.count { it.tipoFirma == tipo } },
            pendientesNotario = porEstado.getValue(ProcedureStatus.ENVIADO) + porEstado.getValue(ProcedureStatus.EN_REVISION),
            observados = porEstado.getValue(ProcedureStatus.OBSERVADO),
            finalizados = finalizados.size,
            creadosUltimaSemana = tramites.count { t -> t.creadoEn?.let { ahora - it in 0..SEMANA_MS } == true },
            tasaFinalizacion = if (cerrados == 0) null else (finalizados.size * 100.0 / cerrados).roundToInt(),
            horasPromedioCierre = if (duraciones.isEmpty()) null else duraciones.average() / HORA_MS,
            montoReferencial = finalizados.sumOf { CatalogoFirmas.info[it.tipoFirma]?.precioReferencia ?: 0 }
        )
    }

    /** "18 h" bajo dos días; "2,5 días" desde ahí. "Sin datos" si no hay finalizados. */
    fun formatearDuracion(horas: Double?): String = when {
        horas == null -> "Sin datos"
        horas < 48 -> "${horas.roundToInt()} h"
        else -> {
            val dias = (horas / 24 * 10).roundToInt() / 10.0
            val texto = if (dias % 1.0 == 0.0) dias.toInt().toString() else dias.toString().replace('.', ',')
            "$texto días"
        }
    }

    /** Usuarios que coinciden con el texto (nombre o correo) y con el rol elegido (null = todos). */
    fun filtrarUsuarios(usuarios: List<UsuarioResumen>, texto: String, rol: Rol?): List<UsuarioResumen> {
        val buscado = texto.trim()
        return usuarios.filter { u ->
            (rol == null || u.rol == rol) &&
                (buscado.isEmpty() || u.nombre.contains(buscado, ignoreCase = true) || u.correo.contains(buscado, ignoreCase = true))
        }
    }
}
