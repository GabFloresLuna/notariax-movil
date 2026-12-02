package cl.duoc.myapplication.data.remote

/**
 * Configuración de red. Con los flavors del plan (F0-T5) cada uno entregará su propio valor.
 * No se usa BuildConfig a propósito: con AGP 9 los campos de BuildConfig cambiaron de API.
 */
object NetworkConfig {
    const val BASE_URL = "https://x8ki-letl-twmt.n7.xano.io/api:m4gqBliW/"
    const val TIMEOUT_SEGUNDOS = 15L
}
