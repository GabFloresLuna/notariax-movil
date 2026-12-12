package cl.duoc.myapplication.domain

import cl.duoc.myapplication.model.ProcedureUiState
import cl.duoc.myapplication.model.TipoPersona
import cl.duoc.myapplication.validation.Validators

/** Los 5 pasos del asistente "Nuevo trámite" (F3-T3), en orden. */
enum class PasoAsistente(val titulo: String, val corto: String) {
    ORIGEN("¿Cómo quieres empezar?", "Origen"),
    ANTECEDENTES("Antecedentes", "Datos"),
    DOCUMENTOS("Documentos", "Docs"),
    FIRMA("Tipo de firma", "Firma"),
    RESUMEN("Resumen y confirmación", "Resumen");

    val siguiente: PasoAsistente? get() = entries.getOrNull(ordinal + 1)
    val anterior: PasoAsistente? get() = entries.getOrNull(ordinal - 1)
}

/** Desde dónde parte el trámite: un formato del catálogo o documentos propios. */
enum class OrigenTramite { FORMATO, PROPIO }

/**
 * Reglas del asistente, sin Android: qué le falta a cada paso para poder avanzar.
 * La lista se muestra bajo el botón ("Falta: RUT, Nombre"), así el usuario sabe qué completar.
 */
object AsistenteTramite {

    fun pendientes(estado: ProcedureUiState, paso: PasoAsistente = estado.paso): List<String> = when (paso) {
        PasoAsistente.ORIGEN -> buildList {
            when (estado.origen) {
                null -> add("elegir cómo empezar")
                OrigenTramite.FORMATO -> if (estado.formato == null) add("elegir un formato")
                OrigenTramite.PROPIO -> Unit
            }
        }

        PasoAsistente.ANTECEDENTES -> erroresSolicitante(estado).keys.toList() +
            erroresFormato(estado).keys.mapNotNull { clave -> estado.formato?.campos?.firstOrNull { it.clave == clave }?.etiqueta } +
            // F6-T4: un firmante a medio escribir se agrega o se borra; si no, se perdería sin aviso
            listOfNotNull(
                "agregar o borrar el firmante que escribiste".takeIf {
                    estado.tipoPersona == TipoPersona.EMPRESA && (estado.nombreFirmante.isNotBlank() || estado.correoFirmante.isNotBlank())
                }
            )

        PasoAsistente.DOCUMENTOS -> buildList {
            if (estado.origen == OrigenTramite.PROPIO && estado.documentos.isEmpty()) add("adjuntar al menos un documento")
            val maximo = maximoAdjuntos(estado)
            if (estado.documentos.size > maximo) add("dejar como máximo $maximo documentos adjuntos")
        }

        PasoAsistente.FIRMA -> buildList {
            val permitidos = estado.formato?.tiposFirmaPermitidos
            if (permitidos != null && estado.tipoFirma !in permitidos) add("elegir un tipo de firma permitido")
        }

        PasoAsistente.RESUMEN -> buildList {
            // Revisa de nuevo todo, por si se editó una sección desde el resumen
            PasoAsistente.entries.filter { it != PasoAsistente.RESUMEN }.forEach { addAll(pendientes(estado, it)) }
            if (!estado.declaracionAceptada) add("aceptar la declaración")
        }
    }

    /**
     * Cuántos archivos puede adjuntar el usuario: con un formato, NotariaX agrega el PDF del
     * formato (F3-T4), que ocupa uno de los cupos del trámite.
     */
    fun maximoAdjuntos(estado: ProcedureUiState): Int =
        ValidadorArchivos.MAX_POR_TRAMITE - if (estado.origen == OrigenTramite.FORMATO) 1 else 0

    /** Errores de los datos del solicitante, por nombre visible del campo ("RUT" → mensaje). */
    fun erroresSolicitante(estado: ProcedureUiState): Map<String, String> {
        val errores = if (estado.tipoPersona == TipoPersona.EMPRESA) {
            linkedMapOf(
                "RUT de la empresa" to Validators.validarRut(estado.rut),
                "Razón social" to Validators.validarRazonSocial(estado.razonSocial),
                "Dirección" to Validators.validarDireccion(estado.direccion),
                "Representante legal" to Validators.validarNombre(estado.representante)
            )
        } else {
            linkedMapOf(
                "RUT" to Validators.validarRut(estado.rut),
                "Nombre" to Validators.validarNombre(estado.nombre),
                "Apellido" to Validators.validarNombre(estado.apellido)
            )
        }
        @Suppress("UNCHECKED_CAST")
        return errores.filterValues { it != null } as Map<String, String>
    }

    /** Errores de los campos del formato elegido, por clave del campo. */
    fun erroresFormato(estado: ProcedureUiState): Map<String, String> {
        val formato = estado.formato ?: return emptyMap()
        return formato.campos
            .mapNotNull { campo -> ValidadorCampo.validar(campo, estado.datosFormato[campo.clave])?.let { campo.clave to it } }
            .toMap()
    }

    /** "Falta: RUT, Nombre y Apellido" (null si no falta nada). */
    fun textoPendientes(pendientes: List<String>): String? = when (pendientes.size) {
        0 -> null
        1 -> "Falta: ${pendientes[0]}"
        else -> "Falta: ${pendientes.dropLast(1).joinToString(", ")} y ${pendientes.last()}"
    }
}
