package cl.duoc.myapplication.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.myapplication.data.preferences.PreferenciasApp
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

sealed interface OnboardingEvento {
    /** El usuario terminó o saltó el onboarding: hay que ir al menú. */
    data object Terminado : OnboardingEvento
}

class OnboardingViewModel(
    private val preferencias: PreferenciasApp
) : ViewModel() {

    private val _eventos = Channel<OnboardingEvento>(Channel.BUFFERED)
    val eventos = _eventos.receiveAsFlow()

    // Se usa tanto al llegar a "Comenzar" como al tocar "Saltar": en ambos casos no se vuelve a mostrar
    fun onTerminar() {
        viewModelScope.launch {
            preferencias.marcarOnboardingVisto()
            _eventos.send(OnboardingEvento.Terminado)
        }
    }
}
