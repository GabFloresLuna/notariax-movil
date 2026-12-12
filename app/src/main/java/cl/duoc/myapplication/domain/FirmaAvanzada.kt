package cl.duoc.myapplication.domain

/** Certificado digital de prueba (ficticio) que el usuario puede elegir para firmar. */
data class CertificadoPrueba(
    val id: String,
    val titular: String,
    val emisor: String,
    val venceEl: String,
    val vigente: Boolean
)

/**
 * Código para vincular el e-token: en la realidad el e-token se conecta a un computador,
 * así que el teléfono muestra un código que se confirma en [url] desde el PC.
 */
data class VinculacionEToken(
    val codigo: String,
    val url: String,
    val duracionSegundos: Int
)

enum class EstadoVinculacion { PENDIENTE, CONFIRMADA, EXPIRADA }

/** Resultado de un intento de firma avanzada (simulada), cada uno con su mensaje para el usuario. */
sealed interface ResultadoFirmaAvanzada {
    val mensaje: String

    data class Exito(val detalle: String) : ResultadoFirmaAvanzada {
        override val mensaje: String get() = "Verificación exitosa (simulada): $detalle"
    }

    data class PinIncorrecto(val intentosRestantes: Int) : ResultadoFirmaAvanzada {
        override val mensaje: String
            get() = when (intentosRestantes) {
                0 -> "PIN incorrecto. El certificado quedó bloqueado por seguridad: elige otro o usa el e-token"
                1 -> "PIN incorrecto. Te queda 1 intento antes de que el certificado se bloquee"
                else -> "PIN incorrecto. Te quedan $intentosRestantes intentos"
            }
    }

    data object CertificadoBloqueado : ResultadoFirmaAvanzada {
        override val mensaje = "Este certificado está bloqueado por intentos fallidos: elige otro o usa el e-token"
    }

    data object CertificadoVencido : ResultadoFirmaAvanzada {
        override val mensaje = "Este certificado está vencido: elige uno vigente"
    }

    data object TiempoAgotado : ResultadoFirmaAvanzada {
        override val mensaje = "El código expiró antes de que lo confirmaras en el computador. Genera uno nuevo e inténtalo otra vez"
    }
}

/**
 * Proveedor de firma electrónica avanzada. En el MVP lo implementa `MockProveedorFirma`;
 * una integración real por API (requisito 3.4 del caso) solo debe implementar esta interfaz.
 */
interface ProveedorFirmaAvanzada {
    suspend fun certificados(): List<CertificadoPrueba>
    suspend fun firmarConCertificado(certificadoId: String, pin: String): ResultadoFirmaAvanzada
    suspend fun iniciarVinculacion(): VinculacionEToken

    /** Se consulta cada segundo, como se haría con un servidor real, hasta que cambie de PENDIENTE. */
    suspend fun estadoVinculacion(codigo: String): EstadoVinculacion
    suspend fun comprarFirma(): ResultadoFirmaAvanzada
}

/** Reglas y textos de la firma avanzada simulada. */
object FirmaAvanzada {
    /** PIN de todos los certificados de prueba (documentado en la pantalla y en el README). */
    const val PIN_PRUEBA = "1234"
    const val LARGO_PIN = 4
    const val MAX_INTENTOS = 3
    const val URL_VINCULACION = "notariax.cl/vincular"
    const val DURACION_VINCULACION_S = 60

    /** Precio referencial ficticio de una FEA por un año: no se cobra nada. */
    const val PRECIO_FEA = 14_990

    fun limpiarPin(texto: String): String = texto.filter { it.isDigit() }.take(LARGO_PIN)

    fun validarPin(pin: String): String? =
        if (pin.length != LARGO_PIN || !pin.all { it.isDigit() }) "Ingresa el PIN de $LARGO_PIN dígitos" else null

    /** 75 -> "1:15" */
    fun cuentaRegresiva(segundos: Int): String {
        val s = segundos.coerceAtLeast(0)
        return "%d:%02d".format(s / 60, s % 60)
    }
}
