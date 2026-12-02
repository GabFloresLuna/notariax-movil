package cl.duoc.myapplication.di

import android.content.Context
import cl.duoc.myapplication.demo.DemoAppContainer

/** Flavor demo: todo en memoria con datos ficticios, sin internet ni Xano. */
@Suppress("UNUSED_PARAMETER")
fun crearContenedor(context: Context): AppContainer = DemoAppContainer()
