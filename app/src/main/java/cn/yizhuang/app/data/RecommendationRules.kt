package cn.yizhuang.app.data

object RecommendationRules {
    fun recommend(items: List<InventoryItem>, scene: String, style: String,
        preferences: List<UserPreference> = emptyList()): OutfitRecommendation {
        val explicit = preferences.filter { it.confirmed && it.source == "explicit" }.map { it.content }
        val avoidDress = explicit.any { it.contains(StudioCopy.Recommendation001) || it.contains(StudioCopy.Recommendation002) || it.contains(StudioCopy.Recommendation003) }
        val clothing = items.filter { !it.category.isBeauty && !(avoidDress && (it.category == Category.DRESS ||
            (it.category == Category.BOTTOM && (it.name.contains(StudioCopy.Recommendation004) || it.tags.contains(StudioCopy.Recommendation004))))) }
        fun first(category: Category) = clothing.firstOrNull { it.category == category }
        val top = first(Category.TOP)
        val bottom = first(Category.BOTTOM)
        val dress = first(Category.DRESS)
        val selected = mutableListOf<InventoryItem>()
        if (top != null && bottom != null) selected += listOf(top, bottom)
        else if (dress != null) selected += dress
        else selected += listOfNotNull(top, bottom)
        selected += listOfNotNull(first(Category.SHOES), first(Category.BAG), first(Category.OUTERWEAR))
        listOf(Category.EARRINGS, Category.NECKLACE, Category.RING, Category.ACCESSORY).firstNotNullOfOrNull(::first)?.let { selected += it }
        val gaps = buildList {
            if (dress == null && (top == null || bottom == null)) {
                if (top == null) add(StudioCopy.Recommendation005)
                if (bottom == null) add(StudioCopy.Recommendation006)
            }
            if (first(Category.SHOES) == null) add(StudioCopy.Recommendation007)
        }
        val styleReason = when (style) {
            StudioCopy.Catalog006 -> StudioCopy.Recommendation008
            StudioCopy.Catalog005 -> StudioCopy.Recommendation009
            StudioCopy.Catalog009 -> StudioCopy.Recommendation010
            StudioCopy.Catalog010, StudioCopy.Catalog007 -> StudioCopy.Recommendation011
            else -> StudioCopy.Recommendation012
        }
        val selectedIds = selected.map { it.id }.toSet()
        return OutfitRecommendation(scene = scene, style = style, items = selected.map { it.snapshot() },
            reason = StudioCopy.format(StudioCopy.Recommendation013, (scene), (styleReason)) + if (avoidDress) StudioCopy.Recommendation014 else "",
            colorNote = selected.map { it.color }.filter(String::isNotBlank).distinct().let {
                if (it.isEmpty()) StudioCopy.Recommendation015 else StudioCopy.format(StudioCopy.Recommendation016, (it.joinToString("、")))
            }, alternatives = clothing.filter { it.id !in selectedIds && selected.any { chosen -> chosen.category == it.category } }.map { it.snapshot() }, gaps = gaps)
    }
    fun validIds(ids: List<String>, inventory: List<InventoryItem>): Boolean = ids.distinct().size == ids.size && ids.all { id -> inventory.any { it.id == id } }
    fun matchSupplies(required: List<String>, items: List<InventoryItem>): List<SupplyMatch> = required.map { purpose ->
        val beauty = items.filter { if (purpose == StudioCopy.Wardrobes016) it.category == Category.TOOL else it.category == Category.COSMETIC }
        val aliases = when (purpose) {
            StudioCopy.Tutorial042 -> listOf(StudioCopy.Tutorial042, StudioCopy.Recommendation017, StudioCopy.Recommendation018, StudioCopy.Recommendation019)
            StudioCopy.Tutorial038 -> listOf(StudioCopy.Recommendation020, StudioCopy.Recommendation021, StudioCopy.Recommendation022)
            StudioCopy.Catalog029 -> listOf(StudioCopy.Recommendation023, StudioCopy.Recommendation024)
            StudioCopy.Tutorial040 -> listOf(StudioCopy.Tutorial040, StudioCopy.Recommendation025)
            else -> listOf(purpose)
        }
        val owned = beauty.filter { item -> aliases.any { item.purpose.contains(it) || item.name.contains(it) } }
        val substitutes = if (purpose == StudioCopy.Tutorial038) beauty.filter { it !in owned && (it.purpose.contains(StudioCopy.Recommendation020) || it.notes.contains(StudioCopy.Recommendation026)) } else emptyList()
        SupplyMatch(purpose, owned, substitutes)
    }
}
