package cl.duoc.myapplication.data.repository

import cl.duoc.myapplication.data.local.ProcedureDao
import cl.duoc.myapplication.data.remote.ApiService
import cl.duoc.myapplication.data.session.SessionManager
import cl.duoc.myapplication.model.Documento
import cl.duoc.myapplication.model.DocumentoRequest
import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.ProcedureRequest
import cl.duoc.myapplication.model.ProcedureResponse
import cl.duoc.myapplication.model.TipoFirma
import retrofit2.HttpException
import java.io.IOException

class ProcedureRepositoryImpl(
    private val api: ApiService,
    // Dice si hay sesión abierta; el token lo agrega AuthInterceptor en cada petición
    private val sessionManager: SessionManager,
    // Copia local de los trámites para ver la última lista sin internet
    private val procedureDao: ProcedureDao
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
    ): Result<Procedure> {
        if (!sessionManager.haySesion()) return Result.failure(SesionExpiradaException())

        return try {
            // 1. Se crea el trámite (Xano lo asocia al usuario del token)
            val creado = api.createProcedure(
                ProcedureRequest(
                    rut = rut,
                    nombreCompleto = nombreCompleto,
                    tipoPersona = tipoPersona,
                    tipoFirma = tipoFirma.etiqueta,
                    direccion = direccion,
                    representante = representante,
                    mecanismoFirma = mecanismoFirma
                )
            )

            // 2. Cada documento adjunto se guarda asociado al trámite
            for (documento in documentos) {
                api.createDocumento(
                    DocumentoRequest(procedureId = creado.id, nombre = documento.nombre, uri = documento.uri)
                )
            }

            // 3. Se vuelve a pedir el trámite a Xano para devolver lo que quedó guardado
            getProcedure(creado.id.toString())
        } catch (e: HttpException) {
            Result.failure(errorHttp(e))
        } catch (e: IOException) {
            Result.failure(SinConexionException())
        }
    }

    // Una sola petición: la lista no pide los documentos de cada trámite (eso era el N+1)
    override suspend fun getProcedures(): Result<List<Procedure>> {
        if (!sessionManager.haySesion()) return Result.failure(SesionExpiradaException())

        return try {
            val respuestas = api.getProcedures().sortedByDescending { it.id }
            guardarEnCache(respuestas)
            Result.success(respuestas.map { it.toEntity().toDomain(documentosAnidados(it)) })
        } catch (e: HttpException) {
            Result.failure(errorHttp(e))
        } catch (e: IOException) {
            Result.failure(SinConexionException())
        }
    }

    override suspend fun getCachedProcedures(): List<Procedure> {
        val documentos = procedureDao.obtenerDocumentos().groupBy { it.procedureId }
        return procedureDao.obtenerTramites().map { tramite ->
            tramite.toDomain(documentos[tramite.id].orEmpty().map { it.toDomain() })
        }
    }

    // El detalle sí pide los documentos del trámite (2 peticiones, solo de ese trámite)
    override suspend fun getProcedure(id: String): Result<Procedure> {
        if (!sessionManager.haySesion()) return Result.failure(SesionExpiradaException())
        val idNumerico = id.toIntOrNull() ?: return Result.failure(Exception("Id de trámite inválido"))

        return try {
            val respuesta = api.getProcedure(idNumerico)
            val documentos = api.getDocumentos(idNumerico).map { it.toDomain() }
            Result.success(respuesta.toEntity().copy(documentosCargados = true).toDomain(documentos))
        } catch (e: HttpException) {
            Result.failure(errorHttp(e))
        } catch (e: IOException) {
            Result.failure(SinConexionException())
        }
    }

    // Deja en Room lo que respondió el servidor y borra lo que ya no existe
    private suspend fun guardarEnCache(respuestas: List<ProcedureResponse>) {
        val ids = respuestas.map { it.id }
        if (ids.isEmpty()) procedureDao.borrarTodosLosTramites() else procedureDao.borrarTramitesQueNoEstan(ids)
        procedureDao.insertarTramites(respuestas.map { it.toEntity() })

        // Solo se reemplazan los documentos de los trámites que llegaron con ellos
        val conDocumentos = respuestas.filter { it.documentos != null }
        procedureDao.borrarDocumentosDe(conDocumentos.map { it.id })
        procedureDao.insertarDocumentos(
            conDocumentos.flatMap { r -> r.documentos.orEmpty().map { it.toEntity(r.id) } }
        )
        procedureDao.borrarDocumentosHuerfanos()
    }

    private fun documentosAnidados(respuesta: ProcedureResponse): List<Documento> =
        respuesta.documentos.orEmpty().map { it.toDomain() }

    // Si Xano responde 401 el token ya no sirve (AuthInterceptor ya cerró la sesión guardada)
    private fun errorHttp(e: HttpException): Exception {
        if (e.code() == 401) {
            return SesionExpiradaException()
        }
        return Exception("Error del servidor (${e.code()})")
    }
}
