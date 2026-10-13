package cn.yizhuang.app.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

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
@Database(entities = [InventoryItem::class], version = 1, exportSchema = true)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() { abstract fun inventory(): InventoryDao }
