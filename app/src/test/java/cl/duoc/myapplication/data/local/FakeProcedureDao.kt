package cl.duoc.myapplication.data.local

/** DAO falso en memoria para las pruebas de caché. */
class FakeProcedureDao : ProcedureDao {

    val tramites = mutableMapOf<Int, ProcedureEntity>()
    val documentos = mutableListOf<DocumentoEntity>()

    override suspend fun obtenerTramites(): List<ProcedureEntity> = tramites.values.sortedByDescending { it.id }

    override suspend fun obtenerDocumentos(): List<DocumentoEntity> = documentos.toList()

    override suspend fun insertarTramites(tramites: List<ProcedureEntity>) {
        tramites.forEach { this.tramites[it.id] = it }
    }

    override suspend fun insertarDocumentos(documentos: List<DocumentoEntity>) {
        this.documentos += documentos
    }

    override suspend fun borrarTramitesQueNoEstan(ids: List<Int>) {
        tramites.keys.retainAll(ids.toSet())
    }

    override suspend fun borrarTramite(id: Int) {
        tramites.remove(id)
    }

    override suspend fun borrarTodosLosTramites() {
        tramites.clear()
    }

    override suspend fun borrarDocumentosDe(ids: List<Int>) {
        documentos.removeAll { it.procedureId in ids }
    }

    override suspend fun borrarDocumentosHuerfanos() {
        documentos.removeAll { it.procedureId !in tramites.keys }
    }

    override suspend fun borrarTodosLosDocumentos() {
        documentos.clear()
    }
}
