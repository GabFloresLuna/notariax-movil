package cl.duoc.myapplication.data.remote

/**
 * Configuración de red común a todas las versiones de la app.
 *
 * La URL del servidor **no** está aquí: cada versión (flavor) entrega la suya en su
 * `src/<flavor>/.../di/ContainerFactory.kt`. Así, conectar la app al backend propio de un
 * cliente es agregar un flavor con su URL, sin tocar el código compartido (ver
 * docs/conectar-otro-servidor.md). No se usa BuildConfig: con AGP 9 su API cambió.
 */
object NetworkConfig {
    // 30 s: un archivo de 2 MB en base64 tarda ~6 s en subir con buena conexión
    const val TIMEOUT_SEGUNDOS = 30L

    /**
     * Revisa y deja lista la URL base de un servidor: exige https (la app no permite tráfico
     * sin cifrar, F7-T1) y le agrega la "/" final que Retrofit necesita.
     *
     * @throws IllegalArgumentException si la URL está vacía, no es https o no tiene servidor.
     */
    fun urlServidor(url: String): String {
        val limpia = url.trim()
        require(limpia.startsWith("https://")) { "La URL del servidor debe empezar con https://: \"$url\"" }
        require(limpia.removePrefix("https://").substringBefore('/').isNotBlank()) {
            "La URL del servidor no tiene dominio: \"$url\""
        }
        return if (limpia.endsWith("/")) limpia else "$limpia/"
    }
}
