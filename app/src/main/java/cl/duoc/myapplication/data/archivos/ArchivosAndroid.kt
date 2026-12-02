package cl.duoc.myapplication.data.archivos

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import cl.duoc.myapplication.domain.ValidadorArchivos
import cl.duoc.myapplication.model.Documento
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/** Implementación real con ContentResolver; todo el trabajo con archivos corre fuera del hilo principal. */
class ArchivosAndroid(context: Context) : ArchivosRepository {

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

    private companion object {
        const val CALIDAD_JPEG = 80
    }
}
