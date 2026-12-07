package cl.duoc.myapplication.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.myapplication.data.repository.AuthRepository
import cl.duoc.myapplication.data.repository.mensajeParaUsuario
import cl.duoc.myapplication.model.UserUiState
import cl.duoc.myapplication.validation.Validators
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

sealed interface RegistroEvento {
    /** La cuenta se creó; hay que iniciar sesión a mano (no se pudo entrar automáticamente). */
    data object Exitoso : RegistroEvento

    /** F9-T3: la cuenta se creó y la sesión ya quedó abierta: se sigue a completar la cuenta. */
    data object CuentaLista : RegistroEvento
}

class RegisterViewModel(
    private val repository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(UserUiState())
    val uiState: StateFlow<UserUiState> = _uiState.asStateFlow()

    private val _eventos = Channel<RegistroEvento>(Channel.BUFFERED)
    val eventos = _eventos.receiveAsFlow()

    fun onNombreChange(nombre: String) {
        _uiState.value = _uiState.value.copy(nombre = nombre, nombreError = null)
    }
    fun onApellidosChange(apellidos: String) {
        _uiState.value = _uiState.value.copy(apellidos = apellidos, apellidosError = null)
    }
    fun onRutChange(rut: String) {
        _uiState.value = _uiState.value.copy(rut = rut, rutError = null)
    }
    fun onCorreoChange(correo: String) {
        _uiState.value = _uiState.value.copy(correo = correo, correoError = null)
    }
    fun onPasswordChange(password: String) {
        _uiState.value = _uiState.value.copy(password = password, passwordError = null)
    }

    fun onCrearUsuarioClick() {
        val newState = _uiState.value.copy(
            nombreError = Validators.validarNombre(_uiState.value.nombre),
            apellidosError = Validators.validarNombre(_uiState.value.apellidos),
            rutError = Validators.validarRut(_uiState.value.rut),
            correoError = Validators.validarCorreo(_uiState.value.correo),
            passwordError = Validators.validarPassword(_uiState.value.password)
        )

        val hasError = listOf(
            newState.nombreError,
            newState.apellidosError,
            newState.rutError,
            newState.correoError,
            newState.passwordError
        ).any { it != null }

        if (hasError) {
            _uiState.value = newState
            return
        }

        _uiState.value = _uiState.value.copy(isLoading = true)

        viewModelScope.launch {
            val result = repository.registerUser(
                nombre = _uiState.value.nombre,
                apellidos = _uiState.value.apellidos,
                rut = _uiState.value.rut,
                correo = _uiState.value.correo,
                password = _uiState.value.password
            )

            if (result.isSuccess) {
                // F9-T3: entra de inmediato, para no volver al login justo después de registrarse
                val sesion = repository.login(_uiState.value.correo, _uiState.value.password)
                _uiState.value = _uiState.value.copy(isLoading = false)
                _eventos.send(if (sesion.isSuccess) RegistroEvento.CuentaLista else RegistroEvento.Exitoso)
            } else {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    correoError = result.exceptionOrNull()?.let { mensajeParaUsuario(it) }
                )
            }
        }
    }

    fun onRegistroConfirmado() {
        _uiState.value = UserUiState()
    }
}
