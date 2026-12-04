package cl.duoc.myapplication.viewmodel

import cl.duoc.myapplication.data.archivos.FakeArchivos
import cl.duoc.myapplication.model.Documento
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class VisorDocumentoViewModelTest {

    @Before fun usarDispatcherDePrueba() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun restaurarDispatcher() = Dispatchers.resetMain()

    private val archivos = FakeArchivos()
    private val viewModel = VisorDocumentoViewModel(archivos)

    @Test
    fun pdf_quedaListoParaElVisorDePdf() {
        viewModel.abrir(Documento("content://a", "hoja.pdf", "application/pdf"))

        val estado = viewModel.uiState.value as VisorUiState.Listo
        assertEquals(TipoVisor.PDF, estado.tipo)
    }

    @Test
    fun documentoDemoConNombreJpg_seMuestraComoPdfPorqueSeGeneraUnPdf() {
        archivos.resultadoAbrir = { File("cache/visor/123_ilegible.pdf") }

        viewModel.abrir(Documento("demo://documento/ilegible.jpg", "ilegible.jpg"))

        assertEquals(TipoVisor.PDF, (viewModel.uiState.value as VisorUiState.Listo).tipo)
    }

    @Test
    fun errorAlDescargar_muestraElMensajeYSePuedeReintentar() {
        archivos.resultadoAbrir = { throw IOException("No se pudo descargar el documento (500)") }
        val documento = Documento("https://xano.test/a.pdf", "a.pdf", "application/pdf")

        viewModel.abrir(documento)
        assertEquals(VisorUiState.Error("No se pudo descargar el documento (500)"), viewModel.uiState.value)

        archivos.resultadoAbrir = { File("a.pdf") }
        viewModel.reintentar()
        assertTrue(viewModel.uiState.value is VisorUiState.Listo)
    }

    @Test
    fun tipoDeVisor_porExtensionOTipo() {
        assertEquals(TipoVisor.IMAGEN, tipoDeVisor(File("foto.JPG"), null))
        assertEquals(TipoVisor.IMAGEN, tipoDeVisor(File("sin_extension"), "image/png"))
        assertEquals(TipoVisor.PDF, tipoDeVisor(File("sin_extension"), "application/pdf"))
        assertEquals(TipoVisor.NO_SOPORTADO, tipoDeVisor(File("carta.docx"), "application/msword"))
    }

    @Test
    fun archivoNoSoportado_muestraUnErrorClaro() {
        archivos.resultadoAbrir = { File("carta.docx") }

        viewModel.abrir(Documento("content://c", "carta.docx", "application/msword"))

        assertEquals(VisorUiState.Error("Este tipo de archivo no se puede mostrar. Solo PDF, JPG y PNG."), viewModel.uiState.value)
    }
}
