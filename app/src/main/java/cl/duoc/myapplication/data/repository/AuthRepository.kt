package cl.duoc.myapplication.data.repository

import cl.duoc.myapplication.model.PerfilUsuario

/**
 * Interfaz que define las operaciones de autenticación.
 * Usar una interfaz nos permite cambiar la implementación (ej: pasar de Mock a Firebase)
 * sin tener que cambiar el resto de la aplicación.
 */
interface AuthRepository {
    
    /**
     * Intenta iniciar sesión con las credenciales dadas.
     * @return Result.success(Unit) si es correcto, Result.failure(Exception) si falla.
     */
    suspend fun login(correo: String, password: String): Result<Unit>

    /**
     * Registra un nuevo usuario en el sistema.
     */
    suspend fun registerUser(
        nombre: String,
        apellidos: String,
        rut: String,
        correo: String,
        password: String
    ): Result<Unit>

    // Solicita la recuperación de contraseña a Xano (POST auth/recover)
    suspend fun recoverPassword(correo: String): Result<Unit>

    // Devuelve el correo del usuario con sesión abierta, o null si no hay nadie
    suspend fun getUsuarioLogueado(): String?

    /** F3-T7: datos del usuario con sesión abierta (nombre, RUT, rol, persona o empresa). */
    suspend fun getPerfil(): Result<PerfilUsuario>

    // Cierra la sesión guardada en el teléfono
    suspend fun logout()
}
