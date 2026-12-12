// app/src/test/java/cl/duoc/myapplication/viewmodel/RegisterViewModelTest.kt
package cl.duoc.myapplication.viewmodel

import app.cash.turbine.test
import cl.duoc.myapplication.data.repository.AuthRepository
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
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RegisterViewModelTest {

    @Before fun usarDispatcherDePrueba() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun restaurarDispatcher() = Dispatchers.resetMain()

    private val viewModel = RegisterViewModel(mockk<AuthRepository>())

    @Test
    fun onCrearUsuarioClick_rutConDigitoMalo_muestraErrorDeRut() {
        viewModel.onNombreChange("Ana")
        viewModel.onApellidosChange("Soto")
        viewModel.onRutChange("12345678-9")
        viewModel.onCorreoChange("a@a.cl")
        viewModel.onPasswordChange("clave1234")

        viewModel.onCrearUsuarioClick()

        assertEquals("El dígito verificador no corresponde", viewModel.uiState.value.rutError)
        assertNull(viewModel.uiState.value.nombreError)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    private fun registrar(vm: RegisterViewModel) {
        vm.onNombreChange("Ana")
        vm.onApellidosChange("Soto")
        vm.onRutChange("11.111.111-1")
        vm.onCorreoChange("ana.soto@notariax.test")
        vm.onPasswordChange("clave1234")
        vm.onCrearUsuarioClick()
    }

    // F9-T3: tras registrarse se entra de inmediato, sin volver al login
    @Test
    fun alRegistrarse_iniciaSesionYAvisaQueLaCuentaEstaLista() = runTest {
        val repo = mockk<AuthRepository>()
        coEvery { repo.registerUser(any(), any(), any(), any(), any()) } returns Result.success(Unit)
        coEvery { repo.login("ana.soto@notariax.test", "clave1234") } returns Result.success(Unit)
        val vm = RegisterViewModel(repo)

        vm.eventos.test {
            registrar(vm)
            assertEquals(RegistroEvento.CuentaLista, awaitItem())
        }
    }

    @Test
    fun siNoPuedeEntrarSolo_pideIniciarSesionAMano() = runTest {
        val repo = mockk<AuthRepository>()
        coEvery { repo.registerUser(any(), any(), any(), any(), any()) } returns Result.success(Unit)
        coEvery { repo.login(any(), any()) } returns Result.failure(Exception("Sin conexión con el servidor"))
        val vm = RegisterViewModel(repo)

        vm.eventos.test {
            registrar(vm)
            assertEquals(RegistroEvento.Exitoso, awaitItem())
        }
    }
}
