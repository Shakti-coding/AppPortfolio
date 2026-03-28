package com.apkportfolio.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import kotlinx.coroutines.launch
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.apkportfolio.app.data.remote.GitHubTreeItem
import com.apkportfolio.app.ui.SelectedFileState
import com.apkportfolio.app.ui.SourceCodeViewModel
import com.apkportfolio.app.ui.components.MarkdownContent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SourceCodeExplorerScreen(
    appId: String,
    onBack: () -> Unit,
    viewModel: SourceCodeViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(appId) {
        viewModel.loadForApp(appId)
    }

    BackHandler {
        if (state.selectedFile != null) {
            viewModel.closeFile()
        } else if (!viewModel.isAtRoot()) {
            viewModel.navigateUp()
        } else {
            onBack()
        }
    }

    val currentItems = remember(state.treeItems, state.currentPath, searchQuery) {
        val items = viewModel.getItemsForCurrentPath()
        if (searchQuery.isBlank()) items
        else items.filter {
            it.path.substringAfterLast("/").contains(searchQuery, ignoreCase = true)
        }
    }

    val viewingFile = state.selectedFile

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        if (viewingFile != null) {
                            Column {
                                Text(
                                    viewingFile.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (viewingFile.size > 0) {
                                    Text(
                                        formatBytes(viewingFile.size),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            Column {
                                Text(
                                    state.appEntry?.repoName ?: "Source Code",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                                if (state.appEntry != null) {
                                    Text(
                                        "${state.appEntry!!.owner}/${state.appEntry!!.repoName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = {
                            when {
                                viewingFile != null -> viewModel.closeFile()
                                !viewModel.isAtRoot() -> viewModel.navigateUp()
                                else -> onBack()
                            }
                        }) {
                            Icon(
                                when {
                                    viewingFile != null -> Icons.Default.ArrowBack
                                    !viewModel.isAtRoot() -> Icons.Default.ArrowBack
                                    else -> Icons.Default.Close
                                },
                                contentDescription = "Back"
                            )
                        }
                    },
                    actions = {
                        if (viewingFile != null) {
                            val ext = viewingFile.name.substringAfterLast(".").lowercase()
                            FileLangBadge(ext)
                            Spacer(Modifier.width(4.dp))
                            if (viewingFile.content != null) {
                                IconButton(onClick = {
                                    copyToClipboard(context, viewingFile.content, viewingFile.name)
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Copied to clipboard")
                                    }
                                }) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy")
                                }
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = if (viewingFile != null)
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        else
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                    )
                )

                if (viewingFile == null) {
                    BreadcrumbBar(
                        repoName = state.appEntry?.repoName ?: "",
                        pathSegments = state.currentPath,
                        onRootClick = { viewModel.navigateToRoot() },
                        onSegmentClick = { index -> viewModel.navigateToPathSegment(index) }
                    )
                }
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when {
                state.isLoadingTree -> LoadingState()
                state.treeError != null -> ErrorState(
                    error = state.treeError!!,
                    onRetry = { viewModel.retry() }
                )
                viewingFile != null -> FileViewPane(
                    fileState = viewingFile,
                    rawUrl = viewModel.getRawUrl(viewingFile.path)
                )
                else -> FileExplorerPane(
                    items = currentItems,
                    searchQuery = searchQuery,
                    onSearchChange = { searchQuery = it },
                    onFolderClick = { item ->
                        val name = item.path.substringAfterLast("/")
                        viewModel.navigateToFolder(name)
                        searchQuery = ""
                    },
                    onFileClick = { item -> viewModel.openFile(item) },
                    isTruncated = state.isTruncated && state.currentPath.isEmpty(),
                    totalCount = state.treeItems.size
                )
            }
        }
    }
}

@Composable
private fun BreadcrumbBar(
    repoName: String,
    pathSegments: List<String>,
    onRootClick: () -> Unit,
    onSegmentClick: (Int) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = Modifier.fillMaxWidth()
    ) {
        LazyRow(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            item {
                TextButton(
                    onClick = onRootClick,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Icon(
                        Icons.Default.Home,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        repoName,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            itemsIndexed(pathSegments) { index, segment ->
                Icon(
                    Icons.Default.ChevronRight,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.outline
                )
                val isLast = index == pathSegments.lastIndex
                TextButton(
                    onClick = { if (!isLast) onSegmentClick(index) },
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        segment,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isLast) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.primary,
                        fontWeight = if (isLast) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

@Composable
private fun FileExplorerPane(
    items: List<GitHubTreeItem>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onFolderClick: (GitHubTreeItem) -> Unit,
    onFileClick: (GitHubTreeItem) -> Unit,
    isTruncated: Boolean,
    totalCount: Int
) {
    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            placeholder = { Text("Filter files...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotBlank()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(50),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = {})
        )

        if (isTruncated) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer
            ) {
                Row(
                    modifier = Modifier.padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.Info,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    Text(
                        "Large repo — showing partial tree ($totalCount items)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }
        }

        if (items.isEmpty() && searchQuery.isBlank()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.FolderOpen,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.outline
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Empty directory",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else if (items.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "No files match \"$searchQuery\"",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
            ) {
                items(items, key = { it.sha + it.path }) { item ->
                    val name = item.path.substringAfterLast("/")
                    val isFolder = item.type == "tree"

                    FileSystemRow(
                        name = name,
                        isFolder = isFolder,
                        size = item.size,
                        onClick = {
                            if (isFolder) onFolderClick(item)
                            else onFileClick(item)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun FileSystemRow(
    name: String,
    isFolder: Boolean,
    size: Long?,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        color = Color.Transparent
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isFolder) {
                Icon(
                    Icons.Default.Folder,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(fileTypeColor(name).copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = fileExtIcon(name),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 9.sp,
                        color = fileTypeColor(name),
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isFolder) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isFolder) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!isFolder && size != null && size > 0) {
                    Text(
                        text = formatBytes(size),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }

            if (isFolder) {
                Icon(
                    Icons.Default.ChevronRight,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.outline
                )
            }
        }
    }
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    )
}

@Composable
private fun FileViewPane(
    fileState: SelectedFileState,
    rawUrl: String
) {
    val ext = fileState.name.substringAfterLast(".").lowercase()

    Box(modifier = Modifier.fillMaxSize()) {
        when {
            fileState.isLoading -> LoadingState()
            fileState.error != null -> ErrorState(error = fileState.error)
            isImageExtension(ext) -> {
                val context = LocalContext.current
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(rawUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = fileState.name,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentScale = ContentScale.Fit
                )
            }
            ext == "md" || ext == "markdown" -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                ) {
                    MarkdownContent(
                        content = fileState.content,
                        placeholderText = "Empty file"
                    )
                }
            }
            fileState.content != null -> {
                CodeViewer(
                    content = fileState.content,
                    extension = ext,
                    fileName = fileState.name
                )
            }
            else -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.BrokenImage,
                            contentDescription = null,
                            modifier = Modifier.size(56.dp),
                            tint = MaterialTheme.colorScheme.outline
                        )
                        Text(
                            "Binary or unsupported file",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "Cannot display this file type",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CodeViewer(
    content: String,
    extension: String,
    fileName: String
) {
    val context = LocalContext.current
    val isDark = isSystemInDarkTheme()
    val lines = remember(content) { content.split("\n") }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val bgColor = if (isDark) Color(0xFF0D1117) else Color(0xFFF6F8FA)
    val lineNumColor = if (isDark) Color(0xFF484F58) else Color(0xFF8C959F)
    val textColor = if (isDark) Color(0xFFE6EDF3) else Color(0xFF1F2328)

    Box(modifier = Modifier.fillMaxSize().background(bgColor)) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 80.dp)
        ) {
            itemsIndexed(lines) { index, line ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = (index + 1).toString(),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp
                        ),
                        color = lineNumColor,
                        modifier = Modifier
                            .width(44.dp)
                            .padding(start = 8.dp, top = 1.dp, end = 8.dp),
                        maxLines = 1
                    )
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = textColor)) {
                                append(line.ifEmpty { " " })
                            }
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            lineHeight = 18.sp
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 16.dp, top = 1.dp, bottom = 1.dp),
                        softWrap = false
                    )
                }
            }
        }

        Surface(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.primaryContainer,
            shadowElevation = 4.dp
        ) {
            Row(
                modifier = Modifier
                    .clickable {
                        copyToClipboard(context, content, fileName)
                    }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    Icons.Default.ContentCopy,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    "Copy",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun FileLangBadge(ext: String) {
    val (label, color) = remember(ext) { langLabelAndColor(ext) }
    if (label != null) {
        Surface(
            shape = RoundedCornerShape(4.dp),
            color = color.copy(alpha = 0.15f)
        ) {
            Text(
                text = label,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                style = MaterialTheme.typography.labelSmall,
                color = color,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun LoadingState() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CircularProgressIndicator()
            Text(
                "Loading...",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ErrorState(error: String, onRetry: (() -> Unit)? = null) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(24.dp)
        ) {
            Icon(
                Icons.Default.ErrorOutline,
                contentDescription = null,
                modifier = Modifier.size(56.dp),
                tint = MaterialTheme.colorScheme.error
            )
            Text(
                "Something went wrong",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                error,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (onRetry != null) {
                Button(onClick = onRetry) {
                    Icon(Icons.Default.Refresh, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Retry")
                }
            }
        }
    }
}

private fun copyToClipboard(context: Context, text: String, label: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
}

private fun isImageExtension(ext: String): Boolean {
    return ext in setOf("png", "jpg", "jpeg", "gif", "webp", "svg", "bmp", "ico")
}

private fun fileTypeColor(name: String): Color {
    val ext = name.substringAfterLast(".").lowercase()
    return when (ext) {
        "kt", "kts" -> Color(0xFF7B61FF)
        "java" -> Color(0xFFE76F51)
        "xml" -> Color(0xFF2196F3)
        "json" -> Color(0xFFFF9800)
        "gradle" -> Color(0xFF03A9F4)
        "md", "markdown" -> Color(0xFF4CAF50)
        "py" -> Color(0xFF3776AB)
        "js", "ts", "jsx", "tsx" -> Color(0xFFF7DF1E)
        "html", "htm" -> Color(0xFFE34C26)
        "css", "scss" -> Color(0xFF264DE4)
        "sh", "bash" -> Color(0xFF4EAA25)
        "yaml", "yml" -> Color(0xFFCB171E)
        "png", "jpg", "jpeg", "gif", "webp" -> Color(0xFFE91E63)
        "apk", "aar" -> Color(0xFF00BCD4)
        else -> Color(0xFF9E9E9E)
    }
}

private fun fileExtIcon(name: String): String {
    val ext = name.substringAfterLast(".").lowercase()
    return when (ext) {
        "kt", "kts" -> "KT"
        "java" -> "JV"
        "xml" -> "XML"
        "json" -> "JS"
        "gradle" -> "GR"
        "md", "markdown" -> "MD"
        "py" -> "PY"
        "js" -> "JS"
        "ts" -> "TS"
        "html", "htm" -> "HT"
        "css", "scss" -> "CS"
        "sh", "bash" -> "SH"
        "yaml", "yml" -> "YM"
        "png", "jpg", "jpeg", "gif", "webp" -> "IMG"
        "txt" -> "TXT"
        else -> ext.take(3).uppercase()
    }
}

private fun langLabelAndColor(ext: String): Pair<String?, Color> {
    return when (ext) {
        "kt", "kts" -> "Kotlin" to Color(0xFF7B61FF)
        "java" -> "Java" to Color(0xFFE76F51)
        "xml" -> "XML" to Color(0xFF2196F3)
        "json" -> "JSON" to Color(0xFFFF9800)
        "gradle" -> "Gradle" to Color(0xFF03A9F4)
        "md", "markdown" -> "Markdown" to Color(0xFF4CAF50)
        "py" -> "Python" to Color(0xFF3776AB)
        "js" -> "JavaScript" to Color(0xFFAA9A20)
        "ts" -> "TypeScript" to Color(0xFF3178C6)
        "jsx", "tsx" -> "React" to Color(0xFF61DAFB)
        "html", "htm" -> "HTML" to Color(0xFFE34C26)
        "css", "scss" -> "CSS" to Color(0xFF264DE4)
        "sh", "bash" -> "Shell" to Color(0xFF4EAA25)
        "yaml", "yml" -> "YAML" to Color(0xFFCB171E)
        "cpp", "cc", "cxx" -> "C++" to Color(0xFF00599C)
        "c", "h" -> "C" to Color(0xFF555555)
        "rb" -> "Ruby" to Color(0xFFCC342D)
        "go" -> "Go" to Color(0xFF00ADD8)
        "rs" -> "Rust" to Color(0xFFDEA584)
        "swift" -> "Swift" to Color(0xFFF05138)
        "dart" -> "Dart" to Color(0xFF0175C2)
        "toml" -> "TOML" to Color(0xFF9C4221)
        "txt" -> "Text" to Color(0xFF9E9E9E)
        "pro", "properties" -> "Config" to Color(0xFF78909C)
        else -> null to Color.Unspecified
    }
}

private fun formatBytes(bytes: Long): String {
    return when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> "${bytes / 1024} KB"
        else -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
    }
}
