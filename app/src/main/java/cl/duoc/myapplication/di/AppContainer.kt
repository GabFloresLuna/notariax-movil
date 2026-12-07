package cl.duoc.myapplication.di

import android.content.Context
import android.content.pm.ApplicationInfo
import cl.duoc.myapplication.data.archivos.ArchivosAndroid
import cl.duoc.myapplication.data.archivos.ArchivosRepository
import cl.duoc.myapplication.data.avisos.DataStoreEstadosConocidos
import cl.duoc.myapplication.data.avisos.NotificacionesTramites
import cl.duoc.myapplication.data.avisos.RevisorDeTramites
import cl.duoc.myapplication.data.borrador.BorradorEnArchivo
import cl.duoc.myapplication.data.borrador.BorradorLocal
import cl.duoc.myapplication.data.firma.FirmaGuardadaEnArchivo
import cl.duoc.myapplication.data.firma.FirmaGuardadaRepository
import cl.duoc.myapplication.data.firma.MockProveedorFirma
import cl.duoc.myapplication.data.local.AppDatabase
import cl.duoc.myapplication.data.preferences.DataStorePreferenciasApp
import cl.duoc.myapplication.data.preferences.PreferenciasApp
import cl.duoc.myapplication.data.remote.ApiClient
import cl.duoc.myapplication.data.remote.ApiService
import cl.duoc.myapplication.data.remote.NetworkConfig
import cl.duoc.myapplication.data.repository.AdminRepository
import cl.duoc.myapplication.data.repository.AdminRepositoryImpl
import cl.duoc.myapplication.data.repository.AuthRepository
import cl.duoc.myapplication.data.repository.AuthRepositoryImpl
import cl.duoc.myapplication.data.repository.ProcedureRepository
import cl.duoc.myapplication.data.repository.ProcedureRepositoryImpl
import cl.duoc.myapplication.data.session.CifradorKeystore
import cl.duoc.myapplication.data.session.RoomSessionManager
import cl.duoc.myapplication.data.session.SessionManager
import cl.duoc.myapplication.domain.ProveedorFirmaAvanzada

/**
 * Contenedor de dependencias: lo único que los ViewModels necesitan para construirse.
 * Es una interfaz para poder cambiar la implementación (por ejemplo, datos de demostración
 * en el flavor `demo`, tarea F0-T5) sin tocar los ViewModels.
 */
interface AppContainer {
    val sessionManager: SessionManager
    val authRepository: AuthRepository
    val procedureRepository: ProcedureRepository
    val preferenciasApp: PreferenciasApp
    val archivos: ArchivosRepository
    val borradorLocal: BorradorLocal

    /** Firma avanzada: simulada en los dos flavors (F4-T2). */
    val proveedorFirma: ProveedorFirmaAvanzada

    /** Panel de administración (F5-T4). */
    val adminRepository: AdminRepository

    /** Avisos de cambios de estado de los trámites (F6-T2). */
    val revisorDeTramites: RevisorDeTramites

    /** F9-T1: firma guardada en el perfil, solo en este teléfono. */
    val firmaGuardada: FirmaGuardadaRepository
}

/**
 * Implementación real: Room local + API de Xano. Cada objeto se crea una sola vez, cuando
 * se pide por primera vez.
 */

/**
 * Contenedor que habla con un servidor real.
 * @param urlServidor URL base de la API; la entrega cada flavor (ej: xano) en su ContainerFactory.
 */
class DefaultAppContainer(context: Context, urlServidor: String) : AppContainer {

    // Se valida al crear el contenedor: una URL mal escrita falla al abrir la app, no a mitad de uso
    private val urlApi = NetworkConfig.urlServidor(urlServidor)

    private val appContext = context.applicationContext

    override val preferenciasApp: PreferenciasApp by lazy { DataStorePreferenciasApp(appContext) }

    // Opción A: los documentos guardados en Xano (base64) se descargan con GET archivo/{id}
    override val archivos: ArchivosRepository by lazy {
        ArchivosAndroid(appContext) { id ->
            val respuesta = try {
                api.getArchivo(id)
            } catch (e: retrofit2.HttpException) {
                // El visor muestra el mensaje tal cual
                throw java.io.IOException(
                    when (e.code()) {
                        401 -> "Tu sesión expiró, inicia sesión nuevamente"
                        403 -> "No tienes permiso para ver este documento"
                        404 -> "El documento ya no está en el servidor"
                        else -> "No se pudo descargar el documento (${e.code()})"
                    }
                )
            }
            val contenido = respuesta.contenido?.takeIf { it.isNotBlank() } ?: throw java.io.IOException("El documento llegó vacío")
            java.util.Base64.getDecoder().decode(contenido)
        }
    }

    override val borradorLocal: BorradorLocal by lazy { BorradorEnArchivo(appContext) }

    override val proveedorFirma: ProveedorFirmaAvanzada by lazy { MockProveedorFirma() }

    private val database: AppDatabase by lazy { AppDatabase.crear(appContext) }

    // Sesión única: la usan el interceptor de red y los repositorios
    override val sessionManager: SessionManager by lazy {
        RoomSessionManager(
            database.usuarioDao(),
            database.procedureDao(),
            // F7-T1: al salir no quedan en el teléfono el borrador ni los documentos abiertos o descargados
            alCerrarSesion = { borradorLocal.borrar(); archivos.borrarTemporales() },
            cifrador = CifradorKeystore()
        )
    }

    // El log HTTP solo se activa en builds debug
    private val esDebug = (appContext.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

    private val api: ApiService by lazy { ApiClient.crear(sessionManager, esDebug, urlApi) }

    override val authRepository: AuthRepository by lazy {
        AuthRepositoryImpl(api, database.usuarioDao(), sessionManager)
    }

    override val procedureRepository: ProcedureRepository by lazy {
        ProcedureRepositoryImpl(api, sessionManager, database.procedureDao(), archivos)
    }

    override val adminRepository: AdminRepository by lazy { AdminRepositoryImpl(api, sessionManager) }

    override val firmaGuardada: FirmaGuardadaRepository by lazy {
        FirmaGuardadaEnArchivo(appContext) { authRepository.getUsuarioLogueado() }
    }

    override val revisorDeTramites: RevisorDeTramites by lazy {
        RevisorDeTramites(sessionManager, procedureRepository, preferenciasApp, DataStoreEstadosConocidos(appContext)) { avisos ->
            NotificacionesTramites.mostrar(appContext, avisos)
        }
    }
}
