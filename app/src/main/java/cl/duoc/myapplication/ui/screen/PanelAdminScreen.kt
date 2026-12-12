package cl.duoc.myapplication.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.myapplication.di.AppViewModelProvider
import cl.duoc.myapplication.domain.CampoFormato
import cl.duoc.myapplication.domain.Formato
import cl.duoc.myapplication.domain.MetricasAdmin
import cl.duoc.myapplication.domain.PanelAdmin
import cl.duoc.myapplication.domain.TipoCampo
import cl.duoc.myapplication.domain.UsuarioResumen
import cl.duoc.myapplication.domain.formatearPesos
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.model.Rol
import cl.duoc.myapplication.model.TipoCuenta
import cl.duoc.myapplication.model.TipoFirma
import cl.duoc.myapplication.model.etiqueta
import cl.duoc.myapplication.model.etiquetaPerfil
import cl.duoc.myapplication.ui.components.EmptyState
import cl.duoc.myapplication.ui.components.ErrorState
import cl.duoc.myapplication.ui.components.LoadingSkeleton
import cl.duoc.myapplication.ui.components.NxCard
import cl.duoc.myapplication.ui.components.NxTextField
import cl.duoc.myapplication.ui.components.NxTopBar
import cl.duoc.myapplication.ui.components.SimulationBanner
import cl.duoc.myapplication.ui.components.StatusChip
import cl.duoc.myapplication.ui.components.rellenoConTeclado
import cl.duoc.myapplication.ui.theme.Dimens
import cl.duoc.myapplication.ui.theme.NotariaxmovilTheme
import cl.duoc.myapplication.viewmodel.PanelAdminUiState
import cl.duoc.myapplication.viewmodel.PanelAdminViewModel
import cl.duoc.myapplication.viewmodel.PestanaAdmin

/**
 * Panel de administración (F5-T4): métricas generales, catálogo de formatos y usuarios.
 * Solo lectura: el administrador no cambia trámites en este MVP.
 */
@Composable
fun PanelAdminScreen(
    onPerfil: () -> Unit,
    viewModel: PanelAdminViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val estado = viewModel.uiState.collectAsStateWithLifecycle().value
    ContenidoPanelAdmin(
        estado = estado,
        acciones = AccionesPanelAdmin(
            onPerfil = onPerfil,
            onRecargar = viewModel::cargar,
            onPestana = viewModel::onPestana,
            onBusqueda = viewModel::onBusquedaUsuario,
            onFiltroRol = viewModel::onFiltroRol,
            onLimpiarFiltros = viewModel::onLimpiarFiltrosUsuario
        )
    )
}

internal data class AccionesPanelAdmin(
    val onPerfil: () -> Unit = {},
    val onRecargar: () -> Unit = {},
    val onPestana: (PestanaAdmin) -> Unit = {},
    val onBusqueda: (String) -> Unit = {},
    val onFiltroRol: (Rol?) -> Unit = {},
    val onLimpiarFiltros: () -> Unit = {}
)

@Composable
internal fun ContenidoPanelAdmin(estado: PanelAdminUiState, acciones: AccionesPanelAdmin) {
    Scaffold(
        topBar = {
            NxTopBar(
                title = "Administración",
                actions = {
                    IconButton(onClick = acciones.onRecargar, enabled = !estado.cargando) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Actualizar datos", tint = MaterialTheme.colorScheme.primary)
                    }
                    BotonPerfil(acciones.onPerfil)
                }
            )
        }
    ) { relleno ->
        Column(Modifier.rellenoConTeclado(relleno).fillMaxSize()) {
            PrimaryTabRow(selectedTabIndex = estado.pestana.ordinal) {
                PestanaAdmin.entries.forEach { pestana ->
                    Tab(
                        selected = estado.pestana == pestana,
                        onClick = { acciones.onPestana(pestana) },
                        text = { Text(pestana.etiqueta) }
                    )
                }
            }
            // Una lista por pestaña: cada una empieza arriba y no hereda el scroll de la otra
            key(estado.pestana) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(Dimens.EspacioM),
                    verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS)
                ) {
                    when (estado.pestana) {
                        PestanaAdmin.RESUMEN -> seccionResumen(estado, acciones)
                        PestanaAdmin.FORMATOS -> seccionFormatos(estado, acciones)
                        PestanaAdmin.USUARIOS -> seccionUsuarios(estado, acciones)
                    }
                }
            }
        }
    }
}

