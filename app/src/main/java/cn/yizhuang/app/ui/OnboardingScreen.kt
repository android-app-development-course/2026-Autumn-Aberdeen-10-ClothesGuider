package cn.yizhuang.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import cn.yizhuang.app.R
import cn.yizhuang.app.data.Gender

@Composable fun OnboardingScreen(busy: Boolean, error: Int?, onContinue: (Gender) -> Unit) {
    var selected by rememberSaveable { mutableStateOf(Gender.UNDISCLOSED.name) }
    Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Spacer(Modifier.height(24.dp))
        Icon(Icons.Outlined.Checkroom, null, Modifier.size(56.dp), tint = MaterialTheme.colorScheme.primary)
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineLarge)
        Text(stringResource(R.string.onboarding_title), style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(R.string.onboarding_body), style = MaterialTheme.typography.bodyLarge)
        HorizontalDivider()
        Text(stringResource(R.string.gender_prompt), style = MaterialTheme.typography.titleMedium)
        GenderSelector(Gender.valueOf(selected), !busy) { selected = it.name }
        Text(stringResource(R.string.gender_help), style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(stringResource(R.string.privacy_brief), style = MaterialTheme.typography.bodyMedium)
        InlineError(error)
        Button(onClick = { onContinue(Gender.valueOf(selected)) }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(if (busy) R.string.saving else R.string.start_exploring))
        }
    }
}
@Composable fun GenderSelector(selected: Gender, enabled: Boolean = true, onSelect: (Gender) -> Unit) {
    Column {
        Gender.entries.forEach { gender ->
            Surface(onClick = { onSelect(gender) }, enabled = enabled, color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.small) {
                Row(Modifier.padding(vertical = 2.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    RadioButton(selected == gender, onClick = null, enabled = enabled)
                    Spacer(Modifier.width(12.dp))
                    Text(stringResource(gender.label), Modifier.padding(vertical = 14.dp))
                }
            }
        }
    }
}
