package cl.duoc.myapplication.demo

import cl.duoc.myapplication.model.Documento
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.model.ReemplazoDocumento
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Corrección tras observaciones en la demo (F3-T6): trámite 9, OBSERVADO con 2 observaciones. */
class DemoCorreccionTest {

    private val sesion = DemoSessionManager()
    private val auth = DemoAuthRepository(sesion)
    private val tramites = DemoProcedureRepository(sesion, esperaMs = 0)

    @Test
    fun reenviarCorregido_subeLaVersion_resuelveObservacionesYDejaElResumenEnElHistorial() = runBlocking {
        auth.login("cliente.demo@notariax.test", DemoData.PASSWORD_DEMO)
        val tramite = tramites.getProcedure("9").getOrThrow()
        val anexo = tramite.documentos.first { it.nombre == "Anexo demo.pdf" }

        val reenviado = tramites.reenviarCorregido(
            "9", null, listOf(ReemplazoDocumento(anexo, Documento("file:///anexo2.pdf", "Anexo firmado.pdf", "application/pdf", 10))),
            "Corregido por el cliente."
        ).getOrThrow()

        assertEquals(ProcedureStatus.ENVIADO, reenviado.estado)
        val nuevo = reenviado.documentos.first { it.nombre == "Anexo firmado.pdf" }
        assertEquals(2, nuevo.version)
        assertEquals(2, reenviado.documentos.size)
        assertTrue(tramites.getObservaciones("9").getOrThrow().all { it.resuelta })
        val ultimo = tramites.getEventos("9").getOrThrow().last()
        assertEquals(ProcedureStatus.ENVIADO, ultimo.estadoNuevo)
        assertEquals("Corregido por el cliente.", ultimo.comentario)
    }

    @Test
    fun soloSeCorrigeUnTramiteObservado() = runBlocking {
        auth.login("cliente.demo@notariax.test", DemoData.PASSWORD_DEMO)
        val enviado = tramites.getProcedures().getOrThrow().first { it.estado == ProcedureStatus.ENVIADO }

        assertTrue(tramites.reenviarCorregido(enviado.id, null, emptyList(), "x").isFailure)
    }
}
