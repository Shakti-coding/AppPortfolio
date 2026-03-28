package com.apkportfolio.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import kotlinx.coroutines.launch
import com.apkportfolio.app.ui.AppViewModel
import com.apkportfolio.app.ui.SortOption
import com.apkportfolio.app.ui.components.AppEntryCard
import com.apkportfolio.app.ui.components.AppEntryGridCard
import com.apkportfolio.app.ui.components.ImportJsonDialog
import com.apkportfolio.app.ui.components.PortfolioBackupDialog
import com.apkportfolio.app.utils.JsonUtils

private enum class ViewMode { LIST, GRID }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppListScreen(
    onAddClick: () -> Unit,
    onItemClick: (String) -> Unit,
    onSettingsClick: () -> Unit,
    onExploreSource: (String) -> Unit = {},
    viewModel: AppViewModel = hiltViewModel()
) {
    val uiState by viewModel.apps.collectAsState()
    val allApps by viewModel.allApps.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val sortOption by viewModel.sortOption.collectAsState()
    val tagFilter by viewModel.tagFilter.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var showSortMenu by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var showPortfolioBackupDialog by remember { mutableStateOf(false) }
    var exportedJson by remember { mutableStateOf("") }
    var viewMode by remember { mutableStateOf(ViewMode.LIST) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val allTags = remember(allApps) {
        allApps.flatMap { JsonUtils.stringToTags(it.tags) }.distinct().sorted()
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessage.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("APK Portfolio", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = {
                        viewMode = if (viewMode == ViewMode.LIST) ViewMode.GRID else ViewMode.LIST
                    }) {
                        Icon(
                            if (viewMode == ViewMode.LIST) Icons.Default.GridView
                            else Icons.Default.ViewList,
                            contentDescription = if (viewMode == ViewMode.LIST) "Switch to Grid" else "Switch to List"
                        )
                    }
                    IconButton(onClick = { showSortMenu = true }) {
                        Icon(Icons.Default.Sort, contentDescription = "Sort")
                    }
                    DropdownMenu(
                        expanded = showSortMenu,
                        onDismissRequest = { showSortMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Sort by Name") },
                            onClick = { viewModel.setSortOption(SortOption.NAME); showSortMenu = false },
                            leadingIcon = {
                                if (sortOption == SortOption.NAME)
                                    Icon(Icons.Default.Check, contentDescription = null)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Sort by Build Date") },
                            onClick = { viewModel.setSortOption(SortOption.DATE); showSortMenu = false },
                            leadingIcon = {
                                if (sortOption == SortOption.DATE)
                                    Icon(Icons.Default.Check, contentDescription = null)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Sort by Last Modified") },
                            onClick = { viewModel.setSortOption(SortOption.MODIFIED); showSortMenu = false },
                            leadingIcon = {
                                if (sortOption == SortOption.MODIFIED)
                                    Icon(Icons.Default.Check, contentDescription = null)
                            }
                        )
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("Export to JSON") },
                            onClick = {
                                scope.launch {
                                    exportedJson = viewModel.exportAppsWithHistory()
                                    showExportDialog = true
                                }
                                showSortMenu = false
                            },
                            leadingIcon = { Icon(Icons.Default.Upload, contentDescription = null) }
                        )
                        DropdownMenuItem(
                            text = { Text("Import from JSON") },
                            onClick = {
                                showImportDialog = true
                                showSortMenu = false
                            },
                            leadingIcon = { Icon(Icons.Default.Download, contentDescription = null) }
                        )
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("Special Export (.portfolio)") },
                            onClick = {
                                showPortfolioBackupDialog = true
                                showSortMenu = false
                            },
                            leadingIcon = { Icon(Icons.Default.Archive, contentDescription = null) }
                        )
                    }
                    IconButton(onClick = onSettingsClick) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddClick,
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add App", tint = MaterialTheme.colorScheme.onPrimary)
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            SearchBar(
                query = searchQuery,
                onQueryChange = viewModel::search,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )

            if (allTags.isNotEmpty()) {
                TagFilterRow(
                    tags = allTags,
                    selectedTag = tagFilter,
                    onTagSelected = { tag ->
                        viewModel.setTagFilter(if (tagFilter == tag) null else tag)
                    },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            if (uiState.apps.isEmpty()) {
                EmptyState(
                    modifier = Modifier.fillMaxSize(),
                    hasSearch = searchQuery.isNotBlank() || tagFilter != null
                )
            } else {
                when (viewMode) {
                    ViewMode.LIST -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(uiState.apps, key = { it.id }) { app ->
                                var visible by remember { mutableStateOf(true) }
                                AnimatedVisibility(
                                    visible = visible,
                                    exit = slideOutHorizontally(animationSpec = spring()),
                                    modifier = Modifier.animateItem()
                                ) {
                                    SwipeActionsContainer(
                                        appName = app.name,
                                        onDelete = {
                                            visible = false
                                            viewModel.deleteApp(app)
                                        },
                                        onOpenSource = {
                                            onExploreSource(app.id)
                                        }
                                    ) {
                                        AppEntryCard(
                                            app = app,
                                            onClick = { onItemClick(app.id) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    ViewMode.GRID -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(uiState.apps, key = { it.id }) { app ->
                                AppEntryGridCard(
                                    app = app,
                                    onClick = { onItemClick(app.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showExportDialog) {
        var copied by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showExportDialog = false; copied = false },
            title = { Text("Export JSON") },
            text = {
                Column {
                    Text(
                        "Exported ${uiState.apps.size} ${if (uiState.apps.size == 1) "entry" else "entries"} with history.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = exportedJson,
                            modifier = Modifier
                                .padding(10.dp)
                                .verticalScroll(rememberScrollState()),
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("APK Portfolio Export", exportedJson))
                        copied = true
                        scope.launch {
                            snackbarHostState.showSnackbar("JSON copied to clipboard")
                        }
                    },
                    colors = if (copied) ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.tertiary
                    ) else ButtonDefaults.buttonColors()
                ) {
                    Icon(
                        if (copied) Icons.Default.Check else Icons.Default.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (copied) "Copied!" else "Copy JSON")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExportDialog = false; copied = false }) { Text("Close") }
            }
        )
    }

    if (showImportDialog) {
        ImportJsonDialog(
            onDismiss = { showImportDialog = false },
            onImport = { json -> viewModel.importApps(json) }
        )
    }

    if (showPortfolioBackupDialog) {
        PortfolioBackupDialog(
            viewModel = viewModel,
            onDismiss = { showPortfolioBackupDialog = false }
        )
    }
}

@Composable
private fun TagFilterRow(
    tags: List<String>,
    selectedTag: String?,
    onTagSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(tags) { tag ->
            FilterChip(
                selected = selectedTag == tag,
                onClick = { onTagSelected(tag) },
                label = { Text(tag, style = MaterialTheme.typography.labelMedium) },
                leadingIcon = if (selectedTag == tag) {
                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                } else null
            )
        }
    }
}

@Composable
private fun SearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier,
        placeholder = { Text("Search apps...") },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        trailingIcon = {
            if (query.isNotBlank()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Default.Clear, contentDescription = "Clear")
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(50)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeActionsContainer(
    appName: String,
    onDelete: () -> Unit,
    onOpenSource: () -> Unit,
    content: @Composable () -> Unit
) {
    var showConfirmDelete by remember { mutableStateOf(false) }

    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.EndToStart -> {
                    showConfirmDelete = true
                    false // snap back; deletion happens only after confirmation
                }
                SwipeToDismissBoxValue.StartToEnd -> {
                    onOpenSource()
                    false
                }
                else -> false
            }
        }
    )

    if (showConfirmDelete) {
        AlertDialog(
            onDismissRequest = { showConfirmDelete = false },
            title = { Text("Delete Entry") },
            text = { Text("Delete \"$appName\" from your portfolio? This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    showConfirmDelete = false
                    onDelete()
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDelete = false }) { Text("Cancel") }
            }
        )
    }

    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = {
            val isSwipingRight = dismissState.dismissDirection == SwipeToDismissBoxValue.StartToEnd
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (isSwipingRight) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.error,
                        RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 20.dp),
                contentAlignment = if (isSwipingRight) Alignment.CenterStart else Alignment.CenterEnd
            ) {
                if (isSwipingRight) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Default.AccountTree,
                            contentDescription = "Explore Source",
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            "Source",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Delete",
                        tint = MaterialTheme.colorScheme.onError
                    )
                }
            }
        },
        enableDismissFromStartToEnd = true,
        enableDismissFromEndToStart = true,
        content = { content() }
    )
}

@Composable
private fun EmptyState(modifier: Modifier, hasSearch: Boolean) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                if (hasSearch) Icons.Default.SearchOff else Icons.Default.FolderOpen,
                contentDescription = null,
                modifier = Modifier.size(80.dp),
                tint = MaterialTheme.colorScheme.outline
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = if (hasSearch) "No results found" else "No apps yet",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = if (hasSearch) "Try a different search term or clear filter" else "Tap + to add a GitHub repository",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.outline
            )
        }
    }
}
