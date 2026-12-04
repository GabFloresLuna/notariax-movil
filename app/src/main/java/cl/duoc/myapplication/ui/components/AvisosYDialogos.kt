package cl.duoc.myapplication.ui.components

import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import cl.duoc.myapplication.ui.theme.Dimens
import cl.duoc.myapplication.ui.theme.NxTheme

/** Aviso fijo que deja claro que lo que se ve es una simulación (exigencia del caso académico). */
@Composable
fun SimulationBanner(
    modifier: Modifier = Modifier,
    texto: String = "Simulación — MVP académico"
) {
    val colores = NxTheme.estados.pendiente
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = colores.contenedor,
        contentColor = colores.contenido
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Dimens.EspacioM, vertical = Dimens.EspacioS),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.EspacioS)
        ) {
            Icon(imageVector = Icons.Filled.Info, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(text = texto, style = MaterialTheme.typography.labelMedium)
        }
    }
}

/**
 * Diálogo para confirmar una acción.
 *
 * @param destructivo Si es true, el botón de confirmar se pinta en rojo (ej: cancelar un trámite).
 */
@Composable
fun ConfirmDialog(
    titulo: String,
    mensaje: String,
    textoConfirmar: String,
    onConfirmar: () -> Unit,
    onCancelar: () -> Unit,
    textoCancelar: String = "Cancelar",
    destructivo: Boolean = false
) {
    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text(text = titulo, style = MaterialTheme.typography.titleLarge) },
        text = { Text(text = mensaje, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            TextButton(onClick = onConfirmar) {
                Text(
                    text = textoConfirmar,
                    color = if (destructivo) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onCancelar) { Text(text = textoCancelar) }
        },
        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        shape = MaterialTheme.shapes.large
    )
}

/** Una opción de la hoja de acciones. */
data class AccionDeHoja(
    val texto: String,
    val icono: ImageVector,
    val onClick: () -> Unit,
    val destructiva: Boolean = false
)

/** Contenido de la hoja de acciones (separado para poder previsualizarlo). */
@Composable
internal fun ContenidoDeHojaDeAcciones(
    titulo: String?,
    acciones: List<AccionDeHoja>,
    onElegida: (AccionDeHoja) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = Dimens.EspacioM)
    ) {
        if (titulo != null) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = Dimens.EspacioM, vertical = Dimens.EspacioS)
            )
        }
        acciones.forEach { accion ->
            val color = if (accion.destructiva) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
            ListItem(
                headlineContent = { Text(text = accion.texto, color = color) },
                leadingContent = { Icon(imageVector = accion.icono, contentDescription = null, tint = color) },
                modifier = Modifier.clickable(role = Role.Button) { onElegida(accion) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent)
            )
        }
    }
}

/** Hoja inferior con una lista de acciones (ej: ver detalle, cancelar, descargar). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HojaDeAcciones(
    acciones: List<AccionDeHoja>,
    onCerrar: () -> Unit,
    titulo: String? = null
) {
    ModalBottomSheet(
        onDismissRequest = onCerrar,
        containerColor = MaterialTheme.colorScheme.surfaceContainer
    ) {
        ContenidoDeHojaDeAcciones(titulo = titulo, acciones = acciones) { accion ->
            accion.onClick()
            onCerrar()
        }
    }
}
