package com.apkportfolio.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.apkportfolio.app.data.local.AppEntry
import com.apkportfolio.app.data.remote.GitHubTreeItem
import com.apkportfolio.app.data.repository.AppRepository
import com.apkportfolio.app.utils.SecurePreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Base64
import javax.inject.Inject

data class ExplorerUiState(
    val isLoadingTree: Boolean = false,
    val treeItems: List<GitHubTreeItem> = emptyList(),
    val isTruncated: Boolean = false,
    val treeError: String? = null,
    val currentPath: List<String> = emptyList(),
    val selectedFile: SelectedFileState? = null,
    val appEntry: AppEntry? = null
)

data class SelectedFileState(
    val path: String,
    val sha: String,
    val name: String,
    val size: Long,
    val isLoading: Boolean = false,
    val content: String? = null,
    val isBase64: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class SourceCodeViewModel @Inject constructor(
    private val repository: AppRepository,
    private val securePreferences: SecurePreferences
) : ViewModel() {

    private val _state = MutableStateFlow(ExplorerUiState())
    val state: StateFlow<ExplorerUiState> = _state.asStateFlow()

    fun loadForApp(appId: String) {
        viewModelScope.launch {
            val entry = repository.getAppById(appId) ?: return@launch
            _state.value = _state.value.copy(appEntry = entry)
            loadTree(entry)
        }
    }

    private suspend fun loadTree(entry: AppEntry) {
        val owner = entry.owner ?: return
        val repo = entry.repoName ?: return
        val branch = entry.defaultBranch ?: "main"
        val token = securePreferences.getGithubToken()?.let { "token $it" }

        _state.value = _state.value.copy(isLoadingTree = true, treeError = null)
        try {
            val treeResponse = repository.getTree(owner, repo, branch, token)
            _state.value = _state.value.copy(
                isLoadingTree = false,
                treeItems = treeResponse.tree,
                isTruncated = treeResponse.truncated
            )
        } catch (e: Exception) {
            _state.value = _state.value.copy(
                isLoadingTree = false,
                treeError = e.message ?: "Failed to load repository tree"
            )
        }
    }

    fun navigateToFolder(folderName: String) {
        val newPath = _state.value.currentPath + folderName
        _state.value = _state.value.copy(currentPath = newPath, selectedFile = null)
    }

    fun navigateUp() {
        val current = _state.value
        if (current.selectedFile != null) {
            _state.value = current.copy(selectedFile = null)
            return
        }
        if (current.currentPath.isNotEmpty()) {
            _state.value = current.copy(currentPath = current.currentPath.dropLast(1))
        }
    }

    fun navigateToPathSegment(index: Int) {
        val newPath = _state.value.currentPath.take(index + 1)
        _state.value = _state.value.copy(currentPath = newPath, selectedFile = null)
    }

    fun navigateToRoot() {
        _state.value = _state.value.copy(currentPath = emptyList(), selectedFile = null)
    }

    fun isAtRoot(): Boolean {
        return _state.value.currentPath.isEmpty() && _state.value.selectedFile == null
    }

    fun openFile(item: GitHubTreeItem) {
        val entry = _state.value.appEntry ?: return
        val owner = entry.owner ?: return
        val repo = entry.repoName ?: return
        val token = securePreferences.getGithubToken()?.let { "token $it" }
        val name = item.path.substringAfterLast("/")

        _state.value = _state.value.copy(
            selectedFile = SelectedFileState(
                path = item.path,
                sha = item.sha,
                name = name,
                size = item.size ?: 0L,
                isLoading = true
            )
        )

        if (isBinaryExtension(name)) {
            _state.value = _state.value.copy(
                selectedFile = _state.value.selectedFile?.copy(
                    isLoading = false,
                    content = null,
                    isBase64 = false
                )
            )
            return
        }

        viewModelScope.launch {
            try {
                val blob = repository.getBlob(owner, repo, item.sha, token)
                val decodedContent = if (blob.encoding == "base64") {
                    try {
                        val cleaned = blob.content.replace("\n", "").replace("\r", "")
                        val bytes = Base64.getDecoder().decode(cleaned)
                        if (bytes.containsNullByte()) {
                            null
                        } else {
                            String(bytes, Charsets.UTF_8)
                        }
                    } catch (e: Exception) {
                        null
                    }
                } else {
                    blob.content
                }

                _state.value = _state.value.copy(
                    selectedFile = _state.value.selectedFile?.copy(
                        isLoading = false,
                        content = decodedContent,
                        isBase64 = decodedContent == null,
                        error = null
                    )
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    selectedFile = _state.value.selectedFile?.copy(
                        isLoading = false,
                        error = e.message ?: "Failed to load file"
                    )
                )
            }
        }
    }

    fun closeFile() {
        _state.value = _state.value.copy(selectedFile = null)
    }

    fun getItemsForCurrentPath(): List<GitHubTreeItem> {
        val currentPath = _state.value.currentPath
        val prefix = if (currentPath.isEmpty()) "" else currentPath.joinToString("/") + "/"
        val items = _state.value.treeItems

        return items
            .filter { item ->
                if (prefix.isEmpty()) {
                    !item.path.contains("/")
                } else {
                    item.path.startsWith(prefix) && !item.path.removePrefix(prefix).contains("/")
                }
            }
            .sortedWith(compareBy({ it.type != "tree" }, { it.path.substringAfterLast("/") }))
    }

    fun getRawUrl(path: String): String {
        val entry = _state.value.appEntry ?: return ""
        val owner = entry.owner ?: return ""
        val repo = entry.repoName ?: return ""
        val branch = entry.defaultBranch ?: "main"
        return "https://raw.githubusercontent.com/$owner/$repo/$branch/$path"
    }

    fun retry() {
        val entry = _state.value.appEntry ?: return
        viewModelScope.launch { loadTree(entry) }
    }

    private fun isBinaryExtension(name: String): Boolean {
        val ext = name.substringAfterLast(".").lowercase()
        return ext in setOf(
            "apk", "jar", "aar", "zip", "tar", "gz", "7z", "rar",
            "exe", "dll", "so", "dylib",
            "class", "dex", "odex",
            "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx",
            "mp3", "mp4", "wav", "flac", "ogg", "m4a",
            "mov", "avi", "mkv", "webm",
            "ttf", "otf", "woff", "woff2",
            "bin", "dat", "db", "sqlite"
        )
    }

    private fun ByteArray.containsNullByte(): Boolean {
        for (b in this) {
            if (b == 0.toByte()) return true
        }
        return false
    }
}
