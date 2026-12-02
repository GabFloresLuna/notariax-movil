package cl.duoc.myapplication.data.repository

import cl.duoc.myapplication.data.local.DocumentoEntity
import cl.duoc.myapplication.data.local.ProcedureEntity
import cl.duoc.myapplication.model.Documento
import cl.duoc.myapplication.model.DocumentoResponse
import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.ProcedureResponse
import cl.duoc.myapplication.model.ProcedureStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
    val estadoConocido = try {
        ProcedureStatus.valueOf(estado)
    } catch (e: IllegalArgumentException) {
        ProcedureStatus.PENDIENTE
    }
    val fecha = createdAt?.let {
        SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(it))
    } ?: ""

    return Procedure(
        id = id.toString(),
        rut = rut,
        nombreCompleto = nombreCompleto,
        tipoPersona = tipoPersona,
        tipoFirma = tipoFirma,
        estado = estadoConocido,
        fechaCreacion = fecha,
        direccion = direccion,
        representante = representante,
        documentos = documentos,
        mecanismoFirma = mecanismoFirma,
        documentosCargados = documentosCargados
    )
}
