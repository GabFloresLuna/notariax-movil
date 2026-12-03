package cl.duoc.myapplication.model

/** Si la cuenta es de una persona o de una empresa (columna `tipo` de la tabla user en Xano). */
enum class TipoCuenta(val etiqueta: String) {
    PERSONA("Persona natural"),
    EMPRESA("Empresa");

    companion object {
        fun desdeServidor(valor: String?): TipoCuenta = if (valor.equals("EMPRESA", ignoreCase = true)) EMPRESA else PERSONA
    }
}

/** Datos del usuario con sesión abierta (F3-T7), tal como los entrega `auth/me`. */
data class PerfilUsuario(
    val nombre: String,
    val apellidos: String,
    val rut: String,
    val correo: String,
    val rol: Rol,
    val tipo: TipoCuenta
) {
    val nombreCompleto: String
        get() = listOf(nombre, apellidos).map { it.trim() }.filter { it.isNotEmpty() }.joinToString(" ").ifEmpty { correo }

    /** Hasta dos letras para el avatar: "Cliente Demo" → "CD". */
    val iniciales: String
        get() = nombreCompleto.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }
}

/** Nombre del rol para mostrar en pantalla. */
val Rol.etiquetaPerfil: String
    get() = when (this) {
        Rol.CLIENTE -> "Cliente"
        Rol.NOTARIO -> "Notario"
        Rol.ADMIN -> "Administrador"
        Rol.SISTEMA -> "Sistema"
    }

/** Tema de la app que elige el usuario en su perfil. Por defecto, oscuro (la experiencia principal). */
enum class PreferenciaTema(val etiqueta: String) {
    OSCURO("Oscuro"),
    CLARO("Claro"),
    SISTEMA("Sistema")
}
