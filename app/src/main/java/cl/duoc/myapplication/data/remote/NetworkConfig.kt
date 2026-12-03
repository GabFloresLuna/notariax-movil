package cl.duoc.myapplication.data.remote

/**
 * Configuración de red. Con los flavors del plan (F0-T5) cada uno entregará su propio valor.
 * No se usa BuildConfig a propósito: con AGP 9 los campos de BuildConfig cambiaron de API.
 */
object NetworkConfig {
    // Workspace nuevo de NotariaX (03-12-2026); el anterior (api:m4gqBliW) está en otra cuenta
    const val BASE_URL = "https://x8ki-letl-twmt.n7.xano.io/api:notariax/"
    // 30 s: un archivo de 2 MB en base64 tarda ~6 s en subir con buena conexión
    const val TIMEOUT_SEGUNDOS = 30L
}
