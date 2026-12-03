package cl.duoc.myapplication.domain

import cl.duoc.myapplication.model.ProcedureUiState
import cl.duoc.myapplication.model.TipoPersona
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Lo que va escrito en el PDF que NotariaX arma desde un formato (F3-T4). Es texto plano, sin
 * Android: el dibujo del PDF lo hace GeneradorDocumentoFormato (data/archivos).
 */
data class ContenidoDocumento(
    val titulo: String,
    val codigoFormato: String,
    val categoria: String,
    /** Datos de quien solicita, en orden: "RUT" → "11.111.111-1". */
    val solicitante: List<Pair<String, String>>,
    /** Campos del formato con valor, en el orden del formato: etiqueta → valor. */
    val campos: List<Pair<String, String>>,
    val tipoFirma: String,
    val firmante: String,
    val fechaGeneracion: String,
    /** Nombre con que queda el documento en el trámite (ej. "Poder simple.pdf"). */
    val nombreArchivo: String,
    /** F4-T1: firma manuscrita que se estampa sobre la línea de firma (null = línea en blanco). */
    val firma: FirmaDibujada? = null
) {
    val aviso: String get() = AVISO

    companion object {
        const val AVISO = "Documento ficticio generado por NotariaX Móvil (MVP académico) a partir de un formato " +
            "del catálogo y de los datos ingresados por el solicitante. No tiene validez legal."
    }
}

object DocumentoFormato {

    private val ZONA_CHILE: ZoneId = ZoneId.of("America/Santiago")
    private val FORMATO_FECHA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm")

    /** Contenido del documento con los datos del asistente; null si no se eligió un formato. */
    fun armar(estado: ProcedureUiState, ahora: Instant = Instant.now()): ContenidoDocumento? {
        val formato = estado.formato?.takeIf { estado.origen == OrigenTramite.FORMATO } ?: return null
        val esEmpresa = estado.tipoPersona == TipoPersona.EMPRESA

        val solicitante = if (esEmpresa) {
            listOf(
                "Razón social" to estado.razonSocial,
                "RUT de la empresa" to estado.rut,
                "Dirección" to estado.direccion,
                "Representante legal" to estado.representante
            )
        } else {
            listOf(
                "Nombre" to "${estado.nombre.trim()} ${estado.apellido.trim()}",
                "RUT" to estado.rut
            )
        }.map { (etiqueta, valor) -> etiqueta to valor.trim() }.filter { it.second.isNotEmpty() }

        val campos = formato.campos.mapNotNull { campo ->
            estado.datosFormato[campo.clave]?.trim()?.takeIf { it.isNotEmpty() }?.let { campo.etiqueta to it }
        }

        return ContenidoDocumento(
            titulo = formato.nombre,
            codigoFormato = formato.codigo,
            categoria = formato.categoria,
            solicitante = solicitante,
            campos = campos,
            tipoFirma = estado.tipoFirma.etiqueta,
            firmante = if (esEmpresa) estado.representante.trim() else "${estado.nombre.trim()} ${estado.apellido.trim()}",
            fechaGeneracion = FORMATO_FECHA.format(ahora.atZone(ZONA_CHILE)),
            nombreArchivo = nombreArchivo(formato.nombre)
        )
    }

    /** "Poder simple" → "Poder simple.pdf", sin caracteres que rompan una ruta. */
    fun nombreArchivo(nombreFormato: String): String {
        val limpio = nombreFormato.replace(Regex("[\\\\/:*?\"<>|]"), " ").replace(Regex("\\s+"), " ").trim()
        return (limpio.ifEmpty { "Documento" }) + ".pdf"
    }
}
