package cl.duoc.myapplication.ui.theme

import androidx.compose.ui.graphics.Color
import cl.duoc.myapplication.domain.ColorTinta

/** Colores de la firma manuscrita (F4-T1): los mismos del PNG y del PDF (ver [ColoresDocumento]). */
object ColoresFirma {
    val papel = Color(ColoresDocumento.PAPEL)
    val guia = Color(ColoresDocumento.GRIS_TEXTO).copy(alpha = 0.35f)

    fun tinta(tinta: ColorTinta): Color = when (tinta) {
        ColorTinta.NEGRA -> Color(ColoresDocumento.TINTA_NEGRA)
        ColorTinta.AZUL -> Color(ColoresDocumento.TINTA_AZUL)
    }
}
