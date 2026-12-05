package cl.duoc.myapplication.demo

import cl.duoc.myapplication.data.repository.AuthRepository
import cl.duoc.myapplication.data.repository.SinSesionException
import cl.duoc.myapplication.model.PerfilUsuario
import cl.duoc.myapplication.model.Rol
import cl.duoc.myapplication.model.TipoCuenta
import kotlinx.coroutines.delay

/** Autenticación de demostración: usuarios en memoria, sin servidor. */
class DemoAuthRepository(
    private val sesion: DemoSessionManager
) : AuthRepository {

    // correo -> contraseña (los usuarios nuevos solo duran mientras la app esté abierta)
    private val usuarios = DemoData.correosDemo.associateWith { DemoData.PASSWORD_DEMO }.toMutableMap()

    // correo -> datos del perfil (F3-T7), todos ficticios
    private val perfiles = mutableMapOf(
        perfil("Cliente", "Demo", 11111111, "cliente.demo@notariax.test", Rol.CLIENTE, TipoCuenta.PERSONA),
        perfil("Empresa Demo SpA", "", 76123456, "empresa.demo@notariax.test", Rol.CLIENTE, TipoCuenta.EMPRESA),
        perfil("Notario", "Demo", 12345678, "notario.demo@notariax.test", Rol.NOTARIO, TipoCuenta.PERSONA),
        perfil("Admin", "Demo", 13131313, "admin.demo@notariax.test", Rol.ADMIN, TipoCuenta.PERSONA)
    )

    private fun perfil(nombre: String, apellidos: String, rut: Int, correo: String, rol: Rol, tipo: TipoCuenta) =
        correo to PerfilUsuario(nombre, apellidos, DemoData.rut(rut), correo, rol, tipo)

    override suspend fun login(correo: String, password: String): Result<Unit> {
        delay(SIMULACION_MS)
        val correoLimpio = correo.trim().lowercase()
        if (usuarios[correoLimpio] != password) {
            return Result.failure(Exception("Correo o contraseña incorrectos"))
        }
        val perfil = perfiles[correoLimpio]
        sesion.iniciarSesion(
            correo = correoLimpio,
            token = "token-demo",
            rol = perfil?.rol ?: Rol.CLIENTE,
            nombre = perfil?.nombreCompleto.orEmpty()
        )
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
        perfiles[correoLimpio] = PerfilUsuario(nombre.trim(), apellidos.trim(), rut.trim(), correoLimpio, Rol.CLIENTE, TipoCuenta.PERSONA)
        return Result.success(Unit)
    }

    override suspend fun recoverPassword(correo: String): Result<Unit> {
        delay(SIMULACION_MS)
        return Result.success(Unit)
    }

    override suspend fun getUsuarioLogueado(): String? = sesion.correoActual

    override suspend fun getPerfil(): Result<PerfilUsuario> {
        val correo = sesion.correoActual ?: return Result.failure(SinSesionException())
        delay(SIMULACION_MS)
        val perfil = perfiles[correo]
            ?: PerfilUsuario(correo.substringBefore('@'), "", "", correo, Rol.CLIENTE, TipoCuenta.PERSONA)
        return Result.success(perfil)
    }

    /** F5-T4: todas las cuentas (las 4 de demostración y las registradas en esta sesión), para el panel admin. */
    fun perfiles(): List<PerfilUsuario> = perfiles.values.toList()

    override suspend fun logout() {
        sesion.cerrarSesion()
    }

    private companion object {
        const val SIMULACION_MS = 400L
    }
}
