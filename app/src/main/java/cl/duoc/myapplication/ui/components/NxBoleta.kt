package cl.duoc.myapplication.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import cl.duoc.myapplication.domain.BoletaSimulada
import cl.duoc.myapplication.domain.Checkout
import cl.duoc.myapplication.domain.formatearPesos
import cl.duoc.myapplication.model.TipoFirma
import cl.duoc.myapplication.ui.theme.Dimens
import cl.duoc.myapplication.ui.theme.NotariaxmovilTheme

/**
 * F6-T6: resumen de cobro tipo boleta, siempre con el aviso de simulación: no hay pagos reales.
 * [titulo] cambia según dónde se muestra ("Resumen de pago" antes de firmar, "Boleta" después).
 */
@Composable
fun NxBoleta(boleta: BoletaSimulada, modifier: Modifier = Modifier, titulo: String = "Resumen de pago") {
    NxCard(modifier.fillMaxWidth()) {
        Column(Modifier.padding(Dimens.EspacioM), verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
            Text(titulo, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            SimulationBanner()
            boleta.lineas.forEach { linea ->
                Fila(linea.concepto, if (linea.monto == 0) "Incluido" else formatearPesos(linea.monto))
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Fila("Neto", formatearPesos(boleta.neto), secundaria = true)
            Fila("IVA (${(Checkout.TASA_IVA * 100).toInt()} %)", formatearPesos(boleta.iva), secundaria = true)
            Fila("Total", formatearPesos(boleta.total), destacada = true)
            Text(
                "Precios de referencia. Es una simulación: no se realiza ningún cobro ni se piden datos de pago.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun Fila(concepto: String, monto: String, secundaria: Boolean = false, destacada: Boolean = false) {
    val estilo = when {
        destacada -> MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
        secundaria -> MaterialTheme.typography.bodySmall
        else -> MaterialTheme.typography.bodyMedium
    }
    val color = when {
        destacada -> MaterialTheme.colorScheme.primary
        secundaria -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.onSurface
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
        Text(concepto, style = estilo, color = color, modifier = Modifier.weight(1f))
        Text(monto, style = estilo, color = color, textAlign = TextAlign.End)
    }
}

@Preview(name = "Boleta · oscuro", showBackground = true)
@Composable
private fun BoletaOscuroPreview() {
    NotariaxmovilTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            NxBoleta(Checkout.boleta(TipoFirma.AVANZADA, "Poder simple"), Modifier.padding(Dimens.EspacioM))
        }
    }
}

@Preview(name = "Boleta · claro", showBackground = true)
@Composable
private fun BoletaClaroPreview() {
    NotariaxmovilTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            NxBoleta(Checkout.boleta(TipoFirma.SIMPLE), Modifier.padding(Dimens.EspacioM))
        }
    }
}
