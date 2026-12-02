package cl.duoc.myapplication.di

import android.content.Context

/** Flavor xano: datos reales desde el servidor de Xano. */
fun crearContenedor(context: Context): AppContainer = DefaultAppContainer(context)
