package cl.duoc.myapplication.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.myapplication.di.AppViewModelProvider
import cl.duoc.myapplication.ui.components.AppHeader
import cl.duoc.myapplication.ui.components.ButtonType
import cl.duoc.myapplication.ui.components.CustomButton
import cl.duoc.myapplication.ui.components.ProcedureCard
import cl.duoc.myapplication.ui.components.elementoCompartido
import cl.duoc.myapplication.viewmodel.StatusViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatusScreen(
    viewModel: StatusViewModel = viewModel(factory = AppViewModelProvider.Factory),
    onNavigateBack: (() -> Unit)?,
    onAbrirTramite: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    bottomBar: @Composable () -> Unit = {}
) {
    val state = viewModel.uiState.collectAsStateWithLifecycle().value
    val vibracion = LocalHapticFeedback.current

    Scaffold(
        topBar = {
            AppHeader(title = "Mis trámites", onBackClick = onNavigateBack)
        },
        bottomBar = bottomBar,
        modifier = modifier
    ) { paddingValues ->
        // Deslizar hacia abajo para actualizar, con una vibración suave al soltar
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = {
                vibracion.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                viewModel.refrescar()
            },
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
        ) {
            when {
                state.isLoading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }

                state.errorMessage != null -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = state.errorMessage,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                        CustomButton(
                            text = "Reintentar",
                            onClick = { viewModel.loadProcedures() },
                            type = ButtonType.SECONDARY
                        )
                    }
                }

                state.procedures.isEmpty() -> {
                    Text(
                        text = "No tienes trámites en curso. Crea uno con el botón «+» de abajo.",
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }

                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Aviso cuando se muestra la lista guardada (ej: sin conexión)
                        state.aviso?.let { aviso ->
                            item(key = "aviso") {
                                Text(
                                    text = aviso,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        items(state.procedures, key = { it.id }) { procedure ->
                            ProcedureCard(
                                procedure = procedure,
                                onClick = { onAbrirTramite(procedure.id) },
                                modifier = Modifier.elementoCompartido("tramite-${procedure.id}")
                            )
                        }
                    }
                }
            }
        }
    }
}