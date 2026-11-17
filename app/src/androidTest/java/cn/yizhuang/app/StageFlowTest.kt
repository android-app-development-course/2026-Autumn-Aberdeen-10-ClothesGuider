package cn.yizhuang.app

import android.graphics.Bitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.Lifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import cn.yizhuang.app.data.*
import cn.yizhuang.app.ui.studio.stage.StageReceiptSemantics
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Dedicated test AVD only, like InventoryFlowTest. */
@RunWith(AndroidJUnit4::class)
class StageFlowTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    private fun receipt() = compose.onNodeWithTag("stage_surface").fetchSemanticsNode().config[StageReceiptSemantics]
    private fun ready() { compose.waitUntil(30_000) { compose.onAllNodesWithTag("stage_surface").fetchSemanticsNodes().firstOrNull()?.let { StageReceiptSemantics in it.config && it.config[StageReceiptSemantics].frames >= 4 } == true } }
    @Test fun carouselsDragNavigationAndRecreationKeepActualSelection() {
        val app = compose.activity.application as YizhuangApplication
        runBlocking { app.database.clearAllTables(); app.profiles.save(Gender.UNDISCLOSED,true) }
        compose.waitUntil(20_000) { compose.onAllNodesWithTag("nav_outfit").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("nav_outfit").performClick(); ready()
        compose.onNodeWithTag("stage_right").performClick()
        compose.waitUntil(5000) { receipt().yaw==45f }
        val lower=receipt().lowerId
        compose.onNodeWithTag("stage_top_next").performScrollTo().performClick()
        compose.waitUntil(10_000) { receipt().upperId=="sample-yellow-cardigan" }
        assertEquals(lower,receipt().lowerId);assertEquals(45f,receipt().yaw,0f)
        compose.onNodeWithTag("stage_bottom_next").performScrollTo().performClick()
        compose.onNodeWithTag("stage_preview").performScrollTo(); ready()
        compose.waitUntil(10_000) { receipt().lowerId=="sample-lace-jeans" }
        val top=receipt().upperId
        compose.onNodeWithTag("stage_surface").performTouchInput { swipeLeft() }
        compose.waitUntil(5000) { receipt().yaw!=45f }
        val angle=receipt().yaw
        compose.onNodeWithTag("stage_surface").performTouchInput { swipeUp() }
        compose.onNodeWithTag("stage_preview").performScrollTo();ready()
        assertEquals(angle,receipt().yaw,0f)
        compose.onNodeWithTag("stage_avatar_toggle").performClick()
        compose.waitUntil(5000) { !receipt().avatarVisible }
        assertEquals(top,receipt().upperId)
        assertEquals(angle,receipt().yaw,0f)
        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED); ready()
        assertEquals(angle,receipt().yaw,0f)
        compose.activityRule.scenario.recreate(); ready()
        assertFalse(receipt().avatarVisible)
        assertEquals(top,receipt().upperId);assertEquals("sample-lace-jeans",receipt().lowerId)
        assertEquals(angle,receipt().yaw,0f)
        compose.onNodeWithTag("nav_home").performClick()
        compose.onNodeWithTag("nav_outfit").performClick();ready()
        assertEquals(top,receipt().upperId);assertEquals("sample-lace-jeans",receipt().lowerId)
        assertEquals(angle,receipt().yaw,0f)
        val folder=File(compose.activity.getExternalFilesDir(null),"stage-flow").apply { mkdirs() }
        val bitmap=InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        File(folder,"clothes-only.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG,100,it) };bitmap.recycle()
        compose.onNodeWithTag("stage_avatar_toggle").performClick()
        compose.waitUntil(5000) { receipt().avatarVisible }
        compose.onNodeWithTag("stage_front").performClick()
        compose.waitUntil(5000) { receipt().yaw==0f }
    }
}
