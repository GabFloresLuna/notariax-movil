package cl.duoc.myapplication.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.myapplication.data.borrador.BorradorLocal
import cl.duoc.myapplication.data.repository.AuthRepository
import cl.duoc.myapplication.data.repository.ProcedureRepository
import cl.duoc.myapplication.data.session.SessionManager
import cl.duoc.myapplication.domain.ResumenInicio
import cl.duoc.myapplication.model.MainMenuUiState
import cl.duoc.myapplication.model.Rol
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Inicio (dashboard) del cliente: saludo, trámites que requieren atención, contadores por
 * grupo y últimos trámites. Carga primero lo guardado en el teléfono y después lo del servidor.
 */
class MainViewModel(
    private val authRepository: AuthRepository,
    private val procedureRepository: ProcedureRepository,
    private val sessionManager: SessionManager,
    private val borradorLocal: BorradorLocal
) : ViewModel() {

    private val _uiState = MutableStateFlow(MainMenuUiState())
    val uiState: StateFlow<MainMenuUiState> = _uiState.asStateFlow()

    private var carga: Job? = null

    /** Se llama cada vez que se entra al inicio, así los contadores quedan al día. */
    fun cargarSesion() {
        carga?.cancel()
        carga = viewModelScope.launch {
            val correo = authRepository.getUsuarioLogueado()
            if (correo == null) {
                _uiState.value = MainMenuUiState(sinSesion = true)
                return@launch
            }
            val rol = sessionManager.rolActual()
            _uiState.update {
                it.copy(
                    estaLogueado = true,
                    correoUsuario = correo,
                    nombreUsuario = nombreParaSaludo(correo),
                    rol = rol,
                    // F3-T5: trámite sin terminar en este teléfono ("Continuar")
                    borradorPendiente = borradorLocal.leer().takeIf { rol == Rol.CLIENTE }
                )
            }
            // F5-T1: el resumen de "mis trámites" es solo del cliente
            if (rol != Rol.CLIENTE) return@launch
            cargarConCache(procedureRepository, incluir = { true }) { lista ->
                _uiState.update {
                    it.copy(
                        isLoading = lista.isLoading,
                        resumen = ResumenInicio.desde(lista.procedures),
                        errorMessage = lista.errorMessage,
                        aviso = lista.aviso
                    )
                }
            }
        }
    }

    fun onLogoutClick() {
        carga?.cancel()
        viewModelScope.launch {
            authRepository.logout()
            _uiState.value = MainMenuUiState(sinSesion = true)
        }
    }

    // El servidor real todavía no entrega el nombre (F5-T1): en ese caso se usa el inicio del correo
    private suspend fun nombreParaSaludo(correo: String): String {
        val nombre = sessionManager.nombreActual()
        return if (nombre == NOMBRE_GENERICO) correo.substringBefore('@') else nombre
    }

    private companion object {
        const val NOMBRE_GENERICO = "Cliente"
    }
}
