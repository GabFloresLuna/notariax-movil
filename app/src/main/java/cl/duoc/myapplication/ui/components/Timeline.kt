package cl.duoc.myapplication.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import cl.duoc.myapplication.ui.theme.Dimens

/** En qué punto está un evento de la línea de tiempo. */
enum class EstadoDeEvento { COMPLETADO, ACTUAL, PENDIENTE }

/** Un evento de la línea de tiempo (ej: "Enviado", "En revisión", con su fecha). */
data class EventoDeTimeline(
    val titulo: String,
    val detalle: String? = null,
    val fecha: String? = null,
    val estado: EstadoDeEvento = EstadoDeEvento.COMPLETADO
)

/** Línea de tiempo vertical para mostrar el historial de un trámite. */
@Composable
fun Timeline(
    eventos: List<EventoDeTimeline>,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        eventos.forEachIndexed { indice, evento ->
            val esUltimo = indice == eventos.lastIndex
            Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                Column(
                    modifier = Modifier
                        .width(24.dp)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Punto(evento.estado)
                    if (!esUltimo) {
                        Box(
                            Modifier
                                .width(2.dp)
                                .weight(1f)
                                .background(
                                    if (evento.estado == EstadoDeEvento.COMPLETADO) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    }
                                )
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = Dimens.EspacioS, bottom = if (esUltimo) 0.dp else Dimens.EspacioL),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = evento.titulo,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (evento.estado == EstadoDeEvento.PENDIENTE) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                    evento.detalle?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    evento.fecha?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Punto(estado: EstadoDeEvento) {
    val primario = MaterialTheme.colorScheme.primary
    val modificador = when (estado) {
        EstadoDeEvento.COMPLETADO -> Modifier.background(primario, CircleShape)
        EstadoDeEvento.ACTUAL ->
            Modifier
                .background(Color.Transparent, CircleShape)
                .border(3.dp, primario, CircleShape)
        EstadoDeEvento.PENDIENTE ->
            Modifier
                .border(Dimens.AnchoBorde, MaterialTheme.colorScheme.outline, CircleShape)
    }
    Box(modifier = Modifier.padding(vertical = 4.dp).size(14.dp).then(modificador))
}
