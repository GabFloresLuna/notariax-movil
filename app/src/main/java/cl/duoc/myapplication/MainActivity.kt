package cl.duoc.myapplication

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.duoc.myapplication.data.avisos.NotificacionesTramites
import cl.duoc.myapplication.di.AppViewModelProvider
import cl.duoc.myapplication.model.PreferenciaTema
import cl.duoc.myapplication.navigation.appNavigation
import cl.duoc.myapplication.ui.screen.CandadoAppScreen
import cl.duoc.myapplication.ui.theme.NotariaxmovilTheme
import cl.duoc.myapplication.viewmodel.CandadoAppViewModel
import cl.duoc.myapplication.viewmodel.InicioViewModel

class MainActivity : ComponentActivity() {

    private val inicioViewModel: InicioViewModel by viewModels { AppViewModelProvider.Factory }

    // F6-T3: candado con huella simulada
    private val candadoViewModel: CandadoAppViewModel by viewModels { AppViewModelProvider.Factory }

    // F6-T2: trámite a abrir cuando se toca una notificación (notariax://tramite/{id})
    private var tramiteDesdeAviso by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        // Splash oficial de Android: se mantiene hasta saber con qué pantalla parte la app
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        splash.setKeepOnScreenCondition {
            inicioViewModel.destino.value == null || inicioViewModel.tema.value == null ||
                !candadoViewModel.uiState.value.evaluado
        }

        if (savedInstanceState == null) tramiteDesdeAviso = NotificacionesTramites.tramiteDesde(intent)

        enableEdgeToEdge()
        setContent {
            // F3-T7: el tema lo elige el usuario en su perfil (oscuro por defecto)
            val tema = inicioViewModel.tema.collectAsStateWithLifecycle().value ?: PreferenciaTema.OSCURO
            val oscuro = when (tema) {
                PreferenciaTema.OSCURO -> true
                PreferenciaTema.CLARO -> false
                PreferenciaTema.SISTEMA -> isSystemInDarkTheme()
            }
            NotariaxmovilTheme(darkTheme = oscuro) {
                val destino = inicioViewModel.destino.collectAsStateWithLifecycle().value
                val candado = candadoViewModel.uiState.collectAsStateWithLifecycle().value
                // Con el candado puesto, TalkBack no debe leer lo que queda debajo
                Box(if (candado.bloqueada) Modifier.clearAndSetSemantics { } else Modifier) {
                    if (destino != null) {
                        appNavigation(
                            inicio = destino,
                            tramiteDesdeAviso = tramiteDesdeAviso,
                            onTramiteAbierto = { tramiteDesdeAviso = null }
                        )
                    }
                }
                // El candado tapa la app (sin perder dónde estaba) hasta simular la huella
                if (candado.bloqueada) {
                    BackHandler { moveTaskToBack(true) }
                    CandadoAppScreen(estado = candado, onSimularHuella = candadoViewModel::simularHuella)
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        candadoViewModel.alVolver()
    }

    override fun onStop() {
        super.onStop()
        candadoViewModel.alPasarASegundoPlano()
    }

    // La app ya estaba abierta y se tocó una notificación
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        NotificacionesTramites.tramiteDesde(intent)?.let { tramiteDesdeAviso = it }
    }
}
