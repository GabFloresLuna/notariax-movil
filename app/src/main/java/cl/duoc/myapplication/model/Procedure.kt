package cl.duoc.myapplication.model

/**
 * Representa un trámite notarial (ya guardado en el sistema).
 * Las fechas son milisegundos desde 1970 (UTC); la UI las formatea con la zona America/Santiago.
 */
data class Procedure(
    val id: String,
    val rut: String,
    val nombreCompleto: String, // Persona natural: nombre + apellido. Empresa: razón social
    val tipoPersona: String, // "Persona natural" o "Empresa"
    val tipoFirma: TipoFirma,
    val estado: ProcedureStatus,
    val creadoEn: Long?, // Fecha de creación (null si el servidor no la envió)
    val direccion: String = "", // Solo se completa para empresas
    val representante: String = "", // Solo se completa para empresas
    val documentos: List<Documento> = emptyList(), // Documentos adjuntos al trámite
    val mecanismoFirma: String = "", // Cómo se firmó (ej: firma manuscrita digital, e-token simulado)
    // false cuando viene de la lista sin pedir los documentos (se cargan al abrir el detalle)
    val documentosCargados: Boolean = true,
    val actualizadoEn: Long? = null, // Último cambio de estado
    val codigoVerificacion: String? = null, // "NX-XXXXXX", se genera al firmar y se conserva al finalizar (F4-T4)
    // F3-T5: formato del catálogo usado (null = documentos propios) y lo que se llenó en sus campos
    val formatoId: String? = null,
    val datosFormato: Map<String, String> = emptyMap(),
    // F6-T4: otros firmantes de la empresa (además del representante legal); vacío = firma uno solo
    val firmantes: List<Firmante> = emptyList()
)

/**
 * Estados del ciclo de vida de un trámite (ver docs/PLAN_MEJORA_NOTARIAX.md, sección 4.1).
 * Las transiciones permitidas las decide [cl.duoc.myapplication.domain.ProcedureStateMachine].
 */
enum class ProcedureStatus {
    BORRADOR,
    PENDIENTE_FIRMA,
    ENVIADO,
    EN_REVISION,
    OBSERVADO,
    APROBADO,
    FINALIZADO,
    RECHAZADO,
    CANCELADO;

    /** true si el trámite ya terminó su ciclo (va al historial). */
    val esFinal: Boolean
        get() = this in setOf(APROBADO, FINALIZADO, RECHAZADO, CANCELADO)

    companion object {
        /**
         * Convierte el texto que guarda el servidor. El estado legado "PENDIENTE" (antes de la
         * Fase 2 significaba "firmado y esperando al notario") pasa a ENVIADO; uno desconocido también.
         */
        fun desdeServidor(texto: String?): ProcedureStatus {
            val limpio = texto?.trim()?.uppercase().orEmpty()
            if (limpio == "PENDIENTE") return ENVIADO
            return entries.firstOrNull { it.name == limpio } ?: ENVIADO
        }
    }
}

/** Nombre del estado para mostrar en pantalla ("En revisión"). */
fun ProcedureStatus.etiqueta(): String = when (this) {
    ProcedureStatus.BORRADOR -> "Borrador"
    ProcedureStatus.PENDIENTE_FIRMA -> "Pendiente de firma"
    ProcedureStatus.ENVIADO -> "Enviado"
    ProcedureStatus.EN_REVISION -> "En revisión"
    ProcedureStatus.OBSERVADO -> "Observado"
    ProcedureStatus.APROBADO -> "Aprobado"
    ProcedureStatus.FINALIZADO -> "Finalizado"
    ProcedureStatus.RECHAZADO -> "Rechazado"
    ProcedureStatus.CANCELADO -> "Cancelado"
}
