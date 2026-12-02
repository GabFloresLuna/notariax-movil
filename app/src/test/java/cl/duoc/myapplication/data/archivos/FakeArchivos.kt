package cl.duoc.myapplication.data.archivos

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

    override suspend fun leerBytes(documento: Documento): ByteArray = ByteArray(10)

    override suspend fun guardarCopiaLocal(documento: Documento): Documento = documento

    /** Lo que devuelve [abrirLocal]; por defecto un archivo con el nombre del documento. */
    var resultadoAbrir: (Documento) -> File = { File(it.nombre) }

    override suspend fun abrirLocal(documento: Documento): File = resultadoAbrir(documento)
}
