package cl.duoc.myapplication.domain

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
import cl.duoc.myapplication.model.etiqueta

/** Una transición posible: desde un estado, hacia otro, y quién puede hacerla. */
data class Transicion(
    val desde: ProcedureStatus,
    val hacia: ProcedureStatus,
    val rol: Rol,
    val accion: String
)

/**
 * Única fuente de verdad del ciclo de vida del trámite (sección 4.1 del plan).
 * Es una clase pura (sin Android) para poder probarla entera. El servidor debe validar lo mismo.
 */
object ProcedureStateMachine {

    val transiciones: List<Transicion> = listOf(
        Transicion(BORRADOR, PENDIENTE_FIRMA, Rol.CLIENTE, "Completar datos"),
        Transicion(PENDIENTE_FIRMA, ENVIADO, Rol.CLIENTE, "Firmar y enviar"),
        Transicion(ENVIADO, EN_REVISION, Rol.NOTARIO, "Tomar para revisión"),
        Transicion(EN_REVISION, APROBADO, Rol.NOTARIO, "Aprobar"),
        Transicion(APROBADO, FINALIZADO, Rol.SISTEMA, "Generar código de verificación"),
        Transicion(EN_REVISION, OBSERVADO, Rol.NOTARIO, "Devolver con observaciones"),
        Transicion(OBSERVADO, ENVIADO, Rol.CLIENTE, "Reenviar corregido"),
        Transicion(EN_REVISION, RECHAZADO, Rol.NOTARIO, "Rechazar"),
        Transicion(BORRADOR, CANCELADO, Rol.CLIENTE, "Cancelar"),
        Transicion(PENDIENTE_FIRMA, CANCELADO, Rol.CLIENTE, "Cancelar"),
        Transicion(ENVIADO, CANCELADO, Rol.CLIENTE, "Cancelar")
    )

    fun puedeTransicionar(desde: ProcedureStatus, hacia: ProcedureStatus, rol: Rol): Boolean =
        transiciones.any { it.desde == desde && it.hacia == hacia && it.rol == rol }

    /** Estados a los que [rol] puede llevar un trámite que está en [desde]. */
    fun siguientes(desde: ProcedureStatus, rol: Rol): List<ProcedureStatus> =
        transiciones.filter { it.desde == desde && it.rol == rol }.map { it.hacia }

    /**
     * Valida el cambio y devuelve el nuevo estado, o un error con un mensaje para mostrar.
     */
    fun transicionar(desde: ProcedureStatus, hacia: ProcedureStatus, rol: Rol): Result<ProcedureStatus> {
        if (puedeTransicionar(desde, hacia, rol)) return Result.success(hacia)
        val alguienPuede = transiciones.any { it.desde == desde && it.hacia == hacia }
        val mensaje = if (alguienPuede) {
            "No tienes permiso para hacer este cambio"
        } else {
            "Un trámite ${etiquetaEnMinusculas(desde)} no puede pasar a ${etiquetaEnMinusculas(hacia)}"
        }
        return Result.failure(TransicionInvalidaException(mensaje, sinPermiso = alguienPuede))
    }

    private fun etiquetaEnMinusculas(estado: ProcedureStatus) = estado.etiqueta().lowercase()
}

/** Cambio de estado no permitido. [sinPermiso] = el cambio existe, pero no para ese rol (equivale a un 403). */
class TransicionInvalidaException(mensaje: String, val sinPermiso: Boolean) : Exception(mensaje)
