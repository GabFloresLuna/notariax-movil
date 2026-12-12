package cl.duoc.myapplication.data.avisos

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import cl.duoc.myapplication.NotariaXApp
import java.util.concurrent.TimeUnit

/** Trabajo de WorkManager que revisa los trámites y avisa los cambios (F6-T2). */
class RevisarTramitesWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val contenedor = (applicationContext as NotariaXApp).container
        contenedor.revisorDeTramites.revisar()
        // Aunque falle la red, el próximo ciclo vuelve a intentar: no se reintenta aquí
        return Result.success()
    }
}

object ProgramadorRevisiones {

    private const val PERIODICA = "revisar_tramites_periodica"
    private const val INMEDIATA = "revisar_tramites_ahora"

    /** Cada 15 minutos (el mínimo de Android). KEEP: no reinicia el ciclo si ya estaba programado. */
    fun programar(context: Context) {
        val trabajo = PeriodicWorkRequestBuilder<RevisarTramitesWorker>(15, TimeUnit.MINUTES).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(PERIODICA, ExistingPeriodicWorkPolicy.KEEP, trabajo)
    }

    /** Una revisión ahora (ej: al iniciar sesión, para tomar la foto inicial de los estados). */
    fun revisarAhora(context: Context) {
        val trabajo = OneTimeWorkRequestBuilder<RevisarTramitesWorker>().build()
        WorkManager.getInstance(context).enqueueUniqueWork(INMEDIATA, ExistingWorkPolicy.REPLACE, trabajo)
    }
}
