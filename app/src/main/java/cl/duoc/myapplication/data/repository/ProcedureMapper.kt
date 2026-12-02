package cl.duoc.myapplication.data.repository

import cl.duoc.myapplication.data.local.DocumentoEntity
import cl.duoc.myapplication.data.local.ProcedureEntity
import cl.duoc.myapplication.model.Documento
import cl.duoc.myapplication.model.DocumentoResponse
import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.ProcedureResponse
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.model.TipoFirma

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
    documentosCargados = documentos != null
)

internal fun DocumentoResponse.toDomain() = Documento(uri = uri ?: "", nombre = nombre ?: "")

internal fun DocumentoResponse.toEntity(procedureId: Int) =
    DocumentoEntity(procedureId = procedureId, nombre = nombre ?: "", uri = uri ?: "")

internal fun DocumentoEntity.toDomain() = Documento(uri = uri, nombre = nombre)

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
        documentosCargados = documentosCargados
    )
}
