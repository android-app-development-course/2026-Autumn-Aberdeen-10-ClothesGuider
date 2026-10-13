package cn.yizhuang.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import cn.yizhuang.app.R
import cn.yizhuang.app.data.Category
import coil.compose.SubcomposeAsyncImage

@Composable fun LoadingPanel(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}
@Composable fun ErrorPanel(retry: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.load_failed))
        Button(onClick = retry) { Text(stringResource(R.string.retry)) }
    }
}
@Composable fun ItemPhoto(model: Any?, category: Category, modifier: Modifier = Modifier) {
    Surface(modifier, color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.medium) {
        if (model == null) PhotoFallback(category) else SubcomposeAsyncImage(
            model = model, contentDescription = stringResource(R.string.item_photo),
            contentScale = ContentScale.Crop, loading = { PhotoFallback(category) },
            error = { PhotoFallback(category, failed = true) },
        )
    }
}
@Composable private fun PhotoFallback(category: Category, failed: Boolean = false) {
    Column(Modifier.fillMaxSize().padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center) {
        Icon(if (category.isBeauty) Icons.Outlined.Face else Icons.Outlined.Checkroom,
            contentDescription = null, modifier = Modifier.size(32.dp), tint = MaterialTheme.colorScheme.primary)
        if (failed) Text(stringResource(R.string.photo_unavailable), style = MaterialTheme.typography.labelSmall)
    }
}
@Composable fun InlineError(resource: Int?) {
    resource?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodyMedium) }
}
