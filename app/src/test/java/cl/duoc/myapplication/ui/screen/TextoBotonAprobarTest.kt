package cl.duoc.myapplication.ui.screen

import org.junit.Assert.assertEquals
import org.junit.Test

class TextoBotonAprobarTest {

    @Test
    fun sinPendientes_diceSoloAprobar() {
        assertEquals("Aprobar", textoBotonAprobar(0))
    }

    @Test
    fun unPendiente_usaElSingular() {
        assertEquals("Aprobar (falta 1 punto)", textoBotonAprobar(1))
    }

    @Test
    fun variosPendientes_usaElPlural() {
        assertEquals("Aprobar (faltan 4 puntos)", textoBotonAprobar(4))
    }
}
