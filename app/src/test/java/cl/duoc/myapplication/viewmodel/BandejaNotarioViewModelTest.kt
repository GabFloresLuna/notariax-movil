package cl.duoc.myapplication.viewmodel

import cl.duoc.myapplication.data.repository.FakeProcedureRepository
import cl.duoc.myapplication.data.repository.SinPermisoException
import cl.duoc.myapplication.domain.FiltroBandeja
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
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BandejaNotarioViewModelTest {

    @Before fun usarDispatcherDePrueba() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun restaurarDispatcher() = Dispatchers.resetMain()

    private fun tramite(id: String, estado: ProcedureStatus, creado: Long, firma: TipoFirma = TipoFirma.SIMPLE) =
        Procedure(id, "11.111.111-1", "Cliente $id", "Persona natural", firma, estado, creado)

    private val repositorio = FakeProcedureRepository()
    private val vm by lazy { BandejaNotarioViewModel(repositorio, ahora = { 10_000L }) }

    @Test
    fun cargaLaBandejaYFiltra() {
        repositorio.remoto = Result.success(
            listOf(
                tramite("1", ProcedureStatus.ENVIADO, 3_000),
                tramite("2", ProcedureStatus.OBSERVADO, 1_000, TipoFirma.NOTARIADA),
                tramite("3", ProcedureStatus.ENVIADO, 2_000, TipoFirma.NOTARIADA)
            )
        )

        vm.cargar()
        assertFalse(vm.uiState.value.cargando)
        assertEquals(listOf("2", "3", "1"), vm.uiState.value.visibles.map { it.id })
        assertEquals(2, vm.uiState.value.resumen.porRevisar)

        vm.onFiltro(FiltroBandeja.POR_REVISAR)
        vm.onFirma(TipoFirma.NOTARIADA)
        assertEquals(listOf("3"), vm.uiState.value.visibles.map { it.id })

        vm.onFirma(TipoFirma.NOTARIADA) // tocarla de nuevo la quita
        assertNull(vm.uiState.value.firma)

        vm.onLimpiarFiltros()
        assertEquals(3, vm.uiState.value.visibles.size)
    }

    @Test
    fun siFallaLaRecarga_conservaLoQueYaSeVeia() {
        repositorio.remoto = Result.success(listOf(tramite("1", ProcedureStatus.ENVIADO, 1)))
        vm.cargar()

        repositorio.remoto = Result.failure(SinPermisoException())
        vm.cargar()

        assertEquals(1, vm.uiState.value.tramites.size)
        assertEquals(SinPermisoException().message, vm.uiState.value.error)
    }
}
