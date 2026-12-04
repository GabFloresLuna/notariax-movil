package cl.duoc.myapplication.data.avisos

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import cl.duoc.myapplication.domain.AvisosTramites
import cl.duoc.myapplication.model.ProcedureStatus
import kotlinx.coroutines.flow.first

/** Último estado conocido de cada trámite, por usuario (F6-T2). Solo ids y estados. */
interface EstadosConocidos {
    /** null si nunca se revisó para este usuario. */
    suspend fun leer(usuario: String): Map<String, ProcedureStatus>?
    suspend fun guardar(usuario: String, foto: Map<String, ProcedureStatus>)
}

private val Context.dataStoreEstados: DataStore<Preferences> by preferencesDataStore(name = "estados_tramites")

class DataStoreEstadosConocidos(context: Context) : EstadosConocidos {

    private val dataStore = context.applicationContext.dataStoreEstados

    private fun clave(usuario: String) = stringPreferencesKey("estados_" + usuario.trim().lowercase())

    override suspend fun leer(usuario: String): Map<String, ProcedureStatus>? =
        dataStore.data.first()[clave(usuario)]?.let { AvisosTramites.decodificar(it) }

    override suspend fun guardar(usuario: String, foto: Map<String, ProcedureStatus>) {
        dataStore.edit { it[clave(usuario)] = AvisosTramites.codificar(foto) }
    }
}
