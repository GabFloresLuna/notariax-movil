package cl.duoc.myapplication.demo

import cl.duoc.myapplication.data.repository.SinPermisoException
import cl.duoc.myapplication.model.DatosTramite
import cl.duoc.myapplication.model.Firmante
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.model.TipoFirma
import cl.duoc.myapplication.model.TipoPersona
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** F6-T4 en la demo: el trámite de empresa espera a todos los firmantes antes de llegar al notario. */
class DemoMultiFirmaTest {

    private val sesion = DemoSessionManager()
    private val auth = DemoAuthRepository(sesion)
    private val tramites = DemoProcedureRepository(sesion, esperaMs = 0)

    private val uno = Firmante("Socia Demo Uno", "socia.uno@notariax.test")
    private val dos = Firmante("Socio Demo Dos", "socio.dos@notariax.test")

    private val datos = DatosTramite(
        rut = DemoData.rut(76123456), nombreCompleto = "Empresa Demo SpA", tipoPersona = TipoPersona.EMPRESA,
        tipoFirma = TipoFirma.AVANZADA, direccion = "Calle Ficticia 123", representante = "Rep. Legal Demo",
        firmantes = listOf(uno, dos)
    )

    @Test
    fun conFirmantes_esperaATodosYConElUltimoLlegaAlNotario() = runBlocking {
        auth.login("empresa.demo@notariax.test", DemoData.PASSWORD_DEMO)
        val borrador = tramites.guardarBorrador(null, datos).getOrThrow()

        val firmado = tramites.enviarBorrador(borrador.id, datos, emptyList(), "E-token").getOrThrow()
        assertEquals(ProcedureStatus.PENDIENTE_FIRMA, firmado.estado)

        val conUno = tramites.firmarComoFirmante(borrador.id, uno.correo).getOrThrow()
        assertEquals(ProcedureStatus.PENDIENTE_FIRMA, conUno.estado)
        assertTrue(conUno.firmantes.first().firmo)

        val enviado = tramites.firmarComoFirmante(borrador.id, dos.correo).getOrThrow()
        assertEquals(ProcedureStatus.ENVIADO, enviado.estado)

        val historial = tramites.getEventos(borrador.id).getOrThrow()
        assertEquals(
            listOf(ProcedureStatus.BORRADOR, ProcedureStatus.PENDIENTE_FIRMA, ProcedureStatus.ENVIADO),
            historial.map { it.estadoNuevo }
        )
        assertTrue(historial.last().comentario!!.contains("enviado al notario"))
        // Ya enviado, no se puede volver a firmar
        assertTrue(tramites.firmarComoFirmante(borrador.id, dos.correo).isFailure)
    }

    @Test
    fun createProcedureConFirmantes_tambienQuedaEsperando() = runBlocking {
        auth.login("empresa.demo@notariax.test", DemoData.PASSWORD_DEMO)

        val creado = tramites.createProcedure(
            rut = datos.rut, nombreCompleto = datos.nombreCompleto, tipoPersona = datos.tipoPersona,
            tipoFirma = datos.tipoFirma, mecanismoFirma = "E-token", firmantes = listOf(uno)
        ).getOrThrow()

        assertEquals(ProcedureStatus.PENDIENTE_FIRMA, creado.estado)
        assertTrue(tramites.getBandejaNotarioComoNotario().none { it.id == creado.id })
    }

    @Test
    fun sinFirmantes_seEnviaComoSiempre() = runBlocking {
        auth.login("empresa.demo@notariax.test", DemoData.PASSWORD_DEMO)
        val borrador = tramites.guardarBorrador(null, datos.copy(firmantes = emptyList())).getOrThrow()

        val enviado = tramites.enviarBorrador(borrador.id, datos.copy(firmantes = emptyList()), emptyList(), "E-token").getOrThrow()

        assertEquals(ProcedureStatus.ENVIADO, enviado.estado)
    }

    @Test
    fun elNotarioNoPuedeSimularFirmas() = runBlocking {
        auth.login("notario.demo@notariax.test", DemoData.PASSWORD_DEMO)

        val resultado = tramites.firmarComoFirmante("14", "socio.dos@notariax.test")

        assertTrue(resultado.exceptionOrNull() is SinPermisoException)
    }

    @Test
    fun datosSemilla_traenUnTramiteDeEmpresaConUnaFirmaPendiente() = runBlocking {
        auth.login("empresa.demo@notariax.test", DemoData.PASSWORD_DEMO)

        val tramite = tramites.getProcedure("14").getOrThrow()

        assertEquals(ProcedureStatus.PENDIENTE_FIRMA, tramite.estado)
        assertEquals(1, tramite.firmantes.count { !it.firmo })
        assertTrue(tramite.firmantes.all { it.correo.endsWith("@notariax.test") })
        val enviado = tramites.firmarComoFirmante("14", "socio.dos@notariax.test").getOrThrow()
        assertEquals(ProcedureStatus.ENVIADO, enviado.estado)
    }

    private suspend fun DemoProcedureRepository.getBandejaNotarioComoNotario() = run {
        auth.login("notario.demo@notariax.test", DemoData.PASSWORD_DEMO)
        getBandejaNotario().getOrThrow()
    }
}
