package cl.duoc.myapplication.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.myapplication.model.AdvancedSignatureUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AdvancedSignatureViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(AdvancedSignatureUiState())
    val uiState: StateFlow<AdvancedSignatureUiState> = _uiState.asStateFlow()

    fun onMecanismoChange(mecanismo: String) {
        _uiState.value = _uiState.value.copy(
            mecanismo = mecanismo,
            verificacionExitosa = false,
            errorMessage = null
        )
    }

    fun onVerificarClick() {
        _uiState.value = _uiState.value.copy(isVerificando = true, errorMessage = null)

        viewModelScope.launch {
            delay(2000)
            _uiState.value = _uiState.value.copy(isVerificando = false, verificacionExitosa = true)
        }
    }

    fun validarVerificacion(): Boolean {
        if (!_uiState.value.verificacionExitosa) {
            _uiState.value = _uiState.value.copy(errorMessage = "Primero verifica el mecanismo de firma")
            return false
        }
        return true
    }
}