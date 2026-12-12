package cl.duoc.myapplication.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier

// Transición compartida tarjeta → detalle (F1-T5 / F2-T5). La navegación entrega los dos
// "alcances" de la animación por CompositionLocal, para no pasarlos por cada pantalla.

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalAlcanceCompartido = compositionLocalOf<SharedTransitionScope?> { null }

val LocalAlcanceDeDestino = compositionLocalOf<AnimatedVisibilityScope?> { null }

/** Envuelve el contenido de un destino de navegación para que sus elementos compartidos se animen. */
@Composable
fun AnimatedVisibilityScope.DestinoAnimado(contenido: @Composable () -> Unit) {
    CompositionLocalProvider(LocalAlcanceDeDestino provides this, content = contenido)
}

/**
 * Une este elemento con el de la otra pantalla que tenga la misma [clave] (ej: "tramite-7"):
 * al navegar, la tarjeta "crece" hasta la cabecera del detalle. Sin alcances (vista previa)
 * o con "Quitar animaciones" activado, no hace nada.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.elementoCompartido(clave: String): Modifier {
    val compartido = LocalAlcanceCompartido.current ?: return this
    val destino = LocalAlcanceDeDestino.current ?: return this
    if (animacionesReducidas()) return this
    return with(compartido) {
        this@elementoCompartido.sharedBounds(
            sharedContentState = rememberSharedContentState(key = clave),
            animatedVisibilityScope = destino
        )
    }
}
