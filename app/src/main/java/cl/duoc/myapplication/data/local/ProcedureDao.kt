package cl.duoc.myapplication.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface ProcedureDao {

    @Query("SELECT * FROM tramites ORDER BY id DESC")
    suspend fun obtenerTramites(): List<ProcedureEntity>

    @Query("SELECT * FROM documentos_tramite")
    suspend fun obtenerDocumentos(): List<DocumentoEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarTramites(tramites: List<ProcedureEntity>)

    @Insert
    suspend fun insertarDocumentos(documentos: List<DocumentoEntity>)

    // Trámites que ya no vienen del servidor
    @Query("DELETE FROM tramites WHERE id NOT IN (:ids)")
    suspend fun borrarTramitesQueNoEstan(ids: List<Int>)

    @Query("DELETE FROM tramites")
    suspend fun borrarTodosLosTramites()

    // F3-T5: un borrador eliminado (sus documentos quedan huérfanos y se limpian después)
    @Query("DELETE FROM tramites WHERE id = :id")
    suspend fun borrarTramite(id: Int)

    @Query("DELETE FROM documentos_tramite WHERE procedureId IN (:ids)")
    suspend fun borrarDocumentosDe(ids: List<Int>)

    @Query("DELETE FROM documentos_tramite WHERE procedureId NOT IN (SELECT id FROM tramites)")
    suspend fun borrarDocumentosHuerfanos()

    @Query("DELETE FROM documentos_tramite")
    suspend fun borrarTodosLosDocumentos()
}
