package cl.duoc.myapplication.data.local

/** DAO falso en memoria: guarda los usuarios en un mapa. */
class FakeUsuarioDao : UsuarioDao {

    val usuarios = mutableMapOf<String, UsuarioEntity>()

    override suspend fun insertar(usuario: UsuarioEntity) {
        usuarios[usuario.correo] = usuario
    }

    override suspend fun buscarPorCorreo(correo: String): UsuarioEntity? = usuarios[correo]

    override suspend fun obtenerLogueado(): UsuarioEntity? = usuarios.values.firstOrNull { it.logueado }

    override suspend fun cerrarSesion() {
        usuarios.replaceAll { _, u -> u.copy(logueado = false, token = "") }
    }
}
