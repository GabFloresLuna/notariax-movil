package cl.duoc.myapplication.di

import android.content.Context

/**
 * URL del servidor de esta versión. Workspace de NotariaX en Xano desde el 03-12-2026
 * (el anterior, api:m4gqBliW, está en otra cuenta y ya no se usa).
 * Para conectar otro backend, ver docs/conectar-otro-servidor.md.
 */
internal const val URL_SERVIDOR = "https://x8ki-letl-twmt.n7.xano.io/api:notariax/"

/** Flavor xano: datos reales desde el servidor de Xano. */
fun crearContenedor(context: Context): AppContainer = DefaultAppContainer(context, URL_SERVIDOR)
