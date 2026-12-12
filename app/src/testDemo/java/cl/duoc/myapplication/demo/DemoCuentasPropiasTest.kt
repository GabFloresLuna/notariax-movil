package cl.duoc.myapplication.demo

import cl.duoc.myapplication.data.repository.NoEncontradoException
import cl.duoc.myapplication.data.repository.SinSesionException
import cl.duoc.myapplication.model.Rol
import cl.duoc.myapplication.model.TipoFirma
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Cada cuenta ve solo sus trámites: una cuenta nueva no hereda los datos de ejemplo. */
class DemoCuentasPropiasTest {

    private val sesion = DemoSessionManager()
    private val auth = DemoAuthRepository(sesion)
    private val tramites = DemoProcedureRepository(sesion, esperaMs = 0)

    private fun registrarYEntrar(correo: String) = runBlocking {
        auth.registerUser("Ana", "Prueba", "12345678-5", correo, "clave1234").getOrThrow()
        auth.login(correo, "clave1234").getOrThrow()
    }

    private suspend fun crearTramite() = tramites.createProcedure(
        rut = "12345678-5", nombreCompleto = "Ana Prueba", tipoPersona = "Persona natural",
        tipoFirma = TipoFirma.SIMPLE, direccion = "", representante = "", documentos = emptyList(),
        mecanismoFirma = "Firma manuscrita digital", formatoId = null, datosFormato = emptyMap(), firmantes = emptyList()
    ).getOrThrow()

    @Test
    fun cuentaNueva_noVeLosTramitesDeEjemplo() = runBlocking {
        registrarYEntrar("ana.prueba@notariax.test")

        assertTrue(tramites.getProcedures().getOrThrow().isEmpty())
        assertTrue(tramites.getProcedure("13").exceptionOrNull() is NoEncontradoException)
    }

    @Test
    fun cuentaNueva_entraConSuNombreYComoCliente() = runBlocking {
        // Aunque el correo empiece como el del notario demo, una cuenta nueva siempre es cliente
        registrarYEntrar("notario.falso@notariax.test")

        assertEquals(Rol.CLIENTE, sesion.rolActual())
        assertEquals("Ana Prueba", sesion.nombreActual())
    }

    @Test
    fun loQueCreaUnaCuenta_loVeElNotarioPeroNoOtroCliente() = runBlocking {
        registrarYEntrar("ana.prueba@notariax.test")
        val propio = crearTramite()
        assertEquals(listOf(propio.id), tramites.getProcedures().getOrThrow().map { it.id })

        auth.login("cliente.demo@notariax.test", DemoData.PASSWORD_DEMO)
        assertTrue(tramites.getProcedures().getOrThrow().none { it.id == propio.id })

        auth.login("notario.demo@notariax.test", DemoData.PASSWORD_DEMO)
        assertTrue(tramites.getBandejaNotario().getOrThrow().any { it.id == propio.id })
    }

    @Test
    fun clienteYEmpresaDemo_tienenCadaUnoSusTramites() = runBlocking {
        auth.login("cliente.demo@notariax.test", DemoData.PASSWORD_DEMO)
        val delCliente = tramites.getProcedures().getOrThrow()
        auth.login("empresa.demo@notariax.test", DemoData.PASSWORD_DEMO)
        val deLaEmpresa = tramites.getProcedures().getOrThrow()

        assertTrue(delCliente.isNotEmpty() && deLaEmpresa.isNotEmpty())
        assertTrue(delCliente.all { it.tipoPersona != "Empresa" })
        assertTrue(deLaEmpresa.all { it.tipoPersona == "Empresa" })
    }

    @Test
    fun sinSesion_pideIngresarSinDecirQueExpiro() = runBlocking {
        val error = tramites.getProcedures().exceptionOrNull()

        assertTrue(error is SinSesionException)
        assertEquals("Inicia sesión o crea tu cuenta para continuar", error?.message)
    }
}
