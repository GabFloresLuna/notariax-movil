package cl.duoc.myapplication.domain

import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.model.ProcedureStatus.APROBADO
import cl.duoc.myapplication.model.ProcedureStatus.BORRADOR
import cl.duoc.myapplication.model.ProcedureStatus.CANCELADO
import cl.duoc.myapplication.model.ProcedureStatus.ENVIADO
import cl.duoc.myapplication.model.ProcedureStatus.EN_REVISION
import cl.duoc.myapplication.model.ProcedureStatus.FINALIZADO
import cl.duoc.myapplication.model.ProcedureStatus.OBSERVADO
import cl.duoc.myapplication.model.ProcedureStatus.PENDIENTE_FIRMA
import cl.duoc.myapplication.model.ProcedureStatus.RECHAZADO
import cl.duoc.myapplication.model.Rol
import cl.duoc.myapplication.model.TipoFirma
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProcedureStateMachineTest {

    private val maquina = ProcedureStateMachine

    // --- Transiciones válidas (una por cada flecha del diagrama 4.1) ---

    @Test fun cliente_completaBorrador() = assertTrue(maquina.puedeTransicionar(BORRADOR, PENDIENTE_FIRMA, Rol.CLIENTE))

    @Test fun cliente_firmaYEnvia() = assertTrue(maquina.puedeTransicionar(PENDIENTE_FIRMA, ENVIADO, Rol.CLIENTE))

    @Test fun notario_tomaElTramite() = assertTrue(maquina.puedeTransicionar(ENVIADO, EN_REVISION, Rol.NOTARIO))

    @Test fun notario_aprueba() = assertTrue(maquina.puedeTransicionar(EN_REVISION, APROBADO, Rol.NOTARIO))

    @Test fun sistema_finalizaAlGenerarCodigo() = assertTrue(maquina.puedeTransicionar(APROBADO, FINALIZADO, Rol.SISTEMA))

    @Test fun notario_observa() = assertTrue(maquina.puedeTransicionar(EN_REVISION, OBSERVADO, Rol.NOTARIO))

    @Test fun cliente_reenviaCorregido() = assertTrue(maquina.puedeTransicionar(OBSERVADO, ENVIADO, Rol.CLIENTE))

    @Test fun notario_rechaza() = assertTrue(maquina.puedeTransicionar(EN_REVISION, RECHAZADO, Rol.NOTARIO))

    @Test
    fun cliente_puedeCancelarAntesDeLaRevision() {
        listOf(BORRADOR, PENDIENTE_FIRMA, ENVIADO).forEach {
            assertTrue("Debería poder cancelar desde $it", maquina.puedeTransicionar(it, CANCELADO, Rol.CLIENTE))
        }
    }

    // --- Transiciones inválidas por rol ---

    @Test fun cliente_noPuedeAprobarSuPropioTramite() = assertFalse(maquina.puedeTransicionar(EN_REVISION, APROBADO, Rol.CLIENTE))

    @Test fun cliente_noPuedeTomarElTramite() = assertFalse(maquina.puedeTransicionar(ENVIADO, EN_REVISION, Rol.CLIENTE))

    @Test fun cliente_noPuedeObservar() = assertFalse(maquina.puedeTransicionar(EN_REVISION, OBSERVADO, Rol.CLIENTE))

    @Test fun cliente_noPuedeRechazar() = assertFalse(maquina.puedeTransicionar(EN_REVISION, RECHAZADO, Rol.CLIENTE))

    @Test fun notario_noPuedeFirmarPorElCliente() = assertFalse(maquina.puedeTransicionar(PENDIENTE_FIRMA, ENVIADO, Rol.NOTARIO))

    @Test fun notario_noPuedeCancelar() = assertFalse(maquina.puedeTransicionar(ENVIADO, CANCELADO, Rol.NOTARIO))

    @Test fun notario_noPuedeReenviarPorElCliente() = assertFalse(maquina.puedeTransicionar(OBSERVADO, ENVIADO, Rol.NOTARIO))

    @Test fun notario_noFinalizaAMano() = assertFalse(maquina.puedeTransicionar(APROBADO, FINALIZADO, Rol.NOTARIO))

    @Test fun admin_noCambiaEstados() = assertTrue(ProcedureStatus.entries.all { maquina.siguientes(it, Rol.ADMIN).isEmpty() })

    // --- Transiciones inválidas para cualquiera ---

    @Test fun clienteNoPuedeCancelarEnRevision() = assertFalse(maquina.puedeTransicionar(EN_REVISION, CANCELADO, Rol.CLIENTE))

    @Test fun noSeSaltaLaRevision() = assertFalse(maquina.puedeTransicionar(ENVIADO, APROBADO, Rol.NOTARIO))

    @Test fun borradorNoSeEnviaSinFirmar() = assertFalse(maquina.puedeTransicionar(BORRADOR, ENVIADO, Rol.CLIENTE))

    @Test
    fun estadosFinales_noTienenSalida() {
        listOf(FINALIZADO, RECHAZADO, CANCELADO).forEach { final ->
            Rol.entries.forEach { rol ->
                assertTrue("$final no debería tener salida para $rol", maquina.siguientes(final, rol).isEmpty())
            }
        }
    }

    @Test
    fun noHayTransicionesAlMismoEstado() {
        ProcedureStatus.entries.forEach { estado ->
            Rol.entries.forEach { rol -> assertFalse(maquina.puedeTransicionar(estado, estado, rol)) }
        }
    }

    // --- Mensajes de error ---

    @Test
    fun transicionar_sinPermiso_esUn403() {
        val error = maquina.transicionar(EN_REVISION, APROBADO, Rol.CLIENTE).exceptionOrNull() as TransicionInvalidaException
        assertTrue(error.sinPermiso)
        assertEquals("No tienes permiso para hacer este cambio", error.message)
    }

    @Test
    fun transicionar_imposible_explicaElMotivo() {
        val error = maquina.transicionar(RECHAZADO, APROBADO, Rol.NOTARIO).exceptionOrNull() as TransicionInvalidaException
        assertFalse(error.sinPermiso)
        assertEquals("Un trámite rechazado no puede pasar a aprobado", error.message)
    }

    @Test
    fun transicionar_valida_devuelveElNuevoEstado() {
        assertEquals(OBSERVADO, maquina.transicionar(EN_REVISION, OBSERVADO, Rol.NOTARIO).getOrNull())
    }

    @Test
    fun siguientes_delNotarioEnRevision() {
        assertEquals(setOf(APROBADO, OBSERVADO, RECHAZADO), maquina.siguientes(EN_REVISION, Rol.NOTARIO).toSet())
    }

    // --- Mapeo de datos legados y tipos de firma ---

    @Test
    fun estadoLegadoPendiente_pasaAEnviado() {
        assertEquals(ENVIADO, ProcedureStatus.desdeServidor("PENDIENTE"))
        assertEquals(ENVIADO, ProcedureStatus.desdeServidor("pendiente"))
    }

    @Test
    fun estadoDelServidor_seLeeTalCual() {
        ProcedureStatus.entries.forEach { assertEquals(it, ProcedureStatus.desdeServidor(it.name)) }
    }

    @Test
    fun estadoDesconocidoONulo_quedaEnviado() {
        assertEquals(ENVIADO, ProcedureStatus.desdeServidor("CUALQUIER_COSA"))
        assertEquals(ENVIADO, ProcedureStatus.desdeServidor(null))
    }

    @Test
    fun esFinal_soloParaElHistorial() {
        assertEquals(setOf(APROBADO, FINALIZADO, RECHAZADO, CANCELADO), ProcedureStatus.entries.filter { it.esFinal }.toSet())
    }

    @Test
    fun tipoFirma_desdeEtiquetaONombre() {
        assertEquals(TipoFirma.AVANZADA, TipoFirma.desdeTexto("Avanzada"))
        assertEquals(TipoFirma.NOTARIADA, TipoFirma.desdeTexto("NOTARIADA"))
        assertEquals(TipoFirma.SIMPLE, TipoFirma.desdeTexto(null))
    }
}
