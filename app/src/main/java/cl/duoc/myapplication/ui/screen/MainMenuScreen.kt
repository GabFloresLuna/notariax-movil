package cl.duoc.myapplication.ui.screen

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.myapplication.R
import cl.duoc.myapplication.di.AppViewModelProvider
import cl.duoc.myapplication.domain.BorradorAsistente
import cl.duoc.myapplication.domain.GrupoTramites
import cl.duoc.myapplication.domain.PasoAsistente
import cl.duoc.myapplication.domain.ResumenInicio
import cl.duoc.myapplication.model.Documento
import cl.duoc.myapplication.model.MainMenuUiState
import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.model.Rol
import cl.duoc.myapplication.model.TipoFirma
import cl.duoc.myapplication.ui.components.ConfirmDialog
import cl.duoc.myapplication.ui.components.EmptyState
import cl.duoc.myapplication.ui.components.ErrorState
import cl.duoc.myapplication.ui.components.LoadingSkeleton
import cl.duoc.myapplication.ui.components.NxBottomBar
import cl.duoc.myapplication.ui.components.NxCard
import cl.duoc.myapplication.ui.components.NxPrimaryButton
import cl.duoc.myapplication.ui.components.NxTextButton
import cl.duoc.myapplication.ui.components.NxTopBar
import cl.duoc.myapplication.ui.components.PestanaCliente
import cl.duoc.myapplication.ui.components.ProcedureCard
import cl.duoc.myapplication.ui.components.StatusChip
import cl.duoc.myapplication.ui.components.elementoCompartido
import cl.duoc.myapplication.ui.theme.Dimens
import cl.duoc.myapplication.ui.theme.NotariaxmovilTheme
import cl.duoc.myapplication.ui.theme.NxTheme
import cl.duoc.myapplication.viewmodel.MainViewModel

/**
 * Inicio (dashboard) del cliente: saludo, lo que requiere su atención, contadores,
 * accesos rápidos y últimos trámites. Lleva la barra inferior de pestañas.
 */
@Composable
fun mainMenuScreen(
    viewModel: MainViewModel = viewModel(factory = AppViewModelProvider.Factory),
    onNavigateToLoginScreen: () -> Unit = {},
    onNuevoTramite: () -> Unit = {},
    onMisTramites: () -> Unit = {},
    onMisTramitesGrupo: (GrupoTramites) -> Unit = {},
    onVerificar: () -> Unit = {},
    onFormatos: () -> Unit = {},
    onPerfil: () -> Unit = {},
    onAbrirTramite: (String) -> Unit = {},
    onRevisarTramite: (String) -> Unit = {}, // F5-T3: el notario abre la revisión
    onVerDocumento: (Documento) -> Unit = {} // F7-T5: desde la revisión al lado de la bandeja
) {
    val uiState = viewModel.uiState.collectAsStateWithLifecycle().value

    // Se recarga cada vez que se vuelve al inicio, así los contadores quedan al día
    LaunchedEffect(Unit) { viewModel.cargarSesion() }

    // La app exige sesión: sin ella (o al cerrarla) se vuelve al login
    val irAlLogin by rememberUpdatedState(onNavigateToLoginScreen)
    LaunchedEffect(uiState.sinSesion) { if (uiState.sinSesion) irAlLogin() }

    // F5-T1: cada rol tiene su propio inicio
    if (uiState.estaLogueado) {
        when (uiState.rol) {
            Rol.NOTARIO -> return BandejaNotarioAdaptativa( // F7-T5: lista y detalle en pantallas anchas
                onPerfil = onPerfil,
                onRevisarTramite = onRevisarTramite,
                onVerDocumento = onVerDocumento
            )
            Rol.ADMIN -> return PanelAdminScreen(onPerfil = onPerfil) // F5-T4
            else -> Unit
        }
    }

    InicioContenido(
        estado = uiState,
        onIniciarSesion = onNavigateToLoginScreen,
        onCerrarSesion = viewModel::onLogoutClick,
        onReintentar = viewModel::cargarSesion,
        onNuevoTramite = onNuevoTramite,
        onMisTramites = onMisTramites,
        onMisTramitesGrupo = onMisTramitesGrupo,
        onVerificar = onVerificar,
        onFormatos = onFormatos,
        onAbrirTramite = onAbrirTramite,
        onPestana = { pestana ->
            when (pestana) {
                PestanaCliente.INICIO -> Unit
                PestanaCliente.MIS_TRAMITES -> onMisTramites()
                PestanaCliente.NUEVO -> onNuevoTramite()
                PestanaCliente.VERIFICAR -> onVerificar()
                PestanaCliente.PERFIL -> onPerfil()
            }
        }
    )
}

