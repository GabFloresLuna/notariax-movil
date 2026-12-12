package cl.duoc.myapplication.data.repository

import cl.duoc.myapplication.data.archivos.FakeArchivos
import cl.duoc.myapplication.data.local.FakeProcedureDao
import cl.duoc.myapplication.data.remote.ApiService
import cl.duoc.myapplication.data.session.FakeSessionManager
import cl.duoc.myapplication.domain.FirmaManuscrita
import cl.duoc.myapplication.domain.ValidadorArchivos
import cl.duoc.myapplication.model.ArchivoGuardadoResponse
import cl.duoc.myapplication.model.ComentarioRequest
import cl.duoc.myapplication.model.Documento
import cl.duoc.myapplication.model.DocumentoResponse
import cl.duoc.myapplication.model.EventoResponse
import cl.duoc.myapplication.model.FormatoResponse
import cl.duoc.myapplication.model.NuevaObservacion
import cl.duoc.myapplication.model.ObservarRequest
import cl.duoc.myapplication.model.ProcedureResponse
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.model.Rol
import cl.duoc.myapplication.model.TipoFirma
import cl.duoc.myapplication.model.VerificacionResponse
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

/** Endpoints nuevos de la Fase 2 contra Xano (API simulada con MockK). */
class ProcedureRepositorySeguimientoTest {

    private val api = mockk<ApiService>()
    private val sesion = FakeSessionManager().apply { token = "abc" }
    private val dao = FakeProcedureDao()
    private val repository = ProcedureRepositoryImpl(api, sesion, dao, FakeArchivos())

    private fun errorHttp(codigo: Int) = HttpException(Response.error<Any>(codigo, "{}".toResponseBody(null)))

    private fun respuesta(id: Int, estado: String, codigo: String? = null) = ProcedureResponse(
        id = id, createdAt = 1L, rut = "11111111-1", nombreCompleto = "Demo Prueba",
        tipoPersona = "Persona natural", tipoFirma = "Notariada", estado = estado,
        direccion = null, representante = null, mecanismoFirma = null, codigoVerificacion = codigo, updatedAt = 2L
    )

    @Test
    fun cancelar_devuelveElTramiteActualizadoYLoGuardaEnLaCache() = runBlocking {
        coEvery { api.cancelar(7, ComentarioRequest("motivo")) } returns respuesta(7, "CANCELADO")

        val tramite = repository.cancelar("7", "motivo").getOrThrow()

        assertEquals(ProcedureStatus.CANCELADO, tramite.estado)
        assertEquals(TipoFirma.NOTARIADA, tramite.tipoFirma)
        assertEquals(2L, tramite.actualizadoEn)
        assertEquals(listOf("7"), repository.getCachedProcedures().map { it.id })
    }

    @Test
    fun aprobar_conRespuesta403_esSinPermiso() = runBlocking {
        coEvery { api.aprobar(7, any()) } throws errorHttp(403)

        val error = repository.aprobar("7").exceptionOrNull()

        assertTrue(error is SinPermisoException)
        assertEquals("No tienes permiso para hacer este cambio", error?.message)
    }

    @Test
    fun endpointQueAunNoExisteEnXano_404_daUnMensajeClaro() = runBlocking {
        coEvery { api.getEventos(7) } throws errorHttp(404)

        val error = repository.getEventos("7").exceptionOrNull()

        assertTrue(error is NoEncontradoException)
        assertTrue(error!!.message!!.contains("Xano"))
    }

    @Test
    fun getEventos_ordenaDelMasAntiguoAlMasNuevoYMapeaElRol() = runBlocking {
        coEvery { api.getEventos(7) } returns listOf(
            EventoResponse(2, 7, "notario", "Notario Demo", "ENVIADO", "EN_REVISION", "", 200L),
            EventoResponse(1, 7, "CLIENTE", "Ana", null, "PENDIENTE", "Creado", 100L)
        )

        val eventos = repository.getEventos("7").getOrThrow()

        assertEquals(listOf("1", "2"), eventos.map { it.id })
        assertNull(eventos[0].estadoAnterior)
        assertEquals(ProcedureStatus.ENVIADO, eventos[0].estadoNuevo) // "PENDIENTE" legado
        assertEquals(Rol.NOTARIO, eventos[1].actorRol)
        assertNull(eventos[1].comentario) // texto vacío = sin comentario
    }

    @Test
    fun devolver_enviaLosDocumentosAsociadosEnElMismoOrden() = runBlocking {
        coEvery { api.observar(7, any()) } returns respuesta(7, "OBSERVADO")

        val resultado = repository.devolver(
            "7",
            listOf(NuevaObservacion(" Falta la firma ", "poder.pdf"), NuevaObservacion("  "), NuevaObservacion("Revisa el RUT"))
        )

        assertEquals(ProcedureStatus.OBSERVADO, resultado.getOrThrow().estado)
        coVerify { api.observar(7, ObservarRequest(listOf("Falta la firma", "Revisa el RUT"), listOf("poder.pdf", null))) }
    }

