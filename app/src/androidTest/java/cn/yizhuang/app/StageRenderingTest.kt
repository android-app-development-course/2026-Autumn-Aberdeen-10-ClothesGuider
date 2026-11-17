package cn.yizhuang.app

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import cn.yizhuang.app.data.*
import cn.yizhuang.app.ui.studio.stage.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Real GLB + Filament rendering, not a mocked renderer. No user database is modified. */
@RunWith(AndroidJUnit4::class)
class StageRenderingTest {
    @get:Rule val compose = createComposeRule()
    private fun receipt() = compose.onNodeWithTag("stage_surface").fetchSemanticsNode().config[StageReceiptSemantics]
    @Test fun renderAllFifteenPairsAtFourAnglesAndKeepIdleFramesStopped() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bundle = runBlocking { StageAssetRepository(context).load() }
        val selection = mutableStateOf(StageRules.reconcile(StageChoice(), StudioCatalog.samples.map { StageCandidate(it.id,it.category) }))
        val yaw = mutableStateOf(0f)
        compose.setContent { MaterialTheme {
            StudioStageView(bundle, selection.value, yaw.value, false, StudioCatalog.samples.associate { it.id to it.name },
                { yaw.value = StageRules.yaw(yaw.value + it) }, { yaw.value = 0f }, {})
        } }
        compose.waitUntil(40_000) { receipt().frames >= 4 }
        val folder = File(context.getExternalFilesDir(null), "stage-qa").apply { mkdirs() }
        val rows = mutableListOf<String>()
        var revision = 0L
        for ((ti, top) in bundle.garments.filter { it.slot == "upper" }.withIndex()) {
            for ((bi, bottom) in bundle.garments.filter { it.slot == "lower" }.withIndex()) {
                for (angle in listOf(0f,90f,180f,270f)) {
                    val previous = receipt().frames
                    revision++
                    compose.runOnIdle { selection.value = StageChoice(top.itemId,bottom.itemId,revision=revision); yaw.value = angle }
                    compose.waitUntil(15_000) { receipt().let { it.revision == revision && it.yaw == angle && it.frames >= previous+4 } }
                    val actual = receipt()
                    assertEquals(top.itemId, actual.upperId); assertEquals(bottom.itemId, actual.lowerId)
                    val name = "pair-${ti+1}-${bi+1}-${angle.toInt()}"
                    val bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
                    File(folder,"$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG,100,it) }; bitmap.recycle()
                    rows += "$name,${actual.upperId},${actual.lowerId},${actual.yaw},${actual.revision},${actual.frames}"
                }
            }
        }
        File(folder,"presented.csv").writeText("capture,upperId,lowerId,yaw,revision,frames\n"+rows.joinToString("\n"))
        for (hair in 0..3) {
            val previous=receipt().frames;revision++
            compose.runOnIdle { selection.value=selection.value.copy(hairIndex=hair,revision=revision);yaw.value=0f }
            compose.waitUntil(10_000) { receipt().revision==revision && receipt().frames>=previous+4 }
            val bitmap=InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
            File(folder,"hair-$hair.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG,100,it) };bitmap.recycle()
        }
        val startFrames=receipt().frames
        val started=android.os.SystemClock.elapsedRealtimeNanos()
        repeat(120) {
            InstrumentationRegistry.getInstrumentation().runOnMainSync { yaw.value=StageRules.yaw(yaw.value+3f) }
            compose.mainClock.advanceTimeByFrame()
            Thread.sleep(16)
        }
        val elapsed=(android.os.SystemClock.elapsedRealtimeNanos()-started)/1_000_000_000.0
        val submitted=receipt().frames-startFrames
        File(folder,"performance.json").writeText("{\"seconds\":$elapsed,\"submittedFrames\":$submitted,\"submissionFps\":${submitted/elapsed},\"note\":\"Emulator CPU frame submission rate, not physical device GPU presentation guarantee\"}")
        compose.onNodeWithTag("stage_front").performClick()
        compose.waitUntil(5000) { receipt().yaw==0f }
        Thread.sleep(250)
        val idleFrames=receipt().frames
        Thread.sleep(700)
        assertEquals("Idle stage must not keep drawing", idleFrames, receipt().frames)
        compose.onNodeWithTag("stage_surface").performTouchInput { swipeLeft() }
        compose.waitUntil(5000) { receipt().yaw != 0f }
        compose.onNodeWithTag("stage_front").performClick()
        compose.waitUntil(5000) { receipt().yaw == 0f }
    }
    @Test fun loadingFailureCanRetryAndUnknownPersonalItemsUseExplicitBase() {
        val context=ApplicationProvider.getApplicationContext<Context>()
        val valid=runBlocking { StageAssetRepository(context).load() }
        val bundle=mutableStateOf<StageBundle?>(null)
        val failed=mutableStateOf(true)
        compose.setContent { MaterialTheme {
            StudioStageView(bundle.value, StageChoice("personal-top","personal-bottom"), 0f, failed.value,
                mapOf("personal-top" to "我的上衣","personal-bottom" to "我的下装"),{}, {},
                { failed.value=false;bundle.value=valid })
        } }
        compose.onNodeWithText(StudioCopy.StageFailed).assertExists()
        compose.onNodeWithText(StudioCopy.App007).performClick()
        compose.waitUntil(40_000) { receipt().frames>=4 }
        assertNull(receipt().upperId);assertNull(receipt().lowerId)
        compose.onNodeWithText(StudioCopy.StageUnavailable).assertExists()
    }
}
