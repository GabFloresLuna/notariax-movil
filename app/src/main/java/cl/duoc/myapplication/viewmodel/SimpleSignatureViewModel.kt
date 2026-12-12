package cl.duoc.myapplication.viewmodel

import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.ViewModel
import cl.duoc.myapplication.domain.ColorTinta
import cl.duoc.myapplication.domain.FirmaDibujada
import cl.duoc.myapplication.domain.FirmaManuscrita
import cl.duoc.myapplication.domain.GrosorTrazo
import cl.duoc.myapplication.model.SimpleSignatureUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Firma simple (F4-T1): dibujo con el dedo, grosor y tinta, deshacer, limpiar y validación. */
class SimpleSignatureViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(SimpleSignatureUiState())
    val uiState: StateFlow<SimpleSignatureUiState> = _uiState.asStateFlow()

    /** El recuadro avisa su tamaño al dibujarse (cambia si gira la pantalla o el tamaño de letra). */
    fun onTamanoLienzo(ancho: Float, alto: Float) = _uiState.update { estado ->
        val conTamano = estado.copy(ancho = ancho, alto = alto)
        estado.firmaPorCargar?.let { conTamano.conFirma(it) } ?: conTamano
    }

    /**
     * F9-T1: pone en el recuadro la firma guardada en el perfil (reemplaza lo dibujado), con su
     * grosor y su tinta. Si el recuadro aún no tiene tamaño, se carga apenas lo tenga.
     */
    fun onCargarFirma(firma: FirmaDibujada) = _uiState.update { estado ->
        if (estado.ancho <= 0f || estado.alto <= 0f) estado.copy(firmaPorCargar = firma) else estado.conFirma(firma)
    }

    private fun SimpleSignatureUiState.conFirma(firma: FirmaDibujada) = copy(
        trazos = FirmaManuscrita.aPixeles(firma, ancho, alto).map { trazo -> trazo.map { (x, y) -> Offset(x, y) } },
        grosor = firma.grosor,
        tinta = firma.tinta,
        errorMessage = null,
        firmaPorCargar = null
    )

    fun onTrazoIniciado(punto: Offset) = _uiState.update {
        it.copy(trazos = it.trazos + listOf(listOf(punto)), errorMessage = null)
    }

    fun onTrazoContinuado(punto: Offset) = _uiState.update {
        if (it.trazos.isEmpty()) it else it.copy(trazos = it.trazos.dropLast(1) + listOf(it.trazos.last() + punto))
    }

    /** Quita solo el último trazo. */
    fun onDeshacer() = _uiState.update { it.copy(trazos = it.trazos.dropLast(1), errorMessage = null) }

    fun onLimpiarClick() = _uiState.update { it.copy(trazos = emptyList(), errorMessage = null) }

    fun onGrosor(grosor: GrosorTrazo) = _uiState.update { it.copy(grosor = grosor) }

    fun onTinta(tinta: ColorTinta) = _uiState.update { it.copy(tinta = tinta) }

    /** La firma lista para usar, o null (y el mensaje de error en el estado) si está vacía o es muy corta. */
    fun firmaValida(): FirmaDibujada? {
        val estado = _uiState.value
        val firma = FirmaManuscrita.desdePixeles(
            trazos = estado.trazos.map { trazo -> trazo.map { it.x to it.y } },
            ancho = estado.ancho,
            alto = estado.alto,
            grosor = estado.grosor,
            tinta = estado.tinta
        )
        val error = FirmaManuscrita.validar(firma)
        _uiState.update { it.copy(errorMessage = error) }
        return firma.takeIf { error == null }
    }
}
