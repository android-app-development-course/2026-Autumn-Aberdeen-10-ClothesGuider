package cn.yizhuang.app

import android.app.Application
import androidx.room.Room
import cn.yizhuang.app.data.*

/** Guest storage keeps the original filenames so upgrades preserve the local wardrobe. */
class LocalLibrary(application: Application, accountId: String?) {
    private val prefix = accountId?.let { "account_${it}_" }.orEmpty()
    val database by lazy {
        Room.databaseBuilder(application, AppDatabase::class.java, "${prefix}yizhuang.db")
            .addMigrations(AppDatabase.MIGRATION_1_2).build()
    }
    val inventory by lazy { InventoryRepository(database.inventory(), ImageStore(application, "${prefix}inventory_images")) }
    val profiles by lazy { ProfileRepository(application, prefix) }
    val studio by lazy { StudioRepository(database.studio()) }
}

class YizhuangApplication : Application() {
    val guest by lazy { LocalLibrary(this, null) }
    private val libraries = mutableMapOf<String, LocalLibrary>()
    @Synchronized fun library(accountId: String?): LocalLibrary {
        if (accountId == null) return guest
        require(accountId.matches(Regex("[a-f0-9]{32}")))
        return libraries.getOrPut(accountId) { LocalLibrary(this, accountId) }
    }
    val database get() = guest.database
    val inventory get() = guest.inventory
    val profiles get() = guest.profiles
    val studio get() = guest.studio
}
