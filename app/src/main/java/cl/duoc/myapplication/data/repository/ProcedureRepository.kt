package cl.duoc.myapplication.data.repository

import cl.duoc.myapplication.domain.Formato
import cl.duoc.myapplication.model.DatosTramite
import cl.duoc.myapplication.model.Documento
import cl.duoc.myapplication.model.EventoTramite
import cl.duoc.myapplication.model.Firmante
import cl.duoc.myapplication.model.NuevaObservacion
import cl.duoc.myapplication.model.Observacion
import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.ReemplazoDocumento
import cl.duoc.myapplication.model.ResultadoVerificacion
import cl.duoc.myapplication.model.TipoFirma

interface ProcedureRepository {

    /**
     * Crea un nuevo trámite y lo guarda en el sistema.
     * Para empresas, nombreCompleto es la razón social y se completan dirección y representante.
     */
    suspend fun createProcedure(
        rut: String,
        nombreCompleto: String,
        tipoPersona: String,
        tipoFirma: TipoFirma,
        direccion: String = "",
        representante: String = "",
        documentos: List<Documento> = emptyList(),
        mecanismoFirma: String = "",
        // F3-T3: formato del catálogo usado y lo que se llenó en sus campos (clave -> valor)
        formatoId: String? = null,
        datosFormato: Map<String, String> = emptyMap(),
        // F6-T4: otros firmantes de la empresa; si hay, el trámite queda en PENDIENTE_FIRMA hasta que firmen
        firmantes: List<Firmante> = emptyList()
    ): Result<Procedure>

    /**
     * Obtiene la lista de todos los trámites del usuario (para el historial) con UNA sola petición.
     * Los documentos solo vienen si el servidor los incluye; si no, se piden con [getProcedure].
     * Además deja la lista guardada en el teléfono (ver [getCachedProcedures]).
     */
    suspend fun getProcedures(): Result<List<Procedure>>

    /**
     * Última lista guardada en el teléfono (vacía si no hay). No usa internet.
     */
    suspend fun getCachedProcedures(): List<Procedure>

    /**
     * Obtiene un solo trámite del usuario por su id.
     */
    suspend fun getProcedure(id: String): Result<Procedure>

    // --- Seguimiento (F2-T2) ---

    /** Historial de cambios del trámite, del más antiguo al más nuevo. */
    suspend fun getEventos(id: String): Result<List<EventoTramite>>

    /** Observaciones del notario (resueltas y pendientes). */
    suspend fun getObservaciones(id: String): Result<List<Observacion>>

    // --- Acciones del cliente ---

    /** Cancela un trámite en BORRADOR, PENDIENTE_FIRMA o ENVIADO. */
    suspend fun cancelar(id: String, motivo: String? = null): Result<Procedure>

    /** Reenvía un trámite OBSERVADO ya corregido (vuelve a ENVIADO y marca las observaciones resueltas). */
    suspend fun reenviar(id: String, comentario: String? = null): Result<Procedure>

    /**
     * F3-T6: corrige un trámite OBSERVADO y lo reenvía. Reemplaza documentos (versión + 1), guarda
     * los datos editados (null = sin cambios) y reenvía con [resumen] como comentario del historial.
     */
    suspend fun reenviarCorregido(
        id: String,
        datos: DatosTramite?,
        reemplazos: List<ReemplazoDocumento>,
        resumen: String
    ): Result<Procedure>

    // --- Acciones del notario (el servidor responde 403 si el usuario no es notario) ---

    /** Trámites que esperan al notario (ENVIADO, EN_REVISION y OBSERVADO), los más antiguos primero. */
    suspend fun getBandejaNotario(): Result<List<Procedure>>

    suspend fun tomar(id: String): Result<Procedure>

    /** Aprueba; el sistema lo finaliza enseguida y genera el código NX de verificación. */
    suspend fun aprobar(id: String, comentario: String? = null): Result<Procedure>

    /** Devuelve al cliente con una o varias observaciones (al menos una). */
    suspend fun observar(id: String, observaciones: List<String>): Result<Procedure>

    /**
     * F5-T3: devuelve con observaciones que pueden referirse a un documento (así el cliente sabe
     * qué reemplazar). Por defecto envía solo los textos.
     */
    suspend fun devolver(id: String, observaciones: List<NuevaObservacion>): Result<Procedure> =
        observar(id, observaciones.map { it.texto })

    /** Rechaza; el motivo es obligatorio. */
    suspend fun rechazar(id: String, motivo: String): Result<Procedure>

    // --- Borradores (F3-T5) ---

    /**
     * Guarda el avance del asistente en el servidor: sin [id] crea un trámite en BORRADOR; con
     * [id] actualiza sus datos. Así se puede continuar desde otro dispositivo.
     */
    suspend fun guardarBorrador(id: String?, datos: DatosTramite): Result<Procedure>

    /**
     * Firma y envía un borrador: actualiza sus datos, pasa a PENDIENTE_FIRMA, adjunta los
     * documentos y queda ENVIADO con el mecanismo de firma. Si [DatosTramite.firmantes] trae
     * firmantes sin firmar, se queda en PENDIENTE_FIRMA esperándolos (F6-T4).
     */
    suspend fun enviarBorrador(
        id: String,
        datos: DatosTramite,
        documentos: List<Documento>,
        mecanismoFirma: String
    ): Result<Procedure>

    /**
     * F6-T4: simula que el firmante con ese correo firmó el trámite (en PENDIENTE_FIRMA). Cuando
     * firma el último, el trámite pasa a ENVIADO y llega al notario.
     */
    suspend fun firmarComoFirmante(id: String, correo: String): Result<Procedure>

    /** Elimina un borrador (solo se puede en BORRADOR; los demás se cancelan). */
    suspend fun eliminarBorrador(id: String): Result<Unit>

    // --- Catálogo (F3-T3) ---

    /** Formatos notariales del catálogo (todos ficticios), para el asistente "Nuevo trámite". */
    suspend fun getFormatos(): Result<List<Formato>>

    // --- Público ---

    /** Verificación por código "NX-XXXXXX": sin login y sin datos personales. */
    suspend fun verificar(codigo: String): Result<ResultadoVerificacion>
}
