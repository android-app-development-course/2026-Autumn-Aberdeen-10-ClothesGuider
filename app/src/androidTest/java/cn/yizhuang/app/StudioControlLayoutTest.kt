package cn.yizhuang.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import cn.yizhuang.app.ui.studio.ChipRow
import cn.yizhuang.app.ui.studio.PrimaryAction
import cn.yizhuang.app.ui.studio.SmallAction
import cn.yizhuang.app.ui.studio.StudioField
import cn.yizhuang.app.ui.studio.StudioSelect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class StudioControlLayoutTest {
    @get:Rule val compose = createComposeRule()

    @Test fun fieldsAndFormActionsStayAlignedOnNarrowScreen() {
        val name = mutableStateOf("")
        val category = mutableStateOf("上衣")
        compose.setContent {
            MaterialTheme {
                Column(Modifier.width(320.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StudioField("名称", name.value, { name.value = it }, Modifier.weight(1f), placeholder = "请输入名称")
                        StudioSelect("分类", category.value, listOf("上衣", "下装"), Modifier.weight(1f)) { category.value = it }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SmallAction("从相册选择", Modifier.weight(1f).testTag("album")) {}
                        SmallAction("拍照", Modifier.weight(1f).testTag("camera")) {}
                    }
                    SmallAction("颜色、标签与备注 ›", Modifier.fillMaxWidth().testTag("details")) {}
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SmallAction("取消", Modifier.weight(1f).testTag("cancel")) {}
                        PrimaryAction("保存单品并入库", Modifier.weight(1f).testTag("save")) {}
                    }
                    ChipRow(listOf("日常通勤", "约会", "出片专场", "日常出行"), "约会") {}
                }
            }
        }
        val input = compose.onNodeWithContentDescription("名称")
        val select = compose.onNodeWithContentDescription("分类")
        input.assertHeightIsEqualTo(48.dp)
        select.assertHeightIsEqualTo(48.dp)
        assertEquals(input.fetchSemanticsNode().boundsInRoot.center.y, select.fetchSemanticsNode().boundsInRoot.center.y, 1f)
        val placeholder = compose.onNodeWithText("请输入名称", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue(kotlin.math.abs(placeholder.center.y - input.fetchSemanticsNode().boundsInRoot.center.y) < 3f)
        val tags = listOf("album", "camera", "details", "cancel", "save")
        tags.forEach { compose.onNodeWithTag(it).assertHeightIsEqualTo(48.dp).assertIsDisplayed() }
        compose.onNodeWithTag("album").assertWidthIsEqualTo(156.dp)
        compose.onNodeWithTag("camera").assertWidthIsEqualTo(156.dp)
        compose.onNodeWithTag("details").assertWidthIsEqualTo(320.dp)
        compose.onNodeWithTag("cancel").assertWidthIsEqualTo(156.dp)
        compose.onNodeWithTag("save").assertWidthIsEqualTo(156.dp)
        val sceneWidths = listOf("日常通勤", "约会", "出片专场", "日常出行").map { label ->
            compose.onNodeWithText(label).assertHeightIsEqualTo(48.dp).fetchSemanticsNode().boundsInRoot.width
        }
        assertTrue(sceneWidths.maxOrNull()!! - sceneWidths.minOrNull()!! <= 1f)
        input.performTextInput("白衬衫")
        assertEquals("白衬衫", name.value)
        select.performClick()
        compose.onNodeWithText("下装").performClick()
        assertEquals("下装", category.value)
    }
}
