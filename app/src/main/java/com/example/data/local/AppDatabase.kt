package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.converter.Converters
import com.example.data.local.dao.BoxDao
import com.example.data.local.dao.CategoryDao
import com.example.data.local.dao.ItemDao
import com.example.data.local.dao.SearchHistoryDao
import com.example.data.local.dao.ZoneDao
import com.example.data.local.entity.BoxEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.ItemEntity
import com.example.data.local.entity.SearchHistoryEntity
import com.example.data.local.entity.ZoneEntity

@Database(
    entities = [
        BoxEntity::class,
        ItemEntity::class,
        CategoryEntity::class,
        SearchHistoryEntity::class,
        ZoneEntity::class
    ],
    version = 8,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun boxDao(): BoxDao
    abstract fun itemDao(): ItemDao
    abstract fun categoryDao(): CategoryDao
    abstract fun searchHistoryDao(): SearchHistoryDao
    abstract fun zoneDao(): ZoneDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE boxes ADD COLUMN icon_name TEXT NOT NULL DEFAULT 'inventory_2'")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE boxes ADD COLUMN is_fragile INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE zones ADD COLUMN description TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE zones ADD COLUMN icon_key TEXT NOT NULL DEFAULT 'shelves'")
                db.execSQL("ALTER TABLE zones ADD COLUMN sort_order INTEGER NOT NULL DEFAULT 0")

                val existingZones = mutableListOf<String>()
                val knownLower = mutableSetOf<String>()
                db.query(
                    "SELECT name FROM zones WHERE TRIM(name) != '' AND LOWER(TRIM(name)) != 'null' ORDER BY created_at ASC, name COLLATE NOCASE ASC"
                ).use { cursor ->
                    while (cursor.moveToNext()) {
                        val name = cursor.getString(0)
                        existingZones.add(name)
                        knownLower.add(name.trim().lowercase())
                    }
                }

                existingZones.forEachIndexed { index, name ->
                    db.execSQL(
                        "UPDATE zones SET sort_order = ? WHERE name = ?",
                        arrayOf<Any>(index, name)
                    )
                }

                var nextSortOrder = existingZones.size
                val missingZones = mutableListOf<String>()
                db.query(
                    "SELECT DISTINCT TRIM(zone) FROM boxes WHERE zone IS NOT NULL AND TRIM(zone) != '' AND LOWER(TRIM(zone)) != 'null' ORDER BY TRIM(zone) COLLATE NOCASE ASC"
                ).use { cursor ->
                    while (cursor.moveToNext()) {
                        val zName = cursor.getString(0).trim()
                        if (zName.isNotEmpty() && knownLower.add(zName.lowercase())) {
                            missingZones.add(zName)
                        }
                    }
                }

                val now = System.currentTimeMillis()
                missingZones.forEach { zName ->
                    db.execSQL(
                        "INSERT OR IGNORE INTO zones (name, description, icon_key, color_hex, sort_order, created_at) VALUES (?, ?, ?, ?, ?, ?)",
                        arrayOf<Any>(zName, "", "shelves", "#F59E0B", nextSortOrder++, now)
                    )
                }
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "cajas_inventory.db"
                )
                .addMigrations(MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8)
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
