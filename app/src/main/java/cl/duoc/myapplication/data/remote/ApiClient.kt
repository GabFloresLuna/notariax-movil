package cl.duoc.myapplication.data.remote

import cl.duoc.myapplication.data.session.SessionManager
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Crea el cliente de red de la app: timeouts, token automático y log solo en debug.
 * Lo llama el AppContainer una sola vez.
 */
object ApiClient {

    fun crear(
        sessionManager: SessionManager,
        esDebug: Boolean,
        baseUrl: String = NetworkConfig.BASE_URL
    ): ApiService {
        val cliente = OkHttpClient.Builder()
            .connectTimeout(NetworkConfig.TIMEOUT_SEGUNDOS, TimeUnit.SECONDS)
            .readTimeout(NetworkConfig.TIMEOUT_SEGUNDOS, TimeUnit.SECONDS)
            .writeTimeout(NetworkConfig.TIMEOUT_SEGUNDOS, TimeUnit.SECONDS)
            .addInterceptor(AuthInterceptor(sessionManager))
            // F7-T2: 429 y 5xx se reintentan con espera antes de llegar al repositorio
            .addInterceptor(ReintentoInterceptor())
            .apply {
                if (esDebug) {
                    addInterceptor(
                        HttpLoggingInterceptor().apply {
                            level = HttpLoggingInterceptor.Level.BASIC
                            // El token nunca debe quedar en el logcat
                            redactHeader("Authorization")
                        }
                    )
                }
            }
            .build()

        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(cliente)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }
}
