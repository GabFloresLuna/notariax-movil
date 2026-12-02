package cl.duoc.myapplication.demo

import cl.duoc.myapplication.data.repository.AuthRepository
import kotlinx.coroutines.delay

/** Autenticación de demostración: usuarios en memoria, sin servidor. */
class DemoAuthRepository(
    private val sesion: DemoSessionManager
) : AuthRepository {

    // correo -> contraseña (los usuarios nuevos solo duran mientras la app esté abierta)
    private val usuarios = DemoData.correosDemo.associateWith { DemoData.PASSWORD_DEMO }.toMutableMap()

    override suspend fun login(correo: String, password: String): Result<Unit> {
        delay(SIMULACION_MS)
        val correoLimpio = correo.trim().lowercase()
        if (usuarios[correoLimpio] != password) {
            return Result.failure(Exception("Correo o contraseña incorrectos"))
        }
        sesion.iniciarSesion(correoLimpio, "token-demo")
        return Result.success(Unit)
    }

    override suspend fun registerUser(
        nombre: String, apellidos: String, rut: String, correo: String, password: String
    ): Result<Unit> {
        delay(SIMULACION_MS)
        val correoLimpio = correo.trim().lowercase()
        if (correoLimpio in usuarios) {
            return Result.failure(Exception("Este correo ya está registrado"))
        }
        usuarios[correoLimpio] = password
        return Result.success(Unit)
    }

    override suspend fun recoverPassword(correo: String): Result<Unit> {
        delay(SIMULACION_MS)
        return Result.success(Unit)
    }

    override suspend fun getUsuarioLogueado(): String? = sesion.correoActual

    override suspend fun logout() {
        sesion.cerrarSesion()
    }

    private companion object {
        const val SIMULACION_MS = 400L
    }
}
