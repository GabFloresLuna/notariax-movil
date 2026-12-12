package cl.duoc.myapplication.demo

import cl.duoc.myapplication.model.DatosTramite
import cl.duoc.myapplication.model.Documento
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.model.TipoFirma
import cl.duoc.myapplication.model.TipoPersona
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Borradores en la demo (F3-T5): mismas reglas que en Xano. */
class DemoBorradoresTest {

    private val sesion = DemoSessionManager()
    private val auth = DemoAuthRepository(sesion)
    private val tramites = DemoProcedureRepository(sesion, esperaMs = 0)

    private val datos = DatosTramite(
        rut = DemoData.rut(30303030), nombreCompleto = "Nuevo Demo", tipoPersona = TipoPersona.NATURAL,
        tipoFirma = TipoFirma.SIMPLE, formatoId = "2", datosFormato = mapOf("mandatario" to "Mandatario Demo")
    )

    @Test
    fun borrador_seCreaSeActualizaYSeEnvia_conSuHistorial() = runBlocking {
        auth.login("cliente.demo@notariax.test", DemoData.PASSWORD_DEMO)

        val borrador = tramites.guardarBorrador(null, datos).getOrThrow()
        assertEquals(ProcedureStatus.BORRADOR, borrador.estado)
        assertEquals("2", borrador.formatoId)

        tramites.guardarBorrador(borrador.id, datos.copy(nombreCompleto = "Nuevo Demo Editado")).getOrThrow()
        val enviado = tramites.enviarBorrador(
            borrador.id, datos, listOf(Documento("demo://x", "Poder simple.pdf", "application/pdf", 10)), "Firma manuscrita digital"
        ).getOrThrow()

        assertEquals(ProcedureStatus.ENVIADO, enviado.estado)
        assertEquals(1, enviado.documentos.size)
        val historial = tramites.getEventos(borrador.id).getOrThrow().map { it.estadoNuevo }
        assertEquals(listOf(ProcedureStatus.BORRADOR, ProcedureStatus.PENDIENTE_FIRMA, ProcedureStatus.ENVIADO), historial)
        // Ya enviado, no se puede volver a enviar ni eliminar
        assertTrue(tramites.enviarBorrador(borrador.id, datos, emptyList(), "x").isFailure)
        assertTrue(tramites.eliminarBorrador(borrador.id).isFailure)
    }

    @Test
    fun eliminarBorrador_loQuitaDeLaLista() = runBlocking {
        auth.login("cliente.demo@notariax.test", DemoData.PASSWORD_DEMO)
        val borrador = tramites.guardarBorrador(null, datos).getOrThrow()

        tramites.eliminarBorrador(borrador.id).getOrThrow()

        assertTrue(tramites.getProcedures().getOrThrow().none { it.id == borrador.id })
    }
}