    @Test
    fun devolver_sinDocumentos_noEnviaLaLista() = runBlocking {
        coEvery { api.observar(7, any()) } returns respuesta(7, "OBSERVADO")

        repository.devolver("7", listOf(NuevaObservacion("Revisa el RUT")))

        coVerify { api.observar(7, ObservarRequest(listOf("Revisa el RUT"), null)) }
    }

    @Test
    fun rechazarSinMotivo_yObservarSinTexto_noLlamanAlServidor() = runBlocking {
        assertTrue(repository.rechazar("7", "  ").isFailure)
        assertTrue(repository.observar("7", listOf("", " ")).isFailure)

        coVerify(exactly = 0) { api.rechazar(any(), any()) }
        coVerify(exactly = 0) { api.observar(any(), any()) }
    }

    @Test
    fun sinSesion_lasAccionesNoLlamanAlServidor() = runBlocking {
        sesion.token = null

        assertTrue(repository.tomar("7").exceptionOrNull() is SesionExpiradaException)
        coVerify(exactly = 0) { api.tomar(any()) }
    }

    @Test
    fun verificar_normalizaElCodigoYNoNecesitaSesion() = runBlocking {
        sesion.token = null
        coEvery { api.verificar("NX-4K7Q2M") } returns
            VerificacionResponse("NX-4K7Q2M", true, "FINALIZADO", "Avanzada", 5L)

        val resultado = repository.verificar("nx 4k7q2m").getOrThrow()

        assertTrue(resultado.valido)
        assertEquals(TipoFirma.AVANZADA, resultado.tipoFirma)
        assertEquals(ProcedureStatus.FINALIZADO, resultado.estado)
    }

    @Test
    fun verificar_codigoInexistente404_noEsValido_yFormatoMaloNoLlamaAlServidor() = runBlocking {
        coEvery { api.verificar("NX-ZZZZZZ") } throws errorHttp(404)

        assertFalse(repository.verificar("NX-ZZZZZZ").getOrThrow().valido)
        assertTrue(repository.verificar("123").isFailure)
        coVerify(exactly = 1) { api.verificar(any()) }
    }

    // --- F2-T3: subida de archivos ---

    @Test
    fun crearTramite_subeLosArchivosEnBase64YGuardaSuIdDelServidor() = runBlocking {
        coEvery { api.subirArchivo(any()) } returns ArchivoGuardadoResponse(43)
        coEvery { api.createProcedure(any()) } returns respuesta(9, "ENVIADO")
        coEvery { api.createDocumento(any()) } returns DocumentoResponse(1, "hoja.pdf", "https://xano.test/vault/hoja.pdf")
        coEvery { api.getProcedure(9) } returns respuesta(9, "ENVIADO")
        coEvery { api.getDocumentos(9) } returns emptyList()

        repository.createProcedure(
            "11111111-1", "Demo", "Persona natural", TipoFirma.SIMPLE,
            documentos = listOf(Documento("content://hoja", "hoja.pdf", "application/pdf", 10))
        ).getOrThrow()

        coVerify {
            api.subirArchivo(
                match {
                    it.nombre == "hoja.pdf" && it.mimeType == "application/pdf" && it.tamanoBytes == 10L &&
                        it.contenido == java.util.Base64.getEncoder().encodeToString(ByteArray(10))
                }
            )
        }
        coVerify { api.createDocumento(match { it.uri == "xano-archivo://43" && it.mimeType == "application/pdf" }) }
    }

    @Test
    fun crearTramite_conLaFirmaManuscrita_noCuentaParaElMaximoDe3() = runBlocking {
        coEvery { api.subirArchivo(any()) } returns ArchivoGuardadoResponse(50)
        coEvery { api.createProcedure(any()) } returns respuesta(9, "ENVIADO")
        coEvery { api.createDocumento(any()) } returns DocumentoResponse(1, "x", "xano-archivo://50")
        coEvery { api.getProcedure(9) } returns respuesta(9, "ENVIADO")
        coEvery { api.getDocumentos(9) } returns emptyList()
        val documentos = (1..3).map { Documento("content://$it", "$it.pdf", "application/pdf", 10) } +
            Documento("file:///firma.png", FirmaManuscrita.NOMBRE_ARCHIVO, "image/png", 10)

        val resultado = repository.createProcedure("11111111-1", "Demo", "Persona natural", TipoFirma.SIMPLE, documentos = documentos)

        assertTrue(resultado.isSuccess)
        coVerify(exactly = 4) { api.createDocumento(any()) }
    }

