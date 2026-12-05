package cl.duoc.myapplication.ui

import android.Manifest
import android.os.Build
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.printToString
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import cl.duoc.myapplication.MainActivity
import cl.duoc.myapplication.NotariaXApp
import kotlinx.coroutines.runBlocking

/** Clave de todos los usuarios ficticios de la demo. */
const val CLAVE_DEMO = "demo1234"

/** Espera máxima para que aparezca una pantalla (la demo simula pequeñas demoras de red). */
private const val ESPERA_MS = 10_000L

/**
 * Pasos comunes de las pruebas de UI sobre la versión demo (F8-T1): abre la app sin sesión y sin
 * la bienvenida, inicia sesión con un usuario ficticio y ayuda a buscar textos en listas largas.
 */
@OptIn(ExperimentalTestApi::class)
class AppDemoRobot(private val regla: ComposeTestRule) {

    private var escenario: ActivityScenario<MainActivity>? = null

    /** Abre la app desde cero: sin sesión, con la bienvenida ya vista y con permiso de notificaciones. */
    fun abrirSinSesion() {
        val instrumentacion = InstrumentationRegistry.getInstrumentation()
        val app = instrumentacion.targetContext.applicationContext as NotariaXApp
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // Evita que el diálogo del sistema tape la app durante la prueba
            instrumentacion.uiAutomation.grantRuntimePermission(app.packageName, Manifest.permission.POST_NOTIFICATIONS)
        }
        runBlocking {
            app.container.sessionManager.cerrarSesion()
            app.container.preferenciasApp.marcarOnboardingVisto()
            app.container.preferenciasApp.cambiarDesbloqueoBiometrico(false)
        }
        escenario?.close()
        escenario = ActivityScenario.launch(MainActivity::class.java)
    }

    fun cerrar() {
        escenario?.close()
        escenario = null
    }

    /** Espera a que aparezca un texto (completo o como parte de otro). */
    fun esperarTexto(texto: String, parcial: Boolean = false) {
        esperar(hasText(texto, substring = parcial))
    }

    /** Espera un nodo; si no aparece, el error incluye lo que había en pantalla (esta tablet no deja leer el logcat). */
    private fun esperar(condicion: SemanticsMatcher) {
        try {
            regla.waitUntilAtLeastOneExists(condicion, ESPERA_MS)
        } catch (e: ComposeTimeoutException) {
            val pantalla = runCatching { regla.onAllNodes(isRoot()).onFirst().printToString(maxDepth = 60) }
                .getOrDefault("(sin pantalla)")
            throw AssertionError("No apareció: ${condicion.description}\n--- Pantalla ---\n$pantalla", e)
        }
    }

    /** Toca el primer elemento con ese texto (o que lo contiene, si [parcial]), llevándolo antes a la vista. */
    fun tocar(texto: String, parcial: Boolean = false) {
        // Texto visible o descripción de un ícono (ej: el botón central "Nuevo trámite")
        val conTexto = hasText(texto, substring = parcial) or hasContentDescription(texto, substring = parcial)
        esperar(conTexto)
        regla.waitForIdle()
        // Se prefiere lo que se puede tocar y no es un campo de texto (el buscador puede tener el mismo texto escrito)
        val tocables = regla.onAllNodes(conTexto and hasClickAction() and !hasSetTextAction())
        val nodo = if (tocables.fetchSemanticsNodes().isNotEmpty()) tocables.onFirst() else regla.onAllNodes(conTexto).onFirst()
        // Si está dentro de una lista o pantalla con desplazamiento, se lleva a la vista para que el toque llegue
        runCatching { nodo.performScrollTo() }
        nodo.performClick()
        regla.waitForIdle()
    }

    /** Escribe en el campo cuya etiqueta o pista es [etiqueta]. */
    fun escribir(etiqueta: String, valor: String) {
        esperar(hasSetTextAction() and hasText(etiqueta))
        val campo = regla.onAllNodes(hasSetTextAction() and hasText(etiqueta)).onFirst()
        campo.performTextReplacement("")
        campo.performTextInput(valor)
    }

    /** Baja por la lista hasta que el texto quede visible. */
    fun bajarHasta(texto: String) {
        esperar(hasScrollToNodeAction())
        regla.onAllNodes(hasScrollToNodeAction()).onFirst().performScrollToNode(hasText(texto))
    }

    // Sin sesión la app parte directo en el login
    fun iniciarSesion(correo: String) {
        escribir("Ingrese su correo", correo)
        escribir("Ingrese su contraseña", CLAVE_DEMO)
        tocarBotonIngresar()
    }

    fun tocarBotonIngresar() {
        // El título de la pantalla y el botón dicen lo mismo: el botón es el que se puede tocar.
        // Con el teclado abierto puede quedar tapado, por eso se lleva a la vista antes de tocarlo.
        regla.waitForIdle()
        val boton = regla.onAllNodes(hasText("Iniciar Sesión") and hasClickAction()).onFirst()
        runCatching { boton.performScrollTo() }
        boton.performClick()
        regla.waitForIdle()
    }

    /** Dibuja una firma de prueba (un zigzag) en el recuadro de firma. */
    fun dibujarFirma() {
        esperar(hasContentDescription("Recuadro para dibujar la firma"))
        val recuadro = regla.onAllNodes(hasContentDescription("Recuadro para dibujar la firma")).onFirst()
        runCatching { recuadro.performScrollTo() }
        recuadro.performTouchInput {
            down(Offset(width * 0.15f, height * 0.6f))
            moveTo(Offset(width * 0.35f, height * 0.3f))
            moveTo(Offset(width * 0.55f, height * 0.7f))
            moveTo(Offset(width * 0.85f, height * 0.4f))
            up()
        }
        regla.waitForIdle()
    }
}
