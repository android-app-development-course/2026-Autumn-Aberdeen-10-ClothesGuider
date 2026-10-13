package cn.yizhuang.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

enum class Category {
    TOP, BOTTOM, DRESS, OUTERWEAR, SHOES, BAG, EARRINGS, NECKLACE, RING, ACCESSORY, COSMETIC, TOOL;
    val isBeauty: Boolean get() = this == COSMETIC || this == TOOL
}
enum class Gender { UNDISCLOSED, WOMAN, MAN, OTHER }

data class UserProfile(val onboarded: Boolean = false, val gender: Gender = Gender.UNDISCLOSED)

@Entity(tableName = "inventory")
data class InventoryItem(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val category: Category,
    val imageRef: String? = null,
    val color: String = "",
    val tags: String = "",
    val notes: String = "",
    val brand: String = "",
    val shade: String = "",
    val purpose: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

data class ItemDraft(
    val name: String = "", val category: Category = Category.TOP,
    val color: String = "", val tags: String = "", val notes: String = "",
    val brand: String = "", val shade: String = "", val purpose: String = "",
    val imageRef: String? = null, val sourceUri: String? = null,
) {
    fun normalized() = copy(name = name.trim(), color = color.trim(),
        tags = tags.split(',', '，').map(String::trim).filter(String::isNotEmpty).distinct().joinToString("，"),
        notes = notes.trim(), brand = brand.trim(), shade = shade.trim(), purpose = purpose.trim())
    fun isValid(): Boolean = name.trim().isNotEmpty() && name.length <= 80 &&
        color.length <= 80 && tags.length <= 300 && notes.length <= 2000 &&
        brand.length <= 100 && shade.length <= 100 && purpose.length <= 200
    fun toItem(previous: InventoryItem?, savedImage: String?) = InventoryItem(
        id = previous?.id ?: UUID.randomUUID().toString(), name = name, category = category,
        imageRef = savedImage, color = color, tags = tags, notes = notes,
        brand = if (category.isBeauty) brand else "", shade = if (category.isBeauty) shade else "",
        purpose = if (category.isBeauty) purpose else "", createdAt = previous?.createdAt ?: System.currentTimeMillis(),
    )
    companion object {
        fun from(item: InventoryItem) = ItemDraft(item.name, item.category, item.color, item.tags,
            item.notes, item.brand, item.shade, item.purpose, item.imageRef)
    }
}

fun filterItems(items: List<InventoryItem>, query: String, category: Category?, beautyOnly: Boolean?): List<InventoryItem> {
    val needle = query.trim()
    return items.filter { item ->
        (beautyOnly == null || item.category.isBeauty == beautyOnly) &&
            (category == null || item.category == category) &&
            (needle.isEmpty() || item.name.contains(needle, ignoreCase = true) || item.tags.contains(needle, ignoreCase = true))
    }
}
