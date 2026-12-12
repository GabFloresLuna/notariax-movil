package cl.duoc.myapplication.data.session

import cl.duoc.myapplication.data.local.ProcedureDao
import cl.duoc.myapplication.data.local.UsuarioDao
import cl.duoc.myapplication.data.local.UsuarioEntity
import cl.duoc.myapplication.model.Rol
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext

/**
 * Sesión guardada en Room (tabla usuarios) con el token también en memoria, para que el
 * interceptor no consulte la base de datos en cada petición.
 */
class RoomSessionManager(
    private val usuarioDao: UsuarioDao,
    // Al cerrar sesión se borra la caché de trámites para que no la vea otro usuario
    private val procedureDao: ProcedureDao,
    // F3-T5: también se borra el borrador del asistente guardado en el teléfono
    private val alCerrarSesion: suspend () -> Unit = {},
    // F7-T1: el token se guarda cifrado (Android Keystore); null = texto plano (pruebas)
    private val cifrador: CifradorToken? = null
) : SessionManager {

    private val _sesionExpirada = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    override val sesionExpirada: SharedFlow<Unit> = _sesionExpirada.asSharedFlow()

    @Volatile private var token: String? = null

    @Volatile private var cargado = false

    override fun tokenActual(): String? {
        if (!cargado) {
            // Primera vez tras abrir la app: se lee de Room (el interceptor corre en un hilo de red)
            token = runBlocking { leerToken() }
            cargado = true
        }
        return token
    }

    private fun guardable(token: String): String = cifrador?.cifrar(token) ?: token

    /**
     * Token guardado, ya descifrado. Uno de una versión anterior (sin cifrar) se cifra y se vuelve
     * a guardar; si no se puede descifrar (se borró la clave), la sesión se cierra.
     */
    private suspend fun leerToken(): String? {
        val usuario = usuarioDao.obtenerLogueado() ?: return null
        val guardado = usuario.token.takeIf { it.isNotEmpty() } ?: return null
        if (cifrador == null) return guardado
        if (!guardado.startsWith(CifradorToken.PREFIJO)) {
            usuarioDao.insertar(usuario.copy(token = cifrador.cifrar(guardado)))
            return guardado
        }
        return cifrador.descifrar(guardado) ?: run {
            usuarioDao.cerrarSesion()
            null
        }
    }

    override suspend fun haySesion(): Boolean = withContext(Dispatchers.IO) { tokenActual() != null }

    override suspend fun iniciarSesion(correo: String, token: String, rol: Rol, nombre: String) {
        // La contraseña nunca se guarda
        usuarioDao.insertar(
            UsuarioEntity(correo = correo, password = "", logueado = true, token = guardable(token), rol = rol.name, nombre = nombre)
        )
        this.token = token
        cargado = true
    }

    override suspend fun cerrarSesion() {
        usuarioDao.cerrarSesion()
        procedureDao.borrarTodosLosTramites()
        procedureDao.borrarTodosLosDocumentos()
        alCerrarSesion()
        token = null
        cargado = true
    }

    override suspend fun rolActual(): Rol {
        val guardado = usuarioDao.obtenerLogueado()?.rol
        return Rol.entries.firstOrNull { it.name == guardado } ?: Rol.CLIENTE
    }

    override suspend fun correoActual(): String? = usuarioDao.obtenerLogueado()?.correo

    override suspend fun nombreActual(): String =
        usuarioDao.obtenerLogueado()?.nombre?.takeIf { it.isNotBlank() } ?: "Cliente"

    override suspend fun expirarSesion(notificar: Boolean) {
        cerrarSesion()
        if (notificar) _sesionExpirada.tryEmit(Unit)
    }
}
