# APK Portfolio Manager

<p align="center">
  <img src="screenshots/banner.png" alt="APK Portfolio Manager" width="100%"/>
</p>

> A developer-focused Android app built with **Jetpack Compose** to manage GitHub repositories and local APK files in one place — with a built-in source code explorer, full README rendering (images + GIFs), APK version history, tagging, full-backup portability, and more.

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
- Add any public (or private, with token) GitHub repository via `owner/repo` format
- Automatically fetches and displays:
  - Repository name, owner, description
  - Stars, forks, primary language, default branch
  - Latest commit SHA (clickable — opens that exact commit on GitHub)
- One-tap **Update** button on the detail screen re-fetches all GitHub data and saves a history snapshot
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

### Tagging System
- Add one or more free-form tags to any portfolio entry
- Filter chips appear on the home screen showing all tags in use — tap any chip to filter the list to only entries with that tag
- Tags are stored in the database and included in all export/backup formats

### History Snapshots
- Every time you tap **Update** on a detail screen, a full snapshot of that app's GitHub data is saved automatically
- Dedicated **History screen** — tap the History button to view all past snapshots in reverse chronological order
- Each snapshot shows: repo stats, description, commit SHA, and the date recorded
- Commit SHAs in both the detail screen and history screen are **tappable** — opens the exact commit on `github.com` in your browser

### App Icons
- Tap any portfolio-level app icon (in list cards or the detail screen header) to open an action dialog:
  - **Save to Folder** — system folder picker, choose any destination
  - **Share / Download** — standard share sheet
- Same dialog available for APK-version icons (Base64-decoded on the fly)

### Home Screen
- Toggle between **List view** and **Grid view** (2-column)
- Real-time **search** across all entries by name
- **Sort** by: name, build date, last modified date
- **Left-swipe** to delete — shows a confirmation dialog ("Delete `AppName`? This cannot be undone.") before removing the entry
- **Right-swipe** to open Source Explorer
- Quick stats: total apps, total APK versions tracked

### Installed Apps Picker
- When adding or editing an entry, open the **Installed Apps** picker to pre-fill the icon from any app already installed on the device
- Search by app name
- "Hide system apps" toggle (default: on)
- Shows filtered count
- Full 42 dp app icons loaded from the package manager

### Data Portability — Two Formats

#### 1. JSON Export / Import (metadata only)
- Export the entire portfolio to a single JSON snapshot (v2 format including history)
- Import a JSON snapshot to restore or migrate metadata to a new device
- APK binary files are **not** included — see `.portfolio` below for full binary backup

#### 2. Full Backup — `.portfolio` File (everything)
> See the dedicated section below for the full technical explanation.

- One option in the Sort / Import menu: **Special Export (.portfolio)**
- Includes **all metadata AND all APK binary files AND all app icons**
- 100% faithful restore — nothing is lost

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
│   ├── 3_1.apk                       ← APK binary (appId_versionId.apk)
│   ├── 3_2.apk
│   ├── 7_1.apk
│   └── ...                           ← one file per tracked APK version
│
└── icons/
    ├── 3_icon.png                    ← portfolio-level icon (appId_icon.png)
    ├── 7_icon.png
    └── ...                           ← only icons stored as local files
