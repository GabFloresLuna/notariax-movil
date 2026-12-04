package cl.duoc.myapplication.viewmodel

import cl.duoc.myapplication.data.repository.AuthRepository
import cl.duoc.myapplication.data.repository.SinConexionException
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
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

@OptIn(ExperimentalCoroutinesApi::class)
class ForgotPasswordViewModelTest {

    private val repositorio = mockk<AuthRepository>()

    @Before
    fun usarDispatcherDePrueba() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun restaurarDispatcher() {
        Dispatchers.resetMain()
    }

    @Test
    fun correoVacio_muestraErrorYNoLlamaAlServidor() {
        val viewModel = ForgotPasswordViewModel(repositorio)

        viewModel.onRecoverClick()

        assertEquals("El correo es obligatorio", viewModel.uiState.value.correoError)
        coVerify(exactly = 0) { repositorio.recoverPassword(any()) }
    }

    @Test
    fun escribirCorreo_limpiaElErrorAnterior() {
        val viewModel = ForgotPasswordViewModel(repositorio)
        viewModel.onRecoverClick()

        viewModel.onCorreoChange("cliente.demo@notariax.test")

        assertNull(viewModel.uiState.value.correoError)
        assertEquals("cliente.demo@notariax.test", viewModel.uiState.value.correo)
    }

    @Test
    fun envioCorrecto_avisaQueSeMandaronLasInstrucciones() {
        coEvery { repositorio.recoverPassword("cliente.demo@notariax.test") } returns Result.success(Unit)
        val viewModel = ForgotPasswordViewModel(repositorio)
        viewModel.onCorreoChange("cliente.demo@notariax.test")

        viewModel.onRecoverClick()

        val estado = viewModel.uiState.value
        assertFalse(estado.isLoading)
        assertTrue(estado.isSuccess)
        assertEquals("Instrucciones enviadas a tu correo.", estado.mensaje)
    }

    @Test
    fun sinRed_muestraUnMensajeComprensible() {
        coEvery { repositorio.recoverPassword(any()) } returns Result.failure(SinConexionException())
        val viewModel = ForgotPasswordViewModel(repositorio)
        viewModel.onCorreoChange("cliente.demo@notariax.test")

        viewModel.onRecoverClick()

        val estado = viewModel.uiState.value
        assertFalse(estado.isLoading)
        assertFalse(estado.isSuccess)
        assertTrue(estado.mensaje!!.isNotBlank())
        assertEquals(SinConexionException().message, estado.mensaje)
    }
}
