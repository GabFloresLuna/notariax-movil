package cl.duoc.myapplication.viewmodel

import app.cash.turbine.test
import cl.duoc.myapplication.data.repository.AuthRepository
import cl.duoc.myapplication.data.repository.ErrorParaUsuario
import io.mockk.coEvery
import io.mockk.coVerify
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
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {

    // Repositorio simulado: sin respuesta configurada, si el ViewModel lo llamara la prueba fallaría
    private val repositorio = mockk<AuthRepository>()
    private val viewModel = LoginViewModel(repositorio)

    @Before
    fun usarDispatcherDePrueba() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun restaurarDispatcher() {
        Dispatchers.resetMain()
    }

    @Test
    fun onLoginClick_camposVacios_muestraErrores() {
        viewModel.onLoginClick()

        assertEquals("El correo es obligatorio", viewModel.uiState.value.correoError)
        assertEquals("La contraseña es obligatoria", viewModel.uiState.value.passwordError)
        assertFalse(viewModel.uiState.value.isLoading)
        coVerify(exactly = 0) { repositorio.login(any(), any()) }
    }

    @Test
    fun escribir_limpiaLosErroresDelCampo() {
        viewModel.onLoginClick()

        viewModel.onCorreoChange("cliente.demo@notariax.test")
        viewModel.onPasswordChange("demo1234")

        assertNull(viewModel.uiState.value.correoError)
        assertNull(viewModel.uiState.value.passwordError)
    }

    @Test
    fun credencialesCorrectas_avisaUnaVezParaIrAlMenu() = runTest {
        coEvery { repositorio.login("cliente.demo@notariax.test", "demo1234") } returns Result.success(Unit)
        viewModel.onCorreoChange("cliente.demo@notariax.test")
        viewModel.onPasswordChange("demo1234")

        viewModel.eventos.test {
            viewModel.onLoginClick()

            assertEquals(LoginEvento.Exitoso, awaitItem())
        }
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun credencialesIncorrectas_muestraElMensajeBajoLaClave() {
        coEvery { repositorio.login(any(), any()) } returns
            Result.failure(ErrorParaUsuario("Correo o contraseña incorrectos"))
        viewModel.onCorreoChange("cliente.demo@notariax.test")
        viewModel.onPasswordChange("otra")

        viewModel.onLoginClick()

        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals("Correo o contraseña incorrectos", viewModel.uiState.value.passwordError)
    }
}
