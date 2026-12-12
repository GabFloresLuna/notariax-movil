package cl.duoc.myapplication.data.firma

import cl.duoc.myapplication.domain.CertificadoPrueba
import cl.duoc.myapplication.domain.EstadoVinculacion
import cl.duoc.myapplication.domain.FirmaAvanzada
import cl.duoc.myapplication.domain.ProveedorFirmaAvanzada
import cl.duoc.myapplication.domain.ResultadoFirmaAvanzada
import cl.duoc.myapplication.domain.VinculacionEToken
import kotlin.random.Random
import kotlinx.coroutines.delay

/**
 * Firma avanzada simulada (F4-T2): certificados ficticios con PIN de prueba, e-token que se
 * "confirma en el computador" sola tras unos segundos, y compra de FEA sin pagos reales.
 * No guarda PIN ni certificados reales: solo cuenta intentos fallidos en memoria.
 */
class MockProveedorFirma(
    private val ahora: () -> Long = System::currentTimeMillis,
    private val pausa: suspend (Long) -> Unit = { delay(it) },
    private val confirmaTrasMs: Long = CONFIRMA_TRAS_MS,
    private val generarCodigo: () -> String = { "%03d-%03d".format(Random.nextInt(1000), Random.nextInt(1000)) }
) : ProveedorFirmaAvanzada {

    private val certificados = listOf(
        CertificadoPrueba("cert-cliente", "Cliente Demo", "CA Demo NotariaX (ficticia)", "31-12-2027", vigente = true),
        CertificadoPrueba("cert-empresa", "Empresa Demo SpA", "CA Demo NotariaX (ficticia)", "30-06-2027", vigente = true),
        CertificadoPrueba("cert-vencido", "Cliente Demo (certificado antiguo)", "CA Demo NotariaX (ficticia)", "31-12-2024", vigente = false)
    )
    private val intentosFallidos = mutableMapOf<String, Int>()
    private val vinculaciones = mutableMapOf<String, Long>() // código -> momento en que se generó

    override suspend fun certificados(): List<CertificadoPrueba> {
        pausa(PAUSA_CORTA_MS)
        return certificados
    }

    override suspend fun firmarConCertificado(certificadoId: String, pin: String): ResultadoFirmaAvanzada {
        pausa(PAUSA_FIRMA_MS)
        val certificado = certificados.firstOrNull { it.id == certificadoId }
            ?: throw IllegalArgumentException("Certificado de prueba desconocido")
        val fallidos = intentosFallidos[certificadoId] ?: 0
        return when {
            !certificado.vigente -> ResultadoFirmaAvanzada.CertificadoVencido
            fallidos >= FirmaAvanzada.MAX_INTENTOS -> ResultadoFirmaAvanzada.CertificadoBloqueado
            pin != FirmaAvanzada.PIN_PRUEBA -> {
                intentosFallidos[certificadoId] = fallidos + 1
                ResultadoFirmaAvanzada.PinIncorrecto(FirmaAvanzada.MAX_INTENTOS - fallidos - 1)
            }
            else -> {
                intentosFallidos.remove(certificadoId)
                ResultadoFirmaAvanzada.Exito("certificado de ${certificado.titular}")
            }
        }
    }

    override suspend fun iniciarVinculacion(): VinculacionEToken {
        pausa(PAUSA_CORTA_MS)
        val codigo = generarCodigo()
        vinculaciones[codigo] = ahora()
        return VinculacionEToken(codigo, FirmaAvanzada.URL_VINCULACION, FirmaAvanzada.DURACION_VINCULACION_S)
    }

    override suspend fun estadoVinculacion(codigo: String): EstadoVinculacion {
        val creada = vinculaciones[codigo] ?: return EstadoVinculacion.EXPIRADA
        val transcurrido = ahora() - creada
        return when {
            transcurrido >= FirmaAvanzada.DURACION_VINCULACION_S * 1000L -> EstadoVinculacion.EXPIRADA
            transcurrido >= confirmaTrasMs -> EstadoVinculacion.CONFIRMADA
            else -> EstadoVinculacion.PENDIENTE
        }
    }

    override suspend fun comprarFirma(): ResultadoFirmaAvanzada {
        pausa(PAUSA_COMPRA_MS)
        return ResultadoFirmaAvanzada.Exito("firma electrónica avanzada de prueba activada por 1 año")
    }

    companion object {
        const val PAUSA_CORTA_MS = 500L
        const val PAUSA_FIRMA_MS = 1_500L
        const val PAUSA_COMPRA_MS = 2_000L
        const val CONFIRMA_TRAS_MS = 7_000L
    }
}
