package cl.duoc.myapplication.ui.screen

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

/**
 * Botón de perfil de la barra superior, compartido por los inicios del notario (F5-T2) y del
 * administrador (F5-T4, [PanelAdminScreen]).
 */
@Composable
internal fun BotonPerfil(onPerfil: () -> Unit) {
    IconButton(onClick = onPerfil) {
        Icon(Icons.Filled.AccountCircle, contentDescription = "Mi perfil", tint = MaterialTheme.colorScheme.primary)
    }
}