    @Test
    fun unArchivoYaGuardadoEnElServidor_noSeVuelveASubir() = runBlocking {
        coEvery { api.createProcedure(any()) } returns respuesta(9, "ENVIADO")
        coEvery { api.createDocumento(any()) } returns DocumentoResponse(1, "hoja.pdf", "xano-archivo://7")
        coEvery { api.getProcedure(9) } returns respuesta(9, "ENVIADO")
        coEvery { api.getDocumentos(9) } returns emptyList()

        repository.createProcedure(
            "11111111-1", "Demo", "Persona natural", TipoFirma.SIMPLE,
            documentos = listOf(Documento("xano-archivo://7", "hoja.pdf", "application/pdf", 10))
        ).getOrThrow()

        coVerify(exactly = 0) { api.subirArchivo(any()) }
        coVerify { api.createDocumento(match { it.uri == "xano-archivo://7" }) }
    }

    @Test
    fun archivoDeMasDe2Mb_noSeSubeYSeExplica() = runBlocking {
        val archivosGrandes = FakeArchivos().apply { bytes = ByteArray((ValidadorArchivos.MAX_BYTES + 1).toInt()) }
        val repo = ProcedureRepositoryImpl(api, sesion, FakeProcedureDao(), archivosGrandes)

        val resultado = repo.createProcedure(
            "11111111-1", "Demo", "Persona natural", TipoFirma.SIMPLE,
            documentos = listOf(Documento("content://grande", "grande.pdf", "application/pdf", 10))
        )

        assertEquals("\"grande.pdf\" pesa más de lo que acepta el servidor (2 MB)", resultado.exceptionOrNull()?.message)
        coVerify(exactly = 0) { api.createProcedure(any()) }
    }

    @Test
    fun crearTramite_siXanoAunNoTieneElEndpointDeArchivos_guardaLaUriComoAntes() = runBlocking {
        coEvery { api.subirArchivo(any()) } throws errorHttp(404)
        coEvery { api.createProcedure(any()) } returns respuesta(9, "ENVIADO")
        coEvery { api.createDocumento(any()) } returns DocumentoResponse(1, "hoja.pdf", "content://hoja")
        coEvery { api.getProcedure(9) } returns respuesta(9, "ENVIADO")
        coEvery { api.getDocumentos(9) } returns emptyList()

        val resultado = repository.createProcedure(
            "11111111-1", "Demo", "Persona natural", TipoFirma.SIMPLE,
            documentos = listOf(Documento("content://hoja", "hoja.pdf", "application/pdf", 10))
        )

        assertTrue(resultado.isSuccess)
        coVerify { api.createDocumento(match { it.uri == "content://hoja" }) }
    }

    @Test
    fun crearTramite_conMasDe3Documentos_noLlamaAlServidor() = runBlocking {
        val documentos = (1..4).map { Documento("content://$it", "$it.pdf") }

        val resultado = repository.createProcedure("11111111-1", "Demo", "Persona natural", TipoFirma.SIMPLE, documentos = documentos)

        assertEquals("Puedes adjuntar hasta 3 documentos por trámite", resultado.exceptionOrNull()?.message)
        coVerify(exactly = 0) { api.createProcedure(any()) }
    }

    // --- F3-T3: formatos ---

    @Test
    fun crearTramiteDesdeFormato_enviaElFormatoYSusDatos() = runBlocking {
        coEvery { api.createProcedure(any()) } returns respuesta(9, "ENVIADO")
        coEvery { api.getProcedure(9) } returns respuesta(9, "ENVIADO")
        coEvery { api.getDocumentos(9) } returns emptyList()

        repository.createProcedure(
            "11111111-1", "Demo", "Persona natural", TipoFirma.SIMPLE,
            formatoId = "2", datosFormato = mapOf("mandatario" to "Mandatario Demo")
        ).getOrThrow()

        coVerify { api.createProcedure(match { it.formatoId == 2 && it.datosFormato == mapOf("mandatario" to "Mandatario Demo") }) }
    }

    @Test
    fun crearTramiteSinFormato_noEnviaCamposDeFormato() = runBlocking {
        coEvery { api.createProcedure(any()) } returns respuesta(9, "ENVIADO")
        coEvery { api.getProcedure(9) } returns respuesta(9, "ENVIADO")
        coEvery { api.getDocumentos(9) } returns emptyList()

        repository.createProcedure("11111111-1", "Demo", "Persona natural", TipoFirma.SIMPLE).getOrThrow()

        coVerify { api.createProcedure(match { it.formatoId == null && it.datosFormato == null }) }
    }

    @Test
    fun getFormatos_ordenaPorCategoriaYNombre_y404EsNoEncontrado() = runBlocking {
        coEvery { api.getFormatos() } returns listOf(
            FormatoResponse(2, "B", "Poder simple", "Personal", "", listOf("Simple"), 2990),
            FormatoResponse(1, "A", "Finiquito", "Laboral", "", listOf("Avanzada"), 3990),
            FormatoResponse(3, "C", "Declaración jurada", "Personal", "", listOf("Simple"), 2990)
        )

        assertEquals(listOf("1", "3", "2"), repository.getFormatos().getOrThrow().map { it.id })

        coEvery { api.getFormatos() } throws errorHttp(404)
        assertTrue(repository.getFormatos().exceptionOrNull() is NoEncontradoException)
    }
}
