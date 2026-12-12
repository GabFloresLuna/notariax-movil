package cl.duoc.myapplication.domain

import cl.duoc.myapplication.model.DatosTramite
import cl.duoc.myapplication.model.Documento
import cl.duoc.myapplication.model.Firmante
import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.ProcedureUiState
import cl.duoc.myapplication.model.TipoFirma
import cl.duoc.myapplication.model.TipoPersona

/**
 * Copia del avance del asistente "Nuevo trámite" (F3-T5) que se guarda en el teléfono: si la app
 * se cierra en el paso 3, al volver se retoma en el paso 3 con los mismos datos y documentos.
 */
data class BorradorAsistente(
    val paso: PasoAsistente,
    val origen: OrigenTramite?,
    val formato: Formato?,
    val datosFormato: Map<String, String>,
    val tipoPersona: String,
    val rut: String,
    val nombre: String,
    val apellido: String,
    val razonSocial: String,
    val direccion: String,
    val representante: String,
    val tipoFirma: TipoFirma,
    val documentos: List<Documento>,
    val idServidor: String?,
    val guardadoEn: Long,
    // F6-T4. Nullable: un archivo guardado antes de esta versión no lo trae
    val firmantes: List<Firmante>? = emptyList()
) {

    /** Devuelve el estado del asistente con estos datos (conserva el catálogo ya cargado). */
    fun aplicarA(estado: ProcedureUiState): ProcedureUiState = estado.copy(
        paso = paso,
        origen = origen,
        formato = formato,
        datosFormato = datosFormato,
        tipoPersona = tipoPersona,
        rut = rut,
        nombre = nombre,
        apellido = apellido,
        razonSocial = razonSocial,
        direccion = direccion,
        representante = representante,
        tipoFirma = tipoFirma,
        documentos = documentos,
        firmantes = firmantes.orEmpty(),
        idBorrador = idServidor,
        borradorRecuperado = true,
        intentoAvanzar = false
    )

    /**
     * El archivo lo lee Gson, que no respeta los tipos no nulos de Kotlin: un archivo viejo o
     * dañado puede traer nulos. En ese caso el borrador se descarta.
     */
    @Suppress("SENSELESS_COMPARISON")
    fun estaCompleto(): Boolean =
        paso != null && datosFormato != null && tipoPersona != null && rut != null && nombre != null &&
            apellido != null && razonSocial != null && direccion != null && representante != null &&
            tipoFirma != null && documentos != null

    companion object {

        fun desde(estado: ProcedureUiState, ahora: Long): BorradorAsistente = BorradorAsistente(
            paso = estado.paso,
            origen = estado.origen,
            formato = estado.formato,
            datosFormato = estado.datosFormato,
            tipoPersona = estado.tipoPersona,
            rut = estado.rut,
            nombre = estado.nombre,
            apellido = estado.apellido,
            razonSocial = estado.razonSocial,
            direccion = estado.direccion,
            representante = estado.representante,
            tipoFirma = estado.tipoFirma,
            documentos = estado.documentos,
            idServidor = estado.idBorrador,
            guardadoEn = ahora,
            firmantes = estado.firmantes
        )

        /**
         * Borrador que vive en el servidor (creado en otro dispositivo): se retoma en Antecedentes
         * para revisar los datos. Los documentos no viajan con el borrador: se adjuntan de nuevo.
         */
        fun desdeServidor(tramite: Procedure, formatos: List<Formato>, ahora: Long): BorradorAsistente {
            val esEmpresa = tramite.tipoPersona == TipoPersona.EMPRESA
            val formato = formatos.firstOrNull { it.id == tramite.formatoId }
            val nombreCompleto = tramite.nombreCompleto.trim()
            return BorradorAsistente(
                paso = PasoAsistente.ANTECEDENTES,
                origen = if (formato != null) OrigenTramite.FORMATO else OrigenTramite.PROPIO,
                formato = formato,
                datosFormato = if (formato != null) tramite.datosFormato else emptyMap(),
                tipoPersona = if (esEmpresa) TipoPersona.EMPRESA else TipoPersona.NATURAL,
                rut = tramite.rut,
                // El servidor guarda "Nombre Apellido" junto: se separa en el primer espacio
                nombre = if (esEmpresa) "" else nombreCompleto.substringBefore(' '),
                apellido = if (esEmpresa) "" else nombreCompleto.substringAfter(' ', ""),
                razonSocial = if (esEmpresa) nombreCompleto else "",
                direccion = tramite.direccion,
                representante = tramite.representante,
                tipoFirma = tramite.tipoFirma,
                documentos = emptyList(),
                idServidor = tramite.id,
                guardadoEn = ahora,
                firmantes = if (esEmpresa) tramite.firmantes else emptyList()
            )
        }

        /** Datos para guardar o enviar el trámite (solo campos del formato con valor). */
        fun datosDe(estado: ProcedureUiState): DatosTramite {
            val esEmpresa = estado.tipoPersona == TipoPersona.EMPRESA
            val formato = estado.formato.takeIf { estado.origen == OrigenTramite.FORMATO }
            val nombreCompleto = if (esEmpresa) estado.razonSocial else "${estado.nombre.trim()} ${estado.apellido.trim()}"
            return DatosTramite(
                rut = estado.rut,
                nombreCompleto = nombreCompleto.trim(),
                tipoPersona = estado.tipoPersona,
                tipoFirma = estado.tipoFirma,
                direccion = estado.direccion,
                representante = estado.representante,
                formatoId = formato?.id,
                datosFormato = formato?.campos.orEmpty()
                    .mapNotNull { campo -> estado.datosFormato[campo.clave]?.trim()?.takeIf { it.isNotEmpty() }?.let { campo.clave to it } }
                    .toMap(),
                firmantes = if (esEmpresa) estado.firmantes else emptyList()
            )
        }
    }
}
