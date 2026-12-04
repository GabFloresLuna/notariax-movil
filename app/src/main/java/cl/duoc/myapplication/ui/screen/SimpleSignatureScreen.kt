package cl.duoc.myapplication.ui.screen

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.myapplication.domain.ColorTinta
import cl.duoc.myapplication.domain.FirmaDibujada
import cl.duoc.myapplication.domain.GrosorTrazo
import cl.duoc.myapplication.domain.PuntoFirma
import cl.duoc.myapplication.model.MecanismoFirma
import cl.duoc.myapplication.model.SimpleSignatureUiState
import cl.duoc.myapplication.model.TipoFirma
import cl.duoc.myapplication.model.VistaPreviaFirma
import cl.duoc.myapplication.ui.components.AppHeader
import cl.duoc.myapplication.ui.components.NxDialogoExito
import cl.duoc.myapplication.ui.components.NxPrimaryButton
import cl.duoc.myapplication.ui.components.NxSecondaryButton
import cl.duoc.myapplication.ui.components.SimulationBanner
import cl.duoc.myapplication.ui.theme.ColoresFirma
import cl.duoc.myapplication.ui.theme.Dimens
import cl.duoc.myapplication.ui.theme.NotariaxmovilTheme
import cl.duoc.myapplication.viewmodel.NewProcedureViewModel
import cl.duoc.myapplication.viewmodel.SimpleSignatureViewModel

/**
 * Firma simple (F4-T1): se dibuja con el dedo sobre un "papel", con grosor y tinta a elección,
 * deshacer y limpiar, y una vista previa de cómo queda sobre la última página del documento.
 * Mientras se firma no se gira la pantalla (girar cambiaría el recuadro a mitad de la firma).
 */
@Composable
fun SimpleSignatureScreen(
    procedureViewModel: NewProcedureViewModel,
    viewModel: SimpleSignatureViewModel = viewModel(),
    onNavigateBack: () -> Unit,
    onProcedureCreated: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state = viewModel.uiState.collectAsStateWithLifecycle().value
    val procedureState = procedureViewModel.uiState.collectAsStateWithLifecycle().value
    // Firma que se está mostrando en la vista previa (para dibujarla encima de la página)
    var firmaEnVista by remember { mutableStateOf<FirmaDibujada?>(null) }

    BloquearRotacion()
    // F4-T3: la firma notariada usa esta misma pantalla después de validar la identidad
    val notariada = procedureState.tipoFirma == TipoFirma.NOTARIADA

    if (procedureState.isSuccess) {
        NxDialogoExito(
            titulo = "¡Trámite enviado!",
            mensaje = if (notariada) {
                "Tu trámite fue firmado con identidad verificada (simulada) y enviado al notario, que debe revisarlo antes de aprobarlo."
            } else {
                "Tu trámite fue firmado y enviado al notario para su revisión. Quedó en estado pendiente."
            },
            onAceptar = {
                procedureViewModel.onTramiteConfirmado()
                onProcedureCreated()
            }
        )
    }

    val firmar = {
        viewModel.firmaValida()?.let { procedureViewModel.onFirmaCompletada(MecanismoFirma.MANUSCRITA, it) }
    }

    procedureState.vistaPreviaFirma?.let { vista ->
        firmaEnVista?.let { firma ->
            DialogoVistaPrevia(
                vista = vista,
                firma = firma,
                enviando = procedureState.isLoading,
                onCerrar = procedureViewModel::onCerrarVistaPrevia,
                onFirmar = { procedureViewModel.onFirmaCompletada(MecanismoFirma.MANUSCRITA, firma) }
            )
        }
    }

    Scaffold(
        topBar = { AppHeader(title = if (notariada) "Firma notariada" else "Firma simple", onBackClick = onNavigateBack) },
        modifier = modifier
    ) { paddingValues ->
        ContenidoFirma(
            state = state,
            errorEnvio = procedureState.errorMessage,
            enviando = procedureState.isLoading,
            modifier = Modifier.padding(paddingValues),
            onTamano = viewModel::onTamanoLienzo,
            onTrazoIniciado = viewModel::onTrazoIniciado,
            onTrazoContinuado = viewModel::onTrazoContinuado,
            onDeshacer = viewModel::onDeshacer,
            onLimpiar = viewModel::onLimpiarClick,
            onGrosor = viewModel::onGrosor,
            onTinta = viewModel::onTinta,
            onVistaPrevia = {
                viewModel.firmaValida()?.let {
                    firmaEnVista = it
                    procedureViewModel.onVistaPreviaFirma(it)
                }
            },
            onFirmar = { firmar() }
        )
    }
}

