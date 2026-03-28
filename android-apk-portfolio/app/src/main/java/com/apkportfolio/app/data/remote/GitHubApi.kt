package com.apkportfolio.app.data.remote

import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Path
import retrofit2.http.Query

interface GitHubApi {
    @GET("repos/{owner}/{repo}")
    suspend fun getRepo(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Header("Authorization") token: String?
    ): RepoResponse

    @GET("repos/{owner}/{repo}/readme")
    suspend fun getReadme(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Header("Authorization") token: String?
    ): ReadmeResponse

    @GET("repos/{owner}/{repo}/commits")
    suspend fun getLatestCommit(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Query("per_page") perPage: Int,
        @Header("Authorization") token: String?
    ): List<CommitResponse>

    @GET("repos/{owner}/{repo}/git/trees/{treeSha}")
    suspend fun getTree(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("treeSha") treeSha: String,
        @Query("recursive") recursive: Int = 1,
        @Header("Authorization") token: String?
    ): GitHubTreeResponse

    @GET("repos/{owner}/{repo}/git/blobs/{fileSha}")
    suspend fun getBlob(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("fileSha") fileSha: String,
        @Header("Authorization") token: String?
    ): GitHubBlobResponse
}
