package cn.yizhuang.app.data

import org.junit.Assert.*
import org.junit.Test

class StageRulesTest {
    private val items = StudioCatalog.samples.map { StageCandidate(it.id, it.category) }
    @Test fun photosOnlyMatchCompleteSamplePairsInTheCorrectSlots() {
        val top = items.first { it.category == Category.TOP }.id
        val bottom = items.first { it.category == Category.BOTTOM }.id
        assertEquals("stage/$top--$bottom.webp", stageDemoAsset(top, bottom))
        assertNull(stageDemoAsset(null, bottom))
        assertNull(stageDemoAsset(top, null))
        assertNull(stageDemoAsset(bottom, top))
        assertNull(stageDemoAsset("personal-dress", bottom))
        assertNull(stageDemoAsset(top, "personal-bottom"))
    }
    @Test fun allFifteenPairsPreserveTheOtherSlotAndLastRevision() {
        for (top in items.filter { it.category == Category.TOP }) for (bottom in items.filter { it.category == Category.BOTTOM }) {
            val initial = StageRules.reconcile(StageChoice(), items)
            val pair = StageRules.lower(StageRules.upper(initial, top), bottom, null)
            assertEquals(top.id, pair.upperId); assertEquals(bottom.id, pair.lowerId)
            assertNull(pair.dressId); assertEquals(2L, pair.revision)
        }
    }
    @Test fun dressesAreExclusiveAndReturningToPairRestoresValidIds() {
        val dress = StageCandidate("user-dress", Category.DRESS)
        val all = items + dress
        val initial = StageRules.reconcile(StageChoice(), all)
        val onePiece = StageRules.upper(initial, dress)
        assertNull(onePiece.upperId); assertNull(onePiece.lowerId)
        assertEquals(dress.id, StageRules.reconcile(onePiece, all).dressId)
        val pair = StageRules.reconcile(StageRules.lower(onePiece, items.last(), initial.upperId), all)
        assertNull(pair.dressId); assertEquals(initial.upperId, pair.upperId)
        assertEquals(items.last().id, pair.lowerId)
    }
    @Test fun removedItemsAndChangingLibraryNeverKeepInvalidReferences() {
        val selected = StageRules.reconcile(StageChoice(), items)
        val removed = StageRules.reconcile(selected, items.filterNot { it.id == selected.upperId })
        assertNotEquals(selected.upperId, removed.upperId)
        val owned = listOf(StageCandidate("owned-top", Category.TOP))
        val changed = StageRules.reconcile(selected, owned)
        assertEquals("owned-top", changed.upperId); assertNull(changed.lowerId)
        assertEquals(StageChoice(), StageRules.reconcile(selected, emptyList()))
    }
}
