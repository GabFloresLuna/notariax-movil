package cl.duoc.myapplication.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cl.duoc.myapplication.domain.ColorTinta
import cl.duoc.myapplication.domain.Comprobante
import cl.duoc.myapplication.ui.theme.ColoresFirma
import cl.duoc.myapplication.ui.theme.NotariaxmovilTheme
import kotlin.math.floor

/**
 * Código QR de [texto]. Siempre oscuro sobre papel claro (también en el tema oscuro), con su
 * zona blanca alrededor, para que cualquier lector lo pueda escanear.
 */
@Composable
fun NxCodigoQr(
    texto: String,
    modifier: Modifier = Modifier,
    tamano: Dp = 200.dp,
    descripcion: String = "Código QR de $texto"
) {
    val matriz = remember(texto) { Comprobante.qr(texto) }
    val tinta = ColoresFirma.tinta(ColorTinta.NEGRA)
    Box(
        modifier = modifier
            .background(ColoresFirma.papel, shape = MaterialTheme.shapes.small)
            .padding(tamano / 12)
            .semantics { contentDescription = descripcion }
    ) {
        Canvas(Modifier.size(tamano)) {
            // Módulos de píxeles enteros (centrados): así no quedan líneas finas entre módulos vecinos
            val celda = floor(size.width / matriz.lado).coerceAtLeast(1f)
            val inicio = floor((size.width - celda * matriz.lado) / 2)
            for (y in 0 until matriz.lado) {
                for (x in 0 until matriz.lado) {
                    if (matriz.oscuro(x, y)) {
                        drawRect(tinta, Offset(inicio + x * celda, inicio + y * celda), Size(celda, celda))
                    }
                }
            }
        }
    }
}

@Preview(name = "QR claro")
@Composable
private fun PreviewQrClaro() = NotariaxmovilTheme(darkTheme = false) { NxCodigoQr("NX-4K7Q2M") }

@Preview(name = "QR oscuro")
@Composable
private fun PreviewQrOscuro() = NotariaxmovilTheme(darkTheme = true) { NxCodigoQr("NX-4K7Q2M") }
