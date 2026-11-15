package cn.yizhuang.app

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import cn.yizhuang.app.ui.studio.StudioViewModel
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ChatRetryTest {
    @Test fun failedChatRetainsDraftAndRetryDoesNotDuplicateMessageOrConsumeQuota() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<YizhuangApplication>()
        app.database.clearAllTables()
        app.studio.set("service_url", "http://127.0.0.1:1")
        val owner = object : ViewModelStoreOwner { override val viewModelStore = ViewModelStore() }
        val vm = ViewModelProvider(owner, ViewModelProvider.AndroidViewModelFactory(app))[StudioViewModel::class.java]
        try {
            withTimeout(10_000) { vm.profile.filter { it.serviceUrl.isNotBlank() }.first() }
            vm.updateDraft("只用我的已有衣物")
            vm.send()
            withTimeout(10_000) { vm.chatBusy.filter { !it }.first() }
            val first = app.studio.messages.first().single()
            assertEquals("failed", first.status)
            assertEquals("只用我的已有衣物", vm.draft.value)
            assertEquals(40, vm.remaining())
            vm.send(first)
            withTimeout(10_000) { vm.chatBusy.filter { !it }.first() }
            val retried = app.studio.messages.first()
            assertEquals(1, retried.size)
            assertEquals(first.id, retried.single().id)
            assertEquals(40, vm.remaining())
            vm.clearChat()
            withTimeout(10_000) { app.studio.messages.filter { it.isEmpty() }.first() }
            withTimeout(10_000) { vm.draft.filter { it.isEmpty() }.first() }
            assertEquals("", vm.draft.value)
        } finally { owner.viewModelStore.clear(); app.database.clearAllTables() }
    }
}
