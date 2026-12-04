package cl.duoc.myapplication.viewmodel

import cl.duoc.myapplication.data.repository.mensajeParaUsuario
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.myapplication.data.repository.ProcedureRepository
import cl.duoc.myapplication.domain.BandejaNotario
import cl.duoc.myapplication.domain.FiltroBandeja
import cl.duoc.myapplication.domain.ResumenBandeja
import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.TipoFirma
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BandejaNotarioUiState(
    val cargando: Boolean = true,
    val error: String? = null,
    val tramites: List<Procedure> = emptyList(),
    val filtro: FiltroBandeja = FiltroBandeja.TODOS,
    val firma: TipoFirma? = null,
    val ahora: Long = 0L
) {
    val visibles: List<Procedure> get() = BandejaNotario.filtrar(tramites, filtro, firma)
    val resumen: ResumenBandeja get() = BandejaNotario.resumen(tramites, ahora)
    val hayFiltros: Boolean get() = filtro != FiltroBandeja.TODOS || firma != null
}

/** Bandeja del notario (F5-T2): trámites que esperan revisión, con filtros y contadores. */
class BandejaNotarioViewModel(
    private val repository: ProcedureRepository,
    private val ahora: () -> Long = System::currentTimeMillis
) : ViewModel() {

    private val _uiState = MutableStateFlow(BandejaNotarioUiState())
    val uiState: StateFlow<BandejaNotarioUiState> = _uiState.asStateFlow()

    private var carga: Job? = null

    /** Se llama cada vez que se entra a la bandeja, así queda al día después de revisar un trámite. */
    fun cargar() {
        carga?.cancel()
        // Con datos a la vista se recarga sin esqueleto, para que la lista no parpadee
        _uiState.update { it.copy(cargando = it.tramites.isEmpty(), error = null) }
        carga = viewModelScope.launch {
            val resultado = repository.getBandejaNotario()
            _uiState.update {
                it.copy(
                    cargando = false,
                    tramites = resultado.getOrNull() ?: it.tramites,
                    error = resultado.exceptionOrNull()?.let { e -> mensajeParaUsuario(e, "No se pudo cargar la bandeja") },
                    ahora = ahora()
                )
            }
        }
    }

    fun onFiltro(filtro: FiltroBandeja) = _uiState.update { it.copy(filtro = filtro) }

    /** Tocar la firma ya elegida la quita (vuelve a todas). */
    fun onFirma(firma: TipoFirma) = _uiState.update { it.copy(firma = if (it.firma == firma) null else firma) }

    fun onLimpiarFiltros() = _uiState.update { it.copy(filtro = FiltroBandeja.TODOS, firma = null) }
}
