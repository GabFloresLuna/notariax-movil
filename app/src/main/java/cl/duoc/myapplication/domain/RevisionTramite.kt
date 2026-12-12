package cl.duoc.myapplication.domain

import cl.duoc.myapplication.model.NuevaObservacion
import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.TipoFirma
import cl.duoc.myapplication.model.TipoPersona

/** Un punto de la verificación que hace el notario antes de aprobar (F5-T3). */
data class PuntoRevision(val id: String, val texto: String)

/** Reglas de la revisión del notario: qué se verifica y qué se exige para devolver o rechazar. */
object RevisionTramite {

    const val MINIMO_MOTIVO = 10

    /** Lista de verificación según el trámite: siempre lo básico y, además, lo propio de su tipo. */
    fun checklist(tramite: Procedure, formato: Formato?): List<PuntoRevision> = buildList {
        val esEmpresa = tramite.tipoPersona == TipoPersona.EMPRESA
        add(PuntoRevision("rut", if (esEmpresa) "El RUT y la razón social coinciden con los documentos" else "El RUT y el nombre coinciden con los documentos"))
        if (esEmpresa) add(PuntoRevision("representante", "El representante legal tiene facultades para firmar"))
        if (formato != null) add(PuntoRevision("formato", "Los datos del formato «${formato.nombre}» están completos y son coherentes"))
        add(
            if (tramite.documentos.isEmpty()) PuntoRevision("documentos", "No faltan documentos para este tipo de trámite")
            else PuntoRevision("documentos", "Los documentos son legibles y están completos")
        )
        add(PuntoRevision("firma", "La firma ${tramite.tipoFirma.etiqueta.lowercase()} está presente"))
        if (tramite.tipoFirma == TipoFirma.NOTARIADA) {
            add(PuntoRevision("identidad", "La identidad del firmante está verificada (simulación)"))
        }
    }

    /** Solo cuentan las observaciones con texto; al menos una es obligatoria. */
    fun validas(observaciones: List<NuevaObservacion>): List<NuevaObservacion> =
        observaciones.map { it.copy(texto = it.texto.trim()) }.filter { it.texto.isNotEmpty() }

    fun errorDevolucion(observaciones: List<NuevaObservacion>): String? =
        if (validas(observaciones).isEmpty()) "Escribe al menos una observación para devolver el trámite" else null

    fun errorRechazo(motivo: String): String? = when {
        motivo.isBlank() -> "El motivo del rechazo es obligatorio"
        motivo.trim().length < MINIMO_MOTIVO -> "Explica el motivo con al menos $MINIMO_MOTIVO caracteres"
        else -> null
    }
}
