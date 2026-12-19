package cn.yizhuang.app

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import cn.yizhuang.app.data.*
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Requires a dedicated test installation. */
@RunWith(AndroidJUnit4::class)
class StageFlowTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @OptIn(ExperimentalTestApi::class)
    @Test fun selectorsAndRecreationKeepTheSelectedPair() {
        val app = compose.activity.application as YizhuangApplication
        runBlocking {
            app.database.clearAllTables()
            app.profiles.save(Gender.UNDISCLOSED, true)
        }
        compose.waitUntil(20_000) { compose.onAllNodesWithText("先逛逛").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("先逛逛").performScrollTo().performClick()
        val tops = StudioCatalog.samples.filter { it.category == Category.TOP }
        val bottoms = StudioCatalog.samples.filter { it.category == Category.BOTTOM }
        fun awaitPair(top: SampleGarment, bottom: SampleGarment) {
            val description = StudioCopy.format(StudioCopy.StageAccessible, "${top.name}、${bottom.name}")
            compose.waitUntil(10_000) {
                compose.onAllNodesWithContentDescription(description, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() &&
                    compose.onAllNodesWithTag("stage_demo_image", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
            }
        }
        fun next(tag: String) {
            val screen = compose.onNodeWithTag("outfit_screen")
            screen.performScrollToNode(hasTestTag(tag))
            compose.onNodeWithTag(tag).performTouchInput { click() }
            screen.performScrollToIndex(0)
        }
        compose.waitUntil(20_000) { compose.onAllNodesWithTag("nav_outfit").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("nav_outfit").performClick()
        awaitPair(tops[0], bottoms[0])
        next("stage_top_next")
        awaitPair(tops[1], bottoms[0])
        next("stage_bottom_next")
        awaitPair(tops[1], bottoms[1])

        compose.onNodeWithTag("stage_avatar_toggle").performClick()
        compose.onNodeWithTag("stage_flat_lay").assertIsDisplayed()
        compose.onNodeWithTag("stage_demo_image", useUnmergedTree = true).assertDoesNotExist()
        compose.activityRule.scenario.recreate()
        compose.waitUntil(10_000) { compose.onAllNodesWithTag("stage_flat_lay").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("stage_avatar_toggle").performClick()
        awaitPair(tops[1], bottoms[1])

        compose.onNodeWithTag("nav_home").performClick()
        compose.onNodeWithTag("nav_outfit").performClick()
        awaitPair(tops[1], bottoms[1])
        compose.onNodeWithTag("stage_library_toggle").performClick()
        compose.onNodeWithText(StudioCopy.StageEmpty).assertIsDisplayed()
        compose.onNodeWithTag("stage_library_toggle").performClick()
        awaitPair(tops[0], bottoms[0])
    }
}
