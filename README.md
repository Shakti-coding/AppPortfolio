# APK Portfolio Manager

<p align="center">
  <img src="screenshots/banner.png" alt="APK Portfolio Manager" width="100%"/>
</p>

> A developer-focused Android app built with **Jetpack Compose** to manage GitHub repositories and local APK files in one place — with a built-in source code explorer, full README rendering (images + GIFs), APK version history, tagging, history snapshots, full binary backup via `.portfolio`, and more.

---

## Table of Contents

- [Features](#features)
- [Full Backup — `.portfolio` Format](#full-backup--portfolio-format)
- [Screenshots](#screenshots)
- [Tech Stack](#tech-stack)
- [Architecture](#architecture)
- [Project Structure](#project-structure)
- [Getting Started](#getting-started)
- [GitHub API Rate Limits](#github-api-rate-limits)
- [Permissions](#permissions)
- [GitHub Actions CI](#github-actions-ci)
- [Contributing](#contributing)
- [License](#license)

---

## Features

### GitHub Repository Management
- Add any public (or private, with token) GitHub repository via URL or `owner/repo` format
- Automatically fetches and displays:
  - Repository name, owner, **description**
  - Stars, forks, primary language, default branch
  - Latest commit SHA (clickable — opens that exact commit on GitHub)
- One-tap **Update** button on the detail screen re-fetches all GitHub data and saves a history snapshot before overwriting
- Fully rendered `README.md` — including **inline images**, **animated GIFs**, code blocks, tables, and all Markdown formatting
- GitHub Personal Access Token support (stored with Android Keystore-backed `EncryptedSharedPreferences`)

### Source Code Explorer
- Browse any repository's full file tree — just like GitHub's web interface
- **Right-swipe** any entry on the home screen to jump straight to its Source Explorer
- Breadcrumb navigation for moving up and down the directory hierarchy
- In-directory file search by name
- View file contents with monospace display
- Inline image and binary file previews
- One-tap copy of any file's contents to clipboard

### APK Version Tracking
- Import APK files from your device storage
- Automatic metadata extraction via Android `PackageManager`:
  - App label, package name, version name, version code, app icon
- Stored securely in the app's private internal storage
- Full version history maintained per repository entry
- **Install APK** button on each version card (with confirmation dialog) — triggers a system installer prompt
- Share any stored APK to other apps or devices via `FileProvider`
- Tap any APK icon to open a **Save / Share** dialog:
  - **Save to Folder** — Android system folder picker lets you choose any location
  - **Share / Download** — standard share sheet

### Installed Apps Picker
- When adding or editing an entry, open the **Installed Apps** picker to pre-fill the icon from any app already installed on the device
- Search by app name
- "Hide system apps" toggle (default: on)
- Shows filtered count
- Full 42 dp app icons loaded from the package manager

### Tagging System
- Add one or more free-form tags to any portfolio entry
- Filter chips appear on the home screen showing all tags in use — tap any chip to filter the list to only entries with that tag
- Tags are stored in the database and included in **all** export/backup formats (JSON and `.portfolio`)

### History Snapshots
- Every time you tap **Update** on a detail screen, a full snapshot of that app's GitHub data is saved automatically before the update overwrites it
- Dedicated **History screen** — tap the History button to view all past snapshots in reverse chronological order
- Each snapshot shows: repo stats, description, commit SHA, notes, tags, and the date recorded
- Commit SHAs in both the detail screen and history screen are **tappable** — opens the exact commit on `github.com` in your browser
- Delete individual history entries from the history screen

### App Icons
- Tap any portfolio-level app icon (in list cards or the detail screen header) to open an action dialog:
  - **Save to Folder** — system folder picker, choose any destination
  - **Share / Download** — standard share sheet
- Same dialog available for APK-version icons (Base64-decoded on the fly)

### Home Screen
- Toggle between **List view** and **Grid view** (2-column)
- Real-time **search** across all entries by name and description
- **Sort** by: Name A–Z, Build Date, Last Modified (default)
- Tag filter chips — tap any chip to instantly filter the list
- **Left-swipe** to delete — shows a confirmation dialog before removing the entry
- **Right-swipe** to open the Source Explorer for that entry
- Sort menu also contains all export and import options

### Data Portability — Two Formats

#### 1. JSON Export / Import (metadata + history, no APK binaries)
- Export the entire portfolio to a single JSON snapshot (v2 format)
- Includes: app name, **description**, GitHub URL, notes, tags, stars, forks, language, commit ID, build date, icon path, and full history snapshots
- Import a JSON snapshot to restore or migrate metadata to a new device
- APK binary files are **not** included — use `.portfolio` below for full binary backup

#### 2. Full Backup — `.portfolio` File (everything, including APK binaries)
> See the dedicated section below for the full technical explanation.

- Accessible via Sort menu → **Special Export (.portfolio)**
- Includes **all metadata + all APK binary files + all portfolio icons**
- Description, notes, tags, history, and every APK version — 100% faithful restore
- Nothing is left out

---

## Full Backup — `.portfolio` Format

### What it is

A `.portfolio` file is a **ZIP archive** with a custom extension. ZIP was chosen because it handles both binary files (APKs, images) and structured text (JSON) in a single self-contained file with no third-party library dependencies — Android has full built-in `java.util.zip` support.

### Contents of the archive

```
portfolio_20260328_143000.portfolio   ← the file you save / share
│
├── portfolio.json                    ← all structured metadata
│
├── apks/
│   ├── <appId>_<versionId>.apk       ← APK binary per tracked version
│   └── ...
│
└── icons/
    ├── <appId>_icon.png              ← portfolio-level icon per app
    └── ...
```

**APK-version icons** (extracted by `PackageManager` at import time) are stored as Base64 strings inside the database, so they travel inside `portfolio.json` and do not need a separate file in the `icons/` folder.

### `portfolio.json` structure

```json
{
  "formatVersion": 1,
  "exportedAt": "2026-03-28T14:30:00Z",
  "apps": [
    {
      "id": "uuid-string",
      "name": "My App",
      "description": "A short description of the repository",
      "githubUrl": "https://github.com/owner/repo",
      "notes": "personal notes here",
      "tags": "kotlin,compose",
      "commitId": "a3f92b1c",
      "buildDate": 1711638000000,
      "lastModified": 1711638000000,
      "createdAt": 1711638000000,
      "owner": "owner",
      "repoName": "repo",
      "defaultBranch": "main",
      "stars": 42,
      "forks": 7,
      "language": "Kotlin",
      "topics": "android,kotlin",
      "iconPath": "icons/uuid_icon.png",
      "iconZipPath": "icons/uuid_icon.png",
      "versions": [
        {
          "id": "uuid-string",
          "versionName": "1.0.0",
          "versionCode": 1,
          "packageName": "com.example.myapp",
          "apkLabel": "My App",
          "apkZipPath": "apks/appId_versionId.apk",
          "apkIconBase64": "iVBORw0KGgo...",
          "fileSize": 4194304,
          "addedAt": 1711638000000
        }
      ],
      "history": [
        {
          "id": "uuid-string",
          "name": "My App",
          "description": "...",
          "githubUrl": "https://github.com/owner/repo",
          "notes": "old notes",
          "stars": 38,
          "forks": 5,
          "commitId": "b2e81a0d",
          "buildDate": 1711000000000,
          "snapshotAt": 1711500000000
        }
      ]
    }
  ]
}
```

### Export flow (step by step)

1. On the home screen, tap the **Sort** icon → **Special Export (.portfolio)**
2. A dialog opens with two options: **Create Backup** and **Import Backup**
3. Tap **Create Backup** → the Android system folder picker opens
4. Navigate to your chosen destination (Downloads, SD card, Google Drive, etc.)
5. The filename is pre-filled as `portfolio_YYYYMMDD_HHMMSS.portfolio` — rename if you wish
6. Tap Save — the app then:
   - Queries every app entry, APK version, and history snapshot from the Room database
   - Copies each APK binary file into `apks/` inside the ZIP
   - Copies each portfolio-level icon file into `icons/` inside the ZIP
   - Writes `portfolio.json` with all metadata (including **description**, notes, tags, history) and references to the ZIP paths
   - Streams the complete ZIP to the URI you selected
7. A success dialog confirms the backup is complete

### Import flow (step by step)

1. Tap Sort → **Special Export (.portfolio)** → **Import Backup**
2. The Android system file picker opens — select your `.portfolio` file
3. The app:
   - Reads and extracts the ZIP archive from the selected URI
   - Extracts all APK binaries back to the app's private internal storage
   - Restores icon files back to internal storage
   - Re-inserts every app entry (with description, notes, tags), APK version, and history snapshot into the Room database
4. The home screen refreshes — everything appears exactly as it was when the backup was made

### JSON vs `.portfolio` comparison

| Feature | JSON export | `.portfolio` backup |
|---|---|---|
| App name, GitHub URL | Yes | Yes |
| App **description** | Yes | Yes |
| Notes, tags | Yes | Yes |
| Stars, forks, language, topics | Yes | Yes |
| Commit ID, build date | Yes | Yes |
| History snapshots | Yes | Yes |
| APK binary files | **No** | **Yes** |
| Portfolio app icons (file) | **No** | **Yes** |
| APK version icons (Base64) | Yes | Yes |
| Single shareable file | Yes | Yes |
| Full restore on a new device | Partial (metadata only) | **Complete** |

---

## Screenshots

| Home (List) | Home (Grid) | App Detail |
|---|---|---|
| ![](screenshots/home_list.png) | ![](screenshots/home_grid.png) | ![](screenshots/detail.png) |

| README View | Source Explorer | History Screen |
|---|---|---|
| ![](screenshots/readme.png) | ![](screenshots/source_explorer.png) | ![](screenshots/history.png) |

| JSON Export | .portfolio Backup | Icon Action |
|---|---|---|
| ![](screenshots/json_export.png) | ![](screenshots/portfolio_backup.png) | ![](screenshots/icon_action.png) |

> Add your screenshots to a `screenshots/` folder at the root of the repository.

---

## Tech Stack

| Layer | Technology | Version |
|---|---|---|
| Language | Kotlin | 2.0.21 |
| UI Toolkit | Jetpack Compose + Material 3 | BOM 2024.12.01 |
| Architecture | MVVM + Clean Architecture | — |
| Dependency Injection | Hilt (Dagger) | 2.54 |
| Navigation | Compose Navigation | 2.8.5 |
| Local Database | Room | 2.6.1 |
| Networking | Retrofit 2 + OkHttp | 2.11.0 / 4.12.0 |
| Image Loading | Coil 2 (+ GIF support) | 2.7.0 |
| Markdown Rendering | Multiplatform Markdown Renderer (mikepenz) | 0.30.0 |
| Security | AndroidX Security Crypto (EncryptedSharedPreferences) | 1.1.0 |
| Serialization | Gson | 2.11.0 |
| Backup Format | `java.util.zip` (built-in) | — |
| Date / Time | kotlinx-datetime | 0.6.1 |

---

## Architecture

The app follows the **MVVM** pattern with **Clean Architecture** layering:

```
┌─────────────────────────────────────────────────────────────┐
│                      UI Layer (Compose)                      │
│  AppListScreen  AppDetailScreen  SourceCodeExplorerScreen    │
│  AddEditAppScreen  HistoryScreen  SettingsScreen             │
└──────────────────────────┬──────────────────────────────────┘
                           │ observes StateFlow
┌──────────────────────────▼──────────────────────────────────┐
│                  ViewModel Layer (Hilt)                      │
│   AppViewModel        SourceCodeViewModel                    │
└──────────────────────────┬──────────────────────────────────┘
                           │ calls suspend / Flow functions
┌──────────────────────────▼──────────────────────────────────┐
│                    Repository Layer                          │
│   AppRepository  (single source of truth)                   │
└──────────────┬───────────────────────┬──────────────────────┘
               │                       │
┌──────────────▼─────────┐   ┌─────────▼────────────────────┐
│   Local (Room DB)      │   │   Remote (GitHub REST API)   │
│   AppDao               │   │   GitHubApi (Retrofit)       │
│   ApkVersionDao        │   │   GitHubModels               │
│   AppEntryHistoryDao   │   └──────────────────────────────┘
└────────────────────────┘
         │
┌────────▼───────────────┐
│   Utils                │
│   ApkManager           │
│   PortfolioBackup      │
│   JsonUtils            │
│   SecurePreferences    │
└────────────────────────┘
```

---

## Project Structure

```
android-apk-portfolio/
app/src/main/java/com/apkportfolio/app/
├── data/
│   ├── local/
│   │   ├── AppDatabase.kt            # Room database (v3, 3 entities)
│   │   ├── AppEntry.kt               # Repository entry entity
│   │   │                             #   (name, description, notes, tags, commitId, iconPath, …)
│   │   ├── ApkVersion.kt             # APK version entity
│   │   │                             #   (versionName, versionCode, apkPath, apkIconBase64, …)
│   │   ├── AppEntryHistory.kt        # History snapshot entity
│   │   │                             #   (all AppEntry fields + snapshotAt timestamp)
│   │   ├── AppDao.kt                 # CRUD + sort/search queries for app entries
│   │   ├── ApkVersionDao.kt          # CRUD + getAllForApp() for APK versions
│   │   └── AppEntryHistoryDao.kt     # CRUD + getAllForApp() + countForApp() for history
│   ├── remote/
│   │   ├── GitHubApi.kt              # Retrofit interface (repo, readme, commits, tree, blob)
│   │   ├── GitHubModels.kt           # API response data classes
│   │   └── FetchedData.kt            # Unified result model for GitHub fetch
│   └── repository/
│       └── AppRepository.kt          # Coordinates Room DB + GitHub API + ApkManager
│
├── di/
│   ├── DatabaseModule.kt             # Hilt module: Room DB, DAOs, sample data on first create
│   └── NetworkModule.kt              # Hilt module: Retrofit, OkHttp, GitHubApi
│
├── ui/
│   ├── screens/
│   │   ├── AppListScreen.kt          # Home screen (list/grid, search, sort, swipe, tag chips,
│   │   │                             #   JSON export/import, .portfolio backup)
│   │   ├── AppDetailScreen.kt        # Detail (Update from GitHub, Install APK, icon tap,
│   │   │                             #   History button, clickable commit SHA)
│   │   ├── AddEditAppScreen.kt       # Add / edit entry (tag chip input, installed apps picker)
│   │   ├── HistoryScreen.kt          # Past snapshots in reverse order, delete individual entries
│   │   ├── SourceCodeExplorerScreen.kt  # GitHub file tree browser with breadcrumb nav
│   │   └── SettingsScreen.kt         # GitHub token settings, about
│   ├── components/
│   │   ├── AppEntryCard.kt           # List-view card (description, tags, commit badge, icon tap)
│   │   ├── AppEntryGridCard.kt       # Grid-view card (2-column layout)
│   │   ├── ApkVersionCard.kt         # APK version card (Install, Share, icon tap)
│   │   ├── IconActionDialog.kt       # Save-to-folder / share dialog for icons
│   │   ├── MarkdownContent.kt        # Markdown renderer (Coil images + GIF support)
│   │   ├── ImportJsonDialog.kt       # JSON import dialog (paste JSON)
│   │   └── PortfolioBackupDialog.kt  # .portfolio backup dialog (Create Backup / Import Backup)
│   ├── theme/
│   │   ├── Color.kt
│   │   ├── Theme.kt
│   │   └── Type.kt
│   ├── AppNavigation.kt              # Compose navigation graph + all routes
│   ├── AppViewModel.kt               # Home screen state + all actions
│   │                                 #   (SortOption, BackupState, ApkImportState, …)
│   └── SourceCodeViewModel.kt        # Source explorer state + tree navigation
│
├── utils/
│   ├── ApkManager.kt                 # APK copy, metadata extraction, share/install intents
│   ├── JsonUtils.kt                  # JSON export v2 (with history + description) + import
│   ├── PortfolioBackup.kt            # .portfolio ZIP: full export + full import
│   └── SecurePreferences.kt          # EncryptedSharedPreferences wrapper for GitHub token
│
└── ApkPortfolioApp.kt                # Application class (Hilt + Coil setup)
```

---

## Getting Started

### Prerequisites

- Android Studio **Hedgehog (2023.1.1)** or later
- **JDK 17**
- Android SDK **35** (min SDK 26 — Android 8.0+)

### Clone & Run

```bash
# Clone
git clone https://github.com/your-username/apk-portfolio-manager.git

# Open the android-apk-portfolio/ folder in Android Studio
# Let Gradle sync complete
# Run on a device or emulator (API 26+)
```

### Build Debug APK

```bash
cd android-apk-portfolio
./gradlew assembleDebug
```

Output: `app/build/outputs/apk/debug/app-debug.apk`

### Run Unit Tests

```bash
./gradlew testDebugUnitTest
```

---

## GitHub API Rate Limits

| Mode | Requests / Hour |
|---|---|
| No token (anonymous) | 60 |
| Personal Access Token | 5,000 |

**To set your token:**
1. Go to **GitHub → Settings → Developer settings → Personal access tokens → Tokens (classic)**
2. Click **Generate new token**
3. Select **`public_repo`** scope (read-only for public repos is enough)
4. Copy the token
5. Open the app → **Settings** (top-right gear icon) → paste it in

The token is encrypted using **Android Keystore** via `EncryptedSharedPreferences` and never leaves the device.

---

## Permissions

| Permission | Why |
|---|---|
| `INTERNET` | GitHub API calls and README image loading |
| `READ_EXTERNAL_STORAGE` | Import APK files from device storage (API < 33) |
| `READ_MEDIA_IMAGES` | Import APK files on API 33+ |
| `WRITE_EXTERNAL_STORAGE` | Legacy support (API < 29) |
| `REQUEST_INSTALL_PACKAGES` | Trigger system installer for stored APK files |
| `FileProvider` | Sharing stored APK files and icons securely to other apps |

> The `.portfolio` backup and JSON export/import both use the Android **Storage Access Framework** (system folder/file picker) — no additional storage permissions are needed on Android 10+.

---

## GitHub Actions CI

The `.github/workflows/android-build.yml` workflow runs automatically on every **push** to `main`/`master`/`develop` and on every **pull request**:

1. **Checkout** — checks out the repository
2. **JDK 17** — sets up Temurin JDK 17 (required by AGP 8.x)
3. **Gradle cache** — caches `~/.gradle` to speed up subsequent builds
4. **Bootstrap Gradle Wrapper JAR** — downloads the exact Gradle version from `gradle-wrapper.properties` and regenerates the wrapper JAR (since binary JARs are not committed)
5. **Accept Android SDK licences** — non-interactive licence acceptance
6. **Install SDK components** — installs `platforms;android-35` and `build-tools;35.0.0`
7. **Create `local.properties`** — writes `sdk.dir` so Gradle can find the SDK
8. **Validate Gradle Wrapper** — checksum validation via `gradle/actions/wrapper-validation@v4`
9. **Compile sources** — `./gradlew compileDebugKotlin` (fast compile check)
10. **Unit tests** — `./gradlew testDebugUnitTest`
11. **Assemble debug APK** — `./gradlew assembleDebug`
12. **Upload APK artifact** — stores the debug APK for 30 days (accessible from the Actions tab)
13. **Upload test results** — stores test reports for 14 days

---

## Contributing

Pull requests are welcome. For major changes, please open an issue first to discuss what you would like to change.

```bash
# Fork → clone → branch
git checkout -b feature/your-feature-name

# Make changes → commit
git commit -m "feat: add your feature"

# Push → open PR
git push origin feature/your-feature-name
```

Please follow the existing code style (MVVM, Hilt DI, Compose UI patterns).

---

## License

```
MIT License

Copyright (c) 2026

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```

---

## Acknowledgements

- [Jetpack Compose](https://developer.android.com/jetpack/compose) — Modern Android UI toolkit
- [Hilt](https://dagger.dev/hilt/) — Dependency injection
- [Room](https://developer.android.com/training/data-storage/room) — Local database
- [Coil](https://coil-kt.github.io/coil/) — Image loading + GIF support
- [Retrofit](https://square.github.io/retrofit/) — Type-safe HTTP client
- [Multiplatform Markdown Renderer](https://github.com/mikepenz/multiplatform-markdown-renderer) — README rendering
- [GitHub REST API v3](https://docs.github.com/en/rest) — Repository data source
