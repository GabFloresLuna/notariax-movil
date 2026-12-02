package cl.duoc.myapplication.data.repository

import cl.duoc.myapplication.model.Documento
import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.TipoFirma

/** Repositorio falso para las pruebas de ViewModels: devuelve lo que se le configure. */
class FakeProcedureRepository(
    var guardados: List<Procedure> = emptyList(),
    var remoto: Result<List<Procedure>> = Result.success(emptyList())
) : ProcedureRepository {

    override suspend fun createProcedure(
        rut: String,
        nombreCompleto: String,
        tipoPersona: String,
        tipoFirma: TipoFirma,
        direccion: String,
        representante: String,
        documentos: List<Documento>,
        mecanismoFirma: String
    ): Result<Procedure> = Result.failure(UnsupportedOperationException())

    override suspend fun getProcedures(): Result<List<Procedure>> = remoto

    override suspend fun getCachedProcedures(): List<Procedure> = guardados

    override suspend fun getProcedure(id: String): Result<Procedure> =
        Result.failure(UnsupportedOperationException())
}
