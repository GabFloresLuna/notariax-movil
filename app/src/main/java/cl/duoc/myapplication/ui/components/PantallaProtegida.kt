package cl.duoc.myapplication.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ApplicationInfo
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext

/**
 * F7-T1: mientras esta pantalla esté visible, Android no permite capturas ni grabaciones y la
 * oculta en "Recientes" (FLAG_SECURE). Se usa en firma, validación de identidad y visor.
 *
 * Solo en builds release: en debug se necesitan capturas para el informe y la demo (F8-T6).
 */
@Composable
fun PantallaProtegida() {
    val contexto = LocalContext.current
    DisposableEffect(contexto) {
        val ventana = contexto.buscarActivity()?.window
        val proteger = ventana != null && !esDebug(contexto)
        if (proteger) ventana?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose {
            if (proteger) ventana?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }
}

private fun esDebug(contexto: Context): Boolean =
    (contexto.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

private tailrec fun Context.buscarActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.buscarActivity()
    else -> null
}
