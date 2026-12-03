package cl.duoc.myapplication.ui.screen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Construction
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import cl.duoc.myapplication.ui.components.EmptyState
import cl.duoc.myapplication.ui.components.NxBottomBar
import cl.duoc.myapplication.ui.components.NxTopBar
import cl.duoc.myapplication.ui.components.PestanaCliente
import cl.duoc.myapplication.ui.theme.NotariaxmovilTheme

/**
 * Pantalla provisional para secciones que aún no se construyen (Verificar, Perfil, Formatos).
 * Si se entrega [pestana], muestra la barra inferior con esa pestaña marcada.
 */
@Composable
fun ProximamenteScreen(
    titulo: String,
    mensaje: String,
    onNavigateBack: (() -> Unit)? = null,
    pestana: PestanaCliente? = null,
    onPestana: (PestanaCliente) -> Unit = {}
) {
    Scaffold(
        topBar = { NxTopBar(title = titulo, onBackClick = onNavigateBack) },
        bottomBar = {
            if (pestana != null) NxBottomBar(seleccionada = pestana, onSeleccionar = onPestana)
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            EmptyState(icono = Icons.Filled.Construction, titulo = "Muy pronto", mensaje = mensaje)
        }
    }
}

@Preview(name = "Próximamente oscuro")
@Composable
private fun PreviewProximamenteOscuro() = NotariaxmovilTheme(darkTheme = true) {
    ProximamenteScreen("Verificar", "Aquí podrás validar un documento con su código NX.", pestana = PestanaCliente.VERIFICAR)
}

@Preview(name = "Próximamente claro")
@Composable
private fun PreviewProximamenteClaro() = NotariaxmovilTheme(darkTheme = false) {
    ProximamenteScreen("Verificar", "Aquí podrás validar un documento con su código NX.", pestana = PestanaCliente.VERIFICAR)
}
