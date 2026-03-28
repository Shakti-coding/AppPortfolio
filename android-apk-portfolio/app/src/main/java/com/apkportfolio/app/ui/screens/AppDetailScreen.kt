package com.apkportfolio.app.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import kotlinx.coroutines.launch
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.apkportfolio.app.data.local.AppEntry
import com.apkportfolio.app.data.local.ApkVersion
import com.apkportfolio.app.ui.ApkImportState
import com.apkportfolio.app.ui.AppViewModel
import com.apkportfolio.app.ui.UpdateState
import com.apkportfolio.app.ui.components.AppIcon
import com.apkportfolio.app.ui.components.ApkVersionCard
import com.apkportfolio.app.ui.components.IconActionDialog
import com.apkportfolio.app.ui.components.MarkdownContent
import com.apkportfolio.app.utils.InstalledAppInfo
import com.apkportfolio.app.utils.JsonUtils
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDetailScreen(
    appId: String,
    onEditClick: () -> Unit,
    onBack: () -> Unit,
    onDeleted: () -> Unit,
    onExploreSource: () -> Unit = {},
    onViewHistory: () -> Unit = {},
    viewModel: AppViewModel = hiltViewModel()
) {
    var app by remember { mutableStateOf<AppEntry?>(null) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var editingNotes by remember { mutableStateOf(false) }
    var notesText by remember { mutableStateOf("") }
    val snackbarHostState = remember { SnackbarHostState() }
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val dateFormat = remember { SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()) }

    val scope = rememberCoroutineScope()
    val apkVersions by viewModel.getVersionsForApp(appId).collectAsState(initial = emptyList())
    val apkImportState by viewModel.apkImportState.collectAsState()
    val updateState by viewModel.updateState.collectAsState()

    var showApkSourceChooser by remember { mutableStateOf(false) }
    var showInstalledPicker by remember { mutableStateOf(false) }
    var installedApps by remember { mutableStateOf<List<InstalledAppInfo>?>(null) }
    var isLoadingInstalled by remember { mutableStateOf(false) }
    var showUpdateConfirm by remember { mutableStateOf(false) }

    val historyFlow = viewModel.getHistoryForApp(appId)
    val historyEntries by historyFlow.collectAsState(initial = emptyList())
    val hasHistory = historyEntries.isNotEmpty()

    val apkPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { viewModel.importApkFile(it, appId) }
    }

    LaunchedEffect(appId) {
        app = viewModel.getAppById(appId)
        notesText = app?.notes ?: ""
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessage.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(apkImportState) {
        if (apkImportState is ApkImportState.Error) {
            snackbarHostState.showSnackbar((apkImportState as ApkImportState.Error).message)
            viewModel.resetApkImportState()
        } else if (apkImportState is ApkImportState.Success) {
            viewModel.resetApkImportState()
        }
    }

    LaunchedEffect(updateState) {
        when (val state = updateState) {
            is UpdateState.Success -> {
                app = viewModel.getAppById(appId)
                notesText = app?.notes ?: ""
                viewModel.resetUpdateState()
            }
            is UpdateState.Error -> {
                snackbarHostState.showSnackbar(state.message)
                viewModel.resetUpdateState()
            }
            else -> {}
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(app?.name ?: "Details", maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (hasHistory) {
                        IconButton(onClick = onViewHistory) {
                            Icon(Icons.Default.History, contentDescription = "View History")
                        }
                    }
                    IconButton(
                        onClick = { showUpdateConfirm = true },
                        enabled = updateState !is UpdateState.Loading
                    ) {
                        if (updateState is UpdateState.Loading) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.Sync, contentDescription = "Update from GitHub")
                        }
                    }
                    IconButton(onClick = onEditClick) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit")
                    }
                    IconButton(onClick = { showDeleteDialog = true }) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Delete",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        app?.let { entry ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                HeaderCard(entry = entry)

                DetailsCard(
                    entry = entry,
                    dateFormat = dateFormat,
                    onOpenGitHub = { uriHandler.openUri(entry.githubUrl) },
                    onExploreSource = onExploreSource,
                    onOpenCommit = { commitId ->
                        val url = "https://github.com/${entry.owner}/${entry.repoName}/commit/$commitId"
                        uriHandler.openUri(url)
                    }
                )

                TagsCard(entry = entry)

                NotesCard(
                    entry = entry,
                    editingNotes = editingNotes,
                    notesText = notesText,
                    onNotesTextChange = { notesText = it },
                    onStartEdit = { editingNotes = true },
                    onCancelEdit = {
                        editingNotes = false
                        notesText = entry.notes ?: ""
                    },
                    onSaveNotes = {
                        val updated = entry.copy(notes = notesText.ifBlank { null })
                        viewModel.updateApp(updated)
                        app = updated
                        editingNotes = false
                    }
                )

                ApkVersionsSection(
                    versions = apkVersions,
                    importState = apkImportState,
                    onAddApk = { showApkSourceChooser = true },
                    onExport = { version ->
                        val intent = viewModel.getShareApkIntent(version)
                        if (intent != null) {
                            context.startActivity(
                                android.content.Intent.createChooser(intent, "Export APK")
                            )
                        } else {
                            scope.launch { snackbarHostState.showSnackbar("APK file not found") }
                        }
                    },
                    onInstall = { version ->
                        val intent = viewModel.getInstallApkIntent(version)
                        if (intent != null) {
                            context.startActivity(intent)
                        } else {
                            scope.launch { snackbarHostState.showSnackbar("APK file not found") }
                        }
                    },
                    onDelete = { version -> viewModel.deleteApkVersion(version) },
                    onVersionNameChange = { version, newName ->
                        viewModel.updateApkVersion(version.copy(versionName = newName))
                    }
                )

                Card(shape = RoundedCornerShape(16.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "README",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(8.dp))
                        MarkdownContent(
                            content = entry.readmeContent,
                            placeholderText = "No README found for this repository."
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
            }
        } ?: run {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete App") },
            text = { Text("Are you sure you want to delete \"${app?.name}\"? This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    app?.let { viewModel.deleteApp(it) }
                    showDeleteDialog = false
                    onDeleted()
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showUpdateConfirm) {
        AlertDialog(
            onDismissRequest = { showUpdateConfirm = false },
            title = { Text("Update from GitHub") },
            text = {
                Text(
                    "This will fetch the latest data from GitHub (description, README, stars, forks, language, topics, and latest commit ID).\n\n" +
                    "Your added APKs, notes, and tags will be kept. A snapshot of the current state will be saved to history."
                )
            },
            confirmButton = {
                Button(onClick = {
                    showUpdateConfirm = false
                    viewModel.updateFromGitHub(appId)
                }) {
                    Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Update")
                }
            },
            dismissButton = {
                TextButton(onClick = { showUpdateConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showApkSourceChooser) {
        ApkSourceChooserDialog(
            onDismiss = { showApkSourceChooser = false },
            onFromStorage = {
                showApkSourceChooser = false
                apkPicker.launch("application/vnd.android.package-archive")
            },
            onFromInstalled = {
                showApkSourceChooser = false
                if (installedApps == null) {
                    isLoadingInstalled = true
                    viewModel.loadInstalledApps { apps ->
                        installedApps = apps
                        isLoadingInstalled = false
                        showInstalledPicker = true
                    }
                } else {
                    showInstalledPicker = true
                }
            }
        )
    }

    if (showInstalledPicker) {
        InstalledAppsPickerDialog(
            apps = installedApps ?: emptyList(),
            isLoading = isLoadingInstalled,
            onDismiss = { showInstalledPicker = false },
            onSelect = { info ->
                showInstalledPicker = false
                viewModel.importApkFromInstalledApp(info, appId)
            }
        )
    }
}

@Composable
private fun HeaderCard(entry: AppEntry) {
    var showIconDialog by remember { mutableStateOf(false) }

    Card(shape = RoundedCornerShape(16.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIcon(
                name = entry.name,
                iconPath = entry.iconPath,
                size = 80.dp,
                cornerRadius = 12.dp,
                onClick = if (!entry.iconPath.isNullOrBlank()) {
                    { showIconDialog = true }
                } else null
            )
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.name,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                if (!entry.owner.isNullOrBlank()) {
                    Text(
                        text = "${entry.owner}/${entry.repoName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (!entry.language.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = entry.language,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }
    }

    if (showIconDialog) {
        IconActionDialog(
            appName = entry.name,
            iconPath = entry.iconPath,
            onDismiss = { showIconDialog = false }
        )
    }
}

@Composable
private fun DetailsCard(
    entry: AppEntry,
    dateFormat: SimpleDateFormat,
    onOpenGitHub: () -> Unit,
    onExploreSource: () -> Unit = {},
    onOpenCommit: (String) -> Unit = {}
) {
    Card(shape = RoundedCornerShape(16.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!entry.description.isNullOrBlank()) {
                InfoRow("Description", entry.description)
            }
            val buildDate = entry.buildDate
            if (buildDate != null) {
                InfoRow("Build Date", dateFormat.format(Date(buildDate)))
            }
            InfoRow("Last Modified", dateFormat.format(Date(entry.lastModified)))
            if (!entry.defaultBranch.isNullOrBlank()) {
                InfoRow("Default Branch", entry.defaultBranch)
            }

            if (!entry.commitId.isNullOrBlank()) {
                Column {
                    Text(
                        "Latest Commit",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier.clickable { onOpenCommit(entry.commitId) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Default.Commit,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Text(
                                text = entry.commitId,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                Icons.Default.OpenInBrowser,
                                contentDescription = "Open commit on GitHub",
                                modifier = Modifier.size(12.dp),
                                tint = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.7f)
                            )
                        }
                    }
                }
            }

            if (entry.stars > 0 || entry.forks > 0) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    if (entry.stars > 0) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Star,
                                contentDescription = "Stars",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("${entry.stars}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    if (entry.forks > 0) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.CallSplit,
                                contentDescription = "Forks",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("${entry.forks}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            val topicsList = entry.topics
                ?.split(",")
                ?.filter { it.isNotBlank() }
                ?: emptyList()
            if (topicsList.isNotEmpty()) {
                Text(
                    "Topics",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    topicsList.take(6).forEach { topic ->
                        AssistChip(
                            onClick = {},
                            label = { Text(topic, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
            Button(
                onClick = onExploreSource,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
            ) {
                Icon(Icons.Default.AccountTree, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Explore Source Code", fontWeight = FontWeight.SemiBold)
            }

            Button(
                onClick = onOpenGitHub,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            ) {
                Icon(Icons.Default.OpenInBrowser, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Open on GitHub")
            }
        }
    }
}

@Composable
private fun TagsCard(entry: AppEntry) {
    val tags = remember(entry.tags) { JsonUtils.stringToTags(entry.tags) }
    if (tags.isEmpty()) return

    Card(shape = RoundedCornerShape(16.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "Tags",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                tags.forEach { tag ->
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = tag,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NotesCard(
    entry: AppEntry,
    editingNotes: Boolean,
    notesText: String,
    onNotesTextChange: (String) -> Unit,
    onStartEdit: () -> Unit,
    onCancelEdit: () -> Unit,
    onSaveNotes: () -> Unit
) {
    Card(shape = RoundedCornerShape(16.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "My Notes",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                if (!editingNotes) {
                    TextButton(onClick = onStartEdit) { Text("Edit") }
                } else {
                    Row {
                        TextButton(onClick = onCancelEdit) { Text("Cancel") }
                        TextButton(onClick = onSaveNotes) { Text("Save") }
                    }
                }
            }
            if (editingNotes) {
                OutlinedTextField(
                    value = notesText,
                    onValueChange = onNotesTextChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Add your notes here...") },
                    minLines = 3
                )
            } else {
                Text(
                    text = if (entry.notes.isNullOrBlank())
                        "No notes yet. Tap Edit to add notes."
                    else entry.notes,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (entry.notes.isNullOrBlank())
                        MaterialTheme.colorScheme.outline
                    else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun ApkVersionsSection(
    versions: List<ApkVersion>,
    importState: ApkImportState,
    onAddApk: () -> Unit,
    onExport: (ApkVersion) -> Unit,
    onInstall: (ApkVersion) -> Unit,
    onDelete: (ApkVersion) -> Unit,
    onVersionNameChange: (ApkVersion, String) -> Unit
) {
    Card(shape = RoundedCornerShape(16.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "APK Versions",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (versions.isNotEmpty()) {
                        Text(
                            "${versions.size} version${if (versions.size != 1) "s" else ""} stored",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (importState is ApkImportState.Loading) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                }
            }

            AnimatedVisibility(
                visible = versions.isEmpty() && importState !is ApkImportState.Loading,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Default.Android,
                            contentDescription = null,
                            modifier = Modifier.size(40.dp),
                            tint = MaterialTheme.colorScheme.outline
                        )
                        Text(
                            "No APK files yet",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "Add APK files from your device to track versions",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            }

            versions.forEach { version ->
                ApkVersionCard(
                    version = version,
                    onExport = onExport,
                    onInstall = onInstall,
                    onDelete = onDelete,
                    onVersionNameChange = onVersionNameChange
                )
            }

            Button(
                onClick = onAddApk,
                modifier = Modifier.fillMaxWidth(),
                enabled = importState !is ApkImportState.Loading
            ) {
                if (importState is ApkImportState.Loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Importing APK...")
                } else {
                    Icon(Icons.Default.AddCircle, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (versions.isEmpty()) "Select APK File" else "Add Another Version"
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Column {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
private fun ApkSourceChooserDialog(
    onDismiss: () -> Unit,
    onFromStorage: () -> Unit,
    onFromInstalled: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add APK") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Choose how to import an APK file:")
                Button(
                    onClick = onFromStorage,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.FolderOpen, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("From Storage")
                }
                OutlinedButton(
                    onClick = onFromInstalled,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.PhoneAndroid, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("From Installed Apps")
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InstalledAppsPickerDialog(
    apps: List<InstalledAppInfo>,
    isLoading: Boolean,
    onDismiss: () -> Unit,
    onSelect: (InstalledAppInfo) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var hideSystemApps by remember { mutableStateOf(true) }

    val filtered = remember(apps, searchQuery, hideSystemApps) {
        apps.filter { app ->
            val matchesSearch = searchQuery.isBlank() ||
                app.label.contains(searchQuery, ignoreCase = true) ||
                app.packageName.contains(searchQuery, ignoreCase = true)
            val matchesFilter = !hideSystemApps || !app.isSystemApp
            matchesSearch && matchesFilter
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Installed Apps") },
        text = {
            Column {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search apps...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { hideSystemApps = !hideSystemApps }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Hide system apps",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Switch(
                        checked = hideSystemApps,
                        onCheckedChange = { hideSystemApps = it }
                    )
                }
                Spacer(Modifier.height(4.dp))
                if (isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator()
                            Text(
                                "Loading installed apps\u2026",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    Text(
                        "${filtered.size} app${if (filtered.size != 1) "s" else ""}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    LazyColumn(
                        modifier = Modifier.height(300.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        items(filtered) { info ->
                            InstalledAppRow(
                                info = info,
                                onClick = { onSelect(info) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun InstalledAppRow(
    info: InstalledAppInfo,
    onClick: () -> Unit
) {
    val iconBitmap = remember(info.packageName) {
        try {
            val bytes = Base64.decode(info.iconBase64 ?: return@remember null, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        } catch (e: Exception) { null }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (iconBitmap != null) {
                Image(
                    bitmap = iconBitmap,
                    contentDescription = info.label,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Android,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    info.label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    info.packageName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
