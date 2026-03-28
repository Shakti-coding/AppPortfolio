package com.apkportfolio.app.ui.components

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.apkportfolio.app.data.local.ApkVersion
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun ApkVersionCard(
    version: ApkVersion,
    onExport: (ApkVersion) -> Unit,
    onInstall: (ApkVersion) -> Unit,
    onDelete: (ApkVersion) -> Unit,
    onVersionNameChange: (ApkVersion, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var editingVersionName by remember { mutableStateOf(false) }
    var versionNameText by remember(version.versionName) { mutableStateOf(version.versionName) }
    val keyboardController = LocalSoftwareKeyboardController.current
    val dateFormat = remember { SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault()) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showInstallDialog by remember { mutableStateOf(false) }
    var showIconDialog by remember { mutableStateOf(false) }
    val fileExists = remember(version.apkPath) { File(version.apkPath).exists() }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ApkIconDisplay(
                    iconBase64 = version.apkIconBase64,
                    label = version.apkLabel ?: version.versionName,
                    size = 52,
                    onClick = if (!version.apkIconBase64.isNullOrBlank()) {
                        { showIconDialog = true }
                    } else null
                )

                Column(modifier = Modifier.weight(1f)) {
                    val displayLabel = version.apkLabel?.takeIf { it.isNotBlank() }
                        ?: version.packageName?.substringAfterLast(".")
                        ?: "APK"

                    Text(
                        text = displayLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    if (!version.packageName.isNullOrBlank()) {
                        Text(
                            text = version.packageName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }

                if (!fileExists) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Text(
                            "File Missing",
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetaChip(
                    icon = Icons.Default.Label,
                    label = "v${version.versionName}",
                    modifier = Modifier.weight(1f)
                )
                MetaChip(
                    icon = Icons.Default.Info,
                    label = "Code ${version.versionCode}",
                    modifier = Modifier.weight(1f)
                )
                MetaChip(
                    icon = Icons.Default.Storage,
                    label = formatSize(version.fileSize),
                    modifier = Modifier.weight(1f)
                )
            }

            Text(
                text = "Added: ${dateFormat.format(Date(version.addedAt))}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.outline
            )

            AnimatedVisibility(visible = editingVersionName) {
                OutlinedTextField(
                    value = versionNameText,
                    onValueChange = { versionNameText = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Version Label") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = {
                        onVersionNameChange(version, versionNameText)
                        editingVersionName = false
                        keyboardController?.hide()
                    }),
                    trailingIcon = {
                        IconButton(onClick = {
                            onVersionNameChange(version, versionNameText)
                            editingVersionName = false
                            keyboardController?.hide()
                        }) {
                            Icon(Icons.Default.Check, contentDescription = "Save")
                        }
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = { editingVersionName = !editingVersionName },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("Rename", style = MaterialTheme.typography.labelSmall)
                }
                Button(
                    onClick = { showInstallDialog = true },
                    modifier = Modifier.weight(1f),
                    enabled = fileExists,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                ) {
                    Icon(Icons.Default.InstallMobile, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("Install", style = MaterialTheme.typography.labelSmall)
                }
                Button(
                    onClick = { onExport(version) },
                    modifier = Modifier.weight(1f),
                    enabled = fileExists,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("Export", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(
                    onClick = { showDeleteDialog = true },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("Delete", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }

    if (showIconDialog) {
        IconActionDialog(
            appName = version.apkLabel ?: version.versionName,
            iconBase64 = version.apkIconBase64,
            onDismiss = { showIconDialog = false }
        )
    }

    if (showInstallDialog) {
        AlertDialog(
            onDismissRequest = { showInstallDialog = false },
            title = { Text("Install APK") },
            text = {
                Text(
                    "Install \"${version.apkLabel ?: version.versionName}\" (v${version.versionName}) on this device?\n\n" +
                    "You may be prompted to allow installation from unknown sources."
                )
            },
            confirmButton = {
                Button(onClick = {
                    onInstall(version)
                    showInstallDialog = false
                }) {
                    Icon(Icons.Default.InstallMobile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Install")
                }
            },
            dismissButton = {
                TextButton(onClick = { showInstallDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Version") },
            text = {
                Text(
                    "Delete version \"${version.apkLabel ?: version.versionName}\"? " +
                    "The APK file will also be permanently removed."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(version)
                    showDeleteDialog = false
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun ApkIconDisplay(
    iconBase64: String?,
    label: String,
    size: Int,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val bitmap = remember(iconBase64) {
        iconBase64?.let {
            try {
                val bytes = Base64.decode(it, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            } catch (_: Exception) { null }
        }
    }
    val clickModifier = if (onClick != null) Modifier.clickable { onClick() } else Modifier

    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = label,
            modifier = modifier
                .size(size.dp)
                .clip(RoundedCornerShape((size * 0.22f).dp))
                .then(clickModifier)
        )
    } else {
        Box(
            modifier = modifier
                .size(size.dp)
                .clip(RoundedCornerShape((size * 0.22f).dp))
                .background(MaterialTheme.colorScheme.primaryContainer)
                .then(clickModifier),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.Android,
                contentDescription = null,
                modifier = Modifier.size((size * 0.55f).dp),
                tint = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@Composable
private fun MetaChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.size(12.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

private fun formatSize(bytes: Long): String {
    return when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> "${bytes / 1024} KB"
        else -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
    }
}
