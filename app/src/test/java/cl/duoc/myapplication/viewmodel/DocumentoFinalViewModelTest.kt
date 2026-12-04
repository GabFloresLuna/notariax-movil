package cl.duoc.myapplication.viewmodel

import app.cash.turbine.test
import cl.duoc.myapplication.data.archivos.FakeArchivos
import cl.duoc.myapplication.data.repository.FakeProcedureRepository
import cl.duoc.myapplication.data.session.FakeSessionManager
import cl.duoc.myapplication.model.Documento
import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.model.TipoFirma
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** F6-T5: descargar y compartir el documento finalizado desde el detalle. */
@OptIn(ExperimentalCoroutinesApi::class)
class DocumentoFinalViewModelTest {

    @Before fun usarDispatcherDePrueba() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun restaurarDispatcher() = Dispatchers.resetMain()

    private val documento = Documento("demo://documento/Poder simple demo.pdf", "Poder simple demo.pdf")

    private fun tramite(estado: ProcedureStatus) = Procedure(
        id = "4", rut = "21212121-6", nombreCompleto = "Rosa Ficticia", tipoPersona = "Persona natural",
        tipoFirma = TipoFirma.SIMPLE, estado = estado, creadoEn = 0L, documentos = listOf(documento),
        actualizadoEn = 1L, codigoVerificacion = "NX-2P9V5C"
    )

    private val repositorio = FakeProcedureRepository(detalle = Result.success(tramite(ProcedureStatus.FINALIZADO)))
    private val archivos = FakeArchivos()
    private val viewModel = DetalleTramiteViewModel(repositorio, FakeSessionManager(token = "abc"), archivos)

    @Test
    fun finalizado_permiteDescargar_yEnCursoNo() {
        viewModel.cargar("4")
        assertTrue(viewModel.uiState.value.puedeDescargarDocumento)

        repositorio.detalle = Result.success(tramite(ProcedureStatus.EN_REVISION))
        viewModel.recargar()
        assertFalse(viewModel.uiState.value.puedeDescargarDocumento)
    }

    @Test
    fun descargar_sellaElDocumento_pideDondeGuardar_yLoCopia() = runTest {
        viewModel.cargar("4")

        viewModel.eventos.test {
            viewModel.descargarDocumento()
            assertEquals(DetalleEvento.ElegirDondeGuardar("NX-2P9V5C_Poder simple demo.pdf"), awaitItem())

            viewModel.guardarDocumentoEn("content://descargas/1")
            assertEquals(DetalleEvento.Mensaje("Documento guardado en tu teléfono"), awaitItem())
        }
        assertEquals(Triple(documento, "NX-2P9V5C", "NX-2P9V5C_Poder simple demo.pdf"), archivos.sellados.single())
        assertEquals(File("descargas/NX-2P9V5C_Poder simple demo.pdf") to "content://descargas/1", archivos.copias.single())
        assertFalse(viewModel.uiState.value.preparandoDocumento)
    }

    @Test
    fun cancelarElSelector_noCopiaNada() {
        viewModel.cargar("4")
        viewModel.descargarDocumento()

        viewModel.guardarDocumentoEn(null)

        assertTrue(archivos.copias.isEmpty())
    }

    @Test
    fun compartir_entregaElArchivoYUnTextoSinDatosPersonales() = runTest {
        viewModel.cargar("4")

        viewModel.eventos.test {
            viewModel.compartirDocumento()
            val evento = awaitItem() as DetalleEvento.CompartirArchivo
            assertTrue(evento.ruta.endsWith("NX-2P9V5C_Poder simple demo.pdf"))
            assertTrue(evento.texto.contains("NX-2P9V5C"))
            assertFalse(evento.texto.contains("Rosa"))
        }
    }

    @Test
    fun siFallaLaGeneracion_avisaConUnMensaje() = runTest {
        archivos.falloAlSellar = true
        viewModel.cargar("4")

        viewModel.eventos.test {
            viewModel.compartirDocumento()
            assertTrue((awaitItem() as DetalleEvento.Mensaje).texto.startsWith("No se pudo preparar el documento"))
        }
        assertFalse(viewModel.uiState.value.preparandoDocumento)
    }
}
