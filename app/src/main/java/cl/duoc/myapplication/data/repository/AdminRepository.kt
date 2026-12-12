package cl.duoc.myapplication.data.repository

import cl.duoc.myapplication.domain.UsuarioResumen
import cl.duoc.myapplication.model.Procedure

/** Datos del panel de administración (F5-T4). Solo los puede pedir un usuario con rol ADMIN. */
interface AdminRepository {
    /** Todos los trámites del sistema, de todos los usuarios. */
    suspend fun getTodosLosTramites(): Result<List<Procedure>>

    /** Todos los usuarios, sin clave ni RUT. */
    suspend fun getUsuarios(): Result<List<UsuarioResumen>>
}
