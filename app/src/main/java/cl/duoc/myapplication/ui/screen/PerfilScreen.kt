package cl.duoc.myapplication.ui.screen

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.myapplication.data.avisos.NotificacionesTramites
import cl.duoc.myapplication.di.AppViewModelProvider
import cl.duoc.myapplication.domain.AyudaNotariaX
import cl.duoc.myapplication.model.PerfilUsuario
import cl.duoc.myapplication.model.PreferenciaTema
import cl.duoc.myapplication.model.Rol
import cl.duoc.myapplication.model.TipoCuenta
import cl.duoc.myapplication.model.etiquetaPerfil
import cl.duoc.myapplication.ui.components.ConfirmDialog
import cl.duoc.myapplication.ui.components.LoadingSkeleton
import cl.duoc.myapplication.ui.components.NxBottomBar
import cl.duoc.myapplication.ui.components.NxCard
import cl.duoc.myapplication.ui.components.NxPrimaryButton
import cl.duoc.myapplication.ui.components.NxSeccionColapsable
import cl.duoc.myapplication.ui.components.NxSecondaryButton
import cl.duoc.myapplication.ui.components.NxTextButton
import cl.duoc.myapplication.ui.components.NxTopBar
import cl.duoc.myapplication.ui.components.PestanaCliente
import cl.duoc.myapplication.ui.components.SimulationBanner
import cl.duoc.myapplication.ui.theme.Dimens
import cl.duoc.myapplication.ui.theme.NotariaxmovilTheme
import cl.duoc.myapplication.viewmodel.PerfilEvento
import cl.duoc.myapplication.viewmodel.PerfilUiState
import cl.duoc.myapplication.viewmodel.PerfilViewModel

/** Acciones del perfil (por defecto no hacen nada: sirve para las vistas previas). */
data class AccionesPerfil(
    val onTema: (PreferenciaTema) -> Unit = {},
    val onNotificaciones: (Boolean) -> Unit = {},
    val onDesbloqueoBiometrico: (Boolean) -> Unit = {},
    val onPedirPermisoAvisos: () -> Unit = {},
    val onBuscarNovedades: () -> Unit = {},
    val onReintentar: () -> Unit = {},
    val onIniciarSesion: () -> Unit = {},
    val onContactar: () -> Unit = {},
    val onCerrarSesion: () -> Unit = {},
    // F9-T1: abrir "Mi firma"
    val onMiFirma: () -> Unit = {}
)

/**
 * Perfil (F3-T7): datos del usuario, preferencias (tema, notificaciones, desbloqueo biométrico
 * simulado), ayuda, contacto, "Acerca de" con el aviso del MVP y cierre de sesión con confirmación.
 */
@Composable
fun PerfilScreen(
    onPestana: (PestanaCliente) -> Unit,
    onIniciarSesion: () -> Unit,
    onSesionCerrada: () -> Unit,
    onNavigateBack: () -> Unit = {},
    onMiFirma: () -> Unit = {},
    viewModel: PerfilViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    val contexto = LocalContext.current
    var confirmarCierre by rememberSaveable { mutableStateOf(false) }

    // F6-T2: el permiso de notificaciones se pide aquí, al activar los avisos (no al abrir la app)
    val pedirPermiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        viewModel.onPermisoAvisos(!concedido)
        viewModel.onNotificaciones(concedido)
        if (!concedido) {
            Toast.makeText(contexto, "Sin el permiso no podemos avisarte. Puedes darlo en los ajustes del teléfono.", Toast.LENGTH_LONG).show()
        }
    }
    // Al volver de los ajustes del teléfono el permiso pudo cambiar
    LifecycleResumeEffect(Unit) {
        viewModel.onPermisoAvisos(NotificacionesTramites.necesitaPermiso(contexto))
        onPauseOrDispose { }
    }
    val solicitarPermiso = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) pedirPermiso.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    LaunchedEffect(Unit) {
        viewModel.eventos.collect { evento ->
            when (evento) {
                PerfilEvento.SesionCerrada -> onSesionCerrada()
            }
        }
    }

    if (confirmarCierre) {
        ConfirmDialog(
            titulo = "¿Cerrar sesión?",
            mensaje = "Tendrás que volver a ingresar tu correo y contraseña. Si tienes un trámite sin terminar en este teléfono, se borrará.",
            textoConfirmar = "Cerrar sesión",
            textoCancelar = "Volver",
            destructivo = true,
            onConfirmar = { confirmarCierre = false; viewModel.onCerrarSesion() },
            onCancelar = { confirmarCierre = false }
        )
    }

    val acciones = AccionesPerfil(
        onTema = viewModel::onTema,
        onNotificaciones = { activar ->
            if (activar && NotificacionesTramites.necesitaPermiso(contexto)) solicitarPermiso() else viewModel.onNotificaciones(activar)
        },
        onPedirPermisoAvisos = solicitarPermiso,
        onBuscarNovedades = viewModel::onBuscarNovedades,
        onDesbloqueoBiometrico = viewModel::onDesbloqueoBiometrico,
        onReintentar = viewModel::cargarPerfil,
        onIniciarSesion = onIniciarSesion,
        onContactar = {
            val correo = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${AyudaNotariaX.CORREO_CONTACTO}"))
                .putExtra(Intent.EXTRA_SUBJECT, "Consulta NotariaX Móvil (demo)")
            runCatching { contexto.startActivity(Intent.createChooser(correo, "Escribir a soporte")) }
        },
        onCerrarSesion = { confirmarCierre = true },
        onMiFirma = onMiFirma
    )

    // F5-T1: el notario y el admin no tienen las pestañas del cliente; vuelven a su inicio con la flecha
    val esCliente = estado.perfil?.rol?.let { it == Rol.CLIENTE } ?: true
    Scaffold(
        topBar = { NxTopBar(title = "Perfil", onBackClick = if (esCliente) null else onNavigateBack) },
        bottomBar = { if (esCliente) NxBottomBar(seleccionada = PestanaCliente.PERFIL, onSeleccionar = onPestana) }
    ) { relleno ->
        Box(Modifier.padding(relleno).fillMaxSize()) {
            ContenidoPerfil(estado = estado, version = versionDeLaApp(), acciones = acciones)
        }
    }
}

