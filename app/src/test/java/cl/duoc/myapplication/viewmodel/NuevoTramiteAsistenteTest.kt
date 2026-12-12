package cl.duoc.myapplication.viewmodel

import app.cash.turbine.test
import cl.duoc.myapplication.data.archivos.FakeArchivos
import cl.duoc.myapplication.data.borrador.FakeBorradorLocal
import cl.duoc.myapplication.data.repository.FakeProcedureRepository
import cl.duoc.myapplication.data.repository.SinConexionException
import cl.duoc.myapplication.domain.AsistenteTramite
import cl.duoc.myapplication.domain.CampoFormato
import cl.duoc.myapplication.domain.Formato
import cl.duoc.myapplication.domain.OrigenTramite
import cl.duoc.myapplication.domain.PasoAsistente
import cl.duoc.myapplication.domain.TipoCampo
import cl.duoc.myapplication.model.PerfilUsuario
import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.model.Rol
import cl.duoc.myapplication.model.TipoCuenta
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Asistente "Nuevo trámite" (F3-T3): validación por paso, volver atrás sin perder datos y formatos. */
@OptIn(ExperimentalCoroutinesApi::class)
class NuevoTramiteAsistenteTest {

    @Before fun usarDispatcherDePrueba() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun restaurarDispatcher() = Dispatchers.resetMain()

    private val poder = Formato(
        id = "2", codigo = "PODER-SIMPLE", nombre = "Poder simple", categoria = "Personal", descripcion = "",
        campos = listOf(
            CampoFormato("mandatario", "Nombre del mandatario", TipoCampo.TEXTO),
            CampoFormato("rut_mandatario", "RUT del mandatario", TipoCampo.RUT),
            CampoFormato("nota", "Nota", TipoCampo.TEXTO, obligatorio = false)
        ),
        tiposFirmaPermitidos = setOf(TipoFirma.SIMPLE, TipoFirma.AVANZADA), precioReferencia = 2_990
    )
    private val viaje = poder.copy(id = "3", codigo = "AUT-VIAJE", nombre = "Autorización de viaje", tiposFirmaPermitidos = setOf(TipoFirma.NOTARIADA))

    private val repositorio = FakeProcedureRepository(formatos = Result.success(listOf(poder, viaje)))
    private val archivos = FakeArchivos()
    private val borradorLocal = FakeBorradorLocal()

    // Se crea después de fijar el dispatcher: el ViewModel carga el catálogo al nacer
    private val vm by lazy { NewProcedureViewModel(repositorio, archivos, borradorLocal) }

    private fun completarSolicitante() {
        vm.onRutChange("11.111.111-1")
        vm.onNombreChange("Cliente")
        vm.onApellidoChange("Demo")
    }

    @Test
    fun alAbrir_cargaElCatalogoDeFormatos() {
        assertEquals(listOf("2", "3"), vm.uiState.value.formatos.map { it.id })
        assertFalse(vm.uiState.value.cargandoFormatos)
    }

    @Test
    fun siFallaElCatalogo_muestraElErrorYSePuedeReintentar() {
        repositorio.formatos = Result.failure(SinConexionException())
        val sinRed = NewProcedureViewModel(repositorio, FakeArchivos(), FakeBorradorLocal())
        assertEquals("Sin conexión con el servidor", sinRed.uiState.value.errorFormatos)

        repositorio.formatos = Result.success(listOf(poder))
        sinRed.cargarFormatos()

        assertNull(sinRed.uiState.value.errorFormatos)
        assertEquals(1, sinRed.uiState.value.formatos.size)
    }

    @Test
    fun sinElegirOrigen_noAvanzaYDiceQueFalta() {
        vm.onContinuar()

        val estado = vm.uiState.value
        assertEquals(PasoAsistente.ORIGEN, estado.paso)
        assertTrue(estado.intentoAvanzar)
        assertEquals("Falta: elegir cómo empezar", AsistenteTramite.textoPendientes(AsistenteTramite.pendientes(estado)))
    }

