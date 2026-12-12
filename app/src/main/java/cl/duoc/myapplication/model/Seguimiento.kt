package cl.duoc.myapplication.model

/** Un cambio en el historial del trámite: quién, cuándo, de qué estado a cuál y por qué. */
data class EventoTramite(
    val id: String,
    val procedureId: String,
    val actorRol: Rol,
    val actorNombre: String,
    val estadoAnterior: ProcedureStatus?, // null en el evento de creación
    val estadoNuevo: ProcedureStatus,
    val comentario: String? = null,
    val creadoEn: Long
)

/** Observación del notario que el cliente debe corregir antes de reenviar. */

/** Observación que el notario está por enviar (F5-T3); puede referirse a un documento. */
data class NuevaObservacion(val texto: String, val documentoNombre: String? = null)

data class Observacion(
    val id: String,
    val procedureId: String,
    val texto: String,
    val documentoNombre: String? = null, // Documento al que se refiere, si aplica
    val resuelta: Boolean = false,
    val creadoEn: Long
)

/**
 * Respuesta pública del verificador por código: nunca incluye datos personales
 * (ni nombre, ni RUT, ni documentos).
 */
data class ResultadoVerificacion(
    val codigo: String,
    val valido: Boolean,
    val estado: ProcedureStatus? = null,
    val tipoFirma: TipoFirma? = null,
    val fecha: Long? = null
)
