package cn.yizhuang.app

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.Lifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import cn.yizhuang.app.data.*
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.platform.app.InstrumentationRegistry
import android.graphics.Bitmap
import java.io.File

/** Dedicated emulator only: resets the test installation before the flow. */
@RunWith(AndroidJUnit4::class)
class InventoryFlowTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    @Before fun resetTestInstallation() = runBlocking {
        val app = compose.activity.application as YizhuangApplication
        app.profiles.clear()
        app.database.clearAllTables()
    }
    private fun awaitText(text: String): SemanticsNodeInteraction {
        try { compose.waitUntil(20_000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() } }
        catch (failure: Throwable) { evidence("await-failure"); throw failure }
        return compose.onNodeWithText(text)
    }
    private fun evidence(name: String) {
        val folder = File(compose.activity.getExternalFilesDir(null), "ui-debug").apply { mkdirs() }
        File(folder, "$name.txt").writeText(compose.onRoot().printToString())
        val bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        File(folder, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }
    private fun start() {
        awaitText("先逛逛").performScrollTo().performClick()
        awaitText("开始探索").performScrollTo().performClick()
        compose.waitUntil(20_000) { compose.onAllNodesWithTag("nav_home").fetchSemanticsNodes().isNotEmpty() }
    }
    private fun scrollToContent(text: String): SemanticsNodeInteraction {
        val list = compose.onNode(hasScrollToIndexAction())
        list.performScrollToNode(hasText(text))
        list.performTouchInput { swipeUp(startY = height * .6f, endY = height * .2f) }
        return awaitText(text)
    }
    @Test fun newInterfaceClothingCosmeticCrudAndRecreation() {
        start()
        compose.onNodeWithTag("add_item").performClick()
        compose.onNodeWithContentDescription("单品名称 *").performTextInput("测试白衬衫")
        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        Thread.sleep(5500)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        awaitText("测试白衬衫").assertExists()
        compose.onNodeWithText("颜色、标签与备注 ›").performClick()
        compose.onNodeWithContentDescription("标签（逗号分隔）").performTextInput("通勤")
        compose.onNodeWithText("保存单品并入库").performScrollTo().performClick()
        compose.waitUntil(20_000) { compose.onAllNodesWithContentDescription("单品名称 *").fetchSemanticsNodes().isEmpty() }
        val app = compose.activity.application as YizhuangApplication
        val original = runBlocking { app.inventory.items.first().single() }
        awaitText("测试白衬衫").performClick()
        compose.onNodeWithContentDescription("单品名称 *").performTextReplacement("测试棉衬衫")
        compose.onNodeWithText("保存单品并入库").performScrollTo().performClick()
        compose.waitUntil(20_000) { compose.onAllNodesWithContentDescription("单品名称 *").fetchSemanticsNodes().isEmpty() }
        val edited = runBlocking { app.inventory.items.first().single() }
        assertEquals(original.id, edited.id)
        assertEquals("测试棉衬衫", edited.name)
        awaitText("测试棉衬衫")
        compose.activityRule.scenario.recreate()
        awaitText("测试棉衬衫").assertExists()
        compose.onNodeWithText("搜索").performClick()
        compose.onNodeWithContentDescription("搜索名称或标签").performTextInput("通勤")
        compose.onNodeWithText("测试棉衬衫").assertExists()
        compose.onNodeWithTag("add_item").performClick()
        compose.onNodeWithContentDescription("单品名称 *").performTextInput("测试眉笔")
        compose.onNodeWithContentDescription("所属分类 *").performClick()
        compose.onAllNodesWithText("化妆品").onLast().performClick()
        compose.onNodeWithContentDescription("用途，如底妆、眉部、唇部").performTextInput("眉部")
        compose.onNodeWithText("保存单品并入库").performScrollTo().performClick()
        compose.onNodeWithContentDescription("搜索名称或标签").performTextClearance()
        compose.waitUntil(20_000) { compose.onAllNodesWithContentDescription("单品名称 *").fetchSemanticsNodes().isEmpty() }
        evidence("before-cosmetic-edit")
        awaitText("测试眉笔").performClick()
        awaitText("删除物品").performScrollTo().performClick()
        awaitText("删除这件物品？")
        compose.onAllNodesWithText("删除物品").onLast().performClick()
        compose.waitUntil(20_000) { compose.onAllNodesWithText("测试眉笔").fetchSemanticsNodes().isEmpty() }
        assertEquals(1, runBlocking { app.inventory.items.first().size })
        compose.mainClock.advanceTimeBy(800)
        compose.waitForIdle()
        // Saving/deleting closes the editor and IME; main navigation must return by itself.
        try { compose.waitUntil(20_000) { compose.onAllNodesWithTag("nav_scenes").fetchSemanticsNodes().isNotEmpty() } }
        catch (failure: Throwable) { evidence("after-cosmetic-delete"); throw failure }
        compose.onNodeWithTag("nav_scenes").performClick()
        awaitText("查看搭配预览 →").performClick()
        compose.waitUntil(20_000) { compose.onAllNodesWithText("搭配预览").fetchSemanticsNodes().isNotEmpty() }
        scrollToContent("演示搭配 · 基于你的物品")
        compose.onNodeWithText("测试棉衬衫 · 已拥有").assertExists()
        compose.onNodeWithText("收藏搭配").performScrollTo().performClick()
        compose.waitUntil(20_000) { runBlocking { app.studio.favorites.first().isNotEmpty() } }
    }
    @Test fun deferredTutorialIgnoresAiAndBackgroundButAppearsOnceAfterExit() {
        start()
        compose.onNodeWithTag("nav_beauty").performClick()
        awaitText("匹配").performClick()
        scrollToContent(StudioCatalog.natural.title).performClick()
        compose.onNodeWithText("开始图文教程").performScrollTo().performClick()
        awaitText("稍后推荐").performClick()
        awaitText("下一步").performScrollTo().performClick()
        compose.onNodeWithText("问 AI").performScrollTo().performClick()
        compose.onNodeWithTag("studio_chat").assertExists()
        compose.onNodeWithText("按需要补充 · 用品类别建议").assertDoesNotExist()
        compose.onNodeWithTag("close_chat").performClick()
        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        compose.onNodeWithText("按需要补充 · 用品类别建议").assertDoesNotExist()
        compose.onNodeWithText("‹ 退出教程").performScrollTo().performClick()
        awaitText("按需要补充 · 用品类别建议")
        compose.onNodeWithText("关闭").performScrollTo().performClick()
        compose.onNodeWithText("恢复学习进度").performScrollTo().performClick()
        awaitText("顺着毛流画眉").assertExists()
        compose.onNodeWithText("‹ 退出教程").performScrollTo().performClick()
        compose.onNodeWithText("按需要补充 · 用品类别建议").assertDoesNotExist()
    }
    @Test fun declineImmediateAndTabExitChoicesKeepLearningAvailable() {
        start()
        fun openLook(index: Int) {
            compose.onNodeWithTag("nav_beauty").performClick()
            awaitText("匹配").performClick()
            scrollToContent(StudioCatalog.looks[index].title).performClick()
            compose.onNodeWithText("开始图文教程").performScrollTo().performClick()
        }
        openLook(0)
        awaitText("不需要").performClick()
        awaitText("下一步").assertExists()
        compose.onNodeWithTag("nav_beauty").performClick()
        compose.onNodeWithText("按需要补充 · 用品类别建议").assertDoesNotExist()
        openLook(1)
        awaitText("现在推荐").performClick()
        awaitText("按需要补充 · 用品类别建议")
        compose.onNodeWithText("继续教程").performScrollTo().performClick()
        awaitText("下一步").assertExists()
        compose.onNodeWithTag("nav_beauty").performClick()
        compose.onNodeWithText("按需要补充 · 用品类别建议").assertDoesNotExist()
        openLook(2)
        awaitText("稍后推荐").performClick()
        awaitText("下一步")
        compose.onNodeWithTag("nav_home").performClick()
        awaitText("按需要补充 · 用品类别建议")
        compose.onNodeWithText("本次不需要，取消待推荐").performScrollTo().performClick()
        val app = compose.activity.application as YizhuangApplication
        compose.waitUntil(20_000) {
            runBlocking { app.studio.sessions.first().firstOrNull { it.lookId == StudioCatalog.looks[2].id }?.choice == "no" }
        }
        assertEquals("", runBlocking { app.studio.sessions.first().first { it.lookId == StudioCatalog.looks[2].id }.pending })
    }
    @Test fun completeTutorialRestoresAndRestartCreatesNewLearningSession() {
        start()
        val look = StudioCatalog.natural
        val app = compose.activity.application as YizhuangApplication
        compose.onNodeWithTag("nav_beauty").performClick()
        awaitText("匹配").performClick()
        scrollToContent(look.title).performClick()
        compose.onNodeWithText("开始图文教程").performScrollTo().performClick()
        awaitText("稍后推荐").performClick()
        compose.waitUntil(20_000) { compose.onAllNodesWithTag("tutorial_screen").fetchSemanticsNodes().isNotEmpty() }
        repeat(look.steps.lastIndex) { index ->
            awaitText("下一步").performScrollTo().performClick()
            awaitText(look.steps[index + 1].title)
        }
        awaitText(StudioCopy.Tutorial033).performScrollTo().performClick()
        compose.waitUntil(20_000) { runBlocking { app.studio.sessions.first().any { it.lookId == look.id && it.completed } } }
        compose.activityRule.scenario.recreate()
        awaitText(StudioCopy.Tutorial032).performScrollTo().performClick()
        awaitText("按需要补充 · 用品类别建议")
        compose.onNodeWithText("关闭").performScrollTo().performClick()
        compose.onNodeWithText(StudioCopy.Tutorial011).performScrollTo().assertExists()
        compose.onNodeWithText("开始图文教程").performScrollTo().performClick()
        awaitText("不需要").performClick()
        awaitText(look.steps.first().title)
        compose.waitUntil(20_000) {
            runBlocking { app.studio.sessions.first().any { it.lookId == look.id && it.currentStep == 0 && !it.completed && it.choice == "no" && it.pending.isEmpty() } }
        }
    }
}
