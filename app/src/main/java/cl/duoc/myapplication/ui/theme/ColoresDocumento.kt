package cl.duoc.myapplication.ui.theme

/**
 * Colores (ARGB) para dibujar los PDF que genera la app (documentos ficticios de la demo y,
 * en la Fase 3, los documentos desde formato). Viven aquí para que todo color salga del tema.
 */
object ColoresDocumento {
    const val NEGRO: Int = 0xFF0A0A0A.toInt()
    const val DORADO: Int = 0xFFD8B274.toInt()
    const val GRIS_TEXTO: Int = 0xFF3A3A3A.toInt()

    // F4-T1: tintas de la firma manuscrita y el papel donde se dibuja (siempre claro, como una hoja)
    const val TINTA_NEGRA: Int = 0xFF1A1A1A.toInt()
    const val TINTA_AZUL: Int = 0xFF1F3A93.toInt()
    const val PAPEL: Int = 0xFFFDFBF6.toInt()

    // F6-T5: fondo de las páginas copiadas y del QR del pie
    const val BLANCO: Int = 0xFFFFFFFF.toInt()
}
