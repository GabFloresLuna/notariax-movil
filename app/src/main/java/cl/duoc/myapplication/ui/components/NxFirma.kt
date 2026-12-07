package cl.duoc.myapplication.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cl.duoc.myapplication.domain.ColorTinta
import cl.duoc.myapplication.domain.FirmaDibujada
import cl.duoc.myapplication.domain.GrosorTrazo
import cl.duoc.myapplication.domain.PuntoFirma
import cl.duoc.myapplication.ui.theme.ColoresFirma
import cl.duoc.myapplication.ui.theme.Dimens
import cl.duoc.myapplication.ui.theme.NotariaxmovilTheme

/**
 * Recuadro tipo "papel" para dibujar la firma con el dedo (F4-T1; componente desde F9-T1 para
 * usarlo también en "Mi firma"). Muestra una línea punteada y una "x" donde empezar.
 * Los puntos que entrega están en píxeles del recuadro; [onTamano] avisa su tamaño.
 */
@Composable
fun NxLienzoFirma(
    trazos: List<List<Offset>>,
    grosor: GrosorTrazo,
    tinta: ColorTinta,
    onTamano: (Float, Float) -> Unit,
    onTrazoIniciado: (Offset) -> Unit,
    onTrazoContinuado: (Offset) -> Unit,
    modifier: Modifier = Modifier,
    alto: Dp = 220.dp
) {
    val colorTinta = ColoresFirma.tinta(tinta)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(alto)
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

        val ancho = grosor.fraccionAlto * size.height
        trazos.forEach { trazo -> dibujarTrazo(trazo, colorTinta, ancho) }
    }
}

/** Dibuja una firma (coordenadas relativas) ocupando el ancho del modificador, con su proporción. */
@Composable
fun NxFirmaDibujada(firma: FirmaDibujada, modifier: Modifier = Modifier, descripcion: String = "Firma dibujada") {
    val tinta = ColoresFirma.tinta(firma.tinta)
    Canvas(modifier.aspectRatio(firma.proporcion).semantics { contentDescription = descripcion }) {
        val ancho = firma.grosor.fraccionAlto * size.height
        firma.trazos.forEach { trazo ->
            dibujarTrazo(trazo.map { Offset(it.x * size.width, it.y * size.height) }, tinta, ancho)
        }
    }
}

private fun DrawScope.dibujarTrazo(trazo: List<Offset>, color: Color, ancho: Float) {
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

private val firmaDeMuestra = FirmaDibujada(
    trazos = listOf(listOf(PuntoFirma(0.1f, 0.7f), PuntoFirma(0.3f, 0.3f), PuntoFirma(0.5f, 0.7f), PuntoFirma(0.8f, 0.35f))),
    proporcion = 2.5f,
    tinta = ColorTinta.AZUL
)

@Composable
private fun MuestraFirma() {
    Column(Modifier.padding(Dimens.EspacioM)) {
        NxLienzoFirma(
            trazos = listOf(listOf(Offset(40f, 150f), Offset(160f, 60f), Offset(300f, 150f))),
            grosor = GrosorTrazo.MEDIO,
            tinta = ColorTinta.AZUL,
            onTamano = { _, _ -> },
            onTrazoIniciado = {},
            onTrazoContinuado = {}
        )
        Box(Modifier.padding(top = Dimens.EspacioM).background(ColoresFirma.papel)) {
            NxFirmaDibujada(firmaDeMuestra, Modifier.fillMaxWidth(0.6f))
        }
    }
}

@Preview(name = "Firma claro")
@Composable
private fun PreviewFirmaClaro() = NotariaxmovilTheme(darkTheme = false) { MuestraFirma() }

@Preview(name = "Firma oscuro")
@Composable
private fun PreviewFirmaOscuro() = NotariaxmovilTheme(darkTheme = true) { MuestraFirma() }
