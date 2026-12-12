package cl.duoc.myapplication.data.archivos

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import cl.duoc.myapplication.domain.ContenidoDocumento
import cl.duoc.myapplication.domain.FirmaDibujada
import cl.duoc.myapplication.domain.FirmaManuscrita
import cl.duoc.myapplication.domain.UbicacionFirma
import cl.duoc.myapplication.domain.ValidadorArchivos
import cl.duoc.myapplication.model.Documento
import cl.duoc.myapplication.model.PaginaParaFirmar
import cl.duoc.myapplication.ui.theme.ColoresDocumento
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Implementación real con ContentResolver; todo el trabajo con archivos corre fuera del hilo principal.
 *
 * @param descargarDelServidor Bytes de un archivo guardado en Xano (opción A, "xano-archivo://id").
 *   La demo no lo usa.
 */
class ArchivosAndroid(
    context: Context,
    private val descargarDelServidor: (suspend (Int) -> ByteArray)? = null
) : ArchivosRepository {

    private val appContext = context.applicationContext
    private val resolver = appContext.contentResolver

    override suspend fun describir(uri: String, nombrePorDefecto: String): Documento = withContext(Dispatchers.IO) {
        val parseada = Uri.parse(uri)
        var nombre = nombrePorDefecto
        var tamano: Long? = null
        if (parseada.scheme == "file") {
            val archivo = File(parseada.path.orEmpty())
            nombre = archivo.name
            tamano = archivo.length()
        } else {
            resolver.query(parseada, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val colNombre = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val colTamano = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (colNombre >= 0) cursor.getString(colNombre)?.let { nombre = it }
                        if (colTamano >= 0 && !cursor.isNull(colTamano)) tamano = cursor.getLong(colTamano)
                    }
                }
        }
        Documento(
            uri = uri,
            nombre = nombre,
            mimeType = ValidadorArchivos.tipoDe(nombre, resolver.getType(parseada)),
            tamanoBytes = tamano
        )
    }

    override suspend fun comprimirFoto(documento: Documento): Documento = withContext(Dispatchers.IO) {
        val uri = Uri.parse(documento.uri)
        val limites = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, limites) }
        if (limites.outWidth <= 0 || limites.outHeight <= 0) return@withContext documento

        val opciones = BitmapFactory.Options().apply {
            inSampleSize = ValidadorArchivos.factorDeReduccion(limites.outWidth, limites.outHeight)
        }
        val original = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opciones) }
            ?: return@withContext documento
        val escala = ValidadorArchivos.LADO_MAXIMO_FOTO.toFloat() / maxOf(original.width, original.height)
        val reducida = if (escala < 1f) {
            Bitmap.createScaledBitmap(original, (original.width * escala).toInt(), (original.height * escala).toInt(), true)
        } else {
            original
        }

        val carpeta = File(appContext.cacheDir, "fotos_comprimidas").apply { mkdirs() }
        val destino = File(carpeta, documento.nombre.substringBeforeLast('.') + ".jpg")
        destino.outputStream().use { reducida.compress(Bitmap.CompressFormat.JPEG, CALIDAD_JPEG, it) }
        if (reducida !== original) reducida.recycle()
        original.recycle()

        documento.copy(uri = Uri.fromFile(destino).toString(), nombre = destino.name, mimeType = "image/jpeg", tamanoBytes = destino.length())
    }

    override suspend fun leerBytes(documento: Documento): ByteArray = withContext(Dispatchers.IO) {
        if (ArchivoServidor.esDelServidor(documento.uri)) return@withContext abrirLocal(documento).readBytes()
        resolver.openInputStream(Uri.parse(documento.uri))?.use { it.readBytes() }
            ?: throw IOException("No se pudo leer \"${documento.nombre}\"")
    }

    override suspend fun guardarCopiaLocal(documento: Documento): Documento = withContext(Dispatchers.IO) {
        val uri = Uri.parse(documento.uri)
        if (uri.scheme != "content") return@withContext documento // ya es local o es ficticio
        val carpeta = File(appContext.filesDir, "documentos").apply { mkdirs() }
        val destino = File(carpeta, "${System.currentTimeMillis()}_${documento.nombre}")
        resolver.openInputStream(uri)?.use { entrada -> destino.outputStream().use { entrada.copyTo(it) } }
            ?: return@withContext documento
        documento.copy(uri = Uri.fromFile(destino).toString(), tamanoBytes = destino.length())
    }

    override suspend fun abrirLocal(documento: Documento): File = withContext(Dispatchers.IO) {
        val uri = Uri.parse(documento.uri)
        val carpeta = File(appContext.cacheDir, "visor").apply { mkdirs() }
        // Nombre estable por documento: si se abre de nuevo, se reutiliza
        val destino = File(carpeta, "${documento.uri.hashCode().toUInt()}_${documento.nombre.replace('/', '_')}")
        when (uri.scheme) {
            "file" -> File(uri.path.orEmpty())
            "demo" -> {
                // Siempre PDF, aunque el nombre ficticio diga .jpg
                val pdf = File(carpeta, destino.nameWithoutExtension + ".pdf")
                pdf.takeIf { it.exists() } ?: GeneradorDocumentoDemo.generar(documento.nombre, pdf)
            }
            "http", "https" -> {
                if (!destino.exists()) descargar(documento.uri, destino)
                destino
            }
            ArchivoServidor.ESQUEMA -> {
                // Se descarga una vez y queda en caché: el id del servidor no cambia de contenido
                if (!destino.exists()) {
                    val id = ArchivoServidor.idDe(documento.uri) ?: throw IOException("Documento inválido")
                    val descargar = descargarDelServidor ?: throw IOException("Este documento está en el servidor")
                    val temporal = File(carpeta, destino.name + ".parcial")
                    temporal.writeBytes(descargar(id))
                    temporal.renameTo(destino)
                }
                destino
            }
            else -> {
                resolver.openInputStream(uri)?.use { entrada -> destino.outputStream().use { entrada.copyTo(it) } }
                    ?: throw IOException("No se pudo abrir \"${documento.nombre}\"")
                destino
            }
        }
    }

    override suspend fun guardarFirma(firma: FirmaDibujada): Documento = withContext(Dispatchers.IO) {
        val alto = ALTO_PNG_FIRMA
        val ancho = (alto * firma.proporcion).toInt().coerceAtLeast(1)
        val imagen = Bitmap.createBitmap(ancho, alto, Bitmap.Config.ARGB_8888)
        val lienzo = Canvas(imagen)
        lienzo.drawColor(ColoresDocumento.PAPEL)
        DibujoFirma.dibujar(lienzo, firma, 0f, 0f, ancho.toFloat(), alto.toFloat())
        val carpeta = File(appContext.filesDir, "documentos").apply { mkdirs() }
        val destino = File(carpeta, "${System.currentTimeMillis()}_firma.png")
        destino.outputStream().use { imagen.compress(Bitmap.CompressFormat.PNG, 100, it) }
        imagen.recycle()
        Documento(
            uri = Uri.fromFile(destino).toString(),
            nombre = FirmaManuscrita.NOMBRE_ARCHIVO,
            mimeType = "image/png",
            tamanoBytes = destino.length()
        )
    }

    override suspend fun paginaParaFirmarFormato(contenido: ContenidoDocumento, proporcionFirma: Float): PaginaParaFirmar? =
        withContext(Dispatchers.IO) {
            runCatching {
                val carpeta = File(appContext.cacheDir, "vista_previa").apply { mkdirs() }
                carpeta.listFiles()?.forEach { it.delete() } // solo se guarda la última vista previa
                val destino = File(carpeta, "${System.currentTimeMillis()}_${contenido.nombreArchivo}")
                var linea: GeneradorDocumentoFormato.RecuadroFirma? = null
                // Sin firma: la pantalla la dibuja encima para que el usuario la mueva
                GeneradorDocumentoFormato.generar(contenido.copy(firma = null, firmaImagen = null), destino) { linea = it }
                val (imagen, proporcion) = renderizarUltima(destino)
                PaginaParaFirmar(
                    imagen = imagen.absolutePath,
                    proporcion = proporcion,
                    sugerida = linea?.ubicacion(proporcionFirma) ?: UbicacionFirma.SUGERIDA_DOCUMENTO
                )
            }.getOrNull()
        }

    override suspend fun paginaParaFirmar(documento: Documento): PaginaParaFirmar? = withContext(Dispatchers.IO) {
        val esPdf = documento.mimeType == "application/pdf" || documento.nombre.endsWith(".pdf", ignoreCase = true)
        if (!esPdf) return@withContext null
        runCatching {
            val (imagen, proporcion) = renderizarUltima(abrirLocal(documento))
            PaginaParaFirmar(imagen.absolutePath, proporcion, UbicacionFirma.SUGERIDA_DOCUMENTO)
        }.getOrNull()
    }

    override suspend fun estamparFirma(documento: Documento, firma: FirmaDibujada, ubicacion: UbicacionFirma): Documento =
        withContext(Dispatchers.IO) {
            val origen = abrirLocal(documento)
            val carpeta = File(appContext.filesDir, "documentos").apply { mkdirs() }
            val nombre = FirmaManuscrita.nombreFirmado(documento.nombre)
            val destino = File(carpeta, "${System.currentTimeMillis()}_$nombre")
            // Se prueba con menos resolución si la copia pesa más de lo que se puede adjuntar
            for (escala in ESCALAS_ESTAMPADO) {
                EstampadorFirma.estampar(origen, firma, ubicacion, destino, escala)
                if (destino.length() <= ValidadorArchivos.MAX_BYTES) {
                    return@withContext Documento(
                        uri = Uri.fromFile(destino).toString(),
                        nombre = nombre,
                        mimeType = "application/pdf",
                        tamanoBytes = destino.length()
                    )
                }
            }
            destino.delete()
            throw IOException(
                "«${documento.nombre}» es muy pesado para estamparle la firma; se enviará con la firma en una hoja aparte."
            )
        }

    // PNG de la última página y su proporción (ancho / alto)
    private fun renderizarUltima(pdf: File): Pair<File, Float> =
        ParcelFileDescriptor.open(pdf, ParcelFileDescriptor.MODE_READ_ONLY).use { descriptor ->
            PdfRenderer(descriptor).use { renderer ->
                renderer.openPage(renderer.pageCount - 1).use { pagina ->
                    val ancho = ANCHO_VISTA_PREVIA
                    val alto = (ancho.toFloat() * pagina.height / pagina.width).toInt()
                    val imagen = Bitmap.createBitmap(ancho, alto, Bitmap.Config.ARGB_8888)
                    imagen.eraseColor(android.graphics.Color.WHITE)
                    pagina.render(imagen, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    val carpeta = File(appContext.cacheDir, "vista_previa_pagina").apply { mkdirs() }
                    carpeta.listFiles()?.forEach { it.delete() }
                    val destino = File(carpeta, "${System.currentTimeMillis()}.png")
                    destino.outputStream().use { imagen.compress(Bitmap.CompressFormat.PNG, 100, it) }
                    imagen.recycle()
                    destino to pagina.width.toFloat() / pagina.height
                }
            }
        }

    override suspend fun generarDocumentoFormato(contenido: ContenidoDocumento): Documento = withContext(Dispatchers.IO) {
        val carpeta = File(appContext.filesDir, "documentos").apply { mkdirs() }
        val destino = File(carpeta, "${System.currentTimeMillis()}_${contenido.nombreArchivo}")
        // Al rearmar tras una corrección, la firma es el PNG que ya tiene el trámite
        val imagenFirma = contenido.firmaImagen?.takeIf { contenido.firma == null }?.let { uri ->
            runCatching {
                BitmapFactory.decodeFile(abrirLocal(Documento(uri = uri, nombre = FirmaManuscrita.NOMBRE_ARCHIVO)).path)
                    ?.let(::sinFondo)
            }.getOrNull()
        }
        try {
            GeneradorDocumentoFormato.generar(contenido, destino, imagenFirma)
        } finally {
            imagenFirma?.recycle()
        }
        Documento(
            uri = Uri.fromFile(destino).toString(),
            nombre = contenido.nombreArchivo,
            mimeType = "application/pdf",
            tamanoBytes = destino.length()
        )
    }

    override suspend fun generarDocumentoSellado(
        documento: Documento,
        codigo: String,
        lineasPie: List<String>,
        nombreArchivo: String
    ): File = withContext(Dispatchers.IO) {
        val origen = abrirLocal(documento)
        val carpeta = File(appContext.cacheDir, CARPETA_DESCARGAS).apply { mkdirs() }
        carpeta.listFiles()?.forEach { it.delete() } // solo se guarda el último generado
        val destino = File(carpeta, nombreArchivo)
        SelladorDocumento.sellar(origen, esPdf(origen), codigo, lineasPie, destino)
    }

    // Se mira el contenido ("%PDF"), no el nombre: un documento demo llamado .jpg igual es un PDF
    private fun esPdf(archivo: File): Boolean {
        val cabecera = archivo.inputStream().use { entrada -> ByteArray(4).also { entrada.read(it) } }
        return String(cabecera, Charsets.US_ASCII) == "%PDF"
    }

    override suspend fun copiarA(origen: File, destinoUri: String) = withContext(Dispatchers.IO) {
        resolver.openOutputStream(Uri.parse(destinoUri), "w")?.use { salida -> origen.inputStream().use { it.copyTo(salida) } }
            ?: throw IOException("No se pudo guardar el documento")
        Unit
    }

    override suspend fun borrarTemporales() = withContext(Dispatchers.IO) {
        listOf("visor", CARPETA_DESCARGAS, "vista_previa", "vista_previa_pagina")
            .forEach { File(appContext.cacheDir, it).deleteRecursively() }
        Unit
    }

    // Copia de la firma con el fondo claro transparente (ver FondoFirma); libera la original
    private fun sinFondo(original: Bitmap): Bitmap {
        val ancho = original.width
        val alto = original.height
        val pixeles = IntArray(ancho * alto).also { original.getPixels(it, 0, ancho, 0, 0, ancho, alto) }
        original.recycle()
        return Bitmap.createBitmap(FondoFirma.transparentarClaros(pixeles), ancho, alto, Bitmap.Config.ARGB_8888)
    }

    private fun descargar(url: String, destino: File) {
        val respuesta = clienteDescargas.newCall(Request.Builder().url(url).build()).execute()
        respuesta.use {
            if (!it.isSuccessful) throw IOException("No se pudo descargar el documento (${it.code})")
            val temporal = File(destino.path + ".parcial")
            temporal.outputStream().use { salida -> it.body?.byteStream()?.copyTo(salida) }
            temporal.renameTo(destino)
        }
    }

    private val clienteDescargas by lazy { OkHttpClient() }

    private companion object {
        const val CALIDAD_JPEG = 80
        const val ALTO_PNG_FIRMA = 400
        const val ANCHO_VISTA_PREVIA = 1080
        const val CARPETA_DESCARGAS = "descargas"
        val ESCALAS_ESTAMPADO = listOf(2f, 1.5f, 1f)
    }
}
