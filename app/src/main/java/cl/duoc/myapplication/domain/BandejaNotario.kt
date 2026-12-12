package cl.duoc.myapplication.domain

import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.model.TipoFirma
import cl.duoc.myapplication.ui.format.ZONA_CHILE
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** Grupos de la bandeja del notario (F5-T2). */
enum class FiltroBandeja(val etiqueta: String, val estado: ProcedureStatus?) {
    TODOS("Todos", null),
    POR_REVISAR("Por revisar", ProcedureStatus.ENVIADO),
    EN_REVISION("En revisión", ProcedureStatus.EN_REVISION),
    OBSERVADOS("Esperando corrección", ProcedureStatus.OBSERVADO)
}

/** Contadores de la parte de arriba de la bandeja. */
data class ResumenBandeja(
    val porRevisar: Int = 0,
    val enRevision: Int = 0,
    val observados: Int = 0,
    val recibidosHoy: Int = 0
)

/** Reglas de la bandeja del notario: qué se muestra, en qué orden y cuánto lleva esperando cada trámite. */
object BandejaNotario {

    /** Los más antiguos primero: son los que llevan más tiempo esperando al notario. */
    fun filtrar(tramites: List<Procedure>, filtro: FiltroBandeja, firma: TipoFirma?): List<Procedure> =
        tramites
            .filter { filtro.estado == null || it.estado == filtro.estado }
            .filter { firma == null || it.tipoFirma == firma }
            .sortedBy { it.creadoEn ?: Long.MAX_VALUE }

    fun resumen(tramites: List<Procedure>, ahora: Long, zona: ZoneId = ZONA_CHILE): ResumenBandeja {
        val hoy = Instant.ofEpochMilli(ahora).atZone(zona).toLocalDate()
        return ResumenBandeja(
            porRevisar = tramites.count { it.estado == ProcedureStatus.ENVIADO },
            enRevision = tramites.count { it.estado == ProcedureStatus.EN_REVISION },
            observados = tramites.count { it.estado == ProcedureStatus.OBSERVADO },
            recibidosHoy = tramites.count { t ->
                t.creadoEn?.let { Instant.ofEpochMilli(it).atZone(zona).toLocalDate() == hoy } ?: false
            }
        )
    }

    /** Días completos desde que se creó el trámite (null si no tiene fecha). */
    fun diasEsperando(tramite: Procedure, ahora: Long, zona: ZoneId = ZONA_CHILE): Long? {
        val creado = tramite.creadoEn ?: return null
        val desde = Instant.ofEpochMilli(creado).atZone(zona).toLocalDate()
        val hasta = Instant.ofEpochMilli(ahora).atZone(zona).toLocalDate()
        return ChronoUnit.DAYS.between(desde, hasta).coerceAtLeast(0)
    }

    fun textoAntiguedad(dias: Long?): String = when (dias) {
        null -> "Sin fecha"
        0L -> "Recibido hoy"
        1L -> "Hace 1 día"
        else -> "Hace $dias días"
    }

    /** Desde 3 días esperando se destaca, para que no quede olvidado. */
    fun esAntiguo(dias: Long?): Boolean = (dias ?: 0) >= DIAS_ANTIGUO

    const val DIAS_ANTIGUO = 3L
}
