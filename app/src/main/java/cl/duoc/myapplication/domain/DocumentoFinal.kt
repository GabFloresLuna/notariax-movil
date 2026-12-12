package cl.duoc.myapplication.domain

import cl.duoc.myapplication.model.Documento
import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.ProcedureStatus
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * F6-T5: documento finalizado para descargar o compartir. Es el documento principal del trámite
 * con el código NX y su QR estampados en el pie de cada página. Reglas puras, sin Android.
 */
object DocumentoFinal {

    private val zonaChile: ZoneId = ZoneId.of("America/Santiago")
    private val formatoFecha = DateTimeFormatter.ofPattern("dd-MM-yyyy")

    /** Solo un trámite FINALIZADO, con código válido y algún documento, se puede descargar. */
    fun disponible(tramite: Procedure): Boolean =
        tramite.estado == ProcedureStatus.FINALIZADO && Comprobante.codigoDe(tramite) != null && principal(tramite) != null

    /**
     * Documento que se sella: el primer PDF (con formato, el que armó NotariaX) o, si no hay, la
     * primera imagen. La imagen de la firma manuscrita no cuenta: ya va dentro del documento.
     */
    fun principal(tramite: Procedure): Documento? {
        val candidatos = tramite.documentos.filterNot { it.nombre == FirmaManuscrita.NOMBRE_ARCHIVO }
        return candidatos.firstOrNull { esPdf(it) } ?: candidatos.firstOrNull { esImagen(it) }
    }

    fun esPdf(documento: Documento): Boolean =
        documento.mimeType == "application/pdf" || documento.nombre.endsWith(".pdf", ignoreCase = true)

    fun esImagen(documento: Documento): Boolean =
        documento.mimeType?.startsWith("image/") == true ||
            listOf(".jpg", ".jpeg", ".png").any { documento.nombre.endsWith(it, ignoreCase = true) }

    /** "NX-4K7Q2M_Poder simple.pdf": el código delante, sin caracteres que fallen en un nombre de archivo. */
    fun nombreArchivo(codigo: String, original: String): String {
        val base = original.substringBeforeLast('.').replace(Regex("[\\\\/:*?\"<>|]"), "_").trim().ifEmpty { "documento" }
        return "${codigo}_$base.pdf"
    }

    /** Líneas del pie, de arriba a abajo (el QR va a la izquierda). */
    fun lineasPie(tramite: Procedure, codigo: String): List<String> {
        val fecha = tramite.actualizadoEn?.let { formatoFecha.format(Instant.ofEpochMilli(it).atZone(zonaChile)) }
        return listOf(
            "Documento finalizado · Código de verificación $codigo",
            "Firma ${tramite.tipoFirma.etiqueta.lowercase()}" + (fecha?.let { " · Finalizado el $it" } ?: ""),
            "Verifícalo en la app NotariaX, opción \"Verificar\", o escaneando el QR.",
            "Simulación — MVP académico. Documento con datos ficticios, sin validez legal."
        )
    }

    /** Texto que acompaña al archivo al compartirlo. */
    fun textoCompartir(codigo: String): String =
        "Documento NotariaX finalizado (demostración académica, datos ficticios). " +
            "Código de verificación: $codigo. Verifícalo en la app NotariaX, opción \"Verificar\"."
}
