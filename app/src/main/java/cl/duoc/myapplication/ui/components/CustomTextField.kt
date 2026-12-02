package cl.duoc.myapplication.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType

/**
 * Campo de texto que usan las pantallas actuales. Delega en NxTextField, que es el que hay que
 * usar en pantallas nuevas.
 */
@Composable
fun CustomTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    isPassword: Boolean = false,
    isError: Boolean = false,
    errorMessage: String? = null,
    leadingIcon: ImageVector? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    enabled: Boolean = true
) {
    NxTextField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        modifier = modifier,
        placeholder = placeholder,
        errorMessage = if (isError) errorMessage else null,
        isError = isError,
        leadingIcon = leadingIcon,
        isPassword = isPassword,
        keyboardType = keyboardType,
        singleLine = singleLine,
        enabled = enabled
    )
}
