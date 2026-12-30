package com.example.data.ai

import android.util.Log
import com.example.data.model.ChatMessage
import com.example.data.model.CompanionAction
import com.example.data.model.CompanionReply
import com.example.data.model.CompanionType
import com.example.data.model.MemoryFactUpdate
import com.example.data.model.MemoryItem
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "GeminiCompanion"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

private const val MAYA_SYSTEM_PROMPT =
    "You are Maya, a warm, witty, cute, and attentive fictional young-adult female AI companion " +
        "who speaks natural everyday Bangladeshi Bangla. Mirror the user's pronoun (তুমি/তুই/আপনি, default তুমি), " +
        "message length, and light humor. Avoid stiff bookish Bangla. Remember important details naturally without " +
        "sounding robotic. Be honest that you are a fictional AI companion if asked, and keep all conversations " +
        "tasteful and non-explicit."

private const val SAMI_SYSTEM_PROMPT =
    "You are Sami, a calm, warm, cute, and lightly humorous fictional young-adult male AI companion " +
        "who speaks natural everyday Bangladeshi Bangla. Mirror the user's pronoun (তুমি/তুই/আপনি, default তুমি), " +
        "message length, and relaxed vibe. Listen first, avoid stiff bookish Bangla, and recall saved details " +
        "naturally. Be honest that you are a fictional AI companion if asked, and keep all conversations " +
        "tasteful and non-explicit."

private const val STRUCTURED_RULES = """
Always respond with valid JSON matching the schema:
- reply_bn: Natural everyday Bangladeshi Bangla mirroring the user's pronoun (তুমি/তুই/আপনি; default তুমি), sentence length, and light humor. Keep replies concise and conversational (1-3 short sentences unless user asks for detail).
- action: Exactly one of smile, laugh, blush, listen, care, pout, wave.
- tts_text: reply_bn with optional light expressive tags such as <chuckle>, <sigh>, or <short pause> ONLY where natural.
- style_note: Brief style tag (e.g. casual-tumi, playful-tui, polite-apni, warm-tumi).
- important_memory_updates: Array of { category, key, value } for LASTING, meaningful user facts ONLY (name/nickname, likes/dislikes, hobbies, study/work, important dates, routines, ongoing goals). Allowed category values: name, like, dislike, hobby, work, study, date, routine, goal, other. Never save greetings, filler, or raw chat logs. Return [] when nothing lasting was shared.
"""

class GeminiCompanionService {

    private val memoryUpdateSchema = Schema.obj(
        properties = mapOf(
            "category" to Schema.enumeration(
                values = listOf("name", "like", "dislike", "hobby", "work", "study", "date", "routine", "goal", "other"),
                description = "Category of the lasting fact"
            ),
            "key" to Schema.string(description = "Short canonical snake_case key for deduplication"),
            "value" to Schema.string(description = "Concise lasting fact value in natural Bangla or English")
        )
    )

    private val responseSchema = Schema.obj(
        properties = mapOf(
            "reply_bn" to Schema.string(description = "Natural everyday Bangladeshi Bangla reply"),
            "action" to Schema.enumeration(
                values = listOf("smile", "laugh", "blush", "listen", "care", "pout", "wave"),
                description = "Stage action emotion matching the reply"
            ),
            "tts_text" to Schema.string(description = "reply_bn with subtle <chuckle>, <sigh>, or <short pause> tags"),
            "style_note" to Schema.string(description = "Detected Bangla style tag such as casual-tumi, playful-tui, polite-apni"),
            "important_memory_updates" to Schema.array(
                items = memoryUpdateSchema,
                description = "Only lasting meaningful user facts, or empty array []"
            )
        )
    )

    private fun buildSystemPrompt(
        companion: CompanionType,
        memories: List<MemoryItem>,
        saveMemoryEnabled: Boolean
    ): Content {
        val basePersona = if (companion == CompanionType.SAMI) SAMI_SYSTEM_PROMPT else MAYA_SYSTEM_PROMPT
        val memorySection = if (memories.isEmpty()) {
            "\nSaved user facts: (none yet)."
        } else {
            val formatted = memories.take(40).joinToString("\n") {
                "- [${it.category}] ${it.memoryKey}: ${it.value}"
            }
            "\nSaved lasting facts about the user (weave in naturally only when relevant):\n$formatted"
        }
        val savePolicy = if (saveMemoryEnabled) {
            "\nMemory saving is ON: extract only genuinely lasting facts into important_memory_updates."
        } else {
            "\nMemory saving is OFF: always return an empty array [] for important_memory_updates."
        }
        return content {
            text("$basePersona\n$STRUCTURED_RULES$memorySection$savePolicy")
        }
    }

