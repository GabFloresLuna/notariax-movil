package cl.duoc.myapplication.viewmodel

import cl.duoc.myapplication.data.archivos.FakeArchivos
import cl.duoc.myapplication.data.borrador.FakeBorradorLocal
import cl.duoc.myapplication.data.repository.FakeProcedureRepository
import cl.duoc.myapplication.data.repository.NoEncontradoException
import cl.duoc.myapplication.data.repository.SinConexionException
import cl.duoc.myapplication.domain.CampoFormato
import cl.duoc.myapplication.domain.Formato
import cl.duoc.myapplication.domain.OrigenTramite
import cl.duoc.myapplication.domain.PasoAsistente
import cl.duoc.myapplication.domain.TipoCampo
import cl.duoc.myapplication.model.EstadoGuardado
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

/** Borradores y continuidad del asistente (F3-T5): guardado local y en el servidor, retomar y enviar. */
@OptIn(ExperimentalCoroutinesApi::class)
class BorradorTramiteTest {

    @Before fun usarDispatcherDePrueba() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun restaurarDispatcher() = Dispatchers.resetMain()

    private val poder = Formato(
        id = "2", codigo = "PODER-SIMPLE", nombre = "Poder simple", categoria = "Personal", descripcion = "",
        campos = listOf(CampoFormato("mandatario", "Nombre del mandatario", TipoCampo.TEXTO)),
        tiposFirmaPermitidos = TipoFirma.entries.toSet(), precioReferencia = 2_990
    )

    private val repositorio = FakeProcedureRepository(formatos = Result.success(listOf(poder)))
    private val archivos = FakeArchivos()
    private val telefono = FakeBorradorLocal()
    private val vm by lazy { nuevoViewModel() }

    private fun nuevoViewModel() = NewProcedureViewModel(repositorio, archivos, telefono, ahora = { 1_000L })

    // Origen + antecedentes completos: queda en el paso 3 (Documentos)
    private fun llegarADocumentos(viewModel: NewProcedureViewModel = vm) {
        viewModel.onFormatoElegido(poder)
        viewModel.onContinuar()
        viewModel.onRutChange("11.111.111-1")
        viewModel.onNombreChange("Cliente")
        viewModel.onApellidoChange("Demo")
        viewModel.onCampoFormatoChange("mandatario", "Mandatario Demo")
        viewModel.onContinuar()
    }

    @Test
    fun cerrarLaAppEnElPaso3_alVolverRetomaElPaso3ConLosDatos() {
        llegarADocumentos()
        vm.onArchivosElegidos(listOf("content://doc/respaldo.pdf"))

        // La app se cierra: un ViewModel nuevo lee lo guardado en el teléfono
        val reabierto = nuevoViewModel()

        val estado = reabierto.uiState.value
        assertEquals(PasoAsistente.DOCUMENTOS, estado.paso)
        assertEquals(poder, estado.formato)
        assertEquals("Cliente", estado.nombre)
        assertEquals("Mandatario Demo", estado.datosFormato["mandatario"])
        assertEquals(listOf("respaldo.pdf"), estado.documentos.map { it.nombre })
        assertTrue(estado.borradorRecuperado)
        assertEquals("50", estado.idBorrador)
    }

    @Test
    fun loEscritoSinAvanzar_seGuardaAlPasarASegundoPlano() {
        vm.onOrigenElegido(OrigenTramite.PROPIO)
        vm.onContinuar()
        vm.onRutChange("11.111.111-1")

        vm.onPausa()

        assertEquals("11.111.111-1", telefono.guardado?.rut)
        assertEquals(PasoAsistente.ANTECEDENTES, telefono.guardado?.paso)
        // Antes de completar los antecedentes no se crea nada en el servidor
        assertTrue(repositorio.borradoresGuardados.isEmpty())
        assertEquals(EstadoGuardado.EN_TELEFONO, vm.uiState.value.guardado)
    }

    @Test
    fun sinDatos_noSeGuardaNada() {
        vm.onPausa()
        assertNull(telefono.guardado)
        assertEquals(0, telefono.vecesGuardado)
    }

    @Test
    fun alCompletarLosAntecedentes_seCreaElBorradorEnElServidor_yDespuesSeActualiza() {
        llegarADocumentos()

        val (idCreacion, datos) = repositorio.borradoresGuardados.single()
        assertNull(idCreacion)
        assertEquals("Cliente Demo", datos.nombreCompleto)
        assertEquals("2", datos.formatoId)
        assertEquals(mapOf("mandatario" to "Mandatario Demo"), datos.datosFormato)
        assertEquals("50", vm.uiState.value.idBorrador)
        assertEquals(EstadoGuardado.EN_SERVIDOR, vm.uiState.value.guardado)

        vm.onContinuar() // documentos -> firma: ahora actualiza el mismo borrador
        assertEquals("50", repositorio.borradoresGuardados.last().first)
        assertEquals(2, repositorio.borradoresGuardados.size)
    }

