package cl.duoc.myapplication.data.avisos

import cl.duoc.myapplication.data.preferences.FakePreferenciasApp
import cl.duoc.myapplication.data.repository.FakeProcedureRepository
import cl.duoc.myapplication.data.repository.SinConexionException
import cl.duoc.myapplication.data.session.FakeSessionManager
import cl.duoc.myapplication.domain.AvisoTramite
import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.model.Rol
import cl.duoc.myapplication.model.TipoFirma
import cl.duoc.myapplication.model.TipoPersona
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Revisión de cambios para las notificaciones (F6-T2): cuándo revisa, qué guarda y qué avisa. */
class RevisorDeTramitesTest {

    private val sesion = FakeSessionManager()
    private val tramites = FakeProcedureRepository()
    private val preferencias = FakePreferenciasApp(visto = true)
    private val estados = FakeEstadosConocidos()
    private val mostrados = mutableListOf<AvisoTramite>()
    private var permitidos = true
    private val revisor = RevisorDeTramites(sesion, tramites, preferencias, estados) { avisos ->
        if (permitidos) { mostrados += avisos; avisos.size } else 0
    }

    private fun t(id: String, estado: ProcedureStatus) =
        Procedure(id, "", "Demo", TipoPersona.NATURAL, TipoFirma.SIMPLE, estado, 0L)

    private fun entrar(correo: String = "cliente.demo@notariax.test", rol: Rol = Rol.CLIENTE) = runBlocking {
        sesion.iniciarSesion(correo, "token", rol, "Demo")
    }

    @Test
    fun primeraRevision_guardaLaFoto_ySegunda_avisaElCambio() = runBlocking {
        entrar()
        tramites.remoto = Result.success(listOf(t("1", ProcedureStatus.ENVIADO)))
        assertEquals(ResultadoRevision.PRIMERA_REVISION, revisor.revisar().resultado)
        assertTrue(mostrados.isEmpty())

        tramites.remoto = Result.success(listOf(t("1", ProcedureStatus.OBSERVADO)))
        val resumen = revisor.revisar()

        assertEquals(ResumenRevision(ResultadoRevision.REVISADO, detectados = 1, mostrados = 1), resumen)
        assertEquals("1", mostrados.single().tramiteId)
        // El mismo cambio no se vuelve a avisar
        assertEquals(0, revisor.revisar().detectados)
    }

    @Test
    fun cadaUsuarioTieneSuPropiaFoto() = runBlocking {
        entrar("cliente.demo@notariax.test")
        tramites.remoto = Result.success(listOf(t("1", ProcedureStatus.ENVIADO)))
        revisor.revisar()
        entrar("empresa.demo@notariax.test")
        assertEquals(ResultadoRevision.PRIMERA_REVISION, revisor.revisar().resultado)
        assertEquals(setOf("cliente.demo@notariax.test", "empresa.demo@notariax.test"), estados.porUsuario.keys)
    }

    @Test
    fun noRevisa_sinAvisos_sinSesion_niParaElNotario() = runBlocking {
        preferencias.notificaciones.value = false
        entrar()
        assertEquals(ResultadoRevision.AVISOS_DESACTIVADOS, revisor.revisar().resultado)

        preferencias.notificaciones.value = true
        sesion.cerrarSesion()
        assertEquals(ResultadoRevision.SIN_SESION, revisor.revisar().resultado)

        entrar("notario.demo@notariax.test", Rol.NOTARIO)
        assertEquals(ResultadoRevision.NO_ES_CLIENTE, revisor.revisar().resultado)
        assertTrue(estados.porUsuario.isEmpty())
    }

    @Test
    fun sinConexion_noPierdeLaFotoAnterior() = runBlocking {
        entrar()
        tramites.remoto = Result.success(listOf(t("1", ProcedureStatus.ENVIADO)))
        revisor.revisar()
        tramites.remoto = Result.failure(SinConexionException())
        assertEquals(ResultadoRevision.SIN_CONEXION, revisor.revisar().resultado)
        assertEquals(mapOf("1" to ProcedureStatus.ENVIADO), estados.porUsuario["cliente.demo@notariax.test"])
    }

    @Test
    fun mensajes_paraElBotonDelPerfil() = runBlocking {
        entrar()
        tramites.remoto = Result.success(listOf(t("1", ProcedureStatus.ENVIADO)))
        assertTrue("desde ahora te avisaremos" in revisor.mensaje(revisor.revisar()))
        assertEquals("Sin novedades: tus trámites siguen igual", revisor.mensaje(revisor.revisar()))

        permitidos = false
        tramites.remoto = Result.success(listOf(t("1", ProcedureStatus.RECHAZADO)))
        assertTrue("no permite mostrar notificaciones" in revisor.mensaje(revisor.revisar()))
    }
}
