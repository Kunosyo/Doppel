package dev.doppel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.doppel.data.Config
import dev.doppel.data.ConfigStore
import dev.doppel.data.Profile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

data class AppEntry(val pkg: String, val label: String)

class AppViewModel(app: Application) : AndroidViewModel(app) {
    var config by mutableStateOf(ConfigStore.load(app)); private set
    var apps by mutableStateOf<List<AppEntry>>(emptyList()); private set
    var query by mutableStateOf("")

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val pm = app.packageManager
            apps = pm.getInstalledApplications(0)
                .filter { pm.getLaunchIntentForPackage(it.packageName) != null && it.packageName != app.packageName }
                .map { AppEntry(it.packageName, pm.getApplicationLabel(it).toString()) }
                .sortedBy { it.label.lowercase() }
        }
    }

    private fun commit(c: Config) { config = c; ConfigStore.save(getApplication(), c) }

    fun saveProfile(p: Profile) {
        val list = config.profiles.toMutableList()
        val i = list.indexOfFirst { it.id == p.id }
        if (i >= 0) list[i] = p else list.add(p)
        commit(config.copy(profiles = list))
    }

    fun deleteProfile(id: String) = commit(Config(
        config.profiles.filterNot { it.id == id },
        config.assignments.filterValues { it != id },
    ))

    fun assign(pkg: String, profileId: String?) = commit(config.copy(
        assignments = config.assignments.toMutableMap().also { if (profileId == null) it.remove(pkg) else it[pkg] = profileId },
    ))
}
