package cl.duoc.myapplication.data.repository

import cl.duoc.myapplication.domain.Formato
import cl.duoc.myapplication.model.Documento
import cl.duoc.myapplication.model.EventoTramite
import cl.duoc.myapplication.model.Observacion
import cl.duoc.myapplication.model.Procedure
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
        val datosFormato: Map<String, String>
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
        datosFormato: Map<String, String>
    ): Result<Procedure> {
        creados += TramiteCreado(rut, nombreCompleto, tipoPersona, tipoFirma, documentos, mecanismoFirma, formatoId, datosFormato)
        return respuestaCrear
    }

    override suspend fun getFormatos(): Result<List<Formato>> = formatos

    override suspend fun getProcedures(): Result<List<Procedure>> = remoto

    override suspend fun getCachedProcedures(): List<Procedure> = guardados

    override suspend fun getProcedure(id: String): Result<Procedure> = detalle

    override suspend fun getEventos(id: String): Result<List<EventoTramite>> = eventos

    override suspend fun getObservaciones(id: String): Result<List<Observacion>> = observaciones

    override suspend fun cancelar(id: String, motivo: String?) = registrar("cancelar:$id")

    override suspend fun reenviar(id: String, comentario: String?) = registrar("reenviar:$id")

    override suspend fun getBandejaNotario(): Result<List<Procedure>> = remoto

    override suspend fun tomar(id: String) = registrar("tomar:$id")

    override suspend fun aprobar(id: String, comentario: String?) = registrar("aprobar:$id")

    override suspend fun observar(id: String, observaciones: List<String>) = registrar("observar:$id")

    override suspend fun rechazar(id: String, motivo: String) = registrar("rechazar:$id")

    override suspend fun verificar(codigo: String): Result<ResultadoVerificacion> =
        Result.success(ResultadoVerificacion(codigo = codigo, valido = false))

    private fun registrar(accion: String): Result<Procedure> {
        accionesLlamadas += accion
        return respuestaAccion
    }
}
