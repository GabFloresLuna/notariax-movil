package cl.duoc.myapplication.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Marca: títulos en serif (Playfair Display) y cuerpo en sans (Montserrat).
// Mientras no estén los archivos .ttf en res/font se usan las fuentes del sistema; para activar
// las de marca basta con cambiar estas dos líneas por FontFamily(Font(R.font.playfair_display)) y similar.
val FuenteTitulos: FontFamily = FontFamily.Serif
val FuenteCuerpo: FontFamily = FontFamily.SansSerif

private fun titulo(size: Int, line: Int, weight: FontWeight = FontWeight.SemiBold) = TextStyle(
    fontFamily = FuenteTitulos, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp
)

private fun cuerpo(size: Int, line: Int, weight: FontWeight = FontWeight.Normal, spacing: Double = 0.25) = TextStyle(
    fontFamily = FuenteCuerpo, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp,
    letterSpacing = spacing.sp
)

val Typography = Typography(
    displayLarge = titulo(48, 56),
    displayMedium = titulo(40, 48),
    displaySmall = titulo(34, 42),
    headlineLarge = titulo(30, 38),
    headlineMedium = titulo(26, 34),
    headlineSmall = titulo(22, 30),
    titleLarge = titulo(20, 28),
    titleMedium = cuerpo(16, 24, FontWeight.SemiBold, 0.15),
    titleSmall = cuerpo(14, 20, FontWeight.SemiBold, 0.1),
    bodyLarge = cuerpo(16, 24, spacing = 0.3),
    bodyMedium = cuerpo(14, 20),
    bodySmall = cuerpo(12, 16, spacing = 0.4),
    labelLarge = cuerpo(14, 20, FontWeight.SemiBold, 0.5),
    labelMedium = cuerpo(12, 16, FontWeight.Medium, 0.5),
    labelSmall = cuerpo(11, 16, FontWeight.Medium, 0.5)
)