    @Test
    fun usarFormato_sinElegirUno_noAvanza() {
        vm.onOrigenElegido(OrigenTramite.FORMATO)
        vm.onContinuar()

        assertEquals(PasoAsistente.ORIGEN, vm.uiState.value.paso)
        assertEquals(listOf("elegir un formato"), AsistenteTramite.pendientes(vm.uiState.value))
    }

    @Test
    fun antecedentesIncompletos_marcanCadaErrorYNoAvanzan() {
        vm.onFormatoElegido(poder)
        vm.onContinuar()
        vm.onRutChange("11111111-2")
        vm.onCampoFormatoChange("rut_mandatario", "12.345.678-5")

        vm.onContinuar()

        val estado = vm.uiState.value
        assertEquals(PasoAsistente.ANTECEDENTES, estado.paso)
        assertEquals("El dígito verificador no corresponde", estado.rutError)
        assertNotNull(estado.nombreError)
        assertEquals(setOf("mandatario"), estado.erroresFormato.keys) // el opcional vacío no es error
        assertEquals(
            listOf("RUT", "Nombre", "Apellido", "Nombre del mandatario"),
            AsistenteTramite.pendientes(estado)
        )
    }

    @Test
    fun recorridoCompletoConFormato_llegaAlResumenYPideFirmar() = runTest {
        vm.onFormatoElegido(poder)
        vm.onContinuar()
        completarSolicitante()
        vm.onCampoFormatoChange("mandatario", "Mandatario Demo")
        vm.onCampoFormatoChange("rut_mandatario", "12.345.678-5")
        vm.onContinuar()
        assertEquals(PasoAsistente.DOCUMENTOS, vm.uiState.value.paso)
        vm.onContinuar() // con formato los documentos son opcionales
        assertEquals(PasoAsistente.FIRMA, vm.uiState.value.paso)
        vm.onTipoFirmaChange(TipoFirma.AVANZADA)
        vm.onContinuar()
        assertEquals(PasoAsistente.RESUMEN, vm.uiState.value.paso)

        vm.eventos.test {
            vm.onContinuar() // falta la declaración
            assertEquals(PasoAsistente.RESUMEN, vm.uiState.value.paso)
            assertNotNull(vm.uiState.value.declaracionError)

            vm.onDeclaracionChange(true)
            vm.onContinuar()
            assertEquals(NuevoTramiteEvento.IrAFirmar(TipoFirma.AVANZADA), awaitItem())
        }
    }

    @Test
    fun documentosPropios_exigenAlMenosUnArchivo() {
        vm.onOrigenElegido(OrigenTramite.PROPIO)
        vm.onContinuar()
        completarSolicitante()
        vm.onContinuar()

        vm.onContinuar()
        assertEquals(PasoAsistente.DOCUMENTOS, vm.uiState.value.paso)
        assertEquals("Adjunta o fotografía al menos un documento", vm.uiState.value.documentosError)

        vm.onArchivosElegidos(listOf("content://doc/hoja.pdf"))
        vm.onContinuar()
        assertEquals(PasoAsistente.FIRMA, vm.uiState.value.paso)
    }

    @Test
    fun volverAtras_noPierdeDatos() {
        vm.onFormatoElegido(poder)
        vm.onContinuar()
        completarSolicitante()
        vm.onCampoFormatoChange("mandatario", "Mandatario Demo")

        assertTrue(vm.onAtras())
        assertEquals(PasoAsistente.ORIGEN, vm.uiState.value.paso)
        assertFalse(vm.onAtras()) // en el primer paso, atrás sale del asistente

        vm.onContinuar()
        val estado = vm.uiState.value
        assertEquals(PasoAsistente.ANTECEDENTES, estado.paso)
        assertEquals("Cliente", estado.nombre)
        assertEquals("Mandatario Demo", estado.datosFormato["mandatario"])
    }

    @Test
    fun formatoQueNoPermiteLaFirmaElegida_laCambiaYBloqueaLasDemas() {
        vm.onTipoFirmaChange(TipoFirma.SIMPLE)
        vm.onFormatoElegido(viaje)
        assertEquals(TipoFirma.NOTARIADA, vm.uiState.value.tipoFirma)

        vm.onTipoFirmaChange(TipoFirma.SIMPLE)
        assertEquals(TipoFirma.NOTARIADA, vm.uiState.value.tipoFirma)
    }

