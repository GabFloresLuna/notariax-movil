package cl.duoc.myapplication.model

/**
 * Representa un documento adjunto a un trámite (por ejemplo, la hoja del trámite).
 *
 * @param uri Ubicación del archivo: en el teléfono (content:// o file://), en el servidor
 *   (https://) o, en la demo, un documento ficticio generado al abrirlo (demo://).
 * @param nombre Nombre del archivo, para mostrarlo en la lista.
 * @param mimeType Tipo del archivo (application/pdf, image/jpeg o image/png), si se conoce.
 * @param tamanoBytes Peso del archivo, si se conoce.
 * @param version Sube en 1 cada vez que el cliente reemplaza el documento tras una observación.
 * @param id Id del documento en el servidor (null si aún no se sube o viene de la caché).
 */
data class Documento(
    val uri: String,
    val nombre: String,
    val mimeType: String? = null,
    val tamanoBytes: Long? = null,
    val version: Int = 1,
    val id: String? = null
)
