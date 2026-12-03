package cl.duoc.myapplication.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

// Tabla de usuarios guardada en el teléfono
@Entity(tableName = "usuarios")
data class UsuarioEntity(
    @PrimaryKey val correo: String,
    val password: String,
    val logueado: Boolean = false, // true = la sesión sigue abierta
    val token: String = "", // authToken que entrega Xano al iniciar sesión
    // F5-T1: rol y nombre que entrega auth/me, para llevar a cada usuario a sus pantallas
    val rol: String = "CLIENTE",
    val nombre: String = ""
)
