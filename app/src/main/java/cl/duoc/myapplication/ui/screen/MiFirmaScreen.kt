package cl.duoc.myapplication.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.myapplication.di.AppViewModelProvider
import cl.duoc.myapplication.domain.ColorTinta
import cl.duoc.myapplication.domain.FirmaDibujada
import cl.duoc.myapplication.domain.PuntoFirma
import cl.duoc.myapplication.model.SimpleSignatureUiState
import cl.duoc.myapplication.ui.components.AppHeader
import cl.duoc.myapplication.ui.components.ConfirmDialog
import cl.duoc.myapplication.ui.components.LoadingSkeleton
import cl.duoc.myapplication.ui.components.NxFirmaDibujada
import cl.duoc.myapplication.ui.components.NxLienzoFirma
import cl.duoc.myapplication.ui.components.NxPrimaryButton
import cl.duoc.myapplication.ui.components.NxSecondaryButton
import cl.duoc.myapplication.ui.components.NxTextButton
import cl.duoc.myapplication.ui.components.PantallaProtegida
import cl.duoc.myapplication.ui.components.SimulationBanner
import cl.duoc.myapplication.ui.theme.ColoresFirma
import cl.duoc.myapplication.ui.theme.Dimens
import cl.duoc.myapplication.ui.theme.NotariaxmovilTheme
import cl.duoc.myapplication.viewmodel.MiFirmaUiState
import cl.duoc.myapplication.viewmodel.MiFirmaViewModel
import cl.duoc.myapplication.viewmodel.SimpleSignatureViewModel

/**
 * F9-T1: "Mi firma". El usuario dibuja su firma una vez y queda guardada en su perfil (solo en
 * este teléfono) para ponerla con un toque cuando firme un trámite. Se puede cambiar o borrar.
 *
 * @param onListo si no es null (al terminar el registro), muestra "Listo" para seguir.
 */
@Composable
fun MiFirmaScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    onListo: (() -> Unit)? = null,
    viewModel: MiFirmaViewModel = viewModel(factory = AppViewModelProvider.Factory),
    dibujo: SimpleSignatureViewModel = viewModel()
) {
    PantallaProtegida()
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    val estadoDibujo by dibujo.uiState.collectAsStateWithLifecycle()
    var editando by rememberSaveable { mutableStateOf(false) }
    var confirmarBorrado by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(estado.mensaje) {
        estado.mensaje?.let {
            editando = false
            dibujo.onLimpiarClick()
            snackbar.showSnackbar(it)
            viewModel.onMensajeMostrado()
        }
    }

    if (confirmarBorrado) {
        ConfirmDialog(
            titulo = "¿Borrar tu firma?",
            mensaje = "Tendrás que dibujarla de nuevo en tu próximo trámite. Los trámites que ya firmaste no cambian.",
            textoConfirmar = "Borrar",
            destructivo = true,
            onConfirmar = { confirmarBorrado = false; viewModel.onBorrar() },
            onCancelar = { confirmarBorrado = false }
        )
    }

    Scaffold(
        topBar = { AppHeader(title = "Mi firma", onBackClick = onNavigateBack) },
        snackbarHost = { SnackbarHost(snackbar) },
        modifier = modifier
    ) { relleno ->
        ContenidoMiFirma(
            estado = estado,
            dibujo = estadoDibujo,
            editando = editando || estado.guardada == null,
            modifier = Modifier.padding(relleno),
            acciones = AccionesMiFirma(
                onTamano = dibujo::onTamanoLienzo,
                onTrazoIniciado = dibujo::onTrazoIniciado,
                onTrazoContinuado = dibujo::onTrazoContinuado,
                onDeshacer = dibujo::onDeshacer,
                onLimpiar = dibujo::onLimpiarClick,
                onTinta = dibujo::onTinta,
                onGuardar = { dibujo.firmaValida()?.let(viewModel::onGuardar) },
                onCambiar = { editando = true },
                onCancelar = { editando = false; dibujo.onLimpiarClick() },
                onBorrar = { confirmarBorrado = true },
                onListo = onListo
            )
        )
    }
}

private class AccionesMiFirma(
    val onTamano: (Float, Float) -> Unit,
    val onTrazoIniciado: (Offset) -> Unit,
    val onTrazoContinuado: (Offset) -> Unit,
    val onDeshacer: () -> Unit,
    val onLimpiar: () -> Unit,
    val onTinta: (ColorTinta) -> Unit,
    val onGuardar: () -> Unit,
    val onCambiar: () -> Unit,
    val onCancelar: () -> Unit,
    val onBorrar: () -> Unit,
    val onListo: (() -> Unit)?
)

