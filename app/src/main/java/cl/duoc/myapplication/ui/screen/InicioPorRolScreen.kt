package cl.duoc.myapplication.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import cl.duoc.myapplication.ui.components.EmptyState
import cl.duoc.myapplication.ui.components.NxCard
import cl.duoc.myapplication.ui.components.NxSecondaryButton
import cl.duoc.myapplication.ui.components.NxTopBar
import cl.duoc.myapplication.ui.components.SimulationBanner
import cl.duoc.myapplication.ui.theme.Dimens
import cl.duoc.myapplication.ui.theme.NotariaxmovilTheme

/**
 * Inicio del notario (F5-T1). La bandeja de revisión llega en F5-T2; por ahora se ve su lugar
 * y el acceso al perfil.
 */
@Composable
fun InicioNotario(nombre: String, onPerfil: () -> Unit) {
    Scaffold(topBar = { NxTopBar(title = "Bandeja de revisión", actions = { BotonPerfil(onPerfil) }) }) { relleno ->
        Column(
            modifier = Modifier.padding(relleno).fillMaxSize().padding(Dimens.EspacioM),
            verticalArrangement = Arrangement.spacedBy(Dimens.EspacioM)
        ) {
            Text("Hola, $nombre", style = MaterialTheme.typography.headlineMedium)
            EmptyState(
                icono = Icons.Filled.Inbox,
                titulo = "Muy pronto",
                mensaje = "Aquí verás los trámites enviados por los clientes para revisarlos, aprobarlos u observarlos."
            )
        }
    }
}

/**
 * Inicio del administrador (F5-T1). El panel completo es opcional en el plan (F5-T4): por ahora
 * explica qué tendrá y deja ir al perfil, sin mostrar las pantallas del cliente.
 */
@Composable
fun InicioAdmin(nombre: String, onPerfil: () -> Unit) {
    Scaffold(topBar = { NxTopBar(title = "Administración", actions = { BotonPerfil(onPerfil) }) }) { relleno ->
        Column(
            modifier = Modifier
                .padding(relleno)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(Dimens.EspacioM),
            verticalArrangement = Arrangement.spacedBy(Dimens.EspacioM)
        ) {
            Text("Hola, $nombre", style = MaterialTheme.typography.headlineMedium)
            EmptyState(
                icono = Icons.Filled.AdminPanelSettings,
                titulo = "Panel de administración: próximamente",
                mensaje = "En esta versión del MVP el administrador no gestiona trámites. Más adelante verá el catálogo de formatos, los usuarios demo y métricas generales."
            )
            NxCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(Dimens.EspacioM), verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
                    Text("Cuentas de demostración", style = MaterialTheme.typography.titleMedium)
                    listOf(
                        "cliente.demo@notariax.test · Cliente (persona)",
                        "empresa.demo@notariax.test · Cliente (empresa)",
                        "notario.demo@notariax.test · Notario",
                        "admin.demo@notariax.test · Administrador"
                    ).forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
                    SimulationBanner(texto = "Datos ficticios — MVP académico")
                }
            }
            NxSecondaryButton(text = "Ir a mi perfil", onClick = onPerfil, icon = Icons.Filled.AccountCircle)
        }
    }
}

@Composable
private fun BotonPerfil(onPerfil: () -> Unit) {
    IconButton(onClick = onPerfil) {
        Icon(Icons.Filled.AccountCircle, contentDescription = "Mi perfil", tint = MaterialTheme.colorScheme.primary)
    }
}

@Preview(name = "Inicio notario oscuro")
@Composable
private fun PreviewInicioNotario() = NotariaxmovilTheme(darkTheme = true) { InicioNotario("Notario Demo", onPerfil = {}) }

@Preview(name = "Inicio admin claro", heightDp = 900)
@Composable
private fun PreviewInicioAdmin() = NotariaxmovilTheme(darkTheme = false) { InicioAdmin("Admin Demo", onPerfil = {}) }
