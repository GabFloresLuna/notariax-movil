package cl.duoc.myapplication.data.archivos

import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.core.graphics.createBitmap
import cl.duoc.myapplication.domain.FirmaDibujada
import cl.duoc.myapplication.domain.UbicacionFirma
import cl.duoc.myapplication.ui.theme.ColoresDocumento
import java.io.File
import java.io.IOException

/**
 * F9-T2: copia de un PDF del cliente con la firma dibujada en la última página, donde la dejó.
 * Android no edita PDF, así que cada página se dibuja de nuevo como imagen (igual que en
 * SelladorDocumento) y la firma se agrega como trazos encima de la última.
 */
internal object EstampadorFirma {

    /**
     * @param escala resolución de las páginas copiadas (2 = doble). Con menos escala pesa menos
     *   y se ve menos nítido; quien llama la baja si el resultado supera el máximo permitido.
     */
    fun estampar(origen: File, firma: FirmaDibujada, ubicacion: UbicacionFirma, destino: File, escala: Float = 2f): File {
        val salida = PdfDocument()
        try {
            ParcelFileDescriptor.open(origen, ParcelFileDescriptor.MODE_READ_ONLY).use { descriptor ->
                PdfRenderer(descriptor).use { renderer ->
                    if (renderer.pageCount == 0) throw IOException("El documento no tiene páginas")
                    for (indice in 0 until renderer.pageCount) {
                        renderer.openPage(indice).use { pagina ->
                            val ancho = pagina.width
                            val alto = pagina.height
                            val imagen = createBitmap((ancho * escala).toInt(), (alto * escala).toInt())
                            imagen.eraseColor(ColoresDocumento.BLANCO)
                            pagina.render(imagen, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                            val nueva = salida.startPage(PdfDocument.PageInfo.Builder(ancho, alto, indice + 1).create())
                            val hoja = RectF(0f, 0f, ancho.toFloat(), alto.toFloat())
                            nueva.canvas.drawBitmap(imagen, null, hoja, Paint(Paint.FILTER_BITMAP_FLAG))
                            imagen.recycle()
                            if (indice == renderer.pageCount - 1) {
                                val proporcionPagina = ancho.toFloat() / alto
                                val u = ubicacion.ajustada(proporcionPagina, firma.proporcion)
                                val anchoFirma = u.ancho * ancho
                                DibujoFirma.dibujar(nueva.canvas, firma, u.x * ancho, u.y * alto, anchoFirma, anchoFirma / firma.proporcion)
                            }
                            salida.finishPage(nueva)
                        }
                    }
                }
            }
            destino.parentFile?.mkdirs()
            destino.outputStream().use { salida.writeTo(it) }
        } finally {
            salida.close()
        }
        return destino
    }
}
