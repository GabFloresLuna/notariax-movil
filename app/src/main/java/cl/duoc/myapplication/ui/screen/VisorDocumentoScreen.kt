package cl.duoc.myapplication.ui.screen

import cl.duoc.myapplication.ui.components.PantallaProtegida
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.myapplication.di.AppViewModelProvider
import cl.duoc.myapplication.domain.ValidadorArchivos
import cl.duoc.myapplication.model.Documento
import cl.duoc.myapplication.ui.components.ErrorState
import cl.duoc.myapplication.ui.components.NxTopBar
import cl.duoc.myapplication.ui.theme.Dimens
import cl.duoc.myapplication.viewmodel.MARCA_DE_AGUA
import cl.duoc.myapplication.viewmodel.TipoVisor
import cl.duoc.myapplication.viewmodel.VisorDocumentoViewModel
import cl.duoc.myapplication.viewmodel.VisorUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Visor de PDF (PdfRenderer del sistema, sin librerías) e imágenes, con zoom de dos dedos,
 * doble toque para volver al tamaño normal y la marca de agua "DOCUMENTO FICTICIO — DEMO".
 */
@Composable
fun VisorDocumentoScreen(
    documento: Documento,
    onNavigateBack: () -> Unit,
    viewModel: VisorDocumentoViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    PantallaProtegida() // F7-T1: sin capturas en release
    LaunchedEffect(documento) { viewModel.abrir(documento) }
    val estado by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = { NxTopBar(title = documento.nombre, onBackClick = onNavigateBack) }
    ) { relleno ->
        Box(
            modifier = Modifier
                .padding(relleno)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            when (val actual = estado) {
                VisorUiState.Cargando -> CircularProgressIndicator(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .semantics { contentDescription = "Abriendo el documento" }
                )
                is VisorUiState.Error -> ErrorState(
                    mensaje = actual.mensaje,
                    onReintentar = viewModel::reintentar,
                    modifier = Modifier.align(Alignment.Center)
                )
                is VisorUiState.Listo -> {
                    if (actual.tipo == TipoVisor.PDF) VisorPdf(actual.archivo) else VisorImagen(actual.archivo)
                    MarcaDeAgua(Modifier.fillMaxSize())
                }
            }
        }
    }
}

// --- PDF ---

/** PdfRenderer abre una página a la vez y no es seguro entre hilos: todo pasa por [candado]. */
private class PaginasPdf(archivo: File) {
    private val candado = Any()
    private val descriptor = ParcelFileDescriptor.open(archivo, ParcelFileDescriptor.MODE_READ_ONLY)
    private val renderer = PdfRenderer(descriptor)
    private var cerrado = false

    /** Alto / ancho de cada página, para reservar su espacio antes de dibujarla. */
    val proporciones: List<Float> = synchronized(candado) {
        (0 until renderer.pageCount).map { indice ->
            renderer.openPage(indice).use { it.height.toFloat() / it.width }
        }
    }

    fun renderizar(indice: Int, anchoPx: Int): ImageBitmap? = synchronized(candado) {
        if (cerrado) return null
        renderer.openPage(indice).use { pagina ->
            val alto = (anchoPx * pagina.height.toFloat() / pagina.width).toInt()
            val mapa = Bitmap.createBitmap(anchoPx, alto, Bitmap.Config.ARGB_8888)
            mapa.eraseColor(android.graphics.Color.WHITE) // el papel es blanco en ambos temas
            pagina.render(mapa, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            mapa.asImageBitmap()
        }
    }

    fun cerrar() = synchronized(candado) {
        if (!cerrado) {
            cerrado = true
            renderer.close()
            descriptor.close()
        }
    }
}

@Composable
private fun VisorPdf(archivo: File) {
    val paginas = remember(archivo) { runCatching { PaginasPdf(archivo) }.getOrNull() }
    if (paginas == null) {
        ErrorState(mensaje = "El PDF está dañado o protegido y no se puede mostrar.", onReintentar = {})
        return
    }
    DisposableEffect(paginas) { onDispose { paginas.cerrar() } }

    val lista = rememberLazyListState()
    val alcance = rememberCoroutineScope()
    val total = paginas.proporciones.size
    val paginaActual by remember { derivedStateOf { lista.firstVisibleItemIndex + 1 } }

    Column(Modifier.fillMaxSize()) {
        BoxWithConstraints(Modifier.weight(1f)) {
            // Se dibuja al ancho de la pantalla (con tope, para no gastar memoria de más)
            val anchoPx = with(LocalDensity.current) { maxWidth.roundToPx() }.coerceAtMost(ANCHO_MAXIMO_PAGINA)
            ConZoom {
                LazyColumn(
                    state = lista,
                    contentPadding = PaddingValues(Dimens.EspacioS),
                    verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(count = total, key = { it }, contentType = { "pagina" }) { indice ->
                        PaginaPdf(paginas, indice, anchoPx, total)
                    }
                }
            }
        }

        // Navegación por páginas
        Surface(tonalElevation = 2.dp) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.EspacioS),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = { alcance.launch { lista.animateScrollToItem((paginaActual - 2).coerceAtLeast(0)) } },
                    enabled = paginaActual > 1
                ) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Página anterior") }
                Text("Página $paginaActual de $total", style = MaterialTheme.typography.labelLarge)
                IconButton(
                    onClick = { alcance.launch { lista.animateScrollToItem(paginaActual.coerceAtMost(total - 1)) } },
                    enabled = paginaActual < total
                ) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Página siguiente") }
            }
        }
    }
}

