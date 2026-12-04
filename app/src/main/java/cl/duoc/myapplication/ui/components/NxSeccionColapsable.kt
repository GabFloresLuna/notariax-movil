package cl.duoc.myapplication.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import cl.duoc.myapplication.ui.theme.Dimens

/**
 * Tarjeta con un título que se toca para mostrar u ocultar su contenido.
 * Recuerda si estaba abierta al girar la pantalla. [resumen] se ve a la derecha del título (ej: "2").
 */
@Composable
fun NxSeccionColapsable(
    titulo: String,
    icono: ImageVector,
    modifier: Modifier = Modifier,
    abiertaAlInicio: Boolean = true,
    resumen: String? = null,
    contenido: @Composable () -> Unit
) {
    var abierta by rememberSaveable(titulo) { mutableStateOf(abiertaAlInicio) }
    val giro by animateFloatAsState(if (abierta) 180f else 0f, label = "flechaSeccion")

    NxCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .toggleable(value = abierta, role = Role.Button, onValueChange = { abierta = it })
                .padding(horizontal = Dimens.EspacioM, vertical = Dimens.EspacioS),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.EspacioS)
        ) {
            Icon(icono, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(titulo, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f).semantics { heading() })
            if (resumen != null) {
                Text(resumen, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(
                Icons.Filled.ExpandMore,
                contentDescription = if (abierta) "Ocultar $titulo" else "Mostrar $titulo",
                modifier = Modifier.rotate(giro)
            )
        }
        AnimatedVisibility(visible = abierta) {
            Column(
                modifier = Modifier.padding(start = Dimens.EspacioM, end = Dimens.EspacioM, bottom = Dimens.EspacioM),
                verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS)
            ) { contenido() }
        }
    }
}
