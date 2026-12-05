package cl.duoc.myapplication.model

import cl.duoc.myapplication.domain.BorradorAsistente
import cl.duoc.myapplication.domain.ResumenInicio

/**
 * Estado de la pantalla de inicio (dashboard del cliente).
 */
data class MainMenuUiState(
    val nombreUsuario: String = "", // Nombre para el saludo (o el inicio del correo)
    val correoUsuario: String = "", // Correo de la sesión, para el menú de perfil
    val estaLogueado: Boolean = false,
    // Ya se revisó y no hay sesión (o se cerró): hay que ir al login
    val sinSesion: Boolean = false,
    val isLoading: Boolean = false, // Primera carga sin nada que mostrar
    val resumen: ResumenInicio = ResumenInicio(),
    val errorMessage: String? = null, // Falló la carga y no hay lista guardada
    val aviso: String? = null, // Hay datos visibles, pero no son los últimos (ej: sin conexión)
    val borradorPendiente: BorradorAsistente? = null, // F3-T5: trámite a medias en este teléfono
    val rol: Rol = Rol.CLIENTE // F5-T1: el notario y el admin ven sus propias pantallas
)