// ---------- Resumen ----------

private fun LazyListScope.seccionResumen(estado: PanelAdminUiState, acciones: AccionesPanelAdmin) {
    item { SimulationBanner(texto = "Datos ficticios — MVP académico") }
    val metricas = estado.metricas
    when {
        estado.cargando && metricas == null -> item { LoadingSkeleton(tarjetas = 3) }
        metricas == null -> item { ErrorState(mensaje = estado.errorMetricas ?: "Sin datos", onReintentar = acciones.onRecargar) }
        else -> {
            estado.errorMetricas?.let { item { AvisoError(it) } }
            item { Indicadores(metricas) }
            item { Titulo("Trámites por estado") }
            item { BarrasPorEstado(metricas) }
            item { Titulo("Trámites firmados por tipo de firma") }
            item { BarrasPorFirma(metricas) }
            item { Titulo("Rendimiento") }
            item { Rendimiento(metricas) }
        }
    }
}

@Composable
private fun Indicadores(m: MetricasAdmin) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
            Indicador("Trámites", m.total.toString(), Modifier.weight(1f))
            Indicador("Por revisar", m.pendientesNotario.toString(), Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
            Indicador("Observados", m.observados.toString(), Modifier.weight(1f))
            Indicador("Finalizados", m.finalizados.toString(), Modifier.weight(1f))
        }
    }
}

@Composable
private fun Indicador(etiqueta: String, valor: String, modifier: Modifier = Modifier) {
    NxCard(modifier = modifier.semantics(mergeDescendants = true) { contentDescription = "$etiqueta: $valor" }) {
        Column(Modifier.padding(Dimens.EspacioM).fillMaxWidth()) {
            Text(valor, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            Text(etiqueta, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun BarrasPorEstado(m: MetricasAdmin) {
    val maximo = m.porEstado.values.maxOrNull()?.coerceAtLeast(1) ?: 1
    NxCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Dimens.EspacioM), verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
            m.porEstado.forEach { (estado, cantidad) ->
                FilaBarra(
                    etiqueta = { StatusChip(estado) },
                    nombre = estado.etiqueta(),
                    cantidad = cantidad,
                    maximo = maximo
                )
            }
        }
    }
}

@Composable
private fun BarrasPorFirma(m: MetricasAdmin) {
    val maximo = m.porTipoFirma.values.maxOrNull()?.coerceAtLeast(1) ?: 1
    NxCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Dimens.EspacioM), verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
            m.porTipoFirma.forEach { (tipo, cantidad) ->
                FilaBarra(
                    etiqueta = { Text("Firma ${tipo.etiqueta.lowercase()}", style = MaterialTheme.typography.labelLarge) },
                    nombre = "Firma ${tipo.etiqueta.lowercase()}",
                    cantidad = cantidad,
                    maximo = maximo
                )
            }
        }
    }
}

/** Etiqueta arriba y, debajo, una barra proporcional con el número al final (no depende solo del color). */
@Composable
private fun FilaBarra(etiqueta: @Composable () -> Unit, nombre: String, cantidad: Int, maximo: Int) {
    Column(
        modifier = Modifier.semantics(mergeDescendants = true) {
            contentDescription = "$nombre: $cantidad ${if (cantidad == 1) "trámite" else "trámites"}"
        },
        verticalArrangement = Arrangement.spacedBy(Dimens.EspacioXs)
    ) {
        etiqueta()
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
            Box(
                Modifier
                    .weight(1f)
                    .height(10.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape)
            ) {
                if (cantidad > 0) {
                    Box(
                        Modifier
                            .fillMaxWidth(cantidad.toFloat() / maximo)
                            .height(10.dp)
                            .background(MaterialTheme.colorScheme.primary, CircleShape)
                    )
                }
            }
            Text(
                cantidad.toString(),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.width(32.dp)
            )
        }
    }
}

