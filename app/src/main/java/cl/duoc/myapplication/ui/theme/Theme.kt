package cl.duoc.myapplication.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

// Esquema oscuro "noir & gold": es la experiencia principal de la marca
internal val EsquemaOscuro = darkColorScheme(
    primary = NxDorado,
    onPrimary = NxNegro,
    primaryContainer = NxDoradoProfundo,
    onPrimaryContainer = NxDoradoClaro,
    secondary = NxDoradoClaro,
    onSecondary = NxNegro,
    secondaryContainer = Color(0xFF2A2418),
    onSecondaryContainer = NxDoradoClaro,
    tertiary = NxAzulSobreOscuro,
    onTertiary = NxNegro,
    tertiaryContainer = Color(0xFF12264D),
    onTertiaryContainer = Color(0xFFA9C6FF),
    background = NxNegro,
    onBackground = NxCrema,
    surface = NxCarbon,
    onSurface = NxCrema,
    surfaceVariant = NxCarbonElevado,
    onSurfaceVariant = NxGrisTexto,
    surfaceTint = NxDorado,
    surfaceContainerLowest = NxNegro,
    surfaceContainerLow = NxCarbon,
    surfaceContainer = NxCarbonElevado,
    surfaceContainerHigh = NxCarbonElevado,
    surfaceContainerHighest = NxCarbonAlto,
    outline = NxContornoOscuro,
    outlineVariant = NxBordeOscuro,
    error = NxErrorOscuro,
    onError = NxSobreErrorOscuro,
    errorContainer = NxErrorContenedorOscuro,
    onErrorContainer = NxErrorTextoOscuro
)

// Esquema claro: crema, bronce dorado y negro
internal val EsquemaClaro = lightColorScheme(
    primary = NxBronce,
    onPrimary = NxMarfil,
    primaryContainer = NxDoradoClaro,
    onPrimaryContainer = NxBronceTexto,
    secondary = NxBronceOscuro,
    onSecondary = NxMarfil,
    secondaryContainer = NxBronceSuave,
    onSecondaryContainer = NxBronceTexto,
    tertiary = NxAzul,
    onTertiary = NxMarfil,
    tertiaryContainer = NxAzulContenedor,
    onTertiaryContainer = NxAzulTexto,
    background = NxCrema,
    onBackground = NxNegro,
    surface = NxCremaSuperficie,
    onSurface = NxNegro,
    surfaceVariant = NxMarfil,
    onSurfaceVariant = NxGrisTextoClaro,
    surfaceTint = NxBronce,
    surfaceContainerLowest = NxMarfil,
    surfaceContainerLow = NxCremaSuperficie,
    surfaceContainer = NxMarfil,
    surfaceContainerHigh = NxMarfil,
    surfaceContainerHighest = NxBronceSuave,
    outline = NxContornoClaro,
    outlineVariant = NxBordeClaro,
    error = NxErrorClaro,
    onError = NxMarfil,
    errorContainer = NxErrorContenedorClaro,
    onErrorContainer = NxErrorTextoClaro
)

/**
 * Tema de la app. Usa siempre los colores de la marca (sin colores dinámicos del sistema)
 * y parte en modo oscuro, que es la experiencia principal.
 */
@Composable
fun NotariaxmovilTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val esquema = if (darkTheme) EsquemaOscuro else EsquemaClaro
    val estados = if (darkTheme) ColoresDeEstadoOscuro else ColoresDeEstadoClaro

    // Íconos de la barra de estado legibles sobre el fondo del tema
    val vista = LocalView.current
    if (!vista.isInEditMode) {
        SideEffect {
            val ventana = (vista.context as Activity).window
            WindowCompat.getInsetsController(ventana, vista).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalColoresDeEstado provides estados) {
        MaterialTheme(
            colorScheme = esquema,
            typography = Typography,
            shapes = Formas,
            content = content
        )
    }
}
