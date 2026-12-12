package cl.duoc.myapplication.model

/**
 * Datos de un trámite que se están completando en el asistente (F3-T5): con ellos se guarda el
 * borrador en el servidor y se envía al firmar. Para empresas, [nombreCompleto] es la razón social.
 */
data class DatosTramite(
    val rut: String,
    val nombreCompleto: String,
    val tipoPersona: String,
    val tipoFirma: TipoFirma,
    val direccion: String = "",
    val representante: String = "",
    val formatoId: String? = null,
    val datosFormato: Map<String, String> = emptyMap(),
    // F6-T4: firmantes adicionales (solo empresas)
    val firmantes: List<Firmante> = emptyList()
)
