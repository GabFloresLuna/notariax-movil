package cl.duoc.myapplication.viewmodel

import app.cash.turbine.test
import cl.duoc.myapplication.data.archivos.FakeArchivos
import cl.duoc.myapplication.data.repository.FakeProcedureRepository
import cl.duoc.myapplication.data.repository.NoEncontradoException
import cl.duoc.myapplication.data.repository.SinConexionException
import cl.duoc.myapplication.data.session.FakeSessionManager
import cl.duoc.myapplication.model.EventoTramite
import cl.duoc.myapplication.model.Observacion
import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.model.Rol
import cl.duoc.myapplication.model.TipoFirma
import cl.duoc.myapplication.ui.components.EstadoDeEvento
import cl.duoc.myapplication.ui.screen.paraTimeline
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DetalleTramiteViewModelTest {

    @Before fun usarDispatcherDePrueba() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun restaurarDispatcher() = Dispatchers.resetMain()

    private fun tramite(estado: ProcedureStatus, codigo: String? = null) = Procedure(
        id = "7", rut = "11111111-1", nombreCompleto = "Ana Demostración", tipoPersona = "Persona natural",
        tipoFirma = TipoFirma.SIMPLE, estado = estado, creadoEn = 1L, codigoVerificacion = codigo
    )

    private fun evento(id: String, desde: ProcedureStatus?, hacia: ProcedureStatus, en: Long, rol: Rol = Rol.CLIENTE) =
        EventoTramite(id, "7", rol, "Ana Demostración", desde, hacia, null, en)

    private val historial = listOf(
        evento("1", null, ProcedureStatus.BORRADOR, 10),
        evento("2", ProcedureStatus.BORRADOR, ProcedureStatus.PENDIENTE_FIRMA, 20),
        evento("3", ProcedureStatus.PENDIENTE_FIRMA, ProcedureStatus.ENVIADO, 30)
    )

    private val repositorio = FakeProcedureRepository(
        detalle = Result.success(tramite(ProcedureStatus.ENVIADO)),
        eventos = Result.success(historial)
    )
    private val viewModel = DetalleTramiteViewModel(repositorio, FakeSessionManager(token = "abc"), FakeArchivos())

    @Test
    fun cargar_muestraTramiteHistorialYFechaDeFirma() {
        viewModel.cargar("7")

        val estado = viewModel.uiState.value
        assertEquals(ProcedureStatus.ENVIADO, estado.tramite?.estado)
        assertEquals(3, estado.eventos.size)
        assertEquals(30L, estado.firmadoEn)
        assertFalse(estado.isLoading)
        assertNull(estado.errorMessage)
    }

    @Test
    fun enviado_clientePuedeCancelarPeroNoReenviarNiCompartir() {
        viewModel.cargar("7")

        val estado = viewModel.uiState.value
        assertTrue(estado.puedeCancelar)
        assertFalse(estado.puedeReenviar)
        assertFalse(estado.puedeCompartirCodigo)
    }

    @Test
    fun observado_destacaPendientesYPermiteReenviar() {
        repositorio.detalle = Result.success(tramite(ProcedureStatus.OBSERVADO))
        repositorio.observaciones = Result.success(
            listOf(
                Observacion("1", "7", "Falta la firma", creadoEn = 1, resuelta = false),
                Observacion("2", "7", "Antigua", creadoEn = 1, resuelta = true)
            )
        )

        viewModel.cargar("7")

        val estado = viewModel.uiState.value
        assertTrue(estado.puedeReenviar)
        assertFalse(estado.puedeCancelar)
        assertEquals(listOf("Falta la firma"), estado.observacionesPendientes.map { it.texto })
    }

    @Test
    fun finalizado_permiteCompartirElCodigo_ySinAccionesDeCambio() {
        repositorio.detalle = Result.success(tramite(ProcedureStatus.FINALIZADO, codigo = "NX-4K7Q2M"))

        viewModel.cargar("7")

        val estado = viewModel.uiState.value
        assertTrue(estado.puedeCompartirCodigo)
        assertFalse(estado.puedeCancelar)
        assertFalse(estado.puedeReenviar)
    }

    @Test
    fun historialNoDisponible_igualMuestraElTramiteConUnAviso() {
        repositorio.eventos = Result.failure(NoEncontradoException())

        viewModel.cargar("7")

        val estado = viewModel.uiState.value
        assertEquals("7", estado.tramite?.id)
        assertTrue(estado.avisoHistorial!!.startsWith("El historial no está disponible"))
    }

    @Test
    fun sinConexion_usaLoGuardadoEnElTelefono() {
        repositorio.detalle = Result.failure(SinConexionException())
        repositorio.guardados = listOf(tramite(ProcedureStatus.EN_REVISION))

        viewModel.cargar("7")

        val estado = viewModel.uiState.value
        assertEquals(ProcedureStatus.EN_REVISION, estado.tramite?.estado)
        assertEquals("Sin conexión: mostrando la última información guardada", estado.aviso)
        assertNull(estado.errorMessage)
    }

    @Test
    fun sinConexionYSinNadaGuardado_muestraError() {
        repositorio.detalle = Result.failure(SinConexionException())

        viewModel.cargar("7")

        assertEquals("Sin conexión con el servidor", viewModel.uiState.value.errorMessage)
    }

    @Test
    fun cancelar_llamaAlRepositorioAvisaYActualizaElEstado() = runTest {
        repositorio.respuestaAccion = Result.success(tramite(ProcedureStatus.CANCELADO))
        viewModel.cargar("7")

        viewModel.eventos.test {
            repositorio.detalle = Result.success(tramite(ProcedureStatus.CANCELADO))
            viewModel.cancelar()

            assertEquals(DetalleEvento.Mensaje("Trámite cancelado"), awaitItem())
        }
        assertEquals(listOf("cancelar:7"), repositorio.accionesLlamadas)
        assertEquals(ProcedureStatus.CANCELADO, viewModel.uiState.value.tramite?.estado)
        assertFalse(viewModel.uiState.value.accionEnCurso)
    }

    @Test
    fun accionSinConexion_ofreceReintentar_yReintentarRepiteLaAccion() = runTest {
        repositorio.respuestaAccion = Result.failure(cl.duoc.myapplication.data.repository.SinConexionException())
        viewModel.cargar("7")

        viewModel.eventos.test {
            viewModel.cancelar()
            val mensaje = awaitItem() as DetalleEvento.Mensaje
            assertEquals("Sin conexión con el servidor", mensaje.texto)

            repositorio.respuestaAccion = Result.success(tramite(ProcedureStatus.CANCELADO))
            mensaje.reintentar!!.invoke()
            assertEquals("Trámite cancelado", (awaitItem() as DetalleEvento.Mensaje).texto)
        }
        assertEquals(listOf("cancelar:7", "cancelar:7"), repositorio.accionesLlamadas)
    }

    @Test
    fun accionRechazada_muestraElMensajeDelServidor() = runTest {
        repositorio.respuestaAccion = Result.failure(Exception("No tienes permiso para hacer este cambio"))
        viewModel.cargar("7")

        viewModel.eventos.test {
            viewModel.cancelar()

            assertEquals(DetalleEvento.Mensaje("No tienes permiso para hacer este cambio"), awaitItem())
        }
        assertEquals(ProcedureStatus.ENVIADO, viewModel.uiState.value.tramite?.estado)
    }

    @Test
    fun lineaDeTiempo_marcaElUltimoComoActualYMuestraQuien() {
        val pasos = historial.paraTimeline()

        assertEquals(listOf("Borrador", "Pendiente de firma", "Enviado"), pasos.map { it.titulo })
        assertEquals(EstadoDeEvento.ACTUAL, pasos.last().estado)
        assertEquals(EstadoDeEvento.COMPLETADO, pasos.first().estado)
        assertEquals("Por Ana Demostración", pasos.first().detalle)
    }
}
