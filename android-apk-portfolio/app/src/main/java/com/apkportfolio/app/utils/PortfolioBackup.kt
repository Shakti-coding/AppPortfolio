package com.apkportfolio.app.utils

import android.content.Context
import android.net.Uri
import com.apkportfolio.app.data.local.AppEntry
import com.apkportfolio.app.data.local.AppEntryHistory
import com.apkportfolio.app.data.local.ApkVersion
import com.apkportfolio.app.data.repository.AppRepository
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

// ─── JSON data classes ────────────────────────────────────────────────────────

data class PortfolioFileExport(
    val formatVersion: Int = 1,
    val exportedAt: String = "",
    val apps: List<AppBackupEntry> = emptyList()
)

data class AppBackupEntry(
    val id: String,
    val name: String,
    val description: String?,
    val githubUrl: String,
    val readmeContent: String?,
    val iconPath: String?,
    val iconZipPath: String?,
    val notes: String?,
    val lastModified: Long,
    val createdAt: Long,
    val buildDate: Long?,
    val owner: String?,
    val repoName: String?,
    val defaultBranch: String?,
    val stars: Int,
    val forks: Int,
    val language: String?,
    val topics: String?,
    val tags: String?,
    val commitId: String?,
    val versions: List<VersionBackupEntry>,
    val history: List<HistoryBackupEntry>
)

data class VersionBackupEntry(
    val id: String,
    val versionName: String,
    val versionCode: Long,
    val packageName: String?,
    val apkLabel: String?,
    val apkIconBase64: String?,
    val apkZipPath: String?,
    val fileSize: Long,
    val addedAt: Long
)

data class HistoryBackupEntry(
    val id: String,
    val name: String,
    val description: String?,
    val githubUrl: String,
    val readmeContent: String?,
    val notes: String?,
    val iconPath: String?,
    val owner: String?,
    val repoName: String?,
    val defaultBranch: String?,
    val stars: Int,
    val forks: Int,
    val language: String?,
    val topics: String?,
    val tags: String?,
    val commitId: String?,
    val buildDate: Long?,
    val snapshotAt: Long
)

// ─── Backup object ─────────────────────────────────────────────────────────────

object PortfolioBackup {

