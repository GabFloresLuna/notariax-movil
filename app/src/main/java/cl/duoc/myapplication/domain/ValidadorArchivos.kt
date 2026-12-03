package cl.duoc.myapplication.domain

/**
 * Reglas de los archivos adjuntos (decisión del equipo, 02-12-2026): solo PDF, JPG y PNG,
 * máximo 2 MB cada uno y 3 por trámite (más la firma manuscrita, que no cuenta).
 * 03-12-2026: se bajó de 5 a 2 MB porque el plan gratuito de Xano no guarda archivos y estos se
 * guardan como texto base64 en una tabla (opción A).
 */
object ValidadorArchivos {

    const val MAX_BYTES: Long = 2L * 1024 * 1024
    const val MAX_POR_TRAMITE = 3

    /** Lado mayor (en píxeles) al que se reducen las fotos de la cámara antes de subirlas. */
    const val LADO_MAXIMO_FOTO = 2048

    private val TIPOS_PERMITIDOS = mapOf(
        "application/pdf" to "pdf",
        "image/jpeg" to "jpg",
        "image/png" to "png"
    )
    private val EXTENSIONES = mapOf("pdf" to "application/pdf", "jpg" to "image/jpeg", "jpeg" to "image/jpeg", "png" to "image/png")

    /** Tipo MIME a partir de lo que informa el sistema o, si no informa, de la extensión del nombre. */
    fun tipoDe(nombre: String, mimeType: String?): String? =
        mimeType?.lowercase()?.takeIf { it in TIPOS_PERMITIDOS }
            ?: EXTENSIONES[nombre.substringAfterLast('.', "").lowercase()]
            ?: mimeType

    /** Mensaje de error para mostrar, o null si el archivo se puede adjuntar. */
    fun validar(nombre: String, mimeType: String?, tamanoBytes: Long?): String? {
        val tipo = tipoDe(nombre, mimeType)
        if (tipo !in TIPOS_PERMITIDOS) return "\"$nombre\" no es PDF, JPG ni PNG"
        if (tamanoBytes != null && tamanoBytes > MAX_BYTES) {
            return "\"$nombre\" pesa ${megas(tamanoBytes)} MB; el máximo es ${megas(MAX_BYTES)} MB"
        }
        if (tamanoBytes == 0L) return "\"$nombre\" está vacío"
        return null
    }

    /** Documentos que cuentan para el máximo: la firma manuscrita (F4-T1) no es un adjunto del cliente. */
    fun cuentanParaElMaximo(nombres: List<String>): Int = nombres.count { it != FirmaManuscrita.NOMBRE_ARCHIVO }

    /** Error si al agregar [nuevos] archivos se pasa del máximo por trámite. */
    fun validarCantidad(actuales: Int, nuevos: Int, maximo: Int = MAX_POR_TRAMITE): String? =
        if (actuales + nuevos > maximo) "Puedes adjuntar hasta $maximo documentos por trámite" else null

    /**
     * Potencia de 2 por la que dividir el ancho y el alto al decodificar una foto para que su
     * lado mayor quede cerca de [ladoMaximo] (lo que Android llama inSampleSize).
     */
    fun factorDeReduccion(ancho: Int, alto: Int, ladoMaximo: Int = LADO_MAXIMO_FOTO): Int {
        var factor = 1
        while (maxOf(ancho, alto) / (factor * 2) >= ladoMaximo) factor *= 2
        return factor
    }

    private fun megas(bytes: Long): String {
        val valor = bytes / (1024.0 * 1024.0)
        return if (valor == valor.toLong().toDouble()) valor.toLong().toString() else "%.1f".format(java.util.Locale.ROOT, valor).replace('.', ',')
    }
}
