package cn.yizhuang.app

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import cn.yizhuang.app.data.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class StudioPersistenceTest {
    @Test fun migratesVersionOneWithoutLosingWardrobe() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "migration-${UUID.randomUUID()}.db"
        val file = context.getDatabasePath(name).apply { parentFile!!.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            db.execSQL("CREATE TABLE inventory (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, category TEXT NOT NULL, imageRef TEXT, color TEXT NOT NULL, tags TEXT NOT NULL, notes TEXT NOT NULL, brand TEXT NOT NULL, shade TEXT NOT NULL, purpose TEXT NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL)")
            db.execSQL("INSERT INTO inventory VALUES ('kept-id','旧版白衬衫','TOP',NULL,'白色','通勤','','','','',100,100)")
            db.version = 1
        }
        val db = Room.databaseBuilder(context, AppDatabase::class.java, name).addMigrations(AppDatabase.MIGRATION_1_2).build()
        try {
            assertEquals("旧版白衬衫", db.inventory().find("kept-id")?.name)
            db.studio().put(StudioSetting("nickname", "迁移后昵称"))
            assertEquals("迁移后昵称", db.studio().settings().first().single().value)
        } finally { db.close(); context.deleteDatabase(name) }
    }
    @Test fun sessionsPreferencesChatAndFavoritesSurviveReopenAndKeepStableReferences() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "studio-${UUID.randomUUID()}.db"
        var db = Room.databaseBuilder(context, AppDatabase::class.java, name).build()
        try {
            val session = TutorialRules.choose(TutorialSession("natural", currentStep = 2), "later", listOf("眉部"))
            db.studio().session(TutorialRules.leave(session).first)
            val message = ChatMessage(id = "request-one", role = "user", content = "只用已有衣服", status = "failed")
            db.studio().message(message)
            db.studio().message(message.copy(status = "sent"))
            db.studio().message(ChatMessage(id = "reply-request-one", role = "assistant", content = "演示回复", replyTo = message.id))
            db.studio().preference(UserPreference(id = "preference", content = "不喜欢裙子"))
            db.studio().favorite(Favorite("favorite", "outfit", "通勤", "{\"items\":[{\"id\":\"deleted-item\",\"name\":\"衬衫\"}]}"))
            db.close()
            db = Room.databaseBuilder(context, AppDatabase::class.java, name).build()
            val restored = db.studio().sessions().first().single()
            assertEquals(2, restored.currentStep)
            assertTrue(TutorialRules.leave(restored).second.isEmpty())
            assertEquals(2, db.studio().messages().first().size)
            assertEquals("sent", db.studio().messages().first().first { it.id == "request-one" }.status)
            assertEquals("不喜欢裙子", db.studio().preferences().first().single().content)
            db.studio().removePreference("preference")
            assertTrue(db.studio().preferences().first().isEmpty())
            assertTrue(db.studio().favorites().first().single().payload.contains("deleted-item"))
        } finally { db.close(); context.deleteDatabase(name) }
    }
}
