package cn.yizhuang.app.data

/** Selection identities are shared by the carousel, persistence and preview. */
data class StageChoice(val upperId: String? = null, val lowerId: String? = null, val dressId: String? = null,
    val revision: Long = 0) {
    val topId get() = dressId ?: upperId
}
data class StageCandidate(val id: String, val category: Category)

fun stageDemoAsset(upperId: String?, lowerId: String?): String? {
    val samples = StudioCatalog.samples
    if (samples.none { it.id == upperId && it.category == Category.TOP } ||
        samples.none { it.id == lowerId && it.category == Category.BOTTOM }) return null
    return "stage/${upperId}--${lowerId}.webp"
}

object StageRules {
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
