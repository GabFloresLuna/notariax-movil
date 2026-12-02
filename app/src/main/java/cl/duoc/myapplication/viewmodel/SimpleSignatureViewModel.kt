package cl.duoc.myapplication.viewmodel

import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.ViewModel
import cl.duoc.myapplication.model.SimpleSignatureUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SimpleSignatureViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(SimpleSignatureUiState())
    val uiState: StateFlow<SimpleSignatureUiState> = _uiState.asStateFlow()

    fun onTrazoIniciado(punto: Offset) {
        _uiState.value = _uiState.value.copy(
            trazos = _uiState.value.trazos + listOf(listOf(punto)),
            errorMessage = null
        )
    }

    fun onTrazoContinuado(punto: Offset) {
        if (_uiState.value.trazos.isEmpty()) return

        val trazoActualizado = _uiState.value.trazos.last() + punto
        _uiState.value = _uiState.value.copy(trazos = _uiState.value.trazos.dropLast(1) + listOf(trazoActualizado))
    }

    fun onLimpiarClick() {
        _uiState.value = _uiState.value.copy(trazos = emptyList(), errorMessage = null)
    }

    fun validarFirma(): Boolean {
        if (_uiState.value.trazos.isEmpty()) {
            _uiState.value = _uiState.value.copy(errorMessage = "Dibuja tu firma para continuar")
            return false
        }
        return true
    }
}