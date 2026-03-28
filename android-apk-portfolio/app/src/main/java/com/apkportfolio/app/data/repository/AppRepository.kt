package com.apkportfolio.app.data.repository

import android.content.Context
import android.net.Uri
import com.apkportfolio.app.data.local.AppDao
import com.apkportfolio.app.data.local.AppEntry
import com.apkportfolio.app.data.local.AppEntryHistory
import com.apkportfolio.app.data.local.AppEntryHistoryDao
import com.apkportfolio.app.data.local.ApkVersion
import com.apkportfolio.app.data.local.ApkVersionDao
import com.apkportfolio.app.data.remote.FetchedData
import com.apkportfolio.app.data.remote.GitHubApi
import com.apkportfolio.app.utils.ApkManager
import com.apkportfolio.app.utils.InstalledAppInfo
import com.apkportfolio.app.utils.SecurePreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.io.File
import java.io.FileOutputStream
import java.util.Base64
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppRepository @Inject constructor(
    private val dao: AppDao,
    private val apkVersionDao: ApkVersionDao,
    private val historyDao: AppEntryHistoryDao,
    private val api: GitHubApi,
    private val securePreferences: SecurePreferences,
    private val apkManager: ApkManager,
    @ApplicationContext private val context: Context
) {
    fun getAllApps(): Flow<List<AppEntry>> = dao.getAllApps()

    fun searchApps(query: String): Flow<List<AppEntry>> = dao.searchApps(query)

    fun getAllAppsSortedByName(): Flow<List<AppEntry>> = dao.getAllAppsSortedByName()

    fun getAllAppsSortedByDate(): Flow<List<AppEntry>> = dao.getAllAppsSortedByDate()

    fun getAllAppsSortedByModified(): Flow<List<AppEntry>> = dao.getAllAppsSortedByModified()

    suspend fun getAppById(id: String): AppEntry? = dao.getAppById(id)

    suspend fun insertApp(app: AppEntry) = dao.insert(app)

    suspend fun updateApp(app: AppEntry) = dao.update(app.copy(lastModified = System.currentTimeMillis()))

    suspend fun deleteApp(app: AppEntry) = dao.delete(app)

    suspend fun deleteAppById(id: String) = dao.deleteById(id)

    fun getVersionsForApp(appEntryId: String): Flow<List<ApkVersion>> =
        apkVersionDao.getVersionsForApp(appEntryId)

    suspend fun insertApkVersion(version: ApkVersion) = apkVersionDao.insert(version)

    suspend fun updateApkVersion(version: ApkVersion) = apkVersionDao.update(version)

    suspend fun deleteApkVersion(version: ApkVersion) {
        apkManager.deleteApkFile(version)
        apkVersionDao.delete(version)
    }

    fun getHistoryForApp(appEntryId: String): Flow<List<AppEntryHistory>> =
        historyDao.getHistoryForApp(appEntryId)

    suspend fun insertHistory(history: AppEntryHistory) = historyDao.insert(history)

    suspend fun deleteHistory(history: AppEntryHistory) = historyDao.delete(history)

    suspend fun countHistoryForApp(appEntryId: String): Int = historyDao.countForApp(appEntryId)

    suspend fun getAllAppsOnce(): List<AppEntry> = dao.getAllAppsSortedByModified().first()

    suspend fun getVersionsOnce(appEntryId: String): List<ApkVersion> =
        apkVersionDao.getAllForApp(appEntryId)

    suspend fun getHistoryOnce(appEntryId: String): List<AppEntryHistory> =
        historyDao.getAllForApp(appEntryId)

    suspend fun importApkFromUri(uri: Uri, appEntryId: String): ApkVersion? {
        val copiedFile = apkManager.copyApkToStorage(uri, appEntryId) ?: return null
        val metadata = apkManager.extractMetadata(copiedFile)
        return ApkVersion(
            appEntryId = appEntryId,
            versionName = metadata?.versionName ?: "1.0",
            versionCode = metadata?.versionCode ?: 0,
            packageName = metadata?.packageName,
            apkPath = copiedFile.absolutePath,
            fileSize = copiedFile.length(),
            apkLabel = metadata?.label,
            apkIconBase64 = metadata?.iconBase64
        )
    }

    suspend fun importApkFromInstalled(info: InstalledAppInfo, appEntryId: String): ApkVersion? {
        val copiedFile = apkManager.copyApkFromInstalled(info.sourceApkPath, appEntryId) ?: return null
        return ApkVersion(
            appEntryId = appEntryId,
            versionName = info.versionName,
            versionCode = info.versionCode,
            packageName = info.packageName,
            apkPath = copiedFile.absolutePath,
            fileSize = copiedFile.length(),
            apkLabel = info.label,
            apkIconBase64 = info.iconBase64
        )
    }

    fun getInstalledApps(): List<InstalledAppInfo> = apkManager.getInstalledApps()

    fun getApkManager(): ApkManager = apkManager

    suspend fun getTree(owner: String, repo: String, branch: String, token: String?) =
        api.getTree(owner, repo, branch, 1, token)

    suspend fun getBlob(owner: String, repo: String, sha: String, token: String?) =
        api.getBlob(owner, repo, sha, token)

    suspend fun fetchFromGitHub(githubUrl: String): Result<FetchedData> {
        return try {
            val (owner, repo) = parseGitHubUrl(githubUrl)
                ?: return Result.failure(IllegalArgumentException("Invalid GitHub URL: $githubUrl"))

            val token = securePreferences.getGithubToken()?.let { "token $it" }

            val repoData = api.getRepo(owner, repo, token)

            val readme = try {
                val readmeResponse = api.getReadme(owner, repo, token)
                if (readmeResponse.encoding == "base64") {
                    val cleaned = readmeResponse.content.replace("\n", "")
                    String(Base64.getDecoder().decode(cleaned))
                } else {
                    readmeResponse.content
                }
            } catch (e: Exception) {
                null
            }

            var latestCommitDate: Long? = null
            var latestCommitSha: String? = null
            try {
                val commits = api.getLatestCommit(owner, repo, 1, token)
                val firstCommit = commits.firstOrNull()
                latestCommitSha = firstCommit?.sha
                val dateStr = firstCommit?.commit?.committer?.date
                    ?: firstCommit?.commit?.author?.date
                latestCommitDate = dateStr?.let { parseIsoDate(it) }
            } catch (e: Exception) {
                // ignore
            }

            Result.success(
                FetchedData(
                    name = repoData.name,
                    description = repoData.description,
                    avatarUrl = repoData.owner.avatarUrl,
                    readme = readme,
                    latestCommitDate = latestCommitDate,
                    owner = repoData.owner.login,
                    repoName = repoData.name,
                    defaultBranch = repoData.defaultBranch,
                    githubUrl = repoData.htmlUrl,
                    stars = repoData.stars,
                    forks = repoData.forks,
                    language = repoData.language,
                    topics = repoData.topics,
                    commitId = latestCommitSha
                )
            )
        } catch (e: retrofit2.HttpException) {
            when (e.code()) {
                404 -> Result.failure(Exception("Repository not found. Please check the URL."))
                403 -> Result.failure(Exception("GitHub API rate limit exceeded. Add a Personal Access Token in Settings."))
                401 -> Result.failure(Exception("Invalid GitHub token. Please check your token in Settings."))
                else -> Result.failure(Exception("GitHub API error: ${e.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Network error: ${e.localizedMessage}"))
        }
    }

    suspend fun saveImageFromUri(uri: Uri): String? {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri) ?: return null
            val fileName = "icon_${System.currentTimeMillis()}.jpg"
            val file = File(context.filesDir, fileName)
            FileOutputStream(file).use { output ->
                inputStream.copyTo(output)
            }
            file.absolutePath
        } catch (e: Exception) {
            null
        }
    }

    private fun parseGitHubUrl(url: String): Pair<String, String>? {
        val patterns = listOf(
            Regex("github\\.com[/:]([^/]+)/([^/\\.]+)"),
        )
        for (pattern in patterns) {
            val match = pattern.find(url)
            if (match != null) {
                val owner = match.groupValues[1]
                val repo = match.groupValues[2].removeSuffix(".git")
                if (owner.isNotBlank() && repo.isNotBlank()) {
                    return Pair(owner, repo)
                }
            }
        }
        return null
    }

    private fun parseIsoDate(dateStr: String): Long? {
        return try {
            java.time.Instant.parse(dateStr).toEpochMilli()
        } catch (e: Exception) {
            null
        }
    }
}
