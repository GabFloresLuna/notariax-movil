package cl.duoc.myapplication

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import cl.duoc.myapplication.model.PreferenciaTema
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.duoc.myapplication.di.AppViewModelProvider
import cl.duoc.myapplication.navigation.appNavigation
import cl.duoc.myapplication.ui.theme.NotariaxmovilTheme
import cl.duoc.myapplication.viewmodel.InicioViewModel

class MainActivity : ComponentActivity() {

    private val inicioViewModel: InicioViewModel by viewModels { AppViewModelProvider.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Splash oficial de Android: se mantiene hasta saber con qué pantalla parte la app
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        splash.setKeepOnScreenCondition { inicioViewModel.destino.value == null || inicioViewModel.tema.value == null }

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
                if (destino != null) {
                    appNavigation(destino)
                }
            }
        }
    }
}
