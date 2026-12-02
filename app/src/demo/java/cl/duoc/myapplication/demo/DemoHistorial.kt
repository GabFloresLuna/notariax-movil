package cl.duoc.myapplication.demo

import cl.duoc.myapplication.domain.ProcedureStateMachine
import cl.duoc.myapplication.model.EventoTramite
import cl.duoc.myapplication.model.Observacion
import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.model.ProcedureStatus.APROBADO
import cl.duoc.myapplication.model.ProcedureStatus.BORRADOR
import cl.duoc.myapplication.model.ProcedureStatus.CANCELADO
import cl.duoc.myapplication.model.ProcedureStatus.ENVIADO
import cl.duoc.myapplication.model.ProcedureStatus.EN_REVISION
import cl.duoc.myapplication.model.ProcedureStatus.FINALIZADO
import cl.duoc.myapplication.model.ProcedureStatus.OBSERVADO
import cl.duoc.myapplication.model.ProcedureStatus.PENDIENTE_FIRMA
import cl.duoc.myapplication.model.ProcedureStatus.RECHAZADO
import cl.duoc.myapplication.model.Rol

/**
 * Historial y observaciones ficticias de los trámites demo, coherentes con su estado actual:
 * cada trámite recorre el camino del diagrama 4.1 hasta llegar a donde está.
 */
internal object DemoHistorial {

    const val NOMBRE_NOTARIO = "Notario Demo"
    const val NOMBRE_SISTEMA = "Sistema NotariaX"

    /** Camino típico desde la creación hasta [estado]. */
    fun caminoHasta(estado: ProcedureStatus): List<ProcedureStatus> = when (estado) {
        BORRADOR -> listOf(BORRADOR)
        PENDIENTE_FIRMA -> listOf(BORRADOR, PENDIENTE_FIRMA)
        ENVIADO -> listOf(BORRADOR, PENDIENTE_FIRMA, ENVIADO)
        EN_REVISION -> caminoHasta(ENVIADO) + EN_REVISION
        OBSERVADO -> caminoHasta(EN_REVISION) + OBSERVADO
        APROBADO -> caminoHasta(EN_REVISION) + APROBADO
        FINALIZADO -> caminoHasta(APROBADO) + FINALIZADO
        RECHAZADO -> caminoHasta(EN_REVISION) + RECHAZADO
        CANCELADO -> listOf(BORRADOR, PENDIENTE_FIRMA, CANCELADO)
    }

    fun historialInicial(tramites: List<Procedure>): List<EventoTramite> {
        var siguienteId = 1
        return tramites.flatMap { tramite ->
            val camino = caminoHasta(tramite.estado)
            val inicio = tramite.creadoEn ?: 0L
            val fin = tramite.actualizadoEn ?: inicio
            val paso = if (camino.size > 1) (fin - inicio) / (camino.size - 1) else 0L

            camino.mapIndexed { indice, estado ->
                val anterior = camino.getOrNull(indice - 1)
                val rol = if (anterior == null) Rol.CLIENTE else rolDe(anterior, estado)
                EventoTramite(
                    id = (siguienteId++).toString(),
                    procedureId = tramite.id,
                    actorRol = rol,
                    actorNombre = nombreDe(rol, tramite),
                    estadoAnterior = anterior,
                    estadoNuevo = estado,
                    comentario = comentarioDe(estado, tramite),
                    creadoEn = inicio + paso * indice
                )
            }
        }
    }

    fun observacionesIniciales(tramites: List<Procedure>): List<Observacion> {
        val textos = mapOf(
            "9" to listOf(
                "La promesa no indica el monto pactado (dato ficticio de prueba)." to "Promesa de compraventa demo.pdf",
                "Falta la firma en la última página del anexo." to "Anexo demo.pdf"
            ),
            "8" to listOf("El RUT del trabajador no coincide con el del contrato." to "Contrato de trabajo demo.pdf")
        )
        var siguienteId = 1
        return tramites.filter { it.id in textos }.flatMap { tramite ->
            textos.getValue(tramite.id).map { (texto, documento) ->
                Observacion(
                    id = (siguienteId++).toString(),
                    procedureId = tramite.id,
                    texto = texto,
                    documentoNombre = documento,
                    creadoEn = tramite.actualizadoEn ?: 0L
                )
            }
        }
    }

    // Quién hace cada paso según la máquina de estados (la única fuente de verdad)
    private fun rolDe(desde: ProcedureStatus, hacia: ProcedureStatus): Rol =
        ProcedureStateMachine.transiciones.first { it.desde == desde && it.hacia == hacia }.rol

    fun nombreDe(rol: Rol, tramite: Procedure): String = when (rol) {
        Rol.CLIENTE -> tramite.nombreCompleto
        Rol.NOTARIO -> NOMBRE_NOTARIO
        Rol.SISTEMA -> NOMBRE_SISTEMA
        Rol.ADMIN -> "Admin Demo"
    }

    private fun comentarioDe(estado: ProcedureStatus, tramite: Procedure): String? = when (estado) {
        BORRADOR -> "Trámite creado"
        PENDIENTE_FIRMA -> "Datos y documentos completos"
        ENVIADO -> tramite.mecanismoFirma.takeIf { it.isNotBlank() }?.let { "Firmado: $it" }
        EN_REVISION -> "El notario tomó el trámite"
        OBSERVADO -> "Devuelto con observaciones"
        APROBADO -> "Documentos y firma conformes"
        FINALIZADO -> tramite.codigoVerificacion?.let { "Código de verificación $it" }
        RECHAZADO -> "Documento ilegible: no se puede verificar la firma"
        CANCELADO -> "Cancelado por el cliente"
    }
}
