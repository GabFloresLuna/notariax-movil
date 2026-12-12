package cl.duoc.myapplication.domain

/**
 * F9-T2: dónde queda la firma sobre la última página del documento, en fracciones de la página
 * (0..1), para que valga igual en la vista previa del teléfono y en el PDF.
 *
 * @param x borde izquierdo de la firma (fracción del ancho de la página).
 * @param y borde superior de la firma (fracción del alto de la página).
 * @param ancho ancho de la firma (fracción del ancho de la página). El alto sale de la
 *   proporción de la firma y de la página, así la firma nunca se deforma.
 */
data class UbicacionFirma(val x: Float, val y: Float, val ancho: Float) {

    /** Alto de la firma como fracción del alto de la página. */
    fun alto(proporcionPagina: Float, proporcionFirma: Float): Float =
        if (proporcionFirma <= 0f) 0f else ancho * proporcionPagina / proporcionFirma

    /** La misma ubicación, pero sin salirse de la página y con un tamaño razonable. */
    fun ajustada(proporcionPagina: Float, proporcionFirma: Float): UbicacionFirma {
        // El ancho también queda limitado para que el alto quepa en la página
        val anchoMaximoPorAlto = if (proporcionPagina <= 0f) ANCHO_MAXIMO else proporcionFirma / proporcionPagina
        val anchoFinal = ancho.coerceIn(ANCHO_MINIMO, minOf(ANCHO_MAXIMO, anchoMaximoPorAlto).coerceAtLeast(ANCHO_MINIMO))
        val altoFinal = copy(ancho = anchoFinal).alto(proporcionPagina, proporcionFirma)
        return UbicacionFirma(
            x = x.coerceIn(0f, (1f - anchoFinal).coerceAtLeast(0f)),
            y = y.coerceIn(0f, (1f - altoFinal).coerceAtLeast(0f)),
            ancho = anchoFinal
        )
    }

    /** Mueve la firma [dx], [dy] (fracciones de la página), sin salirse. */
    fun movida(dx: Float, dy: Float, proporcionPagina: Float, proporcionFirma: Float): UbicacionFirma =
        copy(x = x + dx, y = y + dy).ajustada(proporcionPagina, proporcionFirma)

    /** Cambia el ancho manteniendo el centro de la firma donde estaba. */
    fun conAncho(nuevoAncho: Float, proporcionPagina: Float, proporcionFirma: Float): UbicacionFirma {
        val centroX = x + ancho / 2
        val centroY = y + alto(proporcionPagina, proporcionFirma) / 2
        val anchoFinal = nuevoAncho.coerceIn(ANCHO_MINIMO, ANCHO_MAXIMO)
        val altoNuevo = copy(ancho = anchoFinal).alto(proporcionPagina, proporcionFirma)
        return UbicacionFirma(centroX - anchoFinal / 2, centroY - altoNuevo / 2, anchoFinal).ajustada(proporcionPagina, proporcionFirma)
    }

    companion object {
        const val ANCHO_MINIMO = 0.12f
        const val ANCHO_MAXIMO = 0.7f

        /** Cuánto mueve cada toque de las flechas (para quien no puede arrastrar). */
        const val PASO_FLECHAS = 0.02f

        /** En un documento propio, sin línea de firma conocida: abajo a la derecha de la última página. */
        val SUGERIDA_DOCUMENTO = UbicacionFirma(x = 0.55f, y = 0.8f, ancho = 0.32f)

        /**
         * Ubicación que deja la firma dentro del recuadro (izquierda, arriba, ancho, alto, en las
         * mismas unidades que la página) sin deformarla, centrada en lo ancho y apoyada abajo,
         * como cuando se firma sobre una línea.
         */
        fun sobreRecuadro(
            izquierda: Float,
            arriba: Float,
            anchoRecuadro: Float,
            altoRecuadro: Float,
            anchoPagina: Float,
            altoPagina: Float,
            proporcionFirma: Float
        ): UbicacionFirma {
            val altoFirma = minOf(altoRecuadro, anchoRecuadro / proporcionFirma)
            val anchoFirma = altoFirma * proporcionFirma
            return UbicacionFirma(
                x = (izquierda + (anchoRecuadro - anchoFirma) / 2) / anchoPagina,
                y = (arriba + altoRecuadro - altoFirma) / altoPagina,
                ancho = anchoFirma / anchoPagina
            )
        }
    }
}
