package cn.yizhuang.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "studio_settings")
data class StudioSetting(@PrimaryKey val key: String, val value: String)

@Entity(tableName = "chat_messages")
data class ChatMessage(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val role: String, val content: String, val status: String = "sent",
    val createdAt: Long = System.currentTimeMillis(), val replyTo: String? = null,
)

@Entity(tableName = "favorites")
data class Favorite(@PrimaryKey val id: String, val kind: String, val title: String,
    val payload: String, val createdAt: Long = System.currentTimeMillis())

@Entity(tableName = "preferences")
data class UserPreference(@PrimaryKey val id: String = UUID.randomUUID().toString(),
    val content: String, val source: String = "explicit", val confirmed: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis())

@Entity(tableName = "tutorial_sessions")
data class TutorialSession(
    @PrimaryKey val lookId: String, val currentStep: Int = 0, val completed: Boolean = false,
    val choice: String = "undecided", val pending: String = "", val shown: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
)

data class StudioProfile(val values: Map<String, String> = emptyMap()) {
    operator fun get(key: String): String = values[key].orEmpty()
    val nickname get() = this["nickname"].ifBlank { StudioCopy.Models001 }
    val assistant get() = this["assistant"].ifBlank { StudioCopy.Models002 }
    val mode get() = this["mode"].ifBlank { StudioCopy.Profile007 }
    val serviceUrl get() = this["service_url"]
    val privateMode get() = mode == StudioCopy.Profile009
    val faceSummary get() = faceFields.mapNotNull { this["face_${it.key}"].takeIf { v -> v.isNotBlank() && v != StudioCopy.Beautys001 } }.joinToString(" · ")
}

data class FaceField(val key: String, val label: String, val options: List<String>)
val faceFields = listOf(
    FaceField("face", StudioCopy.Models003, listOf(StudioCopy.Beautys001, StudioCopy.Models004, StudioCopy.Models005, StudioCopy.Models006, StudioCopy.Models007, StudioCopy.Models008)),
    FaceField("eye", StudioCopy.Models009, listOf(StudioCopy.Beautys001, StudioCopy.Models010, StudioCopy.Models011, StudioCopy.Models012, StudioCopy.Models013, StudioCopy.Models014)),
    FaceField("lid", StudioCopy.Models015, listOf(StudioCopy.Beautys001, StudioCopy.Models016, StudioCopy.Models017, StudioCopy.Models018, StudioCopy.Models019)),
    FaceField("brow", StudioCopy.Models020, listOf(StudioCopy.Beautys001, StudioCopy.Models021, StudioCopy.Models022, StudioCopy.Models023, StudioCopy.Models024)),
    FaceField("nose", StudioCopy.Models025, listOf(StudioCopy.Beautys001, StudioCopy.Models026, StudioCopy.Models027, StudioCopy.Models028, StudioCopy.Models029)),
    FaceField("lip", StudioCopy.Models030, listOf(StudioCopy.Beautys001, StudioCopy.Models031, StudioCopy.Models032, StudioCopy.Models033, StudioCopy.Models034)),
)

data class WardrobeSnapshot(val id: String, val name: String, val category: Category,
    val imageRef: String?, val color: String)
data class OutfitRecommendation(
    val id: String = UUID.randomUUID().toString(), val scene: String, val style: String,
    val items: List<WardrobeSnapshot>, val reason: String, val colorNote: String,
    val alternatives: List<WardrobeSnapshot>, val gaps: List<String>, val demo: Boolean = true,
)
fun InventoryItem.snapshot() = WardrobeSnapshot(id, name, category, imageRef, color)

data class TutorialStep(val title: String, val goal: String, val purpose: String, val action: String, val caution: String)
data class MakeupLook(val id: String, val title: String, val intro: String, val minutes: Int,
    val required: List<String>, val steps: List<TutorialStep>)
data class SupplyMatch(val purpose: String, val owned: List<InventoryItem>, val substitutes: List<InventoryItem>)

object TutorialRules {
    fun choose(session: TutorialSession, choice: String, missing: List<String>): TutorialSession {
        require(choice in setOf("now", "no", "later"))
        return session.copy(choice = choice, pending = if (choice == "later") missing.joinToString("|") else "",
            shown = false, updatedAt = System.currentTimeMillis())
    }
    fun leave(session: TutorialSession, temporary: Boolean = false): Pair<TutorialSession, List<String>> {
        if (temporary || session.choice != "later" || session.shown || session.pending.isBlank()) return session to emptyList()
        return session.copy(shown = true) to session.pending.split('|').filter(String::isNotBlank)
    }
}
