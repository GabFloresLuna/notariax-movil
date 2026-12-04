package cl.duoc.myapplication.demo

import cl.duoc.myapplication.data.repository.AdminRepository
import cl.duoc.myapplication.data.repository.AdminRepositoryImpl
import cl.duoc.myapplication.data.repository.ErrorParaUsuario
import cl.duoc.myapplication.data.repository.SesionExpiradaException
import cl.duoc.myapplication.domain.UsuarioResumen
import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.Rol
import kotlinx.coroutines.delay

/** Panel de administración de la demo (F5-T4): mismas reglas que en Xano, solo el rol ADMIN. */
class DemoAdminRepository(
    private val sesion: DemoSessionManager,
    private val tramites: DemoProcedureRepository,
    private val auth: DemoAuthRepository,
    private val esperaMs: Long = 400L
) : AdminRepository {

    override suspend fun getTodosLosTramites(): Result<List<Procedure>> {
        soloAdmin()?.let { return Result.failure(it) }
        delay(esperaMs)
        return tramites.getProcedures()
    }

    override suspend fun getUsuarios(): Result<List<UsuarioResumen>> {
        soloAdmin()?.let { return Result.failure(it) }
        delay(esperaMs)
        return Result.success(
            auth.perfiles().mapIndexed { i, p ->
                UsuarioResumen(id = (i + 1).toString(), nombre = p.nombreCompleto, correo = p.correo, rol = p.rol, tipo = p.tipo)
            }
        )
    }

    private suspend fun soloAdmin(): Exception? = when {
        !sesion.haySesion() -> SesionExpiradaException()
        sesion.rolActual() != Rol.ADMIN -> ErrorParaUsuario(AdminRepositoryImpl.SOLO_ADMIN)
        else -> null
    }
}
