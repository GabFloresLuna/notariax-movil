package cl.duoc.myapplication.viewmodel

import cl.duoc.myapplication.data.repository.mensajeParaUsuario
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.myapplication.data.repository.AuthRepository
import cl.duoc.myapplication.model.LoginUiState
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow

/** Hechos que la pantalla atiende una sola vez (no se guardan como estado). */
sealed interface LoginEvento {
    data object Exitoso : LoginEvento
}

class LoginViewModel(
    private val repository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    private val _eventos = Channel<LoginEvento>(Channel.BUFFERED)
    val eventos = _eventos.receiveAsFlow()

    fun onCorreoChange(correo: String) {
        _uiState.value = _uiState.value.copy(correo = correo, correoError = null)
    }

    fun onPasswordChange(password: String) {
        _uiState.value = _uiState.value.copy(password = password, passwordError = null)
    }

    fun onLoginClick() {
        var hasError = false
        var newState = _uiState.value

        if (_uiState.value.correo.isBlank()) {
            newState = newState.copy(correoError = "El correo es obligatorio")
            hasError = true
        }
        if (_uiState.value.password.isBlank()) {
            newState = newState.copy(passwordError = "La contraseña es obligatoria")
            hasError = true
        }

        if (hasError) {
            _uiState.value = newState
            return
        }

        _uiState.value = _uiState.value.copy(isLoading = true)
        
        viewModelScope.launch {
            val result = repository.login(_uiState.value.correo, _uiState.value.password)
            
            if (result.isSuccess) {
                _uiState.value = _uiState.value.copy(isLoading = false)
                _eventos.send(LoginEvento.Exitoso)
            } else {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    passwordError = mensajeParaUsuario(result.exceptionOrNull())
                )
            }
        }
    }
}