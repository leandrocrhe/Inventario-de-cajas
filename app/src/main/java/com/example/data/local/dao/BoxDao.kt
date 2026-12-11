package com.example.data.local.dao

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.local.entity.BoxEntity
import com.example.data.local.relation.BoxHierarchy
import com.example.data.local.relation.BoxWithChildren
import com.example.data.local.relation.BoxWithItems
import kotlinx.coroutines.flow.Flow

data class BoxWithCounts(
    @Embedded val box: BoxEntity,
    val childBoxesCount: Int,
    val itemsCount: Int
)

data class BoxItemPhoto(
    @ColumnInfo(name = "box_id") val boxId: String,
    @ColumnInfo(name = "primary_photo_uri") val photoUri: String
)

data class BoxWithDetails(
    val box: BoxEntity,
    val childBoxesCount: Int,
    val itemsCount: Int,
    val itemPhotoUris: List<String> = emptyList()
) {
    val photoUri: String?
        get() = box.primaryPhotoUri

    fun toBoxWithCounts(): BoxWithCounts = BoxWithCounts(
        box = box,
        childBoxesCount = childBoxesCount,
        itemsCount = itemsCount
    )
}

@Dao
interface BoxDao {

    @Query("""
        SELECT box_id, primary_photo_uri
        FROM items
        WHERE box_id IS NOT NULL
          AND primary_photo_uri IS NOT NULL
          AND TRIM(primary_photo_uri) != ''
          AND LOWER(TRIM(primary_photo_uri)) != 'null'
        ORDER BY created_at DESC, name COLLATE NOCASE ASC
    """)
    fun getAllValidItemPhotos(): Flow<List<BoxItemPhoto>>

    @Query("""
        SELECT b.*, 
            (SELECT COUNT(*) FROM boxes sub WHERE sub.parent_box_id = b.id) AS childBoxesCount,
            (SELECT COUNT(*) FROM items it WHERE it.box_id = b.id) AS itemsCount
        FROM boxes b 
        WHERE b.parent_box_id IS NULL 
        ORDER BY b.sort_order ASC, b.name COLLATE NOCASE ASC
    """)
    fun getRootBoxesWithCounts(): Flow<List<BoxWithCounts>>

    @Query("""
        SELECT b.*, 
            (SELECT COUNT(*) FROM boxes sub WHERE sub.parent_box_id = b.id) AS childBoxesCount,
            (SELECT COUNT(*) FROM items it WHERE it.box_id = b.id) AS itemsCount
        FROM boxes b 
        WHERE b.parent_box_id IS NULL 
        ORDER BY b.name COLLATE NOCASE ASC
    """)
    fun getRootBoxesWithCountsByNameAsc(): Flow<List<BoxWithCounts>>

    @Query("""
        SELECT b.*, 
            (SELECT COUNT(*) FROM boxes sub WHERE sub.parent_box_id = b.id) AS childBoxesCount,
            (SELECT COUNT(*) FROM items it WHERE it.box_id = b.id) AS itemsCount
        FROM boxes b 
        WHERE b.parent_box_id IS NULL 
        ORDER BY b.created_at ASC, b.name COLLATE NOCASE ASC
    """)
    fun getRootBoxesWithCountsByCreatedAsc(): Flow<List<BoxWithCounts>>

    @Query("""
        SELECT b.*, 
            (SELECT COUNT(*) FROM boxes sub WHERE sub.parent_box_id = b.id) AS childBoxesCount,
            (SELECT COUNT(*) FROM items it WHERE it.box_id = b.id) AS itemsCount
        FROM boxes b 
        WHERE b.parent_box_id IS NULL 
        ORDER BY b.created_at DESC, b.name COLLATE NOCASE ASC
    """)
    fun getRootBoxesWithCountsByRecentDesc(): Flow<List<BoxWithCounts>>

    @Query("""
        SELECT b.*, 
            (SELECT COUNT(*) FROM boxes sub WHERE sub.parent_box_id = b.id) AS childBoxesCount,
            (SELECT COUNT(*) FROM items it WHERE it.box_id = b.id) AS itemsCount
        FROM boxes b 
        WHERE b.parent_box_id = :parentId 
        ORDER BY b.sort_order ASC, b.name COLLATE NOCASE ASC
    """)
    fun getChildBoxesWithCounts(parentId: String): Flow<List<BoxWithCounts>>

    @Query("""
        SELECT b.*, 
            (SELECT COUNT(*) FROM boxes sub WHERE sub.parent_box_id = b.id) AS childBoxesCount,
            (SELECT COUNT(*) FROM items it WHERE it.box_id = b.id) AS itemsCount
        FROM boxes b 
        WHERE b.parent_box_id = :parentId 
        ORDER BY b.name COLLATE NOCASE ASC
    """)
    fun getChildBoxesWithCountsByNameAsc(parentId: String): Flow<List<BoxWithCounts>>

