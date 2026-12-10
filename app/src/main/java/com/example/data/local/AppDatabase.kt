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
    version = 9,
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

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS items_new (
                        id TEXT NOT NULL PRIMARY KEY,
                        name TEXT NOT NULL,
                        description TEXT,
                        box_id TEXT,
                        zone TEXT,
                        category_id TEXT,
                        primary_photo_uri TEXT,
                        quantity INTEGER NOT NULL,
                        tags TEXT NOT NULL,
                        is_loaned INTEGER NOT NULL,
                        loaned_to TEXT,
                        loaned_at INTEGER,
                        notes TEXT,
                        created_at INTEGER NOT NULL,
                        FOREIGN KEY(box_id) REFERENCES boxes(id) ON DELETE SET NULL,
                        FOREIGN KEY(category_id) REFERENCES categories(id) ON DELETE SET NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO items_new (
                        id, name, description, box_id, zone, category_id,
                        primary_photo_uri, quantity, tags, is_loaned,
                        loaned_to, loaned_at, notes, created_at
                    )
                    SELECT
                        i.id, i.name, i.description, i.box_id,
                        (SELECT b.zone FROM boxes b WHERE b.id = i.box_id),
                        i.category_id, i.primary_photo_uri, i.quantity, i.tags,
                        i.is_loaned, i.loaned_to, i.loaned_at, i.notes, i.created_at
                    FROM items i
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE items")
                db.execSQL("ALTER TABLE items_new RENAME TO items")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_items_box_id ON items(box_id)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_items_zone ON items(zone)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_items_category_id ON items(category_id)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_items_name ON items(name)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_items_is_loaned ON items(is_loaned)")
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "cajas_inventory.db"
                )
                .addMigrations(MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9)
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
