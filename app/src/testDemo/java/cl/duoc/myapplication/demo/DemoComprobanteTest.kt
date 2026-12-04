package cl.duoc.myapplication.demo

import cl.duoc.myapplication.domain.CodigoVerificacion
import cl.duoc.myapplication.model.DatosTramite
import cl.duoc.myapplication.model.Documento
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.model.TipoFirma
import cl.duoc.myapplication.model.TipoPersona
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** F4-T4: el código NX nace al firmar (comprobante) y es el mismo que queda al finalizar. */
class DemoComprobanteTest {

    private val sesion = DemoSessionManager()
    private val auth = DemoAuthRepository(sesion)
    private val tramites = DemoProcedureRepository(sesion, esperaMs = 0)

    private val datos = DatosTramite(
        rut = DemoData.rut(30303030), nombreCompleto = "Nuevo Demo", tipoPersona = TipoPersona.NATURAL,
        tipoFirma = TipoFirma.SIMPLE, formatoId = "2", datosFormato = mapOf("mandatario" to "Mandatario Demo")
    )

    private fun entrarComo(usuario: String) = runBlocking {
        auth.login("$usuario.demo@notariax.test", DemoData.PASSWORD_DEMO)
    }

    @Test
    fun alEnviarElBorrador_yaTieneCodigo_yEsElMismoAlFinalizar() = runBlocking {
        entrarComo("cliente")
        val borrador = tramites.guardarBorrador(null, datos).getOrThrow()
        val enviado = tramites.enviarBorrador(
            borrador.id, datos, listOf(Documento("demo://x", "Poder simple.pdf", "application/pdf", 10)), "Firma manuscrita digital"
        ).getOrThrow()
        val codigo = enviado.codigoVerificacion!!
        assertTrue(CodigoVerificacion.esValido(codigo))

        entrarComo("notario")
        tramites.tomar(enviado.id).getOrThrow()
        val final = tramites.aprobar(enviado.id).getOrThrow()

        assertEquals(ProcedureStatus.FINALIZADO, final.estado)
        assertEquals(codigo, final.codigoVerificacion)
        // El verificador público lo reconoce como válido
        assertTrue(tramites.verificar(codigo).getOrThrow().valido)
    }

    @Test
    fun antesDeFinalizar_elVerificadorNoLoDaPorValido() = runBlocking {
        entrarComo("cliente")
        val borrador = tramites.guardarBorrador(null, datos).getOrThrow()
        val codigo = tramites.enviarBorrador(
            borrador.id, datos, listOf(Documento("demo://x", "Poder simple.pdf", "application/pdf", 10)), "Firma manuscrita digital"
        ).getOrThrow().codigoVerificacion!!

        val resultado = tramites.verificar(codigo).getOrThrow()
        assertEquals(false, resultado.valido)
        assertEquals(ProcedureStatus.ENVIADO, resultado.estado)
    }

    @Test
    fun crearYFirmarDeUnaVez_tambienEntregaCodigo() = runBlocking {
        entrarComo("cliente")
        val creado = tramites.createProcedure(
            rut = DemoData.rut(30303030), nombreCompleto = "Nuevo Demo", tipoPersona = TipoPersona.NATURAL,
            tipoFirma = TipoFirma.SIMPLE, direccion = "", representante = "",
            documentos = listOf(Documento("demo://x", "Contrato.pdf", "application/pdf", 10)),
            mecanismoFirma = "Firma manuscrita digital", formatoId = null, datosFormato = emptyMap()
        ).getOrThrow()

        assertTrue(CodigoVerificacion.esValido(creado.codigoVerificacion!!))
    }
}
