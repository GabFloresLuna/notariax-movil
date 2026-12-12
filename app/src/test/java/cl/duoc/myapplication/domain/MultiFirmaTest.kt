package cl.duoc.myapplication.domain

import cl.duoc.myapplication.model.Firmante
import cl.duoc.myapplication.model.ProcedureStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** F6-T4: reglas del trámite con varios firmantes. */
class MultiFirmaTest {

    private val uno = Firmante("Socia Demo Uno", "socia.uno@notariax.test")
    private val dos = Firmante("Socio Demo Dos", "socio.dos@notariax.test")

    @Test
    fun validarNuevo_aceptaNombreYCorreoDePrueba() {
        assertEquals(null to null, MultiFirma.validarNuevo("Ana Demo", "ana@notariax.test", emptyList()))
    }

    @Test
    fun validarNuevo_exigeNombreYCorreoValidos() {
        val (nombre, correo) = MultiFirma.validarNuevo(" ", "no-es-correo", emptyList())
        assertEquals("Campo obligatorio", nombre)
        assertEquals("Correo inválido", correo)
    }

    @Test
    fun validarNuevo_rechazaCorreosQueNoSonDePrueba() {
        val (_, correo) = MultiFirma.validarNuevo("Ana Demo", "ana@gmail.com", emptyList())
        assertTrue(correo!!.contains(".test"))
    }

    @Test
    fun validarNuevo_noRepiteCorreos_sinImportarMayusculasNiEspacios() {
        val (_, correo) = MultiFirma.validarNuevo("Otra Persona", "  SOCIA.UNO@notariax.test ", listOf(uno))
        assertEquals("Ese correo ya está en la lista", correo)
    }

    @Test
    fun validarNuevo_respetaElMaximo() {
        val llenos = (1..MultiFirma.MAXIMO).map { Firmante("Persona Demo", "p$it@notariax.test") }
        val (nombre, _) = MultiFirma.validarNuevo("Una Mas", "mas@notariax.test", llenos)
        assertEquals("Puedes agregar hasta ${MultiFirma.MAXIMO} firmantes", nombre)
    }

    @Test
    fun nuevo_limpiaEspaciosYPasaElCorreoAMinusculas() {
        assertEquals(Firmante("Ana Demo", "ana@notariax.test"), MultiFirma.nuevo("  Ana   Demo ", " Ana@NotariaX.test "))
    }

    @Test
    fun estadoTrasFirmaDelRepresentante_esperaAlRestoOSeEnvia() {
        assertEquals(ProcedureStatus.ENVIADO, MultiFirma.estadoTrasFirmaDelRepresentante(emptyList()))
        assertEquals(ProcedureStatus.PENDIENTE_FIRMA, MultiFirma.estadoTrasFirmaDelRepresentante(listOf(uno)))
        assertEquals(ProcedureStatus.ENVIADO, MultiFirma.estadoTrasFirmaDelRepresentante(listOf(uno.copy(firmadoEn = 5))))
    }

    @Test
    fun firmar_marcaSoloAEseFirmante() {
        val firmados = MultiFirma.firmar(listOf(uno, dos), "SOCIO.DOS@notariax.test", 99).getOrThrow()

        assertNull(firmados[0].firmadoEn)
        assertEquals(99L, firmados[1].firmadoEn)
        assertFalse(MultiFirma.todosFirmaron(firmados))
        assertEquals(listOf(uno), MultiFirma.pendientes(firmados))
    }

    @Test
    fun firmar_fallaSiNoEstaOSiYaFirmo() {
        assertTrue(MultiFirma.firmar(listOf(uno), "nadie@notariax.test", 1).isFailure)
        val error = MultiFirma.firmar(listOf(uno.copy(firmadoEn = 1)), uno.correo, 2).exceptionOrNull()
        assertEquals("Socia Demo Uno ya había firmado", error?.message)
    }

    @Test
    fun progreso_cuentaLosQueFirmaron() {
        assertEquals("1 de 2 firmantes firmaron", MultiFirma.progreso(listOf(uno.copy(firmadoEn = 1), dos)))
        assertEquals("Falta 1 firmante", MultiFirma.progreso(listOf(uno)))
        assertEquals("El firmante ya firmó", MultiFirma.progreso(listOf(uno.copy(firmadoEn = 1))))
    }
}
