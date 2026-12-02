package cl.duoc.myapplication.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.ui.theme.NxTheme
import cl.duoc.myapplication.ui.theme.ParDeColor

/**
 * Tarjeta que resume un trámite: a quién pertenece, su tipo de firma,
 * cuántos documentos tiene y en qué estado está.
 * Se reutiliza en las pantallas de estado e historial.
 */
@Composable
fun ProcedureCard(
    procedure: Procedure,
    modifier: Modifier = Modifier
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = procedure.nombreCompleto,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                StatusChip(estado = procedure.estado)
            }

            Text(
                text = "RUT: ${procedure.rut}",
                style = MaterialTheme.typography.bodyMedium
            )

            Text(
                text = "${procedure.tipoPersona} · Firma ${procedure.tipoFirma.lowercase()}",
                style = MaterialTheme.typography.bodyMedium
            )

            if (procedure.mecanismoFirma.isNotBlank()) {
                Text(
                    text = "Mecanismo: ${procedure.mecanismoFirma}",
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Text(
                text = if (procedure.documentosCargados) {
                    "Documentos: ${procedure.documentos.size} · Creado: ${procedure.fechaCreacion}"
                } else {
                    "Creado: ${procedure.fechaCreacion}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StatusChip(estado: ProcedureStatus) {
    val colores = coloresDelEstado(estado)

    Surface(
        shape = RoundedCornerShape(50),
        color = colores.contenedor
    ) {
        Text(
            text = etiquetaDelEstado(estado),
            style = MaterialTheme.typography.labelMedium,
            color = colores.contenido,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
        )
    }
}

private fun etiquetaDelEstado(estado: ProcedureStatus): String {
    return when (estado) {
        ProcedureStatus.PENDIENTE -> "Pendiente"
        ProcedureStatus.EN_REVISION -> "En revisión"
        ProcedureStatus.APROBADO -> "Aprobado"
        ProcedureStatus.RECHAZADO -> "Rechazado"
    }
}

@Composable
private fun coloresDelEstado(estado: ProcedureStatus): ParDeColor {
    val colores = NxTheme.estados
    return when (estado) {
        ProcedureStatus.PENDIENTE -> colores.pendiente
        ProcedureStatus.EN_REVISION -> colores.enProceso
        ProcedureStatus.APROBADO -> colores.exito
        ProcedureStatus.RECHAZADO -> colores.peligro
    }
}