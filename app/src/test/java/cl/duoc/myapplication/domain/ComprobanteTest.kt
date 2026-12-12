package cl.duoc.myapplication.domain

import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.model.TipoFirma
import cl.duoc.myapplication.model.TipoPersona
import com.google.zxing.BinaryBitmap
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Comprobante de firma (F4-T4): QR legible y texto a compartir sin datos personales. */
class ComprobanteTest {

    private val tramite = Procedure(
        id = "16", rut = "11.111.111-1", nombreCompleto = "Cliente Demo", tipoPersona = TipoPersona.NATURAL,
        tipoFirma = TipoFirma.NOTARIADA, estado = ProcedureStatus.ENVIADO, creadoEn = 0L,
        codigoVerificacion = "NX-4K7Q2M"
    )

    /** Dibuja la matriz como imagen (4 px por módulo, con margen blanco) y la lee con ZXing. */
    private fun leer(matriz: MatrizQr): String {
        val escala = 4
        val margen = 4 * escala
        val lado = matriz.lado * escala + 2 * margen
        val pixeles = IntArray(lado * lado) { i ->
            val x = (i % lado - margen) / escala
            val y = (i / lado - margen) / escala
            val dentro = i % lado >= margen && i / lado >= margen && x < matriz.lado && y < matriz.lado
            if (dentro && matriz.oscuro(x, y)) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
        }
        val imagen = BinaryBitmap(HybridBinarizer(RGBLuminanceSource(lado, lado, pixeles)))
        return QRCodeReader().decode(imagen).text
    }

    @Test
    fun elQr_seLeeYDevuelveElCodigo() {
        val matriz = Comprobante.qr("NX-4K7Q2M")
        assertEquals(21, matriz.lado) // versión 1: 21 x 21 módulos, sin margen
        assertEquals("NX-4K7Q2M", leer(matriz))
    }

    @Test
    fun elQr_tieneLosPatronesDeEsquina() {
        val matriz = Comprobante.qr("NX-4K7Q2M")
        val ultimo = matriz.lado - 1
        // Las tres esquinas de búsqueda empiezan con un módulo oscuro; la cuarta no tiene patrón
        assertTrue(matriz.oscuro(0, 0))
        assertTrue(matriz.oscuro(ultimo, 0))
        assertTrue(matriz.oscuro(0, ultimo))
        assertFalse(matriz.oscuro(7, 7)) // separador blanco del patrón superior izquierdo
    }

    @Test
    fun textoCompartir_llevaCodigoYEstado_peroNoDatosPersonales() {
        val texto = Comprobante.textoCompartir(tramite)!!
        assertTrue("NX-4K7Q2M" in texto)
        assertTrue("Firma notariada" in texto)
        assertTrue("estado: enviado" in texto)
        assertTrue("datos ficticios" in texto)
        assertFalse("Cliente Demo" in texto)
        assertFalse("11.111.111-1" in texto)
    }

    @Test
    fun sinCodigo_noHayNadaQueCompartir() {
        assertNull(Comprobante.textoCompartir(tramite.copy(codigoVerificacion = null)))
        assertNull(Comprobante.textoCompartir(tramite.copy(codigoVerificacion = " ")))
    }

    @Test
    fun unCodigoConFormatoInvalido_noSeMuestra() {
        // Ej: código hexadecimal con 0 y 1, que el verificador no aceptaría
        assertNull(Comprobante.codigoDe(tramite.copy(codigoVerificacion = "NX-2101BE")))
        assertNull(Comprobante.textoCompartir(tramite.copy(codigoVerificacion = "NX-2101BE")))
        assertEquals("NX-4K7Q2M", Comprobante.codigoDe(tramite))
    }
}