@Composable
private fun InicioContenido(
    estado: MainMenuUiState,
    onIniciarSesion: () -> Unit,
    onCerrarSesion: () -> Unit,
    onReintentar: () -> Unit,
    onNuevoTramite: () -> Unit,
    onMisTramites: () -> Unit,
    onMisTramitesGrupo: (GrupoTramites) -> Unit,
    onVerificar: () -> Unit,
    onFormatos: () -> Unit,
    onAbrirTramite: (String) -> Unit,
    onPestana: (PestanaCliente) -> Unit
) {
    Scaffold(
        topBar = {
            NxTopBar(
                title = "NotariaX",
                actions = {
                    MenuDePerfil(
                        estado = estado,
                        onIniciarSesion = onIniciarSesion,
                        onCerrarSesion = onCerrarSesion
                    )
                }
            )
        },
        bottomBar = { NxBottomBar(seleccionada = PestanaCliente.INICIO, onSeleccionar = onPestana) }
    ) { padding ->
        val modificador = Modifier
            .padding(padding)
            .fillMaxSize()
        when {
            // Solo se ve un instante, mientras se abre el login
            !estado.estaLogueado -> SinSesion(onIniciarSesion = onIniciarSesion, modifier = modificador)

            estado.isLoading -> LoadingSkeleton(
                modifier = modificador.padding(Dimens.EspacioM),
                tarjetas = 3
            )

            estado.errorMessage != null -> Box(modificador, contentAlignment = Alignment.Center) {
                ErrorState(mensaje = estado.errorMessage, onReintentar = onReintentar)
            }

            estado.resumen.total == 0 -> Column(modificador) {
                Saludo(nombre = estado.nombreUsuario, modifier = Modifier.padding(Dimens.EspacioM))
                CuentaYTramites(
                    onCuenta = { onPestana(PestanaCliente.PERFIL) },
                    onTramites = onNuevoTramite,
                    modifier = Modifier.padding(start = Dimens.EspacioM, end = Dimens.EspacioM, bottom = Dimens.EspacioM)
                )
                estado.borradorPendiente?.let { borrador ->
                    TarjetaBorrador(borrador, onContinuar = onNuevoTramite, modifier = Modifier.padding(horizontal = Dimens.EspacioM))
                }
                EmptyState(
                    icono = Icons.Filled.Description,
                    titulo = "Aún no tienes trámites",
                    mensaje = "Crea tu primer trámite notarial digital: elige un formato o sube tus documentos y fírmalo desde el teléfono.",
                    textoAccion = "Crear mi primer trámite",
                    onAccion = onNuevoTramite,
                    modifier = Modifier.weight(1f)
                )
            }

            else -> Panel(
                estado = estado,
                onNuevoTramite = onNuevoTramite,
                onMisTramites = onMisTramites,
                onMisTramitesGrupo = onMisTramitesGrupo,
                onVerificar = onVerificar,
                onFormatos = onFormatos,
                onAbrirTramite = onAbrirTramite,
                onCuenta = { onPestana(PestanaCliente.PERFIL) },
                modifier = modificador
            )
        }
    }
}

