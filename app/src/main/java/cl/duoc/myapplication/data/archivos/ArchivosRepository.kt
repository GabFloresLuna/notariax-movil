package cl.duoc.myapplication.data.archivos

import cl.duoc.myapplication.domain.ContenidoDocumento
import cl.duoc.myapplication.model.Documento
import java.io.File

/**
 * Acceso a los archivos que el usuario adjunta. Es una interfaz para poder probar los
 * ViewModels y repositorios sin Android (ver ArchivosAndroid para la implementación real).
 */
interface ArchivosRepository {

    /** Nombre, tipo y peso de un archivo elegido por el usuario. */
    suspend fun describir(uri: String, nombrePorDefecto: String = "Documento"): Documento

    /** Reduce una foto de la cámara (lado mayor 2048 px, JPEG 80 %) para que pese menos. */
    suspend fun comprimirFoto(documento: Documento): Documento

    /** Contenido del archivo, para subirlo al servidor. */
    suspend fun leerBytes(documento: Documento): ByteArray

    /**
     * Copia el archivo dentro de la app (el permiso sobre un content:// elegido por el usuario
     * no dura para siempre). Lo usa la demo, que no tiene servidor donde subirlo.
     */
    suspend fun guardarCopiaLocal(documento: Documento): Documento

    /**
     * Archivo local listo para mostrar en el visor: copia un content://, descarga una URL del
     * servidor o, en la demo (demo://), genera un PDF ficticio de 5 páginas.
     */
    suspend fun abrirLocal(documento: Documento): File

    /**
     * Genera el PDF de un trámite armado desde formato (F3-T4) y lo guarda dentro de la app;
     * devuelve el documento listo para adjuntar al trámite.
     */
    suspend fun generarDocumentoFormato(contenido: ContenidoDocumento): Documento
}
