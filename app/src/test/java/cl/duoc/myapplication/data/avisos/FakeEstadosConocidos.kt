package cl.duoc.myapplication.data.avisos

import cl.duoc.myapplication.model.ProcedureStatus

/** Estados conocidos en memoria para las pruebas. */
class FakeEstadosConocidos : EstadosConocidos {
    val porUsuario = mutableMapOf<String, Map<String, ProcedureStatus>>()
    override suspend fun leer(usuario: String) = porUsuario[usuario]
    override suspend fun guardar(usuario: String, foto: Map<String, ProcedureStatus>) { porUsuario[usuario] = foto }
}
