package cl.duoc.myapplication.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Tipos de botón disponibles para el diseño.
 */
enum class ButtonType {
    PRIMARY,   // Botón sólido (ej: "Login", "Iniciar")
    SECONDARY, // Botón con borde (ej: "Ver estado")
    TEXT       // Botón solo texto (ej: "Olvidé contraseña")
}

/**
 * Botón que usan las pantallas actuales. Delega en los botones de la marca (NxPrimaryButton,
 * NxSecondaryButton y NxTextButton), que son los que hay que usar en pantallas nuevas.
 */
@Composable
fun CustomButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    type: ButtonType = ButtonType.PRIMARY,
    isLoading: Boolean = false,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    when (type) {
        ButtonType.PRIMARY -> NxPrimaryButton(
            text = text, onClick = onClick, modifier = modifier.fillMaxWidth(),
            enabled = enabled, isLoading = isLoading, icon = icon
        )
        ButtonType.SECONDARY -> NxSecondaryButton(
            text = text, onClick = onClick, modifier = modifier.fillMaxWidth(),
            enabled = enabled, isLoading = isLoading, icon = icon
        )
        ButtonType.TEXT -> NxTextButton(
            text = text, onClick = onClick, modifier = modifier,
            enabled = enabled, isLoading = isLoading, icon = icon
        )
    }
}
