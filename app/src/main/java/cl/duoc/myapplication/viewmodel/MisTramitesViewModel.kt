package cl.duoc.myapplication.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.myapplication.data.repository.ProcedureRepository
import cl.duoc.myapplication.domain.FiltroTramites
import cl.duoc.myapplication.domain.GrupoTramites
import cl.duoc.myapplication.domain.OrdenFecha
import cl.duoc.myapplication.domain.TipoCliente
import cl.duoc.myapplication.model.HistoryUiState
import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.TipoFirma
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Estado de "Mis trámites": la lista completa, los filtros y lo que queda visible con ellos. */
data class MisTramitesUiState(
    val todos: List<Procedure> = emptyList(),
    val filtro: FiltroTramites = FiltroTramites(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val aviso: String? = null,
    val isRefreshing: Boolean = false
) {
    /** Trámites de la pestaña actual con los filtros aplicados. */
    val visibles: List<Procedure> = filtro.aplicar(todos)

    /** Cantidad por pestaña (con los filtros aplicados), para mostrar en cada una. */
    val conteos: Map<GrupoTramites, Int> = filtro.contarPorGrupo(todos)
}

/**
 * "Mis trámites" (F3-T2): reúne en una sola pantalla lo que antes eran "Estado de trámites"
 * e "Historial", con pestañas, búsqueda, filtros combinables y orden por fecha.
 */
class MisTramitesViewModel(
    private val repository: ProcedureRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(MisTramitesUiState())
    val uiState: StateFlow<MisTramitesUiState> = _uiState.asStateFlow()

    init {
        cargar()
    }

    fun cargar() {
        viewModelScope.launch {
            cargarConCache(repository, incluir = { true }, actualizar = ::aplicarLista)
        }
    }

    // Deslizar hacia abajo para actualizar
    fun refrescar() {
        val actual = _uiState.value
        if (actual.isRefreshing) return
        viewModelScope.launch {
            refrescarLista(
                repository,
                incluir = { true },
                actual = HistoryUiState(procedures = actual.todos, aviso = actual.aviso),
                actualizar = ::aplicarLista
            )
        }
    }

    fun seleccionarGrupo(grupo: GrupoTramites) = cambiarFiltro { it.copy(grupo = grupo) }

    fun buscar(texto: String) = cambiarFiltro { it.copy(texto = texto) }

    fun alternarTipoFirma(tipo: TipoFirma) = cambiarFiltro { it.copy(tiposFirma = it.tiposFirma alternar tipo) }

    fun alternarTipoCliente(tipo: TipoCliente) = cambiarFiltro { it.copy(tiposCliente = it.tiposCliente alternar tipo) }

    fun cambiarOrden() = cambiarFiltro {
        it.copy(orden = if (it.orden == OrdenFecha.RECIENTES) OrdenFecha.ANTIGUOS else OrdenFecha.RECIENTES)
    }

    /** Quita búsqueda y filtros, pero mantiene la pestaña y el orden. */
    fun limpiarFiltros() = cambiarFiltro { FiltroTramites(grupo = it.grupo, orden = it.orden) }

    private fun cambiarFiltro(cambio: (FiltroTramites) -> FiltroTramites) {
        _uiState.update { it.copy(filtro = cambio(it.filtro)) }
    }

    // Pasa el resultado de la carga (formato compartido con el inicio) conservando los filtros
    private fun aplicarLista(lista: HistoryUiState) {
        _uiState.update {
            it.copy(
                todos = lista.procedures,
                isLoading = lista.isLoading,
                errorMessage = lista.errorMessage,
                aviso = lista.aviso,
                isRefreshing = lista.isRefreshing
            )
        }
    }

    private infix fun <T> Set<T>.alternar(valor: T): Set<T> = if (valor in this) this - valor else this + valor
}