@Composable
private fun Panel(
    estado: MainMenuUiState,
    onNuevoTramite: () -> Unit,
    onMisTramites: () -> Unit,
    onMisTramitesGrupo: (GrupoTramites) -> Unit,
    onVerificar: () -> Unit,
    onFormatos: () -> Unit,
    onAbrirTramite: (String) -> Unit,
    onCuenta: () -> Unit,
    modifier: Modifier = Modifier
) {
    val resumen = estado.resumen
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(Dimens.EspacioM),
        verticalArrangement = Arrangement.spacedBy(Dimens.EspacioM)
    ) {
        item(key = "saludo", contentType = "saludo") { Saludo(nombre = estado.nombreUsuario) }

        estado.aviso?.let { aviso ->
            item(key = "aviso", contentType = "aviso") {
                Text(
                    text = aviso,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // F3-T5: el trámite que quedó a medias en este teléfono va primero
        estado.borradorPendiente?.let { borrador ->
            item(key = "borrador", contentType = "borrador") { TarjetaBorrador(borrador, onContinuar = onNuevoTramite) }
        }

        if (resumen.requierenAtencion.isNotEmpty()) {
            item(key = "atencion", contentType = "atencion") {
                TarjetaAtencion(tramites = resumen.requierenAtencion, onAbrirTramite = onAbrirTramite)
            }
        }

        item(key = "contadores", contentType = "contadores") { Contadores(contadores = resumen.contadores, onClick = onMisTramitesGrupo) }

        item(key = "cuenta-y-tramites", contentType = "cuenta-y-tramites") {
            CuentaYTramites(onCuenta = onCuenta, onTramites = onNuevoTramite)
        }

        item(key = "accesos", contentType = "accesos") {
            AccesosRapidos(onNuevoTramite = onNuevoTramite, onVerificar = onVerificar, onFormatos = onFormatos)
        }

        item(key = "titulo-ultimos", contentType = "titulo-ultimos") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Titulo("Últimos trámites", modifier = Modifier.weight(1f))
                NxTextButton(text = "Ver todos", onClick = onMisTramites)
            }
        }

        items(resumen.ultimos, key = { "ultimo-${it.id}" }, contentType = { "tramite" }) { tramite ->
            ProcedureCard(
                procedure = tramite,
                onClick = { onAbrirTramite(tramite.id) },
                modifier = Modifier.elementoCompartido("tramite-${tramite.id}")
            )
        }
    }
}

@Composable
private fun Saludo(nombre: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Dimens.EspacioXs)) {
        Text(
            text = if (nombre.isBlank()) "Hola" else "Hola, $nombre",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            text = "Así van tus trámites notariales",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * F9-T3: separa las dos etapas que NotariaX vio confundidas: la cuenta (datos y firma) se
 * prepara una sola vez; los trámites se crean cada vez que se necesitan.
 */
@Composable
private fun CuentaYTramites(onCuenta: () -> Unit, onTramites: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Etapa(numero = 1, titulo = "Tu cuenta", frecuencia = "una vez", onClick = onCuenta, modifier = Modifier.weight(1f))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.outline,
            modifier = Modifier.padding(horizontal = Dimens.EspacioXs).size(18.dp)
        )
        Etapa(numero = 2, titulo = "Tus trámites", frecuencia = "cada vez", onClick = onTramites, modifier = Modifier.weight(1f))
    }
}

