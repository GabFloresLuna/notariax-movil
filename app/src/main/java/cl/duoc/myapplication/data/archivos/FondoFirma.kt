package cl.duoc.myapplication.data.archivos

/**
 * La firma guardada como PNG tiene el fondo claro del recuadro donde se dibujó. Al estamparla en
 * el PDF ese fondo se vería como un rectángulo, así que los píxeles casi blancos pasan a transparentes.
 */
internal object FondoFirma {

    /** Cada canal (rojo, verde y azul) por sobre este valor se considera fondo. */
    const val UMBRAL = 225

    /** Copia de [pixeles] (formato ARGB) con el fondo claro transparente; la tinta queda igual. */
    fun transparentarClaros(pixeles: IntArray, umbral: Int = UMBRAL): IntArray = IntArray(pixeles.size) { i ->
        val color = pixeles[i]
        val rojo = (color shr 16) and 0xFF
        val verde = (color shr 8) and 0xFF
        val azul = color and 0xFF
        if (rojo > umbral && verde > umbral && azul > umbral) 0 else color
    }
}
