package cl.duoc.myapplication.viewmodel

import app.cash.turbine.test
import cl.duoc.myapplication.data.archivos.FakeArchivos
import cl.duoc.myapplication.data.repository.FakeProcedureRepository
import cl.duoc.myapplication.data.repository.SinConexionException
import cl.duoc.myapplication.domain.CampoFormato
import cl.duoc.myapplication.domain.Formato
import cl.duoc.myapplication.domain.TipoCampo
import cl.duoc.myapplication.model.Documento
import cl.duoc.myapplication.model.Observacion
import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.model.TipoFirma
import cl.duoc.myapplication.model.TipoPersona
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

/** Corrección tras observaciones (F3-T6). */
@OptIn(ExperimentalCoroutinesApi::class)
class CorreccionTramiteViewModelTest {

    @Before fun usarDispatcherDePrueba() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun restaurarDispatcher() = Dispatchers.resetMain()

    private val poder = Formato(
        id = "2", codigo = "PODER-SIMPLE", nombre = "Poder simple", categoria = "Personal", descripcion = "",
        campos = listOf(CampoFormato("mandatario", "Nombre del mandatario", TipoCampo.TEXTO)),
        tiposFirmaPermitidos = TipoFirma.entries.toSet(), precioReferencia = 2_990
    )
    private val anexo = Documento("https://xano.test/anexo.pdf", "Anexo demo.pdf", "application/pdf", 1_000, id = "31")
    private val promesa = Documento("https://xano.test/promesa.pdf", "Promesa demo.pdf", "application/pdf", 1_000, id = "32")

    private val observado = Procedure(
        id = "9", rut = "11.111.111-1", nombreCompleto = "Camila Sintetica", tipoPersona = TipoPersona.NATURAL,
        tipoFirma = TipoFirma.SIMPLE, estado = ProcedureStatus.OBSERVADO, creadoEn = 0L,
        documentos = listOf(anexo, promesa), formatoId = "2", datosFormato = mapOf("mandatario" to "Mandatario Demo")
    )

    private val repositorio = FakeProcedureRepository(
        detalle = Result.success(observado),
        observaciones = Result.success(
            listOf(
                Observacion("1", "9", "Falta la firma en el anexo.", "Anexo demo.pdf", creadoEn = 0L),
                Observacion("2", "9", "El mandatario está mal escrito.", creadoEn = 0L),
                Observacion("3", "9", "Ya corregida antes.", resuelta = true, creadoEn = 0L)
            )
        ),
        formatos = Result.success(listOf(poder)),
        respuestaAccion = Result.success(observado.copy(estado = ProcedureStatus.ENVIADO))
    )
    private val vm by lazy { CorreccionTramiteViewModel(repositorio, FakeArchivos()).apply { cargar("9") } }

    @Test
    fun carga_soloLasObservacionesPendientes_yLosDatosDelTramite() {
        val estado = vm.uiState.value
        assertEquals(listOf("1", "2"), estado.observaciones.map { it.id })
        assertEquals(poder, estado.formato)
        assertEquals("Mandatario Demo", estado.datosFormato["mandatario"])
        assertEquals(2, estado.sinAtender)
        assertFalse(estado.puedeReenviar)
    }

    @Test
    fun conObservacionesSinAtender_noSeReenvia() {
        vm.onAtendida(vm.uiState.value.observaciones[0], true)

        vm.onReenviar()

        assertTrue(repositorio.correcciones.isEmpty())
        assertEquals("Falta marcar 1 observación como atendida antes de reenviar", vm.uiState.value.errorEnvio)
    }

    @Test
    fun reemplazarElDocumento_subeLaVersion_yAtiendeSuObservacion() {
        vm.onReemplazoElegido(anexo, "content://descargas/Anexo firmado.pdf")

        val estado = vm.uiState.value
        val reemplazo = estado.reemplazoDe(anexo)!!
        assertEquals("Anexo firmado.pdf", reemplazo.nuevo.nombre)
        assertEquals(2, reemplazo.version)
        assertEquals(setOf("1"), estado.atendidas)
    }

    @Test
    fun reemplazoConArchivoNoPermitido_seRechaza() {
        val archivos = FakeArchivos().apply {
            descripciones = mapOf("content://x" to Documento("content://x", "planilla.xlsx", "application/vnd.ms-excel", 1_000))
        }
        val viewModel = CorreccionTramiteViewModel(repositorio, archivos).apply { cargar("9") }

        viewModel.onReemplazoElegido(anexo, "content://x")

        assertTrue(viewModel.uiState.value.reemplazos.isEmpty())
        assertEquals("\"planilla.xlsx\" no es PDF, JPG ni PNG", viewModel.uiState.value.errorDocumento)
    }

