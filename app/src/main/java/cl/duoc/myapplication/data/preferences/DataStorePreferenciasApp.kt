package cl.duoc.myapplication.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import cl.duoc.myapplication.model.PreferenciaTema
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStorePreferencias: DataStore<Preferences> by preferencesDataStore(name = "preferencias_app")

/** Guarda las preferencias en DataStore. */
class DataStorePreferenciasApp(context: Context) : PreferenciasApp {

    private val dataStore = context.applicationContext.dataStorePreferencias

    override val onboardingVisto: Flow<Boolean> =
        dataStore.data.map { it[ONBOARDING_VISTO] ?: false }

    override suspend fun marcarOnboardingVisto() {
        dataStore.edit { it[ONBOARDING_VISTO] = true }
    }

    override val tema: Flow<PreferenciaTema> = dataStore.data.map { preferencias ->
        PreferenciaTema.entries.firstOrNull { it.name == preferencias[TEMA] } ?: PreferenciaTema.OSCURO
    }

    override suspend fun cambiarTema(tema: PreferenciaTema) {
        dataStore.edit { it[TEMA] = tema.name }
    }

    override val notificaciones: Flow<Boolean> = dataStore.data.map { it[NOTIFICACIONES] ?: true }

    override suspend fun cambiarNotificaciones(activas: Boolean) {
        dataStore.edit { it[NOTIFICACIONES] = activas }
    }

    override val desbloqueoBiometrico: Flow<Boolean> = dataStore.data.map { it[DESBLOQUEO_BIOMETRICO] ?: false }

    override suspend fun cambiarDesbloqueoBiometrico(activo: Boolean) {
        dataStore.edit { it[DESBLOQUEO_BIOMETRICO] = activo }
    }

    private companion object {
        val ONBOARDING_VISTO = booleanPreferencesKey("onboarding_visto")
        val TEMA = stringPreferencesKey("tema")
        val NOTIFICACIONES = booleanPreferencesKey("notificaciones")
        val DESBLOQUEO_BIOMETRICO = booleanPreferencesKey("desbloqueo_biometrico")
    }
}
