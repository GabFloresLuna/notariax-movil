package cl.duoc.myapplication.data.session

import cl.duoc.myapplication.data.local.FakeProcedureDao
import cl.duoc.myapplication.data.local.FakeUsuarioDao
import cl.duoc.myapplication.data.local.UsuarioEntity
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** F7-T1: el token se guarda cifrado; uno viejo en texto plano se migra y uno ilegible cierra la sesión. */
class SesionCifradaTest {

    /** Cifrador de prueba: invierte el texto (en el teléfono se usa el Android Keystore). */
    private class CifradorFalso : CifradorToken {
        var falla = false
        override fun cifrar(texto: String) = CifradorToken.PREFIJO + texto.reversed()
        override fun descifrar(cifrado: String) = if (falla) null else cifrado.removePrefix(CifradorToken.PREFIJO).reversed()
    }

    private val dao = FakeUsuarioDao()
    private val cifrador = CifradorFalso()
    private var temporalesBorrados = 0
    private val sesion = RoomSessionManager(dao, FakeProcedureDao(), alCerrarSesion = { temporalesBorrados++ }, cifrador = cifrador)

    @Test
    fun iniciarSesion_guardaElTokenCifrado_peroLoEntregaEnClaro() = runTest {
        sesion.iniciarSesion("a@notariax.test", "secreto")

        assertEquals("v1:oterces", dao.usuarios["a@notariax.test"]?.token)
        assertEquals("secreto", sesion.tokenActual())
    }

    @Test
    fun alAbrirLaApp_leeYDescifraElToken() {
        dao.usuarios["a@notariax.test"] = UsuarioEntity("a@notariax.test", "", logueado = true, token = "v1:oterces")

        assertEquals("secreto", sesion.tokenActual())
    }

    @Test
    fun tokenDeUnaVersionAnterior_seCifraAlLeerlo() {
        dao.usuarios["a@notariax.test"] = UsuarioEntity("a@notariax.test", "", logueado = true, token = "secreto")

        assertEquals("secreto", sesion.tokenActual())
        assertEquals("v1:oterces", dao.usuarios["a@notariax.test"]?.token)
    }

    @Test
    fun tokenQueNoSePuedeDescifrar_cierraLaSesion() = runTest {
        dao.usuarios["a@notariax.test"] = UsuarioEntity("a@notariax.test", "", logueado = true, token = "v1:xxx")
        cifrador.falla = true

        assertNull(sesion.tokenActual())
        assertFalse(dao.usuarios.getValue("a@notariax.test").logueado)
    }

    @Test
    fun cerrarSesion_borraElTokenYLosTemporales() = runTest {
        sesion.iniciarSesion("a@notariax.test", "secreto")

        sesion.cerrarSesion()

        assertFalse(sesion.haySesion())
        assertEquals("", dao.usuarios.getValue("a@notariax.test").token)
        assertTrue(temporalesBorrados == 1)
    }
}

/** F7-T1: al validar el token guardado, AuthRepositoryImpl no debe cifrarlo dos veces. */
class SesionCifradaConAuthTest {

    private class CifradorFalso : CifradorToken {
        override fun cifrar(texto: String) = CifradorToken.PREFIJO + texto.reversed()
        override fun descifrar(cifrado: String) = cifrado.removePrefix(CifradorToken.PREFIJO).reversed()
    }

    @Test
    fun validarElTokenAlAbrirLaApp_loVuelveAGuardarUnaSolaVezCifrado() = kotlinx.coroutines.runBlocking {
        val dao = FakeUsuarioDao()
        val sesion = RoomSessionManager(dao, FakeProcedureDao(), cifrador = CifradorFalso())
        val api = io.mockk.mockk<cl.duoc.myapplication.data.remote.ApiService>()
        io.mockk.coEvery { api.me() } returns cl.duoc.myapplication.model.MeResponse(
            email = "a@notariax.test", id = 1, name = "Cliente", apellidos = "Demo", role = "CLIENTE"
        )
        dao.usuarios["a@notariax.test"] = UsuarioEntity("a@notariax.test", "", logueado = true, token = "v1:oterces")
        val auth = cl.duoc.myapplication.data.repository.AuthRepositoryImpl(api, dao, sesion)

        assertEquals("a@notariax.test", auth.getUsuarioLogueado())

        assertEquals("v1:oterces", dao.usuarios.getValue("a@notariax.test").token)
        assertEquals("secreto", sesion.tokenActual())
    }
}
