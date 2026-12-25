package com.dc3r.ps5launcher.data

import android.content.Context
import com.dc3r.ps5launcher.model.LauncherPersistedState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.json.Json

interface LauncherStateStore {
    val state: StateFlow<LauncherPersistedState>
    fun update(transform: (LauncherPersistedState) -> LauncherPersistedState)
}

class SharedPrefsLauncherStateStore(context: Context) : LauncherStateStore {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val _state = MutableStateFlow(loadInitial())
    override val state: StateFlow<LauncherPersistedState> = _state.asStateFlow()

    private fun loadInitial(): LauncherPersistedState {
        val raw = prefs.getString(KEY_STATE_JSON, null) ?: return LauncherPersistedState()
        return runCatching {
            json.decodeFromString<LauncherPersistedState>(raw)
        }.getOrDefault(LauncherPersistedState())
    }

    @Synchronized
    override fun update(transform: (LauncherPersistedState) -> LauncherPersistedState) {
        val next = transform(_state.value)
        _state.value = next
        runCatching {
            val encoded = json.encodeToString(LauncherPersistedState.serializer(), next)
            prefs.edit().putString(KEY_STATE_JSON, encoded).apply()
        }
    }

    companion object {
        private const val PREFS_NAME = "ps5_launcher_state"
        private const val KEY_STATE_JSON = "persisted_state_v1"
    }
}

class InMemoryLauncherStateStore(
    initial: LauncherPersistedState = LauncherPersistedState()
) : LauncherStateStore {
    private val _state = MutableStateFlow(initial)
    override val state: StateFlow<LauncherPersistedState> = _state.asStateFlow()

    override fun update(transform: (LauncherPersistedState) -> LauncherPersistedState) {
        _state.update(transform)
    }
}
