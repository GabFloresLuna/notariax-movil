package cl.duoc.myapplication.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.ui.theme.Dimens
import cl.duoc.myapplication.ui.theme.NxTheme
import cl.duoc.myapplication.ui.theme.ParDeColor

/** Chip genérico de estado: texto, colores y un ícono opcional (no depende solo del color). */
@Composable
fun StatusChip(
    texto: String,
    colores: ParDeColor,
    modifier: Modifier = Modifier,
    icono: ImageVector? = null
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = colores.contenedor,
        contentColor = colores.contenido
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Dimens.EspacioS + 4.dp, vertical = Dimens.EspacioXs + 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.EspacioXs + 2.dp)
        ) {
            if (icono != null) {
                Icon(imageVector = icono, contentDescription = null, modifier = Modifier.size(14.dp))
            }
            Text(text = texto, style = MaterialTheme.typography.labelMedium)
        }
    }
}

/** Chip del estado de un trámite. */
@Composable
fun StatusChip(estado: ProcedureStatus, modifier: Modifier = Modifier) {
    val colores = NxTheme.estados
    val (par, icono) = when (estado) {
        ProcedureStatus.PENDIENTE -> colores.pendiente to Icons.Filled.Schedule
        ProcedureStatus.EN_REVISION -> colores.enProceso to Icons.Filled.HourglassTop
        ProcedureStatus.APROBADO -> colores.exito to Icons.Filled.CheckCircle
        ProcedureStatus.RECHAZADO -> colores.peligro to Icons.Filled.Cancel
    }
    StatusChip(texto = estado.etiqueta(), colores = par, modifier = modifier, icono = icono)
}

fun ProcedureStatus.etiqueta(): String = when (this) {
    ProcedureStatus.PENDIENTE -> "Pendiente"
    ProcedureStatus.EN_REVISION -> "En revisión"
    ProcedureStatus.APROBADO -> "Aprobado"
    ProcedureStatus.RECHAZADO -> "Rechazado"
}
