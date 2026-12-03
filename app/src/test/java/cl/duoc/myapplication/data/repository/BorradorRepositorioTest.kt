package cl.duoc.myapplication.data.repository

import cl.duoc.myapplication.data.archivos.FakeArchivos
import cl.duoc.myapplication.data.local.FakeProcedureDao
import cl.duoc.myapplication.data.remote.ApiService
import cl.duoc.myapplication.data.session.FakeSessionManager
import cl.duoc.myapplication.model.ArchivoResponse
import cl.duoc.myapplication.model.ComentarioRequest
import cl.duoc.myapplication.model.ReemplazoDocumento
import cl.duoc.myapplication.model.DatosTramite
import cl.duoc.myapplication.model.Documento
import cl.duoc.myapplication.model.DocumentoResponse
import cl.duoc.myapplication.model.ProcedurePatchRequest
import cl.duoc.myapplication.model.ProcedureRequest
import cl.duoc.myapplication.model.ProcedureResponse
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.model.TipoFirma
import com.google.gson.JsonParser
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.runBlocking
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

/** Borradores contra Xano (F3-T5): POST con estado BORRADOR, PATCH, envío y eliminación. */
class BorradorRepositorioTest {

    private val api = mockk<ApiService>()
    private val sesion = FakeSessionManager().apply { token = "abc" }
    private val repository = ProcedureRepositoryImpl(api, sesion, FakeProcedureDao(), FakeArchivos())

    private val datos = DatosTramite(
        rut = "11.111.111-1", nombreCompleto = "Cliente Demo", tipoPersona = "Persona natural",
        tipoFirma = TipoFirma.SIMPLE, formatoId = "2", datosFormato = mapOf("mandatario" to "Mandatario Demo")
    )

    @Suppress("DEPRECATION")
    private fun respuesta(id: Int, estado: String, datosFormato: String? = null) = ProcedureResponse(
        id = id, createdAt = 1L, rut = "11.111.111-1", nombreCompleto = "Cliente Demo", tipoPersona = "Persona natural",
        tipoFirma = "Simple", estado = estado, direccion = null, representante = null, mecanismoFirma = null,
        formatoId = 2, datosFormato = datosFormato?.let { JsonParser().parse(it) }
    )

    @Test
    fun guardarBorradorNuevo_creaConEstadoBorrador_yLeeElFormato() = runBlocking {
        val cuerpo = slot<ProcedureRequest>()
        coEvery { api.createProcedure(capture(cuerpo)) } returns respuesta(50, "BORRADOR", """{"mandatario":"Mandatario Demo"}""")

        val borrador = repository.guardarBorrador(null, datos).getOrThrow()

        assertEquals("BORRADOR", cuerpo.captured.estado)
        assertEquals(2, cuerpo.captured.formatoId)
        assertEquals(ProcedureStatus.BORRADOR, borrador.estado)
        assertEquals("2", borrador.formatoId)
        assertEquals(mapOf("mandatario" to "Mandatario Demo"), borrador.datosFormato)
    }

    @Test
    fun datosFormatoVacioODeOtroTipo_noRompeLaLectura() = runBlocking {
        coEvery { api.createProcedure(any()) } returns respuesta(50, "BORRADOR", "\"\"")

        val borrador = repository.guardarBorrador(null, datos).getOrThrow()

        assertTrue(borrador.datosFormato.isEmpty())
    }

    @Test
    fun guardarBorradorExistente_usaPatchSinEstado() = runBlocking {
        val cuerpo = slot<ProcedurePatchRequest>()
        coEvery { api.patchProcedure(50, capture(cuerpo)) } returns respuesta(50, "BORRADOR")

        repository.guardarBorrador("50", datos).getOrThrow()

        assertEquals(null, cuerpo.captured.estado)
        assertEquals("Cliente Demo", cuerpo.captured.nombreCompleto)
    }