/** Una etapa de la franja: número dorado, nombre y cada cuánto se hace. Se puede tocar (≥ 48 dp). */
@Composable
private fun Etapa(numero: Int, titulo: String, frecuencia: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(role = Role.Button, onClickLabel = "Abrir $titulo", onClick = onClick)
            .padding(horizontal = Dimens.EspacioXs, vertical = Dimens.EspacioS),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.EspacioS)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = numero.toString(),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimary
            )
        }
        Column {
            Text(text = titulo, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(text = frecuencia, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun Titulo(texto: String, modifier: Modifier = Modifier) {
    Text(
        text = texto,
        style = MaterialTheme.typography.titleLarge,
        modifier = modifier.semantics { heading() }
    )
}

/** "Tienes un trámite sin terminar": lleva al asistente, que lo retoma en el paso donde quedó. */
@Composable
private fun TarjetaBorrador(borrador: BorradorAsistente, onContinuar: () -> Unit, modifier: Modifier = Modifier) {
    val nombre = borrador.formato?.nombre ?: "Trámite con documentos propios"
    NxCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(Dimens.EspacioM),
            verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.EspacioS)
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ) {
                    Icon(
                        imageVector = Icons.Filled.EditNote,
                        contentDescription = null,
                        modifier = Modifier
                            .padding(Dimens.EspacioS)
                            .size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Titulo("Tienes un trámite sin terminar")
                    Text(
                        text = "$nombre · paso ${borrador.paso.ordinal + 1} de ${PasoAsistente.entries.size} (${borrador.paso.corto})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            NxPrimaryButton(text = "Continuar", onClick = onContinuar, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun TarjetaAtencion(tramites: List<Procedure>, onAbrirTramite: (String) -> Unit) {
    val colores = NxTheme.estados.atencion
    NxCard {
        Column(modifier = Modifier.padding(Dimens.EspacioM)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.EspacioS)
            ) {
                Surface(shape = MaterialTheme.shapes.small, color = colores.contenedor, contentColor = colores.contenido) {
                    Icon(
                        imageVector = Icons.Filled.ReportProblem,
                        contentDescription = null,
                        modifier = Modifier
                            .padding(Dimens.EspacioS)
                            .size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Titulo("Requiere tu atención")
                    Text(
                        text = if (tramites.size == 1) "1 trámite espera una acción tuya"
                        else "${tramites.size} trámites esperan una acción tuya",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            tramites.take(MAX_ATENCION).forEachIndexed { indice, tramite ->
                if (indice > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                FilaAtencion(tramite = tramite, onClick = { onAbrirTramite(tramite.id) })
            }
        }
    }
}

@Composable
private fun FilaAtencion(tramite: Procedure, onClick: () -> Unit) {
    val accion = when (tramite.estado) {
        ProcedureStatus.OBSERVADO -> "Corrige lo que pidió el notario"
        ProcedureStatus.PENDIENTE_FIRMA ->
            if (tramite.mecanismoFirma.isNotBlank() && tramite.firmantes.isNotEmpty()) "Faltan otros firmantes" else "Falta tu firma"
        else -> ""
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.AreaTactilMinima)
            .clickable(onClickLabel = "Abrir trámite", role = Role.Button, onClick = onClick)
            .padding(vertical = Dimens.EspacioS),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.EspacioS)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = tramite.nombreCompleto,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = accion,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        StatusChip(estado = tramite.estado)
        Icon(
            imageVector = Icons.Filled.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun Contadores(contadores: Map<GrupoTramites, Int>, onClick: (GrupoTramites) -> Unit) {
    // Cuadrícula de 2 × 2 para que los números se lean bien aun con la fuente agrandada
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
        GrupoTramites.entries.chunked(2).forEach { fila ->
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
                fila.forEach { grupo ->
                    val cantidad = contadores[grupo] ?: 0
                    NxCard(onClick = { onClick(grupo) }, modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(Dimens.EspacioM)) {
                            Text(
                                text = cantidad.toString(),
                                style = MaterialTheme.typography.headlineMedium,
                                color = if (grupo == GrupoTramites.REQUIEREN_ACCION && cantidad > 0) {
                                    NxTheme.estados.atencion.contenido
                                } else {
                                    MaterialTheme.colorScheme.primary
                                }
                            )
                            Text(
                                text = grupo.etiqueta,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AccesosRapidos(onNuevoTramite: () -> Unit, onVerificar: () -> Unit, onFormatos: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
        Titulo("Accesos rápidos")
        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
            AccesoRapido("Nuevo trámite", Icons.Filled.AddCircle, onNuevoTramite, Modifier.weight(1f))
            AccesoRapido("Verificar documento", Icons.Filled.QrCodeScanner, onVerificar, Modifier.weight(1f))
            AccesoRapido("Formatos", Icons.Filled.FolderOpen, onFormatos, Modifier.weight(1f))
        }
    }
}

@Composable
private fun AccesoRapido(texto: String, icono: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier) {
    NxCard(onClick = onClick, modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.EspacioS + Dimens.EspacioXs),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Dimens.EspacioXs)
        ) {
            Icon(imageVector = icono, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(text = texto, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun MenuDePerfil(estado: MainMenuUiState, onIniciarSesion: () -> Unit, onCerrarSesion: () -> Unit) {
    var menuAbierto by remember { mutableStateOf(false) }
    var confirmarSalida by rememberSaveable { mutableStateOf(false) }

    Box {
        IconButton(onClick = { if (estado.estaLogueado) menuAbierto = true else onIniciarSesion() }) {
            Icon(
                imageVector = if (estado.estaLogueado) Icons.Filled.AccountCircle else Icons.AutoMirrored.Filled.Login,
                contentDescription = if (estado.estaLogueado) "Menú de la cuenta" else "Iniciar sesión"
            )
        }
        DropdownMenu(expanded = menuAbierto, onDismissRequest = { menuAbierto = false }) {
            DropdownMenuItem(text = { Text(estado.correoUsuario) }, onClick = {}, enabled = false)
            DropdownMenuItem(
                text = { Text("Cerrar sesión") },
                leadingIcon = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null) },
                onClick = {
                    menuAbierto = false
                    confirmarSalida = true
                }
            )
        }
    }

    if (confirmarSalida) {
        ConfirmDialog(
            titulo = "¿Cerrar sesión?",
            mensaje = "Tendrás que volver a ingresar tu correo y contraseña para ver tus trámites.",
            textoConfirmar = "Cerrar sesión",
            onConfirmar = {
                confirmarSalida = false
                onCerrarSesion()
            },
            onCancelar = { confirmarSalida = false }
        )
    }
}

@Composable
private fun SinSesion(onIniciarSesion: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(Dimens.EspacioL),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Dimens.EspacioM, Alignment.CenterVertically)
    ) {
        Image(
            painter = painterResource(id = R.drawable.logo_editado),
            contentDescription = "Logo NotariaX",
            modifier = Modifier.size(180.dp)
        )
        EmptyState(
            icono = Icons.AutoMirrored.Filled.Login,
            titulo = "Tus trámites, en un solo lugar",
            mensaje = "Inicia sesión o crea tu cuenta para crear trámites, firmarlos y seguir su estado.",
            textoAccion = "Iniciar sesión",
            onAccion = onIniciarSesion
        )
    }
}

private const val MAX_ATENCION = 3

// --- Vistas previas ---

private fun tramiteDemo(id: String, nombre: String, estado: ProcedureStatus) = Procedure(
    id = id, rut = "11.111.111-1", nombreCompleto = nombre, tipoPersona = "Persona natural",
    tipoFirma = TipoFirma.SIMPLE, estado = estado, creadoEn = 1_764_700_000_000L, documentosCargados = false
)

private val estadoDemo = MainMenuUiState(
    nombreUsuario = "Cliente Demo",
    correoUsuario = "cliente.demo@notariax.test",
    estaLogueado = true,
    resumen = ResumenInicio.desde(
        listOf(
            tramiteDemo("1", "Poder simple Demo", ProcedureStatus.OBSERVADO),
            tramiteDemo("2", "Contrato de arriendo Demo", ProcedureStatus.PENDIENTE_FIRMA),
            tramiteDemo("3", "Declaración jurada Demo", ProcedureStatus.EN_REVISION),
            tramiteDemo("4", "Finiquito Demo", ProcedureStatus.FINALIZADO)
        )
    )
)

@Composable
private fun PreviewInicio(estado: MainMenuUiState, oscuro: Boolean) {
    NotariaxmovilTheme(darkTheme = oscuro) {
        InicioContenido(
            estado = estado, onIniciarSesion = {}, onCerrarSesion = {}, onReintentar = {},
            onNuevoTramite = {}, onMisTramites = {}, onMisTramitesGrupo = {}, onVerificar = {}, onFormatos = {},
            onAbrirTramite = {}, onPestana = {}
        )
    }
}

@Preview(name = "Inicio oscuro", heightDp = 1100)
@Composable
private fun PreviewInicioOscuro() = PreviewInicio(estadoDemo, oscuro = true)

@Preview(name = "Inicio claro", heightDp = 1100)
@Composable
private fun PreviewInicioClaro() = PreviewInicio(estadoDemo, oscuro = false)

@Preview(name = "Inicio vacío oscuro")
@Composable
private fun PreviewInicioVacioOscuro() = PreviewInicio(estadoDemo.copy(resumen = ResumenInicio()), oscuro = true)

@Preview(name = "Inicio vacío claro")
@Composable
private fun PreviewInicioVacioClaro() = PreviewInicio(estadoDemo.copy(resumen = ResumenInicio()), oscuro = false)
