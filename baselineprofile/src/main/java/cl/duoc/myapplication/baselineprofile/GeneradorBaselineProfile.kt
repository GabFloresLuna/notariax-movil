package cl.duoc.myapplication.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Genera el Baseline Profile (F7-T6): recorre lo que hace casi todo usuario al abrir la app
 * (arranque, bienvenida, inicio de sesión, inicio y "Mis trámites") para que esas pantallas
 * se compilen por adelantado al instalar y no se sientan lentas la primera vez.
 *
 * Usa la versión demo con el cliente ficticio `cliente.demo@notariax.test`.
 * Ejecutar con un teléfono conectado: `./gradlew :app:generateDemoReleaseBaselineProfile`.
 */
@RunWith(AndroidJUnit4::class)
class GeneradorBaselineProfile {

    @get:Rule
    val regla = BaselineProfileRule()

    @Test
    fun generar() {
        val paquete = InstrumentationRegistry.getArguments().getString("targetAppId")
            ?: "cl.duoc.myapplication.demo"

        regla.collect(packageName = paquete, includeInStartupProfile = true) {
            pressHome()
            startActivityAndWait()
            recorrer(device)
        }
    }

    private fun recorrer(device: UiDevice) {
        // Bienvenida: solo aparece la primera vez
        device.wait(Until.findObject(By.text("Saltar")), ESPERA)?.click()

        // Si la sesión quedó abierta de una vuelta anterior, se salta el inicio de sesión
        if (!device.wait(Until.hasObject(By.textStartsWith("Hola")), ESPERA)) {
            device.wait(Until.findObject(By.text("Iniciar sesión")), ESPERA)?.click()
            device.wait(Until.hasObject(By.clazz("android.widget.EditText")), ESPERA)
            val campos = device.findObjects(By.clazz("android.widget.EditText"))
            if (campos.size >= 2) {
                campos[0].text = "cliente.demo@notariax.test"
                campos[1].text = "demo1234"
                device.pressBack() // cierra el teclado
                device.findObject(By.text("Iniciar Sesión"))?.click()
            }
            device.wait(Until.hasObject(By.textStartsWith("Hola")), ESPERA_LARGA)
        }

        // Inicio: bajar y subir la lista
        device.findObject(By.scrollable(true))?.let { lista ->
            lista.fling(Direction.DOWN)
            lista.fling(Direction.UP)
        }

        // Mis trámites
        device.findObject(By.text("Mis trámites"))?.click()
        device.waitForIdle()
        device.findObject(By.scrollable(true))?.fling(Direction.DOWN)
        device.pressBack()
        device.waitForIdle()
    }

    private companion object {
        const val ESPERA = 3_000L
        const val ESPERA_LARGA = 10_000L
    }
}
