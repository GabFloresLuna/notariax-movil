package cl.duoc.myapplication.data.repository

import cl.duoc.myapplication.domain.UsuarioResumen
import cl.duoc.myapplication.model.Procedure

/** Repositorio admin de prueba: devuelve lo que se le configure. */
class FakeAdminRepository(
    var tramites: Result<List<Procedure>> = Result.success(emptyList()),
    var usuarios: Result<List<UsuarioResumen>> = Result.success(emptyList())
) : AdminRepository {
    var pedidos = 0
        private set

    override suspend fun getTodosLosTramites(): Result<List<Procedure>> { pedidos++; return tramites }
    override suspend fun getUsuarios(): Result<List<UsuarioResumen>> = usuarios
}
