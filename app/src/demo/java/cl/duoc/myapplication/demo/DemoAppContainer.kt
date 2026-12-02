package cl.duoc.myapplication.demo

import cl.duoc.myapplication.data.repository.AuthRepository
import cl.duoc.myapplication.data.repository.ProcedureRepository
import cl.duoc.myapplication.data.session.SessionManager
import cl.duoc.myapplication.di.AppContainer

/** Contenedor del flavor demo: nada de red ni de Room, todo en memoria. */
class DemoAppContainer : AppContainer {

    private val sesionDemo = DemoSessionManager()

    override val sessionManager: SessionManager = sesionDemo
    override val authRepository: AuthRepository = DemoAuthRepository(sesionDemo)
    override val procedureRepository: ProcedureRepository = DemoProcedureRepository(sesionDemo)
}
