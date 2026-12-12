package cl.duoc.myapplication.viewmodel

import androidx.compose.ui.geometry.Offset
import cl.duoc.myapplication.data.firma.FirmaGuardadaRepository
import cl.duoc.myapplication.domain.ColorTinta
import cl.duoc.myapplication.domain.FirmaDibujada
import cl.duoc.myapplication.domain.GrosorTrazo
import cl.duoc.myapplication.domain.PuntoFirma
import java.io.IOException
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

/** F9-T1: firma guardada en el perfil y su carga en la pantalla de firma. */
@OptIn(ExperimentalCoroutinesApi::class)
class MiFirmaViewModelTest {

    @Before fun usarDispatcherDePrueba() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun restaurarDispatcher() = Dispatchers.resetMain()

    private class FakeFirmaGuardada(var firma: FirmaDibujada? = null, var falla: Boolean = false) : FirmaGuardadaRepository {
        override suspend fun obtener() = firma
        override suspend fun guardar(firma: FirmaDibujada): Result<Unit> {
            if (falla) return Result.failure(IOException("No se pudo guardar tu firma en el teléfono. Intenta de nuevo."))
            this.firma = firma
            return Result.success(Unit)
        }
        override suspend fun borrar(): Result<Unit> = Result.success(Unit).also { firma = null }
    }

    private val firma = FirmaDibujada(
        trazos = listOf(listOf(PuntoFirma(0.1f, 0.7f), PuntoFirma(0.4f, 0.2f), PuntoFirma(0.9f, 0.8f))),
        proporcion = 2.5f,
        grosor = GrosorTrazo.FINO,
        tinta = ColorTinta.NEGRA
    )

    @Test
    fun alAbrir_cargaLaFirmaGuardada() {
        val vm = MiFirmaViewModel(FakeFirmaGuardada(firma))

        assertFalse(vm.uiState.value.cargando)
        assertEquals(firma, vm.uiState.value.guardada)
    }

    @Test
    fun guardar_laDejaEnElPerfilYAvisa() {
        val repo = FakeFirmaGuardada()
        val vm = MiFirmaViewModel(repo)

        vm.onGuardar(firma)

        assertEquals(firma, repo.firma)
        assertEquals(firma, vm.uiState.value.guardada)
        assertEquals("Firma guardada en tu perfil", vm.uiState.value.mensaje)
        vm.onMensajeMostrado()
        assertNull(vm.uiState.value.mensaje)
    }

    @Test
    fun siNoSePuedeGuardar_muestraElError() {
        val vm = MiFirmaViewModel(FakeFirmaGuardada(falla = true))

        vm.onGuardar(firma)

        assertNull(vm.uiState.value.guardada)
        assertEquals("No se pudo guardar tu firma en el teléfono. Intenta de nuevo.", vm.uiState.value.error)
    }

    @Test
    fun borrar_quitaLaFirma() {
        val vm = MiFirmaViewModel(FakeFirmaGuardada(firma))

        vm.onBorrar()

        assertNull(vm.uiState.value.guardada)
        assertEquals("Borraste la firma de tu perfil", vm.uiState.value.mensaje)
    }

    @Test
    fun usarLaFirmaGuardada_laPoneEnElRecuadroConSuGrosorYTinta() {
        val dibujo = SimpleSignatureViewModel().apply {
            onTamanoLienzo(1000f, 400f)
            onTrazoIniciado(Offset(5f, 5f)) // lo dibujado antes se reemplaza
        }

        dibujo.onCargarFirma(firma)

        val estado = dibujo.uiState.value
        assertEquals(1, estado.trazos.size)
        assertEquals(100f, estado.trazos[0][0].x, 0.01f)
        assertEquals(280f, estado.trazos[0][0].y, 0.01f)
        assertEquals(GrosorTrazo.FINO, estado.grosor)
        assertEquals(ColorTinta.NEGRA, estado.tinta)
        assertEquals(firma, dibujo.firmaValida())
    }

    @Test
    fun siElRecuadroAunNoTieneTamano_laFirmaSeCargaCuandoLoTenga() {
        val dibujo = SimpleSignatureViewModel()

        dibujo.onCargarFirma(firma)
        assertFalse(dibujo.uiState.value.hayTrazos)

        dibujo.onTamanoLienzo(1000f, 400f)
        assertEquals(3, dibujo.uiState.value.trazos.single().size)
        assertNull(dibujo.uiState.value.firmaPorCargar)
    }
}
