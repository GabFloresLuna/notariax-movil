package cl.duoc.myapplication.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

/** Verifica que los colores de la marca cumplan contraste WCAG AA (4.5:1 texto, 3:1 componentes). */
class ContrasteTemaTest {

    private fun contraste(a: Color, b: Color): Double {
        val claro = maxOf(a.luminance(), b.luminance()).toDouble()
        val oscuro = minOf(a.luminance(), b.luminance()).toDouble()
        return (claro + 0.05) / (oscuro + 0.05)
    }

    private fun exigir(nombre: String, fondo: Color, texto: Color, minimo: Double) {
        val valor = contraste(fondo, texto)
        assertTrue("$nombre: contraste %.2f, se pedía al menos $minimo".format(valor), valor >= minimo)
    }

    private fun revisar(nombre: String, e: ColorScheme) {
        // Texto sobre sus fondos
        exigir("$nombre texto/fondo", e.background, e.onBackground, 4.5)
        exigir("$nombre texto/superficie", e.surface, e.onSurface, 4.5)
        exigir("$nombre texto secundario/fondo", e.background, e.onSurfaceVariant, 4.5)
        exigir("$nombre texto secundario/superficie", e.surface, e.onSurfaceVariant, 4.5)
        exigir("$nombre texto secundario/tarjeta", e.surfaceContainer, e.onSurfaceVariant, 4.5)
        exigir("$nombre botón principal", e.primary, e.onPrimary, 4.5)
        exigir("$nombre contenedor principal", e.primaryContainer, e.onPrimaryContainer, 4.5)
        exigir("$nombre contenedor secundario", e.secondaryContainer, e.onSecondaryContainer, 4.5)
        exigir("$nombre botón secundario", e.secondary, e.onSecondary, 4.5)
        exigir("$nombre enlaces/información", e.surface, e.tertiary, 4.5)
        exigir("$nombre contenedor info", e.tertiaryContainer, e.onTertiaryContainer, 4.5)
        exigir("$nombre error", e.surface, e.error, 4.5)
        exigir("$nombre texto sobre error", e.error, e.onError, 4.5)
        exigir("$nombre contenedor error", e.errorContainer, e.onErrorContainer, 4.5)
        // Acento y contornos que deben distinguirse del fondo (componentes de interfaz)
        exigir("$nombre acento/fondo", e.background, e.primary, 3.0)
        exigir("$nombre contorno/fondo", e.background, e.outline, 3.0)
        exigir("$nombre contorno/superficie", e.surface, e.outline, 3.0)
    }

    @Test
    fun esquemaOscuro_cumpleContrasteAA() = revisar("oscuro", EsquemaOscuro)

    @Test
    fun esquemaClaro_cumpleContrasteAA() = revisar("claro", EsquemaClaro)

    @Test
    fun coloresDeEstado_cumplenContrasteAA() {
        listOf("oscuro" to ColoresDeEstadoOscuro, "claro" to ColoresDeEstadoClaro).forEach { (nombre, c) ->
            listOf(
                "pendiente" to c.pendiente, "enProceso" to c.enProceso, "exito" to c.exito,
                "peligro" to c.peligro, "neutro" to c.neutro, "atencion" to c.atencion, "dorado" to c.dorado
            ).forEach { (estado, par) ->
                exigir("$nombre/$estado", par.contenedor, par.contenido, 4.5)
            }
        }
    }
}
