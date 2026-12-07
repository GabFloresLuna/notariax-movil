package cl.duoc.myapplication.demo

import cl.duoc.myapplication.data.session.SessionManager
import cl.duoc.myapplication.model.Rol
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/** Sesión de demostración: vive solo en memoria (al cerrar la app hay que volver a entrar). */
class DemoSessionManager(
    // F3-T5: al cerrar sesión se borra el borrador del asistente (no debe verlo otro usuario)
    private val alCerrarSesion: suspend () -> Unit = {},
    // F9-T3: la demo vive en memoria; un borrador que quedó de una ejecución anterior
    // (o de otra cuenta) ya no corresponde a nada, así que se limpia al entrar
    private val alIniciarSesion: suspend () -> Unit = {}
) : SessionManager {

    private val _sesionExpirada = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    override val sesionExpirada: SharedFlow<Unit> = _sesionExpirada.asSharedFlow()

    @Volatile var correoActual: String? = null
        private set

    @Volatile private var token: String? = null

    override fun tokenActual(): String? = token

    override suspend fun haySesion(): Boolean = token != null

    @Volatile private var rol: Rol = Rol.CLIENTE

    @Volatile private var nombre: String = ""

    // El rol y el nombre son los del perfil que inició sesión (una cuenta nueva es siempre cliente)
    override suspend fun iniciarSesion(correo: String, token: String, rol: Rol, nombre: String) {
        correoActual = correo
        this.token = token
        this.rol = rol
        this.nombre = nombre
        alIniciarSesion()
    }

    override suspend fun cerrarSesion() {
        correoActual = null
        token = null
        rol = Rol.CLIENTE
        nombre = ""
        alCerrarSesion()
    }

    override suspend fun rolActual(): Rol = rol

    override suspend fun correoActual(): String? = correoActual

    override suspend fun nombreActual(): String = nombre.ifBlank { correoActual?.substringBefore('@').orEmpty() }

    override suspend fun expirarSesion(notificar: Boolean) {
        cerrarSesion()
        if (notificar) _sesionExpirada.tryEmit(Unit)
    }
}
