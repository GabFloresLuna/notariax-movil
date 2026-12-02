package cl.duoc.myapplication.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [UsuarioEntity::class], version = 2)
abstract class AppDatabase : RoomDatabase() {

    abstract fun usuarioDao(): UsuarioDao

    companion object {
        const val NOMBRE = "notariax_db"

        // La crea una sola vez el AppContainer (ver di/AppContainer.kt); nadie más la instancia
        fun crear(context: Context): AppDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                NOMBRE
            )
                // La tabla solo guarda la sesión, así que al subir de versión se recrea
                .fallbackToDestructiveMigration()
                .build()
    }
}
