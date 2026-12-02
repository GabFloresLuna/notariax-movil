package cl.duoc.myapplication.data.remote

import cl.duoc.myapplication.data.session.SessionManager
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Agrega "Authorization: Bearer <token>" a cada petición y maneja el 401 en un solo lugar:
 * si Xano rechaza el token, cierra la sesión y avisa a la app (ver SessionManager).
 *
 * El mismo cliente sirve endpoints públicos y privados, por eso si no hay token la petición
 * sigue sin encabezado (el servidor responderá 401 si el endpoint lo exige).
 */
class AuthInterceptor(
    private val sessionManager: SessionManager
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val ruta = original.url.encodedPath
        val esPublico = RUTAS_PUBLICAS.any { ruta.endsWith(it) }

        val token = if (esPublico) null else sessionManager.tokenActual()
        val peticion = if (token != null) {
            original.newBuilder().header("Authorization", "Bearer $token").build()
        } else {
            original
        }

        val respuesta = chain.proceed(peticion)

        // Un 401 en login/registro es "credenciales malas", no una sesión vencida
        if (respuesta.code == 401 && !esPublico) {
            // Al validar la sesión al abrir la app (auth/me) se cierra en silencio, sin redirigir
            val notificar = !ruta.endsWith(RUTA_ME)
            runBlocking { sessionManager.expirarSesion(notificar) }
        }
        return respuesta
    }

    private companion object {
        val RUTAS_PUBLICAS = listOf("/auth/login", "/auth/signup", "/auth/recover")
        const val RUTA_ME = "/auth/me"
    }
}