```

**APK-version icons** (extracted by `PackageManager` at import time) are already stored as Base64 strings inside the database, so they travel inside `portfolio.json` and do not need a separate file in the `icons/` folder.

### `portfolio.json` structure

```json
{
  "formatVersion": 1,
  "exportedAt": "2026-03-28T14:30:00Z",
  "apps": [
    {
      "id": 3,
      "appName": "My App",
      "repoUrl": "owner/repo",
      "description": "...",
      "tags": ["kotlin", "compose"],
      "notes": "personal notes here",
      "commitId": "a3f92b1c...",
      "iconZipPath": "icons/3_icon.png",
      "apkVersions": [
        {
          "id": 1,
          "versionName": "1.0.0",
          "packageName": "com.example.myapp",
          "apkLabel": "My App",
          "apkZipPath": "apks/3_1.apk",
          "apkIconBase64": "iVBORw0KGgo..."
        }
      ],
      "history": [
        {
          "recordedAt": "2026-03-28T14:00:00Z",
          "stars": 42,
          "forks": 7,
          "commitId": "a3f92b1c...",
          "description": "..."
        }
      ]
    }
  ]
}
```

### Export flow (step by step)

1. On the home screen, tap **Sort** → **Special Export (.portfolio)**
2. A dialog opens with two options: **Create Backup** and **Import Backup**
3. Tap **Create Backup** → the Android system folder picker opens
4. Navigate to your chosen destination (Downloads, SD card, Google Drive, etc.)
5. The filename is pre-filled as `portfolio_YYYYMMDD_HHMMSS.portfolio` — rename if you wish
6. Tap Save — the app then:
   - Queries every app entry, APK version, and history snapshot from the Room database
   - Copies each APK binary file into `apks/` inside the ZIP
   - Copies each portfolio-level icon file into `icons/` inside the ZIP
   - Writes `portfolio.json` with all metadata and references to the ZIP paths
   - Streams the complete ZIP to the URI you selected
7. A success message confirms the backup is complete

### Import flow (step by step)

1. Tap **Sort** → **Special Export (.portfolio)** → **Import Backup**
2. The Android system file picker opens, filtered to `.portfolio` files
3. Select your backup file
4. The app:
   - Reads and unzips the archive from the selected URI
   - Extracts all APK binaries back to the app's private internal storage
   - Copies icon files back to their original locations
   - Restores every app entry, APK version, history snapshot, and tag into the Room database
5. The home screen refreshes — everything appears exactly as it was when the backup was made

### Why not JSON?

| Feature | JSON export | `.portfolio` backup |
|---|---|---|
| App metadata, tags, notes | Yes | Yes |
| History snapshots | Yes (v2 format) | Yes |
| APK binary files | **No** | **Yes** |
| Portfolio app icons (file) | **No** | **Yes** |
| APK version icons (Base64) | Yes | Yes |
| Single file, shareable | Yes | Yes |
| Can restore on a new device | Partial | **Full** |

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
| Language | Kotlin | 1.9.22 |
| UI Toolkit | Jetpack Compose + Material 3 | BOM 2024.02.00 |
| Architecture | MVVM + Clean Architecture | — |
| Dependency Injection | Hilt (Dagger) | 2.50 |
| Navigation | Compose Navigation | 2.7.x |
| Local Database | Room | 2.6.1 |
| Networking | Retrofit 2 + OkHttp | 2.9.0 / 4.12.0 |
| Image Loading | Coil 2 (+ GIF support) | 2.5.0 |
| Markdown Rendering | Multiplatform Markdown Renderer (mikepenz) | 0.30.0 |
| Security | AndroidX Security Crypto (EncryptedSharedPreferences) | 1.1.0-alpha06 |
| Serialization | Gson | 2.10.1 |
| Backup Format | `java.util.zip` (built-in) | — |
| Date / Time | kotlinx-datetime | 0.5.0 |

---

## Architecture

The app follows the **MVVM** pattern with **Clean Architecture** layering:

```
┌─────────────────────────────────────────────────────────────┐
│                      UI Layer (Compose)                      │
│  AppListScreen  AppDetailScreen  SourceCodeExplorer          │
│  AddEditScreen  HistoryScreen    SettingsScreen              │
└──────────────────────────┬──────────────────────────────────┘
                           │ observes state
