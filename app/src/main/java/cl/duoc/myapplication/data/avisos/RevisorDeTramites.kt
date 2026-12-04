package cl.duoc.myapplication.data.avisos

import cl.duoc.myapplication.data.preferences.PreferenciasApp
import cl.duoc.myapplication.data.repository.ProcedureRepository
import cl.duoc.myapplication.data.session.SessionManager
import cl.duoc.myapplication.domain.AvisoTramite
import cl.duoc.myapplication.domain.AvisosTramites
import cl.duoc.myapplication.model.Rol
import kotlinx.coroutines.flow.first

/** Resultado de una revisión, para saber qué pasó (y para las pruebas). */
enum class ResultadoRevision { AVISOS_DESACTIVADOS, SIN_SESION, NO_ES_CLIENTE, SIN_CONEXION, PRIMERA_REVISION, REVISADO }

/** [detectados]: cambios encontrados; [mostrados]: notificaciones que el teléfono dejó mostrar. */
data class ResumenRevision(val resultado: ResultadoRevision, val detectados: Int = 0, val mostrados: Int = 0)

/**
 * Revisa los trámites del cliente con sesión y avisa los cambios de estado (F6-T2). Lo usa el
 * trabajo periódico de WorkManager y el botón "Buscar novedades ahora" del perfil.
 */
class RevisorDeTramites(
    private val sesion: SessionManager,
    private val tramites: ProcedureRepository,
    private val preferencias: PreferenciasApp,
    private val estados: EstadosConocidos,
    /** Muestra los avisos y devuelve cuántos pudo mostrar (sin permiso, 0). */
    private val mostrar: (List<AvisoTramite>) -> Int
) {
    suspend fun revisar(): ResumenRevision {
        if (!preferencias.notificaciones.first()) return ResumenRevision(ResultadoRevision.AVISOS_DESACTIVADOS)
        if (!sesion.haySesion()) return ResumenRevision(ResultadoRevision.SIN_SESION)
        if (sesion.rolActual() != Rol.CLIENTE) return ResumenRevision(ResultadoRevision.NO_ES_CLIENTE)
        val usuario = sesion.correoActual() ?: return ResumenRevision(ResultadoRevision.SIN_SESION)

        val lista = tramites.getProcedures().getOrNull() ?: return ResumenRevision(ResultadoRevision.SIN_CONEXION)
        val anteriores = estados.leer(usuario)
        val avisos = AvisosTramites.detectar(anteriores, lista)
        estados.guardar(usuario, AvisosTramites.foto(lista))
        val mostrados = if (avisos.isEmpty()) 0 else mostrar(avisos)
        val resultado = if (anteriores == null) ResultadoRevision.PRIMERA_REVISION else ResultadoRevision.REVISADO
        return ResumenRevision(resultado, avisos.size, mostrados)
    }

    /** Mensaje para el botón "Buscar novedades ahora" del perfil. */
    fun mensaje(resumen: ResumenRevision): String = when (resumen.resultado) {
        ResultadoRevision.AVISOS_DESACTIVADOS -> "Activa las notificaciones para recibir avisos"
        ResultadoRevision.SIN_SESION -> "Inicia sesión para revisar tus trámites"
        ResultadoRevision.NO_ES_CLIENTE -> "Los avisos de estado son para los clientes"
        ResultadoRevision.SIN_CONEXION -> "No se pudo revisar: sin conexión con el servidor"
        ResultadoRevision.PRIMERA_REVISION -> "Listo: desde ahora te avisaremos cuando cambie el estado de tus trámites"
        ResultadoRevision.REVISADO -> when {
            resumen.detectados == 0 -> "Sin novedades: tus trámites siguen igual"
            resumen.mostrados == 0 -> "Hay ${resumen.detectados} novedades, pero el teléfono no permite mostrar notificaciones de NotariaX"
            resumen.detectados == 1 -> "Encontramos 1 novedad: revisa la notificación"
            else -> "Encontramos ${resumen.detectados} novedades: revisa las notificaciones"
        }
    }
}
