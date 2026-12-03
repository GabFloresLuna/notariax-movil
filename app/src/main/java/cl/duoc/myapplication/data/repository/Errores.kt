package cl.duoc.myapplication.data.repository

// Errores que la capa de datos entrega a los ViewModels, con mensaje listo para mostrar

class SinConexionException : Exception("Sin conexión con el servidor")

class SesionExpiradaException : Exception("Tu sesión expiró, inicia sesión nuevamente")

/** El servidor respondió 403: el usuario no puede hacer esa acción (ej: un cliente que intenta aprobar). */
class ServidorSinConfirmarException : Exception("El servidor no aceptó el cambio. Revisa el estado del trámite e intenta de nuevo")
class SinPermisoException : Exception("No tienes permiso para hacer este cambio")

/** El servidor respondió 404: el trámite no existe o la función todavía no está creada en Xano. */
class NoEncontradoException : Exception("No se encontró en el servidor. Si es una función nueva, puede que aún no esté creada en Xano")
