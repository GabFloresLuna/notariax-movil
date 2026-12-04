package cl.duoc.myapplication.data.repository

import cl.duoc.myapplication.data.local.DocumentoEntity
import cl.duoc.myapplication.data.local.ProcedureEntity
import cl.duoc.myapplication.model.Documento
import cl.duoc.myapplication.model.DocumentoResponse
import cl.duoc.myapplication.model.EventoResponse
import cl.duoc.myapplication.model.EventoTramite
import cl.duoc.myapplication.model.Firmante
import cl.duoc.myapplication.model.FirmanteApi
import cl.duoc.myapplication.model.Observacion
import cl.duoc.myapplication.model.ObservacionResponse
import cl.duoc.myapplication.model.ResultadoVerificacion
import cl.duoc.myapplication.model.Rol
import cl.duoc.myapplication.model.VerificacionResponse
import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.ProcedureResponse
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.model.TipoFirma
import cl.duoc.myapplication.domain.CampoFormato
import cl.duoc.myapplication.domain.Formato
import cl.duoc.myapplication.domain.TipoCampo
import cl.duoc.myapplication.model.FormatoResponse

import com.google.gson.Gson
import com.google.gson.JsonObject

// Conversiones entre lo que responde Xano, lo que se guarda en Room y el modelo de la app

internal fun ProcedureResponse.toEntity() = ProcedureEntity(
    id = id,
    rut = rut ?: "",
    nombreCompleto = nombreCompleto ?: "",
    tipoPersona = tipoPersona ?: "",
    tipoFirma = tipoFirma ?: "",
    estado = estado ?: "",
    createdAt = createdAt,
    direccion = direccion ?: "",
    representante = representante ?: "",
    mecanismoFirma = mecanismoFirma ?: "",
    documentosCargados = documentos != null,
    codigoVerificacion = codigoVerificacion,
    updatedAt = updatedAt,
    formatoId = formatoId?.toString(),
    datosFormatoJson = datosFormato?.takeIf { it.isJsonObject }?.toString(),
    firmantesJson = firmantes?.takeIf { it.isNotEmpty() }?.let { Gson().toJson(it) }
)

internal fun DocumentoResponse.toDomain() =
    Documento(
        uri = uri ?: "", nombre = nombre ?: "", mimeType = mimeType, tamanoBytes = tamanoBytes,
        version = version ?: 1, id = id.toString()
    )

internal fun DocumentoResponse.toEntity(procedureId: Int) =
    DocumentoEntity(
        procedureId = procedureId, nombre = nombre ?: "", uri = uri ?: "",
        mimeType = mimeType, tamanoBytes = tamanoBytes, version = version ?: 1
    )

internal fun DocumentoEntity.toDomain() =
    Documento(uri = uri, nombre = nombre, mimeType = mimeType, tamanoBytes = tamanoBytes, version = version)

internal fun ProcedureEntity.toDomain(documentos: List<Documento>): Procedure {
    return Procedure(
        id = id.toString(),
        rut = rut,
        nombreCompleto = nombreCompleto,
        tipoPersona = tipoPersona,
        tipoFirma = TipoFirma.desdeTexto(tipoFirma),
        estado = ProcedureStatus.desdeServidor(estado),
        creadoEn = createdAt,
        direccion = direccion,
        representante = representante,
        documentos = documentos,
        mecanismoFirma = mecanismoFirma,
        documentosCargados = documentosCargados,
        actualizadoEn = updatedAt,
        codigoVerificacion = codigoVerificacion,
        formatoId = formatoId,
        datosFormato = leerDatosFormato(datosFormatoJson),
        firmantes = leerFirmantes(firmantesJson)
    )
}

/** JSON de firmantes guardado en Room → lista; los que no traen correo se descartan. */
internal fun leerFirmantes(json: String?): List<Firmante> {
    if (json.isNullOrBlank()) return emptyList()
    return runCatching { Gson().fromJson(json, Array<FirmanteApi>::class.java).toList() }
        .getOrDefault(emptyList())
        .mapNotNull { it.toDomain() }
}

internal fun FirmanteApi?.toDomain(): Firmante? {
    val correo = this?.correo?.takeIf { it.isNotBlank() } ?: return null
    return Firmante(nombre = nombre.orEmpty(), correo = correo, firmadoEn = firmadoEn)
}

internal fun Firmante.toApi() = FirmanteApi(nombre = nombre, correo = correo, firmadoEn = firmadoEn)

/** JSON {"clave": "valor"} guardado en Room → mapa; si está vacío o dañado, mapa vacío. */
internal fun leerDatosFormato(json: String?): Map<String, String> {
    if (json.isNullOrBlank()) return emptyMap()
    return runCatching {
        Gson().fromJson(json, JsonObject::class.java).entrySet()
            .filter { it.value.isJsonPrimitive }
            .associate { it.key to it.value.asString }
    }.getOrDefault(emptyMap())
}

internal fun rolDesdeTexto(texto: String?): Rol =
    Rol.entries.firstOrNull { it.name.equals(texto?.trim(), ignoreCase = true) } ?: Rol.CLIENTE

internal fun EventoResponse.toDomain() = EventoTramite(
    id = id.toString(),
    procedureId = procedureId.toString(),
    actorRol = rolDesdeTexto(actorRol),
    actorNombre = actorNombre ?: "",
    estadoAnterior = estadoAnterior?.takeIf { it.isNotBlank() }?.let { ProcedureStatus.desdeServidor(it) },
    estadoNuevo = ProcedureStatus.desdeServidor(estadoNuevo),
    comentario = comentario?.takeIf { it.isNotBlank() },
    creadoEn = createdAt ?: 0L
)

internal fun ObservacionResponse.toDomain() = Observacion(
    id = id.toString(),
    procedureId = procedureId.toString(),
    texto = texto ?: "",
    documentoNombre = documentoNombre?.takeIf { it.isNotBlank() },
    resuelta = resuelta ?: false,
    creadoEn = createdAt ?: 0L
)

internal fun VerificacionResponse.toDomain(codigoPedido: String) = ResultadoVerificacion(
    codigo = codigo ?: codigoPedido,
    valido = valido ?: false,
    estado = estado?.let { ProcedureStatus.desdeServidor(it) },
    tipoFirma = tipoFirma?.let { TipoFirma.desdeTexto(it) },
    fecha = fecha
)

// Formato del catálogo; los campos sin clave se descartan y sin tipos de firma se permiten todos
internal fun FormatoResponse.toDomain() = Formato(
    id = id.toString(),
    codigo = codigo ?: "",
    nombre = nombre ?: "Formato sin nombre",
    categoria = categoria?.takeIf { it.isNotBlank() } ?: "Otros",
    descripcion = descripcion ?: "",
    campos = campos.orEmpty().mapNotNull { campo ->
        val clave = campo.clave?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
        CampoFormato(
            clave = clave,
            etiqueta = campo.etiqueta?.takeIf { it.isNotBlank() } ?: clave,
            tipo = TipoCampo.desdeTexto(campo.tipo),
            obligatorio = campo.obligatorio ?: true,
            opciones = campo.opciones.orEmpty()
        )
    },
    tiposFirmaPermitidos = tiposFirmaPermitidos.orEmpty().map { TipoFirma.desdeTexto(it) }.toSet()
        .ifEmpty { TipoFirma.entries.toSet() },
    precioReferencia = precioReferencia ?: 0
)
