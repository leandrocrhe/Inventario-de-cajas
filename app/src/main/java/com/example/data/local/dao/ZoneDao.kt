package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.ZoneEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ZoneDao {
    @Query("SELECT * FROM zones WHERE LOWER(name) != 'null' AND TRIM(name) != '' ORDER BY sort_order ASC, created_at ASC, name COLLATE NOCASE ASC")
    fun getAllZones(): Flow<List<ZoneEntity>>

    @Query("SELECT * FROM zones WHERE LOWER(name) != 'null' AND TRIM(name) != '' ORDER BY sort_order ASC, created_at ASC, name COLLATE NOCASE ASC")
    suspend fun getAllZonesSync(): List<ZoneEntity>

    @Query("SELECT name FROM zones WHERE LOWER(name) != 'null' AND TRIM(name) != '' ORDER BY sort_order ASC, created_at ASC, name COLLATE NOCASE ASC")
    fun getAllZoneNames(): Flow<List<String>>

    @Query("SELECT * FROM zones WHERE LOWER(TRIM(name)) = LOWER(TRIM(:name)) LIMIT 1")
    suspend fun getZoneByNameIgnoreCase(name: String): ZoneEntity?

    @Query("SELECT MAX(sort_order) FROM zones")
    suspend fun getMaxSortOrder(): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertZone(zone: ZoneEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertZones(zones: List<ZoneEntity>)

    @Query("DELETE FROM zones WHERE name = :name")
    suspend fun deleteZone(name: String)

    @Query("DELETE FROM zones WHERE LOWER(TRIM(name)) = LOWER(TRIM(:name))")
    suspend fun deleteZoneIgnoreCase(name: String)

    @Query("UPDATE zones SET name = :newName WHERE name = :oldName")
    suspend fun renameZone(oldName: String, newName: String)

    @Query("UPDATE zones SET name = :newName, description = :description, icon_key = :iconKey, color_hex = :colorHex WHERE name = :oldName")
    suspend fun updateZoneIdentity(
        oldName: String,
        newName: String,
        description: String,
        iconKey: String,
        colorHex: String
    )

    @Query("UPDATE zones SET sort_order = :sortOrder WHERE name = :name")
    suspend fun updateSortOrder(name: String, sortOrder: Int)

    @Query("DELETE FROM zones")
    suspend fun deleteAllZones()
}
