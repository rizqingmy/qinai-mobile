package com.qing.localai.data

import android.content.Context
import com.qing.localai.model.ChatMessage
import com.qing.localai.model.ChatMode
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
data class SavedMessage(
    val id: Long,
    val isUser: Boolean,
    val answer: String,
    val thinking: String = "",
    val tokensPerSec: Double = 0.0,
    val modeName: String = ChatMode.CODING.name,
)

@Serializable
data class ChatSession(
    val id: String,
    val title: String,
    val modeName: String = ChatMode.CODING.name,
    val characterId: String = "keqing",
    val updatedAtMs: Long = System.currentTimeMillis(),
    val messages: List<SavedMessage> = emptyList(),
)

/**
 * Lightweight local JSON persistence for Gemini-style Previous Chats in the navigation drawer.
 */
class ChatHistoryStore(context: Context) {
    private val file = File(context.filesDir, "chat_history.json")
    private val json = Json { ignoreUnknownKeys = true }

    fun loadAll(): List<ChatSession> = runCatching {
        if (!file.exists()) return emptyList()
        json.decodeFromString<List<ChatSession>>(file.readText())
            .sortedByDescending { it.updatedAtMs }
            .take(40)
    }.getOrDefault(emptyList())

    fun saveAll(sessions: List<ChatSession>) {
        runCatching {
            file.writeText(json.encodeToString(sessions.sortedByDescending { it.updatedAtMs }.take(40)))
        }
    }

    companion object {
        fun toSaved(m: ChatMessage): SavedMessage = SavedMessage(
            id = m.id,
            isUser = m.isUser,
            answer = m.answer,
            thinking = m.thinking,
            tokensPerSec = m.tokensPerSec,
            modeName = m.mode.name,
        )

        fun toMessage(s: SavedMessage): ChatMessage = ChatMessage(
            id = s.id,
            isUser = s.isUser,
            answer = s.answer,
            thinking = s.thinking,
            tokensPerSec = s.tokensPerSec,
            mode = runCatching { ChatMode.valueOf(s.modeName) }.getOrDefault(ChatMode.CODING),
        )
    }
}