    @Test
    fun todoAtendido_reenviaConLosCambiosYUnResumenParaElNotario() = runTest {
        vm.onReemplazoElegido(anexo, "content://descargas/Anexo firmado.pdf")
        vm.onCampoFormatoChange("mandatario", "Mandatario Corregido")
        vm.onAtendida(vm.uiState.value.observaciones[1], true)

        vm.eventos.test {
            vm.onReenviar()
            assertEquals(CorreccionEvento.Reenviado, awaitItem())
        }

        val correccion = repositorio.correcciones.single()
        assertEquals("9", correccion.id)
        assertEquals("Mandatario Corregido", correccion.datos?.datosFormato?.get("mandatario"))
        assertEquals(listOf(anexo), correccion.reemplazos.map { it.anterior })
        assertEquals(
            "Corregido por el cliente. Reemplazó «Anexo demo.pdf» por «Anexo firmado.pdf» (versión 2). " +
                "Editó: Nombre del mandatario. Observaciones atendidas: 2.",
            correccion.resumen
        )
    }

    @Test
    fun sinCambiarDatos_noSeEnvianDatos() {
        vm.uiState.value.observaciones.forEach { vm.onAtendida(it, true) }

        vm.onReenviar()

        assertNull(repositorio.correcciones.single().datos)
    }

    @Test
    fun datoEditadoInvalido_bloqueaElReenvio() {
        vm.uiState.value.observaciones.forEach { vm.onAtendida(it, true) }
        vm.onRutChange("123")

        vm.onReenviar()

        assertTrue(repositorio.correcciones.isEmpty())
        assertTrue(vm.uiState.value.errores.containsKey(CampoCorreccion.RUT))
    }

    @Test
    fun siFallaElEnvio_seMuestraElError() {
        repositorio.respuestaAccion = Result.failure(SinConexionException())
        vm.uiState.value.observaciones.forEach { vm.onAtendida(it, true) }

        vm.onReenviar()

        assertEquals("Sin conexión con el servidor", vm.uiState.value.errorEnvio)
        assertFalse(vm.uiState.value.enviando)
    }

    @Test
    fun tramiteQueYaNoEstaObservado_noSePuedeCorregir() {
        repositorio.detalle = Result.success(observado.copy(estado = ProcedureStatus.ENVIADO))

        assertEquals("Este trámite ya no tiene observaciones por corregir", vm.uiState.value.errorCarga)
    }

    // El documento que NotariaX armó desde el formato y la firma que el cliente dibujó al firmar
    private val documentoFormato = Documento("file://docs/poder.pdf", "Poder simple.pdf", "application/pdf", 2_000)
    private val firmaPng = Documento("file://docs/firma.png", "Firma manuscrita.png", "image/png", 500)

    @Test
    fun datoDelFormatoEditado_rearmaElDocumentoConLosDatosNuevosYLaMismaFirma() = runTest {
        val archivos = FakeArchivos()
        repositorio.detalle = Result.success(observado.copy(documentos = listOf(documentoFormato, firmaPng, anexo)))
        val viewModel = CorreccionTramiteViewModel(repositorio, archivos).apply { cargar("9") }
        viewModel.uiState.value.observaciones.forEach { viewModel.onAtendida(it, true) }
        viewModel.onCampoFormatoChange("mandatario", "Mandatario Corregido")

        viewModel.onReenviar()

        val contenido = archivos.generados.single()
        assertEquals(listOf("Nombre del mandatario" to "Mandatario Corregido"), contenido.campos)
        assertEquals("file://docs/firma.png", contenido.firmaImagen)
        val correccion = repositorio.correcciones.single()
        val rearmado = correccion.reemplazos.single()
        assertEquals(documentoFormato, rearmado.anterior)
        assertEquals("file://generados/Poder simple.pdf", rearmado.nuevo.uri)
        assertEquals(2, rearmado.version)
        assertTrue(correccion.resumen.contains("«Poder simple.pdf» se actualizó con los datos corregidos (versión 2)."))
    }

    @Test
    fun sinEditarDatos_noSeRearmaElDocumento() {
        val archivos = FakeArchivos()
        repositorio.detalle = Result.success(observado.copy(documentos = listOf(documentoFormato, firmaPng)))
        val viewModel = CorreccionTramiteViewModel(repositorio, archivos).apply { cargar("9") }
        viewModel.uiState.value.observaciones.forEach { viewModel.onAtendida(it, true) }

        viewModel.onReenviar()

        assertTrue(archivos.generados.isEmpty())
        assertTrue(repositorio.correcciones.single().reemplazos.isEmpty())
    }

    @Test
    fun siNoSePuedeRearmarElDocumento_noSeReenvia() {
        val archivos = FakeArchivos().apply { falloAlGenerar = true }
        repositorio.detalle = Result.success(observado.copy(documentos = listOf(documentoFormato, firmaPng)))
        val viewModel = CorreccionTramiteViewModel(repositorio, archivos).apply { cargar("9") }
        viewModel.uiState.value.observaciones.forEach { viewModel.onAtendida(it, true) }
        viewModel.onCampoFormatoChange("mandatario", "Mandatario Corregido")

        viewModel.onReenviar()

        assertTrue(repositorio.correcciones.isEmpty())
        assertEquals("No se pudo actualizar el documento con los datos corregidos. Intenta de nuevo.", viewModel.uiState.value.errorEnvio)
        assertFalse(viewModel.uiState.value.enviando)
    }
}