@Composable
private fun ContenidoMiFirma(
    estado: MiFirmaUiState,
    dibujo: SimpleSignatureUiState,
    editando: Boolean,
    acciones: AccionesMiFirma,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Dimens.EspacioM),
        verticalArrangement = Arrangement.spacedBy(Dimens.EspacioM)
    ) {
        SimulationBanner(texto = "Simulación — MVP académico · tu firma se guarda solo en este teléfono")
        Text(
            "Dibuja tu firma una vez y úsala con un toque cada vez que firmes un trámite. " +
                "Queda asociada a tu cuenta y no se envía a nadie hasta que firmes.",
            style = MaterialTheme.typography.bodyLarge
        )

        when {
            estado.cargando -> LoadingSkeleton(tarjetas = 1)
            !editando && estado.guardada != null -> FirmaGuardada(estado.guardada, acciones)
            else -> EditorFirma(estado, dibujo, acciones)
        }

        estado.error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }

        acciones.onListo?.let { listo ->
            NxTextButton(
                text = if (estado.guardada == null) "Lo haré después" else "Listo, ir al inicio",
                onClick = listo,
                icon = Icons.Filled.Check
            )
        }
    }
}

@Composable
private fun FirmaGuardada(firma: FirmaDibujada, acciones: AccionesMiFirma, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Dimens.EspacioM)) {
        Text("Tu firma guardada", style = MaterialTheme.typography.titleMedium)
        Box(
            Modifier
                .fillMaxWidth()
                .background(ColoresFirma.papel)
                .border(1.dp, MaterialTheme.colorScheme.outline)
                .padding(Dimens.EspacioL),
            contentAlignment = Alignment.Center
        ) {
            NxFirmaDibujada(firma, Modifier.fillMaxWidth(0.8f), descripcion = "Tu firma guardada")
        }
        NxPrimaryButton(text = "Cambiar mi firma", onClick = acciones.onCambiar, icon = Icons.Filled.Edit)
        NxSecondaryButton(text = "Borrar mi firma", onClick = acciones.onBorrar, icon = Icons.Filled.DeleteOutline)
    }
}

@Composable
private fun EditorFirma(estado: MiFirmaUiState, dibujo: SimpleSignatureUiState, acciones: AccionesMiFirma, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Dimens.EspacioM)) {
        Text("Dibuja tu firma con el dedo sobre la línea.", style = MaterialTheme.typography.titleMedium)
        NxLienzoFirma(
            trazos = dibujo.trazos,
            grosor = dibujo.grosor,
            tinta = dibujo.tinta,
            onTamano = acciones.onTamano,
            onTrazoIniciado = acciones.onTrazoIniciado,
            onTrazoContinuado = acciones.onTrazoContinuado
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
            IconButton(onClick = acciones.onDeshacer, enabled = dibujo.hayTrazos) {
                Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Deshacer el último trazo")
            }
            IconButton(onClick = acciones.onLimpiar, enabled = dibujo.hayTrazos) {
                Icon(Icons.Filled.DeleteSweep, contentDescription = "Limpiar la firma")
            }
            ColorTinta.entries.forEach { tinta ->
                FilterChip(
                    selected = dibujo.tinta == tinta,
                    onClick = { acciones.onTinta(tinta) },
                    label = { Text(tinta.etiqueta) },
                    leadingIcon = { Box(Modifier.size(14.dp).clip(CircleShape).background(ColoresFirma.tinta(tinta))) }
                )
            }
        }
        dibujo.errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
        NxPrimaryButton(
            text = "Guardar mi firma",
            onClick = acciones.onGuardar,
            isLoading = estado.guardando,
            enabled = dibujo.hayTrazos && !estado.guardando,
            icon = Icons.Filled.Save
        )
        if (estado.guardada != null) NxSecondaryButton(text = "Cancelar", onClick = acciones.onCancelar)
    }
}

private val accionesDeMuestra = AccionesMiFirma({ _, _ -> }, {}, {}, {}, {}, {}, {}, {}, {}, {}, null)

private val firmaDeMuestra = FirmaDibujada(
    trazos = listOf(listOf(PuntoFirma(0.1f, 0.7f), PuntoFirma(0.3f, 0.3f), PuntoFirma(0.5f, 0.7f), PuntoFirma(0.8f, 0.35f))),
    proporcion = 2.5f,
    tinta = ColorTinta.AZUL
)

@Preview(name = "Mi firma guardada claro", heightDp = 800)
@Composable
private fun PreviewMiFirmaClaro() = NotariaxmovilTheme(darkTheme = false) {
    ContenidoMiFirma(MiFirmaUiState(cargando = false, guardada = firmaDeMuestra), SimpleSignatureUiState(), false, accionesDeMuestra)
}

@Preview(name = "Mi firma nueva oscuro", heightDp = 800)
@Composable
private fun PreviewMiFirmaOscuro() = NotariaxmovilTheme(darkTheme = true) {
    ContenidoMiFirma(MiFirmaUiState(cargando = false), SimpleSignatureUiState(), true, accionesDeMuestra)
}
