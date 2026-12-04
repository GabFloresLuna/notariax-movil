package cl.duoc.myapplication.data.session

import cl.duoc.myapplication.model.Rol
import kotlinx.coroutines.flow.SharedFlow

/**
 * Dueño único de la sesión: el token que usa la red y el aviso de "sesión expirada".
 * Es una interfaz para poder usar una sesión falsa en las pruebas y en el flavor demo.
 */
interface SessionManager {

    /** Emite un evento cada vez que el servidor rechaza el token (401) y la sesión se cierra. */
    val sesionExpirada: SharedFlow<Unit>

    /**
     * Token de la sesión abierta o null. Es síncrono porque lo llama el interceptor de OkHttp,
     * que ya corre en un hilo de red (nunca en el hilo principal).
     */
    fun tokenActual(): String?

    /** true si hay una sesión abierta. Seguro de llamar desde cualquier corrutina. */
    suspend fun haySesion(): Boolean

    /** Guarda la sesión. [rol] y [nombre] salen de auth/me (F5-T1); si no se conocen, es un cliente. */
    suspend fun iniciarSesion(correo: String, token: String, rol: Rol = Rol.CLIENTE, nombre: String = "")

    suspend fun cerrarSesion()

    /** Rol del usuario con sesión abierta (CLIENTE si no se conoce). */
    suspend fun rolActual(): Rol = Rol.CLIENTE

    /** Nombre para mostrar en el historial del trámite (ej: "Notario Demo"). */
    suspend fun nombreActual(): String = "Cliente"

    /** F6-T2: correo del usuario con sesión (null sin sesión); separa los avisos de cada usuario. */
    suspend fun correoActual(): String? = null

    /** El servidor rechazó el token: cierra la sesión y, si [notificar], avisa a la app. */
    suspend fun expirarSesion(notificar: Boolean = true)
}
