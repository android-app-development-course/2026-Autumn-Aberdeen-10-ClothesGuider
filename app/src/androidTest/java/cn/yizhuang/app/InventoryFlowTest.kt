package cn.yizhuang.app

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.lifecycle.Lifecycle
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Run against a fresh test installation; never populate a user's library. */
@RunWith(AndroidJUnit4::class)
class InventoryFlowTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    private fun awaitText(text: String): SemanticsNodeInteraction {
        compose.waitUntil(20_000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
        return compose.onNodeWithText(text)
    }
    private fun awaitInventory() {
        compose.waitUntil(20_000) { compose.onAllNodesWithTag("nav_inventory").fetchSemanticsNodes().isNotEmpty() }
    }
    private fun scrollTo(text: String): SemanticsNodeInteraction {
        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(text))
        return compose.onNodeWithText(text)
    }
    @Test fun onboardingThenClothingAndCosmeticCrudAndRecreation() {
        awaitText("开始探索")
        compose.onNodeWithText("不透露").performClick()
        compose.onNodeWithText("开始探索").performScrollTo().performClick()
        awaitInventory()
        compose.onNodeWithText("添加物品").performClick()
        awaitText("物品名称（必填）").performTextInput("测试白衬衫")
        awaitText("测试白衬衫")
        // A camera/picker/background stay must not reset navigation after the flow's old 5-second timeout.
        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        Thread.sleep(5500)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        awaitText("测试白衬衫").assertExists()
        scrollTo("标签（用逗号分隔，可选）").performTextInput("通勤")
        compose.onNodeWithText("保存物品").performClick()
        awaitInventory()
        awaitText("测试白衬衫")
        compose.onNodeWithText("搜索名称或标签").performTextInput("通勤")
        compose.onNodeWithText("测试白衬衫").assertExists().performClick()
        awaitText("物品名称（必填）").performTextReplacement("测试棉衬衫")
        compose.onNodeWithText("保存物品").performClick()
        awaitInventory()
        awaitText("测试棉衬衫")
        compose.activityRule.scenario.recreate()
        awaitText("测试棉衬衫").assertExists()
        compose.onNodeWithText("添加物品").performClick()
        awaitText("物品名称（必填）").performTextInput("测试眉笔")
        scrollTo("化妆品").performClick()
        scrollTo("用途，如底妆、眉部、唇部（可选）").performTextInput("眉部")
        compose.onNodeWithText("保存物品").performClick()
        awaitInventory()
        awaitText("测试眉笔").performClick()
        awaitText("物品名称（必填）")
        scrollTo("删除物品").performClick()
        compose.onNodeWithText("删除这件物品？").assertExists()
        compose.onAllNodesWithText("删除物品").onLast().performClick()
        awaitInventory()
        compose.onNodeWithText("测试眉笔").assertDoesNotExist()
    }
}
