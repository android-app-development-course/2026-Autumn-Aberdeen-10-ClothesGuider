package cn.yizhuang.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import cn.yizhuang.app.R

// Editorial content is original text; no unlicensed photography is bundled.
data class StyleContent(val id: String, val title: Int, val intro: Int, val features: Int, val scenes: Int)
val initialStyles = listOf(
    StyleContent("intellectual", R.string.style_intellectual, R.string.style_intellectual_intro, R.string.style_intellectual_features, R.string.style_intellectual_scenes),
    StyleContent("casual", R.string.style_casual, R.string.style_casual_intro, R.string.style_casual_features, R.string.style_casual_scenes),
    StyleContent("minimal", R.string.style_minimal, R.string.style_minimal_intro, R.string.style_minimal_features, R.string.style_minimal_scenes),
)
@Composable fun HomeScreen(onAdd: () -> Unit, onInventory: () -> Unit, onStyle: (String) -> Unit) {
    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        item {
            Text(stringResource(R.string.home_eyebrow), color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.home_title), style = MaterialTheme.typography.headlineLarge)
            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.home_body), style = MaterialTheme.typography.bodyLarge)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.build_library), style = MaterialTheme.typography.titleLarge)
                    Text(stringResource(R.string.build_library_body))
                    Button(onClick = onAdd) { Icon(Icons.Outlined.Add, null); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.add_item)) }
                    TextButton(onClick = onInventory) { Text(stringResource(R.string.view_library)) }
                }
            }
        }
        item { Text(stringResource(R.string.explore_styles), style = MaterialTheme.typography.titleLarge) }
        initialStyles.forEach { style ->
            item(key = style.id) {
                OutlinedCard(onClick = { onStyle(style.id) }) {
                    Row(Modifier.fillMaxWidth().padding(20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(stringResource(style.title), style = MaterialTheme.typography.titleLarge)
                            Text(stringResource(style.intro), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.AutoMirrored.Outlined.ArrowForward, stringResource(R.string.view_style))
                    }
                }
            }
        }
    }
}
@Composable fun StyleScreen(style: StyleContent, onAdd: () -> Unit) {
    LazyColumn(contentPadding = PaddingValues(24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        item { Text(stringResource(style.title), style = MaterialTheme.typography.headlineLarge) }
        item { Text(stringResource(style.intro), style = MaterialTheme.typography.bodyLarge) }
        item { Text(stringResource(R.string.style_features), style = MaterialTheme.typography.titleLarge) }
        item { Text(stringResource(style.features), style = MaterialTheme.typography.bodyLarge) }
        item { Text(stringResource(R.string.style_scenes), style = MaterialTheme.typography.titleLarge) }
        item { Text(stringResource(style.scenes), style = MaterialTheme.typography.bodyLarge) }
        item { Text(stringResource(R.string.style_freedom), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        item { Button(onClick = onAdd) { Text(stringResource(R.string.add_favorite_item)) } }
    }
}
