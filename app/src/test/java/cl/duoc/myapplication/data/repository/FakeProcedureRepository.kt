package cl.duoc.myapplication.data.repository

import cl.duoc.myapplication.domain.Formato
import cl.duoc.myapplication.model.DatosTramite
import cl.duoc.myapplication.model.Documento
import cl.duoc.myapplication.model.EventoTramite
import cl.duoc.myapplication.model.Firmante
import cl.duoc.myapplication.model.NuevaObservacion
import cl.duoc.myapplication.model.Observacion
import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.model.ReemplazoDocumento
import cl.duoc.myapplication.model.ResultadoVerificacion
import cl.duoc.myapplication.model.TipoFirma

/** Repositorio falso para las pruebas de ViewModels: devuelve lo que se le configure. */
class FakeProcedureRepository(
    var guardados: List<Procedure> = emptyList(),
    var remoto: Result<List<Procedure>> = Result.success(emptyList()),
    var detalle: Result<Procedure> = Result.failure(UnsupportedOperationException()),
    var eventos: Result<List<EventoTramite>> = Result.success(emptyList()),
    var observaciones: Result<List<Observacion>> = Result.success(emptyList()),
    // Respuesta de cualquier acción que cambia el estado (cancelar, reenviar, aprobar…)
    var respuestaAccion: Result<Procedure> = Result.failure(UnsupportedOperationException()),
    var formatos: Result<List<Formato>> = Result.success(emptyList()),
    var respuestaCrear: Result<Procedure> = Result.failure(UnsupportedOperationException())
) : ProcedureRepository {

    /** Lo que se pidió crear con createProcedure, en orden. */
    data class TramiteCreado(
        val rut: String, val nombreCompleto: String, val tipoPersona: String, val tipoFirma: TipoFirma,
        val documentos: List<Documento>, val mecanismoFirma: String, val formatoId: String?,
        val datosFormato: Map<String, String>,
        val firmantes: List<Firmante> = emptyList()
    )

    val creados = mutableListOf<TramiteCreado>()

    /** Nombre de las acciones llamadas, en orden (ej: "cancelar:7"). */
    val accionesLlamadas = mutableListOf<String>()

    override suspend fun createProcedure(
        rut: String,
        nombreCompleto: String,
        tipoPersona: String,
        tipoFirma: TipoFirma,
        direccion: String,
        representante: String,
        documentos: List<Documento>,
        mecanismoFirma: String,
        formatoId: String?,
        datosFormato: Map<String, String>,
        firmantes: List<Firmante>
    ): Result<Procedure> {
        creados += TramiteCreado(rut, nombreCompleto, tipoPersona, tipoFirma, documentos, mecanismoFirma, formatoId, datosFormato, firmantes)
        return respuestaCrear
    }

    override suspend fun getFormatos(): Result<List<Formato>> = formatos

    // --- Borradores (F3-T5) ---

    /** Cada guardado en el servidor: (id recibido, datos). */
    val borradoresGuardados = mutableListOf<Pair<String?, DatosTramite>>()

    /** Lo que responde guardarBorrador; por defecto un borrador con id "50". */
    var respuestaBorrador: (String?, DatosTramite) -> Result<Procedure> = { id, datos ->
        Result.success(
            Procedure(id ?: "50", datos.rut, datos.nombreCompleto, datos.tipoPersona, datos.tipoFirma, ProcedureStatus.BORRADOR, 0L)
        )
    }

    /** Cada envío de borrador: (id, documentos, mecanismo). */
    val borradoresEnviados = mutableListOf<Triple<String, List<Documento>, String>>()
    var respuestaEnviarBorrador: Result<Procedure> = Result.failure(UnsupportedOperationException())
    val borradoresEliminados = mutableListOf<String>()

    override suspend fun guardarBorrador(id: String?, datos: DatosTramite): Result<Procedure> {
        borradoresGuardados += id to datos
        return respuestaBorrador(id, datos)
    }

    override suspend fun enviarBorrador(id: String, datos: DatosTramite, documentos: List<Documento>, mecanismoFirma: String): Result<Procedure> {
        borradoresEnviados += Triple(id, documentos, mecanismoFirma)
        return respuestaEnviarBorrador
    }

    override suspend fun eliminarBorrador(id: String): Result<Unit> {
        borradoresEliminados += id
        return Result.success(Unit)
    }

    override suspend fun getProcedures(): Result<List<Procedure>> = remoto

    override suspend fun getCachedProcedures(): List<Procedure> = guardados

    override suspend fun getProcedure(id: String): Result<Procedure> = detalle

    override suspend fun getEventos(id: String): Result<List<EventoTramite>> = eventos

    override suspend fun getObservaciones(id: String): Result<List<Observacion>> = observaciones

    override suspend fun cancelar(id: String, motivo: String?) = registrar("cancelar:$id")

    override suspend fun reenviar(id: String, comentario: String?) = registrar("reenviar:$id")

    override suspend fun firmarComoFirmante(id: String, correo: String) = registrar("firmar:$id:$correo")

    // F3-T6: lo que se pidió al reenviar corregido (id, datos, reemplazos, resumen)
    data class Correccion(val id: String, val datos: DatosTramite?, val reemplazos: List<ReemplazoDocumento>, val resumen: String)
    val correcciones = mutableListOf<Correccion>()

    override suspend fun reenviarCorregido(
        id: String,
        datos: DatosTramite?,
        reemplazos: List<ReemplazoDocumento>,
        resumen: String
    ): Result<Procedure> {
        correcciones += Correccion(id, datos, reemplazos, resumen)
        return respuestaAccion
    }

    override suspend fun getBandejaNotario(): Result<List<Procedure>> = remoto

    override suspend fun tomar(id: String) = registrar("tomar:$id")

    override suspend fun aprobar(id: String, comentario: String?) = registrar("aprobar:$id")

    override suspend fun observar(id: String, observaciones: List<String>) = registrar("observar:$id")

    val devoluciones = mutableListOf<Pair<String, List<NuevaObservacion>>>()
    override suspend fun devolver(id: String, observaciones: List<NuevaObservacion>): Result<Procedure> {
        devoluciones += id to observaciones
        return registrar("devolver:$id")
    }

    override suspend fun rechazar(id: String, motivo: String) = registrar("rechazar:$id")

    /** F6-T1: respuesta del verificador (por defecto, código no encontrado) y códigos consultados. */
    var respuestaVerificar: ((String) -> Result<ResultadoVerificacion>) = { Result.success(ResultadoVerificacion(codigo = it, valido = false)) }
    val codigosVerificados = mutableListOf<String>()

    override suspend fun verificar(codigo: String): Result<ResultadoVerificacion> {
        codigosVerificados += codigo
        return respuestaVerificar(codigo)
    }

    private fun registrar(accion: String): Result<Procedure> {
        accionesLlamadas += accion
        return respuestaAccion
    }
}
