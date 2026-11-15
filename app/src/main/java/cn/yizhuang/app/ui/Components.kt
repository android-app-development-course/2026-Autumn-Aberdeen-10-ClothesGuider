package cn.yizhuang.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import cn.yizhuang.app.R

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
@Composable fun InlineError(resource: Int?) {
    resource?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodyMedium) }
}
