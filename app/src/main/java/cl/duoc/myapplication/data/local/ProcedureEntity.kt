package cl.duoc.myapplication.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

// Copia local de un trámite, para mostrar la última lista sin internet
@Entity(tableName = "tramites")
data class ProcedureEntity(
    @PrimaryKey val id: Int,
    val rut: String,
    val nombreCompleto: String,
    val tipoPersona: String,
    val tipoFirma: String,
    val estado: String,
    val createdAt: Long?,
    val direccion: String,
    val representante: String,
    val mecanismoFirma: String,
    // false cuando la lista llegó sin los documentos (se piden solo al abrir el detalle)
    val documentosCargados: Boolean,
    val codigoVerificacion: String? = null,
    val updatedAt: Long? = null,
    // F3-T5: formato usado y sus datos (JSON clave -> valor), para retomar un borrador
    val formatoId: String? = null,
    val datosFormatoJson: String? = null,
    // F6-T4: firmantes adicionales (JSON), para verlos sin internet
    val firmantesJson: String? = null
)
