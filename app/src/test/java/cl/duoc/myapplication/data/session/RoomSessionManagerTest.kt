package cl.duoc.myapplication.data.session

import app.cash.turbine.test
import cl.duoc.myapplication.data.local.DocumentoEntity
import cl.duoc.myapplication.data.local.FakeProcedureDao
import cl.duoc.myapplication.data.local.FakeUsuarioDao
import cl.duoc.myapplication.data.local.ProcedureEntity
import cl.duoc.myapplication.data.local.UsuarioEntity
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RoomSessionManagerTest {

    private val dao = FakeUsuarioDao()
    private val procedureDao = FakeProcedureDao()
    private val sesion = RoomSessionManager(dao, procedureDao)

    @Test
    fun tokenActual_leeElTokenGuardadoEnRoom() {
        dao.usuarios["a@a.cl"] = UsuarioEntity("a@a.cl", "", logueado = true, token = "abc")

        assertEquals("abc", sesion.tokenActual())
    }

    @Test
    fun tokenActual_sinSesion_esNull() {
        assertNull(sesion.tokenActual())
    }

    @Test
    fun iniciarSesion_guardaEnRoomSinContrasenaYActualizaElToken() = runTest {
        sesion.iniciarSesion("a@a.cl", "tok")

        assertEquals("tok", sesion.tokenActual())
        assertTrue(sesion.haySesion())
        assertEquals("", dao.usuarios["a@a.cl"]?.password)
        assertTrue(dao.usuarios["a@a.cl"]?.logueado == true)
    }

    @Test
    fun cerrarSesion_borraElTokenDeMemoriaYDeRoom() = runTest {
        sesion.iniciarSesion("a@a.cl", "tok")

        sesion.cerrarSesion()

        assertNull(sesion.tokenActual())
        assertFalse(sesion.haySesion())
        assertEquals("", dao.usuarios["a@a.cl"]?.token)
    }

    @Test
    fun cerrarSesion_borraLaCacheDeTramites() = runTest {
        procedureDao.insertarTramites(
            listOf(ProcedureEntity(1, "1-9", "Demo", "Persona natural", "Simple", "PENDIENTE", null, "", "", "", true))
        )
        procedureDao.insertarDocumentos(listOf(DocumentoEntity(procedureId = 1, nombre = "a.pdf", uri = "u")))

        sesion.cerrarSesion()

        assertTrue(procedureDao.tramites.isEmpty())
        assertTrue(procedureDao.documentos.isEmpty())
    }

    @Test
    fun expirarSesion_cierraYEmiteElEvento() = runTest {
        sesion.iniciarSesion("a@a.cl", "tok")

        sesion.sesionExpirada.test {
            sesion.expirarSesion(notificar = true)
            awaitItem()
            cancelAndIgnoreRemainingEvents()
        }
        assertNull(sesion.tokenActual())
    }

    @Test
    fun expirarSesion_sinNotificar_noEmite() = runTest {
        sesion.iniciarSesion("a@a.cl", "tok")

        sesion.sesionExpirada.test {
            sesion.expirarSesion(notificar = false)
            expectNoEvents()
        }
        assertNull(sesion.tokenActual())
    }
}