@Composable
private fun Rendimiento(m: MetricasAdmin) {
    NxCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Dimens.EspacioM), verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
            DatoRendimiento("Creados en los últimos 7 días", m.creadosUltimaSemana.toString())
            DatoRendimiento("Tiempo promedio hasta finalizar", PanelAdmin.formatearDuracion(m.horasPromedioCierre))
            DatoRendimiento(
                "Finalizados sobre los trámites cerrados",
                m.tasaFinalizacion?.let { "$it %" } ?: "Sin datos"
            )
            DatoRendimiento("Monto referencial de los finalizados", formatearPesos(m.montoReferencial))
            Text(
                "Montos según los precios referenciales de cada tipo de firma; no son cobros reales.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DatoRendimiento(etiqueta: String, valor: String) {
    Row(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(etiqueta, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(valor, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
    }
}

// ---------- Formatos ----------

private fun LazyListScope.seccionFormatos(estado: PanelAdminUiState, acciones: AccionesPanelAdmin) {
    when {
        estado.cargando && estado.formatos.isEmpty() -> item { LoadingSkeleton(tarjetas = 4) }
        estado.formatos.isEmpty() && estado.errorFormatos != null ->
            item { ErrorState(mensaje = estado.errorFormatos, onReintentar = acciones.onRecargar) }
        else -> {
            estado.errorFormatos?.let { item { AvisoError(it) } }
            item {
                Text(
                    "${estado.formatos.size} formatos en el catálogo. Los clientes los eligen al crear un trámite.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            estado.formatos.groupBy { it.categoria }.forEach { (categoria, formatos) ->
                item(key = "cat-$categoria", contentType = "categoria") { Titulo("$categoria (${formatos.size})") }
                items(formatos, key = { "f-${it.id}" }, contentType = { "formato" }) { TarjetaFormato(it) }
            }
        }
    }
}

@Composable
private fun TarjetaFormato(formato: Formato) {
    NxCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Dimens.EspacioM), verticalArrangement = Arrangement.spacedBy(Dimens.EspacioXs)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(formato.nombre, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text("desde ${formatearPesos(formato.precioReferencia)}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
            if (formato.descripcion.isNotBlank()) {
                Text(formato.descripcion, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            val firmas = TipoFirma.entries.filter { it in formato.tiposFirmaPermitidos }.joinToString(", ") { it.etiqueta.lowercase() }
            Text(
                "${formato.campos.size} ${if (formato.campos.size == 1) "campo" else "campos"} · Firma $firmas · Código ${formato.codigo}",
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}

// ---------- Usuarios ----------

private fun LazyListScope.seccionUsuarios(estado: PanelAdminUiState, acciones: AccionesPanelAdmin) {
    item { SimulationBanner(texto = "Cuentas ficticias — MVP académico") }
    when {
        estado.cargando && estado.usuarios.isEmpty() -> item { LoadingSkeleton(tarjetas = 4) }
        estado.usuarios.isEmpty() && estado.errorUsuarios != null ->
            item { ErrorState(mensaje = estado.errorUsuarios, onReintentar = acciones.onRecargar) }
        else -> {
            estado.errorUsuarios?.let { item { AvisoError(it) } }
            item {
                NxTextField(
                    value = estado.busquedaUsuario,
                    onValueChange = acciones.onBusqueda,
                    label = "Buscar por nombre o correo",
                    leadingIcon = Icons.Filled.Search,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item { FiltrosRol(estado, acciones.onFiltroRol) }
            val visibles = estado.usuariosVisibles
            if (visibles.isEmpty()) {
                item {
                    EmptyState(
                        icono = Icons.Filled.PersonSearch,
                        titulo = "Sin resultados",
                        mensaje = "Ningún usuario coincide con la búsqueda.",
                        textoAccion = "Ver todos",
                        onAccion = acciones.onLimpiarFiltros
                    )
                }
            }
            items(visibles, key = { "u-${it.id}" }, contentType = { "usuario" }) { TarjetaUsuario(it) }
        }
    }
}

@Composable
private fun FiltrosRol(estado: PanelAdminUiState, onFiltroRol: (Rol?) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
        FilterChip(selected = estado.filtroRol == null, onClick = { onFiltroRol(null) }, label = { Text("Todos (${estado.usuarios.size})") })
        listOf(Rol.CLIENTE, Rol.NOTARIO, Rol.ADMIN).forEach { rol ->
            FilterChip(
                selected = estado.filtroRol == rol,
                onClick = { onFiltroRol(rol) },
                label = { Text("${rol.etiquetaPerfil} (${estado.usuariosPorRol[rol] ?: 0})") }
            )
        }
    }
}

@Composable
private fun TarjetaUsuario(usuario: UsuarioResumen) {
    val icono = when {
        usuario.rol == Rol.NOTARIO -> Icons.Filled.Gavel
        usuario.rol == Rol.ADMIN -> Icons.Filled.AdminPanelSettings
        usuario.tipo == TipoCuenta.EMPRESA -> Icons.Filled.Business
        else -> Icons.Filled.Person
    }
    NxCard(Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(Dimens.EspacioM).semantics(mergeDescendants = true) {},
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.EspacioM)
        ) {
            Icon(icono, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
            Column(Modifier.weight(1f)) {
                Text(usuario.nombre, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(usuario.correo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    if (usuario.rol == Rol.CLIENTE) "${usuario.rol.etiquetaPerfil} · ${usuario.tipo.etiqueta}" else usuario.rol.etiquetaPerfil,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

// ---------- Comunes ----------

@Composable
private fun Titulo(texto: String) {
    Text(
        texto,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(top = Dimens.EspacioS).semantics { heading() }
    )
}

@Composable
private fun AvisoError(texto: String) {
    Text(texto, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
}

// ---------- Vistas previas ----------

private val metricasEjemplo = MetricasAdmin(
    total = 15,
    porEstado = ProcedureStatus.entries.associateWith { (it.ordinal * 7 + 3) % 4 },
    porTipoFirma = mapOf(TipoFirma.SIMPLE to 6, TipoFirma.AVANZADA to 3, TipoFirma.NOTARIADA to 2),
    pendientesNotario = 3, observados = 2, finalizados = 3, creadosUltimaSemana = 5,
    tasaFinalizacion = 60, horasPromedioCierre = 30.0, montoReferencial = 13_970
)

private val estadoEjemplo = PanelAdminUiState(
    cargando = false,
    metricas = metricasEjemplo,
    formatos = listOf(
        Formato(
            "1", "DJ-SIMPLE", "Declaración jurada simple", "Personal", "Declara bajo juramento un hecho personal.",
            listOf(CampoFormato("a", "Nombre", TipoCampo.TEXTO)), TipoFirma.entries.toSet(), 2_990
        )
    ),
    usuarios = listOf(
        UsuarioResumen("1", "Cliente Demo", "cliente.demo@notariax.test", Rol.CLIENTE, TipoCuenta.PERSONA),
        UsuarioResumen("2", "Empresa Demo SpA", "empresa.demo@notariax.test", Rol.CLIENTE, TipoCuenta.EMPRESA),
        UsuarioResumen("3", "Notario Demo", "notario.demo@notariax.test", Rol.NOTARIO, TipoCuenta.PERSONA)
    )
)

@Preview(name = "Panel admin oscuro", heightDp = 1500)
@Composable
private fun PreviewPanelAdminOscuro() = NotariaxmovilTheme(darkTheme = true) {
    ContenidoPanelAdmin(estadoEjemplo, AccionesPanelAdmin())
}

@Preview(name = "Panel admin usuarios claro", heightDp = 900)
@Composable
private fun PreviewPanelAdminUsuariosClaro() = NotariaxmovilTheme(darkTheme = false) {
    ContenidoPanelAdmin(estadoEjemplo.copy(pestana = PestanaAdmin.USUARIOS), AccionesPanelAdmin())
}
