package com.TallerJC.motogest.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.TallerJC.motogest.data.local.converter.Converters
import com.TallerJC.motogest.data.local.dao.MediaDao
import com.TallerJC.motogest.data.local.dao.NotificationDao
import com.TallerJC.motogest.data.local.dao.UserDao
import com.TallerJC.motogest.data.local.dao.WorkOrderDao
import com.TallerJC.motogest.data.local.entity.*

@Database(
    entities = [
        ClientEntity::class,
        MotorcycleEntity::class,
        SparePartEntity::class,
        UserEntity::class,
        WorkItemEntity::class,
        WorkOrderEntity::class,
        NotificationEntity::class,
        MediaEntity::class,
        PendingDeletionEntity::class
    ],
    version = 5,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun workOrderDao(): WorkOrderDao
    abstract fun notificationDao(): NotificationDao
    abstract fun mediaDao(): MediaDao
    abstract fun userDao(): UserDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_2_5 = object : Migration(2, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                migrarHaciaV5(db)
            }
        }

        val MIGRATION_3_5 = object : Migration(3, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                migrarHaciaV5(db)
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                migrarHaciaV5(db)
            }
        }

        // Inspecciona columnas existentes porque distintas ramas compartieron version 3 antes de unificar develop
        private fun migrarHaciaV5(db: SupportSQLiteDatabase) {
            if (!tieneColumna(db, "users", "password")) {
                db.execSQL("ALTER TABLE `users` ADD COLUMN `password` TEXT NOT NULL DEFAULT ''")
            }
            if (!tieneColumna(db, "users", "updatedAt")) {
                db.execSQL("ALTER TABLE `users` ADD COLUMN `updatedAt` INTEGER NOT NULL DEFAULT 0")
            }
            if (!tieneColumna(db, "users", "isSynced")) {
                db.execSQL("ALTER TABLE `users` ADD COLUMN `isSynced` INTEGER NOT NULL DEFAULT 1")
            }

            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `pending_deletions` (`entityId` TEXT NOT NULL, `entityType` TEXT NOT NULL, `deletedAt` INTEGER NOT NULL, PRIMARY KEY(`entityId`))"
            )

            if (!tieneColumna(db, "media_records", "localUri")) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `media_records_v4` (" +
                        "`id` TEXT NOT NULL, `orderId` TEXT, `motorcycleId` TEXT, " +
                        "`localUri` TEXT NOT NULL, `localPath` TEXT NOT NULL, `fileName` TEXT NOT NULL, " +
                        "`mimeType` TEXT NOT NULL, `fileSizeBytes` INTEGER NOT NULL, " +
                        "`mediaType` TEXT NOT NULL, `tag` TEXT NOT NULL, `notes` TEXT, " +
                        "`syncStatus` TEXT NOT NULL, `remoteUrl` TEXT, " +
                        "`createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`), " +
                        "FOREIGN KEY(`orderId`) REFERENCES `work_orders`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE, " +
                        "FOREIGN KEY(`motorcycleId`) REFERENCES `motorcycles`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                if (tieneColumna(db, "media_records", "uri")) {
                    db.execSQL(
                        "INSERT INTO `media_records_v4` (`id`, `orderId`, `motorcycleId`, `localUri`, `localPath`, `fileName`, `mimeType`, `fileSizeBytes`, `mediaType`, `tag`, `notes`, `syncStatus`, `remoteUrl`, `createdAt`, `updatedAt`) " +
                            "SELECT `id`, `orderId`, NULL, `uri`, `uri`, `uri`, 'image/jpeg', 0, `mediaType`, `tag`, `notes`, CASE WHEN `isSynced` = 1 THEN 'SYNCED' ELSE 'PENDING' END, NULL, `createdAt`, `createdAt` FROM `media_records`"
                    )
                }
                db.execSQL("DROP TABLE IF EXISTS `media_records`")
                db.execSQL("ALTER TABLE `media_records_v4` RENAME TO `media_records`")
            }

            db.execSQL("CREATE INDEX IF NOT EXISTS `index_media_records_orderId` ON `media_records` (`orderId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_media_records_motorcycleId` ON `media_records` (`motorcycleId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_media_records_syncStatus` ON `media_records` (`syncStatus`)")
        }

        private fun tieneColumna(db: SupportSQLiteDatabase, tabla: String, columna: String): Boolean {
            db.query("PRAGMA table_info(`$tabla`)").use { cursor ->
                val nameIndex = cursor.getColumnIndex("name")
                while (cursor.moveToNext()) {
                    if (nameIndex >= 0 && cursor.getString(nameIndex) == columna) {
                        return true
                    }
                }
            }
            return false
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "motogest_database"
                )
                    .addMigrations(MIGRATION_2_5, MIGRATION_3_5, MIGRATION_4_5)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