@Composable
private fun ContenidoFirma(
    state: SimpleSignatureUiState,
    errorEnvio: String?,
    enviando: Boolean,
    modifier: Modifier,
    onTamano: (Float, Float) -> Unit,
    onTrazoIniciado: (Offset) -> Unit,
    onTrazoContinuado: (Offset) -> Unit,
    onDeshacer: () -> Unit,
    onLimpiar: () -> Unit,
    onGrosor: (GrosorTrazo) -> Unit,
    onTinta: (ColorTinta) -> Unit,
    onVistaPrevia: () -> Unit,
    onFirmar: () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Dimens.EspacioM),
        verticalArrangement = Arrangement.spacedBy(Dimens.EspacioM)
    ) {
        SimulationBanner()
        Text("Dibuja tu firma con el dedo sobre la línea.", style = MaterialTheme.typography.bodyLarge)

        LienzoFirma(state, onTamano, onTrazoIniciado, onTrazoContinuado)

        // Herramientas: deshacer, limpiar, grosor y tinta
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onDeshacer, enabled = state.hayTrazos) {
                Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Deshacer el último trazo")
            }
            IconButton(onClick = onLimpiar, enabled = state.hayTrazos) {
                Icon(Icons.Filled.DeleteSweep, contentDescription = "Limpiar la firma")
            }
            Text(
                if (state.hayTrazos) "Deshacer · Limpiar" else "Aún no has dibujado",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text("Grosor del trazo", style = MaterialTheme.typography.labelLarge)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
            GrosorTrazo.entries.forEach { grosor ->
                FilterChip(selected = state.grosor == grosor, onClick = { onGrosor(grosor) }, label = { Text(grosor.etiqueta) })
            }
        }
        Text("Color de la tinta", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
            ColorTinta.entries.forEach { tinta ->
                FilterChip(
                    selected = state.tinta == tinta,
                    onClick = { onTinta(tinta) },
                    label = { Text(tinta.etiqueta) },
                    leadingIcon = { Box(Modifier.size(14.dp).clip(CircleShape).background(ColoresFirma.tinta(tinta))) }
                )
            }
        }

        state.errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
        errorEnvio?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }

        NxSecondaryButton(text = "Vista previa en el documento", onClick = onVistaPrevia, enabled = state.hayTrazos && !enviando, icon = Icons.Filled.Visibility)
        NxPrimaryButton(text = "Firmar y enviar", onClick = onFirmar, isLoading = enviando, enabled = !enviando, icon = Icons.Filled.Draw)
    }
}

@Composable
private fun LienzoFirma(
    state: SimpleSignatureUiState,
    onTamano: (Float, Float) -> Unit,
    onTrazoIniciado: (Offset) -> Unit,
    onTrazoContinuado: (Offset) -> Unit
) {
    val tinta = ColoresFirma.tinta(state.tinta)
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(ColoresFirma.papel)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
            .semantics { contentDescription = "Recuadro para dibujar la firma" }
            .onSizeChanged { onTamano(it.width.toFloat(), it.height.toFloat()) }
            .pointerInput(Unit) {
                // Un toque sin arrastrar también cuenta (la validación decide si alcanza)
                detectTapGestures(onTap = { onTrazoIniciado(it) })
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { punto -> onTrazoIniciado(punto) },
                    onDrag = { cambio, _ ->
                        cambio.consume()
                        onTrazoContinuado(cambio.position)
                    }
                )
            }
    ) {
        // Guía: línea punteada y una "x" donde empezar
        val yLinea = size.height * 0.78f
        drawLine(
            ColoresFirma.guia, Offset(size.width * 0.08f, yLinea), Offset(size.width * 0.92f, yLinea),
            strokeWidth = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
        )
        val x = size.width * 0.08f
        drawLine(ColoresFirma.guia, Offset(x, yLinea - 28f), Offset(x + 20f, yLinea - 8f), strokeWidth = 3f)
        drawLine(ColoresFirma.guia, Offset(x + 20f, yLinea - 28f), Offset(x, yLinea - 8f), strokeWidth = 3f)

        val ancho = state.grosor.fraccionAlto * size.height
        state.trazos.forEach { trazo -> dibujarTrazo(trazo, tinta, ancho) }
    }
}

