package cl.duoc.myapplication.viewmodel

import cl.duoc.myapplication.data.repository.mensajeParaUsuario
import cl.duoc.myapplication.data.repository.ProcedureRepository
import cl.duoc.myapplication.data.repository.SinConexionException
import cl.duoc.myapplication.model.HistoryUiState
import cl.duoc.myapplication.model.Procedure

/**
 * Carga "primero lo guardado, después lo del servidor" (offline-first):
 * 1. Muestra enseguida la última lista guardada en el teléfono.
 * 2. Pide la lista al servidor (una sola petición) y la reemplaza.
 * Si el servidor falla pero había lista guardada, la deja visible con un aviso.
 */
/**
 * Actualiza la lista al deslizar hacia abajo: la lista visible se mantiene
 * mientras se consulta el servidor. Si falla, sigue visible con un aviso.
 */
internal suspend fun refrescarLista(
    repository: ProcedureRepository,
    incluir: (Procedure) -> Boolean,
    actual: HistoryUiState,
    actualizar: (HistoryUiState) -> Unit
) {
    if (actual.procedures.isEmpty()) {
        cargarConCache(repository, incluir, actualizar)
        return
    }
    actualizar(actual.copy(isRefreshing = true))

    val resultado = repository.getProcedures()
    if (resultado.isSuccess) {
        actualizar(HistoryUiState(procedures = resultado.getOrNull().orEmpty().filter(incluir)))
    } else {
        val error = resultado.exceptionOrNull()
        val aviso = if (error is SinConexionException) {
            "Sin conexión: mostrando la última lista guardada"
        } else {
            mensajeParaUsuario(error, "Error al actualizar")
        }
        actualizar(actual.copy(isRefreshing = false, aviso = aviso))
    }
}

internal suspend fun cargarConCache(
    repository: ProcedureRepository,
    incluir: (Procedure) -> Boolean,
    actualizar: (HistoryUiState) -> Unit
) {
    val guardados = repository.getCachedProcedures().filter(incluir)
    actualizar(HistoryUiState(procedures = guardados, isLoading = guardados.isEmpty()))

    val resultado = repository.getProcedures()
    if (resultado.isSuccess) {
        actualizar(HistoryUiState(procedures = resultado.getOrNull().orEmpty().filter(incluir)))
        return
    }

    val error = resultado.exceptionOrNull()
    val mensaje = mensajeParaUsuario(error, "Error al cargar")
    if (guardados.isEmpty()) {
        actualizar(HistoryUiState(errorMessage = mensaje))
    } else {
        val aviso = if (error is SinConexionException) {
            "Sin conexión: mostrando la última lista guardada"
        } else {
            mensaje
        }
        actualizar(HistoryUiState(procedures = guardados, aviso = aviso))
    }
}
