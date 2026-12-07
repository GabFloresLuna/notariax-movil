package cl.duoc.myapplication.viewmodel

import app.cash.turbine.test
import cl.duoc.myapplication.data.archivos.FakeArchivos
import cl.duoc.myapplication.data.borrador.FakeBorradorLocal
import cl.duoc.myapplication.data.repository.AuthRepository
import cl.duoc.myapplication.data.repository.FakeProcedureRepository
import cl.duoc.myapplication.domain.OrigenTramite
import cl.duoc.myapplication.domain.PasoAsistente
import cl.duoc.myapplication.model.TipoFirma
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Pruebas de los eventos de una sola vez (navegar, abrir el diálogo de éxito). */
@OptIn(ExperimentalCoroutinesApi::class)
class EventosViewModelTest {

    @Before
    fun usarDispatcherDePrueba() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun restaurarDispatcher() {
        Dispatchers.resetMain()
    }

    @Test
    fun login_correcto_emiteEventoExitosoYNoDejaBanderaEnElEstado() = runTest {
        val repositorio = mockk<AuthRepository>()
        coEvery { repositorio.login("a@notariax.test", "clave1234") } returns Result.success(Unit)
        val viewModel = LoginViewModel(repositorio)
        viewModel.onCorreoChange("a@notariax.test")
        viewModel.onPasswordChange("clave1234")

        viewModel.eventos.test {
            viewModel.onLoginClick()

            assertEquals(LoginEvento.Exitoso, awaitItem())
        }
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun login_conError_muestraElErrorYNoEmiteEvento() = runTest {
        val repositorio = mockk<AuthRepository>()
        coEvery { repositorio.login(any(), any()) } returns Result.failure(Exception("Correo o contraseña incorrectos"))
        val viewModel = LoginViewModel(repositorio)
        viewModel.onCorreoChange("a@notariax.test")
        viewModel.onPasswordChange("mala")

        viewModel.eventos.test {
            viewModel.onLoginClick()

            expectNoEvents()
        }
        assertEquals("Correo o contraseña incorrectos", viewModel.uiState.value.passwordError)
    }

    @Test
    fun registro_correcto_emiteEventoCuentaLista() = runTest {
        val repositorio = mockk<AuthRepository>()
        coEvery { repositorio.registerUser(any(), any(), any(), any(), any()) } returns Result.success(Unit)
        coEvery { repositorio.login(any(), any()) } returns Result.success(Unit) // F9-T3: entra de inmediato
        val viewModel = RegisterViewModel(repositorio)
        viewModel.onNombreChange("Ana")
        viewModel.onApellidosChange("Soto")
        viewModel.onRutChange("12345678-5")
        viewModel.onCorreoChange("ana@notariax.test")
        viewModel.onPasswordChange("clave1234")

        viewModel.eventos.test {
            viewModel.onCrearUsuarioClick()

            assertEquals(RegistroEvento.CuentaLista, awaitItem())
        }
    }

    @Test
    fun nuevoTramite_asistenteCompleto_emiteIrAFirmarConElTipoDeFirma() = runTest {
        val viewModel = NewProcedureViewModel(FakeProcedureRepository(), FakeArchivos(), FakeBorradorLocal())
        viewModel.onOrigenElegido(OrigenTramite.PROPIO)
        viewModel.onContinuar()
        viewModel.onRutChange("12345678-5")
        viewModel.onNombreChange("Ana")
        viewModel.onApellidoChange("Soto")
        viewModel.onContinuar()
        viewModel.onArchivosElegidos(listOf("content://doc/doc.pdf"))
        viewModel.onContinuar()
        viewModel.onTipoFirmaChange(TipoFirma.AVANZADA)
        viewModel.onContinuar()
        viewModel.onDeclaracionChange(true)

        viewModel.eventos.test {
            viewModel.onContinuar()

            assertEquals(NuevoTramiteEvento.IrAFirmar(TipoFirma.AVANZADA), awaitItem())
        }
    }

    @Test
    fun nuevoTramite_pasoIncompleto_muestraErroresYNoNavega() = runTest {
        val viewModel = NewProcedureViewModel(FakeProcedureRepository(), FakeArchivos(), FakeBorradorLocal())
        viewModel.onOrigenElegido(OrigenTramite.PROPIO)
        viewModel.onContinuar()

        viewModel.eventos.test {
            viewModel.onContinuar()

            expectNoEvents()
        }
        assertTrue(viewModel.uiState.value.rutError != null)
        assertEquals(PasoAsistente.ANTECEDENTES, viewModel.uiState.value.paso)
    }
}
