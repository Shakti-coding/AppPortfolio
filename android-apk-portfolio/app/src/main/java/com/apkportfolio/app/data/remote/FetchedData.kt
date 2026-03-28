package com.apkportfolio.app.data.remote

data class FetchedData(
    val name: String,
    val description: String?,
    val avatarUrl: String,
    val readme: String?,
    val latestCommitDate: Long?,
    val owner: String,
    val repoName: String,
    val defaultBranch: String,
    val githubUrl: String,
    val stars: Int = 0,
    val forks: Int = 0,
    val language: String? = null,
    val topics: List<String> = emptyList(),
    val commitId: String? = null
)
