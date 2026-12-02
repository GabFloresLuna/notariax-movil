package cl.duoc.myapplication.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import cl.duoc.myapplication.ui.theme.Dimens

// Pincel con un brillo dorado que se desplaza de izquierda a derecha
@Composable
private fun rememberBrilloBrush(): Brush {
    val base = MaterialTheme.colorScheme.surfaceContainerHighest
    val brillo = lerp(base, MaterialTheme.colorScheme.primary, 0.25f)
    val transicion = rememberInfiniteTransition(label = "brillo")
    val desplazamiento by transicion.animateFloat(
        initialValue = -400f,
        targetValue = 1400f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 1300, easing = LinearEasing), RepeatMode.Restart),
        label = "desplazamiento"
    )
    return Brush.linearGradient(
        colors = listOf(base, brillo, base),
        start = Offset(desplazamiento, 0f),
        end = Offset(desplazamiento + 400f, 0f)
    )
}

/** Rectángulo con brillo animado: bloque básico para armar esqueletos de carga. */
@Composable
fun SkeletonBox(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .background(rememberBrilloBrush())
    )
}

/** Esqueleto con la forma de la tarjeta de un trámite; se muestra mientras carga la lista. */
@Composable
fun LoadingSkeleton(
    modifier: Modifier = Modifier,
    tarjetas: Int = 3
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimens.EspacioM)
    ) {
        repeat(tarjetas) {
            NxCard {
                Column(
                    modifier = Modifier.padding(Dimens.EspacioM),
                    verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS)
                ) {
                    SkeletonBox(Modifier.fillMaxWidth(0.6f).height(20.dp))
                    SkeletonBox(Modifier.fillMaxWidth(0.4f).height(14.dp))
                    SkeletonBox(Modifier.fillMaxWidth(0.8f).height(14.dp))
                    SkeletonBox(Modifier.fillMaxWidth(0.5f).height(12.dp))
                }
            }
        }
    }
}