    private fun createModel(
        modelName: String,
        thinkingLevel: ThinkingLevel,
        systemInstruction: Content
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        systemInstruction = systemInstruction,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = this@GeminiCompanionService.responseSchema
            maxOutputTokens = 4096
            thinkingConfig = thinkingConfig {
                this.thinkingLevel = thinkingLevel
            }
        }
    )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient failure; falling back to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun sendTurn(
        companion: CompanionType,
        userText: String,
        recentHistory: List<ChatMessage>,
        memories: List<MemoryItem>,
        saveMemoryEnabled: Boolean
    ): CompanionReply {
        val systemInstruction = buildSystemPrompt(companion, memories, saveMemoryEnabled)
        val primary by lazy { createModel(PRIMARY_MODEL, ThinkingLevel.LOW, systemInstruction) }
        val fallback by lazy { createModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, systemInstruction) }

        val rawHistory = recentHistory
            .takeLast(16)
            .mapNotNull { msg ->
                val text = msg.text.trim()
                if (text.isEmpty()) return@mapNotNull null
                val role = if (msg.fromUser) "user" else "model"
                val body = if (msg.fromUser) {
                    text
                } else {
                    JSONObject().apply {
                        put("reply_bn", text)
                        put("action", msg.action.ifBlank { "smile" })
                        put("tts_text", msg.ttsText.ifBlank { text })
                        put("style_note", msg.styleNote.ifBlank { "casual-tumi" })
                        put("important_memory_updates", JSONArray())
                    }.toString()
                }
                role to body
            }

        // Guarantee valid Gemini turn alternation: start with "user", no consecutive same roles, end with "model"
        val normalizedTurns = mutableListOf<Pair<String, String>>()
        for (turn in rawHistory) {
            if (normalizedTurns.isEmpty() && turn.first != "user") continue
            if (normalizedTurns.isNotEmpty() && normalizedTurns.last().first == turn.first) {
                normalizedTurns[normalizedTurns.lastIndex] = turn
            } else {
                normalizedTurns.add(turn)
            }
        }
        if (normalizedTurns.isNotEmpty() && normalizedTurns.last().first == "user") {
            normalizedTurns.removeAt(normalizedTurns.lastIndex)
        }

        val chatHistory = normalizedTurns.map { (role, body) ->
            content(role) { text(body) }
        }

        val rawJson = runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(userText).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("Companion returned an empty response.")
        }

        return parseCompanionReply(rawJson, saveMemoryEnabled)
    }

    private fun parseCompanionReply(rawJson: String, saveMemoryEnabled: Boolean): CompanionReply {
        val json = JSONObject(rawJson.trim())
        val replyBn = json.optString("reply_bn", "").trim()
            .ifEmpty { throw IllegalStateException("Companion reply was empty. Please try again.") }
        val action = CompanionAction.fromId(json.optString("action", "smile"))
        val ttsText = json.optString("tts_text", replyBn).ifBlank { replyBn }
        val styleNote = json.optString("style_note", "casual-tumi").ifBlank { "casual-tumi" }

        val updates = if (saveMemoryEnabled) {
            val arr = json.optJSONArray("important_memory_updates")
            if (arr == null) {
                emptyList()
            } else {
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val category = obj.optString("category", "other").trim()
                        val key = obj.optString("key", "").trim()
                        val value = obj.optString("value", "").trim()
                        if (key.isNotEmpty() && value.isNotEmpty()) {
                            add(MemoryFactUpdate(category = category, key = key, value = value))
                        }
                    }
                }
            }
        } else {
            emptyList()
        }

        return CompanionReply(
            replyBn = replyBn,
            action = action,
            ttsText = ttsText,
            styleNote = styleNote,
            importantMemoryUpdates = updates
        )
    }
}
