package cl.duoc.myapplication.data.borrador

import cl.duoc.myapplication.domain.BorradorAsistente

/**
 * Avance del asistente "Nuevo trámite" guardado en el teléfono (F3-T5). Hay uno solo: el
 * trámite que se está armando. Se borra al enviarlo, al descartarlo y al cerrar sesión.
 */
interface BorradorLocal {
    suspend fun leer(): BorradorAsistente?
    suspend fun guardar(borrador: BorradorAsistente)
    suspend fun borrar()
}
