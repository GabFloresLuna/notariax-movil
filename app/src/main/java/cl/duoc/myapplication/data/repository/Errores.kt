package cl.duoc.myapplication.data.repository

import cl.duoc.myapplication.domain.ValidadorArchivos

// Errores que la capa de datos entrega a los ViewModels, con mensaje listo para mostrar

class SinConexionException : Exception("Sin conexión con el servidor")

open class SesionExpiradaException(
    mensaje: String = "Tu sesión expiró, inicia sesión nuevamente"
) : Exception(mensaje)

/** No hay sesión guardada (nunca se inició o se cerró): no corresponde decir que "expiró". */
class SinSesionException : SesionExpiradaException("Inicia sesión o crea tu cuenta para continuar")

/** Errores que el repositorio detecta por su cuenta (no son HTTP ni de red); su mensaje va directo a la UI. */
open class ErrorParaUsuario(mensaje: String) : Exception(mensaje)

/** Xano respondió 200 pero sin el trámite (una regla falló sin código de error). */
class ServidorSinConfirmarException : ErrorParaUsuario("El servidor no aceptó el cambio. Revisa el estado del trámite e intenta de nuevo")

/** Opción A (03-12-2026): el servidor de prueba guarda archivos como texto y acepta hasta 2 MB. */
class ArchivoMuyGrandeException(nombre: String) :
    ErrorParaUsuario("\"$nombre\" pesa más de lo que acepta el servidor (${ValidadorArchivos.MAX_BYTES / (1024 * 1024)} MB)")

/** El servidor respondió 403: el usuario no puede hacer esa acción (ej: un cliente que intenta aprobar). */
class SinPermisoException : Exception("No tienes permiso para hacer este cambio")

/** El servidor respondió 404: el trámite no existe o la función todavía no está creada en Xano. */
class NoEncontradoException : Exception("No se encontró en el servidor. Si es una función nueva, puede que aún no esté creada en Xano")

// --- F7-T2: errores por tipo y mensajes sin detalles técnicos ---

/** 5xx: el servidor falló (ya se reintentó con espera). */
class ServidorNoDisponibleException : Exception("El servidor no está disponible en este momento. Intenta de nuevo en unos minutos")

/** 429: el plan gratuito de Xano acepta 10 peticiones cada 20 s (ya se reintentó con espera). */
class DemasiadasSolicitudesException : Exception("Hiciste muchas acciones seguidas. Espera unos segundos e intenta de nuevo")

/** Errores HTTP que significan lo mismo en cualquier pantalla; null = lo decide cada repositorio. */
fun errorHttpComun(codigo: Int): Exception? = when {
    codigo == 401 -> SesionExpiradaException()
    codigo == 403 -> SinPermisoException()
    codigo == 429 -> DemasiadasSolicitudesException()
    codigo >= 500 -> ServidorNoDisponibleException()
    else -> null
}

private const val ERROR_INESPERADO = "Ocurrió un error inesperado. Intenta de nuevo"

/**
 * Texto para mostrar de un error: solo pasan los mensajes que escribió la app (en español y
 * comprensibles). Cualquier otro (JSON mal formado, NullPointerException, textos de librerías)
 * se reemplaza por [porDefecto]: nunca se muestra un detalle técnico ni un stacktrace.
 */
fun mensajeParaUsuario(error: Throwable?, porDefecto: String = ERROR_INESPERADO): String {
    if (error == null) return porDefecto
    val propio = error is ErrorParaUsuario || error is SinConexionException || error is SesionExpiradaException ||
        error is SinPermisoException || error is NoEncontradoException || error is ServidorNoDisponibleException ||
        error is DemasiadasSolicitudesException || error is cl.duoc.myapplication.domain.TransicionInvalidaException ||
        // Los repositorios y el dominio crean estas clases exactas con mensajes ya escritos para el usuario
        // (también IOException exacta: ArchivosAndroid la lanza con su mensaje en español; sus subclases son de red)
        error::class in setOf(Exception::class, IllegalArgumentException::class, IllegalStateException::class, java.io.IOException::class)
    if (error is java.io.IOException && !propio) return SinConexionException().message!!
    return error.message?.takeIf { propio && it.isNotBlank() } ?: porDefecto
}

/** true si tiene sentido ofrecer "Reintentar" (problema de red o del servidor, no del usuario). */
fun esReintentable(error: Throwable?): Boolean =
    error is SinConexionException || error is ServidorNoDisponibleException ||
        error is DemasiadasSolicitudesException || error is java.io.IOException
