package cl.duoc.myapplication.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.myapplication.data.preferences.PreferenciasApp
import cl.duoc.myapplication.data.repository.AuthRepository
import cl.duoc.myapplication.data.repository.SesionExpiradaException
import cl.duoc.myapplication.model.PerfilUsuario
import cl.duoc.myapplication.model.PreferenciaTema
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PerfilUiState(
    val cargando: Boolean = true,
    val perfil: PerfilUsuario? = null,
    /** No hay sesión: se invita a iniciar sesión (ayuda y preferencias siguen disponibles). */
    val sinSesion: Boolean = false,
    val error: String? = null,
    val tema: PreferenciaTema = PreferenciaTema.OSCURO,
    val notificaciones: Boolean = true,
    val desbloqueoBiometrico: Boolean = false,
    val cerrandoSesion: Boolean = false
)

sealed interface PerfilEvento {
    data object SesionCerrada : PerfilEvento
}

/** Perfil (F3-T7): datos del usuario, preferencias de la app y cierre de sesión. */
class PerfilViewModel(
    private val authRepository: AuthRepository,
    private val preferencias: PreferenciasApp
) : ViewModel() {

    private val _uiState = MutableStateFlow(PerfilUiState())
    val uiState: StateFlow<PerfilUiState> = _uiState.asStateFlow()

    private val _eventos = Channel<PerfilEvento>(Channel.BUFFERED)
    val eventos = _eventos.receiveAsFlow()

    init {
        viewModelScope.launch {
            combine(preferencias.tema, preferencias.notificaciones, preferencias.desbloqueoBiometrico) { tema, avisos, biometria ->
                Triple(tema, avisos, biometria)
            }.collect { (tema, avisos, biometria) ->
                _uiState.update { it.copy(tema = tema, notificaciones = avisos, desbloqueoBiometrico = biometria) }
            }
        }
        cargarPerfil()
    }

    fun cargarPerfil() {
        _uiState.update { it.copy(cargando = true, error = null) }
        viewModelScope.launch {
            val resultado = authRepository.getPerfil()
            val error = resultado.exceptionOrNull()
            _uiState.update {
                it.copy(
                    cargando = false,
                    perfil = resultado.getOrNull() ?: it.perfil,
                    sinSesion = error is SesionExpiradaException,
                    error = error?.takeIf { e -> e !is SesionExpiradaException }?.message
                )
            }
        }
    }

    fun onTema(tema: PreferenciaTema) {
        viewModelScope.launch { preferencias.cambiarTema(tema) }
    }

    fun onNotificaciones(activas: Boolean) {
        viewModelScope.launch { preferencias.cambiarNotificaciones(activas) }
    }

    fun onDesbloqueoBiometrico(activo: Boolean) {
        viewModelScope.launch { preferencias.cambiarDesbloqueoBiometrico(activo) }
    }

    fun onCerrarSesion() {
        if (_uiState.value.cerrandoSesion) return
        _uiState.update { it.copy(cerrandoSesion = true) }
        viewModelScope.launch {
            authRepository.logout()
            _uiState.update { PerfilUiState(tema = it.tema, notificaciones = it.notificaciones, desbloqueoBiometrico = it.desbloqueoBiometrico, cargando = false, sinSesion = true) }
            _eventos.send(PerfilEvento.SesionCerrada)
        }
    }
}
