package cl.duoc.myapplication.data.repository

import cl.duoc.myapplication.domain.ValidadorArchivos

// Errores que la capa de datos entrega a los ViewModels, con mensaje listo para mostrar

class SinConexionException : Exception("Sin conexión con el servidor")

class SesionExpiradaException : Exception("Tu sesión expiró, inicia sesión nuevamente")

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
