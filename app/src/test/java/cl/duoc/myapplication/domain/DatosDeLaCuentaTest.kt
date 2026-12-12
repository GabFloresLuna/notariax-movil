package cl.duoc.myapplication.domain

import cl.duoc.myapplication.model.PerfilUsuario
import cl.duoc.myapplication.model.ProcedureUiState
import cl.duoc.myapplication.model.Rol
import cl.duoc.myapplication.model.TipoCuenta
import cl.duoc.myapplication.model.TipoPersona
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

/** F9-T3: el solicitante del trámite parte con los datos de la cuenta. */
class DatosDeLaCuentaTest {

    private val persona =
        PerfilUsuario("Cliente", "Demo", "11.111.111-1", "cliente.demo@notariax.test", Rol.CLIENTE, TipoCuenta.PERSONA)
    private val empresa =
        PerfilUsuario("Empresa Demo SpA", "", "76.123.456-0", "empresa.demo@notariax.test", Rol.CLIENTE, TipoCuenta.EMPRESA)

    @Test
    fun personaNatural_completaRutNombreYApellido() {
        val estado = DatosDeLaCuenta.aplicar(ProcedureUiState(), persona)

        assertEquals(TipoPersona.NATURAL, estado.tipoPersona)
        assertEquals("11.111.111-1", estado.rut)
        assertEquals("Cliente", estado.nombre)
        assertEquals("Demo", estado.apellido)
        assertEquals("Cliente Demo", estado.solicitanteDeLaCuenta)
    }

    @Test
    fun cuentaDeEmpresa_pasaAEmpresaConRutYRazonSocial() {
        val estado = DatosDeLaCuenta.aplicar(ProcedureUiState(), empresa)

        assertEquals(TipoPersona.EMPRESA, estado.tipoPersona)
        assertEquals("76.123.456-0", estado.rut)
        assertEquals("Empresa Demo SpA", estado.razonSocial)
    }

    @Test
    fun siElUsuarioYaEscribioAlgo_noLoPisa() {
        val escrito = ProcedureUiState(rut = "22.222.222-2")

        assertSame(escrito, DatosDeLaCuenta.aplicar(escrito, persona))
    }

    @Test
    fun sinPerfilOSinRutOQueNoEsCliente_noCambiaNada() {
        val vacio = ProcedureUiState()

        assertSame(vacio, DatosDeLaCuenta.aplicar(vacio, null))
        assertSame(vacio, DatosDeLaCuenta.aplicar(vacio, persona.copy(rut = "")))
        assertSame(vacio, DatosDeLaCuenta.aplicar(vacio, persona.copy(rol = Rol.NOTARIO)))
    }

    @Test
    fun alElegirOtroTipoAMano_soloCompletaSiCoincideConLaCuenta() {
        val empresaElegida = ProcedureUiState(tipoPersona = TipoPersona.EMPRESA)

        val estado = DatosDeLaCuenta.aplicar(empresaElegida, persona, cambiarTipo = false)

        assertSame(empresaElegida, estado)
        assertNull(estado.solicitanteDeLaCuenta)
    }
}
