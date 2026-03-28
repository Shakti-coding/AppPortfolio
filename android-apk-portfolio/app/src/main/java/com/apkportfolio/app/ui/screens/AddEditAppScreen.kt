package com.apkportfolio.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.apkportfolio.app.data.local.AppEntry
import com.apkportfolio.app.ui.AppViewModel
import com.apkportfolio.app.ui.FetchState
import com.apkportfolio.app.ui.components.AppIcon
import com.apkportfolio.app.utils.JsonUtils
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditAppScreen(
    appId: String?,
    onSaved: () -> Unit,
    onBack: () -> Unit,
    viewModel: AppViewModel = hiltViewModel()
) {
    val isEdit = appId != null
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val fetchState by viewModel.fetchState.collectAsState()

    var githubUrl by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var iconPath by remember { mutableStateOf<String?>(null) }
    var readmeContent by remember { mutableStateOf<String?>(null) }
    var buildDateMillis by remember { mutableStateOf<Long?>(null) }
    var owner by remember { mutableStateOf<String?>(null) }
    var repoName by remember { mutableStateOf<String?>(null) }
    var defaultBranch by remember { mutableStateOf<String?>(null) }
    var stars by remember { mutableStateOf(0) }
    var forks by remember { mutableStateOf(0) }
    var language by remember { mutableStateOf<String?>(null) }
    var topics by remember { mutableStateOf<List<String>>(emptyList()) }
    var tags by remember { mutableStateOf<List<String>>(emptyList()) }
    var commitId by remember { mutableStateOf<String?>(null) }
    var existingEntry by remember { mutableStateOf<AppEntry?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var tagInput by remember { mutableStateOf("") }

    val dateFormat = remember { SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()) }

    LaunchedEffect(appId) {
        if (appId != null) {
            val entry = viewModel.getAppById(appId)
            existingEntry = entry
            entry?.let {
                githubUrl = it.githubUrl
                name = it.name
                description = it.description ?: ""
                notes = it.notes ?: ""
                iconPath = it.iconPath
                readmeContent = it.readmeContent
                buildDateMillis = it.buildDate
                owner = it.owner
                repoName = it.repoName
                defaultBranch = it.defaultBranch
                stars = it.stars
                forks = it.forks
                language = it.language
                topics = JsonUtils.stringToTopics(it.topics)
                tags = JsonUtils.stringToTags(it.tags)
                commitId = it.commitId
            }
        }
    }

    LaunchedEffect(fetchState) {
        when (val state = fetchState) {
            is FetchState.Success -> {
                val data = state.data
                name = data.name
                description = data.description ?: ""
                iconPath = data.avatarUrl
                readmeContent = data.readme
                buildDateMillis = data.latestCommitDate
                owner = data.owner
                repoName = data.repoName
                defaultBranch = data.defaultBranch
                githubUrl = data.githubUrl
                stars = data.stars
                forks = data.forks
                language = data.language
                topics = data.topics
                commitId = data.commitId
            }
            is FetchState.Error -> {
                snackbarHostState.showSnackbar(state.message)
            }
            else -> {}
        }
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            scope.launch {
                val savedPath = viewModel.saveImageFromUri(it)
                if (savedPath != null) iconPath = savedPath
            }
        }
    }

    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = buildDateMillis ?: System.currentTimeMillis()
    )

    fun addTag(raw: String) {
        val trimmed = raw.trim().lowercase()
        if (trimmed.isNotBlank() && !tags.contains(trimmed)) {
            tags = tags + trimmed
        }
        tagInput = ""
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (isEdit) "Edit App" else "Add App",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        viewModel.resetFetchState()
                        onBack()
                    }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(
                        onClick = {
                            if (name.isBlank()) {
                                scope.launch { snackbarHostState.showSnackbar("Name is required") }
                                return@TextButton
                            }
                            if (githubUrl.isBlank()) {
                                scope.launch { snackbarHostState.showSnackbar("GitHub URL is required") }
                                return@TextButton
                            }
                            val entry = existingEntry?.copy(
                                name = name.trim(),
                                description = description.trim().ifBlank { null },
                                buildDate = buildDateMillis,
                                githubUrl = githubUrl.trim(),
                                readmeContent = readmeContent,
                                iconPath = iconPath,
                                notes = notes.trim().ifBlank { null },
                                owner = owner,
                                repoName = repoName,
                                defaultBranch = defaultBranch,
                                stars = stars,
                                forks = forks,
                                language = language,
                                topics = JsonUtils.topicsToString(topics),
                                tags = JsonUtils.tagsToString(tags),
                                commitId = commitId
                            ) ?: AppEntry(
                                name = name.trim(),
                                description = description.trim().ifBlank { null },
                                buildDate = buildDateMillis,
                                githubUrl = githubUrl.trim(),
                                readmeContent = readmeContent,
                                iconPath = iconPath,
                                notes = notes.trim().ifBlank { null },
                                owner = owner,
                                repoName = repoName,
                                defaultBranch = defaultBranch,
                                stars = stars,
                                forks = forks,
                                language = language,
                                topics = JsonUtils.topicsToString(topics),
                                tags = JsonUtils.tagsToString(tags),
                                commitId = commitId
                            )
                            if (isEdit) viewModel.updateApp(entry) else viewModel.insertApp(entry)
                            viewModel.resetFetchState()
                            onSaved()
                        }
                    ) {
                        Text("Save", fontWeight = FontWeight.Bold)
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(shape = RoundedCornerShape(16.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "GitHub Repository",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedTextField(
                        value = githubUrl,
                        onValueChange = { githubUrl = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("GitHub URL") },
                        placeholder = { Text("https://github.com/owner/repo") },
                        leadingIcon = { Icon(Icons.Default.Link, contentDescription = null) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri)
                    )
                    Button(
                        onClick = { viewModel.fetchFromGitHub(githubUrl) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = githubUrl.isNotBlank() && fetchState !is FetchState.Loading
                    ) {
                        if (fetchState is FetchState.Loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Fetching...")
                        } else {
                            Icon(Icons.Default.CloudDownload, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Fetch from GitHub")
                        }
                    }
                    if (fetchState is FetchState.Success) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                "Data fetched! Fields pre-filled below. You can edit any field.",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            Card(shape = RoundedCornerShape(16.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "App Details",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AppIcon(
                            name = name.ifBlank { "?" },
                            iconPath = iconPath,
                            size = 64.dp,
                            cornerRadius = 10.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Icon",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = when {
                                    iconPath == null -> "No icon set"
                                    iconPath!!.startsWith("http") -> "GitHub avatar"
                                    else -> "Local file"
                                },
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        OutlinedButton(onClick = { imagePicker.launch("image/*") }) {
                            Icon(Icons.Default.Image, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Pick")
                        }
                    }

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Name *") },
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Description") },
                        minLines = 2,
                        maxLines = 4
                    )

                    OutlinedTextField(
                        value = buildDateMillis?.let { dateFormat.format(Date(it)) } ?: "",
                        onValueChange = {},
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Build Date") },
                        placeholder = { Text("Pick a date...") },
                        readOnly = true,
                        trailingIcon = {
                            IconButton(onClick = { showDatePicker = true }) {
                                Icon(Icons.Default.DateRange, contentDescription = "Pick date")
                            }
                        }
                    )
                }
            }

            Card(shape = RoundedCornerShape(16.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Tags",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "Add custom tags to categorize this entry (e.g. \"work\", \"learning\", \"open-source\")",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = tagInput,
                        onValueChange = {
                            if (it.endsWith(",") || it.endsWith(" ")) {
                                addTag(it.dropLast(1))
                            } else {
                                tagInput = it
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Add tag") },
                        placeholder = { Text("Type and press Enter or comma...") },
                        leadingIcon = { Icon(Icons.Default.Label, contentDescription = null) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { addTag(tagInput) }),
                        trailingIcon = {
                            if (tagInput.isNotBlank()) {
                                IconButton(onClick = { addTag(tagInput) }) {
                                    Icon(Icons.Default.Add, contentDescription = "Add tag")
                                }
                            }
                        }
                    )
                    if (tags.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            tags.forEach { tag ->
                                InputChip(
                                    selected = false,
                                    onClick = {},
                                    label = { Text(tag) },
                                    trailingIcon = {
                                        IconButton(
                                            onClick = { tags = tags.filter { it != tag } },
                                            modifier = Modifier.size(18.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Close,
                                                contentDescription = "Remove tag",
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Card(shape = RoundedCornerShape(16.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "My Notes",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Notes (optional)") },
                        placeholder = { Text("Add personal notes about this app...") },
                        minLines = 3
                    )
                }
            }

            if (!readmeContent.isNullOrBlank()) {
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
                                "README Preview",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            TextButton(
                                onClick = { viewModel.fetchFromGitHub(githubUrl) },
                                enabled = githubUrl.isNotBlank()
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Re-fetch")
                            }
                        }
                        Text(
                            text = readmeContent!!.take(600) + if (readmeContent!!.length > 600) "\n..." else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    buildDateMillis = datePickerState.selectedDateMillis
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
