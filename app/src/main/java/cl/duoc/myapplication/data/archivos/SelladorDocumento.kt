package cl.duoc.myapplication.data.archivos

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import cl.duoc.myapplication.domain.Comprobante
import cl.duoc.myapplication.ui.theme.ColoresDocumento
import java.io.File
import java.io.IOException

/**
 * F6-T5: arma el PDF del documento finalizado. Android no edita PDF, así que cada página se
 * dibuja de nuevo (a doble resolución) y debajo se agrega una franja con el QR y el código NX.
 * El contenido original no se tapa: la página crece hacia abajo lo que mide la franja.
 */
internal object SelladorDocumento {

    private const val ALTO_PIE = 96f
    private const val MARGEN_PIE = 14f
    private const val ESCALA = 2 // resolución de las páginas copiadas
    private const val ANCHO_A4 = 595
    private const val ALTO_A4 = 842
    private const val MARGEN_IMAGEN = 36f
    private const val LADO_MAXIMO_IMAGEN = 2000

    fun sellar(origen: File, esPdf: Boolean, codigo: String, lineas: List<String>, destino: File): File {
        val salida = PdfDocument()
        try {
            if (esPdf) copiarPaginasPdf(origen, salida, codigo, lineas) else ponerImagen(origen, salida, codigo, lineas)
            destino.parentFile?.mkdirs()
            destino.outputStream().use { salida.writeTo(it) }
        } finally {
            salida.close()
        }
        return destino
    }

    private fun copiarPaginasPdf(origen: File, salida: PdfDocument, codigo: String, lineas: List<String>) {
        ParcelFileDescriptor.open(origen, ParcelFileDescriptor.MODE_READ_ONLY).use { descriptor ->
            PdfRenderer(descriptor).use { renderer ->
                if (renderer.pageCount == 0) throw IOException("El documento no tiene páginas")
                for (indice in 0 until renderer.pageCount) {
                    renderer.openPage(indice).use { pagina ->
                        val ancho = pagina.width
                        val alto = pagina.height
                        val imagen = Bitmap.createBitmap(ancho * ESCALA, alto * ESCALA, Bitmap.Config.ARGB_8888)
                        imagen.eraseColor(ColoresDocumento.BLANCO)
                        pagina.render(imagen, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                        val nueva = salida.startPage(PdfDocument.PageInfo.Builder(ancho, (alto + ALTO_PIE).toInt(), indice + 1).create())
                        nueva.canvas.drawBitmap(imagen, null, RectF(0f, 0f, ancho.toFloat(), alto.toFloat()), Paint(Paint.FILTER_BITMAP_FLAG))
                        imagen.recycle()
                        dibujarPie(nueva.canvas, ancho.toFloat(), alto.toFloat(), codigo, lineas)
                        salida.finishPage(nueva)
                    }
                }
            }
        }
    }

    // Una foto o imagen escaneada: se centra en una hoja A4 y lleva el mismo pie
    private fun ponerImagen(origen: File, salida: PdfDocument, codigo: String, lineas: List<String>) {
        val limites = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(origen.path, limites)
        var muestra = 1
        while (maxOf(limites.outWidth, limites.outHeight) / muestra > LADO_MAXIMO_IMAGEN) muestra *= 2
        val imagen = BitmapFactory.decodeFile(origen.path, BitmapFactory.Options().apply { inSampleSize = muestra })
            ?: throw IOException("No se pudo leer la imagen")
        val pagina = salida.startPage(PdfDocument.PageInfo.Builder(ANCHO_A4, (ALTO_A4 + ALTO_PIE).toInt(), 1).create())
        val lienzo = pagina.canvas
        lienzo.drawColor(ColoresDocumento.BLANCO)
        val anchoUtil = ANCHO_A4 - 2 * MARGEN_IMAGEN
        val altoUtil = ALTO_A4 - 2 * MARGEN_IMAGEN
        val escala = minOf(anchoUtil / imagen.width, altoUtil / imagen.height)
        val ancho = imagen.width * escala
        val alto = imagen.height * escala
        val x = (ANCHO_A4 - ancho) / 2
        val y = (ALTO_A4 - alto) / 2
        lienzo.drawBitmap(imagen, null, RectF(x, y, x + ancho, y + alto), Paint(Paint.FILTER_BITMAP_FLAG))
        imagen.recycle()
        dibujarPie(lienzo, ANCHO_A4.toFloat(), ALTO_A4.toFloat(), codigo, lineas)
        salida.finishPage(pagina)
    }

    // Sin número de página: los documentos ya traen el suyo
    private fun dibujarPie(lienzo: Canvas, ancho: Float, inicio: Float, codigo: String, lineas: List<String>) {
        lienzo.drawRect(0f, inicio, ancho, inicio + ALTO_PIE, Paint().apply { color = ColoresDocumento.PAPEL })
        lienzo.drawLine(0f, inicio, ancho, inicio, Paint().apply { color = ColoresDocumento.DORADO; strokeWidth = 2f })

        // QR del código, con su borde blanco
        val ladoQr = ALTO_PIE - 2 * MARGEN_PIE
        val qr = Comprobante.qr(codigo)
        val modulo = ladoQr / (qr.lado + 2)
        val xQr = MARGEN_PIE
        val yQr = inicio + MARGEN_PIE
        lienzo.drawRect(xQr, yQr, xQr + ladoQr, yQr + ladoQr, Paint().apply { color = ColoresDocumento.BLANCO })
        val oscuro = Paint().apply { color = ColoresDocumento.NEGRO; isAntiAlias = false }
        for (fila in 0 until qr.lado) {
            for (columna in 0 until qr.lado) {
                if (qr.oscuro(columna, fila)) {
                    val x = xQr + (columna + 1) * modulo
                    val y = yQr + (fila + 1) * modulo
                    lienzo.drawRect(x, y, x + modulo, y + modulo, oscuro)
                }
            }
        }

        // Textos a la derecha del QR; el primero destacado
        val tamano = (ancho / 60f).coerceIn(7f, 10f)
        val destacado = Paint().apply {
            color = ColoresDocumento.NEGRO; textSize = tamano + 1.5f; typeface = Typeface.DEFAULT_BOLD; isAntiAlias = true
        }
        val normal = Paint().apply { color = ColoresDocumento.GRIS_TEXTO; textSize = tamano; isAntiAlias = true }
        val xTexto = xQr + ladoQr + MARGEN_PIE
        val anchoTexto = ancho - xTexto - MARGEN_PIE
        var y = inicio + MARGEN_PIE + tamano + 2
        lineas.forEachIndexed { indice, linea ->
            val pintura = if (indice == 0) destacado else normal
            lienzo.drawText(recortar(linea, pintura, anchoTexto), xTexto, y, pintura)
            y += pintura.textSize + 5
        }
    }

    // Si una línea no cabe (página angosta), se corta con "…"
    private fun recortar(texto: String, pintura: Paint, anchoMaximo: Float): String {
        if (pintura.measureText(texto) <= anchoMaximo) return texto
        var fin = texto.length
        while (fin > 0 && pintura.measureText(texto.substring(0, fin) + "…") > anchoMaximo) fin--
        return texto.substring(0, fin) + "…"
    }
}
