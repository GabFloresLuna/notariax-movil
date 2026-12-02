package cl.duoc.myapplication.ui.theme

import androidx.compose.ui.graphics.Color

// Paleta de marca NotariaX ("noir & gold"). Los colores solo se definen aquí:
// las pantallas los usan siempre a través de MaterialTheme.colorScheme o NxTheme.estados.

// --- Base oscura ---
val NxNegro = Color(0xFF0A0A0A)          // fondo principal
val NxCarbon = Color(0xFF111111)         // superficies
val NxCarbonElevado = Color(0xFF1A1A1A)  // tarjetas
val NxCarbonAlto = Color(0xFF222222)     // elementos sobre tarjetas
val NxBordeOscuro = Color(0xFF29231A)    // borde dorado al 15 % sobre el negro
val NxContornoOscuro = Color(0xFF7C6A45) // contorno de campos (3:1 sobre el fondo)

// --- Dorados ---
val NxDorado = Color(0xFFD8B274)
val NxDoradoClaro = Color(0xFFE8D5A3)
val NxDoradoProfundo = Color(0xFF3D3220) // contenedor dorado sobre fondo oscuro
val NxBronce = Color(0xFF7A5C1E)         // dorado con contraste suficiente sobre fondo claro
val NxBronceOscuro = Color(0xFF4A3F2A)
val NxBronceSuave = Color(0xFFEFE6D2)
val NxBronceTexto = Color(0xFF2E2208)

// --- Base clara ---
val NxCrema = Color(0xFFF4F0E8)
val NxMarfil = Color(0xFFFFFFFF)         // tarjetas en modo claro
val NxCremaSuperficie = Color(0xFFFBF8F2)
val NxBordeClaro = Color(0xFFD8CDB5)
val NxContornoClaro = Color(0xFF8C7A55)
val NxGrisTexto = Color(0xFFA6A6A6)      // texto secundario sobre oscuro
val NxGrisTextoClaro = Color(0xFF5A5A5A) // texto secundario sobre claro

// --- Azul de acento (enlaces e información, uso mínimo) ---
val NxAzul = Color(0xFF2563EB)
val NxAzulSobreOscuro = Color(0xFF6B9BFF)
val NxAzulContenedor = Color(0xFFDCE6FD)
val NxAzulTexto = Color(0xFF0B2A6B)

// --- Error ---
val NxErrorClaro = Color(0xFFB3261E)
val NxErrorContenedorClaro = Color(0xFFF9DEDC)
val NxErrorTextoClaro = Color(0xFF8C1D18)
val NxErrorOscuro = Color(0xFFFF8A80)
val NxErrorContenedorOscuro = Color(0xFF5A1A17)
val NxErrorTextoOscuro = Color(0xFFFFDAD6)
val NxSobreErrorOscuro = Color(0xFF1A0000)
