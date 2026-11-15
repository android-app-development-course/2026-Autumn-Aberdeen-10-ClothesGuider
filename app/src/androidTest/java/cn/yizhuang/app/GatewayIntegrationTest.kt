package cn.yizhuang.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import cn.yizhuang.app.data.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GatewayIntegrationTest {
    @Test fun androidCallsLocalBackendWithRealInventoryContext() = runBlocking {
        val url = InstrumentationRegistry.getArguments().getString("serviceUrl").orEmpty()
        assumeTrue("Run with a local API and the serviceUrl instrumentation argument", url.isNotBlank())
        val gateway = AssistantGateway()
        val profile = StudioProfile(mapOf("service_url" to url))
        val items = listOf(InventoryItem(id = "android-shirt", name = "测试衬衫", category = Category.TOP, color = "白色"),
            InventoryItem(id = "android-pants", name = "测试长裤", category = Category.BOTTOM, color = "黑色"))
        assertTrue(gateway.check(url).contains("连接成功"))
        val outfit = gateway.outfit(items, emptyList(), profile, "日常通勤", "高知感")
        assertEquals(listOf("android-shirt", "android-pants"), outfit.items.map { it.id })
        assertTrue(outfit.demo)
        val reply = gateway.chat("android-network-test", "只用已有衣物搭配", items, emptyList(), profile, "日常通勤", "高知感")
        assertTrue(reply.demo); assertTrue(reply.content.contains("测试衬衫"))
    }
    @Test fun privateModeDoesNotCallConfiguredUnreachableService() = runBlocking {
        val profile = StudioProfile(mapOf("service_url" to "http://127.0.0.1:1", "mode" to "无痕隐私模式"))
        val reply = AssistantGateway().chat("private-request", "日常穿搭", emptyList(), emptyList(), profile, "日常通勤", "高知感")
        assertTrue(reply.demo)
    }
}
