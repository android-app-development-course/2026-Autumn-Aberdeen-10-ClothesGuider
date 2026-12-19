package cn.yizhuang.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import cn.yizhuang.app.R

@Composable fun AccountScreen(state: AccessState, vm: AccountViewModel) {
    var register by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("") }
    var nickname by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var invalid by remember { mutableStateOf<Int?>(null) }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
        .safeDrawingPadding().imePadding().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Image(painterResource(R.drawable.account_logo), null, Modifier.size(84.dp).clip(CircleShape))
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.labelLarge)
        Text(stringResource(if (register) R.string.account_create else R.string.account_welcome),
            style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(R.string.account_intro))
        if (register) AccountField(R.string.account_nickname, nickname, { nickname = it }, state.busy)
        AccountField(R.string.account_name, name, { name = it }, state.busy)
        AccountField(R.string.account_password, password, { password = it }, state.busy, true)
        if (register) AccountField(R.string.account_confirm, confirm, { confirm = it }, state.busy, true)
        (invalid?.let { stringResource(it) } ?: state.error)?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Button(onClick = {
            invalid = when {
                !name.trim().matches(Regex("[A-Za-z0-9_]{3,32}")) -> R.string.account_user_hint
                password.codePointCount(0, password.length) !in 8..64 -> R.string.account_password_hint
                register && nickname.trim().let { it.codePointCount(0, it.length) !in 1..24 } -> R.string.account_nickname_hint
                register && password != confirm -> R.string.account_mismatch
                else -> null
            }
            if (invalid == null) vm.enter(name, password, nickname.takeIf { register })
        }, enabled = !state.busy, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(stringResource(if (state.busy) R.string.account_working else if (register) R.string.account_register else R.string.account_login))
        }
        if (state.retrySession) TextButton(onClick = vm::restore, enabled = !state.busy) { Text(stringResource(R.string.account_retry)) }
        TextButton(onClick = { register = !register; password = ""; confirm = ""; invalid = null; vm.dismissError() }, enabled = !state.busy) {
            Text(stringResource(if (register) R.string.account_existing else R.string.account_new))
        }
        OutlinedButton(onClick = vm::guest, enabled = !state.busy, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(stringResource(R.string.account_guest)) }
        Text(stringResource(R.string.account_local), style = MaterialTheme.typography.bodySmall)
    }
}

@Composable private fun AccountField(label: Int, value: String, change: (String) -> Unit, busy: Boolean, secret: Boolean = false) {
    OutlinedTextField(value, change, Modifier.fillMaxWidth(), enabled = !busy, singleLine = true,
        label = { Text(stringResource(label)) }, visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = if (secret) KeyboardType.Password else KeyboardType.Text))
}
