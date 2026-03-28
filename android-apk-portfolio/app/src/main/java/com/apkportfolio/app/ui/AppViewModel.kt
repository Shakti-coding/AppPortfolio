package com.apkportfolio.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.apkportfolio.app.data.local.AppEntry
import com.apkportfolio.app.data.local.AppEntryHistory
import com.apkportfolio.app.data.local.ApkVersion
import com.apkportfolio.app.data.remote.FetchedData
import com.apkportfolio.app.data.repository.AppRepository
import com.apkportfolio.app.utils.InstalledAppInfo
import com.apkportfolio.app.utils.JsonUtils
import com.apkportfolio.app.utils.PortfolioBackup
import com.apkportfolio.app.utils.SecurePreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

enum class SortOption { NAME, DATE, MODIFIED }

data class AppUiState(
    val apps: List<AppEntry> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AppViewModel @Inject constructor(
    private val repository: AppRepository,
    private val securePreferences: SecurePreferences
) : ViewModel() {

    val searchQuery = MutableStateFlow("")
    val sortOption = MutableStateFlow(SortOption.MODIFIED)
    val tagFilter = MutableStateFlow<String?>(null)

    private val _fetchState = MutableStateFlow<FetchState>(FetchState.Idle)
    val fetchState: StateFlow<FetchState> = _fetchState.asStateFlow()

    private val _updateState = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val updateState: StateFlow<UpdateState> = _updateState.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<String>()
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    private val _apkImportState = MutableStateFlow<ApkImportState>(ApkImportState.Idle)
    val apkImportState: StateFlow<ApkImportState> = _apkImportState.asStateFlow()

    private val _backupState = MutableStateFlow<BackupState>(BackupState.Idle)
    val backupState: StateFlow<BackupState> = _backupState.asStateFlow()

    val allApps: StateFlow<List<AppEntry>> = repository.getAllAppsSortedByModified()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val apps: StateFlow<AppUiState> = combine(
        searchQuery,
        sortOption,
        tagFilter
    ) { query, sort, tag ->
        Triple(query, sort, tag)
    }.flatMapLatest { (query, sort, tag) ->
        val flow = if (query.isBlank()) {
            when (sort) {
                SortOption.NAME -> repository.getAllAppsSortedByName()
                SortOption.DATE -> repository.getAllAppsSortedByDate()
                SortOption.MODIFIED -> repository.getAllAppsSortedByModified()
            }
        } else {
            repository.searchApps(query)
        }
        flow.map { apps ->
            val filtered = if (tag != null) {
                apps.filter { app ->
                    JsonUtils.stringToTags(app.tags).any { it.equals(tag, ignoreCase = true) }
                }
            } else apps
            AppUiState(apps = filtered)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppUiState())

    fun search(query: String) {
        searchQuery.value = query
    }

    fun setSortOption(option: SortOption) {
        sortOption.value = option
    }

    fun setTagFilter(tag: String?) {
        tagFilter.value = tag
    }

    fun insertApp(app: AppEntry) {
        viewModelScope.launch {
            repository.insertApp(app)
        }
    }

    fun updateApp(app: AppEntry) {
        viewModelScope.launch {
            repository.updateApp(app)
        }
    }

    fun deleteApp(app: AppEntry) {
        viewModelScope.launch {
            repository.deleteApp(app)
            _snackbarMessage.emit("${app.name} deleted")
        }
    }

    fun deleteAppById(id: String) {
        viewModelScope.launch {
            repository.deleteAppById(id)
        }
    }

    fun fetchFromGitHub(url: String) {
        viewModelScope.launch {
            _fetchState.value = FetchState.Loading
            val result = repository.fetchFromGitHub(url)
            result.fold(
                onSuccess = { data -> _fetchState.value = FetchState.Success(data) },
                onFailure = { e -> _fetchState.value = FetchState.Error(e.message ?: "Unknown error") }
            )
        }
    }

    fun resetFetchState() {
        _fetchState.value = FetchState.Idle
    }

    fun resetUpdateState() {
        _updateState.value = UpdateState.Idle
    }

    fun updateFromGitHub(appId: String) {
        viewModelScope.launch {
            _updateState.value = UpdateState.Loading
            val currentEntry = repository.getAppById(appId)
            if (currentEntry == null) {
                _updateState.value = UpdateState.Error("Entry not found")
                return@launch
            }

            val historySnapshot = AppEntryHistory(
                appEntryId = appId,
                name = currentEntry.name,
                description = currentEntry.description,
                githubUrl = currentEntry.githubUrl,
                readmeContent = currentEntry.readmeContent,
                notes = currentEntry.notes,
                iconPath = currentEntry.iconPath,
                owner = currentEntry.owner,
                repoName = currentEntry.repoName,
                defaultBranch = currentEntry.defaultBranch,
                stars = currentEntry.stars,
                forks = currentEntry.forks,
                language = currentEntry.language,
                topics = currentEntry.topics,
                tags = currentEntry.tags,
                commitId = currentEntry.commitId,
                buildDate = currentEntry.buildDate,
                snapshotAt = System.currentTimeMillis()
            )
            repository.insertHistory(historySnapshot)

            val result = repository.fetchFromGitHub(currentEntry.githubUrl)
            result.fold(
                onSuccess = { data ->
                    val updatedEntry = currentEntry.copy(
                        name = data.name,
                        description = data.description,
                        readmeContent = data.readme,
                        owner = data.owner,
                        repoName = data.repoName,
                        defaultBranch = data.defaultBranch,
                        stars = data.stars,
                        forks = data.forks,
                        language = data.language,
                        topics = JsonUtils.topicsToString(data.topics),
                        commitId = data.commitId,
                        buildDate = data.latestCommitDate ?: currentEntry.buildDate,
                        lastModified = System.currentTimeMillis()
                    )
                    repository.updateApp(updatedEntry)
                    _updateState.value = UpdateState.Success
                    _snackbarMessage.emit("Updated from latest GitHub commit")
                },
                onFailure = { e ->
                    _updateState.value = UpdateState.Error(e.message ?: "Update failed")
                    _snackbarMessage.emit("Update failed: ${e.message}")
                }
            )
        }
    }

    suspend fun getAppById(id: String): AppEntry? = repository.getAppById(id)

    suspend fun saveImageFromUri(uri: Uri): String? = repository.saveImageFromUri(uri)

    fun getGithubToken(): String? = securePreferences.getGithubToken()

    fun hasGithubToken(): Boolean = securePreferences.hasGithubToken()

    fun saveGithubToken(token: String?) {
        securePreferences.setGithubToken(token)
        viewModelScope.launch {
            _snackbarMessage.emit(
                if (token.isNullOrBlank()) "GitHub token removed" else "GitHub token saved"
            )
        }
    }

    fun exportApps(): String {
        val apps = this.apps.value.apps
        return JsonUtils.exportToJson(apps)
    }

    suspend fun exportAppsWithHistory(): String {
        val apps = this.allApps.value
        val historyMap = mutableMapOf<String, List<AppEntryHistory>>()
        for (app in apps) {
            historyMap[app.id] = repository.getHistoryForApp(app.id).first()
        }
        return JsonUtils.exportToJson(apps, historyMap)
    }

    fun importApps(json: String) {
        viewModelScope.launch {
            val imported = JsonUtils.importFromJson(json)
            if (imported == null) {
                _snackbarMessage.emit("Failed to parse JSON")
                return@launch
            }
            val historyMap = JsonUtils.importHistoryFromJson(json)
            var count = 0
            for (app in imported) {
                val existing = repository.getAppById(app.id)
                if (existing == null) {
                    val newId = UUID.randomUUID().toString()
                    repository.insertApp(app.copy(id = newId))
                    historyMap[app.id]?.forEach { h ->
                        repository.insertHistory(h.copy(id = UUID.randomUUID().toString(), appEntryId = newId))
                    }
                    count++
                }
            }
            _snackbarMessage.emit("Imported $count entries")
        }
    }

    fun getVersionsForApp(appEntryId: String): Flow<List<ApkVersion>> =
        repository.getVersionsForApp(appEntryId)

    fun getHistoryForApp(appEntryId: String): Flow<List<AppEntryHistory>> =
        repository.getHistoryForApp(appEntryId)

    fun importApkFile(uri: Uri, appEntryId: String) {
        viewModelScope.launch {
            _apkImportState.value = ApkImportState.Loading
            val version = repository.importApkFromUri(uri, appEntryId)
            if (version != null) {
                repository.insertApkVersion(version)
                _apkImportState.value = ApkImportState.Success(version)
                _snackbarMessage.emit("APK added: ${version.apkLabel ?: version.versionName}")
            } else {
                _apkImportState.value = ApkImportState.Error("Failed to import APK")
                _snackbarMessage.emit("Failed to import APK file")
            }
        }
    }

    fun importApkFromInstalledApp(info: InstalledAppInfo, appEntryId: String) {
        viewModelScope.launch {
            _apkImportState.value = ApkImportState.Loading
            val version = repository.importApkFromInstalled(info, appEntryId)
            if (version != null) {
                repository.insertApkVersion(version)
                _apkImportState.value = ApkImportState.Success(version)
                _snackbarMessage.emit("APK added: ${info.label} v${info.versionName}")
            } else {
                _apkImportState.value = ApkImportState.Error("Failed to copy APK")
                _snackbarMessage.emit("Could not copy APK — the file may be split or restricted")
            }
        }
    }

    fun loadInstalledApps(onResult: (List<InstalledAppInfo>) -> Unit) {
        viewModelScope.launch {
            val apps = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                repository.getInstalledApps()
            }
            onResult(apps)
        }
    }

    fun updateApkVersion(version: ApkVersion) {
        viewModelScope.launch {
            repository.updateApkVersion(version)
        }
    }

    fun deleteApkVersion(version: ApkVersion) {
        viewModelScope.launch {
            repository.deleteApkVersion(version)
            _snackbarMessage.emit("Version deleted")
        }
    }

    fun getShareApkIntent(version: ApkVersion): Intent? =
        repository.getApkManager().shareApk(version)

    fun getInstallApkIntent(version: ApkVersion): Intent? =
        repository.getApkManager().installApk(version)

    fun formatFileSize(bytes: Long): String =
        repository.getApkManager().formatFileSize(bytes)

    fun resetApkImportState() {
        _apkImportState.value = ApkImportState.Idle
    }

    fun deleteHistoryEntry(history: AppEntryHistory) {
        viewModelScope.launch {
            repository.deleteHistory(history)
        }
    }

    fun exportPortfolio(context: Context, uri: Uri) {
        viewModelScope.launch {
            _backupState.value = BackupState.Working
            try {
                PortfolioBackup.export(context, uri, repository)
                _backupState.value = BackupState.Success("Backup saved successfully.")
            } catch (e: Exception) {
                _backupState.value = BackupState.Error("Export failed: ${e.message}")
            }
        }
    }

    fun importPortfolio(context: Context, uri: Uri) {
        viewModelScope.launch {
            _backupState.value = BackupState.Working
            try {
                val count = PortfolioBackup.import(context, uri, repository)
                _backupState.value = BackupState.Success("Restored $count entries successfully.")
            } catch (e: Exception) {
                _backupState.value = BackupState.Error("Import failed: ${e.message}")
            }
        }
    }

    fun resetBackupState() {
        _backupState.value = BackupState.Idle
    }
}

sealed class FetchState {
    object Idle : FetchState()
    object Loading : FetchState()
    data class Success(val data: FetchedData) : FetchState()
    data class Error(val message: String) : FetchState()
}

sealed class UpdateState {
    object Idle : UpdateState()
    object Loading : UpdateState()
    object Success : UpdateState()
    data class Error(val message: String) : UpdateState()
}

sealed class ApkImportState {
    object Idle : ApkImportState()
    object Loading : ApkImportState()
    data class Success(val version: ApkVersion) : ApkImportState()
    data class Error(val message: String) : ApkImportState()
}

sealed class BackupState {
    object Idle : BackupState()
    object Working : BackupState()
    data class Success(val message: String) : BackupState()
    data class Error(val message: String) : BackupState()
}
