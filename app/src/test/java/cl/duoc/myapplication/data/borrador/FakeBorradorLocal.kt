package cl.duoc.myapplication.data.borrador

import cl.duoc.myapplication.domain.BorradorAsistente

/** Borrador local en memoria para las pruebas. */
class FakeBorradorLocal(var guardado: BorradorAsistente? = null) : BorradorLocal {

    var vecesGuardado = 0
        private set

    override suspend fun leer(): BorradorAsistente? = guardado

    override suspend fun guardar(borrador: BorradorAsistente) {
        vecesGuardado++
        guardado = borrador
    }

    override suspend fun borrar() {
        guardado = null
    }
}
