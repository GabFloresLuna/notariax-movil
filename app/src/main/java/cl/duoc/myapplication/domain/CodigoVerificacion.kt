package cl.duoc.myapplication.domain

import kotlin.random.Random

/**
 * Código público con el que se verifica un trámite finalizado: "NX-" + 6 caracteres.
 * Se omiten 0, O, 1, I y L para que no se confundan al dictarlo o escribirlo.
 */
object CodigoVerificacion {

    private const val ALFABETO = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"
    private val FORMATO = Regex("^NX-[$ALFABETO]{6}$")

    fun generar(random: Random = Random.Default): String =
        "NX-" + (1..6).map { ALFABETO[random.nextInt(ALFABETO.length)] }.joinToString("")

    /** Limpia lo que escribe la persona: mayúsculas, sin espacios y con el prefijo "NX-". */
    fun normalizar(texto: String): String {
        val limpio = texto.trim().uppercase().replace(" ", "")
        return when {
            limpio.startsWith("NX-") -> limpio
            // "NX4K7Q2M": prefijo sin guion (el cuerpo solo, de 6, podría empezar con "NX")
            limpio.length == 8 && limpio.startsWith("NX") -> "NX-" + limpio.drop(2)
            else -> "NX-$limpio"
        }
    }

    fun esValido(codigo: String): Boolean = FORMATO.matches(codigo)

    // Dentro de un texto más largo: "NX-4K7Q2M", "nx4k7q2m" o una URL ".../verificar/NX-4K7Q2M"
    private val EN_TEXTO = Regex("NX-?([$ALFABETO]{6})(?![A-Z0-9])")

    /**
     * F6-T1: código que trae un QR. Acepta el código solo o una URL que lo contenga;
     * devuelve null si no hay un código NotariaX válido.
     */
    fun desdeQr(texto: String): String? =
        EN_TEXTO.find(texto.trim().uppercase())?.let { "NX-" + it.groupValues[1] }
}
