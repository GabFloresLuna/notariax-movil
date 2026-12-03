package cl.duoc.myapplication.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import cl.duoc.myapplication.ui.theme.NotariaxmovilTheme

/** Pestañas de la barra inferior del cliente. "Nuevo" abre el asistente en vez de una pestaña. */
enum class PestanaCliente(
    val etiqueta: String,
    val iconoActivo: ImageVector,
    val iconoInactivo: ImageVector
) {
    INICIO("Inicio", Icons.Filled.Home, Icons.Outlined.Home),
    MIS_TRAMITES("Mis trámites", Icons.Filled.Folder, Icons.Outlined.Folder),
    NUEVO("Nuevo", Icons.Filled.Add, Icons.Filled.Add),
    VERIFICAR("Verificar", Icons.Filled.QrCodeScanner, Icons.Outlined.QrCodeScanner),
    PERFIL("Perfil", Icons.Filled.Person, Icons.Outlined.Person)
}

/**
 * Barra de navegación inferior: Inicio · Mis trámites · Nuevo (+) · Verificar · Perfil.
 * El botón "Nuevo" se destaca con un círculo dorado.
 */
@Composable
fun NxBottomBar(
    seleccionada: PestanaCliente,
    onSeleccionar: (PestanaCliente) -> Unit,
    modifier: Modifier = Modifier
) {
    NavigationBar(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainer
    ) {
        PestanaCliente.entries.forEach { pestana ->
            val activa = pestana == seleccionada
            NavigationBarItem(
                selected = activa,
                onClick = { onSeleccionar(pestana) },
                icon = {
                    if (pestana == PestanaCliente.NUEVO) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = pestana.iconoActivo,
                                contentDescription = "Nuevo trámite",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    } else {
                        Icon(
                            imageVector = if (activa) pestana.iconoActivo else pestana.iconoInactivo,
                            contentDescription = null // la etiqueta ya lo describe
                        )
                    }
                },
                label = if (pestana == PestanaCliente.NUEVO) null else {
                    { Text(pestana.etiqueta, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 400, heightDp = 200)
@Composable
private fun PreviewNxBottomBar() {
    Column {
        listOf(true, false).forEach { oscuro ->
            NotariaxmovilTheme(darkTheme = oscuro) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    NxBottomBar(seleccionada = PestanaCliente.INICIO, onSeleccionar = {})
                }
            }
        }
    }
}