    @Query("""
        SELECT b.*, 
            (SELECT COUNT(*) FROM boxes sub WHERE sub.parent_box_id = b.id) AS childBoxesCount,
            (SELECT COUNT(*) FROM items it WHERE it.box_id = b.id) AS itemsCount
        FROM boxes b 
        WHERE b.parent_box_id = :parentId 
        ORDER BY b.created_at ASC, b.name COLLATE NOCASE ASC
    """)
    fun getChildBoxesWithCountsByCreatedAsc(parentId: String): Flow<List<BoxWithCounts>>

    @Query("""
        SELECT b.*, 
            (SELECT COUNT(*) FROM boxes sub WHERE sub.parent_box_id = b.id) AS childBoxesCount,
            (SELECT COUNT(*) FROM items it WHERE it.box_id = b.id) AS itemsCount
        FROM boxes b 
        WHERE b.parent_box_id = :parentId 
        ORDER BY b.created_at DESC, b.name COLLATE NOCASE ASC
    """)
    fun getChildBoxesWithCountsByRecentDesc(parentId: String): Flow<List<BoxWithCounts>>

    @Query("SELECT * FROM boxes WHERE id = :id LIMIT 1")
    suspend fun getBoxById(id: String): BoxEntity?

    @Query("SELECT * FROM boxes WHERE id = :id LIMIT 1")
    fun getBoxFlowById(id: String): Flow<BoxEntity?>

    @Query("SELECT * FROM boxes ORDER BY name COLLATE NOCASE ASC")
    fun getAllBoxes(): Flow<List<BoxEntity>>

    @Query("SELECT * FROM boxes ORDER BY created_at ASC, name COLLATE NOCASE ASC")
    fun getAllBoxesByCreatedAsc(): Flow<List<BoxEntity>>

    @Query("SELECT * FROM boxes ORDER BY created_at DESC, name COLLATE NOCASE ASC")
    fun getAllBoxesByRecentDesc(): Flow<List<BoxEntity>>

    @Query("SELECT * FROM boxes")
    suspend fun getAllBoxesSync(): List<BoxEntity>

    // --- Hierarchical Relations Queries ---

    @Transaction
    @Query("SELECT * FROM boxes WHERE id = :boxId LIMIT 1")
    fun getBoxHierarchy(boxId: String): Flow<BoxHierarchy?>

    @Transaction
    @Query("SELECT * FROM boxes WHERE id = :boxId LIMIT 1")
    fun getBoxWithItems(boxId: String): Flow<BoxWithItems?>

    @Transaction
    @Query("SELECT * FROM boxes WHERE id = :boxId LIMIT 1")
    fun getBoxWithChildren(boxId: String): Flow<BoxWithChildren?>

    @Transaction
    @Query("SELECT * FROM boxes WHERE parent_box_id IS NULL ORDER BY sort_order ASC, name ASC")
    fun getRootBoxesHierarchy(): Flow<List<BoxHierarchy>>

    // --- Mutators ---

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBox(box: BoxEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBoxes(boxes: List<BoxEntity>)

    @Update
    suspend fun updateBox(box: BoxEntity)

    @Delete
    suspend fun deleteBox(box: BoxEntity)

    @Query("DELETE FROM boxes WHERE id = :boxId")
    suspend fun deleteBoxById(boxId: String)

    @Query("DELETE FROM boxes")
    suspend fun deleteAllBoxes()

    @Query("SELECT COUNT(*) FROM boxes")
    fun getTotalBoxesCount(): Flow<Int>

    @Query("""
        SELECT DISTINCT zone_name FROM (
            SELECT name AS zone_name FROM zones WHERE TRIM(name) != '' AND LOWER(name) != 'null'
            UNION
            SELECT zone AS zone_name FROM boxes WHERE zone IS NOT NULL AND TRIM(zone) != '' AND LOWER(zone) != 'null'
            UNION
            SELECT zone AS zone_name FROM items WHERE zone IS NOT NULL AND TRIM(zone) != '' AND LOWER(zone) != 'null'
        ) ORDER BY zone_name ASC
    """)
    fun getAllZones(): Flow<List<String>>

    @Query("UPDATE boxes SET zone = :newName WHERE zone = :oldName")
    suspend fun renameZoneInBoxes(oldName: String, newName: String)

    @Query("UPDATE boxes SET zone = :newName WHERE LOWER(TRIM(zone)) = LOWER(TRIM(:oldName))")
    suspend fun renameZoneInBoxesIgnoreCase(oldName: String, newName: String)

    @Query("UPDATE boxes SET zone = NULL WHERE zone = :name")
    suspend fun clearZoneInBoxes(name: String)

    @Query("UPDATE boxes SET zone = NULL WHERE LOWER(TRIM(zone)) = LOWER(TRIM(:name))")
    suspend fun clearZoneInBoxesIgnoreCase(name: String)

    @Query("UPDATE boxes SET zone = :zone WHERE id IN (:boxIds)")
    suspend fun updateBoxesZone(boxIds: List<String>, zone: String?)

    @Query("SELECT * FROM boxes WHERE name LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%' OR zone LIKE '%' || :query || '%'")
    fun searchBoxes(query: String): Flow<List<BoxEntity>>
}
