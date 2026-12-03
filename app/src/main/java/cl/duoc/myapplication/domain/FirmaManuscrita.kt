package cl.duoc.myapplication.domain

import kotlin.math.hypot

/** Punto de la firma en coordenadas relativas al recuadro: 0..1 en cada eje. */
data class PuntoFirma(val x: Float, val y: Float)

/** Grosor del trazo, como fracción del alto del recuadro (así se ve igual en el PNG y en el PDF). */
enum class GrosorTrazo(val etiqueta: String, val fraccionAlto: Float) {
    FINO("Fino", 0.012f),
    MEDIO("Medio", 0.02f),
    GRUESO("Grueso", 0.03f)
}

enum class ColorTinta(val etiqueta: String) { NEGRA("Negra"), AZUL("Azul") }

/**
 * Firma manuscrita dibujada con el dedo (F4-T1), sin Android: la pantalla la arma, el dominio la
 * valida y la capa de datos la dibuja en un PNG y sobre la línea de firma del PDF.
 *
 * @param proporcion ancho / alto del recuadro donde se dibujó.
 */
data class FirmaDibujada(
    val trazos: List<List<PuntoFirma>>,
    val proporcion: Float,
    val grosor: GrosorTrazo = GrosorTrazo.MEDIO,
    val tinta: ColorTinta = ColorTinta.NEGRA
) {
    /** Largo total del dibujo, en la misma escala que el alto del recuadro (1 = un alto). */
    val largo: Float
        get() = trazos.sumOf { trazo ->
            trazo.zipWithNext { a, b -> hypot(((b.x - a.x) * proporcion).toDouble(), (b.y - a.y).toDouble()) }.sum()
        }.toFloat()
}

object FirmaManuscrita {

    /** Menos que esto (en altos del recuadro) es un punto o un rayón, no una firma. */
    const val LARGO_MINIMO = 0.6f

    const val NOMBRE_ARCHIVO = "Firma manuscrita.png"

    /** Convierte los puntos de la pantalla (en píxeles) a coordenadas relativas, recortadas al recuadro. */
    fun desdePixeles(
        trazos: List<List<Pair<Float, Float>>>,
        ancho: Float,
        alto: Float,
        grosor: GrosorTrazo,
        tinta: ColorTinta
    ): FirmaDibujada {
        if (ancho <= 0f || alto <= 0f) return FirmaDibujada(emptyList(), 1f, grosor, tinta)
        return FirmaDibujada(
            trazos = trazos.map { trazo -> trazo.map { (x, y) -> PuntoFirma((x / ancho).coerceIn(0f, 1f), (y / alto).coerceIn(0f, 1f)) } },
            proporcion = ancho / alto,
            grosor = grosor,
            tinta = tinta
        )
    }

    /** null si la firma sirve; si no, el mensaje para el usuario. */
    fun validar(firma: FirmaDibujada): String? = when {
        firma.trazos.none { it.isNotEmpty() } -> "Dibuja tu firma para continuar"
        firma.largo < LARGO_MINIMO -> "La firma es muy corta: dibuja tu firma completa, no solo un punto o una raya"
        else -> null
    }
}
