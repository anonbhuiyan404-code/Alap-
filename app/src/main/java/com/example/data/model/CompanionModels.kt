package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AppScreen {
    HOME,
    LIVE_VOICE,
    CHAT,
    MEMORIES
}

enum class CompanionType(
    val id: String,
    val displayName: String,
    val bnName: String,
    val voiceProfileLabel: String,
    val ttsPitch: Float,
    val ttsRate: Float
) {
    MAYA(
        id = "maya",
        displayName = "Maya",
        bnName = "মায়া",
        voiceProfileLabel = "Soft, warm, airy young-adult female (bn-BD)",
        ttsPitch = 1.08f,
        ttsRate = 0.96f
    ),
    SAMI(
        id = "sami",
        displayName = "Sami",
        bnName = "সামি",
        voiceProfileLabel = "Soft, warm, easygoing young-adult male (bn-BD)",
        ttsPitch = 0.92f,
        ttsRate = 0.95f
    );

    companion object {
        fun fromId(raw: String?): CompanionType =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: MAYA
    }
}

enum class UserGender(val id: String) {
    MALE("male"),
    FEMALE("female"),
    UNSET("unset");

    fun initialCompanion(): CompanionType = when (this) {
        FEMALE -> CompanionType.SAMI
        else -> CompanionType.MAYA
    }

    companion object {
        fun fromId(raw: String?): UserGender =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: UNSET
    }
}

enum class CompanionAction(val id: String, val captionBn: String) {
    SMILE("smile", "*মুচকি হেসে শুনছে*"),
    LAUGH("laugh", "*মিষ্টি হেসে উঠছে*"),
    BLUSH("blush", "*একটু লজ্জা পাচ্ছে*"),
    LISTEN("listen", "*মন দিয়ে শুনছে*"),
    CARE("care", "*যত্ন নিয়ে বলছে*"),
    POUT("pout", "*হালকা অভিমান করেছে*"),
    WAVE("wave", "*হাত নেড়ে হাই বলছে*");

    companion object {
        fun fromId(raw: String?): CompanionAction =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: SMILE
    }
}

enum class MemoryCategory(val id: String, val label: String) {
    NAME("name", "Name"),
    LIKE("like", "Favorite"),
    DISLIKE("dislike", "Dislike"),
    HOBBY("hobby", "Hobby"),
    WORK("work", "Work"),
    STUDY("study", "Study"),
    DATE("date", "Important Date"),
    ROUTINE("routine", "Routine"),
    GOAL("goal", "Goal"),
    OTHER("other", "Personal Fact");

    companion object {
        fun fromId(raw: String?): MemoryCategory =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: OTHER
    }
}

enum class LiveVoiceState {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING,
    MUTED
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val gender: String = UserGender.UNSET.id,
    val activeCompanion: String = CompanionType.MAYA.id,
    val saveMemoryEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedGender: UserGender get() = UserGender.fromId(gender)
    val parsedCompanion: CompanionType get() = CompanionType.fromId(activeCompanion)
}

@Keep
@IgnoreExtraProperties
data class MemoryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = MemoryCategory.OTHER.id,
    val memoryKey: String = "",
    val value: String = "",
    val sourceCompanion: String = CompanionType.MAYA.id,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedCategory: MemoryCategory get() = MemoryCategory.fromId(category)
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val companion: String = CompanionType.MAYA.id,
    val role: String = "user",
    val text: String = "",
    val action: String = "",
    val styleNote: String = "",
    val ttsText: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val fromUser: Boolean get() = role == "user"
    val parsedAction: CompanionAction get() = CompanionAction.fromId(action.ifBlank { "smile" })
    val parsedCompanion: CompanionType get() = CompanionType.fromId(companion)
}

data class MemoryFactUpdate(
    val category: String,
    val key: String,
    val value: String
)

data class CompanionReply(
    val replyBn: String,
    val action: CompanionAction,
    val ttsText: String,
    val styleNote: String,
    val importantMemoryUpdates: List<MemoryFactUpdate>
)
