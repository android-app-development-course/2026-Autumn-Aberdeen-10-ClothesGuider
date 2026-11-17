package cn.yizhuang.app.ui.studio.stage

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import cn.yizhuang.app.data.StudioCopy
import cn.yizhuang.app.data.stageDemoAsset
import cn.yizhuang.app.ui.studio.*
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent

@Composable
internal fun StudioStageView(
    top: StudioGarment?,
    bottom: StudioGarment?,
    avatarVisible: Boolean,
    onToggleAvatar: () -> Unit,
) {
    val items = listOfNotNull(top, bottom)
    val asset = if (top?.sample == true && bottom?.sample == true) stageDemoAsset(top.id, bottom.id) else null
    val showDemo = asset != null && avatarVisible
    Column(Modifier.fillMaxWidth().testTag("stage_preview")) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SText(if (showDemo) StudioCopy.StageStandard else StudioCopy.StageClothesOnly, 11f, true)
            if (asset != null) {
                SmallAction(
                    if (showDemo) StudioCopy.StageHideAvatar else StudioCopy.StageShowAvatar,
                    Modifier.testTag("stage_avatar_toggle"),
                    onClick = onToggleAvatar,
                )
            }
        }
        if (asset != null && avatarVisible) {
            key(asset) {
                StageDemoPhoto(
                    asset,
                    StudioCopy.format(StudioCopy.StageAccessible, items.joinToString("、") { it.name }),
                )
            }
            SText(StudioCopy.StageApproximation, 10f, color = StudioColors.Subtle, modifier = Modifier.padding(top = 6.dp))
        } else if (items.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth().height(180.dp).testTag("stage_flat_lay"),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items.forEach { garment ->
                    Column(
                        Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(12.dp))
                            .background(Color.White).padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            if (garment.photo == null) {
                                SText(StudioCopy.StageNoPhoto, 11f, color = StudioColors.Subtle)
                            } else {
                                SubcomposeAsyncImage(
                                    model = garment.photo,
                                    contentDescription = garment.name,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Fit,
                                    error = {
                                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                            SText(StudioCopy.StagePhotoUnavailable, 11f, color = StudioColors.Subtle)
                                        }
                                    },
                                )
                            }
                        }
                        SText(garment.name, 11f, true, maxLines = 2)
                    }
                }
            }
        } else {
            SText(StudioCopy.StageEmpty, color = StudioColors.Subtle, modifier = Modifier.padding(vertical = 12.dp))
        }
    }
}

@Composable
private fun StageDemoPhoto(asset: String, description: String) {
    var attempt by remember { mutableIntStateOf(0) }
    key(attempt) {
        SubcomposeAsyncImage(
            model = "file:///android_asset/$asset",
            contentDescription = description,
            modifier = Modifier.fillMaxWidth().height(336.dp).testTag("stage_surface")
                .clip(RoundedCornerShape(14.dp)).background(Color(0xFFFDFDFC)),
            contentScale = ContentScale.Fit,
            loading = {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    SText(StudioCopy.StageLoading, 11f, color = StudioColors.Subtle)
                }
            },
            error = {
                Column(
                    Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    SText(StudioCopy.StageFailed, 11f)
                    SmallAction(StudioCopy.App007) { attempt++ }
                }
            },
            success = { SubcomposeAsyncImageContent(Modifier.testTag("stage_demo_image")) },
        )
    }
}
