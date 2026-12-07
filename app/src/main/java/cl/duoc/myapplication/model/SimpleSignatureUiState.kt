package cl.duoc.myapplication.model

import androidx.compose.ui.geometry.Offset
import cl.duoc.myapplication.domain.ColorTinta
import cl.duoc.myapplication.domain.FirmaDibujada
import cl.duoc.myapplication.domain.GrosorTrazo

/**
 * Estado de la pantalla de firma simple (firma manuscrita digital, F4-T1).
 *
 * @param trazos Cada trazo es la lista de puntos (en píxeles del recuadro) que se dibujó sin levantar el dedo.
 * @param ancho Ancho del recuadro en píxeles (para pasar la firma a coordenadas relativas).
 * @param alto Alto del recuadro en píxeles.
 * @param errorMessage Por qué no se puede usar la firma (vacía o demasiado corta).
 */
data class SimpleSignatureUiState(
    val trazos: List<List<Offset>> = emptyList(),
    val grosor: GrosorTrazo = GrosorTrazo.MEDIO,
    val tinta: ColorTinta = ColorTinta.AZUL,
    val ancho: Float = 0f,
    val alto: Float = 0f,
    val errorMessage: String? = null,
    // F9-T1: firma guardada que se pidió cargar antes de que el recuadro supiera su tamaño
    val firmaPorCargar: FirmaDibujada? = null
) {
    val hayTrazos: Boolean get() = trazos.isNotEmpty()
}
