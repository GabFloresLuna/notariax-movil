package cl.duoc.myapplication.model

import cl.duoc.myapplication.domain.CertificadoPrueba
import cl.duoc.myapplication.domain.ResultadoFirmaAvanzada
import cl.duoc.myapplication.domain.VinculacionEToken

/** Etapas de la vinculación del e-token con el computador. */
enum class EstadoEToken { SIN_CODIGO, GENERANDO, ESPERANDO, CONFIRMADO, EXPIRADO }

/**
 * Estado de la pantalla de firma avanzada (F4-T2). Todo es simulado.
 *
 * @param mecanismo Certificado digital, e-token o adquirir firma ([MecanismoFirma]).
 * @param resultado Último resultado del mecanismo elegido; solo [ResultadoFirmaAvanzada.Exito] permite firmar.
 */
data class AdvancedSignatureUiState(
    val mecanismo: String = MecanismoFirma.CERTIFICADO,
    val certificados: List<CertificadoPrueba> = emptyList(),
    val cargandoCertificados: Boolean = true,
    val certificadoId: String? = null,
    val pin: String = "",
    val errorPin: String? = null,
    val vinculacion: VinculacionEToken? = null,
    val estadoEToken: EstadoEToken = EstadoEToken.SIN_CODIGO,
    val segundosRestantes: Int = 0,
    val isVerificando: Boolean = false,
    val resultado: ResultadoFirmaAvanzada? = null,
    val errorMessage: String? = null
) {
    val verificacionExitosa: Boolean get() = resultado is ResultadoFirmaAvanzada.Exito

    /** Mensaje de un intento fallido (PIN incorrecto, vencido, bloqueado, tiempo agotado). */
    val mensajeFallo: String? get() = resultado?.takeIf { it !is ResultadoFirmaAvanzada.Exito }?.mensaje
}
