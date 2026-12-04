package cl.duoc.myapplication.data.borrador

import android.content.Context
import cl.duoc.myapplication.domain.BorradorAsistente
import com.google.gson.Gson
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Guarda el borrador como JSON en la carpeta privada de la app (nadie más puede leerla).
 * Se escribe primero en un archivo temporal y luego se renombra, para no dejarlo a medias
 * si la app se cierra justo mientras guarda.
 *
 * Los guardados se hacen de a uno (Mutex): el asistente guarda a la vez al pausar y al
 * sincronizar, y dos escrituras sobre el mismo temporal cerraban la app. Guardar el borrador
 * es una ayuda, no algo crítico: si el disco falla, se pierde ese guardado y la app sigue.
 */
class BorradorEnArchivo(carpeta: File, private val gson: Gson = Gson()) : BorradorLocal {

    constructor(context: Context) : this(context.applicationContext.filesDir)

    private val archivo = File(carpeta, "borrador_asistente.json")
    private val temporal = File(carpeta, "borrador_asistente.json.tmp")
    private val candado = Mutex()

    override suspend fun leer(): BorradorAsistente? = withContext(Dispatchers.IO) {
        candado.withLock {
            if (!archivo.exists()) return@withLock null
            runCatching { gson.fromJson(archivo.readText(), BorradorAsistente::class.java) }
                .getOrNull()
                ?.takeIf { it.estaCompleto() }
        }
    }

    override suspend fun guardar(borrador: BorradorAsistente) = withContext(Dispatchers.IO) {
        candado.withLock {
            try {
                temporal.writeText(gson.toJson(borrador))
                if (!temporal.renameTo(archivo)) {
                    temporal.copyTo(archivo, overwrite = true)
                    temporal.delete()
                }
            } catch (_: IOException) {
                temporal.delete()
            }
        }
        Unit
    }

    override suspend fun borrar() = withContext(Dispatchers.IO) {
        candado.withLock { archivo.delete() }
        Unit
    }
}
