package ir.petropro.app.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ProgramEntity::class, DayEntity::class, ItemEntity::class, SetLogEntity::class,
        CheckinEntity::class, OutboxEntity::class, MediaEntity::class, NotificationEntity::class,
        ReadCacheEntity::class,
    ],
    version = 5,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun programDao(): ProgramDao
    abstract fun setLogDao(): SetLogDao
    abstract fun checkinDao(): CheckinDao
    abstract fun outboxDao(): OutboxDao
    abstract fun mediaDao(): MediaDao
    abstract fun notificationDao(): NotificationDao
    abstract fun readCacheDao(): ReadCacheDao

    companion object {
        const val NAME = "petropro.db"

        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, NAME)
                .addMigrations(*Migrations.ALL)
                // عمداً fallbackToDestructiveMigration() استفاده نمی‌شود: ثبت‌های ارسال‌نشده‌ی Outbox
                // نباید به‌خاطر یک تغییر اسکیما پاک شوند. اگر Migration فراموش شود، اپ خطا می‌دهد (نه حذف داده).
                .build()
    }
}

/**
 * تاریخچه: نسخه‌ی ۱ = فاز ۲، نسخه‌ی ۲ = فاز ۳ (جدول notifications)، نسخه‌ی ۳ = مرحله‌ی ۲ (کش خواندنی read_cache)،
 * نسخه‌ی ۴ = مرحله‌ی ۳ (ستون isLibrary در media برای رسانه‌های کتابخانه‌ی آفلاین)،
 * نسخه‌ی ۵ = مودال ثبت ست (ستون‌های rpe و setTimeSeconds و calories و painLevel و note در set_logs).
 * هنگام بالا بردن version: یک Migration(n, n+1) اینجا بنویسید، در ALL بگذارید، فایل app/schemas/<n+1>.json را
 * در گیت نگه دارید و تست آن را در androidTest (MigrationTest) اضافه کنید.
 */
object Migrations {
    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `notifications` (`id` INTEGER NOT NULL, `kind` TEXT NOT NULL, " +
                    "`title` TEXT NOT NULL, `body` TEXT, `route` TEXT, `createdAt` TEXT NOT NULL, " +
                    "`isRead` INTEGER NOT NULL, PRIMARY KEY(`id`))"
            )
        }
    }

    val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("CREATE TABLE IF NOT EXISTS `read_cache` (`key` TEXT NOT NULL, `json` TEXT NOT NULL, `fetchedAt` INTEGER NOT NULL, PRIMARY KEY(`key`))")
        }
    }

    val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `media` ADD COLUMN `isLibrary` INTEGER NOT NULL DEFAULT 0")
        }
    }

    val MIGRATION_4_5 = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // ستون‌های مودال «ثبت ست» وب: همه nullable تا ثبت‌های قدیمی دست‌نخورده بمانند.
            db.execSQL("ALTER TABLE `set_logs` ADD COLUMN `rpe` INTEGER")
            db.execSQL("ALTER TABLE `set_logs` ADD COLUMN `setTimeSeconds` INTEGER")
            db.execSQL("ALTER TABLE `set_logs` ADD COLUMN `calories` REAL")
            db.execSQL("ALTER TABLE `set_logs` ADD COLUMN `painLevel` INTEGER")
            db.execSQL("ALTER TABLE `set_logs` ADD COLUMN `note` TEXT")
        }
    }

    val ALL: Array<Migration> = arrayOf(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
}
