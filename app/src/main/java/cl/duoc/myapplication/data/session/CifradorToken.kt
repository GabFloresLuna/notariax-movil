package cl.duoc.myapplication.data.session

/**
 * F7-T1: cifra el token de sesión antes de guardarlo en el teléfono. Es una interfaz para poder
 * probar la sesión sin Android (ver [CifradorKeystore] para la implementación real).
 */
interface CifradorToken {
    fun cifrar(texto: String): String

    /** null si no se puede descifrar (clave borrada, dato dañado): la sesión se da por cerrada. */
    fun descifrar(cifrado: String): String?

    companion object {
        /** Marca de los tokens ya cifrados; uno sin ella es de una versión anterior (texto plano). */
        const val PREFIJO = "v1:"
    }
}
