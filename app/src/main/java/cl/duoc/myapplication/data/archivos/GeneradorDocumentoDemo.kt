package cl.duoc.myapplication.data.archivos

import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import cl.duoc.myapplication.ui.theme.ColoresDocumento
import java.io.File

/**
 * Genera un PDF ficticio de varias páginas para los documentos semilla de la demo
 * (uri "demo://documento/…"), que no existen como archivo. Texto 100 % inventado.
 */
internal object GeneradorDocumentoDemo {

    const val PAGINAS = 5
    private const val ANCHO = 595 // A4 en puntos
    private const val ALTO = 842
    private const val MARGEN = 56f

    private val PARRAFO = "Este documento es ficticio y fue generado automáticamente para la demostración " +
        "de NotariaX Móvil. No contiene datos reales de ninguna persona ni empresa, no tiene validez " +
        "legal y solo sirve para probar la visualización de documentos dentro de la aplicación."

    fun generar(nombre: String, destino: File): File {
        val documento = PdfDocument()
        val titulo = Paint().apply { color = ColoresDocumento.NEGRO; textSize = 20f; typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD) }
        val marca = Paint().apply { color = ColoresDocumento.DORADO; textSize = 14f; typeface = Typeface.DEFAULT_BOLD }
        val texto = Paint().apply { color = ColoresDocumento.GRIS_TEXTO; textSize = 11f }
        val linea = Paint().apply { color = ColoresDocumento.DORADO; strokeWidth = 2f }

        try {
            for (numero in 1..PAGINAS) {
                val pagina = documento.startPage(PdfDocument.PageInfo.Builder(ANCHO, ALTO, numero).create())
                val lienzo = pagina.canvas
                lienzo.drawText("NOTARIAX · DOCUMENTO FICTICIO", MARGEN, MARGEN, marca)
                lienzo.drawLine(MARGEN, MARGEN + 10, ANCHO - MARGEN, MARGEN + 10, linea)
                lienzo.drawText(nombre.substringBeforeLast('.'), MARGEN, MARGEN + 48, titulo)

                var y = MARGEN + 90
                repeat(6) {
                    partirEnLineas(PARRAFO, texto, ANCHO - 2 * MARGEN).forEach { renglon ->
                        lienzo.drawText(renglon, MARGEN, y, texto)
                        y += 16
                    }
                    y += 12
                }
                lienzo.drawText("Página $numero de $PAGINAS", ANCHO - MARGEN - 80, ALTO - MARGEN / 2, texto)
                documento.finishPage(pagina)
            }
            destino.parentFile?.mkdirs()
            destino.outputStream().use { documento.writeTo(it) }
        } finally {
            documento.close()
        }
        return destino
    }

    private fun partirEnLineas(texto: String, pintura: Paint, anchoMaximo: Float): List<String> {
        val lineas = mutableListOf<String>()
        var actual = ""
        texto.split(" ").forEach { palabra ->
            val candidata = if (actual.isEmpty()) palabra else "$actual $palabra"
            if (pintura.measureText(candidata) > anchoMaximo && actual.isNotEmpty()) {
                lineas += actual
                actual = palabra
            } else {
                actual = candidata
            }
        }
        if (actual.isNotEmpty()) lineas += actual
        return lineas
    }
}
