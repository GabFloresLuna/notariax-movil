package cl.duoc.myapplication.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.booleanResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import cl.duoc.myapplication.R
import cl.duoc.myapplication.ui.theme.Dimens
import cl.duoc.myapplication.ui.theme.NotariaxmovilTheme

/** true si la app instalada es la versión demo (datos ficticios en el teléfono, sin servidor). */
@Composable
fun esVersionDemo(): Boolean = booleanResource(R.bool.es_version_demo)

/**
 * Etiqueta que deja claro que la app abierta es la versión demo, para no confundirla con la
 * conectada al servidor (por ejemplo, en una presentación). La pantalla decide si mostrarla.
 */
@Composable
fun NxEtiquetaDemo(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.semantics(mergeDescendants = true) {},
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Dimens.EspacioM, vertical = Dimens.EspacioS),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.EspacioS)
        ) {
            Icon(imageVector = Icons.Filled.Science, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(text = "VERSIÓN DEMO", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Text(text = "· datos ficticios", style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 160)
@Composable
private fun PreviewNxEtiquetaDemo() {
    Column {
        listOf(true, false).forEach { oscuro ->
            NotariaxmovilTheme(darkTheme = oscuro) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    NxEtiquetaDemo(modifier = Modifier.padding(Dimens.EspacioM))
                }
            }
        }
    }
}
