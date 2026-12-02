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

class OldStatusViewModel(
    private val repository: ProcedureRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(HistoryUiState())
    val uiState: StateFlow<HistoryUiState> = _uiState.asStateFlow()

    private val estadosFinalizados = listOf(ProcedureStatus.APROBADO, ProcedureStatus.RECHAZADO)

    init {
        loadHistory()
    }

    fun loadHistory() {
        viewModelScope.launch {
            cargarConCache(repository, incluir = { it.estado in estadosFinalizados }) { _uiState.value = it }
        }
    }

    // Deslizar hacia abajo para actualizar
    fun refrescar() {
        if (_uiState.value.isRefreshing) return
        viewModelScope.launch {
            refrescarLista(repository, incluir = { it.estado in estadosFinalizados }, actual = _uiState.value) {
                _uiState.value = it
            }
        }
    }
}
