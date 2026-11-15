package cn.yizhuang.app.ui.studio

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cn.yizhuang.app.data.*

@Composable fun StudioChat(vm: StudioViewModel, profile: StudioProfile, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    val stored by vm.messages.collectAsStateWithLifecycle()
    val temporary by vm.privateMessages.collectAsStateWithLifecycle()
    val messages = if (profile.privateMode) temporary else stored
    val input by vm.draft.collectAsStateWithLifecycle()
    val busy by vm.chatBusy.collectAsStateWithLifecycle()
    val error by vm.chatError.collectAsStateWithLifecycle()
    val state = rememberLazyListState()
    LaunchedEffect(messages.size, busy) { if (messages.isNotEmpty()) state.animateScrollToItem(messages.size) }
    Column(Modifier.fillMaxSize().background(Color(0xFAF8F3EC)).imePadding().testTag("studio_chat").padding(14.dp)) {
        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                SText(StudioCopy.format(StudioCopy.Chat001, (profile.assistant)), 14.5f, true)
                SText(StudioCopy.format(StudioCopy.Chat004, (vm.remaining(profile)), (if (profile.serviceUrl.isBlank() || profile.privateMode) StudioCopy.Chat002 else StudioCopy.Chat003)), 10f, color = StudioColors.Muted)
            }
            CircleButton("✕", size = 28.dp, modifier = Modifier.testTag("close_chat"), onClick = onClose)
        }
        HorizontalDivider(color = StudioColors.Wood.copy(alpha = .2f))
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), state, contentPadding = PaddingValues(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { ChatBubble(StudioCopy.format(StudioCopy.Chat008, (profile.nickname), (profile.assistant), (if (profile.privateMode) StudioCopy.Chat005 else if (profile.serviceUrl.isBlank()) StudioCopy.Chat006 else StudioCopy.Chat007)), false) }
            items(messages, key = { it.id }) { message ->
                Column(Modifier.fillMaxWidth(), horizontalAlignment = if (message.role == "user") Alignment.End else Alignment.Start) {
                    ChatBubble(message.content, message.role == "user")
                    if (message.status == "failed") SmallAction(StudioCopy.Chat009, Modifier.padding(top = 4.dp)) { vm.send(message) }
                    if (message.role == "user" && message.status == "sent") SmallAction(StudioCopy.Chat010, Modifier.padding(top = 3.dp)) { vm.preference(message.content) }
                }
            }
            if (busy) item { SText(StudioCopy.Chat011, color = StudioColors.Muted) }
        }
        if (error != null) SText(error!!, 10.5f, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(bottom = 6.dp))
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            StudioField("", input, vm::updateDraft, Modifier.weight(1f).testTag("chat_input"), placeholder = StudioCopy.Chat012)
            SmallAction(if (busy) StudioCopy.Chat013 else StudioCopy.Chat014, dark = true) { if (!busy) vm.send() }
        }
    }
}

@Composable private fun ChatBubble(text: String, user: Boolean) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (user) Arrangement.End else Arrangement.Start) {
        Box(Modifier.fillMaxWidth(.88f).background(if (user) StudioColors.Dark else Color.White.copy(alpha = .94f), RoundedCornerShape(15.dp)).padding(horizontal = 12.dp, vertical = 9.dp)) {
            SText(text, 12f, color = if (user) Color.White else StudioColors.Ink)
        }
    }
}
