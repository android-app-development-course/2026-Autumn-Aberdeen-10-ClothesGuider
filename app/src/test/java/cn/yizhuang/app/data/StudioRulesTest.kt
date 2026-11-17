package cn.yizhuang.app.data

import org.junit.Assert.*
import org.junit.Test

class StudioRulesTest {
    @Test fun outfitNeverOwnsMissingOrSampleItemsAndAcceptsSameNameWithDifferentIds() {
        val inventory = listOf(InventoryItem(name = "衬衫", category = Category.TOP), InventoryItem(name = "衬衫", category = Category.TOP),
            InventoryItem(name = "西裤", category = Category.BOTTOM), InventoryItem(name = "眉笔", category = Category.COSMETIC))
        val result = RecommendationRules.recommend(inventory, "日常通勤", "高知感")
        assertTrue(RecommendationRules.validIds(result.items.map { it.id }, inventory))
        assertEquals(2, result.items.size)
        assertEquals(inventory[1].id, result.alternatives.single().id)
        assertFalse(RecommendationRules.validIds(listOf(StudioCatalog.samples.first().id), inventory))
        assertFalse(RecommendationRules.validIds(listOf(inventory[0].id, inventory[0].id), inventory))
        val empty = RecommendationRules.recommend(emptyList(), "约会", "ins风")
        assertTrue(empty.items.isEmpty()); assertTrue(empty.gaps.isNotEmpty())
    }
    @Test fun explicitPreferenceOverridesDressButFavoriteFeedbackDoesNotBecomePreference() {
        val dress = InventoryItem(name = "连衣裙", category = Category.DRESS)
        val skirt = InventoryItem(name = "长裙", category = Category.BOTTOM)
        val confirmed = UserPreference(content = "不喜欢裙子")
        val feedback = UserPreference(content = "不喜欢裙子", source = "favorite")
        assertTrue(RecommendationRules.recommend(listOf(dress, skirt), "约会", "轻熟风", listOf(confirmed)).items.isEmpty())
        assertEquals(dress.id, RecommendationRules.recommend(listOf(dress), "约会", "轻熟风", listOf(feedback)).items.single().id)
        assertEquals(dress.id, RecommendationRules.recommend(listOf(dress), "约会", "轻熟风", emptyList()).items.single().id)
    }
    @Test fun supplyMatchingUsesPurposeAndSupportsAnExplicitAlternativeWithoutInventingProducts() {
        val eyebrow = InventoryItem(name = "日常产品", category = Category.COSMETIC, purpose = "眉部")
        val alternative = InventoryItem(name = "多用粉", category = Category.COSMETIC, purpose = "眼影", notes = "眉部适用")
        val results = RecommendationRules.matchSupplies(listOf("眉部", "底妆"), listOf(eyebrow, alternative))
        assertEquals(eyebrow.id, results[0].owned.single().id)
        assertEquals(alternative.id, results[0].substitutes.single().id)
        assertTrue(results[1].owned.isEmpty())
        val brush = InventoryItem(name = "眉刷", category = Category.TOOL, purpose = "眉部")
        assertTrue(RecommendationRules.matchSupplies(listOf("眉部"), listOf(brush)).single().owned.isEmpty())
    }
    @Test fun laterWaitsForDeliberateExitAndShowsOnlyOnceAcrossRestoration() {
        val session = TutorialRules.choose(TutorialSession("natural"), "later", listOf("眉部"))
        val temporary = TutorialRules.leave(session, temporary = true)
        assertEquals(session, temporary.first); assertTrue(temporary.second.isEmpty())
        val (afterExit, panel) = TutorialRules.leave(session.copy(currentStep = 2))
        assertEquals(listOf("眉部"), panel); assertTrue(afterExit.shown)
        val restored = afterExit.copy()
        assertTrue(TutorialRules.leave(restored).second.isEmpty())
        assertEquals(2, restored.currentStep)
    }
    @Test fun declineCancelsPendingAndImmediateDoesNotDefer() {
        val later = TutorialRules.choose(TutorialSession("natural"), "later", listOf("眉部"))
        val declined = TutorialRules.choose(later, "no", listOf("眉部"))
        assertEquals("", declined.pending); assertTrue(TutorialRules.leave(declined).second.isEmpty())
        val immediate = TutorialRules.choose(later, "now", listOf("眉部"))
        assertTrue(TutorialRules.leave(immediate).second.isEmpty())
    }
    @Test fun serviceEndpointRejectsCredentialUrlsAndInsecureRemoteHosts() {
        assertTrue(ServiceEndpoint.valid("https://example.org/api"))
        assertTrue(ServiceEndpoint.valid("http://10.0.2.2:8877"))
        assertFalse(ServiceEndpoint.valid("http://example.org"))
        assertFalse(ServiceEndpoint.valid("https://secret@example.org"))
        assertFalse(ServiceEndpoint.valid("https://example.org?key=secret"))
        assertFalse(ServiceEndpoint.valid("file:///tmp/service"))
    }
}
