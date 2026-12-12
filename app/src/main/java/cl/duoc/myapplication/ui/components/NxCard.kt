package cl.duoc.myapplication.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import cl.duoc.myapplication.ui.theme.Dimens

/** Tarjeta de la marca: superficie elevada con borde dorado suave. Si recibe onClick, es tocable. */
@Composable
fun NxCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colores = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    val borde = BorderStroke(Dimens.AnchoBorde, MaterialTheme.colorScheme.outlineVariant)
    val forma = MaterialTheme.shapes.large

    if (onClick != null) {
        Card(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = forma,
            colors = colores,
            border = borde,
            content = content
        )
    } else {
        Card(
            modifier = modifier.fillMaxWidth(),
            shape = forma,
            colors = colores,
            border = borde,
            content = content
        )
    }
}
