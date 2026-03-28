package com.apkportfolio.app.utils

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import com.apkportfolio.app.data.local.ApkVersion
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Base64
import javax.inject.Inject
import javax.inject.Singleton

data class ApkMetadata(
    val label: String,
    val packageName: String,
    val versionName: String,
    val versionCode: Long,
    val iconBase64: String?,
    val fileSize: Long
)

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val versionName: String,
    val versionCode: Long,
    val iconBase64: String?,
    val sourceApkPath: String,
    val fileSize: Long,
    val isSystemApp: Boolean = false
)

@Singleton
class ApkManager @Inject constructor(
    @ApplicationContext private val context: Context
) {

    fun copyApkToStorage(uri: Uri, appEntryId: String): File? {
        return try {
            val apkDir = File(context.filesDir, "apks/$appEntryId").also { it.mkdirs() }
            val fileName = "version_${System.currentTimeMillis()}.apk"
            val dest = File(apkDir, fileName)
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { output ->
                    input.copyTo(output)
                }
            }
            dest
        } catch (e: Exception) {
            null
        }
    }

    fun copyApkFromInstalled(sourceApkPath: String, appEntryId: String): File? {
        return try {
            val source = File(sourceApkPath)
            if (!source.exists() || !source.canRead()) return null
            val apkDir = File(context.filesDir, "apks/$appEntryId").also { it.mkdirs() }
            val fileName = "version_${System.currentTimeMillis()}.apk"
            val dest = File(apkDir, fileName)
            source.copyTo(dest, overwrite = true)
            dest
        } catch (e: Exception) {
            null
        }
    }

    fun extractMetadata(apkFile: File): ApkMetadata? {
        return try {
            val pm = context.packageManager
            val flags = PackageManager.GET_META_DATA
            val pi = pm.getPackageArchiveInfo(apkFile.absolutePath, flags) ?: return null
            pi.applicationInfo?.sourceDir = apkFile.absolutePath
            pi.applicationInfo?.publicSourceDir = apkFile.absolutePath

            val label = pi.applicationInfo?.let { pm.getApplicationLabel(it).toString() }
                ?: pi.packageName ?: "Unknown"
            val iconDrawable = pi.applicationInfo?.let {
                try { pm.getApplicationIcon(it) } catch (e: Exception) { null }
            }
            val iconBase64 = iconDrawable?.let { drawableToBase64(it) }

            val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pi.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                pi.versionCode.toLong()
            }

            ApkMetadata(
                label = label,
                packageName = pi.packageName ?: "",
                versionName = pi.versionName ?: "1.0",
                versionCode = versionCode,
                iconBase64 = iconBase64,
                fileSize = apkFile.length()
            )
        } catch (e: Exception) {
            null
        }
    }

    fun getInstalledApps(): List<InstalledAppInfo> {
        return try {
            val pm = context.packageManager
            val packages = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getInstalledPackages(0)
            }
            packages.mapNotNull { pkg ->
                try {
                    val ai: ApplicationInfo = pkg.applicationInfo ?: return@mapNotNull null
                    val sourceFile = File(ai.sourceDir)
                    if (!sourceFile.exists()) return@mapNotNull null
                    val label = pm.getApplicationLabel(ai).toString()
                    val iconDrawable = try { pm.getApplicationIcon(ai) } catch (e: Exception) { null }
                    val iconBase64 = iconDrawable?.let { drawableToBase64(it) }
                    val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        pkg.longVersionCode
                    } else {
                        @Suppress("DEPRECATION")
                        pkg.versionCode.toLong()
                    }
                    InstalledAppInfo(
                        packageName = pkg.packageName ?: return@mapNotNull null,
                        label = label,
                        versionName = pkg.versionName ?: "1.0",
                        versionCode = versionCode,
                        iconBase64 = iconBase64,
                        sourceApkPath = ai.sourceDir,
                        fileSize = sourceFile.length(),
                        isSystemApp = (ai.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                    )
                } catch (e: Exception) { null }
            }.sortedBy { it.label.lowercase() }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun shareApk(apkVersion: ApkVersion): Intent? {
        return try {
            val file = File(apkVersion.apkPath)
            if (!file.exists()) return null
            val authority = "${context.packageName}.provider"
            val uri = FileProvider.getUriForFile(context, authority, file)
            Intent(Intent.ACTION_SEND).apply {
                type = "application/vnd.android.package-archive"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } catch (e: Exception) {
            null
        }
    }

    fun installApk(apkVersion: ApkVersion): Intent? {
        return try {
            val file = File(apkVersion.apkPath)
            if (!file.exists()) return null
            val authority = "${context.packageName}.provider"
            val uri = FileProvider.getUriForFile(context, authority, file)
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } catch (e: Exception) {
            null
        }
    }

    fun deleteApkFile(apkVersion: ApkVersion) {
        try {
            File(apkVersion.apkPath).delete()
        } catch (_: Exception) {}
    }

    fun formatFileSize(bytes: Long): String {
        return when {
            bytes < 1024 -> "$bytes B"
            bytes < 1024 * 1024 -> "${bytes / 1024} KB"
            else -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
        }
    }

    fun drawableToBase64(drawable: Drawable): String? {
        return try {
            val bmp = if (drawable is BitmapDrawable) {
                drawable.bitmap
            } else {
                val bm = Bitmap.createBitmap(
                    drawable.intrinsicWidth.coerceAtLeast(1),
                    drawable.intrinsicHeight.coerceAtLeast(1),
                    Bitmap.Config.ARGB_8888
                )
                val canvas = Canvas(bm)
                drawable.setBounds(0, 0, canvas.width, canvas.height)
                drawable.draw(canvas)
                bm
            }
            val stream = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.PNG, 80, stream)
            Base64.getEncoder().encodeToString(stream.toByteArray())
        } catch (e: Exception) {
            null
        }
    }
}
