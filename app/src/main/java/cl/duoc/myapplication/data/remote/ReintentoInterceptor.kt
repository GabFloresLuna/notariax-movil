package cl.duoc.myapplication.data.remote

import okhttp3.Interceptor
import okhttp3.Response

/**
 * F7-T2: reintenta con espera creciente (0,5 s, 1 s, 2 s) cuando el servidor responde 429
 * (Xano gratis: 10 peticiones cada 20 s) o 5xx.
 *
 * - 429: el servidor no procesó nada, así que se reintenta cualquier método. Si trae
 *   `Retry-After` (en segundos, hasta [ESPERA_MAXIMA_MS]) se respeta.
 * - 5xx: solo métodos idempotentes (GET, PUT, DELETE…); un POST podría duplicar un trámite.
 */
class ReintentoInterceptor(
    private val intentosMaximos: Int = 3,
    private val esperaInicialMs: Long = 500,
    private val esperar: (Long) -> Unit = { Thread.sleep(it) }
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val peticion = chain.request()
        var respuesta = chain.proceed(peticion)
        var intento = 0
        while (intento < intentosMaximos && debeReintentar(respuesta.code, peticion.method)) {
            val espera = esperaPara(respuesta, intento)
            respuesta.close()
            esperar(espera)
            intento++
            respuesta = chain.proceed(peticion)
        }
        return respuesta
    }

    private fun debeReintentar(codigo: Int, metodo: String): Boolean =
        codigo == 429 || (codigo >= 500 && metodo != "POST" && metodo != "PATCH")

    private fun esperaPara(respuesta: Response, intento: Int): Long {
        val pedida = respuesta.header("Retry-After")?.toLongOrNull()?.times(1000)
        return (pedida ?: (esperaInicialMs shl intento)).coerceIn(0, ESPERA_MAXIMA_MS)
    }

    companion object {
        const val ESPERA_MAXIMA_MS = 5_000L
    }
}
