package cl.duoc.myapplication.data.repository

import cl.duoc.myapplication.model.Documento
import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.TipoFirma

interface ProcedureRepository {

    /**
     * Crea un nuevo trámite y lo guarda en el sistema.
     * Para empresas, nombreCompleto es la razón social y se completan dirección y representante.
     */
    suspend fun createProcedure(
        rut: String,
        nombreCompleto: String,
        tipoPersona: String,
        tipoFirma: TipoFirma,
        direccion: String = "",
        representante: String = "",
        documentos: List<Documento> = emptyList(),
        mecanismoFirma: String = ""
    ): Result<Procedure>

    /**
     * Obtiene la lista de todos los trámites del usuario (para el historial) con UNA sola petición.
     * Los documentos solo vienen si el servidor los incluye; si no, se piden con [getProcedure].
     * Además deja la lista guardada en el teléfono (ver [getCachedProcedures]).
     */
    suspend fun getProcedures(): Result<List<Procedure>>

    /**
     * Última lista guardada en el teléfono (vacía si no hay). No usa internet.
     */
    suspend fun getCachedProcedures(): List<Procedure>

    /**
     * Obtiene un solo trámite del usuario por su id.
     */
    suspend fun getProcedure(id: String): Result<Procedure>
}
