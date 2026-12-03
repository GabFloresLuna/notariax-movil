package cl.duoc.myapplication.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [UsuarioEntity::class, ProcedureEntity::class, DocumentoEntity::class],
    version = 6
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun usuarioDao(): UsuarioDao

    abstract fun procedureDao(): ProcedureDao

    companion object {
        const val NOMBRE = "notariax_db"

        // La crea una sola vez el AppContainer (ver di/AppContainer.kt); nadie más la instancia
        fun crear(context: Context): AppDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                NOMBRE
            )
                // Las tablas son sesión y caché (todo se puede volver a bajar), así que al subir de versión se recrean
                .fallbackToDestructiveMigration()
                .build()
    }
}
