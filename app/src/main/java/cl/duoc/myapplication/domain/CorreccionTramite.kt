package cl.duoc.myapplication.domain

import cl.duoc.myapplication.model.DatosTramite
import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.ReemplazoDocumento
import cl.duoc.myapplication.model.TipoPersona

/**
 * Reglas de la corrección de un trámite OBSERVADO (F3-T6): qué cambió y el texto que queda en el
 * historial al reenviarlo, que es lo que el notario lee para saber qué corrigió el cliente.
 */
object CorreccionTramite {

    /** Nombres visibles de los campos que el cliente cambió respecto del trámite original. */
    fun camposCambiados(original: Procedure, datos: DatosTramite, formato: Formato?): List<String> {
        val esEmpresa = original.tipoPersona == TipoPersona.EMPRESA
        val cambios = mutableListOf<String>()
        if (distinto(datos.rut, original.rut)) cambios += if (esEmpresa) "RUT de la empresa" else "RUT"
        if (distinto(datos.nombreCompleto, original.nombreCompleto)) cambios += if (esEmpresa) "Razón social" else "Nombre completo"
        if (esEmpresa && distinto(datos.direccion, original.direccion)) cambios += "Dirección"
        if (esEmpresa && distinto(datos.representante, original.representante)) cambios += "Representante legal"
        formato?.campos?.forEach { campo ->
            if (distinto(datos.datosFormato[campo.clave].orEmpty(), original.datosFormato[campo.clave].orEmpty())) {
                cambios += campo.etiqueta
            }
        }
        return cambios
    }

    /**
     * Comentario del evento OBSERVADO → ENVIADO: documentos reemplazados y campos editados.
     * @param rearmado documento del formato que NotariaX volvió a armar con los datos corregidos.
     */
    fun resumen(
        camposCambiados: List<String>,
        reemplazos: List<ReemplazoDocumento>,
        observacionesAtendidas: Int,
        rearmado: ReemplazoDocumento? = null
    ): String =
        buildString {
            append("Corregido por el cliente.")
            reemplazos.forEach { append(" Reemplazó «${it.anterior.nombre}» por «${it.nuevo.nombre}» (versión ${it.version}).") }
            if (camposCambiados.isNotEmpty()) append(" Editó: ${camposCambiados.joinToString(", ")}.")
            rearmado?.let { append(" «${it.anterior.nombre}» se actualizó con los datos corregidos (versión ${it.version}).") }
            if (reemplazos.isEmpty() && camposCambiados.isEmpty()) append(" Sin cambios en datos ni documentos.")
            append(" Observaciones atendidas: $observacionesAtendidas.")
        }

    /** Aviso de lo que falta para poder reenviar (null si ya se puede). */
    fun textoFaltantes(sinAtender: Int): String? = when (sinAtender) {
        0 -> null
        1 -> "Falta marcar 1 observación como atendida"
        else -> "Faltan marcar $sinAtender observaciones como atendidas"
    }

    private fun distinto(nuevo: String, original: String) = nuevo.trim() != original.trim()
}