@Composable
private fun versionDeLaApp(): String {
    val contexto = LocalContext.current
    return runCatching { contexto.packageManager.getPackageInfo(contexto.packageName, 0).versionName }.getOrNull() ?: "—"
}

@Composable
private fun ContenidoPerfil(estado: PerfilUiState, version: String, acciones: AccionesPerfil) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Dimens.EspacioM),
        verticalArrangement = Arrangement.spacedBy(Dimens.EspacioM)
    ) {
        val perfil = estado.perfil
        when {
            estado.cargando && perfil == null -> LoadingSkeleton(tarjetas = 1)
            estado.sinSesion -> TarjetaSinSesion(acciones.onIniciarSesion)
            perfil != null -> TarjetaUsuario(perfil)
            else -> TarjetaError(estado.error ?: "No se pudo cargar tu perfil", acciones.onReintentar)
        }

        // F9-T1: la firma se guarda una vez en la cuenta y se reutiliza en cada trámite
        if (perfil != null && perfil.rol == Rol.CLIENTE) {
            NxCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(Dimens.EspacioM), verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
                    Text("Mi firma", style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                    Text(
                        "Guárdala una vez y úsala con un toque al firmar tus trámites.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    NxSecondaryButton(text = "Configurar mi firma", onClick = acciones.onMiFirma, icon = Icons.Filled.Draw)
                }
            }
        }

        NxSeccionColapsable(titulo = "Preferencias", icono = Icons.Filled.Tune) {
            Preferencias(estado, acciones)
        }

        NxSeccionColapsable(titulo = "Ayuda", icono = Icons.AutoMirrored.Filled.HelpOutline, abiertaAlInicio = false) {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.EspacioM)) {
                AyudaNotariaX.preguntas.forEach { pregunta ->
                    Column(verticalArrangement = Arrangement.spacedBy(Dimens.EspacioXs)) {
                        Text(pregunta.pregunta, style = MaterialTheme.typography.titleSmall)
                        Text(pregunta.respuesta, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        NxSeccionColapsable(titulo = "Contacto", icono = Icons.Filled.Email, abiertaAlInicio = false) {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
                Text("Correo: ${AyudaNotariaX.CORREO_CONTACTO}", style = MaterialTheme.typography.bodyMedium)
                Text(AyudaNotariaX.HORARIO_CONTACTO, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    "Contacto ficticio: esta demostración no responde consultas reales.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                NxTextButton(text = "Escribir un correo", onClick = acciones.onContactar, icon = Icons.Filled.Email)
            }
        }

        NxSeccionColapsable(titulo = "Acerca de", icono = Icons.Filled.Info, abiertaAlInicio = false) {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
                Text("NotariaX Móvil · versión $version", style = MaterialTheme.typography.titleSmall)
                SimulationBanner()
                Text(AyudaNotariaX.AVISO_MVP, style = MaterialTheme.typography.bodyMedium)
            }
        }

        if (!estado.sinSesion && perfil != null) {
            NxSecondaryButton(
                text = "Cerrar sesión",
                onClick = acciones.onCerrarSesion,
                isLoading = estado.cerrandoSesion,
                icon = Icons.AutoMirrored.Filled.Logout
            )
        }
    }
}

@Composable
private fun TarjetaUsuario(perfil: PerfilUsuario) {
    NxCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Dimens.EspacioM), verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimens.EspacioM)) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                        .semantics { contentDescription = "Avatar de ${perfil.nombreCompleto}" },
                    contentAlignment = Alignment.Center
                ) {
                    Text(perfil.iniciales, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onPrimary)
                }
                Column(Modifier.weight(1f)) {
                    Text(perfil.nombreCompleto, style = MaterialTheme.typography.titleLarge)
                    Text(perfil.correo, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            DatoPerfil("Tipo de cuenta", perfil.tipo.etiqueta)
            DatoPerfil("Rol", perfil.rol.etiquetaPerfil)
            if (perfil.rut.isNotBlank()) DatoPerfil(if (perfil.tipo == TipoCuenta.EMPRESA) "RUT de la empresa" else "RUT", perfil.rut)
        }
    }
}

