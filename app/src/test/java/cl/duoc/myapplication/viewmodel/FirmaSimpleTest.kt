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
import cl.duoc.myapplication.domain.UbicacionFirma
import cl.duoc.myapplication.model.Documento
import cl.duoc.myapplication.model.MecanismoFirma
import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.model.TipoFirma
import cl.duoc.myapplication.model.TipoPersona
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
    fun vistaPreviaConFormato_ubicaLaFirmaSobreLaLineaDelFormato() {
        llegarAFirma()

        asistente.onVistaPreviaFirma(firmaLista())

        val estado = asistente.uiState.value
        val vista = estado.vistaPreviaFirma!!
        assertFalse(vista.cargando)
        assertEquals("Poder simple.pdf", vista.nombreDocumento)
        assertEquals("pagina-formato.png", vista.imagenPagina)
        assertEquals(archivos.sugeridaFormato, estado.ubicacionFirma)
        assertTrue(archivos.generados.isEmpty()) // la vista previa no se adjunta al trámite
    }

    @Test
    fun laFirmaSeMueveYCambiaDeTamano_yRestablecerVuelveALaSugerida() {
        llegarAFirma()
        asistente.onVistaPreviaFirma(firmaLista())

        asistente.onMoverFirma(0.1f, -0.2f)
        val movida = asistente.uiState.value.ubicacionFirma!!
        assertEquals(0.5f, movida.x, 0.0001f)
        assertEquals(0.5f, movida.y, 0.0001f)

        asistente.onTamanoFirma(0.4f)
        assertEquals(0.4f, asistente.uiState.value.ubicacionFirma!!.ancho, 0.0001f)

        asistente.onRestablecerUbicacionFirma()
        assertEquals(archivos.sugeridaFormato, asistente.uiState.value.ubicacionFirma)
    }

    @Test
    fun alFirmarConFormato_laFirmaVaDondeLaDejoElUsuario() {
        repositorio.respuestaEnviarBorrador = Result.success(
            Procedure("50", "11.111.111-1", "Cliente Demo", TipoPersona.NATURAL, TipoFirma.SIMPLE, ProcedureStatus.ENVIADO, 0L)
        )
        llegarAFirma()
        val dibujo = firmaLista()
        asistente.onVistaPreviaFirma(dibujo)
        asistente.onMoverFirma(0f, 0.1f)
        val elegida = asistente.uiState.value.ubicacionFirma

        asistente.onFirmaCompletada(MecanismoFirma.MANUSCRITA, dibujo)

        assertEquals(elegida, archivos.generados.single().ubicacionFirma)
    }

    // --- F9-T2: documentos propios ---

    private val contrato = Documento(uri = "content://contrato", nombre = "contrato.pdf", mimeType = "application/pdf", tamanoBytes = 1_000)
    private val foto = Documento(uri = "content://foto", nombre = "carnet.jpg", mimeType = "image/jpeg", tamanoBytes = 1_000)

    private fun conDocumentosPropios() {
        repositorio.respuestaEnviarBorrador = Result.success(
            Procedure("51", "11.111.111-1", "Cliente Demo", TipoPersona.NATURAL, TipoFirma.SIMPLE, ProcedureStatus.ENVIADO, 0L)
        )
        repositorio.respuestaCrear = repositorio.respuestaEnviarBorrador
        archivos.descripciones = mapOf(foto.uri to foto, contrato.uri to contrato)
        asistente.onOrigenElegido(OrigenTramite.PROPIO)
        asistente.onArchivosElegidos(listOf(foto.uri, contrato.uri))
    }

    private fun documentosEnviados(): List<Documento> =
        repositorio.borradoresEnviados.firstOrNull()?.second ?: repositorio.creados.single().documentos

    @Test
    fun vistaPreviaConDocumentosPropios_usaElPrimerPdfConLaFirmaAbajoALaDerecha() {
        conDocumentosPropios()

        asistente.onVistaPreviaFirma(firmaLista())

        val estado = asistente.uiState.value
        assertEquals("contrato.pdf", estado.vistaPreviaFirma!!.nombreDocumento)
        assertEquals(UbicacionFirma.SUGERIDA_DOCUMENTO, estado.ubicacionFirma)

        asistente.onCerrarVistaPrevia()
        assertNull(asistente.uiState.value.vistaPreviaFirma)
        assertNotNull(asistente.uiState.value.ubicacionFirma) // la ubicación elegida se conserva
    }

    @Test
    fun alFirmarConDocumentosPropios_elPdfSeReemplazaPorSuCopiaFirmada() {
        conDocumentosPropios()
        val dibujo = firmaLista()
        asistente.onVistaPreviaFirma(dibujo)
        asistente.onMoverFirma(-0.2f, 0f)
        val elegida = asistente.uiState.value.ubicacionFirma!!

        asistente.onFirmaCompletada(MecanismoFirma.MANUSCRITA, dibujo)

        assertEquals(listOf(contrato to elegida), archivos.estampados)
        assertEquals(
            listOf("carnet.jpg", "contrato (firmado).pdf", FirmaManuscrita.NOMBRE_ARCHIVO),
            documentosEnviados().map { it.nombre }
        )
    }

    @Test
    fun siNoSePuedeEstampar_seEnviaElOriginalConLaFirmaAparte() {
        conDocumentosPropios()
        archivos.falloAlEstampar = true

        asistente.onFirmaCompletada(MecanismoFirma.MANUSCRITA, firmaLista())

        assertEquals(listOf("carnet.jpg", "contrato.pdf", FirmaManuscrita.NOMBRE_ARCHIVO), documentosEnviados().map { it.nombre })
        assertTrue(asistente.uiState.value.isSuccess)
    }
}
