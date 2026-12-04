package cl.duoc.myapplication.viewmodel

import cl.duoc.myapplication.data.archivos.FakeArchivos
import cl.duoc.myapplication.data.borrador.FakeBorradorLocal
import cl.duoc.myapplication.data.repository.FakeProcedureRepository
import cl.duoc.myapplication.model.Documento
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NuevoTramiteDocumentosTest {

    @Before fun usarDispatcherDePrueba() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun restaurarDispatcher() = Dispatchers.resetMain()

    private val archivos = FakeArchivos(
        descripciones = mapOf(
            "content://grande" to Documento("content://grande", "grande.pdf", "application/pdf", 6L * 1024 * 1024),
            "content://word" to Documento("content://word", "carta.docx", "application/msword", 1_000)
        )
    )

    // Se crea en cada prueba después de fijar el dispatcher (el ViewModel carga el catálogo al nacer)
    private val viewModel by lazy { NewProcedureViewModel(FakeProcedureRepository(), archivos, FakeBorradorLocal()) }

    @Test
    fun archivoValido_seAgregaConSuTipoYPeso() {
        viewModel.onArchivosElegidos(listOf("content://doc/hoja.pdf"))

        val documento = viewModel.uiState.value.documentos.single()
        assertEquals("hoja.pdf", documento.nombre)
        assertEquals("application/pdf", documento.mimeType)
        assertNull(viewModel.uiState.value.documentosError)
    }

    @Test
    fun archivoMuyGrandeODeOtroTipo_noSeAgregaYSeExplicaPorQue() {
        viewModel.onArchivosElegidos(listOf("content://grande", "content://word", "content://doc/ok.pdf"))

        assertEquals(listOf("ok.pdf"), viewModel.uiState.value.documentos.map { it.nombre })
        assertEquals(
            "\"grande.pdf\" pesa 6 MB; el máximo es 2 MB\n\"carta.docx\" no es PDF, JPG ni PNG",
            viewModel.uiState.value.documentosError
        )
    }

    @Test
    fun masDe3Archivos_soloSeAgreganLos3Primeros() {
        viewModel.onArchivosElegidos((1..4).map { "content://doc/$it.pdf" })

        assertEquals(listOf("1.pdf", "2.pdf", "3.pdf"), viewModel.uiState.value.documentos.map { it.nombre })
        assertEquals("Puedes adjuntar hasta 3 documentos por trámite", viewModel.uiState.value.documentosError)
    }

    @Test
    fun elMismoArchivoDosVeces_noSeDuplica() {
        viewModel.onArchivosElegidos(listOf("content://doc/a.pdf"))
        viewModel.onArchivosElegidos(listOf("content://doc/a.pdf"))

        assertEquals(1, viewModel.uiState.value.documentos.size)
    }

    @Test
    fun fotoDeLaCamara_seComprimeAntesDeAgregarla() {
        archivos.descripciones = mapOf("file:///foto.jpg" to Documento("file:///foto.jpg", "foto.jpg", "image/jpeg", 9L * 1024 * 1024))

        viewModel.onFotoTomada("file:///foto.jpg")

        assertEquals(listOf("file:///foto.jpg"), archivos.fotosComprimidas)
        // 9 MB sin comprimir se habría rechazado; comprimida queda bajo el límite
        assertEquals("file:///foto.jpg?comprimida", viewModel.uiState.value.documentos.single().uri)
        assertNull(viewModel.uiState.value.documentosError)
    }
}
