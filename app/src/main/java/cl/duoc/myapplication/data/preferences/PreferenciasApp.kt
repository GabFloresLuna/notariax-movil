package cl.duoc.myapplication.data.preferences

import kotlinx.coroutines.flow.Flow

/** Preferencias simples de la app que deben sobrevivir al cierre (no son datos del usuario). */
interface PreferenciasApp {

    /** true cuando el usuario ya vio (o saltó) el onboarding. */
    val onboardingVisto: Flow<Boolean>

    suspend fun marcarOnboardingVisto()
}
