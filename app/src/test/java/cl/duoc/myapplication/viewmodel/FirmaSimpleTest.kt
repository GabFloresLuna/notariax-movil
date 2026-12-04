package cl.duoc.myapplication.viewmodel

import androidx.compose.ui.geometry.Offset
import cl.duoc.myapplication.data.archivos.FakeArchivos
import cl.duoc.myapplication.data.borrador.FakeBorradorLocal
import cl.duoc.myapplication.data.repository.FakeProcedureRepository
import cl.duoc.myapplication.domain.CampoFormato
import cl.duoc.myapplication.domain.ColorTinta
import cl.duoc.myapplication.domain.FirmaManuscrita
import cl.duoc.myapplication.domain.Formato
import cl.duoc.myapplication.domain.GrosorTrazo
import cl.duoc.myapplication.domain.OrigenTramite
import cl.duoc.myapplication.domain.TipoCampo
import cl.duoc.myapplication.model.Documento
import cl.duoc.myapplication.model.MecanismoFirma
import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.model.TipoFirma
import cl.duoc.myapplication.model.TipoPersona
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Firma simple mejorada (F4-T1): herramientas de dibujo, validación, PNG en el trámite y vista previa. */
@OptIn(ExperimentalCoroutinesApi::class)
class FirmaSimpleTest {

    @Before fun usarDispatcherDePrueba() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun restaurarDispatcher() = Dispatchers.resetMain()

    // --- Pantalla de firma ---

    private val firma = SimpleSignatureViewModel().apply { onTamanoLienzo(1000f, 400f) }

    private fun dibujar(puntos: List<Offset>) {
        firma.onTrazoIniciado(puntos.first())
        puntos.drop(1).forEach { firma.onTrazoContinuado(it) }
    }

    @Test
    fun deshacer_quitaSoloElUltimoTrazo() {
        dibujar(listOf(Offset(100f, 300f), Offset(300f, 100f)))
        dibujar(listOf(Offset(400f, 300f), Offset(600f, 100f)))

        firma.onDeshacer()

        assertEquals(1, firma.uiState.value.trazos.size)
        assertEquals(Offset(300f, 100f), firma.uiState.value.trazos[0].last())
    }

    @Test
    fun unPunto_seRechazaConMensajeClaro() {
        firma.onTrazoIniciado(Offset(500f, 200f))

        assertNull(firma.firmaValida())
        assertEquals(
            "La firma es muy corta: dibuja tu firma completa, no solo un punto o una raya",
            firma.uiState.value.errorMessage
        )
    }

    @Test
    fun vacia_seRechaza_yLimpiarBorraElError() {
        assertNull(firma.firmaValida())
        assertEquals("Dibuja tu firma para continuar", firma.uiState.value.errorMessage)

        firma.onLimpiarClick()
        assertNull(firma.uiState.value.errorMessage)
    }

    @Test
    fun firmaValida_llevaElGrosorYLaTintaElegidos() {
        firma.onGrosor(GrosorTrazo.GRUESO)
        firma.onTinta(ColorTinta.NEGRA)
        dibujar(listOf(Offset(100f, 300f), Offset(300f, 100f), Offset(500f, 300f), Offset(700f, 100f)))

        val lista = firma.firmaValida()

        assertNotNull(lista)
        assertEquals(GrosorTrazo.GRUESO, lista!!.grosor)
        assertEquals(ColorTinta.NEGRA, lista.tinta)
        assertEquals(2.5f, lista.proporcion)
    }

    // --- Asistente: firmar y vista previa ---

    private val poder = Formato(
        id = "2", codigo = "PODER-SIMPLE", nombre = "Poder simple", categoria = "Personal", descripcion = "",
        campos = listOf(CampoFormato("mandatario", "Nombre del mandatario", TipoCampo.TEXTO)),
        tiposFirmaPermitidos = TipoFirma.entries.toSet(), precioReferencia = 2_990
    )
    private val repositorio = FakeProcedureRepository(formatos = Result.success(listOf(poder)))
    private val archivos = FakeArchivos()
    private val asistente by lazy { NewProcedureViewModel(repositorio, archivos, FakeBorradorLocal(), ahora = { 1_000L }) }

