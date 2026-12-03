package cl.duoc.myapplication.data.archivos

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import cl.duoc.myapplication.domain.ColorTinta
import cl.duoc.myapplication.domain.FirmaDibujada
import cl.duoc.myapplication.ui.theme.ColoresDocumento

/** Dibuja una firma manuscrita (F4-T1) dentro de un rectángulo, conservando su proporción. */
internal object DibujoFirma {

    fun colorDe(tinta: ColorTinta): Int = when (tinta) {
        ColorTinta.NEGRA -> ColoresDocumento.TINTA_NEGRA
        ColorTinta.AZUL -> ColoresDocumento.TINTA_AZUL
    }

    /** La firma se ajusta al rectángulo (izquierda, arriba, ancho, alto) sin deformarse, centrada. */
    fun dibujar(lienzo: Canvas, firma: FirmaDibujada, izquierda: Float, arriba: Float, ancho: Float, alto: Float) {
        // Tamaño del recuadro original dentro del rectángulo disponible
        val altoFirma = minOf(alto, ancho / firma.proporcion)
        val anchoFirma = altoFirma * firma.proporcion
        val x0 = izquierda + (ancho - anchoFirma) / 2
        val y0 = arriba + (alto - altoFirma) / 2
        val pintura = Paint().apply {
            color = colorDe(firma.tinta)
            style = Paint.Style.STROKE
            strokeWidth = (firma.grosor.fraccionAlto * altoFirma).coerceAtLeast(0.8f)
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            isAntiAlias = true
        }
        firma.trazos.filter { it.isNotEmpty() }.forEach { trazo ->
            val camino = Path()
            trazo.forEachIndexed { i, punto ->
                val x = x0 + punto.x * anchoFirma
                val y = y0 + punto.y * altoFirma
                if (i == 0) camino.moveTo(x, y) else camino.lineTo(x, y)
            }
            // Un trazo de un solo punto se ve como un punto
            if (trazo.size == 1) camino.lineTo(x0 + trazo[0].x * anchoFirma + 0.1f, y0 + trazo[0].y * altoFirma)
            lienzo.drawPath(camino, pintura)
        }
    }
}
