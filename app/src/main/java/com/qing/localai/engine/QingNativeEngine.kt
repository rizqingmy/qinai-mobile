package com.qing.localai.engine

import com.qing.localai.model.ChatMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicBoolean

fun interface TokenCallback {
    fun onToken(chunk: String)
}

/**
 * Dual-backend inference engine for Qing:
 * 1) On-device ARM64 llama.cpp JNI (libqing_llama.so) — works 100% offline with zero external apps.
 * 2) Optional localhost Termux llama-server OpenAI-compatible SSE client.
 */
class QingNativeEngine {
    private val json = Json { ignoreUnknownKeys = true }
    private val serverStopFlag = AtomicBoolean(false)

    @Volatile
    var loadedModelPath: String? = null
        private set

    @Volatile
    var nativeAvailable: Boolean = false
        private set

    init {
        nativeAvailable = runCatching {
            System.loadLibrary("qing_llama")
            nativeInit()
            true
        }.getOrDefault(false)
    }

    private external fun nativeInit()
    private external fun nativeLoadModel(
        modelPath: String,
        nCtx: Int,
        nThreads: Int,
        useQ8Kv: Boolean,
        useFlashAttn: Boolean,
    ): Int

    private external fun nativeGenerate(
        prompt: String,
        maxTokens: Int,
        temperature: Float,
        topP: Float,
        topK: Int,
        repeatPenalty: Float,
        callback: TokenCallback,
    ): Int

    private external fun nativeStop()
    private external fun nativeUnload()
    private external fun nativeLastTokensPerSec(): Double
    private external fun nativeSystemInfo(): String

    fun systemInfo(): String =
        if (nativeAvailable) runCatching { nativeSystemInfo() }.getOrDefault("ARM64 CPU") else "Native library unavailable"

