package cl.duoc.myapplication.data.remote

import cl.duoc.myapplication.model.ArchivoContenidoResponse
import cl.duoc.myapplication.model.ArchivoGuardadoResponse
import cl.duoc.myapplication.model.ArchivoRequest
import cl.duoc.myapplication.model.AuthResponse
import cl.duoc.myapplication.model.ComentarioRequest
import cl.duoc.myapplication.model.DocumentoRequest
import cl.duoc.myapplication.model.DocumentoResponse
import cl.duoc.myapplication.model.EventoResponse
import cl.duoc.myapplication.model.FormatoResponse
import cl.duoc.myapplication.model.LoginRequest
import cl.duoc.myapplication.model.MeResponse
import cl.duoc.myapplication.model.ObservacionResponse
import cl.duoc.myapplication.model.ObservarRequest
import cl.duoc.myapplication.model.ProcedurePatchRequest
import cl.duoc.myapplication.model.ProcedureRequest
import cl.duoc.myapplication.model.ProcedureResponse
import cl.duoc.myapplication.model.RecoverRequest
import cl.duoc.myapplication.model.RecoverResponse
import cl.duoc.myapplication.model.SignupRequest
import cl.duoc.myapplication.model.UsuarioAdminResponse
import cl.duoc.myapplication.model.VerificacionResponse
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

// El token ("Authorization: Bearer ...") lo agrega AuthInterceptor; aquí no se pasa a mano
interface ApiService {

    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): AuthResponse

    @POST("auth/signup")
    suspend fun signup(@Body request: SignupRequest): AuthResponse

    @POST("auth/recover")
    suspend fun recover(@Body request: RecoverRequest): RecoverResponse

    @GET("auth/me")
    suspend fun me(): MeResponse

    @GET("procedure")
    suspend fun getProcedures(): List<ProcedureResponse>

    @GET("procedure/{id}")
    suspend fun getProcedure(@Path("id") id: Int): ProcedureResponse

    @POST("procedure")
    suspend fun createProcedure(@Body request: ProcedureRequest): ProcedureResponse

    // F3-T5: editar un borrador o pasarlo a PENDIENTE_FIRMA / ENVIADO
    @PATCH("procedure/{id}")
    suspend fun patchProcedure(@Path("id") id: Int, @Body request: ProcedurePatchRequest): ProcedureResponse

    // F3-T5: solo borradores (Xano responde 409 si no lo es)
    @DELETE("procedure/{id}")
    suspend fun deleteProcedure(@Path("id") id: Int): Response<ResponseBody>

    @GET("documento")
    suspend fun getDocumentos(@Query("procedure_id") procedureId: Int): List<DocumentoResponse>

    @POST("documento")
    suspend fun createDocumento(@Body request: DocumentoRequest): DocumentoResponse

    // F3-T6: al reemplazar un documento observado se borra el anterior (Xano lo permite en OBSERVADO)
    @DELETE("documento/{id}")
    suspend fun deleteDocumento(@Path("id") id: Int): Response<ResponseBody>

    // Opción A (03-12-2026): el plan gratuito de Xano no guarda archivos, así que van como texto
    // base64 en la tabla "archivo". El documento queda con uri "xano-archivo://{id}".
    @POST("archivo")
    suspend fun subirArchivo(@Body request: ArchivoRequest): ArchivoGuardadoResponse

    @GET("archivo/{id}")
    suspend fun getArchivo(@Path("id") id: Int): ArchivoContenidoResponse

    // --- Fase 2 (F2-T2): cada acción valida la transición y registra un evento en el servidor ---

    @GET("procedure/{id}/eventos")
    suspend fun getEventos(@Path("id") id: Int): List<EventoResponse>

    @GET("procedure/{id}/observaciones")
    suspend fun getObservaciones(@Path("id") id: Int): List<ObservacionResponse>

    @POST("procedure/{id}/cancelar")
    suspend fun cancelar(@Path("id") id: Int, @Body request: ComentarioRequest): ProcedureResponse

    @POST("procedure/{id}/reenviar")
    suspend fun reenviar(@Path("id") id: Int, @Body request: ComentarioRequest): ProcedureResponse

    @GET("notario/bandeja")
    suspend fun getBandejaNotario(): List<ProcedureResponse>

    @POST("procedure/{id}/tomar")
    suspend fun tomar(@Path("id") id: Int): ProcedureResponse

    @POST("procedure/{id}/aprobar")
    suspend fun aprobar(@Path("id") id: Int, @Body request: ComentarioRequest): ProcedureResponse

    @POST("procedure/{id}/observar")
    suspend fun observar(@Path("id") id: Int, @Body request: ObservarRequest): ProcedureResponse

    @POST("procedure/{id}/rechazar")
    suspend fun rechazar(@Path("id") id: Int, @Body request: ComentarioRequest): ProcedureResponse

    // Público: sin token (si se envía, Xano lo ignora)
    @GET("verificar/{codigo}")
    suspend fun verificar(@Path("codigo") codigo: String): VerificacionResponse

    @GET("formatos")
    suspend fun getFormatos(): List<FormatoResponse>

    // F5-T4: panel de administración (solo rol ADMIN)
    @GET("admin/tramites")
    suspend fun getTramitesAdmin(): List<ProcedureResponse>

    @GET("admin/usuarios")
    suspend fun getUsuariosAdmin(): List<UsuarioAdminResponse>
}
