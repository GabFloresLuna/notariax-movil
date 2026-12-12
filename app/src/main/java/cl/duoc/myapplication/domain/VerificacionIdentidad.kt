package cl.duoc.myapplication.domain

/**
 * Validación de identidad simulada de la firma notariada (F4-T3). No usa la cámara ni guarda
 * imágenes ni datos biométricos: es una guía animada y un resultado que elige quien hace la demo.
 */
object VerificacionIdentidad {
    /** Instrucciones de la guía, en orden. */
    val PASOS = listOf(
        "Centra tu rostro dentro del óvalo",
        "Parpadea lentamente",
        "Gira un poco la cabeza hacia la izquierda",
        "Vuelve a mirar al frente"
    )
    const val DURACION_PASO_MS = 1_200L
    const val MAX_INTENTOS = 3

    fun mensajeFallo(intentosRestantes: Int): String = when (intentosRestantes) {
        0 ->
            "No pudimos verificar tu identidad después de $MAX_INTENTOS intentos (simulado). " +
                "Vuelve atrás y elige firma simple o avanzada, o acude a la notaría."
        1 -> "No pudimos verificar tu identidad (simulado). Busca buena luz y vuelve a intentarlo: te queda 1 intento"
        else -> "No pudimos verificar tu identidad (simulado). Busca buena luz y vuelve a intentarlo: te quedan $intentosRestantes intentos"
    }
}
