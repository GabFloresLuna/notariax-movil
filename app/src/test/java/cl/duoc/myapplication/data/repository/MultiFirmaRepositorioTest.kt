package cl.duoc.myapplication.data.repository

import cl.duoc.myapplication.data.archivos.FakeArchivos
import cl.duoc.myapplication.data.local.FakeProcedureDao
import cl.duoc.myapplication.data.remote.ApiService
import cl.duoc.myapplication.data.session.FakeSessionManager
import cl.duoc.myapplication.model.DatosTramite
import cl.duoc.myapplication.model.Firmante
import cl.duoc.myapplication.model.FirmanteApi
import cl.duoc.myapplication.model.ProcedureResponse
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.model.TipoFirma
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** F6-T4 contra Xano: columna JSON "firmantes" del trámite y firma simulada de cada invitado. */
class MultiFirmaRepositorioTest {

    private val api = mockk<ApiService>()
    private val repository = ProcedureRepositoryImpl(api, FakeSessionManager(token = "abc"), FakeProcedureDao(), FakeArchivos())

    private val uno = Firmante("Socia Demo Uno", "socia.uno@notariax.test")
    private val dos = Firmante("Socio Demo Dos", "socio.dos@notariax.test")

    private val datos = DatosTramite(
        rut = "76.123.456-0", nombreCompleto = "Empresa Demo SpA", tipoPersona = "Empresa",
        tipoFirma = TipoFirma.AVANZADA, direccion = "Calle Ficticia 123", representante = "Rep. Legal Demo",
        firmantes = listOf(uno, dos)
    )

    private fun respuesta(estado: String, firmantes: List<FirmanteApi>? = null) = ProcedureResponse(
        id = 50, createdAt = 1L, rut = "76.123.456-0", nombreCompleto = "Empresa Demo SpA", tipoPersona = "Empresa",
        tipoFirma = "Avanzada", estado = estado, direccion = null, representante = null, mecanismoFirma = "E-token",
        firmantes = firmantes
    )

    private fun api(firmante: Firmante, firmadoEn: Long? = null) = FirmanteApi(firmante.nombre, firmante.correo, firmadoEn)

    @Test
    fun enviarConFirmantesPendientes_quedaEnPendienteFirma() = runBlocking {
        val conFirmantes = listOf(api(uno), api(dos))
        coEvery { api.getProcedure(50) } returnsMany listOf(respuesta("BORRADOR"), respuesta("PENDIENTE_FIRMA", conFirmantes))
        coEvery { api.patchProcedure(50, any()) } returns respuesta("PENDIENTE_FIRMA", conFirmantes)
        coEvery { api.getDocumentos(50) } returns emptyList()

        val enviado = repository.enviarBorrador("50", datos, emptyList(), "E-token").getOrThrow()

        assertEquals(ProcedureStatus.PENDIENTE_FIRMA, enviado.estado)
        assertEquals(listOf(uno, dos), enviado.firmantes)
        coVerify(exactly = 0) { api.patchProcedure(50, match { it.estado == "ENVIADO" }) }
    }

    @Test
    fun siXanoNoTieneLaColumna_seEnviaIgualParaNoTrabarElTramite() = runBlocking {
        coEvery { api.getProcedure(50) } returnsMany listOf(respuesta("BORRADOR"), respuesta("ENVIADO"))
        coEvery { api.patchProcedure(50, any()) } returns respuesta("PENDIENTE_FIRMA", firmantes = null)
        coEvery { api.getDocumentos(50) } returns emptyList()

        val enviado = repository.enviarBorrador("50", datos, emptyList(), "E-token").getOrThrow()

        assertEquals(ProcedureStatus.ENVIADO, enviado.estado)
        coVerify { api.patchProcedure(50, match { it.estado == "ENVIADO" }) }
    }

    @Test
    fun firmaDelUltimo_mandaLosFirmantesYPasaAEnviado() = runBlocking {
        coEvery { api.getProcedure(50) } returnsMany listOf(
            respuesta("PENDIENTE_FIRMA", listOf(api(uno, 10), api(dos))),
            respuesta("ENVIADO", listOf(api(uno, 10), api(dos, 20)))
        )
        coEvery { api.patchProcedure(50, any()) } returns respuesta("ENVIADO", listOf(api(uno, 10), api(dos, 20)))
        coEvery { api.getDocumentos(50) } returns emptyList()

        val tramite = repository.firmarComoFirmante("50", dos.correo).getOrThrow()

        assertEquals(ProcedureStatus.ENVIADO, tramite.estado)
        coVerify {
            api.patchProcedure(
                50,
                match { cuerpo ->
                    cuerpo.estado == "ENVIADO" && cuerpo.firmantes?.all { it.firmadoEn != null } == true
                }
            )
        }
    }

    @Test
    fun firmaDeUnoQueNoEsElUltimo_noCambiaElEstado() = runBlocking {
        coEvery { api.getProcedure(50) } returns respuesta("PENDIENTE_FIRMA", listOf(api(uno), api(dos)))
        coEvery { api.patchProcedure(50, any()) } returns respuesta("PENDIENTE_FIRMA", listOf(api(uno, 10), api(dos)))
        coEvery { api.getDocumentos(50) } returns emptyList()

        repository.firmarComoFirmante("50", uno.correo).getOrThrow()

        coVerify { api.patchProcedure(50, match { it.estado == null && it.firmantes?.count { f -> f.firmadoEn != null } == 1 }) }
    }

    @Test
    fun firmarUnTramiteQueYaNoEsperaFirmas_fallaConMensaje() = runBlocking {
        coEvery { api.getProcedure(50) } returns respuesta("ENVIADO", listOf(api(uno, 10)))

        val error = repository.firmarComoFirmante("50", uno.correo).exceptionOrNull()

        assertEquals("El trámite ya no espera firmas", error?.message)
    }

    @Test
    fun firmantesEnLaCache_seLeenYLosDanadosSeDescartan() {
        val guardado = respuesta("PENDIENTE_FIRMA", listOf(api(uno, 10), FirmanteApi("Sin correo", null))).toEntity()

        assertEquals(listOf(uno.copy(firmadoEn = 10)), guardado.toDomain(emptyList()).firmantes)
        assertTrue(leerFirmantes("no es json").isEmpty())
    }
}
