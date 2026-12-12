package cl.duoc.myapplication.domain

/** Una pregunta frecuente con su respuesta. */
data class PreguntaFrecuente(val pregunta: String, val respuesta: String)

/**
 * Textos de ayuda, contacto y "Acerca de" del perfil (F3-T7), adaptados a lo que hace esta app.
 * El contacto es ficticio: el MVP no atiende consultas reales.
 */
object AyudaNotariaX {

    const val CORREO_CONTACTO = "soporte@notariax.test"
    const val HORARIO_CONTACTO = "Lunes a viernes, 9:00 a 18:00 (horario de demostración)"

    const val AVISO_MVP =
        "NotariaX Móvil es un MVP académico (DSY1105, Duoc UC). Todos los datos son ficticios, " +
            "las firmas, certificados, biometría y pagos son simulados y los documentos no tienen validez legal."

    val preguntas = listOf(
        PreguntaFrecuente(
            "¿Qué trámites puedo hacer?",
            "Puedes partir desde un formato del catálogo (poderes, declaraciones, contratos, entre otros) o subir tus " +
                "propios documentos. El asistente te guía en 5 pasos: origen, datos, documentos, firma y resumen."
        ),
        PreguntaFrecuente(
            "¿Qué tipos de firma existen?",
            "Simple (firma manuscrita en la pantalla), avanzada (con certificado o e-token) y notariada (la revisa un " +
                "notario). En esta app todas son simuladas."
        ),
        PreguntaFrecuente(
            "¿Cómo sé en qué va mi trámite?",
            "En \"Mis trámites\" ves el estado de cada uno y, en su detalle, el historial completo: quién hizo cada " +
                "cambio y cuándo."
        ),
        PreguntaFrecuente(
            "El notario dejó observaciones, ¿qué hago?",
            "Abre el trámite y toca \"Corregir y reenviar\". Corrige lo que pide cada observación (reemplaza el " +
                "documento o edita el dato), márcala como atendida y reenvía."
        ),
        PreguntaFrecuente(
            "Cerré la app a mitad de un trámite, ¿lo perdí?",
            "No. El avance se guarda solo como borrador. Al volver, el inicio te muestra \"Tienes un trámite sin " +
                "terminar\" y puedes seguir desde el mismo paso, incluso en otro teléfono."
        ),
        PreguntaFrecuente(
            "¿Cómo verifico un documento finalizado?",
            "Cada trámite finalizado tiene un código NX-XXXXXX. Desde \"Verificar\" se comprueba si es válido, sin " +
                "mostrar datos personales."
        )
    )
}
