package cn.yizhuang.app.data

/** Selection identities are shared by the carousel, persistence and renderer. */
data class StageChoice(val upperId: String? = null, val lowerId: String? = null, val dressId: String? = null,
    val hairIndex: Int = 0, val revision: Long = 0) {
    val topId get() = dressId ?: upperId
}
data class StageCandidate(val id: String, val category: Category)
data class StageGarmentAsset(val itemId: String, val nodeGroup: String, val slot: String, val hideBodyNodes: Set<String>)
data class StageBundle(val bytes: ByteArray, val sha256: String, val garments: List<StageGarmentAsset>, val hairNodes: List<String>)
data class StageReceipt(val upperId: String?, val lowerId: String?, val yaw: Float, val revision: Long, val frames: Int, val avatarVisible: Boolean = true)

object StageRules {
    fun yaw(value: Float): Float = if (!value.isFinite()) 0f else ((value % 360f) + 360f) % 360f
    fun upper(choice: StageChoice, item: StageCandidate): StageChoice = if (item.category == Category.DRESS)
        choice.copy(upperId = null, lowerId = null, dressId = item.id, revision = choice.revision + 1)
    else choice.copy(upperId = item.id, dressId = null, revision = choice.revision + 1)
    fun lower(choice: StageChoice, item: StageCandidate, restoreUpper: String?): StageChoice =
        choice.copy(lowerId = item.id, upperId = choice.upperId ?: restoreUpper, dressId = null, revision = choice.revision + 1)
    fun reconcile(choice: StageChoice, items: List<StageCandidate>): StageChoice {
        val tops = items.filter { it.category in setOf(Category.TOP, Category.OUTERWEAR, Category.DRESS) }
        val bottoms = items.filter { it.category == Category.BOTTOM }
        val dress = tops.firstOrNull { (it.id == choice.dressId || it.id == choice.upperId) && it.category == Category.DRESS }
        if (dress != null) return choice.copy(upperId = null, lowerId = null, dressId = dress.id)
        return choice.copy(dressId = null,
            upperId = tops.firstOrNull { it.id == choice.upperId && it.category != Category.DRESS }?.id
                ?: tops.firstOrNull { it.category != Category.DRESS }?.id,
            lowerId = bottoms.firstOrNull { it.id == choice.lowerId }?.id ?: bottoms.firstOrNull()?.id)
    }
}
