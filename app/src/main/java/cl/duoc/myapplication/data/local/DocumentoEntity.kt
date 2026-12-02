package cl.duoc.myapplication.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

// Copia local de un documento de un trámite
@Entity(tableName = "documentos_tramite")
data class DocumentoEntity(
    @PrimaryKey(autoGenerate = true) val localId: Long = 0,
    val procedureId: Int,
    val nombre: String,
    val uri: String,
    val mimeType: String? = null,
    val tamanoBytes: Long? = null,
    val version: Int = 1
)
