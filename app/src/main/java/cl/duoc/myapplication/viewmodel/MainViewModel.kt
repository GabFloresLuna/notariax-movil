package cl.duoc.myapplication.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.myapplication.data.repository.AuthRepository
import cl.duoc.myapplication.model.MainMenuUiState
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class MainViewModel(
    private val repository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(MainMenuUiState())
    val uiState: StateFlow<MainMenuUiState> = _uiState.asStateFlow()

    fun cargarSesion() {
        _uiState.value = _uiState.value.copy(isLoading = true)

        viewModelScope.launch {
            val correo = repository.getUsuarioLogueado()

            _uiState.value = _uiState.value.copy(
                isLoading = false,
                nombreUsuario = correo ?: "",
                estaLogueado = correo != null
            )
        }
    }

    fun onLogoutClick() {
        viewModelScope.launch {
            repository.logout()
            _uiState.value = _uiState.value.copy(nombreUsuario = "", estaLogueado = false)
        }
    }
}
