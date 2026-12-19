package cn.yizhuang.app

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test

/** Only run registration against an explicitly selected temporary account service. */
class AccountFlowTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private fun text(value: String): SemanticsNodeInteraction {
        compose.waitUntil(20_000) { compose.onAllNodesWithText(value).fetchSemanticsNodes().isNotEmpty() }
        return compose.onNodeWithText(value)
    }

    private fun home() {
        compose.waitUntil(20_000) { compose.onAllNodesWithTag("nav_home").fetchSemanticsNodes().isNotEmpty() }
    }

    private fun logout(username: String) {
        compose.onNodeWithTag("nav_profile").performClick()
        text("账号与个人信息").performScrollTo().performClick()
        text("$username · 退出登录").performScrollTo().performClick()
        text("欢迎回来").assertExists()
    }

    @Test fun registerLogoutLoginAndGuest() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("testAccounts") == "true")
        val username = "native_" + System.currentTimeMillis()
        val password = "Preview-test-123"
        text("还没有账号？立即注册").performScrollTo().performClick()
        text("昵称").performTextInput("Preview")
        text("账号").performTextInput(username)
        text("密码").performTextInput(password)
        text("确认密码").performTextInput(password)
        text("注册并进入").performScrollTo().performClick()
        text("开始探索").performScrollTo().performClick()
        home()
        text("下午好，Preview").assertExists()
        compose.onNodeWithTag("add_item").performClick()
        compose.onNodeWithContentDescription("单品名称 *").performTextInput(username)
        text("保存单品并入库").performScrollTo().performClick()
        text(username).assertExists()
        logout(username)
        text("账号").performTextInput(username)
        text("密码").performTextInput(password)
        text("登录").performScrollTo().performClick()
        home()
        text(username).assertExists()
        compose.activityRule.scenario.recreate()
        home()
        text(username).assertExists()
        logout(username)
        text("先逛逛").performScrollTo().performClick()
        compose.waitUntil(20_000) {
            compose.onAllNodesWithText("开始探索").fetchSemanticsNodes().isNotEmpty() ||
                compose.onAllNodesWithTag("nav_home").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText(username).assertDoesNotExist()
    }
}