@Composable
private fun PaginaPdf(paginas: PaginasPdf, indice: Int, anchoPx: Int, total: Int) {
    // Cada página se dibuja fuera del hilo principal solo cuando aparece en pantalla
    val imagen by produceState<ImageBitmap?>(null, paginas, indice, anchoPx) {
        value = withContext(Dispatchers.IO) { paginas.renderizar(indice, anchoPx) }
    }
    val proporcion = paginas.proporciones[indice]
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f / proporcion)
            .background(MaterialTheme.colorScheme.surface)
            .semantics { contentDescription = "Página ${indice + 1} de $total" }
    ) {
        imagen?.let {
            Image(bitmap = it, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.FillWidth)
        } ?: CircularProgressIndicator(Modifier.align(Alignment.Center))
    }
}

// --- Imagen ---

@Composable
private fun VisorImagen(archivo: File) {
    val imagen by produceState<ImageBitmap?>(null, archivo) {
        value = withContext(Dispatchers.IO) {
            val limites = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(archivo.path, limites)
            val opciones = BitmapFactory.Options().apply {
                inSampleSize = ValidadorArchivos.factorDeReduccion(limites.outWidth, limites.outHeight)
            }
            BitmapFactory.decodeFile(archivo.path, opciones)?.asImageBitmap()
        }
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val actual = imagen
        if (actual == null) {
            CircularProgressIndicator()
        } else {
            ConZoom {
                Image(bitmap = actual, contentDescription = "Imagen del documento", modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
            }
        }
    }
}

// --- Zoom y marca de agua ---

/**
 * Zoom con dos dedos (1x a 4x) y arrastre cuando hay zoom; doble toque vuelve a 1x.
 * Con un dedo y sin zoom no intercepta nada, así la lista de páginas se desplaza normal.
 */
@Composable
private fun ConZoom(contenido: @Composable () -> Unit) {
    var escala by remember { mutableFloatStateOf(1f) }
    var desplazamiento by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = { escala = 1f; desplazamiento = Offset.Zero })
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    do {
                        val evento = awaitPointerEvent(PointerEventPass.Initial)
                        val varios = evento.changes.size > 1
                        if (varios || escala > 1f) {
                            escala = (escala * evento.calculateZoom()).coerceIn(1f, ZOOM_MAXIMO)
                            val limiteX = size.width * (escala - 1f) / 2f
                            val limiteY = size.height * (escala - 1f) / 2f
                            val nuevo = desplazamiento + evento.calculatePan()
                            desplazamiento = Offset(nuevo.x.coerceIn(-limiteX, limiteX), nuevo.y.coerceIn(-limiteY, limiteY))
                            if (escala == 1f) desplazamiento = Offset.Zero
                            evento.changes.forEach { if (it.positionChanged()) it.consume() }
                        }
                    } while (evento.changes.any { it.pressed })
                }
            }
            .graphicsLayer {
                scaleX = escala
                scaleY = escala
                translationX = desplazamiento.x
                translationY = desplazamiento.y
            }
    ) { contenido() }
}

@Composable
private fun MarcaDeAgua(modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.error.copy(alpha = 0.22f).toArgb()
    val tamanoTexto = with(LocalDensity.current) { 22.sp.toPx() }
    val pintura = remember(color, tamanoTexto) {
        Paint().apply {
            this.color = color
            textSize = tamanoTexto
            isFakeBoldText = true
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
        }
    }
    Canvas(modifier.semantics { contentDescription = "Marca de agua: $MARCA_DE_AGUA" }) {
        rotate(degrees = -30f) {
            val pasoY = tamanoTexto * 6
            var y = -size.height / 2
            var fila = 0
            while (y < size.height * 1.5f) {
                val inicioX = if (fila % 2 == 0) 0f else size.width / 3
                var x = inicioX - size.width / 2
                while (x < size.width * 1.5f) {
                    drawContext.canvas.nativeCanvas.drawText(MARCA_DE_AGUA, x, y, pintura)
                    x += size.width / 1.2f
                }
                y += pasoY
                fila++
            }
        }
    }
}

private const val ANCHO_MAXIMO_PAGINA = 1600
private const val ZOOM_MAXIMO = 4f
