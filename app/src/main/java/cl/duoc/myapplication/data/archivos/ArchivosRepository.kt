package cl.duoc.myapplication.data.archivos

import cl.duoc.myapplication.domain.ContenidoDocumento
import cl.duoc.myapplication.domain.FirmaDibujada
import cl.duoc.myapplication.domain.UbicacionFirma
import cl.duoc.myapplication.model.Documento
import cl.duoc.myapplication.model.PaginaParaFirmar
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

    /**
     * F9-T2: última página del PDF del formato (sin firma, en caché) para ubicar la firma encima;
     * la ubicación sugerida es sobre la línea de firma. null si no se pudo generar.
     */
    suspend fun paginaParaFirmarFormato(contenido: ContenidoDocumento, proporcionFirma: Float): PaginaParaFirmar?

    /** F9-T2: última página de un PDF del cliente para ubicar la firma, o null si no es PDF o no se puede leer. */
    suspend fun paginaParaFirmar(documento: Documento): PaginaParaFirmar?

    /**
     * F9-T2: copia del PDF [documento] con la [firma] dibujada en la última página, en [ubicacion].
     * Se llama "<nombre> (firmado).pdf". Lanza un error con mensaje para el usuario si la copia
     * supera el máximo por archivo.
     */
    suspend fun estamparFirma(documento: Documento, firma: FirmaDibujada, ubicacion: UbicacionFirma): Documento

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
