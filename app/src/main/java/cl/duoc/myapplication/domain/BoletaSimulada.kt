package cl.duoc.myapplication.domain

import cl.duoc.myapplication.model.TipoFirma

/** Una línea de la boleta: concepto y monto en pesos (IVA incluido). */
data class LineaBoleta(val concepto: String, val monto: Int)

/**
 * F6-T6: resumen de cobro tipo boleta, **simulado**. No hay integración de pagos: los montos
 * son los precios de referencia del tipo de firma y nunca se cobra nada.
 */
data class BoletaSimulada(
    val lineas: List<LineaBoleta>,
    val neto: Int,
    val iva: Int,
    val total: Int
)

object Checkout {

    const val TASA_IVA = 0.19

    /**
     * Boleta del trámite: una línea por el servicio de firma (precio de referencia del tipo) y,
     * si viene de un formato del catálogo, otra informativa sin costo por armar el documento.
     * El precio ya incluye IVA, así que se desglosa: neto = total / 1,19 (redondeado).
     */
    fun boleta(tipoFirma: TipoFirma, nombreFormato: String? = null): BoletaSimulada {
        val precio = CatalogoFirmas.info[tipoFirma]?.precioReferencia ?: 0
        val lineas = buildList {
            add(LineaBoleta("Firma ${tipoFirma.etiqueta.lowercase()} y revisión notarial", precio))
            if (!nombreFormato.isNullOrBlank()) add(LineaBoleta("Documento desde formato «$nombreFormato»", 0))
        }
        val total = lineas.sumOf { it.monto }
        val neto = Math.round(total / (1 + TASA_IVA)).toInt()
        return BoletaSimulada(lineas = lineas, neto = neto, iva = total - neto, total = total)
    }
}
