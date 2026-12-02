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
}
