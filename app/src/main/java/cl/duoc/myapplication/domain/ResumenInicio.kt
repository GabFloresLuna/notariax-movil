package cl.duoc.myapplication.domain

import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.ProcedureStatus

/**
 * Grupos de estados que se muestran en el inicio (y que usarán las pestañas de "Mis trámites", F3-T2).
 * Cada estado pertenece a un solo grupo.
 */
enum class GrupoTramites(val etiqueta: String, val estados: Set<ProcedureStatus>) {
    REQUIEREN_ACCION("Requieren acción", setOf(ProcedureStatus.OBSERVADO, ProcedureStatus.PENDIENTE_FIRMA)),
    EN_CURSO("En curso", setOf(ProcedureStatus.ENVIADO, ProcedureStatus.EN_REVISION)),
    BORRADORES("Borradores", setOf(ProcedureStatus.BORRADOR)),
    FINALIZADOS(
        "Finalizados",
        setOf(ProcedureStatus.APROBADO, ProcedureStatus.FINALIZADO, ProcedureStatus.RECHAZADO, ProcedureStatus.CANCELADO)
    );

    companion object {
        fun de(estado: ProcedureStatus): GrupoTramites = entries.first { estado in it.estados }
    }
}

/**
 * Lo que muestra la pantalla de inicio a partir de la lista de trámites del usuario.
 *
 * @property requierenAtencion trámites OBSERVADOS o PENDIENTES DE FIRMA, los más recientes primero.
 * @property contadores cantidad de trámites por grupo (todos los grupos, aunque tengan 0).
 * @property ultimos los 3 trámites con el cambio más reciente.
 */
data class ResumenInicio(
    val requierenAtencion: List<Procedure> = emptyList(),
    val contadores: Map<GrupoTramites, Int> = GrupoTramites.entries.associateWith { 0 },
    val ultimos: List<Procedure> = emptyList(),
    val total: Int = 0
) {
    companion object {
        const val CANTIDAD_ULTIMOS = 3

        fun desde(tramites: List<Procedure>): ResumenInicio {
            // Fecha del último movimiento; los que no tienen fecha quedan al final
            val ordenados = tramites.sortedByDescending { it.actualizadoEn ?: it.creadoEn ?: Long.MIN_VALUE }
            val porGrupo = ordenados.groupingBy { GrupoTramites.de(it.estado) }.eachCount()
            return ResumenInicio(
                requierenAtencion = ordenados.filter { GrupoTramites.de(it.estado) == GrupoTramites.REQUIEREN_ACCION },
                contadores = GrupoTramites.entries.associateWith { porGrupo[it] ?: 0 },
                ultimos = ordenados.take(CANTIDAD_ULTIMOS),
                total = tramites.size
            )
        }
    }
}
