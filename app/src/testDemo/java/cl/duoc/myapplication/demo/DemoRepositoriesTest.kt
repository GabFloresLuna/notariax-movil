package cl.duoc.myapplication.demo

import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.model.TipoFirma
import cl.duoc.myapplication.validation.Validators
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DemoRepositoriesTest {

    private val sesion = DemoSessionManager()
    private val auth = DemoAuthRepository(sesion)
    private val tramites = DemoProcedureRepository(sesion)

    @Test
    fun datosDemo_tienen15TramitesEnTodosLosEstadosConRutValido() {
        val lista = DemoData.tramitesIniciales()

        assertTrue(lista.size >= 15)
        assertEquals(ProcedureStatus.values().toSet(), lista.map { it.estado }.toSet())
        lista.forEach { assertNull("RUT inválido: ${it.rut}", Validators.validarRut(it.rut)) }
        assertEquals(lista.size, lista.map { it.id }.toSet().size)
    }

    @Test
    fun login_conUsuarioDemo_abreSesion() = runBlocking {
        val resultado = auth.login("cliente.demo@notariax.test", DemoData.PASSWORD_DEMO)

        assertTrue(resultado.isSuccess)
        assertEquals("cliente.demo@notariax.test", auth.getUsuarioLogueado())
    }

    @Test
    fun login_conClaveMala_falla() = runBlocking {
        val resultado = auth.login("cliente.demo@notariax.test", "otra")

        assertEquals("Correo o contraseña incorrectos", resultado.exceptionOrNull()?.message)
        assertNull(auth.getUsuarioLogueado())
    }

    @Test
    fun registrar_correoRepetido_falla() = runBlocking {
        val resultado = auth.registerUser("Ana", "Soto", "12345678-5", "cliente.demo@notariax.test", "clave1234")

        assertEquals("Este correo ya está registrado", resultado.exceptionOrNull()?.message)
    }

    @Test
    fun tramites_sinSesion_pideIniciarSesion() = runBlocking {
        assertTrue(tramites.getProcedures().isFailure)
        assertTrue(tramites.getCachedProcedures().isEmpty())
    }

    @Test
    fun crearTramite_quedaPrimeroYEnviado() = runBlocking {
        auth.login("cliente.demo@notariax.test", DemoData.PASSWORD_DEMO)
        val antes = tramites.getProcedures().getOrNull()!!.size

        val creado = tramites.createProcedure(
            rut = DemoData.rut(30303030), nombreCompleto = "Nuevo Demo", tipoPersona = "Persona natural",
            tipoFirma = TipoFirma.SIMPLE, direccion = "", representante = "", documentos = emptyList(),
            mecanismoFirma = "Firma manuscrita digital"
        ).getOrNull()!!

        val lista = tramites.getProcedures().getOrNull()!!
        assertEquals(antes + 1, lista.size)
        assertEquals(creado.id, lista.first().id)
        assertEquals(ProcedureStatus.ENVIADO, creado.estado)
        assertFalse(lista.map { it.id }.groupingBy { it }.eachCount().any { it.value > 1 })
    }
}
