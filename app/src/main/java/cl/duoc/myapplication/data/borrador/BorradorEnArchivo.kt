package cl.duoc.myapplication.data.borrador

import android.content.Context
import cl.duoc.myapplication.domain.BorradorAsistente
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Guarda el borrador como JSON en la carpeta privada de la app (nadie más puede leerla).
 * Se escribe primero en un archivo temporal y luego se renombra, para no dejarlo a medias
 * si la app se cierra justo mientras guarda.
 */
class BorradorEnArchivo(context: Context, private val gson: Gson = Gson()) : BorradorLocal {

    private val archivo = File(context.applicationContext.filesDir, "borrador_asistente.json")

    override suspend fun leer(): BorradorAsistente? = withContext(Dispatchers.IO) {
        if (!archivo.exists()) return@withContext null
        runCatching { gson.fromJson(archivo.readText(), BorradorAsistente::class.java) }
            .getOrNull()
            ?.takeIf { it.estaCompleto() }
    }

    override suspend fun guardar(borrador: BorradorAsistente) = withContext(Dispatchers.IO) {
        val temporal = File(archivo.path + ".tmp")
        temporal.writeText(gson.toJson(borrador))
        if (!temporal.renameTo(archivo)) {
            temporal.copyTo(archivo, overwrite = true)
            temporal.delete()
        }
        Unit
    }

    override suspend fun borrar() = withContext(Dispatchers.IO) {
        archivo.delete()
        Unit
    }
}
