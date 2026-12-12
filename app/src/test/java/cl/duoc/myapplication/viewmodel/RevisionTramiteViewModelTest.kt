package cl.duoc.myapplication.viewmodel

import cl.duoc.myapplication.data.repository.FakeProcedureRepository
import cl.duoc.myapplication.data.repository.SinConexionException
import cl.duoc.myapplication.model.Documento
import cl.duoc.myapplication.model.NuevaObservacion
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Revisión del notario (F5-T3). */
@OptIn(ExperimentalCoroutinesApi::class)
class RevisionTramiteViewModelTest {

    @Before fun usarDispatcherDePrueba() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun restaurarDispatcher() = Dispatchers.resetMain()

    private fun tramite(estado: ProcedureStatus, codigo: String? = null) = Procedure(
        "12", "11.111.111-1", "Cliente Demo", TipoPersona.NATURAL, TipoFirma.SIMPLE, estado, 0L,
        documentos = listOf(Documento(uri = "", nombre = "poder.pdf")), codigoVerificacion = codigo
    )

    private val repositorio = FakeProcedureRepository(detalle = Result.success(tramite(ProcedureStatus.EN_REVISION)))
    private val vm by lazy { RevisionTramiteViewModel(repositorio).also { it.cargar("12") } }

    private fun marcarTodo() = vm.uiState.value.checklist.forEach { vm.onMarcar(it, true) }

    @Test
    fun tramiteEnviado_seTomaParaRevision() {
        repositorio.detalle = Result.success(tramite(ProcedureStatus.ENVIADO))
        assertTrue(vm.uiState.value.puedeTomar)
        // Tras la acción se vuelve a pedir el trámite: el servidor ya lo tiene en revisión
        repositorio.respuestaAccion = Result.success(tramite(ProcedureStatus.EN_REVISION))
        repositorio.detalle = repositorio.respuestaAccion

        vm.onTomar()

        assertEquals(listOf("tomar:12"), repositorio.accionesLlamadas)
        assertTrue(vm.uiState.value.enRevision)
    }

    @Test
    fun noSeApruebaSinCompletarLaVerificacion() {
        vm.onPedirAprobacion()

        assertNull(vm.uiState.value.dialogo)
        assertEquals("Completa la verificación antes de aprobar", vm.uiState.value.errorAccion)
        assertTrue(repositorio.accionesLlamadas.isEmpty())
    }

    @Test
    fun conLaVerificacionCompleta_seApruebaConConfirmacion() {
        repositorio.respuestaAccion = Result.success(tramite(ProcedureStatus.FINALIZADO, "NX-ABC123"))
        marcarTodo()
        repositorio.detalle = repositorio.respuestaAccion
        assertTrue(vm.uiState.value.checklistCompleto)

        vm.onPedirAprobacion()
        assertEquals(DialogoRevision.APROBAR, vm.uiState.value.dialogo)
        vm.onConfirmarAprobacion()

        assertEquals(listOf("aprobar:12"), repositorio.accionesLlamadas)
        assertNull(vm.uiState.value.dialogo)
        assertEquals(ProcedureStatus.FINALIZADO, vm.uiState.value.tramite?.estado)
    }

    @Test
    fun noSeDevuelveSinObservaciones_yConTextoSeEnviaConSuDocumento() {
        repositorio.respuestaAccion = Result.success(tramite(ProcedureStatus.OBSERVADO))
        vm.onAbrirDevolucion()

        vm.onEnviarDevolucion()
        assertEquals("Escribe al menos una observación para devolver el trámite", vm.uiState.value.errorDevolucion)
        assertTrue(repositorio.devoluciones.isEmpty())

        vm.onTextoObservacion(0, "La página 2 no se lee")
        vm.onDocumentoObservacion(0, "poder.pdf")
        vm.onAgregarObservacion()
        vm.onTextoObservacion(1, "  ")
        vm.onEnviarDevolucion()

        assertEquals(listOf(NuevaObservacion("La página 2 no se lee", "poder.pdf")), repositorio.devoluciones.single().second)
        assertFalse(vm.uiState.value.devolviendo)
    }

    @Test
    fun elegirElMismoDocumentoDosVeces_loQuita() {
        vm.onAbrirDevolucion()
        vm.onDocumentoObservacion(0, "poder.pdf")
        vm.onDocumentoObservacion(0, "poder.pdf")
        assertNull(vm.uiState.value.nuevasObservaciones.single().documentoNombre)
    }

    @Test
    fun noSeRechazaSinMotivo() {
        vm.onPedirRechazo()
        vm.onConfirmarRechazo()

        assertEquals("El motivo del rechazo es obligatorio", vm.uiState.value.errorRechazo)
        assertEquals(DialogoRevision.RECHAZAR, vm.uiState.value.dialogo)
        assertTrue(repositorio.accionesLlamadas.isEmpty())
    }

    @Test
    fun siFallaLaAccion_seMuestraElErrorYNoCambiaElEstado() {
        repositorio.respuestaAccion = Result.failure(SinConexionException())
        vm.onPedirRechazo()
        vm.onMotivoRechazo("Documento adulterado")
        vm.onConfirmarRechazo()

        assertEquals(listOf("rechazar:12"), repositorio.accionesLlamadas)
        assertEquals("Sin conexión con el servidor", vm.uiState.value.errorAccion)
        assertEquals(ProcedureStatus.EN_REVISION, vm.uiState.value.tramite?.estado)
        assertFalse(vm.uiState.value.accionEnCurso)
    }
}
