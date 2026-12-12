package cl.duoc.myapplication.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Fondo y texto de un chip o aviso. */
@Immutable
data class ParDeColor(val contenedor: Color, val contenido: Color)

/** Colores semánticos para mostrar el estado de un trámite (Material 3 no los trae). */
@Immutable
data class ColoresDeEstado(
    val pendiente: ParDeColor,
    val enProceso: ParDeColor,
    val exito: ParDeColor,
    val peligro: ParDeColor,
    val neutro: ParDeColor,
    val atencion: ParDeColor, // requiere acción del usuario (ej: trámite observado)
    val dorado: ParDeColor    // trámite finalizado con código de verificación
)

internal val ColoresDeEstadoOscuro = ColoresDeEstado(
    pendiente = ParDeColor(Color(0xFF3A2C10), Color(0xFFFFD98A)),
    enProceso = ParDeColor(Color(0xFF12264D), Color(0xFFA9C6FF)),
    exito = ParDeColor(Color(0xFF12331C), Color(0xFFA5E0B1)),
    peligro = ParDeColor(Color(0xFF4A1714), Color(0xFFFFB4AB)),
    neutro = ParDeColor(Color(0xFF2A2A2A), Color(0xFFD0D0D0)),
    atencion = ParDeColor(Color(0xFF4A2A0A), Color(0xFFFFB77A)),
    dorado = ParDeColor(NxDoradoProfundo, NxDoradoClaro)
)

internal val ColoresDeEstadoClaro = ColoresDeEstado(
    pendiente = ParDeColor(Color(0xFFF8E7C2), Color(0xFF6B4A00)),
    enProceso = ParDeColor(NxAzulContenedor, NxAzulTexto),
    exito = ParDeColor(Color(0xFFD5EFDA), Color(0xFF0F4D22)),
    peligro = ParDeColor(NxErrorContenedorClaro, NxErrorTextoClaro),
    neutro = ParDeColor(Color(0xFFE6E1D6), Color(0xFF3A3A3A)),
    atencion = ParDeColor(Color(0xFFFFE0C2), Color(0xFF7A3500)),
    dorado = ParDeColor(NxDoradoClaro, NxBronceTexto)
)

internal val LocalColoresDeEstado = staticCompositionLocalOf { ColoresDeEstadoOscuro }

/** Acceso a los colores propios de NotariaX que no existen en MaterialTheme. */
object NxTheme {
    val estados: ColoresDeEstado
        @Composable get() = LocalColoresDeEstado.current
}
