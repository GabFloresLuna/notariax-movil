package cl.duoc.myapplication.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import cl.duoc.myapplication.domain.MultiFirma
import cl.duoc.myapplication.model.Firmante
import cl.duoc.myapplication.ui.format.formatearFechaHora
import cl.duoc.myapplication.ui.theme.Dimens
import cl.duoc.myapplication.ui.theme.NotariaxmovilTheme

// F6-T4: componentes de la lista de firmantes de un trámite de empresa

/**
 * Un firmante con su estado: ícono (firmó / pendiente), nombre, correo y, a la derecha, una
 * [accion] opcional (quitarlo en el asistente, "Simular firma" en el detalle).
 */
@Composable
fun NxFilaFirmante(
    firmante: Firmante,
    modifier: Modifier = Modifier,
    accion: (@Composable () -> Unit)? = null
) {
    val estado = if (firmante.firmo) "firmó el ${formatearFechaHora(firmante.firmadoEn)}" else "pendiente de firma"
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.AreaTactilMinima),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.EspacioS)
    ) {
        Icon(
            imageVector = if (firmante.firmo) Icons.Filled.CheckCircle else Icons.Outlined.HourglassEmpty,
            contentDescription = null,
            tint = if (firmante.firmo) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
        // TalkBack lee el firmante en una sola frase
        Column(
            modifier = Modifier
                .weight(1f)
                .clearAndSetSemantics { contentDescription = "${firmante.nombre}, ${firmante.correo}, $estado" }
        ) {
            Text(firmante.nombre, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                firmante.correo,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                if (firmante.firmo) "Firmó el ${formatearFechaHora(firmante.firmadoEn)}" else "Pendiente de firma",
                style = MaterialTheme.typography.labelSmall,
                color = if (firmante.firmo) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        accion?.invoke()
    }
}

/** Barra y texto de avance: "1 de 2 firmantes firmaron". */
@Composable
fun NxProgresoFirmantes(firmantes: List<Firmante>, modifier: Modifier = Modifier) {
    if (firmantes.isEmpty()) return
    val firmaron = firmantes.count { it.firmo }
    val texto = MultiFirma.progreso(firmantes)
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Dimens.EspacioXs)) {
        Text(texto, style = MaterialTheme.typography.labelLarge)
        LinearProgressIndicator(
            progress = { firmaron.toFloat() / firmantes.size },
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = texto }
        )
    }
}

/** Botón para quitar un firmante de la lista (asistente). */
@Composable
fun NxQuitarFirmante(firmante: Firmante, onQuitar: () -> Unit) {
    IconButton(onClick = onQuitar) {
        Icon(Icons.Filled.Close, contentDescription = "Quitar a ${firmante.nombre}")
    }
}

private val firmantesPreview = listOf(
    Firmante("Socia Demo Uno", "socia.uno@notariax.test", firmadoEn = 1_796_300_000_000),
    Firmante("Socio Demo Dos", "socio.dos@notariax.test")
)

@Composable
private fun VistaPreviaFirmantes() {
    Column(Modifier.padding(Dimens.EspacioM), verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
        NxProgresoFirmantes(firmantesPreview)
        firmantesPreview.forEach { firmante ->
            NxFilaFirmante(firmante, accion = { NxQuitarFirmante(firmante) {} })
        }
    }
}

@Preview(name = "Firmantes · oscuro", showBackground = true)
@Composable
private fun FirmantesOscuroPreview() {
    NotariaxmovilTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) { VistaPreviaFirmantes() }
    }
}

@Preview(name = "Firmantes · claro", showBackground = true)
@Composable
private fun FirmantesClaroPreview() {
    NotariaxmovilTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) { VistaPreviaFirmantes() }
    }
}
