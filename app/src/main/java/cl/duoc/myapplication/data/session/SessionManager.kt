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

    suspend fun iniciarSesion(correo: String, token: String)

    suspend fun cerrarSesion()

    /**
     * Rol del usuario con sesión abierta. Mientras Xano no entregue `role` en auth/me
     * (F2-T2, F5-T1), la sesión real se considera de un cliente.
     */
    suspend fun rolActual(): Rol = Rol.CLIENTE

    /** Nombre para mostrar en el historial del trámite (ej: "Notario Demo"). */
    suspend fun nombreActual(): String = "Cliente"

    /** El servidor rechazó el token: cierra la sesión y, si [notificar], avisa a la app. */
    suspend fun expirarSesion(notificar: Boolean = true)
}