@Composable
private fun DatoPerfil(etiqueta: String, valor: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(etiqueta, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(valor, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun TarjetaSinSesion(onIniciarSesion: () -> Unit) {
    NxCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Dimens.EspacioM), verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
            Text("No has iniciado sesión", style = MaterialTheme.typography.titleMedium)
            Text("Inicia sesión para ver tus datos y tus trámites.", style = MaterialTheme.typography.bodyMedium)
            NxPrimaryButton(text = "Iniciar sesión", onClick = onIniciarSesion, icon = Icons.Filled.Login)
        }
    }
}

@Composable
private fun TarjetaError(mensaje: String, onReintentar: () -> Unit) {
    NxCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Dimens.EspacioM), verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
            Text(mensaje, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
            NxTextButton(text = "Reintentar", onClick = onReintentar)
        }
    }
}

@Composable
private fun Preferencias(estado: PerfilUiState, acciones: AccionesPerfil) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
        Text("Tema", style = MaterialTheme.typography.titleSmall)
        val opciones = PreferenciaTema.entries
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            opciones.forEachIndexed { indice, tema ->
                SegmentedButton(
                    selected = estado.tema == tema,
                    onClick = { acciones.onTema(tema) },
                    shape = SegmentedButtonDefaults.itemShape(index = indice, count = opciones.size),
                    modifier = Modifier.heightIn(min = Dimens.AreaTactilMinima)
                ) { Text(tema.etiqueta) }
            }
        }

        FilaInterruptor(
            titulo = "Notificaciones",
            detalle = "Avisos cuando cambie el estado de tus trámites.",
            activo = estado.notificaciones,
            onCambio = acciones.onNotificaciones
        )
        if (estado.notificaciones) AvisosDeEstado(estado, acciones)
        FilaInterruptor(
            titulo = "Desbloqueo biométrico (simulado)",
            detalle = "Pide confirmar tu identidad al abrir la app. No se usa ni se guarda tu huella ni tu rostro.",
            activo = estado.desbloqueoBiometrico,
            onCambio = acciones.onDesbloqueoBiometrico
        )
        if (estado.desbloqueoBiometrico) SimulationBanner()
    }
}

/** F6-T2: permiso pendiente y revisión manual de novedades (útil para la demo). */
@Composable
private fun AvisosDeEstado(estado: PerfilUiState, acciones: AccionesPerfil) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.EspacioXs)) {
        if (estado.faltaPermisoAvisos) {
            Text(
                "El teléfono todavía no permite que NotariaX muestre notificaciones.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
            NxTextButton(text = "Permitir notificaciones", onClick = acciones.onPedirPermisoAvisos, icon = Icons.Filled.NotificationsActive)
        }
        if (estado.perfil?.rol == Rol.CLIENTE) {
            NxSecondaryButton(
                text = "Buscar novedades ahora",
                onClick = acciones.onBuscarNovedades,
                isLoading = estado.buscandoNovedades,
                icon = Icons.Filled.Refresh
            )
            Text(
                "También revisamos solos cada 15 minutos y al iniciar sesión.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        estado.mensajeNovedades?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        }
    }
}

@Composable
private fun FilaInterruptor(titulo: String, detalle: String, activo: Boolean, onCambio: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.AreaTactilMinima)
            .toggleable(value = activo, role = Role.Switch, onValueChange = onCambio),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.EspacioM)
    ) {
        Column(Modifier.weight(1f)) {
            Text(titulo, style = MaterialTheme.typography.bodyLarge)
            Text(detalle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = activo, onCheckedChange = null)
    }
}

// --- Vistas previas ---

private val perfilPreview = PerfilUsuario("Cliente", "Demo", "11111111-1", "cliente.demo@notariax.test", Rol.CLIENTE, TipoCuenta.PERSONA)

@Preview(name = "Perfil oscuro", heightDp = 1000)
@Composable
private fun PreviewPerfilOscuro() = NotariaxmovilTheme(darkTheme = true) {
    ContenidoPerfil(PerfilUiState(cargando = false, perfil = perfilPreview, desbloqueoBiometrico = true), "1.0-demo", AccionesPerfil())
}

@Preview(name = "Perfil claro (sin sesión)", heightDp = 1000)
@Composable
private fun PreviewPerfilClaro() = NotariaxmovilTheme(darkTheme = false) {
    ContenidoPerfil(PerfilUiState(cargando = false, sinSesion = true, tema = PreferenciaTema.CLARO), "1.0-demo", AccionesPerfil())
}
