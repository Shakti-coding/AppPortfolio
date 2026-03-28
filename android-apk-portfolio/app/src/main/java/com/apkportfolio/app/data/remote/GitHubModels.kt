package com.apkportfolio.app.data.remote

import com.google.gson.annotations.SerializedName

data class RepoResponse(
    val name: String,
    val description: String?,
    @SerializedName("html_url") val htmlUrl: String,
    @SerializedName("default_branch") val defaultBranch: String,
    val owner: OwnerResponse,
    val topics: List<String> = emptyList(),
    @SerializedName("stargazers_count") val stars: Int = 0,
    @SerializedName("forks_count") val forks: Int = 0,
    val language: String? = null
)

data class OwnerResponse(
    val login: String,
    @SerializedName("avatar_url") val avatarUrl: String
)

data class ReadmeResponse(
    val content: String,
    val encoding: String
)

data class CommitResponse(
    val sha: String,
    val commit: CommitDetailResponse
)

data class CommitDetailResponse(
    val committer: CommitterResponse?,
    val author: CommitterResponse?
)

data class CommitterResponse(
    val date: String?
)

data class GitHubTreeResponse(
    val sha: String,
    val tree: List<GitHubTreeItem>,
    val truncated: Boolean = false
)

data class GitHubTreeItem(
    val path: String,
    val mode: String,
    val type: String,
    val sha: String,
    val size: Long? = null,
    val url: String
)

data class GitHubBlobResponse(
    val content: String,
    val encoding: String,
    val sha: String,
    val size: Long
)
