package cn.yizhuang.app

import android.app.Application
import androidx.room.Room
import cn.yizhuang.app.data.*

class YizhuangApplication : Application() {
    val database by lazy { Room.databaseBuilder(this, AppDatabase::class.java, "yizhuang.db").build() }
    val inventory by lazy { InventoryRepository(database.inventory(), ImageStore(this)) }
    val profiles by lazy { ProfileRepository(this) }
}