    @Test
    fun sinConexion_elBorradorQuedaSoloEnElTelefono() {
        repositorio.respuestaBorrador = { _, _ -> Result.failure(SinConexionException()) }

        llegarADocumentos()

        assertEquals(EstadoGuardado.EN_TELEFONO, vm.uiState.value.guardado)
        assertNull(vm.uiState.value.idBorrador)
        assertEquals(PasoAsistente.DOCUMENTOS, telefono.guardado?.paso)
    }

    @Test
    fun alFirmar_seEnviaElBorradorExistente_yNoSeCreaOtroTramite() {
        repositorio.respuestaEnviarBorrador = Result.success(tramite("50", ProcedureStatus.ENVIADO))
        llegarADocumentos()

        vm.onFirmaCompletada("Firma manuscrita digital")

        val (id, documentos, mecanismo) = repositorio.borradoresEnviados.single()
        assertEquals("50", id)
        assertEquals("Firma manuscrita digital", mecanismo)
        assertEquals(listOf("Poder simple.pdf"), documentos.map { it.nombre })
        assertTrue(repositorio.creados.isEmpty())
        assertTrue(vm.uiState.value.isSuccess)
        assertNull(telefono.guardado) // terminado: ya no hay trámite sin terminar
    }

    @Test
    fun siElBorradorSeEliminoEnOtroDispositivo_alFirmarSeCreaUnoNuevo() {
        repositorio.respuestaEnviarBorrador = Result.failure(NoEncontradoException())
        repositorio.respuestaCrear = Result.success(tramite("51", ProcedureStatus.ENVIADO))
        llegarADocumentos()

        vm.onFirmaCompletada("Firma manuscrita digital")

        assertEquals(1, repositorio.creados.size)
        assertTrue(vm.uiState.value.isSuccess)
    }

    @Test
    fun siFallaElEnvio_elBorradorSeConserva() {
        repositorio.respuestaEnviarBorrador = Result.failure(SinConexionException())
        llegarADocumentos()

        vm.onFirmaCompletada("Firma manuscrita digital")

        assertFalse(vm.uiState.value.isSuccess)
        assertEquals("Sin conexión con el servidor", vm.uiState.value.errorMessage)
        assertNotNull(telefono.guardado)
    }

    @Test
    fun empezarDeNuevo_borraElBorradorDelTelefonoYDelServidor() {
        llegarADocumentos()

        vm.onDescartarBorrador()

        assertNull(telefono.guardado)
        assertEquals(listOf("50"), repositorio.borradoresEliminados)
        val estado = vm.uiState.value
        assertEquals(PasoAsistente.ORIGEN, estado.paso)
        assertNull(estado.idBorrador)
        assertEquals(1, estado.formatos.size) // el catálogo no se vuelve a pedir
    }

    @Test
    fun continuarDesdeOtroDispositivo_cargaElBorradorDelServidorEnAntecedentes() {
        repositorio.detalle = Result.success(
            tramite("77", ProcedureStatus.BORRADOR).copy(
                nombreCompleto = "Ana María Prueba", formatoId = "2", datosFormato = mapOf("mandatario" to "Mandatario Demo")
            )
        )

        vm.abrirBorrador("77")

        val estado = vm.uiState.value
        assertEquals(PasoAsistente.ANTECEDENTES, estado.paso)
        assertEquals("77", estado.idBorrador)
        assertEquals(poder, estado.formato)
        assertEquals("Ana", estado.nombre)
        assertEquals("María Prueba", estado.apellido)
        assertEquals("Mandatario Demo", estado.datosFormato["mandatario"])
        assertEquals(EstadoGuardado.EN_SERVIDOR, estado.guardado)
        assertEquals("77", telefono.guardado?.idServidor)
    }

    @Test
    fun abrirUnTramiteQueYaNoEsBorrador_avisa() {
        repositorio.detalle = Result.success(tramite("77", ProcedureStatus.ENVIADO))

        vm.abrirBorrador("77")

        assertEquals("Este trámite ya no es un borrador", vm.uiState.value.errorBorrador)
        assertFalse(vm.uiState.value.cargandoBorrador)
    }

    private fun tramite(id: String, estado: ProcedureStatus) =
        Procedure(id, "11.111.111-1", "Cliente Demo", TipoPersona.NATURAL, TipoFirma.SIMPLE, estado, 0L)
}
