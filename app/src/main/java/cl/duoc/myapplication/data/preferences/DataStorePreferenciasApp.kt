package cl.duoc.myapplication.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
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

    private companion object {
        val ONBOARDING_VISTO = booleanPreferencesKey("onboarding_visto")
    }
}
