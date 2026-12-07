package cl.duoc.myapplication.data.firma

import android.content.Context
import cl.duoc.myapplication.domain.FirmaDibujada
import cl.duoc.myapplication.domain.FirmaManuscrita
import com.google.gson.Gson
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * F9-T1: guarda la firma como JSON (los trazos, no una imagen) en la carpeta privada de la app.
 * Hay un archivo por cuenta; su nombre sale del correo pasado por SHA-256, así el correo no
 * queda escrito en el nombre del archivo. No se borra al cerrar sesión: es del usuario.
 *
 * @param usuarioActual correo de la cuenta con sesión abierta, o null si no hay sesión.
 */
class FirmaGuardadaEnArchivo(
    carpetaBase: File,
    private val usuarioActual: suspend () -> String?,
    private val gson: Gson = Gson()
) : FirmaGuardadaRepository {

    constructor(context: Context, usuarioActual: suspend () -> String?) :
        this(context.applicationContext.filesDir, usuarioActual)

    private val carpeta = File(carpetaBase, CARPETA)
    private val candado = Mutex()

    override suspend fun obtener(): FirmaDibujada? = withContext(Dispatchers.IO) {
        val archivo = archivoDeLaCuenta() ?: return@withContext null
        candado.withLock {
            if (!archivo.exists()) return@withLock null
            // Un archivo dañado o de otra versión se ignora: el usuario puede volver a dibujarla
            runCatching { gson.fromJson(archivo.readText(), FirmaDibujada::class.java) }
                .getOrNull()
                ?.takeIf { esValida(it) }
        }
    }

    override suspend fun guardar(firma: FirmaDibujada): Result<Unit> = withContext(Dispatchers.IO) {
        FirmaManuscrita.validar(firma)?.let { return@withContext Result.failure(IllegalArgumentException(it)) }
        val archivo = archivoDeLaCuenta() ?: return@withContext Result.failure(IllegalStateException(SIN_SESION))
        candado.withLock {
            val temporal = File(carpeta, archivo.name + ".tmp")
            try {
                carpeta.mkdirs()
                temporal.writeText(gson.toJson(firma))
                if (!temporal.renameTo(archivo)) {
                    temporal.copyTo(archivo, overwrite = true)
                    temporal.delete()
                }
                Result.success(Unit)
            } catch (_: IOException) {
                temporal.delete()
                Result.failure(IOException("No se pudo guardar tu firma en el teléfono. Intenta de nuevo."))
            }
        }
    }

    override suspend fun borrar(): Result<Unit> = withContext(Dispatchers.IO) {
        val archivo = archivoDeLaCuenta() ?: return@withContext Result.failure(IllegalStateException(SIN_SESION))
        candado.withLock { archivo.delete() }
        Result.success(Unit)
    }

    private suspend fun archivoDeLaCuenta(): File? {
        val correo = usuarioActual()?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return null
        return File(carpeta, nombreArchivo(correo))
    }

    // Gson no respeta los valores por defecto de Kotlin: un JSON incompleto deja campos en null
    @Suppress("SENSELESS_COMPARISON")
    private fun esValida(firma: FirmaDibujada): Boolean =
        firma.trazos != null && firma.grosor != null && firma.tinta != null && firma.proporcion > 0f &&
            FirmaManuscrita.validar(firma) == null

    companion object {
        const val CARPETA = "firmas"
        const val SIN_SESION = "Inicia sesión para guardar tu firma"

        /** Nombre del archivo de una cuenta: los primeros 32 caracteres del SHA-256 del correo. */
        fun nombreArchivo(correo: String): String {
            val resumen = MessageDigest.getInstance("SHA-256").digest(correo.trim().lowercase().toByteArray(Charsets.UTF_8))
            return resumen.joinToString("") { "%02x".format(it) }.take(32) + ".json"
        }
    }
}
