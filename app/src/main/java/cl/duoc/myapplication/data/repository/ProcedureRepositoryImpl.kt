package cl.duoc.myapplication.data.repository

import cl.duoc.myapplication.data.remote.ApiService
import cl.duoc.myapplication.data.session.SessionManager
import cl.duoc.myapplication.model.Documento
import cl.duoc.myapplication.model.DocumentoRequest
import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.ProcedureRequest
import cl.duoc.myapplication.model.ProcedureResponse
import cl.duoc.myapplication.model.ProcedureStatus
import retrofit2.HttpException
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ProcedureRepositoryImpl(
    private val api: ApiService,
    // Dice si hay sesión abierta; el token lo agrega AuthInterceptor en cada petición
    private val sessionManager: SessionManager
) : ProcedureRepository {

    private val mensajeSesion = "Tu sesión expiró, inicia sesión nuevamente"
    private val mensajeSinConexion = "Sin conexión con el servidor"

    override suspend fun createProcedure(
        rut: String,
        nombreCompleto: String,
        tipoPersona: String,
        tipoFirma: String,
        direccion: String,
        representante: String,
        documentos: List<Documento>,
        mecanismoFirma: String
    ): Result<Procedure> {
        if (!sessionManager.haySesion()) return Result.failure(Exception(mensajeSesion))

        return try {
            // 1. Se crea el trámite (Xano lo asocia al usuario del token)
            val creado = api.createProcedure(
                ProcedureRequest(
                    rut = rut,
                    nombreCompleto = nombreCompleto,
                    tipoPersona = tipoPersona,
                    tipoFirma = tipoFirma,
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
            Result.failure(Exception(mensajeSinConexion))
        }
    }

    override suspend fun getProcedures(): Result<List<Procedure>> {
        if (!sessionManager.haySesion()) return Result.failure(Exception(mensajeSesion))

        return try {
            val tramites = api.getProcedures().map { respuesta ->
                // Los documentos de cada trámite se piden aparte
                val documentos = api.getDocumentos(respuesta.id).map {
                    Documento(uri = it.uri ?: "", nombre = it.nombre ?: "")
                }
                convertirAProcedure(respuesta, documentos)
            }
            Result.success(tramites)
        } catch (e: HttpException) {
            Result.failure(errorHttp(e))
        } catch (e: IOException) {
            Result.failure(Exception(mensajeSinConexion))
        }
    }

    override suspend fun getProcedure(id: String): Result<Procedure> {
        if (!sessionManager.haySesion()) return Result.failure(Exception(mensajeSesion))
        val idNumerico = id.toIntOrNull() ?: return Result.failure(Exception("Id de trámite inválido"))

        return try {
            val respuesta = api.getProcedure(idNumerico)
            val documentos = api.getDocumentos(idNumerico).map {
                Documento(uri = it.uri ?: "", nombre = it.nombre ?: "")
            }
            Result.success(convertirAProcedure(respuesta, documentos))
        } catch (e: HttpException) {
            Result.failure(errorHttp(e))
        } catch (e: IOException) {
            Result.failure(Exception(mensajeSinConexion))
        }
    }

    // Si Xano responde 401 el token ya no sirve (AuthInterceptor ya cerró la sesión guardada)
    private fun errorHttp(e: HttpException): Exception {
        if (e.code() == 401) {
            return Exception(mensajeSesion)
        }
        return Exception("Error del servidor (${e.code()})")
    }

    // Pasa el trámite de Xano al modelo que usa la app
    private fun convertirAProcedure(respuesta: ProcedureResponse, documentos: List<Documento>): Procedure {
        val estado = try {
            ProcedureStatus.valueOf(respuesta.estado ?: "")
        } catch (e: IllegalArgumentException) {
            ProcedureStatus.PENDIENTE
        }
        val fecha = respuesta.createdAt?.let {
            SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(it))
        } ?: ""

        return Procedure(
            id = respuesta.id.toString(),
            rut = respuesta.rut ?: "",
            nombreCompleto = respuesta.nombreCompleto ?: "",
            tipoPersona = respuesta.tipoPersona ?: "",
            tipoFirma = respuesta.tipoFirma ?: "",
            estado = estado,
            fechaCreacion = fecha,
            direccion = respuesta.direccion ?: "",
            representante = respuesta.representante ?: "",
            documentos = documentos,
            mecanismoFirma = respuesta.mecanismoFirma ?: ""
        )
    }
}
