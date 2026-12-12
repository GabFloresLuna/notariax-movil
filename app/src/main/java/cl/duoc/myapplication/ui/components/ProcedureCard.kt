package cl.duoc.myapplication.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.ui.format.formatearFechaHora

/**
 * Tarjeta que resume un trámite: a quién pertenece, su tipo de firma,
 * cuántos documentos tiene y en qué estado está.
 * Se reutiliza en las pantallas de estado e historial.
 */
@Composable
fun ProcedureCard(
    procedure: Procedure,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    NxCard(modifier = modifier, onClick = onClick) {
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

            procedure.codigoVerificacion?.let { codigo ->
                Text(
                    text = "Código: $codigo",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Text(
                text = "RUT: ${procedure.rut}",
                style = MaterialTheme.typography.bodyMedium
            )

            Text(
                text = "${procedure.tipoPersona} · Firma ${procedure.tipoFirma.etiqueta.lowercase()}",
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
                    "Documentos: ${procedure.documentos.size} · Creado: ${formatearFechaHora(procedure.creadoEn)}"
                } else {
                    "Creado: ${formatearFechaHora(procedure.creadoEn)}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
