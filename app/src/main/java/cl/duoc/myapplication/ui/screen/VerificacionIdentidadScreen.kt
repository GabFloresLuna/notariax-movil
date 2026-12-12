package cl.duoc.myapplication.ui.screen

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.myapplication.domain.VerificacionIdentidad
import cl.duoc.myapplication.ui.components.AppHeader
import cl.duoc.myapplication.ui.components.NxCheckAnimado
import cl.duoc.myapplication.ui.components.NxPrimaryButton
import cl.duoc.myapplication.ui.components.NxSecondaryButton
import cl.duoc.myapplication.ui.components.PantallaProtegida
import cl.duoc.myapplication.ui.components.SimulationBanner
import cl.duoc.myapplication.ui.components.animacionesReducidas
import cl.duoc.myapplication.ui.theme.Dimens
import cl.duoc.myapplication.ui.theme.NotariaxmovilTheme
import cl.duoc.myapplication.viewmodel.EtapaIdentidad
import cl.duoc.myapplication.viewmodel.VerificacionIdentidadUiState
import cl.duoc.myapplication.viewmodel.VerificacionIdentidadViewModel

/**
 * Validación de identidad de la firma notariada (F4-T3). Es una simulación: no se abre la cámara
 * ni se captura o guarda ninguna imagen del rostro.
 */
@Composable
fun VerificacionIdentidadScreen(
    onNavigateBack: () -> Unit,
    onVerificada: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: VerificacionIdentidadViewModel = viewModel()
) {
    PantallaProtegida() // F7-T1: sin capturas en release
    val state = viewModel.uiState.collectAsStateWithLifecycle().value
    val vibracion = LocalHapticFeedback.current
    LaunchedEffect(state.etapa) {
        if (state.etapa == EtapaIdentidad.VERIFICADA) vibracion.performHapticFeedback(HapticFeedbackType.Confirm)
    }

    Scaffold(
        topBar = { AppHeader(title = "Validar identidad", onBackClick = onNavigateBack) },
        modifier = modifier
    ) { paddingValues ->
        ContenidoVerificacion(
            state = state,
            onComenzar = viewModel::onComenzar,
            onExito = viewModel::onSimularExito,
            onFallo = viewModel::onSimularFallo,
            onContinuar = onVerificada,
            onVolver = onNavigateBack,
            modifier = Modifier.padding(paddingValues)
        )
    }
}

@Composable
private fun ContenidoVerificacion(
    state: VerificacionIdentidadUiState,
    onComenzar: () -> Unit,
    onExito: () -> Unit,
    onFallo: () -> Unit,
    onContinuar: () -> Unit,
    onVolver: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Dimens.EspacioM),
        verticalArrangement = Arrangement.spacedBy(Dimens.EspacioM),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SimulationBanner()
        Text(
            "La firma notariada exige validar tu identidad antes de firmar.",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center
        )

        if (state.etapa == EtapaIdentidad.VERIFICADA) {
            NxCheckAnimado(tamano = 120.dp, descripcion = "Identidad verificada")
        } else {
            GuiaRostro(escaneando = state.etapa == EtapaIdentidad.GUIA)
        }

        when (state.etapa) {
            EtapaIdentidad.INICIO -> {
                AvisoSinCamara()
                NxPrimaryButton(text = "Comenzar validación", onClick = onComenzar)
            }
            EtapaIdentidad.GUIA -> {
                Text(
                    "Paso ${state.pasoActual + 1} de ${VerificacionIdentidad.PASOS.size}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    state.instruccion,
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                )
                LinearProgressIndicator(
                    progress = { (state.pasoActual + 1f) / VerificacionIdentidad.PASOS.size },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            EtapaIdentidad.ELEGIR_RESULTADO -> {
                Text(
                    "Guía terminada. Elige el resultado de la simulación:",
                    style = MaterialTheme.typography.titleSmall,
                    textAlign = TextAlign.Center
                )
                NxPrimaryButton(text = "Simular verificación exitosa", onClick = onExito)
                NxSecondaryButton(text = "Simular verificación fallida", onClick = onFallo)
            }
            EtapaIdentidad.VERIFICADA -> {
                Text(
                    "Identidad verificada (simulada)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    "Ahora firma a mano. Al enviar, el trámite pasa obligatoriamente por la revisión del notario.",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                NxPrimaryButton(text = "Continuar a la firma", onClick = onContinuar)
            }
            EtapaIdentidad.FALLIDA -> {
                MensajeError(state.mensaje)
                NxPrimaryButton(text = "Intentar de nuevo", onClick = onComenzar)
            }
            EtapaIdentidad.BLOQUEADA -> {
                MensajeError(state.mensaje)
                NxSecondaryButton(text = "Volver y cambiar el tipo de firma", onClick = onVolver)
            }
        }
    }
}

@Composable
private fun MensajeError(mensaje: String?) {
    if (mensaje == null) return
    Text(
        mensaje,
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodyMedium,
        textAlign = TextAlign.Center,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive }
    )
}

