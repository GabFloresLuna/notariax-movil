package cl.duoc.myapplication.demo

import cl.duoc.myapplication.data.repository.SinPermisoException
import cl.duoc.myapplication.domain.CodigoVerificacion
import cl.duoc.myapplication.domain.ProcedureStateMachine
import cl.duoc.myapplication.domain.TransicionInvalidaException
import cl.duoc.myapplication.model.NuevaObservacion
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.model.Rol
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** El repositorio demo hace de servidor: valida cada cambio por rol y deja historial. */
class DemoCicloDeVidaTest {

    private val sesion = DemoSessionManager()
    private val auth = DemoAuthRepository(sesion)
    private val tramites = DemoProcedureRepository(sesion, esperaMs = 0)

    private fun entrarComo(usuario: String) = runBlocking {
        auth.login("$usuario.demo@notariax.test", DemoData.PASSWORD_DEMO)
    }

    // Ids de los datos semilla (ver DemoData); todos son de cliente.demo (persona natural)
    private val enviado = "13"
    private val enRevision = "10"
    private val observado = "9"
    private val finalizado = "6"

    @Test
    fun historialSemilla_esCoherenteConElEstadoYConLaMaquina() = runBlocking {
        // El notario ve todos los trámites, así se revisa el historial de cada uno
        entrarComo("notario")
        tramites.getProcedures().getOrThrow().forEach { tramite ->
            val historial = tramites.getEventos(tramite.id).getOrThrow()
            assertEquals("Último evento de ${tramite.id}", tramite.estado, historial.last().estadoNuevo)
            assertNull(historial.first().estadoAnterior)
            historial.zipWithNext().forEach { (a, b) ->
                assertEquals(a.estadoNuevo, b.estadoAnterior)
                assertTrue(ProcedureStateMachine.puedeTransicionar(b.estadoAnterior!!, b.estadoNuevo, b.actorRol))
                assertTrue(a.creadoEn <= b.creadoEn)
            }
        }
    }

    @Test
    fun cliente_cancelaUnTramiteEnviado_yQuedaElEvento() = runBlocking {
        entrarComo("cliente")

        val cancelado = tramites.cancelar(enviado, "Ya no lo necesito").getOrThrow()

        assertEquals(ProcedureStatus.CANCELADO, cancelado.estado)
        val ultimo = tramites.getEventos(enviado).getOrThrow().last()
        assertEquals(ProcedureStatus.ENVIADO, ultimo.estadoAnterior)
        assertEquals(Rol.CLIENTE, ultimo.actorRol)
        assertEquals("Ya no lo necesito", ultimo.comentario)
    }

    @Test
    fun cliente_noPuedeAprobarSuPropioTramite_403() = runBlocking {
        entrarComo("cliente")

        val resultado = tramites.aprobar(enRevision)

        assertTrue(resultado.exceptionOrNull() is SinPermisoException)
        assertEquals(ProcedureStatus.EN_REVISION, tramites.getProcedure(enRevision).getOrThrow().estado)
    }

    @Test
    fun cliente_noPuedeCancelarUnTramiteEnRevision() = runBlocking {
        entrarComo("cliente")

        val error = tramites.cancelar(enRevision).exceptionOrNull()

        assertTrue(error is TransicionInvalidaException)
        assertEquals("Un trámite en revisión no puede pasar a cancelado", error?.message)
    }

    @Test
    fun notario_tomaYApruebaYElSistemaFinalizaConCodigo() = runBlocking {
        entrarComo("notario")

        tramites.tomar(enviado).getOrThrow()
        val final = tramites.aprobar(enviado).getOrThrow()

        assertEquals(ProcedureStatus.FINALIZADO, final.estado)
        assertTrue(CodigoVerificacion.esValido(final.codigoVerificacion!!))
        val pasos = tramites.getEventos(enviado).getOrThrow().takeLast(3).map { it.estadoNuevo to it.actorRol }
        assertEquals(
            listOf(
                ProcedureStatus.EN_REVISION to Rol.NOTARIO,
                ProcedureStatus.APROBADO to Rol.NOTARIO,
                ProcedureStatus.FINALIZADO to Rol.SISTEMA
            ),
            pasos
        )
    }

    @Test
    fun notario_observa_yElClienteReenviaConLasObservacionesResueltas() = runBlocking {
        entrarComo("notario")
        tramites.observar(enRevision, listOf("Falta la página 2", "  ")).getOrThrow()

        entrarComo("cliente")
        val pendientes = tramites.getObservaciones(enRevision).getOrThrow()
        assertEquals(listOf("Falta la página 2"), pendientes.map { it.texto })
        assertFalse(pendientes.single().resuelta)

        val reenviado = tramites.reenviar(enRevision).getOrThrow()

        assertEquals(ProcedureStatus.ENVIADO, reenviado.estado)
        assertTrue(tramites.getObservaciones(enRevision).getOrThrow().all { it.resuelta })
    }

    @Test
    fun devolverConDocumento_elClienteVeAQueDocumentoSeRefiere() = runBlocking {
        entrarComo("notario")
        tramites.devolver(
            enRevision,
            listOf(NuevaObservacion("La página 2 no se lee", "respaldo.pdf"), NuevaObservacion("Falta la fecha"))
        ).getOrThrow()

        entrarComo("cliente")
        val pendientes = tramites.getObservaciones(enRevision).getOrThrow().filter { !it.resuelta }
        assertEquals(listOf("respaldo.pdf", null), pendientes.map { it.documentoNombre })
        assertEquals(ProcedureStatus.OBSERVADO, tramites.getProcedure(enRevision).getOrThrow().estado)
    }

    @Test
    fun observarSinTexto_oRechazarSinMotivo_noCambiaNada() = runBlocking {
        entrarComo("notario")

        assertTrue(tramites.observar(enRevision, listOf(" ")).isFailure)
        assertEquals("El motivo del rechazo es obligatorio", tramites.rechazar(enRevision, "").exceptionOrNull()?.message)
        assertEquals(ProcedureStatus.EN_REVISION, tramites.getProcedure(enRevision).getOrThrow().estado)
    }

    @Test
    fun bandeja_soloParaNotario_yLosMasAntiguosPrimero() = runBlocking {
        entrarComo("cliente")
        assertTrue(tramites.getBandejaNotario().exceptionOrNull() is SinPermisoException)

        entrarComo("notario")
        val bandeja = tramites.getBandejaNotario().getOrThrow()
        assertTrue(bandeja.all { it.estado in setOf(ProcedureStatus.ENVIADO, ProcedureStatus.EN_REVISION, ProcedureStatus.OBSERVADO) })
        assertEquals(bandeja.sortedBy { it.creadoEn }, bandeja)
        assertTrue(bandeja.any { it.id == observado })
    }

    @Test
    fun verificar_codigoDeTramiteFinalizado_esValidoYSinDatosPersonales() = runBlocking {
        entrarComo("cliente")
        val codigo = tramites.getCachedProcedures().first { it.id == finalizado }.codigoVerificacion!!
        sesion.cerrarSesion() // el verificador es público

        val resultado = tramites.verificar(codigo.lowercase().removePrefix("nx-")).getOrThrow()

        assertTrue(resultado.valido)
        assertEquals(codigo, resultado.codigo)
        assertEquals(ProcedureStatus.FINALIZADO, resultado.estado)
    }

    @Test
    fun verificar_codigoInexistente_noEsValido_yFormatoMaloEsError() = runBlocking {
        assertFalse(tramites.verificar("NX-ZZZZZZ").getOrThrow().valido)
        assertTrue(tramites.verificar("hola").isFailure)
    }
}
