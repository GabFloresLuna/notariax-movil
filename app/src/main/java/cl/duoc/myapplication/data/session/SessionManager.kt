package cl.duoc.myapplication.data.session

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

    /** El servidor rechazó el token: cierra la sesión y, si [notificar], avisa a la app. */
    suspend fun expirarSesion(notificar: Boolean = true)
}