    @Test
    fun enviarBorrador_pasaAPendienteFirma_adjuntaYQuedaEnviado() = runBlocking {
        coEvery { api.getProcedure(50) } returnsMany listOf(respuesta(50, "BORRADOR"), respuesta(50, "ENVIADO"))
        coEvery { api.patchProcedure(50, any()) } returns respuesta(50, "PENDIENTE_FIRMA")
        coEvery { api.subirArchivo(any()) } returns ArchivoResponse("https://xano.test/a.pdf")
        coEvery { api.createDocumento(any()) } returns DocumentoResponse(1, "a.pdf", "https://xano.test/a.pdf")
        coEvery { api.getDocumentos(50) } returns listOf(DocumentoResponse(1, "a.pdf", "https://xano.test/a.pdf"))

        val enviado = repository.enviarBorrador(
            "50", datos, listOf(Documento("file:///a.pdf", "a.pdf", "application/pdf", 10)), "Firma manuscrita digital"
        ).getOrThrow()

        assertEquals(ProcedureStatus.ENVIADO, enviado.estado)
        coVerifyOrder {
            api.patchProcedure(50, match { it.estado == "PENDIENTE_FIRMA" })
            api.createDocumento(match { it.procedureId == 50 && it.uri == "https://xano.test/a.pdf" })
            api.patchProcedure(50, match { it.estado == "ENVIADO" && it.mecanismoFirma == "Firma manuscrita digital" })
        }
    }

    @Test
    fun enviarUnBorradorYaEnviado_fallaSinTocarlo() = runBlocking {
        coEvery { api.getProcedure(50) } returns respuesta(50, "ENVIADO")
        coEvery { api.subirArchivo(any()) } returns ArchivoResponse(null)

        val resultado = repository.enviarBorrador("50", datos, emptyList(), "x")

        assertTrue(resultado.isFailure)
        coVerify(exactly = 0) { api.patchProcedure(any(), any()) }
    }

    @Test
    fun reenviarCorregido_reemplazaElDocumentoConVersion2_editaYReenvia() = runBlocking {
        val anterior = Documento("https://xano.test/a.pdf", "a.pdf", "application/pdf", 10, version = 1, id = "31")
        coEvery { api.getProcedure(50) } returnsMany listOf(respuesta(50, "OBSERVADO"), respuesta(50, "ENVIADO"))
        coEvery { api.subirArchivo(any()) } returns ArchivoResponse("https://xano.test/b.pdf")
        coEvery { api.deleteDocumento(31) } returns Response.success("".toResponseBody(null))
        coEvery { api.createDocumento(any()) } returns DocumentoResponse(33, "b.pdf", "https://xano.test/b.pdf", version = 2)
        coEvery { api.patchProcedure(50, any()) } returns respuesta(50, "OBSERVADO")
        coEvery { api.reenviar(50, any()) } returns respuesta(50, "ENVIADO")
        coEvery { api.getDocumentos(50) } returns listOf(DocumentoResponse(33, "b.pdf", "https://xano.test/b.pdf", version = 2))

        val reenviado = repository.reenviarCorregido(
            "50", datos, listOf(ReemplazoDocumento(anterior, Documento("file:///b.pdf", "b.pdf", "application/pdf", 10))), "Resumen"
        ).getOrThrow()

        assertEquals(ProcedureStatus.ENVIADO, reenviado.estado)
        assertEquals(2, reenviado.documentos.single().version)
        coVerifyOrder {
            api.deleteDocumento(31)
            api.createDocumento(match { it.version == 2 && it.uri == "https://xano.test/b.pdf" })
            api.patchProcedure(50, match { it.estado == null })
            api.reenviar(50, ComentarioRequest("Resumen"))
        }
    }

    @Test
    fun reenviarCorregido_siYaNoEstaObservado_noTocaNada() = runBlocking {
        coEvery { api.getProcedure(50) } returns respuesta(50, "EN_REVISION")

        val resultado = repository.reenviarCorregido("50", null, emptyList(), "Resumen")

        assertEquals("El trámite ya no permite este cambio en su estado actual", resultado.exceptionOrNull()?.message)
        coVerify(exactly = 0) { api.reenviar(any(), any()) }
    }

    @Test
    fun eliminarBorrador_llamaADelete() = runBlocking {
        coEvery { api.deleteProcedure(50) } returns Response.success("".toResponseBody(null))

        assertTrue(repository.eliminarBorrador("50").isSuccess)
        coVerify { api.deleteProcedure(50) }
    }
}
