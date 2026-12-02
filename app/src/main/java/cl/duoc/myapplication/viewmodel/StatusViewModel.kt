package cl.duoc.myapplication.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.myapplication.data.repository.ProcedureRepository
import cl.duoc.myapplication.model.HistoryUiState
import cl.duoc.myapplication.model.ProcedureStatus
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class StatusViewModel(
    private val repository: ProcedureRepository
) : ViewModel() {

    // El estado de la pantalla
    private val _uiState = MutableStateFlow(HistoryUiState())
    val uiState: StateFlow<HistoryUiState> = _uiState.asStateFlow()

    // Tramites en curso
    private val estadosEnCurso = listOf(ProcedureStatus.PENDIENTE, ProcedureStatus.EN_REVISION)

    // Se carga automáticamente al entrar a la pantalla
    init {
        loadProcedures()
    }

    fun loadProcedures() {
        viewModelScope.launch {
            cargarConCache(repository, incluir = { it.estado in estadosEnCurso }) { _uiState.value = it }
        }
    }

    // Deslizar hacia abajo para actualizar
    fun refrescar() {
        if (_uiState.value.isRefreshing) return
        viewModelScope.launch {
            refrescarLista(repository, incluir = { it.estado in estadosEnCurso }, actual = _uiState.value) {
                _uiState.value = it
            }
        }
    }
}
