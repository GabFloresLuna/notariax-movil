package cl.duoc.myapplication.data.repository

import cl.duoc.myapplication.data.remote.ApiService
import cl.duoc.myapplication.data.session.SessionManager
import cl.duoc.myapplication.domain.UsuarioResumen
import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.TipoCuenta
import retrofit2.HttpException
import java.io.IOException

/** Panel de administración contra Xano: `GET admin/tramites` y `GET admin/usuarios` (ver docs/xano-endpoints.md). */
class AdminRepositoryImpl(
    private val api: ApiService,
    private val sessionManager: SessionManager
) : AdminRepository {

    override suspend fun getTodosLosTramites(): Result<List<Procedure>> = llamar {
        api.getTramitesAdmin().map { it.toEntity().toDomain(emptyList()).copy(documentosCargados = false) }
    }

    override suspend fun getUsuarios(): Result<List<UsuarioResumen>> = llamar {
        api.getUsuariosAdmin().map { u ->
            val nombre = listOfNotNull(u.name, u.apellidos).map { it.trim() }.filter { it.isNotEmpty() }.joinToString(" ")
            UsuarioResumen(
                id = u.id.toString(),
                nombre = nombre.ifEmpty { u.email.orEmpty() },
                correo = u.email.orEmpty(),
                rol = rolDesdeTexto(u.role),
                tipo = TipoCuenta.desdeServidor(u.tipo)
            )
        }
    }

    private suspend fun <T> llamar(bloque: suspend () -> T): Result<T> {
        if (!sessionManager.haySesion()) return Result.failure(SesionExpiradaException())
        return try {
            Result.success(bloque())
        } catch (e: HttpException) {
            Result.failure(
                when (e.code()) {
                    401 -> SesionExpiradaException()
                    403 -> ErrorParaUsuario(SOLO_ADMIN)
                    404 -> ErrorParaUsuario(SIN_ENDPOINT)
                    else -> Exception("Error del servidor (${e.code()})")
                }
            )
        } catch (e: IOException) {
            Result.failure(SinConexionException())
        }
    }

    companion object {
        const val SOLO_ADMIN = "Solo el administrador puede ver este panel"
        const val SIN_ENDPOINT = "El panel de administración aún no está publicado en el servidor (Xano)"
    }
}
