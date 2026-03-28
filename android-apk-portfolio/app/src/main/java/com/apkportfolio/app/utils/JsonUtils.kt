package com.apkportfolio.app.utils

import com.apkportfolio.app.data.local.AppEntry
import com.apkportfolio.app.data.local.AppEntryHistory
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

data class AppEntryExport(
    val entry: AppEntry,
    val history: List<AppEntryHistory> = emptyList()
)

data class PortfolioExport(
    val version: Int = 2,
    val apps: List<AppEntryExport>
)

object JsonUtils {
    private val gson = Gson()

    fun exportToJson(apps: List<AppEntry>, historyMap: Map<String, List<AppEntryHistory>> = emptyMap()): String {
        val exports = apps.map { app ->
            AppEntryExport(
                entry = app,
                history = historyMap[app.id] ?: emptyList()
            )
        }
        return gson.toJson(PortfolioExport(apps = exports))
    }

    fun importFromJson(json: String): List<AppEntry>? {
        return try {
            val portfolio = gson.fromJson(json, PortfolioExport::class.java)
            portfolio.apps.map { it.entry }
        } catch (e: Exception) {
            try {
                val type = object : TypeToken<List<AppEntry>>() {}.type
                gson.fromJson(json, type)
            } catch (e2: Exception) {
                null
            }
        }
    }

    fun importHistoryFromJson(json: String): Map<String, List<AppEntryHistory>> {
        return try {
            val portfolio = gson.fromJson(json, PortfolioExport::class.java)
            portfolio.apps.associate { it.entry.id to it.history }
        } catch (e: Exception) {
            emptyMap()
        }
    }

    fun topicsToString(topics: List<String>): String = topics.joinToString(",")

    fun stringToTopics(topics: String?): List<String> =
        topics?.split(",")?.filter { it.isNotBlank() } ?: emptyList()

    fun tagsToString(tags: List<String>): String = tags.joinToString(",")

    fun stringToTags(tags: String?): List<String> =
        tags?.split(",")?.map { it.trim() }?.filter { it.isNotBlank() } ?: emptyList()
}
