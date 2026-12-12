package cl.duoc.myapplication.domain

import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.ProcedureStatus

/** Aviso que se muestra como notificación cuando cambia el estado de un trámite (F6-T2). */
data class AvisoTramite(
    val tramiteId: String,
    val estado: ProcedureStatus,
    val titulo: String,
    val texto: String
)

object AvisosTramites {

    /** Estados que le interesan al cliente: los que pone el notario o el sistema. */
    val ESTADOS_AVISABLES = setOf(
        ProcedureStatus.EN_REVISION,
        ProcedureStatus.OBSERVADO,
        ProcedureStatus.APROBADO,
        ProcedureStatus.FINALIZADO,
        ProcedureStatus.RECHAZADO
    )

    /**
     * Compara los estados de la revisión anterior con los actuales. La primera vez ([anteriores]
     * null) no avisa nada: solo se toma la foto. Los trámites nuevos tampoco avisan (los creó el
     * mismo usuario).
     */
    fun detectar(anteriores: Map<String, ProcedureStatus>?, actuales: List<Procedure>): List<AvisoTramite> {
        if (anteriores == null) return emptyList()
        return actuales.mapNotNull { tramite ->
            val antes = anteriores[tramite.id] ?: return@mapNotNull null
            if (antes == tramite.estado || tramite.estado !in ESTADOS_AVISABLES) return@mapNotNull null
            aviso(tramite)
        }
    }

    fun foto(tramites: List<Procedure>): Map<String, ProcedureStatus> = tramites.associate { it.id to it.estado }

    fun aviso(tramite: Procedure): AvisoTramite {
        val nombre = "Tu trámite N.º ${tramite.id}"
        val texto = when (tramite.estado) {
            ProcedureStatus.EN_REVISION -> "$nombre está en revisión: el notario lo está revisando."
            ProcedureStatus.OBSERVADO -> "$nombre fue observado. Revisa lo que pidió el notario y corrígelo."
            ProcedureStatus.APROBADO -> "$nombre fue aprobado por el notario."
            ProcedureStatus.FINALIZADO ->
                "$nombre fue aprobado y finalizado." + (tramite.codigoVerificacion?.let { " Código de verificación $it." } ?: "")
            ProcedureStatus.RECHAZADO -> "$nombre fue rechazado. Abre el trámite para ver el motivo."
            else -> "$nombre cambió de estado."
        }
        val titulo = when (tramite.estado) {
            ProcedureStatus.EN_REVISION -> "Trámite en revisión"
            ProcedureStatus.OBSERVADO -> "Trámite observado"
            ProcedureStatus.APROBADO -> "Trámite aprobado"
            ProcedureStatus.FINALIZADO -> "Trámite finalizado"
            ProcedureStatus.RECHAZADO -> "Trámite rechazado"
            else -> "Tu trámite cambió de estado"
        }
        return AvisoTramite(tramite.id, tramite.estado, titulo, texto)
    }

    /** "1:ENVIADO;2:OBSERVADO" ↔ mapa, para guardarlo como texto. */
    fun codificar(foto: Map<String, ProcedureStatus>): String = foto.entries.joinToString(";") { "${it.key}:${it.value.name}" }

    fun decodificar(texto: String): Map<String, ProcedureStatus> = texto.split(';')
        .mapNotNull { par ->
            val (id, estado) = par.split(':').takeIf { it.size == 2 } ?: return@mapNotNull null
            ProcedureStatus.entries.firstOrNull { it.name == estado }?.let { id to it }
        }
        .toMap()
}
