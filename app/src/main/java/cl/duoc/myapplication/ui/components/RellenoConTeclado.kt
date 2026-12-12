package cl.duoc.myapplication.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier

/**
 * Relleno del contenido de un `Scaffold` que además deja espacio al teclado.
 *
 * La app dibuja de borde a borde (`enableEdgeToEdge`), así que desde Android 15 el sistema ya no
 * achica la pantalla cuando aparece el teclado: si el contenido no se corre, el teclado tapa el
 * campo donde se escribe. Aquí se aplica el relleno del `Scaffold`, se marca como ya usado (para
 * no sumar dos veces la barra inferior) y se agrega solo lo que falta para quedar sobre el
 * teclado. Dentro de un contenedor con scroll, Compose mantiene a la vista el campo enfocado.
 */
fun Modifier.rellenoConTeclado(relleno: PaddingValues): Modifier =
    this
        .padding(relleno)
        .consumeWindowInsets(relleno)
        .imePadding()
