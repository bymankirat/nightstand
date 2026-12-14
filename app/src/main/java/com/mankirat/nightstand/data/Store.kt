package com.mankirat.nightstand.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "nightstand")
private val KEY_SETTINGS = stringPreferencesKey("settings")
private val KEY_ALARMS = stringPreferencesKey("alarms")

/** All saved data: settings and alarms, kept in DataStore on the phone. */
class Store(context: Context) {
    private val ds = context.applicationContext.dataStore

    val settings: Flow<Settings> = ds.data.map { Settings.fromJson(it[KEY_SETTINGS]) }.distinctUntilChanged()
    val alarms: Flow<List<Alarm>> = ds.data.map { Alarm.listFromJson(it[KEY_ALARMS]) }.distinctUntilChanged()

    suspend fun settingsNow(): Settings = settings.first()
    suspend fun alarmsNow(): List<Alarm> = alarms.first()

    suspend fun updateSettings(f: (Settings) -> Settings) {
        ds.edit { it[KEY_SETTINGS] = f(Settings.fromJson(it[KEY_SETTINGS])).toJson() }
    }

    suspend fun updateAlarms(f: (List<Alarm>) -> List<Alarm>) {
        ds.edit { it[KEY_ALARMS] = Alarm.listToJson(f(Alarm.listFromJson(it[KEY_ALARMS]))) }
    }
}