@Composable
private fun AvisoSinCamara() {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Dimens.EspacioXs)) {
        Icon(Icons.Filled.VisibilityOff, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            "No usamos la cámara ni guardamos imágenes de tu rostro: es una guía simulada para mostrar cómo sería el proceso.",
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Óvalo guía con la silueta de un rostro y una línea que lo recorre mientras dura la guía. */
@Composable
private fun GuiaRostro(escaneando: Boolean) {
    val dorado = MaterialTheme.colorScheme.primary
    val tenue = MaterialTheme.colorScheme.outlineVariant
    val estatico = animacionesReducidas() || LocalInspectionMode.current
    val barrido = if (escaneando && !estatico) {
        rememberInfiniteTransition(label = "barridoRostro").animateFloat(
            initialValue = 0.1f,
            targetValue = 0.9f,
            animationSpec = infiniteRepeatable(tween(1_200, easing = LinearEasing), RepeatMode.Reverse),
            label = "barrido"
        ).value
    } else {
        0.5f
    }

    Box(
        modifier = Modifier
            .size(width = 220.dp, height = 280.dp)
            .semantics { contentDescription = "Guía para ubicar el rostro (simulada, sin cámara)" },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            Icons.Filled.Face,
            contentDescription = null,
            tint = tenue,
            modifier = Modifier.size(150.dp)
        )
        Canvas(Modifier.fillMaxSize()) {
            drawOval(
                color = if (escaneando) dorado else tenue,
                topLeft = Offset.Zero,
                size = Size(size.width, size.height),
                style = Stroke(width = 4.dp.toPx())
            )
            if (escaneando) {
                val y = size.height * barrido
                drawLine(
                    color = dorado,
                    start = Offset(size.width * 0.15f, y),
                    end = Offset(size.width * 0.85f, y),
                    strokeWidth = 3.dp.toPx()
                )
            }
        }
    }
}

// ---------- Vistas previas ----------

@Preview(name = "Validar identidad · guía · oscuro", heightDp = 900)
@Composable
private fun PreviewGuiaOscuro() = NotariaxmovilTheme(darkTheme = true) {
    ContenidoVerificacion(VerificacionIdentidadUiState(etapa = EtapaIdentidad.GUIA, pasoActual = 1), {}, {}, {}, {}, {})
}

@Preview(name = "Validar identidad · fallida · claro", heightDp = 900)
@Composable
private fun PreviewFallidaClaro() = NotariaxmovilTheme(darkTheme = false) {
    ContenidoVerificacion(
        VerificacionIdentidadUiState(etapa = EtapaIdentidad.FALLIDA, intentosFallidos = 1, mensaje = VerificacionIdentidad.mensajeFallo(2)),
        {}, {}, {}, {}, {}
    )
}
