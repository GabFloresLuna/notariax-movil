package cl.duoc.myapplication.data.archivos

import org.junit.Assert.assertArrayEquals
import org.junit.Test

/** El fondo claro de la firma no debe verse como un rectángulo en el PDF corregido. */
class FondoFirmaTest {

    @Test
    fun fondoClaro_quedaTransparente_yLaTintaNoCambia() {
        val crema = 0xFFFBFAF6.toInt()
        val blanco = 0xFFFFFFFF.toInt()
        val tintaAzul = 0xFF243B8F.toInt()
        val tintaNegra = 0xFF111111.toInt()
        val borde = 0xFFC8C8C8.toInt() // gris del suavizado del trazo: es tinta, se conserva

        val resultado = FondoFirma.transparentarClaros(intArrayOf(crema, tintaAzul, blanco, tintaNegra, borde))

        assertArrayEquals(intArrayOf(0, tintaAzul, 0, tintaNegra, borde), resultado)
    }
}