    private fun llegarAFirma() {
        asistente.onFormatoElegido(poder)
        asistente.onContinuar()
        asistente.onRutChange("11.111.111-1")
        asistente.onNombreChange("Cliente")
        asistente.onApellidoChange("Demo")
        asistente.onCampoFormatoChange("mandatario", "Mandatario Demo")
        asistente.onContinuar()
    }

    private fun firmaLista() = FirmaManuscrita.desdePixeles(
        listOf(listOf(100f to 300f, 300f to 100f, 500f to 300f, 700f to 100f)), 1000f, 400f, GrosorTrazo.MEDIO, ColorTinta.AZUL
    )

    @Test
    fun alFirmar_laFirmaSeEstampaEnElPdfYSeAdjuntaComoPng() {
        repositorio.respuestaEnviarBorrador = Result.success(
            Procedure("50", "11.111.111-1", "Cliente Demo", TipoPersona.NATURAL, TipoFirma.SIMPLE, ProcedureStatus.ENVIADO, 0L)
        )
        llegarAFirma()
        val dibujo = firmaLista()

        asistente.onFirmaCompletada(MecanismoFirma.MANUSCRITA, dibujo)

        assertEquals(dibujo, archivos.generados.single().firma)
        assertEquals(listOf(dibujo), archivos.firmasGuardadas)
        val documentos = repositorio.borradoresEnviados.single().second
        assertEquals(listOf("Poder simple.pdf", FirmaManuscrita.NOMBRE_ARCHIVO), documentos.map { it.nombre })
        assertTrue(asistente.uiState.value.isSuccess)
    }

    @Test
    fun otrosMecanismos_noAdjuntanFirmaManuscrita() {
        repositorio.respuestaEnviarBorrador = Result.success(
            Procedure("50", "11.111.111-1", "Cliente Demo", TipoPersona.NATURAL, TipoFirma.SIMPLE, ProcedureStatus.ENVIADO, 0L)
        )
        llegarAFirma()

        asistente.onFirmaCompletada("E-token (simulado)")

        assertTrue(archivos.firmasGuardadas.isEmpty())
        assertNull(archivos.generados.single().firma)
    }

    @Test
    fun vistaPreviaConFormato_usaElPdfConLaFirmaEstampada() {
        llegarAFirma()

        asistente.onVistaPreviaFirma(firmaLista())

        val vista = asistente.uiState.value.vistaPreviaFirma!!
        assertFalse(vista.cargando)
        assertTrue(vista.firmaIncluida)
        assertEquals("Poder simple.pdf", vista.nombreDocumento)
        assertEquals(File("pagina.png").absolutePath, vista.imagenPagina)
        assertNotNull(archivos.vistasPrevias.single().firma)
        assertTrue(archivos.generados.isEmpty()) // la vista previa no se adjunta al trámite
    }

    @Test
    fun vistaPreviaConDocumentosPropios_usaElPrimerPdfYDibujaLaFirmaEncima() {
        archivos.descripciones = mapOf(
            "content://foto" to Documento(uri = "content://foto", nombre = "carnet.jpg", mimeType = "image/jpeg", tamanoBytes = 1_000),
            "content://contrato" to Documento(uri = "content://contrato", nombre = "contrato.pdf", mimeType = "application/pdf", tamanoBytes = 1_000)
        )
        asistente.onOrigenElegido(OrigenTramite.PROPIO)
        asistente.onArchivosElegidos(listOf("content://foto", "content://contrato"))

        asistente.onVistaPreviaFirma(firmaLista())

        val vista = asistente.uiState.value.vistaPreviaFirma!!
        assertEquals("contrato.pdf", vista.nombreDocumento)
        assertFalse(vista.firmaIncluida)

        asistente.onCerrarVistaPrevia()
        assertNull(asistente.uiState.value.vistaPreviaFirma)
    }
}
