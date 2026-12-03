package cl.duoc.myapplication.demo

import cl.duoc.myapplication.model.Rol
import cl.duoc.myapplication.model.TipoCuenta
import cl.duoc.myapplication.validation.Validators
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Perfiles de la demo (F3-T7): datos ficticios con RUT válido y el tipo de cada cuenta. */
class DemoPerfilTest {

    private val sesion = DemoSessionManager()
    private val auth = DemoAuthRepository(sesion)

    @Test
    fun cadaUsuarioDemo_tieneSuRolTipoYRutValido() = runBlocking {
        val esperados = mapOf(
            "cliente.demo@notariax.test" to (Rol.CLIENTE to TipoCuenta.PERSONA),
            "empresa.demo@notariax.test" to (Rol.CLIENTE to TipoCuenta.EMPRESA),
            "notario.demo@notariax.test" to (Rol.NOTARIO to TipoCuenta.PERSONA),
            "admin.demo@notariax.test" to (Rol.ADMIN to TipoCuenta.PERSONA)
        )
        esperados.forEach { (correo, rolYTipo) ->
            auth.login(correo, DemoData.PASSWORD_DEMO)
            val perfil = auth.getPerfil().getOrThrow()
            assertEquals(correo, perfil.correo)
            assertEquals(rolYTipo, perfil.rol to perfil.tipo)
            assertNull(perfil.rut, Validators.validarRut(perfil.rut))
        }
    }

    @Test
    fun usuarioRegistrado_veSusDatos_ySinSesionFalla() = runBlocking {
        assertTrue(auth.getPerfil().isFailure)

        auth.registerUser("Ana", "Ficticia", "12.345.678-5", "ana@notariax.test", "clave1234")
        auth.login("ana@notariax.test", "clave1234")

        assertEquals("Ana Ficticia", auth.getPerfil().getOrThrow().nombreCompleto)
    }
}
