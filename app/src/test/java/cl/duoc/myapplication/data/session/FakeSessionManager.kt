package cl.duoc.myapplication.data.session

import cl.duoc.myapplication.model.Rol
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

    var rol: Rol = Rol.CLIENTE
    var nombre: String = ""
    var correo: String? = null

    override suspend fun correoActual(): String? = if (token != null) correo else null

    override suspend fun iniciarSesion(correo: String, token: String, rol: Rol, nombre: String) {
        this.correo = correo
        this.token = token
        this.rol = rol
        this.nombre = nombre
    }

    override suspend fun rolActual(): Rol = rol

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
