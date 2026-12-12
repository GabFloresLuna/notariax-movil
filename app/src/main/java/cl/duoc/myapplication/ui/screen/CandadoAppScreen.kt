package cl.duoc.myapplication.ui.screen

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import cl.duoc.myapplication.R
import cl.duoc.myapplication.ui.components.NxPrimaryButton
import cl.duoc.myapplication.ui.components.NxProgresoVerificacion
import cl.duoc.myapplication.ui.components.SimulationBanner
import cl.duoc.myapplication.ui.theme.Dimens
import cl.duoc.myapplication.ui.theme.NotariaxmovilTheme
import cl.duoc.myapplication.viewmodel.CandadoAppViewModel
import cl.duoc.myapplication.viewmodel.CandadoUiState

/**
 * Pantalla del candado (F6-T3): tapa toda la app hasta que se toca "Simular huella".
 * Es solo una simulación: no se usa el sensor ni se lee o guarda ningún dato biométrico.
 */
@Composable
fun CandadoAppScreen(
    estado: CandadoUiState,
    onSimularHuella: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(Dimens.EspacioL),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Dimens.EspacioL, Alignment.CenterVertically)
        ) {
            Image(
                painter = painterResource(R.drawable.logo_editado),
                contentDescription = "NotariaX",
                modifier = Modifier.widthIn(max = 220.dp).fillMaxWidth()
            )
            Icon(
                imageVector = Icons.Filled.Fingerprint,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(96.dp)
            )
            Text(
                text = "NotariaX está bloqueada",
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = "Confirma tu identidad para ver tus trámites.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (estado.verificando) {
                NxProgresoVerificacion(
                    pasos = listOf("Leyendo huella (simulado)…", "Identidad confirmada"),
                    duracionMs = CandadoAppViewModel.DURACION_VERIFICACION_MS.toInt()
                )
            } else {
                NxPrimaryButton(
                    text = "Simular huella",
                    onClick = onSimularHuella,
                    icon = Icons.Filled.Fingerprint
                )
            }
            Text(
                text = "No se usa el sensor del teléfono ni se lee o guarda tu huella.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            SimulationBanner()
        }
    }
}

@Preview(name = "Candado · oscuro", heightDp = 800)
@Composable
private fun PreviewCandadoOscuro() = NotariaxmovilTheme(darkTheme = true) {
    CandadoAppScreen(CandadoUiState(evaluado = true, bloqueada = true), onSimularHuella = {})
}

@Preview(name = "Candado · verificando · claro", heightDp = 800)
@Composable
private fun PreviewCandadoClaro() = NotariaxmovilTheme(darkTheme = false) {
    CandadoAppScreen(CandadoUiState(evaluado = true, bloqueada = true, verificando = true), onSimularHuella = {})
}
