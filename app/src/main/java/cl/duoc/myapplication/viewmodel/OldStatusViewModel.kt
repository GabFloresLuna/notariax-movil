package cl.duoc.myapplication.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.myapplication.data.repository.ProcedureRepository
import cl.duoc.myapplication.model.HistoryUiState
import cl.duoc.myapplication.model.ProcedureStatus
import kotlinx.coroutines.launch

class OldStatusViewModel(
    private val repository: ProcedureRepository
) : ViewModel() {

    var uiState by mutableStateOf(HistoryUiState())
        private set

    private val estadosFinalizados = listOf(ProcedureStatus.APROBADO, ProcedureStatus.RECHAZADO)

    init {
        loadHistory()
    }

    fun loadHistory() {
        viewModelScope.launch {
            cargarConCache(repository, incluir = { it.estado in estadosFinalizados }) { uiState = it }
        }
    }
}