┌──────────────────────────▼──────────────────────────────────┐
│                  ViewModel Layer (Hilt)                      │
│   AppViewModel   AppDetailViewModel   SourceCodeViewModel    │
└──────────────────────────┬──────────────────────────────────┘
                           │ calls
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
```

---

## Project Structure

```
android-apk-portfolio/
app/src/main/java/com/apkportfolio/app/
├── data/
│   ├── local/
│   │   ├── AppDatabase.kt          # Room database (v3)
│   │   ├── AppEntry.kt             # Repository entry entity (tags, commitId)
│   │   ├── ApkVersion.kt           # APK version entity
│   │   ├── AppEntryHistory.kt      # History snapshot entity
│   │   ├── AppDao.kt               # Repository CRUD operations
│   │   ├── ApkVersionDao.kt        # APK version CRUD operations
│   │   └── AppEntryHistoryDao.kt   # History snapshot CRUD operations
│   ├── remote/
│   │   ├── GitHubApi.kt            # Retrofit interface for GitHub API
│   │   └── GitHubModels.kt         # API response data classes (commit SHA)
│   └── repository/
│       └── AppRepository.kt        # Coordinates local + remote data
│
├── di/
│   └── AppModule.kt                # Hilt module: DB, Retrofit, utils
│
├── ui/
│   ├── screens/
│   │   ├── AppListScreen.kt        # Home screen (list + grid, search, sort, swipe, tag chips)
│   │   ├── AppDetailScreen.kt      # Detail screen (Update, History, Install, icon tap)
│   │   ├── AddEditAppScreen.kt     # Add / edit entry (tag chip input)
│   │   ├── HistoryScreen.kt        # History snapshots + clickable commit SHAs
│   │   ├── SourceCodeExplorerScreen.kt  # GitHub file tree browser
│   │   └── SettingsScreen.kt       # Token settings, about
│   ├── components/
│   │   ├── AppEntryCard.kt         # List-view card (tags, commit badge, icon tap)
│   │   ├── AppEntryGridCard.kt     # Grid-view card
│   │   ├── ApkVersionCard.kt       # APK version card (Install, icon tap)
│   │   ├── IconActionDialog.kt     # Save-to-folder / share dialog for icons
│   │   ├── MarkdownContent.kt      # Markdown renderer (Coil images + GIFs)
│   │   └── ImportJsonDialog.kt     # JSON import dialog
│   ├── theme/
│   │   ├── Color.kt
│   │   ├── Theme.kt
│   │   └── Type.kt
│   ├── AppNavigation.kt            # Compose navigation graph + routes (History route)
│   ├── AppViewModel.kt             # Home screen state + actions (tagFilter, UpdateState)
│   ├── AppDetailViewModel.kt       # Detail screen state + actions
│   └── SourceCodeViewModel.kt      # Source explorer state + navigation
│
├── utils/
│   ├── ApkManager.kt               # APK import, extraction, sharing, install intent
│   ├── JsonUtils.kt                # JSON export v2 (with history) + import
│   ├── PortfolioBackup.kt          # .portfolio ZIP backup: export + import
│   └── SecurePreferences.kt        # EncryptedSharedPreferences wrapper
│
└── ApkPortfolioApp.kt              # Application class (Coil + Hilt setup)
```

---

## Getting Started

### Prerequisites

- Android Studio **Hedgehog (2023.1.1)** or later
- **JDK 17**
- Android SDK **35** (min SDK 26)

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
./gradlew test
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
5. Open the app → **Settings** → paste it in

The token is encrypted using **Android Keystore** via `EncryptedSharedPreferences` and never leaves the device.

---

## Permissions

| Permission | Why |
|---|---|
| `INTERNET` | GitHub API and README image loading |
| `READ_EXTERNAL_STORAGE` | Import APK files from device storage (API < 33) |
| `READ_MEDIA_IMAGES` | Import APK files on API 33+ |
| `WRITE_EXTERNAL_STORAGE` | Legacy support (API < 29) |
| `REQUEST_INSTALL_PACKAGES` | Trigger system installer for stored APK files |
| `FileProvider` | Sharing stored APK files and icons securely to other apps |

> The `.portfolio` backup uses the Android **Storage Access Framework** (system folder/file picker) — no additional storage permissions are needed on Android 10+.

---

## GitHub Actions CI

The `.github/workflows/android-build.yml` workflow runs automatically on every **push** and **pull request**:

1. Checks out the code
2. Sets up JDK 17
3. Runs `./gradlew assembleDebug` to build the app
4. Runs `./gradlew test` for unit tests
5. Uploads the debug APK as a **workflow artifact** (retained 14 days)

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

Copyright (c) 2024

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
