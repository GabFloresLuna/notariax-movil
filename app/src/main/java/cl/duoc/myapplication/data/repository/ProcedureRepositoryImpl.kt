package cl.duoc.myapplication.data.repository

import cl.duoc.myapplication.data.archivos.ArchivoServidor
import cl.duoc.myapplication.data.archivos.ArchivosRepository
import cl.duoc.myapplication.data.local.ProcedureDao
import cl.duoc.myapplication.data.remote.ApiService
import cl.duoc.myapplication.data.session.SessionManager
import cl.duoc.myapplication.domain.CodigoVerificacion
import cl.duoc.myapplication.domain.Formato
import cl.duoc.myapplication.domain.MultiFirma
import cl.duoc.myapplication.domain.ValidadorArchivos
import cl.duoc.myapplication.model.ApiError
import cl.duoc.myapplication.model.ArchivoRequest
import cl.duoc.myapplication.model.ComentarioRequest
import cl.duoc.myapplication.model.DatosTramite
import cl.duoc.myapplication.model.Documento
import cl.duoc.myapplication.model.DocumentoRequest
import cl.duoc.myapplication.model.EventoTramite
import cl.duoc.myapplication.model.Firmante
import cl.duoc.myapplication.model.NuevaObservacion
import cl.duoc.myapplication.model.Observacion
import cl.duoc.myapplication.model.ObservarRequest
import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.ProcedurePatchRequest
import cl.duoc.myapplication.model.ProcedureRequest
import cl.duoc.myapplication.model.ProcedureResponse
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.model.ReemplazoDocumento
import cl.duoc.myapplication.model.ResultadoVerificacion
import cl.duoc.myapplication.model.TipoFirma
import com.google.gson.Gson
import java.io.IOException
import java.util.Base64
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response

