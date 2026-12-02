package cl.duoc.myapplication.data.session

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/** Sesión falsa en memoria para las pruebas: no usa Room ni Android. */
class FakeSessionManager(var token: String? = null) : SessionManager {

    private val _sesionExpirada = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    override val sesionExpirada: SharedFlow<Unit> = _sesionExpirada.asSharedFlow()

    var vecesExpirada = 0
        private set
    var ultimoNotificar: Boolean? = null
        private set

    override fun tokenActual(): String? = token

    override suspend fun haySesion(): Boolean = token != null

    override suspend fun iniciarSesion(correo: String, token: String) {
        this.token = token
    }

    override suspend fun cerrarSesion() {
        token = null
    }

    override suspend fun expirarSesion(notificar: Boolean) {
        vecesExpirada++
        ultimoNotificar = notificar
        token = null
        if (notificar) _sesionExpirada.tryEmit(Unit)
    }
}
