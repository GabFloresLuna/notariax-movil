package cl.duoc.myapplication.ui.components

import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Barra superior que usan las pantallas actuales. Delega en NxTopBar, que es la que hay que
 * usar en pantallas nuevas.
 */
@Composable
fun AppHeader(
    title: String,
    modifier: Modifier = Modifier,
    onBackClick: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    NxTopBar(title = title, modifier = modifier, onBackClick = onBackClick, actions = actions)
}