    @Test
    fun cambiarDeFormato_reiniciaSusCampos_yPasarADocumentosPropiosLoQuita() {
        vm.onFormatoElegido(poder)
        vm.onCampoFormatoChange("mandatario", "Mandatario Demo")
        vm.onFormatoElegido(poder) // el mismo: conserva
        assertEquals("Mandatario Demo", vm.uiState.value.datosFormato["mandatario"])

        vm.onFormatoElegido(viaje)
        assertTrue(vm.uiState.value.datosFormato.isEmpty())

        vm.onOrigenElegido(OrigenTramite.PROPIO)
        assertNull(vm.uiState.value.formato)
    }

    @Test
    fun cambiarAPersonaEmpresa_borraSoloLosDatosDelSolicitante() {
        vm.onFormatoElegido(poder)
        vm.onContinuar()
        completarSolicitante()

        vm.onTipoPersonaChange(TipoPersona.EMPRESA)

        val estado = vm.uiState.value
        assertEquals("", estado.rut)
        assertEquals(PasoAsistente.ANTECEDENTES, estado.paso)
        assertEquals(poder, estado.formato)
    }

    @Test
    fun editarDesdeElResumen_soloVaHaciaAtras() {
        vm.onOrigenElegido(OrigenTramite.PROPIO)
        vm.irAPaso(PasoAsistente.RESUMEN)
        assertEquals(PasoAsistente.ORIGEN, vm.uiState.value.paso) // no se puede saltar pasos sin validar
    }

    @Test
    fun documentos_seReordenan() {
        vm.onArchivosElegidos(listOf("content://doc/a.pdf", "content://doc/b.pdf"))
        val b = vm.uiState.value.documentos[1]

        vm.onDocumentoMovido(b, haciaArriba = true)

        assertEquals(listOf("b.pdf", "a.pdf"), vm.uiState.value.documentos.map { it.nombre })
    }

    @Test
    fun alFirmar_enviaElFormatoYSoloSusCamposConValor() {
        repositorio.respuestaCrear = Result.success(
            Procedure("9", "11111111-1", "Cliente Demo", TipoPersona.NATURAL, TipoFirma.SIMPLE, ProcedureStatus.ENVIADO, 0L)
        )
        vm.onFormatoElegido(poder)
        completarSolicitante()
        vm.onCampoFormatoChange("mandatario", "  Mandatario Demo ")
        vm.onCampoFormatoChange("rut_mandatario", "12.345.678-5")
        vm.onCampoFormatoChange("nota", "")

        vm.onFirmaCompletada("Firma manuscrita digital")

        val creado = repositorio.creados.single()
        assertEquals("2", creado.formatoId)
        assertEquals(mapOf("mandatario" to "Mandatario Demo", "rut_mandatario" to "12.345.678-5"), creado.datosFormato)
        assertEquals("Cliente Demo", creado.nombreCompleto)
        assertTrue(vm.uiState.value.isSuccess)

        vm.onTramiteConfirmado()
        assertEquals(PasoAsistente.ORIGEN, vm.uiState.value.paso)
        assertEquals(2, vm.uiState.value.formatos.size) // el catálogo no se vuelve a pedir
    }

    @Test
    fun alFirmarConFormato_generaElPdfYLoAdjuntaComoPrimerDocumento() {
        repositorio.respuestaCrear = Result.success(
            Procedure("9", "11111111-1", "Cliente Demo", TipoPersona.NATURAL, TipoFirma.SIMPLE, ProcedureStatus.ENVIADO, 0L)
        )
        vm.onFormatoElegido(poder)
        completarSolicitante()
        vm.onCampoFormatoChange("mandatario", "Mandatario Demo")
        vm.onArchivosElegidos(listOf("content://doc/respaldo.pdf"))

        vm.onFirmaCompletada("Firma manuscrita digital")

        assertEquals("Poder simple", archivos.generados.single().titulo)
        assertEquals(listOf("Poder simple.pdf", "respaldo.pdf"), repositorio.creados.single().documentos.map { it.nombre })
    }

