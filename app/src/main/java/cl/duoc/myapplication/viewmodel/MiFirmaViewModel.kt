package cl.duoc.myapplication.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.myapplication.data.firma.FirmaGuardadaRepository
import cl.duoc.myapplication.data.repository.mensajeParaUsuario
import cl.duoc.myapplication.domain.FirmaDibujada
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MiFirmaUiState(
    val cargando: Boolean = true,
    /** La firma guardada en el perfil, o null si aún no hay. */
    val guardada: FirmaDibujada? = null,
    val guardando: Boolean = false,
    /** Mensaje de una sola vez ("Firma guardada…"); la pantalla lo muestra y llama a [MiFirmaViewModel.onMensajeMostrado]. */
    val mensaje: String? = null,
    val error: String? = null
)

/**
 * F9-T1: firma guardada en el perfil. La usan la pantalla "Mi firma" (verla, cambiarla, borrarla)
 * y la pantalla de firma del trámite ("Usar mi firma guardada" y "Guardar esta firma en mi perfil").
 */
class MiFirmaViewModel(private val repositorio: FirmaGuardadaRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(MiFirmaUiState())
    val uiState: StateFlow<MiFirmaUiState> = _uiState.asStateFlow()

    init {
        recargar()
    }

    fun recargar() {
        viewModelScope.launch {
            val firma = runCatching { repositorio.obtener() }.getOrNull()
            _uiState.update { it.copy(cargando = false, guardada = firma) }
        }
    }

    /** Guarda [firma] (ya validada por quien la dibujó) y deja el mensaje para mostrar. */
    fun onGuardar(firma: FirmaDibujada, mensajeExito: String = "Firma guardada en tu perfil") {
        if (_uiState.value.guardando) return
        _uiState.update { it.copy(guardando = true, error = null) }
        viewModelScope.launch {
            val resultado = repositorio.guardar(firma)
            _uiState.update {
                if (resultado.isSuccess) {
                    it.copy(guardando = false, guardada = firma, mensaje = mensajeExito)
                } else {
                    it.copy(guardando = false, error = mensajeParaUsuario(resultado.exceptionOrNull(), "No se pudo guardar tu firma"))
                }
            }
        }
    }

    fun onBorrar() {
        viewModelScope.launch {
            val resultado = repositorio.borrar()
            _uiState.update {
                if (resultado.isSuccess) {
                    it.copy(guardada = null, mensaje = "Borraste la firma de tu perfil", error = null)
                } else {
                    it.copy(error = mensajeParaUsuario(resultado.exceptionOrNull(), "No se pudo borrar tu firma"))
                }
            }
        }
    }

    fun onMensajeMostrado() = _uiState.update { it.copy(mensaje = null) }
}
