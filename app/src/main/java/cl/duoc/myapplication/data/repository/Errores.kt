package cl.duoc.myapplication.data.repository

// Errores que la capa de datos entrega a los ViewModels, con mensaje listo para mostrar

class SinConexionException : Exception("Sin conexión con el servidor")

class SesionExpiradaException : Exception("Tu sesión expiró, inicia sesión nuevamente")