    suspend fun loadModel(
        modelPath: String,
        contextSize: Int,
        threads: Int,
        useQ8Kv: Boolean,
        useFlashAttn: Boolean,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!nativeAvailable) {
            return@withContext Result.failure(IllegalStateException("Native llama.cpp engine is not loaded"))
        }
        val rc = nativeLoadModel(modelPath, contextSize, threads, useQ8Kv, useFlashAttn)
        if (rc == 0) {
            loadedModelPath = modelPath
            Result.success(Unit)
        } else {
            loadedModelPath = null
            Result.failure(IllegalStateException("Failed to load GGUF (error code $rc). Check RAM headroom and file integrity."))
        }
    }

    suspend fun unload() = withContext(Dispatchers.IO) {
        if (nativeAvailable) {
            nativeUnload()
        }
        loadedModelPath = null
    }

    fun stop() {
        serverStopFlag.set(true)
        if (nativeAvailable) {
            nativeStop()
        }
    }

    suspend fun generateOnDevice(
        systemPrompt: String,
        history: List<ChatMessage>,
        enableThinking: Boolean,
        maxTokens: Int,
        temperature: Float,
        topP: Float,
        topK: Int,
        repeatPenalty: Float,
        onToken: (String) -> Unit,
    ): Result<Double> = withContext(Dispatchers.IO) {
        if (!nativeAvailable || loadedModelPath == null) {
            return@withContext Result.failure(IllegalStateException("No GGUF model loaded. Open the Models tab to load Qing-1.7B."))
        }
        val prompt = buildQwen3ChatMlPrompt(systemPrompt, history, enableThinking)
        val generated = nativeGenerate(
            prompt = prompt,
            maxTokens = maxTokens,
            temperature = temperature,
            topP = topP,
            topK = topK,
            repeatPenalty = repeatPenalty,
            callback = TokenCallback { chunk -> onToken(chunk) },
        )
        if (generated < 0) {
            Result.failure(IllegalStateException("Native generation error ($generated)"))
        } else {
            Result.success(nativeLastTokensPerSec())
        }
    }

    suspend fun generateViaLocalServer(
        baseUrl: String,
        systemPrompt: String,
        history: List<ChatMessage>,
        enableThinking: Boolean,
        maxTokens: Int,
        temperature: Float,
        topP: Float,
        onToken: (String) -> Unit,
    ): Result<Double> = generateViaOpenAiEndpoint(
        baseUrl = baseUrl,
        apiKey = null,
        modelId = "qinai",
        systemPrompt = systemPrompt,
        history = history,
        enableThinking = enableThinking,
        maxTokens = maxTokens,
        temperature = temperature,
        topP = topP,
        onToken = onToken,
    )

    suspend fun generateViaCloudApi(
        baseUrl: String,
        apiKey: String,
        modelId: String,
        systemPrompt: String,
        history: List<ChatMessage>,
        enableThinking: Boolean,
        maxTokens: Int,
        temperature: Float,
        topP: Float,
        onToken: (String) -> Unit,
    ): Result<Double> {
        if (apiKey.isBlank()) {
            return Result.failure(IllegalStateException("Add your Cloud API Key in Settings → Inference Backend first."))
        }
        return generateViaOpenAiEndpoint(
            baseUrl = baseUrl,
            apiKey = apiKey.trim(),
            modelId = modelId.trim().ifBlank { "gpt-4o-mini" },
            systemPrompt = systemPrompt,
            history = history,
            enableThinking = enableThinking,
            maxTokens = maxTokens,
            temperature = temperature,
            topP = topP,
            onToken = onToken,
        )
    }

    private suspend fun generateViaOpenAiEndpoint(
        baseUrl: String,
        apiKey: String?,
        modelId: String,
        systemPrompt: String,
        history: List<ChatMessage>,
        enableThinking: Boolean,
        maxTokens: Int,
        temperature: Float,
        topP: Float,
        onToken: (String) -> Unit,
    ): Result<Double> = withContext(Dispatchers.IO) {
        serverStopFlag.set(false)
        val cleanBase = baseUrl.trim().trimEnd('/')
        val endpoint = if (cleanBase.endsWith("/chat/completions")) {
            cleanBase
        } else if (cleanBase.endsWith("/v1") || cleanBase.contains("/openai")) {
            "$cleanBase/chat/completions"
        } else {
            "$cleanBase/v1/chat/completions"
        }
        val softTag = if (apiKey == null) {
            if (enableThinking) " /think" else " /no_think"
        } else {
            ""
        }
        val bodyJson = buildJsonObject {
            put("model", JsonPrimitive(modelId))
            put("stream", JsonPrimitive(true))
            put("max_tokens", JsonPrimitive(maxTokens))
            put("temperature", JsonPrimitive(temperature))
            put("top_p", JsonPrimitive(topP))
            put(
                "messages",
                buildJsonArray {
                    add(
                        buildJsonObject {
                            put("role", JsonPrimitive("system"))
                            put("content", JsonPrimitive(systemPrompt + softTag))
                        },
                    )
                    history.takeLast(14).forEach { msg ->
                        if (msg.answer.isNotBlank()) {
                            add(
                                buildJsonObject {
                                    put("role", JsonPrimitive(if (msg.isUser) "user" else "assistant"))
                                    put("content", JsonPrimitive(msg.answer))
                                },
                            )
                        }
                    }
                },
            )
        }.toString()

        val startNs = System.nanoTime()
        var chunks = 0
        var openedThink = false
        var closedThink = false
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 12000
                readTimeout = 120000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Accept", "text/event-stream")
                if (!apiKey.isNullOrBlank()) {
                    setRequestProperty("Authorization", "Bearer $apiKey")
                }
            }
            conn.outputStream.use { it.write(bodyJson.toByteArray(Charsets.UTF_8)) }

            val code = conn.responseCode
            if (code !in 200..299) {
                val errBody = runCatching { conn.errorStream?.bufferedReader()?.readText()?.take(220) }.getOrNull().orEmpty()
                return@withContext Result.failure(IllegalStateException("API HTTP $code: ${errBody.ifBlank { endpoint }}"))
            }

            BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { reader ->
                while (!serverStopFlag.get()) {
                    val line = reader.readLine() ?: break
                    if (!line.startsWith("data:")) continue
                    val payload = line.removePrefix("data:").trim()
                    if (payload == "[DONE]" || payload.isEmpty()) break
                    val parsed = runCatching { json.parseToJsonElement(payload).jsonObject }.getOrNull() ?: continue
                    val choices = parsed["choices"] as? JsonArray ?: continue
                    val delta = (choices.firstOrNull() as? JsonObject)?.get("delta")?.jsonObject ?: continue
                    val reasoning = delta["reasoning_content"]?.jsonPrimitive?.contentOrNull
                    val content = delta["content"]?.jsonPrimitive?.contentOrNull
                    if (!reasoning.isNullOrEmpty()) {
                        if (!openedThink) {
                            openedThink = true
                            onToken("<think>\n")
                        }
                        chunks++
                        onToken(reasoning)
                    }
                    if (!content.isNullOrEmpty()) {
                        if (openedThink && !closedThink) {
                            closedThink = true
                            onToken("\n</think>\n\n")
                        }
                        chunks++
                        onToken(content)
                    }
                }
            }
            val elapsedSec = ((System.nanoTime() - startNs) / 1e9).coerceAtLeast(0.01)
            Result.success(chunks / elapsedSec)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            conn?.disconnect()
        }
    }

    companion object {
        /**
         * Renders official Qwen3 / Qing ChatML with hybrid thinking support.
         * Strips past `<think>` traces from prior turns so mobile KV cache stays compact.
         */
        fun buildQwen3ChatMlPrompt(
            systemPrompt: String,
            history: List<ChatMessage>,
            enableThinking: Boolean,
        ): String {
            val sb = StringBuilder()
            val softTag = if (enableThinking) "/think" else "/no_think"
            val sysWithTag = if (systemPrompt.contains("/think") || systemPrompt.contains("/no_think")) {
                systemPrompt
            } else {
                "$systemPrompt $softTag"
            }

            sb.append("<|im_start|>system\n")
            sb.append(sysWithTag)
            sb.append("<|im_end|>\n")

            // Keep last 12 turns to protect 8GB RAM context budget
            for (msg in history.takeLast(12)) {
                if (msg.isStreaming && !msg.isUser) continue
                val role = if (msg.isUser) "user" else "assistant"
                sb.append("<|im_start|>").append(role).append("\n")
                sb.append(msg.answer)
                sb.append("<|im_end|>\n")
            }

            sb.append("<|im_start|>assistant\n")
            if (!enableThinking) {
                // Hard-disable thinking exactly as Qwen3's official Jinja template does
                sb.append("<think>\n\n</think>\n\n")
            }
            return sb.toString()
        }
    }
}
