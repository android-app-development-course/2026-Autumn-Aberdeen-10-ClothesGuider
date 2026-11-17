package cn.yizhuang.app

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import cn.yizhuang.app.data.*
import cn.yizhuang.app.ui.studio.stage.StageViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StageStateTest {
    @Test fun dressRestartRestoresLastPairAndDeletionRemovesStaleIds() = runBlocking {
        val app=ApplicationProvider.getApplicationContext<YizhuangApplication>()
        app.database.clearAllTables()
        val runner=InstrumentationRegistry.getInstrumentation()
        val items=listOf(StageCandidate("top-first",Category.TOP),StageCandidate("top-last",Category.TOP),
            StageCandidate("bottom-first",Category.BOTTOM),StageCandidate("bottom-last",Category.BOTTOM),StageCandidate("dress",Category.DRESS))
        fun make(): Pair<ViewModelStore,StageViewModel> {
            val store=ViewModelStore();var result:StageViewModel?=null
            runner.runOnMainSync {
                val owner=object:ViewModelStoreOwner { override val viewModelStore=store }
                val factory=object:ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST") override fun <T:androidx.lifecycle.ViewModel> create(c:Class<T>):T=StageViewModel(app,SavedStateHandle()) as T
                }
                result=ViewModelProvider(owner,factory)[StageViewModel::class.java]
                result!!.candidates(false,items)
            }
            return store to result!!
        }
        suspend fun waitProfile(predicate:(StudioProfile)->Boolean) {
            kotlinx.coroutines.withTimeout(10_000) { app.studio.profile.first(predicate) }
        }
        val (firstStore,first)=make()
        waitProfile { it["stage_top"]=="top-first" }
        runner.runOnMainSync { first.selectTop("top-last");first.selectBottom("bottom-last");first.selectTop("dress") }
        waitProfile { it["stage_top"]=="dress" && it["stage_last_upper"]=="top-last" && it["stage_last_lower"]=="bottom-last" }
        runner.runOnMainSync { firstStore.clear() }
        val (nextStore,next)=make()
        try {
            kotlinx.coroutines.withTimeout(10_000) { while (next.selection.value.dressId!="dress") kotlinx.coroutines.delay(10) }
            runner.runOnMainSync { next.twoPiece() }
            waitProfile { it["stage_top"]=="top-last" && it["stage_bottom"]=="bottom-last" }
            assertNull(next.selection.value.dressId)
            runner.runOnMainSync { next.candidates(false,items.filterNot { it.id in setOf("top-last","bottom-last") }) }
            waitProfile { it["stage_top"]=="top-first" && it["stage_bottom"]=="bottom-first" }
        } finally { runner.runOnMainSync { nextStore.clear() };app.database.clearAllTables() }
    }
}
