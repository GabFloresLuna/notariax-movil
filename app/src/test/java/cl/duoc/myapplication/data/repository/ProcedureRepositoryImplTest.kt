package cl.duoc.myapplication.data.repository

import cl.duoc.myapplication.data.archivos.FakeArchivos
import cl.duoc.myapplication.data.local.FakeProcedureDao
import cl.duoc.myapplication.data.remote.ApiService
import cl.duoc.myapplication.data.session.FakeSessionManager
import cl.duoc.myapplication.model.DocumentoResponse
import cl.duoc.myapplication.model.ProcedureResponse
import cl.duoc.myapplication.model.ProcedureStatus
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProcedureRepositoryImplTest {

    // La API es simulada: no se usa internet. La sesión y Room son versiones falsas en memoria
    private val api = mockk<ApiService>()
    private val sesion = FakeSessionManager()
    private val dao = FakeProcedureDao()
    private val repository = ProcedureRepositoryImpl(api, sesion, dao, FakeArchivos())

    private fun respuesta(id: Int, estado: String = "APROBADO", documentos: List<DocumentoResponse>? = null) =
        ProcedureResponse(
            id = id, createdAt = null, rut = "11.111.111-1", nombreCompleto = "Juan Pérez",
            tipoPersona = "Persona natural", tipoFirma = "Simple", estado = estado,
            direccion = null, representante = null, mecanismoFirma = null, documentos = documentos
        )

    @Test
    fun getProcedures_sinSesion_devuelveErrorYNoLlamaALaApi() = runBlocking {
        sesion.token = null

        val resultado = repository.getProcedures()

        assertTrue(resultado.exceptionOrNull() is SesionExpiradaException)
        assertEquals("Inicia sesión o crea tu cuenta para continuar", resultado.exceptionOrNull()?.message)
        coVerify(exactly = 0) { api.getProcedures() }
    }

    @Test
    fun getProcedures_conVariosTramites_haceUnaSolaPeticion() = runBlocking {
        sesion.token = "abc"
        coEvery { api.getProcedures() } returns (1..10).map { respuesta(it) }

        val resultado = repository.getProcedures()

        assertEquals(10, resultado.getOrNull()?.size)
        coVerify(exactly = 1) { api.getProcedures() }
        // Antes se pedían los documentos de cada trámite (N+1)
        coVerify(exactly = 0) { api.getDocumentos(any()) }
    }

    @Test
    fun getProcedures_ordenaDelMasNuevoAlMasAntiguoYMarcaLosDocumentosSinCargar() = runBlocking {
        sesion.token = "abc"
        coEvery { api.getProcedures() } returns listOf(respuesta(1), respuesta(3, "PENDIENTE"), respuesta(2))

        val tramites = repository.getProcedures().getOrNull()!!

        assertEquals(listOf("3", "2", "1"), tramites.map { it.id })
        // El estado legado "PENDIENTE" se lee como ENVIADO (mapeo de la Fase 2)
        assertEquals(ProcedureStatus.ENVIADO, tramites[0].estado)
        assertFalse(tramites[0].documentosCargados)
    }

    @Test
    fun getProcedures_conDocumentosAnidados_losUsaSinPeticionesExtra() = runBlocking {
        sesion.token = "abc"
        val doc = DocumentoResponse(id = 10, nombre = "hoja.pdf", uri = "content://hoja")
        coEvery { api.getProcedures() } returns listOf(respuesta(1, documentos = listOf(doc)))

        val tramite = repository.getProcedures().getOrNull()!!.single()

        assertTrue(tramite.documentosCargados)
        assertEquals("hoja.pdf", tramite.documentos[0].nombre)
        coVerify(exactly = 0) { api.getDocumentos(any()) }
    }

    @Test
    fun getProcedures_guardaLaListaEnLaCacheYBorraLosQueYaNoExisten() = runBlocking {
        sesion.token = "abc"
        coEvery { api.getProcedures() } returns listOf(respuesta(1), respuesta(2))
        repository.getProcedures()

        coEvery { api.getProcedures() } returns listOf(respuesta(2))
        repository.getProcedures()

        assertEquals(listOf("2"), repository.getCachedProcedures().map { it.id })
    }

    @Test
    fun getProcedures_sinInternet_devuelveSinConexionYLaCacheSigueIntacta() = runBlocking {
        sesion.token = "abc"
        coEvery { api.getProcedures() } returns listOf(respuesta(1))
        repository.getProcedures()

        coEvery { api.getProcedures() } throws IOException("sin red")
        val resultado = repository.getProcedures()

        assertTrue(resultado.exceptionOrNull() is SinConexionException)
        assertEquals(listOf("1"), repository.getCachedProcedures().map { it.id })
    }

    @Test
    fun getProcedure_pideTambienLosDocumentosDeEseTramite() = runBlocking {
        sesion.token = "abc"
        coEvery { api.getProcedure(1) } returns respuesta(1)
        coEvery { api.getDocumentos(1) } returns
            listOf(DocumentoResponse(id = 10, nombre = "hoja.pdf", uri = "content://hoja"))

        val tramite = repository.getProcedure("1").getOrNull()!!

        assertTrue(tramite.documentosCargados)
        assertEquals("hoja.pdf", tramite.documentos[0].nombre)
    }
}
