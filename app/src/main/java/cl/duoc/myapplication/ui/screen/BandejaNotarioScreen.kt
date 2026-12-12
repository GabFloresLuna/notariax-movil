package cl.duoc.myapplication.ui.screen

import androidx.compose.foundation.border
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FilterAltOff
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.myapplication.di.AppViewModelProvider
import cl.duoc.myapplication.domain.BandejaNotario
import cl.duoc.myapplication.domain.FiltroBandeja
import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.model.TipoFirma
import cl.duoc.myapplication.ui.components.EmptyState
import cl.duoc.myapplication.ui.components.ErrorState
import cl.duoc.myapplication.ui.components.LoadingSkeleton
import cl.duoc.myapplication.ui.components.NxCard
import cl.duoc.myapplication.ui.components.NxTopBar
import cl.duoc.myapplication.ui.components.StatusChip
import cl.duoc.myapplication.ui.theme.Dimens
import cl.duoc.myapplication.ui.theme.NotariaxmovilTheme
import cl.duoc.myapplication.viewmodel.BandejaNotarioUiState
import cl.duoc.myapplication.viewmodel.BandejaNotarioViewModel

/**
 * Inicio del notario (F5-T2): bandeja con los trámites que esperan revisión, los más antiguos
 * primero, contadores tocables y filtros por estado y tipo de firma.
 */
@Composable
fun BandejaNotarioScreen(
    onPerfil: () -> Unit,
    onAbrirTramite: (String) -> Unit,
    viewModel: BandejaNotarioViewModel = viewModel(factory = AppViewModelProvider.Factory),
    seleccionado: String? = null,
    recarga: Any? = Unit
) {
    val estado = viewModel.uiState.collectAsStateWithLifecycle().value
    // Al volver de revisar un trámite la bandeja queda al día. En pantallas anchas (F7-T5) la
    // revisión está al lado: [recarga] cambia cuando el trámite revisado cambia de estado.
    LaunchedEffect(recarga) { viewModel.cargar() }

    BandejaContenido(
        estado = estado,
        onPerfil = onPerfil,
        onAbrirTramite = onAbrirTramite,
        seleccionado = seleccionado,
        onFiltro = viewModel::onFiltro,
        onFirma = viewModel::onFirma,
        onLimpiar = viewModel::onLimpiarFiltros,
        onReintentar = viewModel::cargar
    )
}

