package cl.duoc.myapplication.domain

import cl.duoc.myapplication.model.Firmante
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.validation.Validators

/**
 * Reglas del trámite con varios firmantes (F6-T4), sin Android.
 *
 * El representante legal firma en la app como siempre; los demás firmantes de la empresa se
 * agregan en el asistente y su firma se simula. Mientras falte alguno, el trámite queda en
 * PENDIENTE_FIRMA; cuando firma el último, pasa a ENVIADO (llega al notario).
 */
object MultiFirma {

    /** Firmantes adicionales como máximo (además del representante legal). */
    const val MAXIMO = 5

    /** Solo correos de prueba (.test): así nunca se ingresa el correo de una persona real. */
    private const val DOMINIO_PRUEBA = ".test"

    /** Errores del firmante que se quiere agregar: (errorNombre, errorCorreo); ambos null = válido. */
    fun validarNuevo(nombre: String, correo: String, existentes: List<Firmante>): Pair<String?, String?> {
        val correoLimpio = normalizarCorreo(correo)
        val errorNombre = when {
            existentes.size >= MAXIMO -> "Puedes agregar hasta $MAXIMO firmantes"
            else -> Validators.validarNombre(nombre.trim())
        }
        val errorCorreo = Validators.validarCorreo(correoLimpio) ?: when {
            !correoLimpio.endsWith(DOMINIO_PRUEBA) -> "Usa un correo de prueba terminado en .test (ej. ana@notariax.test)"
            existentes.any { it.correo == correoLimpio } -> "Ese correo ya está en la lista"
            else -> null
        }
        return errorNombre to errorCorreo
    }

    /** Firmante listo para guardar (sin espacios sobrantes y con el correo en minúsculas). */
    fun nuevo(nombre: String, correo: String): Firmante =
        Firmante(nombre = nombre.trim().replace(Regex("\\s+"), " "), correo = normalizarCorreo(correo))

    fun normalizarCorreo(correo: String): String = correo.trim().lowercase()

    fun todosFirmaron(firmantes: List<Firmante>): Boolean = firmantes.all { it.firmo }

    fun pendientes(firmantes: List<Firmante>): List<Firmante> = firmantes.filterNot { it.firmo }

    /**
     * Estado en que queda el trámite cuando firma el representante: ENVIADO si no hay nadie más
     * por firmar; si no, sigue en PENDIENTE_FIRMA esperando al resto.
     */
    fun estadoTrasFirmaDelRepresentante(firmantes: List<Firmante>): ProcedureStatus =
        if (todosFirmaron(firmantes)) ProcedureStatus.ENVIADO else ProcedureStatus.PENDIENTE_FIRMA

    /**
     * Registra (simulada) la firma del firmante con ese [correo]. Falla si no está en la lista o
     * si ya había firmado.
     */
    fun firmar(firmantes: List<Firmante>, correo: String, momento: Long): Result<List<Firmante>> {
        val buscado = normalizarCorreo(correo)
        val firmante = firmantes.firstOrNull { it.correo == buscado }
            ?: return Result.failure(IllegalArgumentException("Ese firmante no es parte del trámite"))
        if (firmante.firmo) return Result.failure(IllegalStateException("${firmante.nombre} ya había firmado"))
        return Result.success(firmantes.map { if (it.correo == buscado) it.copy(firmadoEn = momento) else it })
    }

    /** "2 de 3 firmantes firmaron" (cuenta solo a los firmantes adicionales). */
    fun progreso(firmantes: List<Firmante>): String {
        val firmaron = firmantes.count { it.firmo }
        return if (firmantes.size == 1) {
            if (firmaron == 1) "El firmante ya firmó" else "Falta 1 firmante"
        } else {
            "$firmaron de ${firmantes.size} firmantes firmaron"
        }
    }

    /** Comentario del historial cuando firma el último y el trámite se envía al notario. */
    fun comentarioEnvio(firmantes: List<Firmante>): String =
        if (firmantes.size == 1) "Firmó ${firmantes.first().nombre} (simulado): trámite enviado al notario"
        else "Firmaron los ${firmantes.size} firmantes (simulado): trámite enviado al notario"
}