class ProcedureRepositoryImpl(
    private val api: ApiService,
    // Dice si hay sesión abierta; el token lo agrega AuthInterceptor en cada petición
    private val sessionManager: SessionManager,
    // Copia local de los trámites para ver la última lista sin internet
    private val procedureDao: ProcedureDao,
    // Lee los archivos del teléfono para subirlos a Xano
    private val archivos: ArchivosRepository
) : ProcedureRepository {

    override suspend fun createProcedure(
        rut: String,
        nombreCompleto: String,
        tipoPersona: String,
        tipoFirma: TipoFirma,
        direccion: String,
        representante: String,
        documentos: List<Documento>,
        mecanismoFirma: String,
        formatoId: String?,
        datosFormato: Map<String, String>,
        firmantes: List<Firmante>
    ): Result<Procedure> {
        if (!sessionManager.haySesion()) return Result.failure(SesionExpiradaException())
        ValidadorArchivos.validarCantidad(
            0,
            ValidadorArchivos.cuentanParaElMaximo(
                documentos.map {
                    it.nombre
                }
            )
        )?.let { return Result.failure(IllegalArgumentException(it)) }

        // F6-T4: con otros firmantes se usa el camino del borrador, que deja el trámite en PENDIENTE_FIRMA
        if (firmantes.isNotEmpty()) {
            val datos = DatosTramite(
                rut = rut, nombreCompleto = nombreCompleto, tipoPersona = tipoPersona, tipoFirma = tipoFirma,
                direccion = direccion, representante = representante, formatoId = formatoId,
                datosFormato = datosFormato, firmantes = firmantes
            )
            val borrador = guardarBorrador(null, datos).getOrElse { return Result.failure(it) }
            return enviarBorrador(borrador.id, datos, documentos, mecanismoFirma)
        }

        return try {
            // 0. Se suben los archivos antes de crear el trámite, para no dejarlo a medias si falla una subida
            val subidos = documentos.map { subirOConservar(it) }

            // 1. Se crea el trámite (Xano lo asocia al usuario del token)
            val creado = api.createProcedure(
                ProcedureRequest(
                    rut = rut,
                    nombreCompleto = nombreCompleto,
                    tipoPersona = tipoPersona,
                    tipoFirma = tipoFirma.etiqueta,
                    direccion = direccion,
                    representante = representante,
                    mecanismoFirma = mecanismoFirma,
                    formatoId = formatoId?.toIntOrNull(),
                    datosFormato = datosFormato.takeIf { formatoId != null }
                )
            ).confirmada()

            // 2. Cada documento adjunto se guarda asociado al trámite
            adjuntar(creado.id, subidos)

            // 3. Se vuelve a pedir el trámite a Xano para devolver lo que quedó guardado
            getProcedure(creado.id.toString())
        } catch (e: HttpException) {
            Result.failure(errorHttp(e))
        } catch (e: IOException) {
            Result.failure(SinConexionException())
        } catch (e: ErrorParaUsuario) {
            Result.failure(e)
        }
    }

    // --- Borradores (F3-T5) ---

    override suspend fun guardarBorrador(id: String?, datos: DatosTramite): Result<Procedure> {
        if (!sessionManager.haySesion()) return Result.failure(SesionExpiradaException())
        return try {
            val respuesta = if (id == null) {
                api.createProcedure(
                    ProcedureRequest(
                        rut = datos.rut, nombreCompleto = datos.nombreCompleto, tipoPersona = datos.tipoPersona,
                        tipoFirma = datos.tipoFirma.etiqueta, direccion = datos.direccion, representante = datos.representante,
                        mecanismoFirma = "", formatoId = datos.formatoId?.toIntOrNull(),
                        datosFormato = datos.datosFormato.takeIf { datos.formatoId != null },
                        estado = ProcedureStatus.BORRADOR.name,
                        firmantes = datos.firmantes.takeIf { it.isNotEmpty() }?.map { it.toApi() }
                    )
                ).confirmada()
            } else {
                val idNumerico = id.toIntOrNull() ?: return Result.failure(Exception("Id de trámite inválido"))
                api.patchProcedure(idNumerico, datos.comoPatch()).confirmada()
            }
            Result.success(respuesta.toEntity().toDomain(documentosAnidados(respuesta)))
        } catch (e: HttpException) {
            Result.failure(errorHttp(e))
        } catch (e: IOException) {
            Result.failure(SinConexionException())
        } catch (e: ErrorParaUsuario) {
            Result.failure(e)
        }
    }

    override suspend fun enviarBorrador(
        id: String,
        datos: DatosTramite,
        documentos: List<Documento>,
        mecanismoFirma: String
    ): Result<Procedure> {
        ValidadorArchivos.validarCantidad(
            0,
            ValidadorArchivos.cuentanParaElMaximo(
                documentos.map {
                    it.nombre
                }
            )
        )?.let { return Result.failure(IllegalArgumentException(it)) }
        val enviado = conSesion(id) { idNumerico -> firmarBorrador(idNumerico, datos, documentos, mecanismoFirma) }
        return enviado.fold(onSuccess = { getProcedure(id) }, onFailure = { Result.failure(it) })
    }

    // Si el borrador ya no está en BORRADOR ni en PENDIENTE_FIRMA (ya se envió), es un 409 como en Xano
    private suspend fun firmarBorrador(idNumerico: Int, datos: DatosTramite, documentos: List<Documento>, mecanismoFirma: String) {
        val subidos = documentos.map { subirOConservar(it) }

        // Si un intento anterior quedó a medias, el borrador puede estar ya en PENDIENTE_FIRMA
        val actual = ProcedureStatus.desdeServidor(api.getProcedure(idNumerico).estado)
        when (actual) {
            ProcedureStatus.BORRADOR ->
                api.patchProcedure(idNumerico, datos.comoPatch(estado = ProcedureStatus.PENDIENTE_FIRMA))
            ProcedureStatus.PENDIENTE_FIRMA -> api.patchProcedure(idNumerico, datos.comoPatch())
            else -> throw conflicto()
        }
        if (actual == ProcedureStatus.BORRADOR || api.getDocumentos(idNumerico).isEmpty()) adjuntar(idNumerico, subidos)

        // F6-T4: si faltan otros firmantes se queda en PENDIENTE_FIRMA. Si Xano aún no tiene la
        // columna "firmantes" (no la devuelve), se envía igual: así el trámite nunca queda trabado
        if (!MultiFirma.todosFirmaron(datos.firmantes)) {
            val guardado = api.patchProcedure(
                idNumerico,
                ProcedurePatchRequest(mecanismoFirma = mecanismoFirma, firmantes = datos.firmantes.map { it.toApi() })
            )
            if (guardado.firmantes != null) return
        }
        api.patchProcedure(
            idNumerico,
            ProcedurePatchRequest(estado = ProcedureStatus.ENVIADO.name, mecanismoFirma = mecanismoFirma)
        )
    }

    // F6-T4: la firma de cada invitado se simula; con la del último, el trámite pasa a ENVIADO
    override suspend fun firmarComoFirmante(id: String, correo: String): Result<Procedure> {
        val firmado = conSesion(id) { idNumerico ->
            val actual = api.getProcedure(idNumerico)
            if (ProcedureStatus.desdeServidor(actual.estado) != ProcedureStatus.PENDIENTE_FIRMA) {
                throw ErrorParaUsuario("El trámite ya no espera firmas")
            }
            val firmantes = actual.firmantes.orEmpty().mapNotNull { it.toDomain() }
            val nuevos = MultiFirma.firmar(firmantes, correo, System.currentTimeMillis())
                .getOrElse { throw ErrorParaUsuario(it.message ?: "No se pudo registrar la firma") }
            val todos = MultiFirma.todosFirmaron(nuevos)
            api.patchProcedure(
                idNumerico,
                ProcedurePatchRequest(
                    firmantes = nuevos.map { it.toApi() },
                    estado = if (todos) ProcedureStatus.ENVIADO.name else null
                )
            ).confirmada()
        }
        return firmado.fold(onSuccess = { getProcedure(id) }, onFailure = { Result.failure(it) })
    }

    override suspend fun eliminarBorrador(id: String): Result<Unit> = conSesion(id) { idNumerico ->
        val respuesta = api.deleteProcedure(idNumerico)
        if (!respuesta.isSuccessful) throw HttpException(respuesta)
        procedureDao.borrarTramite(idNumerico)
    }

    private suspend fun adjuntar(procedureId: Int, documentos: List<Documento>) {
        for (documento in documentos) {
            api.createDocumento(
                DocumentoRequest(
                    procedureId = procedureId, nombre = documento.nombre, uri = documento.uri,
                    mimeType = documento.mimeType, tamanoBytes = documento.tamanoBytes, version = documento.version
                )
            )
        }
    }

    private fun DatosTramite.comoPatch(estado: ProcedureStatus? = null) = ProcedurePatchRequest(
        rut = rut, nombreCompleto = nombreCompleto, tipoPersona = tipoPersona, tipoFirma = tipoFirma.etiqueta,
        direccion = direccion, representante = representante,
        formatoId = formatoId?.toIntOrNull(), datosFormato = datosFormato.takeIf { formatoId != null },
        estado = estado?.name,
        firmantes = firmantes.takeIf { it.isNotEmpty() }?.map { it.toApi() }
    )

    // Catálogo de formatos: no requiere datos del usuario, pero sí sesión (como el resto del API)
    override suspend fun getFormatos(): Result<List<Formato>> {
        if (!sessionManager.haySesion()) return Result.failure(SesionExpiradaException())
        return try {
            Result.success(api.getFormatos().map { it.toDomain() }.sortedWith(compareBy({ it.categoria }, { it.nombre })))
        } catch (e: HttpException) {
            Result.failure(errorHttp(e))
        } catch (e: IOException) {
            Result.failure(SinConexionException())
        } catch (e: ErrorParaUsuario) {
            Result.failure(e)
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
        } catch (e: ErrorParaUsuario) {
            Result.failure(e)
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
        } catch (e: ErrorParaUsuario) {
            Result.failure(e)
        }
    }

    override suspend fun getEventos(id: String): Result<List<EventoTramite>> = conSesion(id) { idNumerico ->
        api.getEventos(idNumerico).map { it.toDomain() }.sortedBy { it.creadoEn }
    }

    override suspend fun getObservaciones(id: String): Result<List<Observacion>> = conSesion(id) { idNumerico ->
        api.getObservaciones(idNumerico).map { it.toDomain() }
    }

    override suspend fun cancelar(id: String, motivo: String?): Result<Procedure> =
        accion(id) { api.cancelar(it, ComentarioRequest(motivo)) }

    override suspend fun reenviar(id: String, comentario: String?): Result<Procedure> =
        accion(id) { api.reenviar(it, ComentarioRequest(comentario)) }

    override suspend fun reenviarCorregido(
        id: String,
        datos: DatosTramite?,
        reemplazos: List<ReemplazoDocumento>,
        resumen: String
    ): Result<Procedure> {
        val reenviado = conSesion(id) { idNumerico ->
            if (ProcedureStatus.desdeServidor(api.getProcedure(idNumerico).estado) != ProcedureStatus.OBSERVADO) throw conflicto()
            // Primero se suben todos: si una subida falla, el trámite queda como estaba
            val subidos = reemplazos.map { it to subirOConservar(it.nuevo) }
            for ((reemplazo, subido) in subidos) {
                // Se borra antes de adjuntar el nuevo para no pasar del máximo de documentos
                reemplazo.anterior.id?.toIntOrNull()?.let { idDocumento ->
                    val respuesta = api.deleteDocumento(idDocumento)
                    if (!respuesta.isSuccessful) throw HttpException(respuesta)
                }
                adjuntar(idNumerico, listOf(subido.copy(version = reemplazo.version)))
            }
            datos?.let { api.patchProcedure(idNumerico, it.comoPatch()) }
            val respuesta = api.reenviar(idNumerico, ComentarioRequest(resumen)).confirmada()
            procedureDao.insertarTramites(listOf(respuesta.toEntity()))
        }
        return reenviado.fold(onSuccess = { getProcedure(id) }, onFailure = { Result.failure(it) })
    }

    override suspend fun getBandejaNotario(): Result<List<Procedure>> = conSesion(SIN_ID) {
        api.getBandejaNotario().map { it.toEntity().toDomain(emptyList()) }
    }

    override suspend fun tomar(id: String): Result<Procedure> = accion(id) { api.tomar(it) }

    override suspend fun aprobar(id: String, comentario: String?): Result<Procedure> =
        accion(id) { api.aprobar(it, ComentarioRequest(comentario)) }

    override suspend fun observar(id: String, observaciones: List<String>): Result<Procedure> {
        val textos = observaciones.map { it.trim() }.filter { it.isNotEmpty() }
        if (textos.isEmpty()) return Result.failure(IllegalArgumentException("Agrega al menos una observación"))
        return accion(id) { api.observar(it, ObservarRequest(textos)) }
    }

    override suspend fun devolver(id: String, observaciones: List<NuevaObservacion>): Result<Procedure> {
        val validas = observaciones.map { it.copy(texto = it.texto.trim()) }.filter { it.texto.isNotEmpty() }
        if (validas.isEmpty()) return Result.failure(IllegalArgumentException("Agrega al menos una observación"))
        val documentos = validas.map { it.documentoNombre }.takeIf { lista -> lista.any { it != null } }
        return accion(id) { api.observar(it, ObservarRequest(validas.map { o -> o.texto }, documentos)) }
    }

    override suspend fun rechazar(id: String, motivo: String): Result<Procedure> {
        if (motivo.isBlank()) return Result.failure(IllegalArgumentException("El motivo del rechazo es obligatorio"))
        return accion(id) { api.rechazar(it, ComentarioRequest(motivo.trim())) }
    }

    // Público: no exige sesión
    override suspend fun verificar(codigo: String): Result<ResultadoVerificacion> {
        val normalizado = CodigoVerificacion.normalizar(codigo)
        if (!CodigoVerificacion.esValido(normalizado)) {
            return Result.failure(IllegalArgumentException("El código debe tener la forma NX-XXXXXX"))
        }
        return try {
            Result.success(api.verificar(normalizado).toDomain(normalizado))
        } catch (e: HttpException) {
            // 404 = no existe ningún trámite con ese código
            if (e.code() == 404) Result.success(ResultadoVerificacion(codigo = normalizado, valido = false))
            else Result.failure(errorHttp(e))
        } catch (e: IOException) {
            Result.failure(SinConexionException())
        } catch (e: ErrorParaUsuario) {
            Result.failure(e)
        }
    }

    /**
     * Sube el archivo a Xano y devuelve el documento con la URL del servidor. Si el endpoint
     * documento/archivo aún no existe (404), se guarda como antes: solo la uri del teléfono.
     */

    /**
     * Sube el archivo como base64 (opción A) y devuelve el documento con uri "xano-archivo://{id}".
     * Uno que ya está en el servidor no se vuelve a subir. Si el endpoint aún no existe (404) se
     * conserva la uri local, como antes.
     */
    private suspend fun subirOConservar(documento: Documento): Documento {
        if (ArchivoServidor.esDelServidor(documento.uri)) return documento
        val bytes = archivos.leerBytes(documento)
        if (bytes.size > ValidadorArchivos.MAX_BYTES) throw ArchivoMuyGrandeException(documento.nombre)
        val tipo = ValidadorArchivos.tipoDe(documento.nombre, documento.mimeType) ?: "application/octet-stream"
        return try {
            val guardado = api.subirArchivo(
                ArchivoRequest(documento.nombre, tipo, bytes.size.toLong(), Base64.getEncoder().encodeToString(bytes))
            )
            val id = guardado.id ?: return documento
            documento.copy(uri = ArchivoServidor.uri(id), mimeType = tipo, tamanoBytes = bytes.size.toLong())
        } catch (e: HttpException) {
            if (e.code() == 404) documento else throw e
        }
    }

    // Comprueba la sesión y el id, y traduce los errores de red a mensajes para la UI
    private suspend fun <T> conSesion(id: String, bloque: suspend (Int) -> T): Result<T> {
        if (!sessionManager.haySesion()) return Result.failure(SesionExpiradaException())
        val idNumerico = id.toIntOrNull() ?: return Result.failure(Exception("Id de trámite inválido"))
        return try {
            Result.success(bloque(idNumerico))
        } catch (e: HttpException) {
            Result.failure(errorHttp(e))
        } catch (e: IOException) {
            Result.failure(SinConexionException())
        } catch (e: ErrorParaUsuario) {
            Result.failure(e)
        }
    }

    // Acción que cambia el estado: el servidor responde el trámite actualizado y se guarda en la caché
    private suspend fun accion(id: String, llamada: suspend (Int) -> ProcedureResponse): Result<Procedure> =
        conSesion(id) { idNumerico ->
            val respuesta = llamada(idNumerico).confirmada()
            procedureDao.insertarTramites(listOf(respuesta.toEntity()))
            respuesta.toEntity().toDomain(documentosAnidados(respuesta))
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

    /**
     * Si una regla del servidor falla pero responde 200 (un "Throw Error" de Xano mal configurado),
     * el cuerpo no es un trámite: no se acepta como si el cambio se hubiera hecho.
     */
    private fun ProcedureResponse.confirmada(): ProcedureResponse {
        if (id == 0 || estado.isNullOrBlank()) throw ServidorSinConfirmarException()
        return this
    }

    // Igual que Xano cuando el estado actual no permite el cambio
    private fun conflicto() = HttpException(Response.error<Unit>(409, "".toResponseBody(null)))

    private companion object {
        // La bandeja no lleva id de trámite; conSesion solo necesita un número válido
        const val SIN_ID = "0"
    }

    private fun documentosAnidados(respuesta: ProcedureResponse): List<Documento> =
        respuesta.documentos.orEmpty().map { it.toDomain() }

    // Si Xano responde 401 el token ya no sirve (AuthInterceptor ya cerró la sesión guardada)
    private fun mensajeDelServidor(e: HttpException): String? = runCatching {
        e.response()?.errorBody()?.string()?.let { Gson().fromJson(it, ApiError::class.java)?.message }
    }.getOrNull()?.takeIf { it.isNotBlank() }

    private fun errorHttp(e: HttpException): Exception {
        return when (e.code()) {
            401, 403, 429, in 500..599 -> errorHttpComun(e.code())!!
            404 -> NoEncontradoException()
            // Xano no tiene 409: una regla de negocio que bloquea el cambio llega como 400 con su mensaje
            400, 409 -> Exception(mensajeDelServidor(e) ?: "El trámite ya no permite este cambio en su estado actual")
            else -> Exception("El servidor rechazó la solicitud (${e.code()})")
        }
    }
}
