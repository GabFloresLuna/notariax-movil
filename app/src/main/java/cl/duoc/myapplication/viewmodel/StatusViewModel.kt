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

class StatusViewModel(
    private val repository: ProcedureRepository
) : ViewModel() {

    // El estado de la pantalla
    var uiState by mutableStateOf(HistoryUiState())
        private set

    // Tramites en curso
    private val estadosEnCurso = listOf(ProcedureStatus.PENDIENTE, ProcedureStatus.EN_REVISION)

    // Se carga automáticamente al entrar a la pantalla
    init {
        loadProcedures()
    }

    fun loadProcedures() {
        viewModelScope.launch {
            cargarConCache(repository, incluir = { it.estado in estadosEnCurso }) { uiState = it }
        }
    }
}
