package cn.yizhuang.app.data

import org.junit.Assert.*
import org.junit.Test

class InventoryRulesTest {
    @Test fun duplicateNamesKeepDistinctStableIdsAndEditPreservesIdentity() {
        val first = ItemDraft(name = "白衬衫").toItem(null, null)
        val second = ItemDraft(name = "白衬衫").toItem(null, null)
        assertNotEquals(first.id, second.id)
        val edited = ItemDraft.from(first).copy(name = "亚麻衬衫").toItem(first, "new-photo.img")
        assertEquals(first.id, edited.id)
        assertEquals(first.createdAt, edited.createdAt)
        assertEquals("new-photo.img", edited.imageRef)
    }
    @Test fun searchCombinesTagsAndCategoryInCurrentUnifiedLibrary() {
        val top = InventoryItem(name = "白衬衫", category = Category.TOP, tags = "通勤，Cotton")
        val lip = InventoryItem(name = "通勤口红", category = Category.COSMETIC, purpose = "唇部")
        val items = listOf(top, lip)
        assertEquals(listOf(top), filterItems(items, " cotton ", Category.TOP))
        assertEquals(listOf(lip), filterItems(items, "通勤", Category.COSMETIC))
        assertEquals(listOf(top, lip), filterItems(items, "通勤", null))
        assertTrue(filterItems(items, "通勤", Category.SHOES).isEmpty())
        assertEquals(2, filterItems(items, " ", null).size)
    }
    @Test fun validationRejectsBlankAndOversizedInputAndNormalizesTags() {
        assertFalse(ItemDraft(name = "   ").isValid())
        assertFalse(ItemDraft(name = "a".repeat(81)).isValid())
        assertFalse(ItemDraft(name = "a", notes = "x".repeat(2001)).isValid())
        val normalized = ItemDraft(name = " 白衬衫 ", tags = "通勤, 日常，通勤,, ").normalized()
        assertEquals("白衬衫", normalized.name)
        assertEquals("通勤，日常", normalized.tags)
    }
    @Test fun movingBeautyItemToClothingRemovesBeautyOnlyFields() {
        val previous = InventoryItem(name = "多用工具", category = Category.TOOL, brand = "测试", purpose = "眉部", shade = "01")
        val draft = ItemDraft.from(previous).copy(category = Category.ACCESSORY)
        val item = draft.toItem(previous, null)
        assertEquals("", item.brand)
        assertEquals("", item.purpose)
        assertEquals("", item.shade)
        assertEquals(previous.id, item.id)
    }
}