    private val gson = Gson()
    private val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).also {
        it.timeZone = TimeZone.getTimeZone("UTC")
    }

    /**
     * Export the full portfolio to a .portfolio ZIP archive written to [uri].
     * Includes all app metadata, all APK binary files, all icon files, and all history.
     */
    suspend fun export(context: Context, uri: Uri, repository: AppRepository) {
        withContext(Dispatchers.IO) {
            val allApps = repository.getAllAppsOnce()

            val outputStream = context.contentResolver.openOutputStream(uri)
                ?: throw IOException("Cannot open output stream for URI")

            ZipOutputStream(BufferedOutputStream(outputStream)).use { zip ->
                val appExports = mutableListOf<AppBackupEntry>()

                for (app in allApps) {
                    val versions = repository.getVersionsOnce(app.id)
                    val history = repository.getHistoryOnce(app.id)

                    // ── Pack each APK binary ──────────────────────────────────
                    val versionExports = versions.map { v ->
                        val apkFile = File(v.apkPath)
                        val apkZipPath = if (apkFile.exists()) "apks/${app.id}_${v.id}.apk" else null
                        if (apkZipPath != null) {
                            zip.putNextEntry(ZipEntry(apkZipPath))
                            apkFile.inputStream().buffered().use { it.copyTo(zip) }
                            zip.closeEntry()
                        }
                        VersionBackupEntry(
                            id = v.id,
                            versionName = v.versionName,
                            versionCode = v.versionCode,
                            packageName = v.packageName,
                            apkLabel = v.apkLabel,
                            apkIconBase64 = v.apkIconBase64,
                            apkZipPath = apkZipPath,
                            fileSize = v.fileSize,
                            addedAt = v.addedAt
                        )
                    }

                    // ── Pack portfolio-level icon ─────────────────────────────
                    val iconZipPath = app.iconPath
                        ?.takeIf { it.isNotBlank() }
                        ?.let { File(it) }
                        ?.takeIf { it.exists() }
                        ?.let { iconFile ->
                            val path = "icons/${app.id}_icon.png"
                            zip.putNextEntry(ZipEntry(path))
                            iconFile.inputStream().buffered().use { it.copyTo(zip) }
                            zip.closeEntry()
                            path
                        }

                    // ── Pack history snapshots ────────────────────────────────
                    val historyExports = history.map { h ->
                        HistoryBackupEntry(
                            id = h.id,
                            name = h.name,
                            description = h.description,
                            githubUrl = h.githubUrl,
                            readmeContent = h.readmeContent,
                            notes = h.notes,
                            iconPath = h.iconPath,
                            owner = h.owner,
                            repoName = h.repoName,
                            defaultBranch = h.defaultBranch,
                            stars = h.stars,
                            forks = h.forks,
                            language = h.language,
                            topics = h.topics,
                            tags = h.tags,
                            commitId = h.commitId,
                            buildDate = h.buildDate,
                            snapshotAt = h.snapshotAt
                        )
                    }

                    appExports.add(
                        AppBackupEntry(
                            id = app.id,
                            name = app.name,
                            description = app.description,
                            githubUrl = app.githubUrl,
                            readmeContent = app.readmeContent,
                            iconPath = app.iconPath,
                            iconZipPath = iconZipPath,
                            notes = app.notes,
                            lastModified = app.lastModified,
                            createdAt = app.createdAt,
                            buildDate = app.buildDate,
                            owner = app.owner,
                            repoName = app.repoName,
                            defaultBranch = app.defaultBranch,
                            stars = app.stars,
                            forks = app.forks,
                            language = app.language,
                            topics = app.topics,
                            tags = app.tags,
                            commitId = app.commitId,
                            versions = versionExports,
                            history = historyExports
                        )
                    )
                }

                // ── Write portfolio.json ──────────────────────────────────────
                val portfolioExport = PortfolioFileExport(
                    formatVersion = 1,
                    exportedAt = isoFormat.format(Date()),
                    apps = appExports
                )
                zip.putNextEntry(ZipEntry("portfolio.json"))
                zip.write(gson.toJson(portfolioExport).toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
        }
    }

    /**
     * Import a full portfolio from a .portfolio ZIP archive at [uri].
     * Restores all app entries, APK files, icons, and history exactly as they were.
     */
    suspend fun import(context: Context, uri: Uri, repository: AppRepository): Int {
        return withContext(Dispatchers.IO) {
            val inputStream = context.contentResolver.openInputStream(uri)
                ?: throw IOException("Cannot open input stream for URI")

            // First pass: collect all files from the ZIP
            var portfolioJson: String? = null
            val tempFiles = mutableMapOf<String, File>() // zipPath → temp file

            ZipInputStream(BufferedInputStream(inputStream)).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    when {
                        entry.name == "portfolio.json" -> {
                            portfolioJson = zip.readBytes().toString(Charsets.UTF_8)
                        }
                        entry.name.startsWith("apks/") || entry.name.startsWith("icons/") -> {
                            val tmp = File(
                                context.cacheDir,
                                "portfolio_import_${System.nanoTime()}_${File(entry.name).name}"
                            )
                            FileOutputStream(tmp).buffered().use { out -> zip.copyTo(out) }
                            tempFiles[entry.name] = tmp
                        }
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }

            val json = portfolioJson
                ?: throw IOException("Invalid .portfolio file: portfolio.json not found")

            val export = gson.fromJson(json, PortfolioFileExport::class.java)
            var restoredCount = 0

            try {
                for (appExport in export.apps) {

                    // ── Restore portfolio icon ────────────────────────────────
                    var iconPath = appExport.iconPath
                    val iconZipPath = appExport.iconZipPath
                    if (!iconZipPath.isNullOrBlank() && tempFiles.containsKey(iconZipPath)) {
                        val destDir = File(context.filesDir, "icons").also { it.mkdirs() }
                        val dest = File(destDir, "${appExport.id}_icon.png")
                        tempFiles[iconZipPath]!!.copyTo(dest, overwrite = true)
                        iconPath = dest.absolutePath
                    }

                    // ── Restore app entry ─────────────────────────────────────
                    val appEntry = AppEntry(
                        id = appExport.id,
                        name = appExport.name,
                        description = appExport.description,
                        githubUrl = appExport.githubUrl,
                        readmeContent = appExport.readmeContent,
                        iconPath = iconPath,
                        notes = appExport.notes,
                        lastModified = appExport.lastModified,
                        createdAt = appExport.createdAt,
                        buildDate = appExport.buildDate,
                        owner = appExport.owner,
                        repoName = appExport.repoName,
                        defaultBranch = appExport.defaultBranch,
                        stars = appExport.stars,
                        forks = appExport.forks,
                        language = appExport.language,
                        topics = appExport.topics,
                        tags = appExport.tags,
                        commitId = appExport.commitId
                    )
                    repository.insertApp(appEntry)
                    restoredCount++

                    // ── Restore APK versions ──────────────────────────────────
                    for (vExport in appExport.versions) {
                        val apkZipPath = vExport.apkZipPath
                        var apkPath = ""
                        if (!apkZipPath.isNullOrBlank() && tempFiles.containsKey(apkZipPath)) {
                            val apkDir = File(context.filesDir, "apks/${appExport.id}").also { it.mkdirs() }
                            val dest = File(apkDir, "${vExport.id}.apk")
                            tempFiles[apkZipPath]!!.copyTo(dest, overwrite = true)
                            apkPath = dest.absolutePath
                        }
                        val version = ApkVersion(
                            id = vExport.id,
                            appEntryId = appExport.id,
                            versionName = vExport.versionName,
                            versionCode = vExport.versionCode,
                            packageName = vExport.packageName,
                            apkPath = apkPath,
                            fileSize = vExport.fileSize,
                            apkLabel = vExport.apkLabel,
                            apkIconBase64 = vExport.apkIconBase64,
                            addedAt = vExport.addedAt
                        )
                        repository.insertApkVersion(version)
                    }

                    // ── Restore history snapshots ─────────────────────────────
                    for (hExport in appExport.history) {
                        val history = AppEntryHistory(
                            id = hExport.id,
                            appEntryId = appExport.id,
                            name = hExport.name,
                            description = hExport.description,
                            githubUrl = hExport.githubUrl,
                            readmeContent = hExport.readmeContent,
                            notes = hExport.notes,
                            iconPath = hExport.iconPath,
                            owner = hExport.owner,
                            repoName = hExport.repoName,
                            defaultBranch = hExport.defaultBranch,
                            stars = hExport.stars,
                            forks = hExport.forks,
                            language = hExport.language,
                            topics = hExport.topics,
                            tags = hExport.tags,
                            commitId = hExport.commitId,
                            buildDate = hExport.buildDate,
                            snapshotAt = hExport.snapshotAt
                        )
                        repository.insertHistory(history)
                    }
                }
            } finally {
                // Clean up temp files regardless of success/failure
                tempFiles.values.forEach { it.delete() }
            }

            restoredCount
        }
    }
}
