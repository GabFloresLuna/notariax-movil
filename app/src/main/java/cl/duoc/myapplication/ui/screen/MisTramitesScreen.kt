package cl.duoc.myapplication.ui.screen

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FilterAltOff
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.myapplication.di.AppViewModelProvider
import cl.duoc.myapplication.domain.FiltroTramites
import cl.duoc.myapplication.domain.GrupoTramites
import cl.duoc.myapplication.domain.OrdenFecha
import cl.duoc.myapplication.domain.TipoCliente
import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.model.TipoFirma
import cl.duoc.myapplication.ui.components.EmptyState
import cl.duoc.myapplication.ui.components.ErrorState
import cl.duoc.myapplication.ui.components.LoadingSkeleton
import cl.duoc.myapplication.ui.components.NxBottomBar
import cl.duoc.myapplication.ui.components.NxTopBar
import cl.duoc.myapplication.ui.components.PestanaCliente
import cl.duoc.myapplication.ui.components.ProcedureCard
import cl.duoc.myapplication.ui.components.elementoCompartido
import cl.duoc.myapplication.ui.components.rellenoConTeclado
import cl.duoc.myapplication.ui.theme.Dimens
import cl.duoc.myapplication.ui.theme.NotariaxmovilTheme
import cl.duoc.myapplication.viewmodel.MisTramitesUiState
import cl.duoc.myapplication.viewmodel.MisTramitesViewModel

/** Orden de las pestañas en pantalla (el del plan F3-T2). */
private val PESTANAS = listOf(
    GrupoTramites.EN_CURSO,
    GrupoTramites.REQUIEREN_ACCION,
    GrupoTramites.FINALIZADOS,
    GrupoTramites.BORRADORES
)

/**
 * "Mis trámites" (F3-T2): pestañas En curso · Requieren acción · Finalizados · Borradores,
 * búsqueda por código, nombre o RUT, filtros combinables y orden por fecha.
 *
 * @param grupoInicial pestaña con la que se abre (ej: desde los contadores del inicio).
 */
