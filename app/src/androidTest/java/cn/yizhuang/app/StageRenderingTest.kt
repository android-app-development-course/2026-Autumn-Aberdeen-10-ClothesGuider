package cn.yizhuang.app

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import cn.yizhuang.app.data.*
import cn.yizhuang.app.ui.studio.StudioGarment
import cn.yizhuang.app.ui.studio.stage.StudioStageView
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StageRenderingTest {
    @get:Rule val compose = createComposeRule()

    @Test fun allFifteenPackagedOutfitsLoadInThePreview() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val tops = StudioCatalog.samples.filter { it.category == Category.TOP }
        val bottoms = StudioCatalog.samples.filter { it.category == Category.BOTTOM }
        val files = tops.flatMap { top -> bottoms.map { bottom ->
            requireNotNull(stageDemoAsset(top.id, bottom.id)).substringAfterLast('/')
        } }
        assertEquals(15, files.toSet().size)
        assertEquals(files.toSet(), context.assets.list("stage").orEmpty().toSet())
        val top = mutableStateOf(tops.first())
        val bottom = mutableStateOf(bottoms.first())
        compose.setContent {
            MaterialTheme {
                StudioStageView(top.value.asGarment(), bottom.value.asGarment(), true) {}
            }
        }
        for (upper in tops) for (lower in bottoms) {
            compose.runOnIdle { top.value = upper; bottom.value = lower }
            val description = StudioCopy.format(StudioCopy.StageAccessible, "${upper.name}、${lower.name}")
            compose.waitUntil(10_000) {
                compose.onAllNodesWithTag("stage_demo_image", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithContentDescription(description, useUnmergedTree = true).assertIsDisplayed()
        }
    }

    @Test fun personalDressUsesFlatLayAndShowsMissingPhoto() {
        val dress = StudioGarment("personal-dress", "我的连衣裙", Category.DRESS, "", null)
        compose.setContent {
            MaterialTheme { StudioStageView(dress, null, true) {} }
        }
        compose.onNodeWithTag("stage_flat_lay").assertIsDisplayed()
        compose.onNodeWithText(dress.name).assertIsDisplayed()
        compose.onNodeWithText(StudioCopy.StageNoPhoto).assertIsDisplayed()
        compose.onNodeWithTag("stage_avatar_toggle").assertDoesNotExist()
        compose.onNodeWithTag("stage_demo_image").assertDoesNotExist()
    }

    private fun SampleGarment.asGarment() =
        StudioGarment(id, name, category, label, "file:///android_asset/reference/$asset", sample = true)
}
