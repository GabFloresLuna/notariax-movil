package cl.duoc.myapplication.demo

import cl.duoc.myapplication.data.session.SessionManager
import cl.duoc.myapplication.model.Rol
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/** Sesión de demostración: vive solo en memoria (al cerrar la app hay que volver a entrar). */
class DemoSessionManager(
    // F3-T5: al cerrar sesión se borra el borrador del asistente (no debe verlo otro usuario)
    private val alCerrarSesion: suspend () -> Unit = {}
) : SessionManager {

    private val _sesionExpirada = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    override val sesionExpirada: SharedFlow<Unit> = _sesionExpirada.asSharedFlow()

    @Volatile var correoActual: String? = null
        private set

    @Volatile private var token: String? = null

    override fun tokenActual(): String? = token

    override suspend fun haySesion(): Boolean = token != null

    // En la demo el rol sale del correo (ver rolActual), no de lo que se entregue aquí
    override suspend fun iniciarSesion(correo: String, token: String, rol: Rol, nombre: String) {
        correoActual = correo
        this.token = token
    }

    override suspend fun cerrarSesion() {
        correoActual = null
        token = null
        alCerrarSesion()
    }

    // El rol sale del correo demo: notario.demo@… es notario, admin.demo@… es admin
    override suspend fun rolActual(): Rol = when (correoActual?.substringBefore('.')) {
        "notario" -> Rol.NOTARIO
        "admin" -> Rol.ADMIN
        else -> Rol.CLIENTE
    }

    override suspend fun correoActual(): String? = correoActual

    override suspend fun nombreActual(): String = when (correoActual?.substringBefore('.')) {
        "notario" -> "Notario Demo"
        "admin" -> "Admin Demo"
        "empresa" -> "Empresa Demo SpA"
        else -> "Cliente Demo"
    }

    override suspend fun expirarSesion(notificar: Boolean) {
        cerrarSesion()
        if (notificar) _sesionExpirada.tryEmit(Unit)
    }
}
