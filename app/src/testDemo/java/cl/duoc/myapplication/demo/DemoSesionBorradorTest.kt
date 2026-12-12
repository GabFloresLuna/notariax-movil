package cl.duoc.myapplication.demo

import cl.duoc.myapplication.model.Rol
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

/** F9-T3: en la demo, el borrador de una sesión anterior no se muestra a quien entra después. */
class DemoSesionBorradorTest {

    @Test
    fun alIniciarYCerrarSesion_seLimpiaElBorradorLocal() = runBlocking {
        var limpiezasAlEntrar = 0
        var limpiezasAlSalir = 0
        val sesion = DemoSessionManager(alCerrarSesion = { limpiezasAlSalir++ }, alIniciarSesion = { limpiezasAlEntrar++ })
        val auth = DemoAuthRepository(sesion)

        auth.registerUser("Prueba", "Registro", "22.222.222-2", "prueba.registro@notariax.test", "demo1234")
        auth.login("prueba.registro@notariax.test", "demo1234")
        sesion.iniciarSesion("cliente.demo@notariax.test", "token-demo", Rol.CLIENTE, "Cliente Demo")
        sesion.cerrarSesion()

        assertEquals(2, limpiezasAlEntrar)
        assertEquals(1, limpiezasAlSalir)
    }
}
