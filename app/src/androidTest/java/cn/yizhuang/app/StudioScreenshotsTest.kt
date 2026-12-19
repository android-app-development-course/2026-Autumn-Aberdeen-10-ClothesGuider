package cn.yizhuang.app

import android.graphics.Bitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import cn.yizhuang.app.data.*
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Navigation and layout evidence, stored only in the dedicated test installation. */
@RunWith(AndroidJUnit4::class)
class StudioScreenshotsTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    private fun capture(name: String) {
        compose.mainClock.advanceTimeBy(800)
        compose.waitForIdle()
        InstrumentationRegistry.getInstrumentation().waitForIdleSync()
        val context = compose.activity.applicationContext
        val output = File(context.getExternalFilesDir(null), "ui-reference").apply { mkdirs() }
        val bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        File(output, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }
    @Test fun navigateFiveScreensCaptureAndVerifySavedSettingsAndChat() {
        val app = compose.activity.application as YizhuangApplication
        runBlocking { app.database.clearAllTables(); app.profiles.save(Gender.WOMAN, true) }
        compose.waitUntil(20_000) { compose.onAllNodesWithText("先逛逛").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("先逛逛").performScrollTo().performClick()
        compose.waitUntil(20_000) { compose.onAllNodesWithTag("nav_home").fetchSemanticsNodes().isNotEmpty() }
        capture("home")
        compose.onNodeWithTag("nav_scenes").performClick(); capture("scenes")
        compose.onNodeWithText("查看搭配预览 →").performClick()
        compose.waitUntil(20_000) { compose.onAllNodesWithTag("stage_demo_image", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
        capture("outfit")
        compose.onNodeWithTag("nav_beauty").performClick(); capture("beauty")
        compose.onNodeWithText("💧 肤质自测与过敏").performClick(); capture("skin")
        compose.onNodeWithTag("nav_profile").performClick(); capture("profile")
        compose.onNodeWithText("账号与个人信息").performScrollTo().performClick()
        compose.onNodeWithContentDescription("用户昵称").performTextReplacement("小林")
        compose.onNodeWithText("保存信息").performScrollTo().performClick()
        compose.waitUntil(20_000) { compose.onAllNodesWithTag("nav_home").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("nav_home").performClick()
        compose.waitUntil(20_000) { compose.onAllNodesWithText("下午好，小林").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("studio_robot").performClick()
        compose.onNodeWithContentDescription("输入任意妆教/穿搭需求…").performTextInput("只用已有衣服")
        compose.onNodeWithText("发送").performClick()
        compose.waitUntil(20_000) { app.database.studio().let { compose.onAllNodesWithText("发送中").fetchSemanticsNodes().isEmpty() } }
        capture("chat")
        compose.onNodeWithTag("close_chat").performClick()
        compose.activityRule.scenario.recreate()
        compose.waitUntil(20_000) { compose.onAllNodesWithText("下午好，小林").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("studio_robot").performClick()
        compose.onNodeWithText("只用已有衣服").assertExists()
        capture("chat-restored")
    }
}
