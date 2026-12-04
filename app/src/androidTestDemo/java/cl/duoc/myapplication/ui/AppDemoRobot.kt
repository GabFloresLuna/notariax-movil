package cl.duoc.myapplication.ui

import android.Manifest
import android.os.Build
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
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
        regla.waitUntilAtLeastOneExists(hasText(texto, substring = parcial), ESPERA_MS)
    }

    fun tocar(texto: String) {
        esperarTexto(texto)
        regla.onAllNodes(hasText(texto)).onFirst().performClick()
    }

    /** Escribe en el campo cuya etiqueta o pista es [etiqueta]. */
    fun escribir(etiqueta: String, valor: String) {
        regla.waitUntilAtLeastOneExists(hasSetTextAction() and hasText(etiqueta), ESPERA_MS)
        val campo = regla.onAllNodes(hasSetTextAction() and hasText(etiqueta)).onFirst()
        campo.performTextReplacement("")
        campo.performTextInput(valor)
    }

    /** Baja por la lista hasta que el texto quede visible. */
    fun bajarHasta(texto: String) {
        regla.waitUntilAtLeastOneExists(hasScrollToNodeAction(), ESPERA_MS)
        regla.onAllNodes(hasScrollToNodeAction()).onFirst().performScrollToNode(hasText(texto))
    }

    fun iniciarSesion(correo: String) {
        tocar("Iniciar sesión")
        escribir("Ingrese su correo", correo)
        escribir("Ingrese su contraseña", CLAVE_DEMO)
        tocarBotonIngresar()
    }

    fun tocarBotonIngresar() {
        // El título de la pantalla y el botón dicen lo mismo: el botón es el que se puede tocar
        regla.onAllNodes(hasText("Iniciar Sesión") and hasClickAction()).onFirst().performClick()
    }
}
