package cl.duoc.myapplication.data.archivos

import cl.duoc.myapplication.domain.ContenidoDocumento
import cl.duoc.myapplication.domain.FirmaDibujada
import cl.duoc.myapplication.domain.FirmaManuscrita
import cl.duoc.myapplication.model.Documento
import java.io.File

/**
 * Archivos falsos para las pruebas: [descripciones] dice qué nombre, tipo y peso tiene cada uri
 * (si no está, se toma como un PDF pequeño con el nombre de la uri).
 */
class FakeArchivos(
    var descripciones: Map<String, Documento> = emptyMap()
) : ArchivosRepository {

    val fotosComprimidas = mutableListOf<String>()

    override suspend fun describir(uri: String, nombrePorDefecto: String): Documento =
        descripciones[uri] ?: Documento(uri = uri, nombre = uri.substringAfterLast('/'), mimeType = "application/pdf", tamanoBytes = 1_000)

    override suspend fun comprimirFoto(documento: Documento): Documento {
        fotosComprimidas += documento.uri
        return documento.copy(uri = documento.uri + "?comprimida", mimeType = "image/jpeg", tamanoBytes = 500_000)
    }

    /** Contenido que devuelve [leerBytes] para cualquier documento. */
    var bytes: ByteArray = ByteArray(10)

    override suspend fun leerBytes(documento: Documento): ByteArray = bytes

    override suspend fun guardarCopiaLocal(documento: Documento): Documento = documento

    /** Lo que devuelve [abrirLocal]; por defecto un archivo con el nombre del documento. */
    var resultadoAbrir: (Documento) -> File = { File(it.nombre) }

    override suspend fun abrirLocal(documento: Documento): File = resultadoAbrir(documento)

    /** Documentos de formato pedidos; si [falloAlGenerar], la generación lanza un error. */
    val generados = mutableListOf<ContenidoDocumento>()
    var falloAlGenerar = false

    override suspend fun generarDocumentoFormato(contenido: ContenidoDocumento): Documento {
        if (falloAlGenerar) throw java.io.IOException("Sin espacio")
        generados += contenido
        return Documento(uri = "file://generados/${contenido.nombreArchivo}", nombre = contenido.nombreArchivo, mimeType = "application/pdf", tamanoBytes = 2_000)
    }

    /** Firmas guardadas como PNG (F4-T1). */
    val firmasGuardadas = mutableListOf<FirmaDibujada>()

    override suspend fun guardarFirma(firma: FirmaDibujada): Documento {
        firmasGuardadas += firma
        return Documento(uri = "file://firmas/firma.png", nombre = FirmaManuscrita.NOMBRE_ARCHIVO, mimeType = "image/png", tamanoBytes = 3_000)
    }

    val vistasPrevias = mutableListOf<ContenidoDocumento>()

    override suspend fun generarVistaPreviaFormato(contenido: ContenidoDocumento): Documento {
        vistasPrevias += contenido
        return Documento(uri = "file://vista/${contenido.nombreArchivo}", nombre = contenido.nombreArchivo, mimeType = "application/pdf")
    }

    /** Lo que devuelve [renderizarUltimaPagina] (por defecto, un PNG ficticio si es PDF). */
    var paginaRenderizada: (Documento) -> File? = { if (it.mimeType == "application/pdf") File("pagina.png") else null }

    override suspend fun renderizarUltimaPagina(documento: Documento): File? = paginaRenderizada(documento)

    /** F6-T5: documentos sellados pedidos (documento, código, nombre) y si la generación falla. */
    val sellados = mutableListOf<Triple<Documento, String, String>>()
    var falloAlSellar = false

    override suspend fun generarDocumentoSellado(documento: Documento, codigo: String, lineasPie: List<String>, nombreArchivo: String): File {
        if (falloAlSellar) throw java.io.IOException("No se pudo leer el documento")
        sellados += Triple(documento, codigo, nombreArchivo)
        return File("descargas/$nombreArchivo")
    }

    /** Copias hechas con [copiarA]: (archivo, uri destino). */
    val copias = mutableListOf<Pair<File, String>>()

    override suspend fun copiarA(origen: File, destinoUri: String) {
        copias += origen to destinoUri
    }

    var temporalesBorrados = 0

    override suspend fun borrarTemporales() {
        temporalesBorrados++
    }
}
