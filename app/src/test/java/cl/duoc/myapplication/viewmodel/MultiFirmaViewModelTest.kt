package cl.duoc.myapplication.viewmodel

import cl.duoc.myapplication.data.archivos.FakeArchivos
import cl.duoc.myapplication.data.borrador.FakeBorradorLocal
import cl.duoc.myapplication.data.repository.FakeProcedureRepository
import cl.duoc.myapplication.data.session.FakeSessionManager
import cl.duoc.myapplication.domain.AsistenteTramite
import cl.duoc.myapplication.domain.BorradorAsistente
import cl.duoc.myapplication.domain.PasoAsistente
import cl.duoc.myapplication.model.Firmante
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** F6-T4: firmantes en el asistente (empresa) y firma simulada desde el detalle. */
@OptIn(ExperimentalCoroutinesApi::class)
class MultiFirmaViewModelTest {

    @Before fun usarDispatcherDePrueba() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun restaurarDispatcher() = Dispatchers.resetMain()

    private val repositorio = FakeProcedureRepository()
    private val asistente by lazy { NewProcedureViewModel(repositorio, FakeArchivos(), FakeBorradorLocal()) }

    private fun agregar(nombre: String, correo: String) {
        asistente.onNombreFirmanteChange(nombre)
        asistente.onCorreoFirmanteChange(correo)
        asistente.onAgregarFirmante()
    }

    @Test
    fun agregarFirmanteValido_loSumaYLimpiaLosCampos() {
        asistente.onTipoPersonaChange(TipoPersona.EMPRESA)

        agregar("Socia Demo Uno", "Socia.Uno@notariax.test")

        val estado = asistente.uiState.value
        assertEquals(listOf(Firmante("Socia Demo Uno", "socia.uno@notariax.test")), estado.firmantes)
        assertEquals("", estado.nombreFirmante)
        assertEquals("", estado.correoFirmante)
    }

    @Test
    fun agregarFirmanteInvalido_muestraLosErroresYNoLoSuma() {
        asistente.onTipoPersonaChange(TipoPersona.EMPRESA)

        agregar("", "socia@gmail.com")

        val estado = asistente.uiState.value
        assertTrue(estado.firmantes.isEmpty())
        assertNotNull(estado.nombreFirmanteError)
        assertNotNull(estado.correoFirmanteError)
    }

    @Test
    fun quitarFirmante_yCambiarAPersonaNatural_limpianLaLista() {
        asistente.onTipoPersonaChange(TipoPersona.EMPRESA)
        agregar("Socia Demo Uno", "socia.uno@notariax.test")
        agregar("Socio Demo Dos", "socio.dos@notariax.test")

        asistente.onQuitarFirmante("socia.uno@notariax.test")
        assertEquals(listOf("socio.dos@notariax.test"), asistente.uiState.value.firmantes.map { it.correo })

        asistente.onTipoPersonaChange(TipoPersona.NATURAL)
        assertTrue(asistente.uiState.value.firmantes.isEmpty())
    }

    @Test
    fun firmanteAMedioEscribir_esUnPendienteDelPaso() {
        asistente.onTipoPersonaChange(TipoPersona.EMPRESA)
        asistente.onNombreFirmanteChange("Socia Demo Uno")

        val pendientes = AsistenteTramite.pendientes(asistente.uiState.value, PasoAsistente.ANTECEDENTES)

        assertTrue("agregar o borrar el firmante que escribiste" in pendientes)
    }

    @Test
    fun losFirmantesViajanConLosDatosDelTramite_yEnElBorradorLocal() {
        asistente.onTipoPersonaChange(TipoPersona.EMPRESA)
        agregar("Socia Demo Uno", "socia.uno@notariax.test")
        val estado = asistente.uiState.value

        assertEquals(estado.firmantes, BorradorAsistente.datosDe(estado).firmantes)
        val recuperado = BorradorAsistente.desde(estado, 1L).aplicarA(estado.copy(firmantes = emptyList()))
        assertEquals(estado.firmantes, recuperado.firmantes)
    }

    // --- Detalle ---

    private fun tramite(estado: ProcedureStatus, firmantes: List<Firmante>, mecanismo: String = "E-token") = Procedure(
        id = "14", rut = "76123456-0", nombreCompleto = "Empresa Demo SpA", tipoPersona = TipoPersona.EMPRESA,
        tipoFirma = TipoFirma.AVANZADA, estado = estado, creadoEn = 1L, mecanismoFirma = mecanismo, firmantes = firmantes
    )

    private val pendiente = Firmante("Socio Demo Dos", "socio.dos@notariax.test")

    @Test
    fun detalle_conFirmantesPendientes_permiteSimularYLlamaAlRepositorio() {
        repositorio.detalle = Result.success(tramite(ProcedureStatus.PENDIENTE_FIRMA, listOf(pendiente)))
        repositorio.respuestaAccion = Result.success(tramite(ProcedureStatus.ENVIADO, listOf(pendiente.copy(firmadoEn = 5))))
        val detalle = DetalleTramiteViewModel(repositorio, FakeSessionManager(token = "abc"), FakeArchivos())
        detalle.cargar("14")
        assertTrue(detalle.uiState.value.puedeSimularFirmas)

        detalle.simularFirma(pendiente.correo)

        assertEquals(listOf("firmar:14:socio.dos@notariax.test"), repositorio.accionesLlamadas)
    }

    @Test
    fun detalle_sinFirmaDelRepresentante_oYaEnviado_noPermiteSimular() {
        val detalle = DetalleTramiteViewModel(repositorio, FakeSessionManager(token = "abc"), FakeArchivos())
        repositorio.detalle = Result.success(tramite(ProcedureStatus.PENDIENTE_FIRMA, listOf(pendiente), mecanismo = ""))
        detalle.cargar("14")
        assertFalse(detalle.uiState.value.puedeSimularFirmas)

        repositorio.detalle = Result.success(tramite(ProcedureStatus.ENVIADO, listOf(pendiente.copy(firmadoEn = 5))))
        detalle.recargar()
        assertFalse(detalle.uiState.value.puedeSimularFirmas)
    }
}
