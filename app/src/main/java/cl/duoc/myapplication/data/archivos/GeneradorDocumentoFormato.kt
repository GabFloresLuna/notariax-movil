package cl.duoc.myapplication.data.archivos

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import cl.duoc.myapplication.domain.ContenidoDocumento
import cl.duoc.myapplication.domain.UbicacionFirma
import cl.duoc.myapplication.ui.theme.ColoresDocumento
import java.io.File

/**
 * Dibuja el PDF de un trámite armado desde formato (F3-T4): encabezado NotariaX, datos del
 * solicitante, campos del formato y espacio de firma. Si el texto no cabe, sigue en otra página.
 */
internal object GeneradorDocumentoFormato {

    const val ANCHO = 595 // A4 en puntos
    const val ALTO = 842
    private const val MARGEN = 56f
    private const val ALTO_FIRMA = 130f // espacio que necesita el bloque de firma al final

    /** Recuadro sobre la línea de firma, en puntos de la última página (F9-T2: posición sugerida). */
    data class RecuadroFirma(val izquierda: Float, val arriba: Float, val ancho: Float, val alto: Float) {
        fun ubicacion(proporcionFirma: Float): UbicacionFirma =
            UbicacionFirma.sobreRecuadro(izquierda, arriba, ancho, alto, ANCHO.toFloat(), ALTO.toFloat(), proporcionFirma)
    }

    /**
     * @param imagenFirma firma ya guardada como imagen; se usa solo si [ContenidoDocumento.firma] es null.
     * @param alUbicarLinea F9-T2: recibe dónde quedó la línea de firma, para sugerir ahí la firma.
     */
    fun generar(
        contenido: ContenidoDocumento,
        destino: File,
        imagenFirma: Bitmap? = null,
        alUbicarLinea: (RecuadroFirma) -> Unit = {}
    ): File {
        val pdf = PdfDocument()
        try {
            Dibujante(pdf, contenido, imagenFirma, alUbicarLinea).dibujar()
            destino.parentFile?.mkdirs()
            destino.outputStream().use { pdf.writeTo(it) }
        } finally {
            pdf.close()
        }
        return destino
    }

    private class Dibujante(
        private val pdf: PdfDocument,
        private val contenido: ContenidoDocumento,
        private val imagenFirma: Bitmap?,
        private val alUbicarLinea: (RecuadroFirma) -> Unit
    ) {

        private val marca = Paint().apply {
            color = ColoresDocumento.DORADO; textSize = 14f; typeface = Typeface.DEFAULT_BOLD; isAntiAlias = true
        }
        private val titulo = Paint().apply {
            color = ColoresDocumento.NEGRO; textSize = 20f; typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD); isAntiAlias = true
        }
        private val subtitulo = Paint().apply {
            color = ColoresDocumento.NEGRO; textSize = 12f; typeface = Typeface.DEFAULT_BOLD; isAntiAlias = true
        }
        private val etiqueta = Paint().apply {
            color = ColoresDocumento.GRIS_TEXTO; textSize = 10f; typeface = Typeface.DEFAULT_BOLD; isAntiAlias = true
        }
        private val texto = Paint().apply { color = ColoresDocumento.NEGRO; textSize = 11f; isAntiAlias = true }
        private val pie = Paint().apply { color = ColoresDocumento.GRIS_TEXTO; textSize = 8.5f; isAntiAlias = true }
        private val linea = Paint().apply { color = ColoresDocumento.DORADO; strokeWidth = 2f }
        private val lineaFirma = Paint().apply { color = ColoresDocumento.NEGRO; strokeWidth = 1f }

        private val anchoUtil = ANCHO - 2 * MARGEN
        private var numeroPagina = 0
        private var pagina: PdfDocument.Page? = null
        private val lienzo: Canvas get() = pagina!!.canvas
        private var y = 0f

        fun dibujar() {
            nuevaPagina()
            lienzo.drawText(contenido.titulo, MARGEN, y, titulo)
            y += 18
            lienzo.drawText("Formato ${contenido.codigoFormato} · ${contenido.categoria}", MARGEN, y, etiqueta)
            y += 30

            seccion("Datos del solicitante", contenido.solicitante)
            seccion("Antecedentes del trámite", contenido.campos)
            seccion("Firma", listOf("Tipo de firma" to "Firma ${contenido.tipoFirma.lowercase()} (simulada)"))

            bloqueFirma()
            terminarPagina()
        }

