package cl.duoc.myapplication.di

import android.content.Context
import cl.duoc.myapplication.data.local.AppDatabase
import cl.duoc.myapplication.data.remote.RetrofitInstance
import cl.duoc.myapplication.data.repository.AuthRepository
import cl.duoc.myapplication.data.repository.AuthRepositoryImpl
import cl.duoc.myapplication.data.repository.ProcedureRepository
import cl.duoc.myapplication.data.repository.ProcedureRepositoryImpl

/**
 * Contenedor de dependencias: lo único que los ViewModels necesitan para construirse.
 * Es una interfaz para poder cambiar la implementación (por ejemplo, datos de demostración
 * en el flavor `demo`, tarea F0-T5) sin tocar los ViewModels.
 */
interface AppContainer {
    val authRepository: AuthRepository
    val procedureRepository: ProcedureRepository
}

/**
 * Implementación real: Room local + API de Xano. Cada objeto se crea una sola vez, cuando
 * se pide por primera vez.
 */
class DefaultAppContainer(context: Context) : AppContainer {

    private val appContext = context.applicationContext

    private val database: AppDatabase by lazy { AppDatabase.crear(appContext) }

    override val authRepository: AuthRepository by lazy {
        AuthRepositoryImpl(RetrofitInstance.api, database.usuarioDao())
    }

    override val procedureRepository: ProcedureRepository by lazy {
        ProcedureRepositoryImpl(RetrofitInstance.api, database.usuarioDao())
    }
}
