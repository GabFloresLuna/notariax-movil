package cl.duoc.myapplication.ui.screen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.layout.AnimatedPane
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffold
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.navigation.rememberListDetailPaneScaffoldNavigator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.myapplication.di.AppViewModelProvider
import cl.duoc.myapplication.model.Documento
import cl.duoc.myapplication.ui.components.EmptyState
import cl.duoc.myapplication.viewmodel.RevisionTramiteViewModel
import kotlinx.coroutines.launch

/**
 * Inicio del notario adaptable al ancho de la pantalla (F7-T5).
 *
 * - **Teléfono** (cabe un solo panel): la bandeja de siempre; tocar un trámite abre la pantalla
 *   de revisión con la navegación normal ([onRevisarTramite]).
 * - **Tablet, plegable abierto o teléfono en horizontal ancho** (caben dos paneles): bandeja a la
 *   izquierda y revisión a la derecha con `ListDetailPaneScaffold`; la tarjeta abierta queda
 *   marcada y la bandeja se recarga cuando el trámite revisado cambia de estado.
 */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun BandejaNotarioAdaptativa(
    onPerfil: () -> Unit,
    onRevisarTramite: (String) -> Unit,
    onVerDocumento: (Documento) -> Unit
) {
    val navegador = rememberListDetailPaneScaffoldNavigator<String>()
    val scope = rememberCoroutineScope()
    val dosPaneles = navegador.scaffoldDirective.maxHorizontalPartitions > 1
    val seleccionado = navegador.currentDestination?.contentKey

    if (!dosPaneles) {
        // Si la pantalla se angosta (se cierra el plegable) con un trámite abierto, sigue abierto
        LaunchedEffect(seleccionado) {
            if (seleccionado != null) {
                navegador.navigateBack()
                onRevisarTramite(seleccionado)
            }
        }
        BandejaNotarioScreen(onPerfil = onPerfil, onAbrirTramite = onRevisarTramite)
        return
    }

    val revision: RevisionTramiteViewModel = viewModel(factory = AppViewModelProvider.Factory)
    val estadoRevisado = revision.uiState.collectAsStateWithLifecycle().value.tramite?.estado

    ListDetailPaneScaffold(
        directive = navegador.scaffoldDirective,
        value = navegador.scaffoldValue,
        listPane = {
            AnimatedPane {
                BandejaNotarioScreen(
                    onPerfil = onPerfil,
                    onAbrirTramite = { id -> scope.launch { navegador.navigateTo(ListDetailPaneScaffoldRole.Detail, id) } },
                    seleccionado = seleccionado,
                    recarga = seleccionado to estadoRevisado
                )
            }
        },
        detailPane = {
            AnimatedPane {
                if (seleccionado == null) {
                    // Surface: sin ella el panel no toma los colores del tema (texto negro sobre negro)
                    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            EmptyState(
                                icono = Icons.Filled.FactCheck,
                                titulo = "Elige un trámite",
                                mensaje = "Toca un trámite de la bandeja para revisarlo aquí, sin perder la lista de vista."
                            )
                        }
                    }
                } else {
                    RevisionTramiteScreen(
                        procedureId = seleccionado,
                        onNavigateBack = { scope.launch { navegador.navigateBack() } },
                        onVerDocumento = onVerDocumento,
                        viewModel = revision
                    )
                }
            }
        }
    )
}
