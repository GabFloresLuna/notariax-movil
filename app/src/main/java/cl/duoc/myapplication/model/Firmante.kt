package cl.duoc.myapplication.model

/**
 * F6-T4: otra persona de la empresa que debe firmar el trámite además del representante legal
 * ("invita a tus trabajadores a firmar"). Es ficticia: no se le envía ningún correo, su firma se
 * simula desde el detalle del trámite.
 *
 * @param correo Identifica al firmante dentro del trámite (no se repite).
 * @param firmadoEn Cuándo firmó, en milisegundos (null = aún no firma).
 */
data class Firmante(
    val nombre: String,
    val correo: String,
    val firmadoEn: Long? = null
) {
    val firmo: Boolean get() = firmadoEn != null
}
