package cl.duoc.myapplication.viewmodel

import cl.duoc.myapplication.data.repository.FakeProcedureRepository
import cl.duoc.myapplication.data.repository.SesionExpiradaException
import cl.duoc.myapplication.data.repository.SinConexionException
import cl.duoc.myapplication.domain.GrupoTramites
import cl.duoc.myapplication.domain.OrdenFecha
import cl.duoc.myapplication.domain.TipoCliente
import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.model.TipoFirma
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

/** "Mis trámites" (F3-T2): carga con caché, pestañas, búsqueda y filtros. */
@OptIn(ExperimentalCoroutinesApi::class)
class MisTramitesViewModelTest {

    @Before
    fun usarDispatcherDePrueba() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun restaurarDispatcher() {
        Dispatchers.resetMain()
    }

    private fun tramite(
        id: String,
        estado: ProcedureStatus,
        firma: TipoFirma = TipoFirma.SIMPLE,
        persona: String = "Persona natural"
    ) = Procedure(
        id = id, rut = "11111111-1", nombreCompleto = "Demo Prueba $id", tipoPersona = persona,
        tipoFirma = firma, estado = estado, creadoEn = id.toLong()
    )

    @Test
    fun conInternet_abreEnCursoYCuentaCadaPestana() {
        val repositorio = FakeProcedureRepository(
            remoto = Result.success(
                listOf(
                    tramite("1", ProcedureStatus.ENVIADO),
                    tramite("2", ProcedureStatus.APROBADO),
                    tramite("3", ProcedureStatus.OBSERVADO)
                )
            )
        )

        val estado = MisTramitesViewModel(repositorio).uiState.value

        assertEquals(listOf("1"), estado.visibles.map { it.id })
        assertEquals(1, estado.conteos[GrupoTramites.FINALIZADOS])
        assertEquals(1, estado.conteos[GrupoTramites.REQUIEREN_ACCION])
        assertFalse(estado.isLoading)
        assertNull(estado.aviso)
        assertNull(estado.errorMessage)
    }

    @Test
    fun finalizados_estanEnSuPestana() {
        val repositorio = FakeProcedureRepository(
            remoto = Result.success(listOf(tramite("1", ProcedureStatus.ENVIADO), tramite("2", ProcedureStatus.RECHAZADO)))
        )
        val vm = MisTramitesViewModel(repositorio)

        vm.seleccionarGrupo(GrupoTramites.FINALIZADOS)

        assertEquals(listOf("2"), vm.uiState.value.visibles.map { it.id })
    }

    @Test
    fun sinInternetConListaGuardada_laMuestraConAviso() {
        val repositorio = FakeProcedureRepository(
            guardados = listOf(tramite("1", ProcedureStatus.EN_REVISION)),
            remoto = Result.failure(SinConexionException())
        )

        val estado = MisTramitesViewModel(repositorio).uiState.value

        assertEquals(listOf("1"), estado.visibles.map { it.id })
        assertTrue(estado.aviso!!.startsWith("Sin conexión"))
        assertNull(estado.errorMessage)
    }

    @Test
    fun sinInternetYSinListaGuardada_muestraElError() {
        val repositorio = FakeProcedureRepository(remoto = Result.failure(SinConexionException()))

        val estado = MisTramitesViewModel(repositorio).uiState.value

        assertTrue(estado.todos.isEmpty())
        assertEquals("Sin conexión con el servidor", estado.errorMessage)
        assertFalse(estado.isLoading)
    }

    @Test
    fun sesionExpirada_muestraElMensaje() {
        val repositorio = FakeProcedureRepository(remoto = Result.failure(SesionExpiradaException()))

        val estado = MisTramitesViewModel(repositorio).uiState.value

        assertEquals("Tu sesión expiró, inicia sesión nuevamente", estado.errorMessage)
    }

    @Test
    fun filtrosCombinados_yLimpiarMantieneLaPestanaYElOrden() {
        val repositorio = FakeProcedureRepository(
            remoto = Result.success(
                listOf(
                    tramite("1", ProcedureStatus.ENVIADO, TipoFirma.SIMPLE),
                    tramite("2", ProcedureStatus.ENVIADO, TipoFirma.AVANZADA, "Empresa"),
                    tramite("3", ProcedureStatus.EN_REVISION, TipoFirma.AVANZADA),
                    tramite("4", ProcedureStatus.ENVIADO, TipoFirma.NOTARIADA, "Empresa")
                )
            )
        )
        val vm = MisTramitesViewModel(repositorio)

        vm.alternarTipoFirma(TipoFirma.AVANZADA)
        vm.alternarTipoCliente(TipoCliente.EMPRESA)
        assertEquals(listOf("2"), vm.uiState.value.visibles.map { it.id })

        vm.alternarTipoFirma(TipoFirma.AVANZADA) // se desmarca: queda solo "Empresa"
        vm.cambiarOrden()
        assertEquals(listOf("2", "4"), vm.uiState.value.visibles.map { it.id })

        vm.buscar("Prueba 4")
        assertEquals(listOf("4"), vm.uiState.value.visibles.map { it.id })

        vm.limpiarFiltros()
        val estado = vm.uiState.value
        assertFalse(estado.filtro.hayFiltrosActivos)
        assertEquals(OrdenFecha.ANTIGUOS, estado.filtro.orden)
        assertEquals(listOf("1", "2", "3", "4"), estado.visibles.map { it.id })
    }

    @Test
    fun refrescar_conInternet_reemplazaLaListaYConservaLosFiltros() {
        val repositorio = FakeProcedureRepository(
            remoto = Result.success(listOf(tramite("1", ProcedureStatus.ENVIADO)))
        )
        val vm = MisTramitesViewModel(repositorio)
        vm.seleccionarGrupo(GrupoTramites.REQUIEREN_ACCION)
        repositorio.remoto = Result.success(
            listOf(tramite("1", ProcedureStatus.ENVIADO), tramite("3", ProcedureStatus.OBSERVADO))
        )

        vm.refrescar()

        val estado = vm.uiState.value
        assertEquals(GrupoTramites.REQUIEREN_ACCION, estado.filtro.grupo)
        assertEquals(listOf("3"), estado.visibles.map { it.id })
        assertFalse(estado.isRefreshing)
        assertNull(estado.aviso)
    }

    @Test
    fun refrescar_sinInternet_mantieneLaListaVisibleConAviso() {
        val repositorio = FakeProcedureRepository(
            remoto = Result.success(listOf(tramite("1", ProcedureStatus.ENVIADO)))
        )
        val vm = MisTramitesViewModel(repositorio)
        repositorio.remoto = Result.failure(SinConexionException())

        vm.refrescar()

        val estado = vm.uiState.value
        assertEquals(listOf("1"), estado.visibles.map { it.id })
        assertFalse(estado.isRefreshing)
        assertTrue(estado.aviso!!.startsWith("Sin conexión"))
        assertNull(estado.errorMessage)
    }
}
