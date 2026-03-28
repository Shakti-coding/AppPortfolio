package com.apkportfolio.app.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.apkportfolio.app.ui.AppViewModel
import com.apkportfolio.app.ui.BackupState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PortfolioBackupDialog(
    viewModel: AppViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val backupState by viewModel.backupState.collectAsState()

    val timestamp = remember {
        SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
    }

    val createBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) {
            viewModel.exportPortfolio(context, uri)
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importPortfolio(context, uri)
        }
    }

    // Show result dialog when done
    when (val state = backupState) {
        is BackupState.Success -> {
            AlertDialog(
                onDismissRequest = {
                    viewModel.resetBackupState()
                    onDismiss()
                },
                title = { Text("Done") },
                text = { Text(state.message) },
                confirmButton = {
                    Button(onClick = {
                        viewModel.resetBackupState()
                        onDismiss()
                    }) { Text("OK") }
                }
            )
            return
        }
        is BackupState.Error -> {
            AlertDialog(
                onDismissRequest = {
                    viewModel.resetBackupState()
                    onDismiss()
                },
                title = { Text("Error") },
                text = { Text(state.message) },
                confirmButton = {
                    TextButton(onClick = {
                        viewModel.resetBackupState()
                        onDismiss()
                    }) { Text("OK") }
                }
            )
            return
        }
        else -> {}
    }

    AlertDialog(
        onDismissRequest = { if (backupState !is BackupState.Working) onDismiss() },
        title = {
            Text(".portfolio Backup", fontWeight = FontWeight.SemiBold)
        },
        text = {
            if (backupState is BackupState.Working) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator()
                    Text(
                        "Working…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "A .portfolio file is a full backup — it includes every APK binary, " +
                        "app icon, description, notes, tags, history, and all version details. " +
                        "Nothing is left out.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    HorizontalDivider()

                    // Create Backup
                    Button(
                        onClick = {
                            createBackupLauncher.launch("portfolio_$timestamp.portfolio")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Archive, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Create Backup")
                    }
                    Text(
                        "Choose any folder — Downloads, SD card, Google Drive, etc.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp)
                    )

                    HorizontalDivider()

                    // Import Backup
                    OutlinedButton(
                        onClick = {
                            importBackupLauncher.launch(arrayOf("application/octet-stream", "*/*"))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Unarchive, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Import Backup")
                    }
                    Text(
                        "Select a .portfolio file to restore everything exactly as it was.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            if (backupState !is BackupState.Working) {
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        }
    )
}
