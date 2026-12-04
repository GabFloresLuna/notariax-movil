package cl.duoc.myapplication.domain

import cl.duoc.myapplication.model.TipoFirma
import org.junit.Assert.assertEquals
import org.junit.Test

/** F6-T6: boleta simulada con precio de referencia y desglose de IVA. */
class CheckoutTest {

    @Test
    fun boleta_usaElPrecioDeReferenciaDelTipoDeFirma() {
        TipoFirma.entries.forEach { tipo ->
            assertEquals(CatalogoFirmas.info.getValue(tipo).precioReferencia, Checkout.boleta(tipo).total)
        }
    }

    @Test
    fun boleta_desglosaElIvaIncluido() {
        val boleta = Checkout.boleta(TipoFirma.SIMPLE) // $2.990

        assertEquals(2_513, boleta.neto)
        assertEquals(477, boleta.iva)
        assertEquals(boleta.total, boleta.neto + boleta.iva)
    }

    @Test
    fun conFormato_agregaUnaLineaIncluidaSinCosto() {
        val boleta = Checkout.boleta(TipoFirma.NOTARIADA, "Poder simple")

        assertEquals(2, boleta.lineas.size)
        assertEquals(0, boleta.lineas[1].monto)
        assertEquals(6_990, boleta.total)
    }
}