private fun DrawScope.dibujarTrazo(trazo: List<Offset>, color: androidx.compose.ui.graphics.Color, ancho: Float) {
    if (trazo.isEmpty()) return
    if (trazo.size == 1) {
        drawCircle(color, radius = ancho / 2, center = trazo[0])
        return
    }
    val camino = Path().apply {
        moveTo(trazo[0].x, trazo[0].y)
        trazo.drop(1).forEach { lineTo(it.x, it.y) }
    }
    drawPath(camino, color, style = Stroke(width = ancho, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/** Dibuja una firma en coordenadas relativas ocupando todo el espacio del modificador. */
@Composable
private fun FirmaEscalada(firma: FirmaDibujada, modifier: Modifier) {
    val tinta = ColoresFirma.tinta(firma.tinta)
    Canvas(modifier.aspectRatio(firma.proporcion)) {
        val ancho = firma.grosor.fraccionAlto * size.height
        firma.trazos.forEach { trazo ->
            dibujarTrazo(trazo.map { Offset(it.x * size.width, it.y * size.height) }, tinta, ancho)
        }
    }
}

@Composable
private fun DialogoVistaPrevia(
    vista: VistaPreviaFirma,
    firma: FirmaDibujada,
    enviando: Boolean,
    onCerrar: () -> Unit,
    onFirmar: () -> Unit
) {
    Dialog(onDismissRequest = { if (!enviando) onCerrar() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth().padding(Dimens.EspacioM)) {
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(Dimens.EspacioM),
                verticalArrangement = Arrangement.spacedBy(Dimens.EspacioM)
            ) {
                Text("Vista previa", style = MaterialTheme.typography.titleLarge)
                Text(
                    when {
                        vista.cargando -> "Preparando la vista previa…"
                        vista.nombreDocumento != null -> "Última página de «${vista.nombreDocumento}» con tu firma."
                        else -> "Tus documentos no son PDF: así se verá tu firma en la hoja de firmas."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                Box(
                    Modifier.fillMaxWidth().background(ColoresFirma.papel).border(1.dp, MaterialTheme.colorScheme.outline),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        vista.cargando -> CircularProgressIndicator(Modifier.padding(Dimens.EspacioXl))
                        vista.imagenPagina != null -> PaginaConFirma(vista.imagenPagina, if (vista.firmaIncluida) null else firma)
                        else -> HojaDeFirma(firma)
                    }
                }
                SimulationBanner(texto = "Documento ficticio — la firma solo se guarda en este trámite de prueba")
                NxPrimaryButton(text = "Firmar y enviar", onClick = onFirmar, isLoading = enviando, enabled = !vista.cargando && !enviando, icon = Icons.Filled.Draw)
                NxSecondaryButton(text = "Volver a la firma", onClick = onCerrar, enabled = !enviando)
            }
        }
    }
}

/** Imagen de la página; si [firma] no es null, se dibuja encima en la esquina inferior derecha. */
@Composable
private fun PaginaConFirma(ruta: String, firma: FirmaDibujada?) {
    val imagen = remember(ruta) { BitmapFactory.decodeFile(ruta)?.asImageBitmap() }
    if (imagen == null) {
        Text("No se pudo mostrar la página.", modifier = Modifier.padding(Dimens.EspacioL))
        return
    }
    Box {
        Image(
            bitmap = imagen,
            contentDescription = "Última página del documento con la firma",
            contentScale = ContentScale.FillWidth,
            modifier = Modifier.fillMaxWidth()
        )
        if (firma != null) {
            FirmaEscalada(
                firma,
                Modifier.align(Alignment.BottomEnd).padding(end = Dimens.EspacioL, bottom = Dimens.EspacioXl).fillMaxWidth(0.4f)
            )
        }
    }
}

/** Hoja simple con la línea de firma, para cuando no hay un PDF donde mostrarla. */
@Composable
private fun HojaDeFirma(firma: FirmaDibujada) {
    Column(Modifier.fillMaxWidth().padding(Dimens.EspacioL), horizontalAlignment = Alignment.CenterHorizontally) {
        FirmaEscalada(firma, Modifier.fillMaxWidth(0.6f))
        Box(Modifier.fillMaxWidth(0.7f).height(1.dp).background(ColoresFirma.guia))
        Text(
            "Firma del solicitante",
            style = MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.Center,
            color = ColoresFirma.tinta(ColorTinta.NEGRA)
        )
    }
}

/** No gira la pantalla mientras se firma; al salir vuelve a lo que tenía la actividad. */
@Composable
private fun BloquearRotacion() {
    val actividad = LocalContext.current.buscarActividad() ?: return
    DisposableEffect(actividad) {
        val anterior = actividad.requestedOrientation
        actividad.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LOCKED
        onDispose { actividad.requestedOrientation = anterior }
    }
}

private tailrec fun Context.buscarActividad(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.buscarActividad()
    else -> null
}

private val firmaEjemplo = FirmaDibujada(
    trazos = listOf(listOf(PuntoFirma(0.1f, 0.7f), PuntoFirma(0.3f, 0.3f), PuntoFirma(0.5f, 0.7f), PuntoFirma(0.8f, 0.35f))),
    proporcion = 2.5f,
    tinta = ColorTinta.AZUL
)

@Preview(name = "Firma simple oscuro", heightDp = 900)
@Composable
private fun PreviewFirmaOscuro() = NotariaxmovilTheme(darkTheme = true) {
    ContenidoFirma(
        SimpleSignatureUiState(trazos = listOf(listOf(Offset(40f, 150f), Offset(160f, 60f), Offset(300f, 150f)))),
        null, false, Modifier, { _, _ -> }, {}, {}, {}, {}, {}, {}, {}, {}
    )
}

@Preview(name = "Hoja de firma claro")
@Composable
private fun PreviewHojaClaro() = NotariaxmovilTheme(darkTheme = false) {
    Box(Modifier.background(ColoresFirma.papel)) { HojaDeFirma(firmaEjemplo) }
}
