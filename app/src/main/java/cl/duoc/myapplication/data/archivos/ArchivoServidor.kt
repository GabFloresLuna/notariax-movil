package cl.duoc.myapplication.data.archivos

/**
 * Opción A (03-12-2026): los archivos se guardan en la tabla "archivo" de Xano como base64.
 * En el documento queda la uri "xano-archivo://{id}"; para verlo se pide GET archivo/{id}.
 */
object ArchivoServidor {
    const val ESQUEMA = "xano-archivo"

    fun uri(id: Int): String = "$ESQUEMA://$id"

    fun esDelServidor(uri: String): Boolean = uri.startsWith("$ESQUEMA://")

    fun idDe(uri: String): Int? = uri.takeIf { esDelServidor(it) }?.substringAfter("://")?.toIntOrNull()
}
