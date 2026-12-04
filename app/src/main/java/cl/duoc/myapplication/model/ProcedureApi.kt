package cl.duoc.myapplication.model

import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName

// Cuerpo que se envía a POST /procedure
data class ProcedureRequest(
    val rut: String,
    @SerializedName("nombre_completo") val nombreCompleto: String,
    @SerializedName("tipo_persona") val tipoPersona: String,
    @SerializedName("tipo_firma") val tipoFirma: String,
    val direccion: String,
    val representante: String,
    @SerializedName("mecanismo_firma") val mecanismoFirma: String,
    // F3-T3: trámite creado desde un formato del catálogo (null = documento propio; Gson no los envía)
    @SerializedName("formato_id") val formatoId: Int? = null,
    @SerializedName("datos_formato") val datosFormato: Map<String, String>? = null,
    // F3-T5: "BORRADOR" crea un borrador (guardado automático del asistente); null = trámite firmado
    val estado: String? = null,
    // F6-T4: otros firmantes de la empresa (columna JSON; null = no se envía)
    val firmantes: List<FirmanteApi>? = null
)

// F6-T4: un firmante dentro de la columna JSON "firmantes" del trámite
data class FirmanteApi(
    val nombre: String?,
    val correo: String?,
    @SerializedName("firmado_en") val firmadoEn: Long? = null
)

// Trámite tal como lo devuelve Xano (los textos opcionales pueden venir nulos)
data class ProcedureResponse(
    val id: Int,
    @SerializedName("created_at") val createdAt: Long?,
    val rut: String?,
    @SerializedName("nombre_completo") val nombreCompleto: String?,
    @SerializedName("tipo_persona") val tipoPersona: String?,
    @SerializedName("tipo_firma") val tipoFirma: String?,
    val estado: String?,
    val direccion: String?,
    val representante: String?,
    @SerializedName("mecanismo_firma") val mecanismoFirma: String?,
    // Columnas nuevas de la Fase 2 (pueden no venir si Xano aún no las tiene)
    @SerializedName("codigo_verificacion") val codigoVerificacion: String? = null,
    @SerializedName("updated_at") val updatedAt: Long? = null,
    // Solo viene si el endpoint GET procedure incluye los documentos anidados (ver docs/xano-endpoints.md)
    val documentos: List<DocumentoResponse>? = null,
    // F3-T5: formato usado. datos_formato se lee como JSON genérico: Xano puede devolverlo vacío o nulo
    @SerializedName("formato_id") val formatoId: Int? = null,
    @SerializedName("datos_formato") val datosFormato: JsonElement? = null,
    // F6-T4: null si Xano aún no tiene la columna "firmantes"
    val firmantes: List<FirmanteApi>? = null
)

// Cuerpo de PATCH /procedure/{id} (F3-T5): solo se envía lo que no es null (Gson omite los null)
data class ProcedurePatchRequest(
    val rut: String? = null,
    @SerializedName("nombre_completo") val nombreCompleto: String? = null,
    @SerializedName("tipo_persona") val tipoPersona: String? = null,
    @SerializedName("tipo_firma") val tipoFirma: String? = null,
    val direccion: String? = null,
    val representante: String? = null,
    @SerializedName("mecanismo_firma") val mecanismoFirma: String? = null,
    @SerializedName("formato_id") val formatoId: Int? = null,
    @SerializedName("datos_formato") val datosFormato: Map<String, String>? = null,
    val estado: String? = null,
    val firmantes: List<FirmanteApi>? = null
)

// Cuerpo que se envía a POST /documento
data class DocumentoRequest(
    @SerializedName("procedure_id") val procedureId: Int,
    val nombre: String,
    val uri: String,
    // Opcionales (F2-T3): Xano los ignora si la tabla aún no tiene esas columnas
    @SerializedName("mime_type") val mimeType: String? = null,
    @SerializedName("tamano_bytes") val tamanoBytes: Long? = null,
    val version: Int? = null
)

// Opción A: archivo en base64 para POST archivo (tabla "archivo" de Xano)
data class ArchivoRequest(
    val nombre: String,
    @SerializedName("mime_type") val mimeType: String,
    @SerializedName("tamano_bytes") val tamanoBytes: Long,
    val contenido: String
)

// Respuesta de POST archivo: sin el contenido, solo con qué id quedó
data class ArchivoGuardadoResponse(
    val id: Int?,
    val nombre: String? = null
)

// Respuesta de GET archivo/{id}
data class ArchivoContenidoResponse(
    val id: Int?,
    val nombre: String?,
    @SerializedName("mime_type") val mimeType: String?,
    val contenido: String?
)

// Documento tal como lo devuelve Xano
data class DocumentoResponse(
    val id: Int,
    val nombre: String?,
    val uri: String?,
    @SerializedName("mime_type") val mimeType: String? = null,
    @SerializedName("tamano_bytes") val tamanoBytes: Long? = null,
    val version: Int? = null
)

// --- Fase 2: seguimiento del trámite (ver docs/xano-endpoints.md) ---

// Fila de la tabla evento_tramite
data class EventoResponse(
    val id: Int,
    @SerializedName("procedure_id") val procedureId: Int,
    @SerializedName("actor_rol") val actorRol: String?,
    @SerializedName("actor_nombre") val actorNombre: String?,
    @SerializedName("estado_anterior") val estadoAnterior: String?,
    @SerializedName("estado_nuevo") val estadoNuevo: String?,
    val comentario: String?,
    @SerializedName("created_at") val createdAt: Long?
)

// Fila de la tabla observacion
data class ObservacionResponse(
    val id: Int,
    @SerializedName("procedure_id") val procedureId: Int,
    val texto: String?,
    @SerializedName("documento_nombre") val documentoNombre: String?,
    val resuelta: Boolean?,
    @SerializedName("created_at") val createdAt: Long?
)

// Cuerpo de cancelar, rechazar, aprobar y reenviar (el texto es opcional salvo al rechazar)
data class ComentarioRequest(
    val comentario: String?
)

// Cuerpo de POST procedure/{id}/observar
data class ObservarRequest(
    val observaciones: List<String>,
    // F5-T3: documento al que se refiere cada observación (mismo orden; null = ninguno). Opcional en Xano.
    val documentos: List<String?>? = null
)

// Respuesta pública de GET verificar/{codigo}
data class VerificacionResponse(
    val codigo: String?,
    val valido: Boolean?,
    val estado: String?,
    @SerializedName("tipo_firma") val tipoFirma: String?,
    val fecha: Long?
)

// Formato del catálogo (se usa en el asistente de la Fase 3)
data class FormatoResponse(
    val id: Int,
    val codigo: String?,
    val nombre: String?,
    val categoria: String?,
    val descripcion: String?,
    @SerializedName("tipos_firma_permitidos") val tiposFirmaPermitidos: List<String>?,
    @SerializedName("precio_referencia") val precioReferencia: Int?,
    val campos: List<CampoFormatoResponse>? = null
)

// Campo del formulario dinámico de un formato (columna json "campos")
data class CampoFormatoResponse(
    val clave: String?,
    val etiqueta: String?,
    val tipo: String?,
    val obligatorio: Boolean?,
    val opciones: List<String>? = null
)

// F5-T4: usuario en GET admin/usuarios (solo admin; nunca la clave)
data class UsuarioAdminResponse(
    val id: Int = 0,
    val name: String? = null,
    val apellidos: String? = null,
    val email: String? = null,
    val role: String? = null,
    val tipo: String? = null
)
