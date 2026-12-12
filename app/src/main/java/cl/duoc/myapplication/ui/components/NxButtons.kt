package cl.duoc.myapplication.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import cl.duoc.myapplication.ui.theme.Dimens

// Botones de la marca. Mientras isLoading es true muestran un indicador y no responden al toque.

@Composable
private fun ContenidoDeBoton(texto: String, isLoading: Boolean, icono: ImageVector?) {
    if (isLoading) {
        CircularProgressIndicator(
            modifier = Modifier.size(20.dp),
            color = LocalContentColor.current,
            strokeWidth = 2.dp
        )
    } else {
        if (icono != null) {
            Icon(imageVector = icono, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
            Spacer(Modifier.size(ButtonDefaults.IconSpacing))
        }
        Text(text = texto, style = MaterialTheme.typography.labelLarge)
    }
}

/** Botón principal, dorado y sólido. */
@Composable
fun NxPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    enabled: Boolean = true,
    isLoading: Boolean = false,
    icon: ImageVector? = null
) {
    Button(
        onClick = { if (!isLoading) onClick() },
        modifier = modifier.heightIn(min = Dimens.AlturaBoton),
        enabled = enabled,
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ),
        contentPadding = PaddingValues(horizontal = Dimens.EspacioM, vertical = Dimens.EspacioS)
    ) {
        ContenidoDeBoton(text, isLoading, icon)
    }
}

/** Botón secundario, con contorno dorado. */
@Composable
fun NxSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    enabled: Boolean = true,
    isLoading: Boolean = false,
    icon: ImageVector? = null
) {
    OutlinedButton(
        onClick = { if (!isLoading) onClick() },
        modifier = modifier.heightIn(min = Dimens.AlturaBoton),
        enabled = enabled,
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
        border = BorderStroke(
            Dimens.AnchoBorde,
            if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        contentPadding = PaddingValues(horizontal = Dimens.EspacioM, vertical = Dimens.EspacioS)
    ) {
        ContenidoDeBoton(text, isLoading, icon)
    }
}

/** Botón de solo texto, para acciones de menor peso (ej: "Olvidé mi contraseña"). */
@Composable
fun NxTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    icon: ImageVector? = null
) {
    TextButton(
        onClick = { if (!isLoading) onClick() },
        modifier = modifier.heightIn(min = Dimens.AreaTactilMinima),
        enabled = enabled,
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary)
    ) {
        ContenidoDeBoton(text, isLoading, icon)
    }
}
