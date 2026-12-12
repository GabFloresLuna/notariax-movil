package cl.duoc.myapplication.data.preferences

import cl.duoc.myapplication.model.PreferenciaTema
import kotlinx.coroutines.flow.Flow

/** Preferencias simples de la app que deben sobrevivir al cierre (no son datos del usuario). */
interface PreferenciasApp {

    /** true cuando el usuario ya vio (o saltó) el onboarding. */
    val onboardingVisto: Flow<Boolean>

    suspend fun marcarOnboardingVisto()

    // --- Preferencias del perfil (F3-T7) ---

    val tema: Flow<PreferenciaTema>
    suspend fun cambiarTema(tema: PreferenciaTema)

    /** Avisos del estado de los trámites (los usa F6-T2). Activados por defecto. */
    val notificaciones: Flow<Boolean>
    suspend fun cambiarNotificaciones(activas: Boolean)

    /** Desbloqueo biométrico SIMULADO: no se usa ni se guarda ninguna huella ni rostro. */
    val desbloqueoBiometrico: Flow<Boolean>
    suspend fun cambiarDesbloqueoBiometrico(activo: Boolean)
}
