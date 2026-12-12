package cl.duoc.myapplication

import android.app.Application
import cl.duoc.myapplication.data.avisos.NotificacionesTramites
import cl.duoc.myapplication.data.avisos.ProgramadorRevisiones
import cl.duoc.myapplication.di.AppContainer
import cl.duoc.myapplication.di.crearContenedor

/**
 * Clase Application de la app (declarada en el AndroidManifest).
 * Crea el contenedor de dependencias una sola vez, al iniciar el proceso,
 * antes que cualquier Activity o ViewModel.
 */
class NotariaXApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        // Cada flavor (demo / xano) define su propio crearContenedor en src/<flavor>/
        container = crearContenedor(this)
        // F6-T2: canal "Estado de trámites" y revisión periódica de cambios
        NotificacionesTramites.crearCanal(this)
        ProgramadorRevisiones.programar(this)
    }
}
