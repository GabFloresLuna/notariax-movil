package cl.duoc.myapplication.demo

import cl.duoc.myapplication.data.session.SessionManager
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/** Sesión de demostración: vive solo en memoria (al cerrar la app hay que volver a entrar). */
class DemoSessionManager : SessionManager {

    private val _sesionExpirada = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    override val sesionExpirada: SharedFlow<Unit> = _sesionExpirada.asSharedFlow()

    @Volatile var correoActual: String? = null
        private set
    @Volatile private var token: String? = null

    override fun tokenActual(): String? = token

    override suspend fun haySesion(): Boolean = token != null

    override suspend fun iniciarSesion(correo: String, token: String) {
        correoActual = correo
        this.token = token
    }

    override suspend fun cerrarSesion() {
        correoActual = null
        token = null
    }

    override suspend fun expirarSesion(notificar: Boolean) {
        cerrarSesion()
        if (notificar) _sesionExpirada.tryEmit(Unit)
    }
}
