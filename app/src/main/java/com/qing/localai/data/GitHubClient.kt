package com.qing.localai.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import java.net.HttpURLConnection
import java.net.URL

data class GitHubUser(
    val login: String,
    val name: String,
    val bio: String = "",
    val publicRepos: Int = 0,
    val privateRepos: Int = 0,
    val planName: String = "",
    val avatarUrl: String = "",
)

data class GitHubRepo(
    val fullName: String,
    val description: String,
    val privateRepo: Boolean,
    val stars: Int,
    val defaultBranch: String,
    val updatedAt: String,
)

data class GitHubRelease(
    val tag: String,
    val name: String,
    val notes: String,
    val apkUrl: String,
    val apkName: String,
    val apkSize: Long,
    val htmlUrl: String,
    val isApiAssetUrl: Boolean = false,
)

/**
 * Lightweight zero-dependency GitHub REST API client using Personal Access Tokens (PAT).
 * Supports both classic (`ghp_...`) and fine-grained (`github_pat_...`) tokens.
 */
object GitHubClient {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun verifyToken(token: String): Result<GitHubUser> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = token.trim()
            require(clean.isNotEmpty()) { "API key cannot be empty" }
            val body = httpGet("https://api.github.com/user", clean)
            val obj = json.parseToJsonElement(body).jsonObject
            val login = obj.str("login").ifBlank { error("Invalid GitHub user payload") }
            val plan = (obj["plan"] as? JsonObject)?.str("name").orEmpty()
            GitHubUser(
                login = login,
                name = obj.str("name").ifBlank { login },
                bio = obj.str("bio"),
                publicRepos = obj.intVal("public_repos"),
                privateRepos = obj.intVal("total_private_repos"),
                planName = plan,
                avatarUrl = obj.str("avatar_url"),
            )
        }
    }

    suspend fun listRepos(token: String): Result<List<GitHubRepo>> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = token.trim()
            require(clean.isNotEmpty()) { "Connect a GitHub API key first" }
            val body = httpGet("https://api.github.com/user/repos?sort=updated&per_page=20", clean)
            json.parseToJsonElement(body).jsonArray.mapNotNull { elem ->
                val obj = elem as? JsonObject ?: return@mapNotNull null
                val full = obj.str("full_name")
                if (full.isBlank()) return@mapNotNull null
                GitHubRepo(
                    fullName = full,
                    description = obj.str("description"),
                    privateRepo = obj["private"]?.jsonPrimitive?.booleanOrNull ?: false,
                    stars = obj.intVal("stargazers_count"),
                    defaultBranch = obj.str("default_branch").ifBlank { "main" },
                    updatedAt = obj.str("updated_at").take(10),
                )
            }
        }
    }

    suspend fun fetchLatestRelease(repo: String, token: String?): Result<GitHubRelease?> = withContext(Dispatchers.IO) {
        runCatching {
            val trimmedRepo = repo.trim().removePrefix("https://github.com/").trim('/')
            require(trimmedRepo.contains('/')) { "Enter repo as owner/name (e.g. you/qinai-mobile)" }
            val body = httpGet(
                url = "https://api.github.com/repos/$trimmedRepo/releases?per_page=10",
                token = token?.trim()?.takeIf { it.isNotEmpty() },
            )
            val releases = json.parseToJsonElement(body).jsonArray.mapNotNull { elem ->
                val obj = elem as? JsonObject ?: return@mapNotNull null
                if (obj["draft"]?.jsonPrimitive?.booleanOrNull == true) return@mapNotNull null
                val tag = obj.str("tag_name")
                if (tag.isBlank()) return@mapNotNull null
                val assets = obj["assets"]?.jsonArray.orEmpty()
                val apkAsset = assets
                    .mapNotNull { it as? JsonObject }
                    .firstOrNull { it.str("name").endsWith(".apk", ignoreCase = true) }

                val useApiAsset = !token.isNullOrBlank() && apkAsset != null && apkAsset.str("url").isNotBlank()
                val apkUrl = when {
                    useApiAsset -> apkAsset!!.str("url")
                    apkAsset != null -> apkAsset.str("browser_download_url")
                    else -> ""
                }
                GitHubRelease(
                    tag = tag,
                    name = obj.str("name").ifBlank { tag },
                    notes = obj.str("body").trim(),
                    apkUrl = apkUrl,
                    apkName = apkAsset?.str("name").orEmpty(),
                    apkSize = apkAsset?.get("size")?.jsonPrimitive?.longOrNull ?: 0L,
                    htmlUrl = obj.str("html_url"),
                    isApiAssetUrl = useApiAsset,
                )
            }
            // Prefer highest semver release that includes an APK asset, otherwise highest release overall.
            val withApk = releases.filter { it.apkUrl.isNotBlank() }
            (withApk.ifEmpty { releases }).maxWithOrNull { a, b -> OtaUpdater.compareVersions(a.tag, b.tag) }
        }
    }

    private fun httpGet(url: String, token: String?): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15000
            readTimeout = 20000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "QinAi-Android")
            setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            if (!token.isNullOrBlank()) {
                setRequestProperty("Authorization", "Bearer $token")
            }
        }
        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader()?.readText().orEmpty()
            if (code !in 200..299) {
                val hint = when (code) {
                    401 -> "GitHub rejected API key (HTTP 401). Check your token."
                    403 -> "GitHub access denied or rate limited (HTTP 403)."
                    404 -> "Repository or endpoint not found (HTTP 404)."
                    else -> "GitHub HTTP $code"
                }
                error(hint)
            }
            text
        } finally {
            conn.disconnect()
        }
    }

    private fun JsonObject.str(key: String): String =
        this[key]?.jsonPrimitive?.contentOrNull.orEmpty()

    private fun JsonObject.intVal(key: String): Int =
        this[key]?.jsonPrimitive?.intOrNull ?: 0
}
