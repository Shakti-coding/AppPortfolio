package com.apkportfolio.app.data.local

object SampleData {
    fun getSampleEntries(): List<AppEntry> = listOf(
        AppEntry(
            id = "sample-1",
            name = "Retrofit",
            description = "Type-safe HTTP client for Android and Java by Square.",
            buildDate = 1704067200000L, // 2024-01-01
            githubUrl = "https://github.com/square/retrofit",
            readmeContent = "# Retrofit\n\nType-safe HTTP client for Android and the JVM.\n\n## Usage\n\n```kotlin\nval retrofit = Retrofit.Builder()\n    .baseUrl(\"https://api.example.com/\")\n    .build()\n```\n\n## Download\n\nGradle:\n```groovy\nimplementation 'com.squareup.retrofit2:retrofit:2.11.0'\n```",
            iconPath = "https://avatars.githubusercontent.com/u/82592",
            notes = "Great library for network calls. Using it in all my projects.",
            owner = "square",
            repoName = "retrofit",
            defaultBranch = "master",
            stars = 43000,
            forks = 7300,
            language = "Java",
            topics = "http,rest,android,java,kotlin"
        ),
        AppEntry(
            id = "sample-2",
            name = "Coil",
            description = "Image loading for Android backed by Kotlin Coroutines.",
            buildDate = 1706745600000L, // 2024-02-01
            githubUrl = "https://github.com/coil-kt/coil",
            readmeContent = "# Coil\n\nAn image loading library for Android backed by Kotlin Coroutines.\n\n## Features\n\n- **Fast**: Coil performs a number of optimizations.\n- **Lightweight**: Coil adds ~2000 methods to your APK.\n- **Easy to use**: Coil's API leverages Kotlin's language features.\n\n## Usage\n\n```kotlin\nAsyncImage(\n    model = \"https://example.com/image.jpg\",\n    contentDescription = null\n)\n```",
            iconPath = "https://avatars.githubusercontent.com/u/52722434",
            notes = "Best image loading library for Compose. Supports GIF and SVG.",
            owner = "coil-kt",
            repoName = "coil",
            defaultBranch = "main",
            stars = 10500,
            forks = 660,
            language = "Kotlin",
            topics = "android,kotlin,coroutines,image-loading,compose"
        )
    )
}
