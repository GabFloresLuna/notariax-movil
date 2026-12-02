package cl.duoc.myapplication.ui.components

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cl.duoc.myapplication.ui.theme.Dimens

/**
 * true si la persona desactivó las animaciones en Ajustes > Accesibilidad
 * ("Quitar animaciones"), que deja la escala de animación del sistema en 0.
 */
@Composable
fun animacionesReducidas(): Boolean {
    val contexto = LocalContext.current
    return remember(contexto) {
        Settings.Global.getFloat(contexto.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

/**
 * Check dorado que se dibuja solo: primero el círculo y después el visto bueno.
 * Se usa al firmar o enviar un trámite. Sin animaciones del sistema, aparece completo.
 */
@Composable
fun NxCheckAnimado(
    modifier: Modifier = Modifier,
    tamano: Dp = 72.dp,
    descripcion: String = "Listo"
) {
    // En la vista previa del IDE se muestra terminado
    val estatico = animacionesReducidas() || LocalInspectionMode.current
    val progreso = remember { Animatable(if (estatico) 1f else 0f) }
    LaunchedEffect(Unit) {
        progreso.animateTo(1f, animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing))
    }
    val color = MaterialTheme.colorScheme.primary

    Canvas(
        modifier = modifier
            .size(tamano)
            .semantics { contentDescription = descripcion }
    ) {
        val grosor = size.minDimension * 0.08f
        val trazo = Stroke(width = grosor, cap = StrokeCap.Round)

        // 0 → 0,5: el círculo; 0,5 → 1: el visto bueno
        val circulo = (progreso.value * 2f).coerceIn(0f, 1f)
        drawArc(
            color = color,
            startAngle = -90f,
            sweepAngle = 360f * circulo,
            useCenter = false,
            topLeft = Offset(grosor / 2, grosor / 2),
            size = Size(size.width - grosor, size.height - grosor),
            style = trazo
        )

        val visto = ((progreso.value - 0.5f) * 2f).coerceIn(0f, 1f)
        if (visto > 0f) {
            val completo = Path().apply {
                moveTo(size.width * 0.28f, size.height * 0.52f)
                lineTo(size.width * 0.44f, size.height * 0.68f)
                lineTo(size.width * 0.73f, size.height * 0.36f)
            }
            val medidor = PathMeasure().apply { setPath(completo, false) }
            val parcial = Path()
            medidor.getSegment(0f, medidor.length * visto, parcial, true)
            drawPath(parcial, color = color, style = trazo)
        }
    }
}

/**
 * Diálogo de éxito con el check animado y una vibración suave de confirmación.
 */
@Composable
fun NxDialogoExito(
    titulo: String,
    mensaje: String,
    onAceptar: () -> Unit,
    textoBoton: String = "Aceptar"
) {
    val vibracion = LocalHapticFeedback.current
    LaunchedEffect(Unit) {
        vibracion.performHapticFeedback(HapticFeedbackType.Confirm)
    }
    AlertDialog(
        onDismissRequest = {},
        icon = { NxCheckAnimado(descripcion = "Operación exitosa") },
        title = { Text(text = titulo) },
        text = { Text(text = mensaje) },
        confirmButton = { NxPrimaryButton(text = textoBoton, onClick = onAceptar) }
    )
}

/**
 * Barra de progreso de una verificación simulada: avanza en [duracionMs] y va
 * mostrando el paso en curso (ej: "Conectando con el e-token…").
 */
@Composable
fun NxProgresoVerificacion(
    pasos: List<String>,
    modifier: Modifier = Modifier,
    duracionMs: Int = 2000
) {
    val enVistaPrevia = LocalInspectionMode.current
    var objetivo by remember { mutableFloatStateOf(if (enVistaPrevia) 0.5f else 0f) }
    LaunchedEffect(Unit) { if (!enVistaPrevia) objetivo = 1f }
    val progreso by animateFloatAsState(
        targetValue = objetivo,
        animationSpec = tween(durationMillis = duracionMs, easing = LinearEasing),
        label = "progresoVerificacion"
    )
    val indicePaso = (progreso * pasos.size).toInt().coerceIn(0, pasos.lastIndex)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS)
    ) {
        LinearProgressIndicator(
            progress = { progreso },
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = pasos.getOrElse(indicePaso) { "" },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
