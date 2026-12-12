package cl.duoc.myapplication.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import cl.duoc.myapplication.ui.theme.Dimens

/**
 * Indicador de pasos (stepper) de N pasos.
 *
 * @param pasos Nombres cortos de cada paso.
 * @param pasoActual Posición del paso en curso, partiendo en 0. Los anteriores se ven completados.
 */
@Composable
fun StepIndicator(
    pasos: List<String>,
    pasoActual: Int,
    modifier: Modifier = Modifier
) {
    val primario = MaterialTheme.colorScheme.primary
    val apagado = MaterialTheme.colorScheme.outlineVariant

    Row(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = "Paso ${pasoActual + 1} de ${pasos.size}: ${pasos.getOrElse(pasoActual) { "" }}"
            },
        verticalAlignment = Alignment.Top
    ) {
        pasos.forEachIndexed { indice, nombre ->
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Dimens.EspacioXs)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Tramo que une con el paso anterior (en el primero queda vacío para centrar)
                    if (indice == 0) {
                        Spacer(Modifier.weight(1f))
                    } else {
                        Box(
                            Modifier
                                .weight(1f)
                                .height(2.dp)
                                .background(if (indice <= pasoActual) primario else apagado)
                        )
                    }
                    CirculoDePaso(numero = indice + 1, completado = indice < pasoActual, actual = indice == pasoActual)
                    if (indice == pasos.lastIndex) {
                        Spacer(Modifier.weight(1f))
                    } else {
                        Box(
                            Modifier
                                .weight(1f)
                                .height(2.dp)
                                .background(if (indice < pasoActual) primario else apagado)
                        )
                    }
                }
                Text(
                    text = nombre,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (indice <= pasoActual) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun CirculoDePaso(numero: Int, completado: Boolean, actual: Boolean) {
    val primario = MaterialTheme.colorScheme.primary
    val colorContenedor = if (completado) primario else Color.Transparent
    val borde = when {
        completado -> null
        actual -> BorderStroke(2.dp, primario)
        else -> BorderStroke(Dimens.AnchoBorde, MaterialTheme.colorScheme.outline)
    }

    Surface(
        modifier = Modifier.size(28.dp),
        shape = CircleShape,
        color = colorContenedor,
        border = borde
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (completado) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onPrimary
                )
            } else {
                Text(
                    text = numero.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (actual) primario else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
