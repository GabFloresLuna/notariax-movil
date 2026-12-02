package cl.duoc.myapplication.model

/**
 * Niveles de firma del trámite. Las tres pasan por la revisión del notario
 * (decisión del equipo, 02-12-2026); la notariada además exige verificar identidad (simulado).
 */
enum class TipoFirma(val etiqueta: String) {
    SIMPLE("Simple"),
    AVANZADA("Avanzada"),
    NOTARIADA("Notariada");

    companion object {
        /** Acepta la etiqueta ("Simple") o el nombre ("SIMPLE"); lo desconocido se toma como simple. */
        fun desdeTexto(texto: String?): TipoFirma {
            val limpio = texto?.trim().orEmpty()
            return entries.firstOrNull {
                it.etiqueta.equals(limpio, ignoreCase = true) || it.name.equals(limpio, ignoreCase = true)
            } ?: SIMPLE
        }
    }
}

/** Quién hace un cambio en el trámite. SISTEMA son los pasos automáticos (ej: generar el código NX). */
enum class Rol {
    CLIENTE,
    NOTARIO,
    ADMIN,
    SISTEMA
}
