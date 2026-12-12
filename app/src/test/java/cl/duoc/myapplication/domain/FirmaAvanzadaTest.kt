package cl.duoc.myapplication.domain

import cl.duoc.myapplication.data.firma.MockProveedorFirma
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Firma avanzada simulada (F4-T2): reglas del PIN y comportamiento del proveedor de prueba. */
class FirmaAvanzadaTest {

    private var reloj = 0L
    private val proveedor = MockProveedorFirma(ahora = { reloj }, pausa = {}, confirmaTrasMs = 7_000, generarCodigo = { "482-913" })

    @Test
    fun pin_soloDigitosYMaximoCuatro() {
        assertEquals("1234", FirmaAvanzada.limpiarPin("12a3-4567"))
        assertNull(FirmaAvanzada.validarPin("1234"))
        assertEquals("Ingresa el PIN de 4 dígitos", FirmaAvanzada.validarPin("12"))
        assertEquals("Ingresa el PIN de 4 dígitos", FirmaAvanzada.validarPin(""))
    }

    @Test
    fun cuentaRegresiva_enMinutosYSegundos() {
        assertEquals("1:00", FirmaAvanzada.cuentaRegresiva(60))
        assertEquals("0:09", FirmaAvanzada.cuentaRegresiva(9))
        assertEquals("0:00", FirmaAvanzada.cuentaRegresiva(-3))
    }

    @Test
    fun certificados_sonFicticiosYUnoEstaVencido() = runTest {
        val lista = proveedor.certificados()
        assertEquals(3, lista.size)
        assertTrue(lista.all { "ficticia" in it.emisor })
        assertEquals(1, lista.count { !it.vigente })
    }

    @Test
    fun pinDePrueba_firmaConExito() = runTest {
        val resultado = proveedor.firmarConCertificado("cert-cliente", FirmaAvanzada.PIN_PRUEBA)
        assertEquals(ResultadoFirmaAvanzada.Exito("certificado de Cliente Demo"), resultado)
    }

    @Test
    fun pinIncorrecto_descuentaIntentos_yAlTerceroBloquea() = runTest {
        assertEquals(ResultadoFirmaAvanzada.PinIncorrecto(2), proveedor.firmarConCertificado("cert-cliente", "0000"))
        assertEquals(ResultadoFirmaAvanzada.PinIncorrecto(1), proveedor.firmarConCertificado("cert-cliente", "0000"))
        assertEquals(ResultadoFirmaAvanzada.PinIncorrecto(0), proveedor.firmarConCertificado("cert-cliente", "0000"))
        // Bloqueado: ni el PIN correcto sirve; los demás certificados siguen funcionando
        assertEquals(ResultadoFirmaAvanzada.CertificadoBloqueado, proveedor.firmarConCertificado("cert-cliente", "1234"))
        assertTrue(proveedor.firmarConCertificado("cert-empresa", "1234") is ResultadoFirmaAvanzada.Exito)
    }

    @Test
    fun unAcierto_reiniciaLosIntentos() = runTest {
        proveedor.firmarConCertificado("cert-cliente", "0000")
        proveedor.firmarConCertificado("cert-cliente", "0000")
        proveedor.firmarConCertificado("cert-cliente", "1234")
        assertEquals(ResultadoFirmaAvanzada.PinIncorrecto(2), proveedor.firmarConCertificado("cert-cliente", "0000"))
    }

    @Test
    fun certificadoVencido_noFirma() = runTest {
        assertEquals(ResultadoFirmaAvanzada.CertificadoVencido, proveedor.firmarConCertificado("cert-vencido", "1234"))
    }

    @Test
    fun vinculacion_pendiente_confirmada_yExpirada() = runTest {
        val vinculacion = proveedor.iniciarVinculacion()
        assertEquals(VinculacionEToken("482-913", "notariax.cl/vincular", 60), vinculacion)

        reloj = 3_000
        assertEquals(EstadoVinculacion.PENDIENTE, proveedor.estadoVinculacion("482-913"))
        reloj = 7_000
        assertEquals(EstadoVinculacion.CONFIRMADA, proveedor.estadoVinculacion("482-913"))
        reloj = 60_000
        assertEquals(EstadoVinculacion.EXPIRADA, proveedor.estadoVinculacion("482-913"))
        assertEquals(EstadoVinculacion.EXPIRADA, proveedor.estadoVinculacion("000-000"))
    }

    @Test
    fun compra_activaLaFirmaDePrueba() = runTest {
        assertTrue(proveedor.comprarFirma() is ResultadoFirmaAvanzada.Exito)
    }

    @Test
    fun cadaResultado_tieneSuMensaje() {
        assertEquals("PIN incorrecto. Te quedan 2 intentos", ResultadoFirmaAvanzada.PinIncorrecto(2).mensaje)
        assertEquals("PIN incorrecto. Te queda 1 intento antes de que el certificado se bloquee", ResultadoFirmaAvanzada.PinIncorrecto(1).mensaje)
        assertTrue("bloqueado" in ResultadoFirmaAvanzada.PinIncorrecto(0).mensaje)
        assertTrue("expiró" in ResultadoFirmaAvanzada.TiempoAgotado.mensaje)
        assertTrue("vencido" in ResultadoFirmaAvanzada.CertificadoVencido.mensaje)
        assertTrue(ResultadoFirmaAvanzada.Exito("x").mensaje.startsWith("Verificación exitosa (simulada)"))
    }
}
