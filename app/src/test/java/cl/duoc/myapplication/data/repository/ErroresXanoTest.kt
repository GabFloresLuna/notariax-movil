package cl.duoc.myapplication.data.repository

import cl.duoc.myapplication.data.archivos.FakeArchivos
import cl.duoc.myapplication.data.local.FakeProcedureDao
import cl.duoc.myapplication.data.remote.ApiService
import cl.duoc.myapplication.data.session.FakeSessionManager
import cl.duoc.myapplication.model.ComentarioRequest
import cl.duoc.myapplication.model.ProcedureResponse
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

/** Cómo responde de verdad el backend de Xano cuando una regla bloquea un cambio (probado el 03-12-2026). */
class ErroresXanoTest {

    private val api = mockk<ApiService>()
    private val dao = FakeProcedureDao()
    private val repository = ProcedureRepositoryImpl(api, FakeSessionManager().apply { token = "abc" }, dao, FakeArchivos())

    // Lo que Gson arma con {"payload": "...", "statement": "Throw Error"}: sin id ni estado
    private val cuerpoDeError = ProcedureResponse(
        id = 0, createdAt = null, rut = null, nombreCompleto = null, tipoPersona = null, tipoFirma = null,
        estado = null, direccion = null, representante = null, mecanismoFirma = null
    )

    @Test
    fun reglaQueFallaConRespuesta200_noSeTomaComoExito() = runBlocking {
        coEvery { api.cancelar(7, any()) } returns cuerpoDeError

        val resultado = repository.cancelar("7", null)

        assertTrue(resultado.exceptionOrNull() is ServidorSinConfirmarException)
        assertTrue(dao.obtenerTramites().isEmpty()) // no se guardó basura en la caché
    }

    @Test
    fun error400_muestraElMensajeDelServidor() = runBlocking {
        val cuerpo = """{"code":"ERROR_CODE_BAD_REQUEST","message":"Un trámite en FINALIZADO no puede pasar a CANCELADO"}"""
        coEvery { api.cancelar(7, ComentarioRequest(null)) } throws HttpException(Response.error<Any>(400, cuerpo.toResponseBody(null)))

        val resultado = repository.cancelar("7", null)

        assertEquals("Un trámite en FINALIZADO no puede pasar a CANCELADO", resultado.exceptionOrNull()?.message)
    }

    @Test
    fun error400SinMensaje_usaUnTextoGenerico() = runBlocking {
        coEvery { api.cancelar(7, any()) } throws HttpException(Response.error<Any>(400, "{}".toResponseBody(null)))

        assertEquals("El trámite ya no permite este cambio en su estado actual", repository.cancelar("7", null).exceptionOrNull()?.message)
    }
}
