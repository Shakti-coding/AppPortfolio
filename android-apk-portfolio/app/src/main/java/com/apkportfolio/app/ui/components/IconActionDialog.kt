package com.apkportfolio.app.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.URL

/**
 * Dialog offering "Save to Folder" (system folder picker) and "Share / Download" for an app icon.
 *
 * Provide either [iconPath] (file path or http URL) OR [iconBase64] (PNG/JPEG Base64 string).
 */
@Composable
fun IconActionDialog(
    appName: String,
    iconPath: String? = null,
    iconBase64: String? = null,
    onDismiss: () -> Unit
) {
    val hasSource = !iconPath.isNullOrBlank() || !iconBase64.isNullOrBlank()
    if (!hasSource) {
        onDismiss()
        return
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isBusy by remember { mutableStateOf(false) }
    var resultMessage by remember { mutableStateOf<String?>(null) }

    val safeName = remember(appName) {
        appName.replace(Regex("[^a-zA-Z0-9_]"), "_") + "_icon.png"
    }

    var pendingBytes by remember { mutableStateOf<ByteArray?>(null) }

    val savePickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        val bytes = pendingBytes
        if (uri != null && bytes != null) {
            scope.launch(Dispatchers.IO) {
                try {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(bytes)
                    }
                    withContext(Dispatchers.Main) {
                        resultMessage = "Icon saved successfully."
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        resultMessage = "Failed to save icon."
                    }
                }
            }
        } else if (uri == null) {
            isBusy = false
        }
    }

    if (resultMessage != null) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Done") },
            text = { Text(resultMessage!!) },
            confirmButton = {
                TextButton(onClick = onDismiss) { Text("OK") }
            }
        )
        return
    }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = { Text("App Icon", fontWeight = FontWeight.SemiBold) },
        text = {
            if (isBusy) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(32.dp))
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            isBusy = true
                            scope.launch {
                                val bytes = resolveToBytes(context, iconPath, iconBase64)
                                if (bytes != null) {
                                    pendingBytes = bytes
                                    savePickerLauncher.launch(safeName)
                                } else {
                                    isBusy = false
                                    resultMessage = "Failed to load icon."
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.FolderOpen, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Save to Folder")
                    }
                    OutlinedButton(
                        onClick = {
                            isBusy = true
                            scope.launch {
                                shareIcon(context, iconPath, iconBase64, appName)
                                isBusy = false
                                onDismiss()
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Share / Download")
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            if (!isBusy) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}

private suspend fun resolveToBytes(
    context: Context,
    iconPath: String?,
    iconBase64: String?
): ByteArray? = withContext(Dispatchers.IO) {
    try {
        when {
            !iconBase64.isNullOrBlank() -> {
                val raw = Base64.decode(iconBase64, Base64.DEFAULT)
                val bitmap = BitmapFactory.decodeByteArray(raw, 0, raw.size)
                    ?: return@withContext null
                val out = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                out.toByteArray()
            }
            !iconPath.isNullOrBlank() && iconPath.startsWith("http") -> {
                URL(iconPath).openStream().use { it.readBytes() }
            }
            !iconPath.isNullOrBlank() -> {
                val src = File(iconPath)
                if (!src.exists()) null else src.readBytes()
            }
            else -> null
        }
    } catch (e: Exception) {
        null
    }
}

private suspend fun shareIcon(
    context: Context,
    iconPath: String?,
    iconBase64: String?,
    appName: String
) = withContext(Dispatchers.IO) {
    try {
        val bytes = resolveToBytes(context, iconPath, iconBase64) ?: return@withContext
        val safeName = appName.replace(Regex("[^a-zA-Z0-9_]"), "_")
        val cacheFile = File(context.cacheDir, "${safeName}_icon.png")
        cacheFile.writeBytes(bytes)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", cacheFile)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Share Icon").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    } catch (_: Exception) {}
}
