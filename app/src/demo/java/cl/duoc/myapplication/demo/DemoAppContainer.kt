package cl.duoc.myapplication.demo

import android.content.Context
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
import cl.duoc.myapplication.data.preferences.DataStorePreferenciasApp
import cl.duoc.myapplication.data.preferences.PreferenciasApp
import cl.duoc.myapplication.data.repository.AdminRepository
import cl.duoc.myapplication.data.repository.AuthRepository
import cl.duoc.myapplication.data.repository.ProcedureRepository
import cl.duoc.myapplication.data.session.SessionManager
import cl.duoc.myapplication.di.AppContainer
import cl.duoc.myapplication.domain.ProveedorFirmaAvanzada

/** Contenedor del flavor demo: nada de red ni de Room, todo en memoria (salvo preferencias como el onboarding). */
class DemoAppContainer(context: Context) : AppContainer {

    override val borradorLocal: BorradorLocal = BorradorEnArchivo(context)

    override val proveedorFirma: ProveedorFirmaAvanzada = MockProveedorFirma()

    // F7-T1: al salir también se borran las copias temporales de documentos (la lambda corre al cerrar sesión)
    private val sesionDemo = DemoSessionManager(
        alCerrarSesion = { borradorLocal.borrar(); archivos.borrarTemporales() },
        alIniciarSesion = { borradorLocal.borrar() }
    )

    override val sessionManager: SessionManager = sesionDemo
    private val authDemo = DemoAuthRepository(sesionDemo)
    override val authRepository: AuthRepository = authDemo
    override val preferenciasApp: PreferenciasApp = DataStorePreferenciasApp(context)
    override val archivos: ArchivosRepository = ArchivosAndroid(context)
    private val tramitesDemo = DemoProcedureRepository(sesionDemo, archivos = archivos)
    override val procedureRepository: ProcedureRepository = tramitesDemo
    override val adminRepository: AdminRepository = DemoAdminRepository(sesionDemo, tramitesDemo, authDemo)

    // F9-T1: la firma guardada sí queda en el teléfono (archivo privado), separada por cuenta demo
    override val firmaGuardada: FirmaGuardadaRepository = FirmaGuardadaEnArchivo(context) { authDemo.getUsuarioLogueado() }

    // F6-T2: en la demo los cambios los hace el notario demo en el mismo teléfono
    private val appContext = context.applicationContext
    override val revisorDeTramites: RevisorDeTramites =
        RevisorDeTramites(sesionDemo, tramitesDemo, preferenciasApp, DataStoreEstadosConocidos(appContext)) { avisos ->
            NotificacionesTramites.mostrar(appContext, avisos)
        }
}