        private fun seccion(nombre: String, filas: List<Pair<String, String>>) {
            if (filas.isEmpty()) return
            asegurarEspacio(40f)
            lienzo.drawText(nombre.uppercase(), MARGEN, y, subtitulo)
            y += 8
            lienzo.drawLine(MARGEN, y, ANCHO - MARGEN, y, linea)
            y += 20
            filas.forEach { (clave, valor) ->
                val renglones = partirEnLineas(valor, texto, anchoUtil)
                asegurarEspacio(14f + renglones.size * 15f)
                lienzo.drawText(clave, MARGEN, y, etiqueta)
                y += 14
                renglones.forEach { renglon ->
                    lienzo.drawText(renglon, MARGEN, y, texto)
                    y += 15
                }
                y += 8
            }
            y += 10
        }

        // Línea de firma con el nombre de quien firma y la fecha en que se generó el documento
        private fun bloqueFirma() {
            asegurarEspacio(ALTO_FIRMA)
            y += 50
            val ancho = 220f
            val inicio = (ANCHO - ancho) / 2
            alUbicarLinea(RecuadroFirma(inicio, y - 46f, ancho, 44f))
            // F4-T1: la firma manuscrita queda estampada justo sobre la línea (F9-T2: o donde la dejó el usuario)
            val firma = contenido.firma
            val ubicacion = contenido.ubicacionFirma
            if (firma != null && ubicacion != null) {
                val anchoFirma = ubicacion.ancho * ANCHO
                DibujoFirma.dibujar(lienzo, firma, ubicacion.x * ANCHO, ubicacion.y * ALTO, anchoFirma, anchoFirma / firma.proporcion)
            } else if (firma != null) {
                DibujoFirma.dibujar(lienzo, firma, inicio, y - 46f, ancho, 44f)
            } else if (imagenFirma != null) {
                estamparImagen(imagenFirma, RectF(inicio, y - 46f, inicio + ancho, y - 2f))
            }
            lienzo.drawLine(inicio, y, inicio + ancho, y, lineaFirma)
            y += 16
            centrar(contenido.firmante.ifBlank { "Firma del solicitante" }, texto)
            y += 14
            centrar("Firma del solicitante", etiqueta)
            y += 22
            centrar("Generado el ${contenido.fechaGeneracion} (hora de Chile)", pie)
        }

        // La imagen se ajusta al recuadro sin deformarse, centrada
        private fun estamparImagen(imagen: Bitmap, recuadro: RectF) {
            val escala = minOf(recuadro.width() / imagen.width, recuadro.height() / imagen.height)
            val ancho = imagen.width * escala
            val alto = imagen.height * escala
            val izquierda = recuadro.centerX() - ancho / 2
            val arriba = recuadro.bottom - alto
            lienzo.drawBitmap(imagen, null, RectF(izquierda, arriba, izquierda + ancho, arriba + alto), Paint(Paint.FILTER_BITMAP_FLAG))
        }

        private fun centrar(valor: String, pintura: Paint) {
            lienzo.drawText(valor, (ANCHO - pintura.measureText(valor)) / 2, y, pintura)
        }

        private fun asegurarEspacio(necesario: Float) {
            if (y + necesario > ALTO - MARGEN - 40) {
                terminarPagina()
                nuevaPagina()
            }
        }

        private fun nuevaPagina() {
            numeroPagina++
            pagina = pdf.startPage(PdfDocument.PageInfo.Builder(ANCHO, ALTO, numeroPagina).create())
            lienzo.drawText("NOTARIAX", MARGEN, MARGEN, marca)
            val leyenda = "DOCUMENTO FICTICIO · MVP ACADÉMICO"
            lienzo.drawText(leyenda, ANCHO - MARGEN - pie.measureText(leyenda), MARGEN, pie)
            lienzo.drawLine(MARGEN, MARGEN + 10, ANCHO - MARGEN, MARGEN + 10, linea)
            y = MARGEN + 46
        }

        private fun terminarPagina() {
            val actual = pagina ?: return
            var yPie = ALTO - MARGEN + 4
            partirEnLineas(contenido.aviso, pie, anchoUtil - 70).reversed().forEach { renglon ->
                actual.canvas.drawText(renglon, MARGEN, yPie, pie)
                yPie -= 11
            }
            val numero = "Página $numeroPagina"
            actual.canvas.drawText(numero, ANCHO - MARGEN - pie.measureText(numero), ALTO - MARGEN + 4, pie)
            pdf.finishPage(actual)
            pagina = null
        }
    }

    private fun partirEnLineas(valor: String, pintura: Paint, anchoMaximo: Float): List<String> {
        val lineas = mutableListOf<String>()
        var actual = ""
        valor.split(" ").forEach { palabra ->
            val candidata = if (actual.isEmpty()) palabra else "$actual $palabra"
            if (pintura.measureText(candidata) > anchoMaximo && actual.isNotEmpty()) {
                lineas += actual
                actual = palabra
            } else {
                actual = candidata
            }
        }
        if (actual.isNotEmpty()) lineas += actual
        return lineas.ifEmpty { listOf("") }
    }
}
