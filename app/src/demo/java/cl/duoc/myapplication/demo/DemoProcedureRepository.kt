package cl.duoc.myapplication.demo

import cl.duoc.myapplication.data.repository.ProcedureRepository
import cl.duoc.myapplication.data.repository.SesionExpiradaException
import cl.duoc.myapplication.model.Documento
import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.model.TipoFirma
import kotlinx.coroutines.delay

/** Trámites de demostración: viven en memoria y parten con datos ficticios en todos los estados. */
class DemoProcedureRepository(
    private val sesion: DemoSessionManager
) : ProcedureRepository {

    private val tramites = DemoData.tramitesIniciales().toMutableList()
    private var siguienteId = tramites.maxOf { it.id.toInt() } + 1

    override suspend fun createProcedure(
        rut: String,
        nombreCompleto: String,
        tipoPersona: String,
        tipoFirma: TipoFirma,
        direccion: String,
        representante: String,
        documentos: List<Documento>,
        mecanismoFirma: String
    ): Result<Procedure> {
        if (!sesion.haySesion()) return Result.failure(SesionExpiradaException())
        delay(SIMULACION_MS)

        val nuevo = Procedure(
            id = (siguienteId++).toString(),
            rut = rut,
            nombreCompleto = nombreCompleto,
            tipoPersona = tipoPersona,
            tipoFirma = tipoFirma,
            // Se crea ya firmado: queda enviado al notario
            estado = ProcedureStatus.ENVIADO,
            creadoEn = System.currentTimeMillis(),
            direccion = direccion,
            representante = representante,
            documentos = documentos,
            mecanismoFirma = mecanismoFirma
        )
        synchronized(tramites) { tramites.add(0, nuevo) }
        return Result.success(nuevo)
    }

    override suspend fun getProcedures(): Result<List<Procedure>> {
        if (!sesion.haySesion()) return Result.failure(SesionExpiradaException())
        delay(SIMULACION_MS)
        return Result.success(copiaDeLaLista())
    }

    override suspend fun getCachedProcedures(): List<Procedure> =
        if (sesion.haySesion()) copiaDeLaLista() else emptyList()

    override suspend fun getProcedure(id: String): Result<Procedure> {
        if (!sesion.haySesion()) return Result.failure(SesionExpiradaException())
        val tramite = copiaDeLaLista().firstOrNull { it.id == id }
        return if (tramite != null) Result.success(tramite) else Result.failure(Exception("Trámite no encontrado"))
    }

    private fun copiaDeLaLista(): List<Procedure> = synchronized(tramites) { tramites.toList() }

    private companion object {
        const val SIMULACION_MS = 400L
    }
}
