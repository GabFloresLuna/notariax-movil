package cl.duoc.myapplication.data.archivos

import cl.duoc.myapplication.domain.ContenidoDocumento
import cl.duoc.myapplication.domain.FirmaDibujada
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

    /** F4-T1: guarda la firma manuscrita como PNG dentro de la app, lista para adjuntar al trámite ficticio. */
    suspend fun guardarFirma(firma: FirmaDibujada): Documento

    /** F4-T1: el PDF del formato con la firma estampada, solo para la vista previa (en caché, no se adjunta). */
    suspend fun generarVistaPreviaFormato(contenido: ContenidoDocumento): Documento

    /** F4-T1: imagen (PNG) de la última página de un PDF, o null si no es un PDF o no se puede leer. */
    suspend fun renderizarUltimaPagina(documento: Documento): File?

    /**
     * F6-T5: PDF del [documento] con el QR de [codigo] y las [lineasPie] estampados en el pie de
     * cada página. Queda en la caché de la app (carpeta de descargas), listo para compartir.
     */
    suspend fun generarDocumentoSellado(documento: Documento, codigo: String, lineasPie: List<String>, nombreArchivo: String): File

    /** F6-T5: copia [origen] al lugar que eligió el usuario (uri del selector "Guardar como"). */
    suspend fun copiarA(origen: File, destinoUri: String)

    /** F7-T1: al cerrar sesión, borra las copias temporales (visor, descargas y vistas previas). */
    suspend fun borrarTemporales()
}