@Composable
fun MisTramitesScreen(
    viewModel: MisTramitesViewModel = viewModel(factory = AppViewModelProvider.Factory),
    grupoInicial: GrupoTramites? = null,
    onAbrirTramite: (String) -> Unit = {},
    onNuevoTramite: () -> Unit = {},
    onPestana: (PestanaCliente) -> Unit = {}
) {
    val estado = viewModel.uiState.collectAsStateWithLifecycle().value

    // La pestaña inicial se aplica una sola vez (no al girar la pantalla)
    var inicialAplicado by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(grupoInicial) {
        if (!inicialAplicado && grupoInicial != null) viewModel.seleccionarGrupo(grupoInicial)
        inicialAplicado = true
    }

    MisTramitesContenido(
        estado = estado,
        onSeleccionarGrupo = viewModel::seleccionarGrupo,
        onBuscar = viewModel::buscar,
        onAlternarFirma = viewModel::alternarTipoFirma,
        onAlternarCliente = viewModel::alternarTipoCliente,
        onCambiarOrden = viewModel::cambiarOrden,
        onLimpiarFiltros = viewModel::limpiarFiltros,
        onReintentar = viewModel::cargar,
        onRefrescar = viewModel::refrescar,
        onAbrirTramite = onAbrirTramite,
        onNuevoTramite = onNuevoTramite,
        onPestana = onPestana
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MisTramitesContenido(
    estado: MisTramitesUiState,
    onSeleccionarGrupo: (GrupoTramites) -> Unit,
    onBuscar: (String) -> Unit,
    onAlternarFirma: (TipoFirma) -> Unit,
    onAlternarCliente: (TipoCliente) -> Unit,
    onCambiarOrden: () -> Unit,
    onLimpiarFiltros: () -> Unit,
    onReintentar: () -> Unit,
    onRefrescar: () -> Unit,
    onAbrirTramite: (String) -> Unit,
    onNuevoTramite: () -> Unit,
    onPestana: (PestanaCliente) -> Unit
) {
    val vibracion = LocalHapticFeedback.current
    val filtro = estado.filtro

    Scaffold(
        topBar = { NxTopBar(title = "Mis trámites") },
        bottomBar = {
            NxBottomBar(
                seleccionada = PestanaCliente.MIS_TRAMITES,
                onSeleccionar = { if (it != PestanaCliente.MIS_TRAMITES) onPestana(it) }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .rellenoConTeclado(padding)
                .fillMaxSize()
        ) {
            Buscador(texto = filtro.texto, onBuscar = onBuscar)

            PrimaryScrollableTabRow(
                selectedTabIndex = PESTANAS.indexOf(filtro.grupo),
                edgePadding = Dimens.EspacioM,
                containerColor = MaterialTheme.colorScheme.background
            ) {
                PESTANAS.forEach { grupo ->
                    val cantidad = estado.conteos[grupo] ?: 0
                    Tab(
                        selected = grupo == filtro.grupo,
                        onClick = { onSeleccionarGrupo(grupo) },
                        text = { Text("${grupo.etiqueta} ($cantidad)") }
                    )
                }
            }

            Filtros(
                filtro = filtro,
                onAlternarFirma = onAlternarFirma,
                onAlternarCliente = onAlternarCliente,
                onCambiarOrden = onCambiarOrden,
                onLimpiarFiltros = onLimpiarFiltros
            )

            PullToRefreshBox(
                isRefreshing = estado.isRefreshing,
                onRefresh = {
                    vibracion.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                    onRefrescar()
                },
                modifier = Modifier.fillMaxSize()
            ) {
                when {
                    estado.isLoading -> LoadingSkeleton(modifier = Modifier.padding(Dimens.EspacioM))

                    estado.errorMessage != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        ErrorState(mensaje = estado.errorMessage, onReintentar = onReintentar)
                    }

                    estado.visibles.isEmpty() -> ListaVacia(
                        filtro = filtro,
                        onLimpiarFiltros = onLimpiarFiltros,
                        onNuevoTramite = onNuevoTramite
                    )

                    else -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(Dimens.EspacioM),
                        verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS + Dimens.EspacioXs)
                    ) {
                        estado.aviso?.let { aviso ->
                            item(key = "aviso", contentType = "aviso") {
                                Text(
                                    text = aviso,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        items(estado.visibles, key = { it.id }, contentType = { "tramite" }) { tramite ->
                            ProcedureCard(
                                procedure = tramite,
                                onClick = { onAbrirTramite(tramite.id) },
                                modifier = Modifier.elementoCompartido("tramite-${tramite.id}")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Buscador(texto: String, onBuscar: (String) -> Unit) {
    val foco = LocalFocusManager.current
    OutlinedTextField(
        value = texto,
        onValueChange = onBuscar,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.EspacioM, vertical = Dimens.EspacioS),
        placeholder = { Text("Buscar por código NX, nombre o RUT") },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
            if (texto.isNotEmpty()) {
                IconButton(onClick = { onBuscar("") }) {
                    Icon(Icons.Filled.Close, contentDescription = "Borrar búsqueda")
                }
            }
        },
        singleLine = true,
        shape = MaterialTheme.shapes.large,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { foco.clearFocus() }),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
        )
    )
}

@Composable
private fun Filtros(
    filtro: FiltroTramites,
    onAlternarFirma: (TipoFirma) -> Unit,
    onAlternarCliente: (TipoCliente) -> Unit,
    onCambiarOrden: () -> Unit,
    onLimpiarFiltros: () -> Unit
) {
    // Una sola fila deslizable para no ocupar media pantalla con la fuente agrandada
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = Dimens.EspacioM, vertical = Dimens.EspacioXs),
        horizontalArrangement = Arrangement.spacedBy(Dimens.EspacioS),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AssistChip(
            onClick = onCambiarOrden,
            label = { Text(filtro.orden.etiqueta) },
            leadingIcon = {
                Icon(
                    imageVector = if (filtro.orden == OrdenFecha.RECIENTES) Icons.Filled.ArrowDownward else Icons.Filled.ArrowUpward,
                    contentDescription = null
                )
            },
            modifier = Modifier.semantics { contentDescription = "Orden: ${filtro.orden.etiqueta}. Toca para cambiar" }
        )
        TipoFirma.entries.forEach { tipo ->
            ChipDeFiltro(
                texto = "Firma ${tipo.etiqueta.lowercase()}",
                seleccionado = tipo in filtro.tiposFirma,
                onClick = { onAlternarFirma(tipo) }
            )
        }
        TipoCliente.entries.forEach { tipo ->
            ChipDeFiltro(
                texto = tipo.etiqueta,
                seleccionado = tipo in filtro.tiposCliente,
                onClick = { onAlternarCliente(tipo) }
            )
        }
        if (filtro.hayFiltrosActivos) {
            AssistChip(
                onClick = onLimpiarFiltros,
                label = { Text("Limpiar") },
                leadingIcon = { Icon(Icons.Filled.FilterAltOff, contentDescription = null) }
            )
        }
    }
}

@Composable
private fun ChipDeFiltro(texto: String, seleccionado: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = seleccionado,
        onClick = onClick,
        label = { Text(texto) },
        leadingIcon = if (seleccionado) {
            { Icon(Icons.Filled.Check, contentDescription = null) }
        } else null,
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    )
}

@Composable
private fun ListaVacia(filtro: FiltroTramites, onLimpiarFiltros: () -> Unit, onNuevoTramite: () -> Unit) {
    if (filtro.hayFiltrosActivos) {
        EmptyState(
            icono = Icons.Filled.FilterAltOff,
            titulo = "Sin resultados",
            mensaje = "Ningún trámite de «${filtro.grupo.etiqueta}» coincide con la búsqueda o los filtros.",
            textoAccion = "Limpiar filtros",
            onAccion = onLimpiarFiltros
        )
        return
    }
    val (titulo, mensaje) = when (filtro.grupo) {
        GrupoTramites.EN_CURSO -> "Nada en curso" to "Cuando envíes un trámite, aquí verás cómo avanza su revisión."
        GrupoTramites.REQUIEREN_ACCION -> "Todo al día" to "No hay trámites que esperen una acción tuya."
        GrupoTramites.FINALIZADOS -> "Aún no hay finalizados" to "Los trámites aprobados, rechazados o cancelados quedarán aquí."
        GrupoTramites.BORRADORES -> "Sin borradores" to "Los trámites que dejes a medias se guardarán aquí."
    }
    val ofrecerCrear = filtro.grupo == GrupoTramites.EN_CURSO || filtro.grupo == GrupoTramites.BORRADORES
    EmptyState(
        icono = Icons.Filled.Description,
        titulo = titulo,
        mensaje = mensaje,
        textoAccion = if (ofrecerCrear) "Crear trámite" else null,
        onAccion = if (ofrecerCrear) onNuevoTramite else null
    )
}

// --- Vistas previas ---

private val tramitesDemo = listOf(
    Procedure(
        id = "1", rut = "11.111.111-1", nombreCompleto = "Cliente Demo", tipoPersona = "Persona natural",
        tipoFirma = TipoFirma.SIMPLE, estado = ProcedureStatus.ENVIADO, creadoEn = 1_764_700_000_000L,
        documentosCargados = false
    ),
    Procedure(
        id = "2", rut = "76.543.210-3", nombreCompleto = "Empresa Demo SpA", tipoPersona = "Empresa",
        tipoFirma = TipoFirma.AVANZADA, estado = ProcedureStatus.EN_REVISION, creadoEn = 1_764_600_000_000L,
        documentosCargados = false
    )
)

@Composable
private fun PreviewMisTramites(estado: MisTramitesUiState, oscuro: Boolean) {
    NotariaxmovilTheme(darkTheme = oscuro) {
        MisTramitesContenido(
            estado = estado, onSeleccionarGrupo = {}, onBuscar = {}, onAlternarFirma = {},
            onAlternarCliente = {}, onCambiarOrden = {}, onLimpiarFiltros = {}, onReintentar = {},
            onRefrescar = {}, onAbrirTramite = {}, onNuevoTramite = {}, onPestana = {}
        )
    }
}

@Preview(name = "Mis trámites oscuro", heightDp = 800)
@Composable
private fun PreviewMisTramitesOscuro() = PreviewMisTramites(
    MisTramitesUiState(todos = tramitesDemo, filtro = FiltroTramites(tiposFirma = setOf(TipoFirma.AVANZADA))),
    oscuro = true
)

@Preview(name = "Mis trámites claro", heightDp = 800)
@Composable
private fun PreviewMisTramitesClaro() = PreviewMisTramites(MisTramitesUiState(todos = tramitesDemo), oscuro = false)

@Preview(name = "Mis trámites sin resultados", heightDp = 800)
@Composable
private fun PreviewMisTramitesVacio() = PreviewMisTramites(
    MisTramitesUiState(todos = tramitesDemo, filtro = FiltroTramites(texto = "notario")),
    oscuro = true
)