    @Test
    fun documentosPropios_noGeneranPdf() {
        vm.onOrigenElegido(OrigenTramite.PROPIO)
        completarSolicitante()
        vm.onArchivosElegidos(listOf("content://doc/hoja.pdf"))

        vm.onFirmaCompletada("Firma manuscrita digital")

        assertTrue(archivos.generados.isEmpty())
        assertEquals(listOf("hoja.pdf"), repositorio.creados.single().documentos.map { it.nombre })
    }

    @Test
    fun siNoSePuedeGenerarElPdf_noCreaElTramiteYAvisa() {
        archivos.falloAlGenerar = true
        vm.onFormatoElegido(poder)
        completarSolicitante()

        vm.onFirmaCompletada("Firma manuscrita digital")

        assertTrue(repositorio.creados.isEmpty())
        assertEquals("No se pudo generar el documento del formato. Intenta de nuevo.", vm.uiState.value.errorMessage)
        assertFalse(vm.uiState.value.isLoading)
    }

    @Test
    fun conFormato_elPdfOcupaUnCupo_soloSeAdjuntanDos() {
        vm.onFormatoElegido(poder)
        vm.onArchivosElegidos(listOf("content://doc/a.pdf", "content://doc/b.pdf", "content://doc/c.pdf"))

        assertEquals(listOf("a.pdf", "b.pdf"), vm.uiState.value.documentos.map { it.nombre })
        assertEquals("Puedes adjuntar hasta 2 documentos por trámite", vm.uiState.value.documentosError)
    }

    @Test
    fun pasarAFormatoConTresAdjuntos_pideQuitarUnoAntesDeAvanzar() {
        vm.onOrigenElegido(OrigenTramite.PROPIO)
        vm.onArchivosElegidos(listOf("content://doc/a.pdf", "content://doc/b.pdf", "content://doc/c.pdf"))
        vm.onFormatoElegido(poder)

        val estado = vm.uiState.value.copy(paso = PasoAsistente.DOCUMENTOS)
        assertEquals(listOf("dejar como máximo 2 documentos adjuntos"), AsistenteTramite.pendientes(estado))
    }

    // --- F9-T3: el solicitante parte con los datos de la cuenta ---

    private val cuenta = PerfilUsuario("Cliente", "Demo", "11.111.111-1", "cliente.demo@notariax.test", Rol.CLIENTE, TipoCuenta.PERSONA)

    @Test
    fun alLlegarAAntecedentes_elSolicitanteVieneDeLaCuenta() {
        val conCuenta = NewProcedureViewModel(repositorio, FakeArchivos(), FakeBorradorLocal(), perfilCuenta = { cuenta })
        conCuenta.onOrigenElegido(OrigenTramite.FORMATO)
        conCuenta.onFormatoElegido(poder)

        conCuenta.onContinuar()

        val estado = conCuenta.uiState.value
        assertEquals(PasoAsistente.ANTECEDENTES, estado.paso)
        assertEquals("11.111.111-1", estado.rut)
        assertEquals("Cliente", estado.nombre)
        assertEquals("Demo", estado.apellido)
        assertEquals("Cliente Demo", estado.solicitanteDeLaCuenta)
    }

    @Test
    fun cambiarAEmpresa_dejaLosCamposVaciosParaOtraPersona() {
        val conCuenta = NewProcedureViewModel(repositorio, FakeArchivos(), FakeBorradorLocal(), perfilCuenta = { cuenta })
        conCuenta.onOrigenElegido(OrigenTramite.FORMATO)
        conCuenta.onFormatoElegido(poder)
        conCuenta.onContinuar()

        conCuenta.onTipoPersonaChange(TipoPersona.EMPRESA)

        assertEquals("", conCuenta.uiState.value.rut)
        assertNull(conCuenta.uiState.value.solicitanteDeLaCuenta)

        // Al volver a persona natural, vuelven los datos de la cuenta
        conCuenta.onTipoPersonaChange(TipoPersona.NATURAL)
        assertEquals("11.111.111-1", conCuenta.uiState.value.rut)
    }
}
