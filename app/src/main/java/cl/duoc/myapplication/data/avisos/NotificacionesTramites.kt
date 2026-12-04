package cl.duoc.myapplication.data.avisos

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import cl.duoc.myapplication.MainActivity
import cl.duoc.myapplication.R
import cl.duoc.myapplication.domain.AvisoTramite

/** Notificaciones locales del estado de los trámites (F6-T2). No usa servidor de push. */
object NotificacionesTramites {

    const val CANAL = "estado_tramites"
    private const val ESQUEMA = "notariax"
    private const val HOST_TRAMITE = "tramite"

    /** Canal "Estado de trámites" (Android 8+). Crearlo de nuevo no cambia lo que eligió el usuario. */
    fun crearCanal(context: Context) {
        val canal = NotificationChannel(CANAL, "Estado de trámites", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "Avisos cuando el notario revisa, observa, aprueba o rechaza tus trámites"
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(canal)
    }

    /** Android 13+ exige el permiso POST_NOTIFICATIONS; antes basta con que no estén bloqueadas. */
    fun necesitaPermiso(context: Context): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED

    fun puedeMostrar(context: Context): Boolean =
        !necesitaPermiso(context) && NotificationManagerCompat.from(context).areNotificationsEnabled()

    /** Muestra cada aviso y devuelve cuántos mostró (0 si no hay permiso). */
    fun mostrar(context: Context, avisos: List<AvisoTramite>): Int {
        if (!puedeMostrar(context)) return 0
        val gestor = NotificationManagerCompat.from(context)
        avisos.forEach { aviso ->
            val notificacion = NotificationCompat.Builder(context, CANAL)
                .setSmallIcon(R.drawable.ic_notificacion)
                .setContentTitle(aviso.titulo)
                .setContentText(aviso.texto)
                .setStyle(NotificationCompat.BigTextStyle().bigText(aviso.texto))
                .setContentIntent(abrirTramite(context, aviso.tramiteId))
                .setAutoCancel(true)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .build()
            try {
                gestor.notify(idNotificacion(aviso.tramiteId), notificacion)
            } catch (e: SecurityException) {
                return 0 // el permiso se quitó entre la revisión y el aviso
            }
        }
        return avisos.size
    }

    /** Deep link al detalle: notariax://tramite/{id}, lo atiende MainActivity. */
    fun uriTramite(id: String): Uri = Uri.Builder().scheme(ESQUEMA).authority(HOST_TRAMITE).appendPath(id).build()

    /** Id del trámite si el Intent viene de una notificación; null si no. */
    fun tramiteDesde(intent: Intent?): String? {
        val uri = intent?.data ?: return null
        if (uri.scheme != ESQUEMA || uri.host != HOST_TRAMITE) return null
        return uri.lastPathSegment?.takeIf { it.isNotBlank() }
    }

    private fun abrirTramite(context: Context, id: String): PendingIntent {
        val intent = Intent(Intent.ACTION_VIEW, uriTramite(id), context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return PendingIntent.getActivity(
            context, idNotificacion(id), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    // Un aviso por trámite: el nuevo reemplaza al anterior del mismo trámite
    private fun idNotificacion(id: String): Int = id.toIntOrNull() ?: id.hashCode()
}
