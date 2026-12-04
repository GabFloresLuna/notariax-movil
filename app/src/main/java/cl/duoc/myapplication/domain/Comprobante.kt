package cl.duoc.myapplication.domain

import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.etiqueta
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

/** Matriz de un código QR: `lado` x `lado` módulos, sin la zona blanca de alrededor. */
class MatrizQr(val lado: Int, private val oscuros: BooleanArray) {
    fun oscuro(x: Int, y: Int): Boolean = oscuros[y * lado + x]
}

/** Comprobante de firma (F4-T4): QR del código de verificación y texto para compartir. */
object Comprobante {

    /** Genera el QR (corrección media) con ZXing core; no usa cámara ni red. */
    fun qr(texto: String): MatrizQr {
        val hints = mapOf(
            EncodeHintType.MARGIN to 0,
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        // Con tamaño 0, ZXing devuelve un módulo por celda
        val bits = QRCodeWriter().encode(texto, BarcodeFormat.QR_CODE, 0, 0, hints)
        val lado = bits.width
        return MatrizQr(lado, BooleanArray(lado * lado) { i -> bits.get(i % lado, i / lado) })
    }

    /**
     * Código que se muestra en el comprobante: solo si tiene la forma válida (NX- y 6 caracteres
     * del alfabeto sin 0, O, 1, I ni L). Otro valor no lo aceptaría el verificador, así que se omite.
     */
    fun codigoDe(tramite: Procedure): String? =
        tramite.codigoVerificacion?.trim()?.takeIf { CodigoVerificacion.esValido(it) }

    /**
     * Texto que el cliente comparte: solo el código y el estado, sin nombre, RUT ni documentos
     * (los mismos datos que muestra el verificador público).
     */
    fun textoCompartir(tramite: Procedure): String? {
        val codigo = codigoDe(tramite) ?: return null
        return "Trámite NotariaX (demostración académica, datos ficticios)\n" +
            "Código de verificación: $codigo\n" +
            "Firma ${tramite.tipoFirma.etiqueta.lowercase()} · estado: ${tramite.estado.etiqueta().lowercase()}\n" +
            "Verifícalo en la app NotariaX, opción \"Verificar\"."
    }
}