@Composable
private fun BandejaContenido(
    estado: BandejaNotarioUiState,
    onPerfil: () -> Unit,
    onAbrirTramite: (String) -> Unit,
    seleccionado: String?,
    onFiltro: (FiltroBandeja) -> Unit,
    onFirma: (TipoFirma) -> Unit,
    onLimpiar: () -> Unit,
    onReintentar: () -> Unit
) {
    Scaffold(topBar = { NxTopBar(title = "Bandeja de revisión", actions = { BotonPerfil(onPerfil) }) }) { relleno ->
        val modificador = Modifier.padding(relleno).fillMaxSize()
        when {
            estado.cargando -> LoadingSkeleton(modifier = modificador.padding(Dimens.EspacioM), tarjetas = 4)

            estado.error != null && estado.tramites.isEmpty() -> Box(modificador, contentAlignment = Alignment.Center) {
                ErrorState(mensaje = estado.error, onReintentar = onReintentar)
            }

            else -> LazyColumn(
                modifier = modificador,
                contentPadding = PaddingValues(Dimens.EspacioM),
                verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS)
            ) {
                item(key = "contadores", contentType = "contadores") { Contadores(estado, onFiltro) }
                item(key = "filtros", contentType = "filtros") { Filtros(estado, onFiltro, onFirma) }
                estado.error?.let { error ->
                    item { Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
                val visibles = estado.visibles
                if (visibles.isEmpty()) {
                    item {
                        if (estado.hayFiltros) {
                            EmptyState(
                                icono = Icons.Filled.FilterAltOff,
                                titulo = "Sin resultados",
                                mensaje = "Ningún trámite coincide con los filtros elegidos.",
                                textoAccion = "Quitar filtros",
                                onAccion = onLimpiar
                            )
                        } else {
                            EmptyState(
                                icono = Icons.Filled.Inbox,
                                titulo = "Bandeja al día",
                                mensaje = "No hay trámites esperando revisión. Cuando un cliente envíe uno, aparecerá aquí."
                            )
                        }
                    }
                }
                items(visibles, key = { it.id }, contentType = { "tramite" }) { tramite ->
                    TarjetaBandeja(tramite = tramite, ahora = estado.ahora, seleccionado = tramite.id == seleccionado, onClick = { onAbrirTramite(tramite.id) })
                }
            }
        }
    }
}

@Composable
private fun Contadores(estado: BandejaNotarioUiState, onFiltro: (FiltroBandeja) -> Unit) {
    val resumen = estado.resumen
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
            Contador("Por revisar", resumen.porRevisar, Modifier.weight(1f)) { onFiltro(FiltroBandeja.POR_REVISAR) }
            Contador("En revisión", resumen.enRevision, Modifier.weight(1f)) { onFiltro(FiltroBandeja.EN_REVISION) }
            Contador("Observados", resumen.observados, Modifier.weight(1f)) { onFiltro(FiltroBandeja.OBSERVADOS) }
        }
        Text(
            text = when (resumen.recibidosHoy) {
                0 -> "Hoy no han llegado trámites nuevos"
                1 -> "Hoy llegó 1 trámite nuevo"
                else -> "Hoy llegaron ${resumen.recibidosHoy} trámites nuevos"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun Contador(etiqueta: String, valor: Int, modifier: Modifier = Modifier, onClick: () -> Unit) {
    NxCard(
        modifier = modifier.semantics(mergeDescendants = true) { contentDescription = "$etiqueta: $valor. Toca para filtrar" },
        onClick = onClick
    ) {
        Column(Modifier.padding(Dimens.EspacioS).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(valor.toString(), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            Text(etiqueta, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun Filtros(estado: BandejaNotarioUiState, onFiltro: (FiltroBandeja) -> Unit, onFirma: (TipoFirma) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.EspacioXs)) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
            FiltroBandeja.entries.forEach { filtro ->
                FilterChip(selected = estado.filtro == filtro, onClick = { onFiltro(filtro) }, label = { Text(filtro.etiqueta) })
            }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
            TipoFirma.entries.forEach { firma ->
                FilterChip(
                    selected = estado.firma == firma,
                    onClick = { onFirma(firma) },
                    label = { Text("Firma ${firma.etiqueta.lowercase()}") }
                )
            }
        }
    }
}

@Composable
private fun TarjetaBandeja(tramite: Procedure, ahora: Long, seleccionado: Boolean, onClick: () -> Unit) {
    val dias = BandejaNotario.diasEsperando(tramite, ahora)
    val antiguo = BandejaNotario.esAntiguo(dias)
    // F7-T5: con lista y detalle lado a lado, la tarjeta abierta queda marcada en dorado
    val marca = if (seleccionado) {
        Modifier
            .border(Dimens.AnchoBordeSeleccion, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.large)
            .semantics { selected = true }
    } else {
        Modifier
    }
    NxCard(modifier = Modifier.fillMaxWidth().then(marca), onClick = onClick) {
        Column(Modifier.padding(Dimens.EspacioM), verticalArrangement = Arrangement.spacedBy(Dimens.EspacioXs)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
                Text(
                    tramite.nombreCompleto.ifBlank { "Trámite ${tramite.id}" },
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                StatusChip(estado = tramite.estado)
            }
            Text(
                "${tramite.tipoPersona} · Firma ${tramite.tipoFirma.etiqueta.lowercase()} · N.º ${tramite.id}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimens.EspacioXs)) {
                val color = if (antiguo) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                Icon(Icons.Filled.Schedule, contentDescription = null, tint = color)
                Text(
                    BandejaNotario.textoAntiguedad(dias) + if (antiguo) " · prioritario" else "",
                    style = MaterialTheme.typography.labelMedium,
                    color = color
                )
            }
        }
    }
}

private fun ejemplo(id: String, estado: ProcedureStatus, dias: Long) = Procedure(
    id = id, rut = "11.111.111-1", nombreCompleto = "Cliente Demo $id", tipoPersona = "Persona natural",
    tipoFirma = TipoFirma.SIMPLE, estado = estado, creadoEn = 1_796_300_000_000 - dias * 86_400_000
)

private val estadoEjemplo = BandejaNotarioUiState(
    cargando = false,
    tramites = listOf(ejemplo("4", ProcedureStatus.ENVIADO, 5), ejemplo("7", ProcedureStatus.EN_REVISION, 1), ejemplo("9", ProcedureStatus.OBSERVADO, 0)),
    ahora = 1_796_300_000_000
)

@Preview(name = "Bandeja oscuro", heightDp = 800)
@Composable
private fun PreviewBandejaOscuro() = NotariaxmovilTheme(darkTheme = true) {
    BandejaContenido(estadoEjemplo, {}, {}, "7", {}, {}, {}, {})
}

@Preview(name = "Bandeja claro vacía")
@Composable
private fun PreviewBandejaClaro() = NotariaxmovilTheme(darkTheme = false) {
    BandejaContenido(BandejaNotarioUiState(cargando = false), {}, {}, null, {}, {}, {}, {})
}
