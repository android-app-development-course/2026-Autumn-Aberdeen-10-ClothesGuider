package cn.yizhuang.app.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

class Converters {
    @TypeConverter fun category(value: String): Category = Category.valueOf(value)
    @TypeConverter fun category(value: Category): String = value.name
}
@Dao
interface InventoryDao {
    @Query("SELECT * FROM inventory ORDER BY updatedAt DESC") fun observeAll(): Flow<List<InventoryItem>>
    @Query("SELECT * FROM inventory WHERE id = :id") suspend fun find(id: String): InventoryItem?
    @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insert(item: InventoryItem)
    @Update suspend fun update(item: InventoryItem): Int
    @Query("DELETE FROM inventory WHERE id = :id") suspend fun delete(id: String)
}
@Dao
interface StudioDao {
    @Query("SELECT * FROM studio_settings") fun settings(): Flow<List<StudioSetting>>
    @Upsert suspend fun put(setting: StudioSetting)
    @Upsert suspend fun putAll(settings: List<StudioSetting>)
    @Query("SELECT * FROM chat_messages ORDER BY createdAt, id") fun messages(): Flow<List<ChatMessage>>
    @Upsert suspend fun message(message: ChatMessage)
    @Query("SELECT * FROM favorites ORDER BY createdAt DESC") fun favorites(): Flow<List<Favorite>>
    @Upsert suspend fun favorite(favorite: Favorite)
    @Query("DELETE FROM favorites WHERE id = :id") suspend fun removeFavorite(id: String)
    @Query("SELECT * FROM preferences ORDER BY updatedAt DESC") fun preferences(): Flow<List<UserPreference>>
    @Upsert suspend fun preference(preference: UserPreference)
    @Query("DELETE FROM preferences WHERE id = :id") suspend fun removePreference(id: String)
    @Query("SELECT * FROM tutorial_sessions") fun sessions(): Flow<List<TutorialSession>>
    @Query("SELECT * FROM tutorial_sessions WHERE lookId = :lookId") suspend fun findSession(lookId: String): TutorialSession?
    @Upsert suspend fun session(session: TutorialSession)
    @Query("DELETE FROM chat_messages") suspend fun clearChat()
    @Query("DELETE FROM preferences") suspend fun clearPreferences()
}
@Database(entities = [InventoryItem::class, StudioSetting::class, ChatMessage::class, Favorite::class,
    UserPreference::class, TutorialSession::class], version = 2, exportSchema = true)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun inventory(): InventoryDao
    abstract fun studio(): StudioDao
    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS studio_settings (`key` TEXT NOT NULL PRIMARY KEY, value TEXT NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS chat_messages (id TEXT NOT NULL PRIMARY KEY, role TEXT NOT NULL, content TEXT NOT NULL, status TEXT NOT NULL, createdAt INTEGER NOT NULL, replyTo TEXT)")
                db.execSQL("CREATE TABLE IF NOT EXISTS favorites (id TEXT NOT NULL PRIMARY KEY, kind TEXT NOT NULL, title TEXT NOT NULL, payload TEXT NOT NULL, createdAt INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS preferences (id TEXT NOT NULL PRIMARY KEY, content TEXT NOT NULL, source TEXT NOT NULL, confirmed INTEGER NOT NULL, updatedAt INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS tutorial_sessions (lookId TEXT NOT NULL PRIMARY KEY, currentStep INTEGER NOT NULL, completed INTEGER NOT NULL, choice TEXT NOT NULL, pending TEXT NOT NULL, shown INTEGER NOT NULL, updatedAt INTEGER NOT NULL)")
            }
        }
    }
}
