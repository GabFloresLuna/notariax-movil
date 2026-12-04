package cl.duoc.myapplication.data.repository

import cl.duoc.myapplication.data.local.UsuarioDao
import cl.duoc.myapplication.data.remote.ApiService
import cl.duoc.myapplication.data.session.SessionManager
import cl.duoc.myapplication.model.ApiError
import cl.duoc.myapplication.model.LoginRequest
import cl.duoc.myapplication.model.MeResponse
import cl.duoc.myapplication.model.PerfilUsuario
import cl.duoc.myapplication.model.Rol
import cl.duoc.myapplication.model.TipoCuenta
import cl.duoc.myapplication.model.RecoverRequest
import cl.duoc.myapplication.model.SignupRequest
import com.google.gson.Gson
import com.google.gson.JsonSyntaxException
import retrofit2.HttpException
import java.io.IOException

class AuthRepositoryImpl(
    private val api: ApiService,
    // Room: para saber quién tiene la sesión abierta
    private val usuarioDao: UsuarioDao,
    // Guarda y cierra la sesión (el token lo agrega AuthInterceptor en cada petición)
    private val sessionManager: SessionManager
) : AuthRepository {

    // Xano gratis permite pocas peticiones, así que el token se valida una sola vez por sesión.
    // El AppContainer crea un único repositorio, por eso basta una variable de instancia.
    private var tokenValidado = false

    override suspend fun login(correo: String, password: String): Result<Unit> {
        return try {
            val respuesta = api.login(LoginRequest(email = correo, password = password))
            // Guardamos la sesión abierta y el token (la contraseña no se guarda)
            sessionManager.iniciarSesion(correo, respuesta.authToken)
            // F5-T1: con el token ya guardado se pregunta quién es (rol y nombre) para elegir sus pantallas
            guardarRol(correo, respuesta.authToken)
            tokenValidado = true
            Result.success(Unit)
        } catch (e: HttpException) {
            // F7-T2: un servidor caído o saturado no es una clave incorrecta
            Result.failure(if (e.code() == 429 || e.code() >= 500) errorHttpComun(e.code())!! else Exception("Correo o contraseña incorrectos"))
        } catch (e: IOException) {
            Result.failure(Exception("Sin conexión con el servidor"))
        }
    }

    override suspend fun registerUser(
        nombre: String, apellidos: String, rut: String, correo: String, password: String
    ): Result<Unit> {
        return try {
            api.signup(
                SignupRequest(
                    name = nombre,
                    apellidos = apellidos,
                    rut = rut,
                    email = correo.trim(),
                    password = password
                )
            )
            Result.success(Unit)
        } catch (e: HttpException) {
            // Xano responde 403 cuando el correo ya existe; cualquier otro código es otro problema
            if (e.code() == 403) {
                Result.failure(Exception("Este correo ya está registrado"))
            } else {
                Result.failure(errorHttpComun(e.code()) ?: Exception("No se pudo crear el usuario: ${mensajeDelServidor(e)}"))
            }
        } catch (e: IOException) {
            Result.failure(Exception("Sin conexión con el servidor"))
        }
    }

    // Xano responde siempre lo mismo, exista o no el correo
    override suspend fun recoverPassword(correo: String): Result<Unit> {
        return try {
            api.recover(RecoverRequest(email = correo))
            Result.success(Unit)
        } catch (e: HttpException) {
            Result.failure(errorHttpComun(e.code()) ?: Exception("No se pudo enviar la solicitud"))
        } catch (e: IOException) {
            Result.failure(Exception("Sin conexión con el servidor"))
        }
    }

    // Devuelve el correo si la sesión sigue válida en Xano (se consulta solo la primera vez); si el token venció (401), cierra la sesión
    override suspend fun getUsuarioLogueado(): String? {
        val usuario = usuarioDao.obtenerLogueado() ?: return null
        if (tokenValidado) return usuario.correo

        return try {
            val yo = api.me()
            // Sesiones guardadas antes de F5-T1 no tenían el rol: se actualiza aquí
            // F7-T1: el token de Room está cifrado; se usa el que entrega la sesión, ya descifrado
            sessionManager.tokenActual()?.let { token ->
                sessionManager.iniciarSesion(usuario.correo, token, yo.aPerfil().rol, yo.aPerfil().nombreCompleto)
            }
            tokenValidado = true
            usuario.correo
        } catch (e: HttpException) {
            if (e.code() == 401) {
                // AuthInterceptor ya cerró la sesión guardada
                null
            } else {
                usuario.correo
            }
        } catch (e: IOException) {
            // Sin internet no podemos validar el token, se mantiene la sesión guardada
            usuario.correo
        }
    }

    override suspend fun getPerfil(): Result<PerfilUsuario> {
        if (!sessionManager.haySesion()) return Result.failure(SesionExpiradaException())
        return try {
            Result.success(api.me().aPerfil())
        } catch (e: HttpException) {
            // En un 401 AuthInterceptor ya cerró la sesión
            Result.failure(errorHttpComun(e.code()) ?: Exception("No se pudo cargar tu perfil (${mensajeDelServidor(e)})"))
        } catch (e: IOException) {
            Result.failure(SinConexionException())
        }
    }

    // Si auth/me falla, la sesión sigue abierta como cliente (se corrige al validar el token)
    private suspend fun guardarRol(correo: String, token: String) {
        try {
            val perfil = api.me().aPerfil()
            sessionManager.iniciarSesion(correo, token, perfil.rol, perfil.nombreCompleto)
        } catch (_: HttpException) {
        } catch (_: IOException) {
        }
    }

    private fun MeResponse.aPerfil() = PerfilUsuario(
        nombre = name.orEmpty(),
        apellidos = apellidos.orEmpty(),
        rut = rut.orEmpty(),
        correo = email.orEmpty(),
        rol = Rol.entries.firstOrNull { it.name.equals(role, ignoreCase = true) } ?: Rol.CLIENTE,
        tipo = TipoCuenta.desdeServidor(tipo)
    )

    override suspend fun logout() {
        tokenValidado = false
        sessionManager.cerrarSesion()
    }

    // Saca el mensaje que Xano envía en el cuerpo del error (por ejemplo "Invalid email format.")
    private fun mensajeDelServidor(e: HttpException): String {
        val cuerpo = e.response()?.errorBody()?.string() ?: return "error ${e.code()}"
        return try {
            Gson().fromJson(cuerpo, ApiError::class.java)?.message ?: "error ${e.code()}"
        } catch (ex: JsonSyntaxException) {
            "error ${e.code()}"
        }
    }
}
