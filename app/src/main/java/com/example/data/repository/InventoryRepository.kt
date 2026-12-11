package com.example.data.repository

import android.content.Context
import com.example.data.backup.BackupManager
import com.example.data.backup.ImportResult
import java.io.InputStream
import java.io.OutputStream
import com.example.data.local.AppDatabase
import com.example.data.local.dao.BoxWithCounts
import com.example.data.local.dao.BoxWithDetails
import com.example.data.local.entity.BoxEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.ItemEntity
import com.example.data.local.entity.SearchHistoryEntity
import com.example.data.local.entity.ZoneEntity
import com.example.data.local.relation.BoxHierarchy
import com.example.data.local.relation.BoxWithChildren
import com.example.data.local.relation.BoxWithItems
import com.example.data.local.relation.ItemWithBox
import com.example.domain.model.InventorySortOption
import com.example.domain.usecase.MoveBoxResult
import com.example.domain.usecase.MoveBoxUseCase
import com.example.domain.util.TagUtils
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import com.example.data.storage.PhotoStorageHelper
import java.util.UUID

data class CategoryStat(
    val category: CategoryEntity,
    val itemsCount: Int,
    val unitsCount: Int,
    val percentage: Float
)

class InventoryRepository(private val database: AppDatabase) {

    companion object {
        const val DEFAULT_CATEGORY_ID = "cat_default_sin_categoria"
        const val DEFAULT_CATEGORY_NAME = "Sin categoría"
        const val DEFAULT_CATEGORY_COLOR = "#64748B"
        const val DEFAULT_CATEGORY_ICON = "category"
    }

    private val boxDao = database.boxDao()
    private val itemDao = database.itemDao()
    private val categoryDao = database.categoryDao()
    private val zoneDao = database.zoneDao()
    private val searchHistoryDao = database.searchHistoryDao()
    private val moveBoxUseCase = MoveBoxUseCase(
        boxDao = boxDao,
        itemDao = itemDao,
        transactionRunner = { block -> database.withTransaction { block() } },
        zoneResolver = { rawZone -> resolveOrCreateZoneName(rawZone) }
    )
    private val backupManager = BackupManager(database)
    private val pdfExportHelper = com.example.data.backup.PdfExportHelper(database)

    // Flow queries
    fun getRootBoxesWithCounts(
        sortOption: InventorySortOption = InventorySortOption.NAME_ASC
    ): Flow<List<BoxWithCounts>> = when (sortOption) {
        InventorySortOption.CREATED_DATE -> boxDao.getRootBoxesWithCountsByCreatedAsc()
        InventorySortOption.NAME_ASC -> boxDao.getRootBoxesWithCountsByNameAsc()
        InventorySortOption.MOST_RECENT -> boxDao.getRootBoxesWithCountsByRecentDesc()
    }

    fun getChildBoxesWithCounts(
        parentId: String,
        sortOption: InventorySortOption = InventorySortOption.NAME_ASC
    ): Flow<List<BoxWithCounts>> = when (sortOption) {
        InventorySortOption.CREATED_DATE -> boxDao.getChildBoxesWithCountsByCreatedAsc(parentId)
        InventorySortOption.NAME_ASC -> boxDao.getChildBoxesWithCountsByNameAsc(parentId)
        InventorySortOption.MOST_RECENT -> boxDao.getChildBoxesWithCountsByRecentDesc(parentId)
    }

    fun getAllValidItemPhotosByBox(): Flow<Map<String, List<String>>> =
        boxDao.getAllValidItemPhotos().map { rows ->
            rows.mapNotNull { row ->
                val cleanUri = row.photoUri.trim()
                if (cleanUri.isEmpty() || cleanUri.equals("null", ignoreCase = true)) {
                    null
                } else {
                    row.boxId to cleanUri
                }
            }.groupBy({ it.first }, { it.second })
        }

    fun getRootBoxesWithDetails(
        sortOption: InventorySortOption = InventorySortOption.NAME_ASC
    ): Flow<List<BoxWithDetails>> = combine(
        getRootBoxesWithCounts(sortOption),
        getAllValidItemPhotosByBox()
    ) { boxes, photosByBox ->
        boxes.map { bwc ->
            BoxWithDetails(
                box = bwc.box,
                childBoxesCount = bwc.childBoxesCount,
                itemsCount = bwc.itemsCount,
                itemPhotoUris = photosByBox[bwc.box.id].orEmpty()
            )
        }
    }

    fun getChildBoxesWithDetails(
        parentId: String,
        sortOption: InventorySortOption = InventorySortOption.NAME_ASC
    ): Flow<List<BoxWithDetails>> = combine(
        getChildBoxesWithCounts(parentId, sortOption),
        getAllValidItemPhotosByBox()
    ) { boxes, photosByBox ->
        boxes.map { bwc ->
            BoxWithDetails(
                box = bwc.box,
                childBoxesCount = bwc.childBoxesCount,
                itemsCount = bwc.itemsCount,
                itemPhotoUris = photosByBox[bwc.box.id].orEmpty()
            )
        }
    }

    fun getBoxHierarchy(boxId: String): Flow<BoxHierarchy?> = boxDao.getBoxHierarchy(boxId)

    fun getBoxWithItems(boxId: String): Flow<BoxWithItems?> = boxDao.getBoxWithItems(boxId)

    fun getBoxWithChildren(boxId: String): Flow<BoxWithChildren?> = boxDao.getBoxWithChildren(boxId)

    fun getRootBoxesHierarchy(): Flow<List<BoxHierarchy>> = boxDao.getRootBoxesHierarchy()

    fun getItemWithBox(itemId: String): Flow<ItemWithBox?> = itemDao.getItemWithBox(itemId)

    fun getAllItemsWithBox(): Flow<List<ItemWithBox>> = itemDao.getAllItemsWithBox()

    fun getBoxFlowById(id: String): Flow<BoxEntity?> = boxDao.getBoxFlowById(id)

    suspend fun getBoxById(id: String): BoxEntity? = boxDao.getBoxById(id)

    fun getAllBoxes(
        sortOption: InventorySortOption = InventorySortOption.NAME_ASC
    ): Flow<List<BoxEntity>> = when (sortOption) {
        InventorySortOption.CREATED_DATE -> boxDao.getAllBoxesByCreatedAsc()
        InventorySortOption.NAME_ASC -> boxDao.getAllBoxes()
        InventorySortOption.MOST_RECENT -> boxDao.getAllBoxesByRecentDesc()
    }

    suspend fun getAllBoxesSync(): List<BoxEntity> = boxDao.getAllBoxesSync()

    fun getItemsInBox(
        boxId: String,
        sortOption: InventorySortOption = InventorySortOption.NAME_ASC
    ): Flow<List<ItemEntity>> = when (sortOption) {
        InventorySortOption.CREATED_DATE -> itemDao.getItemsInBoxByCreatedAsc(boxId)
        InventorySortOption.NAME_ASC -> itemDao.getItemsInBox(boxId)
        InventorySortOption.MOST_RECENT -> itemDao.getItemsInBoxByRecentDesc(boxId)
    }

    fun getAllItemsWithPhotos(): Flow<List<ItemEntity>> = itemDao.getAllItemsWithPhotos()

    fun getItemPhotosInBox(boxId: String): Flow<List<String>> = itemDao.getItemPhotosInBox(boxId)

    fun getAllCategories(): Flow<List<CategoryEntity>> = categoryDao.getAllCategories()

    suspend fun ensureDefaultCategoryExists(): CategoryEntity = withContext(Dispatchers.IO) {
        val existingById = categoryDao.getCategoryById(DEFAULT_CATEGORY_ID)
        if (existingById != null) return@withContext existingById

        val existingByName = categoryDao.getAllCategoriesSync()
            .find { it.name.equals(DEFAULT_CATEGORY_NAME, ignoreCase = true) }
        if (existingByName != null) return@withContext existingByName

        val defaultCat = CategoryEntity(
            id = DEFAULT_CATEGORY_ID,
            name = DEFAULT_CATEGORY_NAME,
            iconName = DEFAULT_CATEGORY_ICON,
            colorHex = DEFAULT_CATEGORY_COLOR
        )
        categoryDao.insertCategory(defaultCat)
        defaultCat
    }

    suspend fun createCategory(
        name: String,
        colorHex: String = "#F59E0B",
        iconName: String = "category"
    ): Result<CategoryEntity> = withContext(Dispatchers.IO) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("El nombre de la categoría no puede estar vacío"))
        }
        val existing = categoryDao.getAllCategoriesSync()
        if (existing.any { it.name.equals(cleanName, ignoreCase = true) }) {
            return@withContext Result.failure(IllegalArgumentException("Ya existe una categoría con el nombre «$cleanName»"))
        }

        val newCat = CategoryEntity(
            id = UUID.randomUUID().toString(),
            name = cleanName,
            iconName = iconName.ifBlank { "category" },
            colorHex = colorHex.ifBlank { "#F59E0B" }
        )
        categoryDao.insertCategory(newCat)
        Result.success(newCat)
    }

    suspend fun updateCategory(
        id: String,
        name: String,
        colorHex: String,
        iconName: String
    ): Result<CategoryEntity> = withContext(Dispatchers.IO) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("El nombre de la categoría no puede estar vacío"))
        }
        val current = categoryDao.getCategoryById(id)
            ?: return@withContext Result.failure(IllegalArgumentException("No se encontró la categoría seleccionada"))

        val existing = categoryDao.getAllCategoriesSync()
        if (existing.any { it.id != id && it.name.equals(cleanName, ignoreCase = true) }) {
            return@withContext Result.failure(IllegalArgumentException("Ya existe otra categoría con el nombre «$cleanName»"))
        }

        val updated = current.copy(
            name = cleanName,
            colorHex = colorHex.ifBlank { current.colorHex },
            iconName = iconName.ifBlank { current.iconName }
        )
        categoryDao.updateCategory(updated)
        Result.success(updated)
    }

    suspend fun deleteCategory(categoryId: String): Result<Int> = withContext(Dispatchers.IO) {
        if (categoryId == DEFAULT_CATEGORY_ID) {
            return@withContext Result.failure(IllegalArgumentException("No se puede eliminar la categoría de resguardo «Sin categoría»"))
        }
        val current = categoryDao.getCategoryById(categoryId)
            ?: return@withContext Result.failure(IllegalArgumentException("Categoría no encontrada"))

        if (current.name.equals(DEFAULT_CATEGORY_NAME, ignoreCase = true)) {
            return@withContext Result.failure(IllegalArgumentException("No se puede eliminar la categoría de resguardo «Sin categoría»"))
        }

        database.withTransaction {
            val defaultCat = ensureDefaultCategoryExists()
            val affectedCount = itemDao.getItemsCountByCategoryId(categoryId)
            itemDao.reassignCategory(categoryId, defaultCat.id)
            categoryDao.deleteCategoryById(categoryId)
            Result.success(affectedCount)
        }
    }

    suspend fun getCategoryItemCount(categoryId: String): Int = withContext(Dispatchers.IO) {
        itemDao.getItemsCountByCategoryId(categoryId)
    }

    fun getLoanedItems(): Flow<List<ItemEntity>> = itemDao.getLoanedItems()

    fun getTotalBoxesCount(): Flow<Int> = boxDao.getTotalBoxesCount()

    fun getTotalItemsCount(): Flow<Int> = itemDao.getTotalItemsCount()

    fun getTotalItemUnitsCount(): Flow<Int?> = itemDao.getTotalItemUnitsCount()

    fun getTotalLoanedCount(): Flow<Int> = itemDao.getTotalLoanedCount()

    fun searchItems(
        query: String,
        categoryId: String? = null,
        sortOption: InventorySortOption = InventorySortOption.NAME_ASC
    ): Flow<List<ItemEntity>> = when (sortOption) {
        InventorySortOption.CREATED_DATE -> itemDao.searchItemsByCreatedAsc(query, categoryId)
        InventorySortOption.NAME_ASC -> itemDao.searchItems(query, categoryId)
        InventorySortOption.MOST_RECENT -> itemDao.searchItemsByRecentDesc(query, categoryId)
    }

    fun searchBoxes(query: String): Flow<List<BoxEntity>> = boxDao.searchBoxes(query)

    // Search History
    fun getRecentSearches(limit: Int = 15): Flow<List<SearchHistoryEntity>> =
        searchHistoryDao.getRecentSearches(limit)

    suspend fun recordSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.isNotBlank()) {
            withContext(Dispatchers.IO) {
                searchHistoryDao.insertSearch(
                    SearchHistoryEntity(query = trimmed, timestamp = System.currentTimeMillis())
                )
            }
        }
    }

    suspend fun deleteSearch(query: String) {
        withContext(Dispatchers.IO) {
            searchHistoryDao.deleteSearch(query)
        }
    }

    suspend fun clearSearchHistory() {
        withContext(Dispatchers.IO) {
            searchHistoryDao.clearAllHistory()
        }
    }

    // Breadcrumb calculation
    suspend fun getBreadcrumbs(boxId: String): List<BoxEntity> = withContext(Dispatchers.IO) {
        val allBoxes = boxDao.getAllBoxesSync().associateBy { it.id }
        val breadcrumbs = mutableListOf<BoxEntity>()
        var current: BoxEntity? = allBoxes[boxId]

        while (current != null) {
            breadcrumbs.add(0, current)
            current = current.parentBoxId?.let { allBoxes[it] }
        }
        breadcrumbs
    }

    // Category Distribution Stats
    suspend fun getCategoryStats(): List<CategoryStat> = withContext(Dispatchers.IO) {
        val items = itemDao.getAllItemsSync()
        val categories = categoryDao.getAllCategoriesSync()
        val totalUnits = items.sumOf { it.quantity }.coerceAtLeast(1)

        val itemsByCat = items.groupBy { it.categoryId }

        val stats = mutableListOf<CategoryStat>()
        for (cat in categories) {
            val catItems = itemsByCat[cat.id] ?: emptyList()
            val units = catItems.sumOf { it.quantity }
            val count = catItems.size
            if (count > 0) {
                stats.add(
                    CategoryStat(
                        category = cat,
                        itemsCount = count,
                        unitsCount = units,
                        percentage = (units.toFloat() / totalUnits) * 100f
                    )
                )
            }
        }
        stats.sortedByDescending { it.unitsCount }
    }

    fun getAllZones(): Flow<List<String>> = zoneDao.getAllZoneNames()
    fun getAllZoneEntities(): Flow<List<ZoneEntity>> = zoneDao.getAllZones()

    suspend fun createZone(
        name: String,
        description: String = "",
        iconKey: String = "shelves",
        colorHex: String = "#F59E0B"
    ): Result<ZoneEntity> = withContext(Dispatchers.IO) {
        val cleanName = name.trim()
        if (cleanName.isBlank() || cleanName.equals("null", ignoreCase = true) || cleanName.equals("sin zona asignada", ignoreCase = true)) {
            return@withContext Result.failure(IllegalArgumentException("El nombre de la zona no puede estar vacío"))
        }
        database.withTransaction {
            val existing = zoneDao.getZoneByNameIgnoreCase(cleanName)
            if (existing != null) {
                return@withTransaction Result.failure(IllegalArgumentException("Ya existe una zona llamada «${existing.name}»"))
            }
            val nextSortOrder = (zoneDao.getMaxSortOrder() ?: -1) + 1
            val created = ZoneEntity(
                name = cleanName,
                description = description.trim(),
                iconKey = iconKey.trim().ifBlank { "shelves" },
                colorHex = colorHex.trim().ifBlank { "#F59E0B" },
                sortOrder = nextSortOrder
            )
            zoneDao.insertZone(created)
            Result.success(created)
        }
    }

    suspend fun updateZone(
        originalName: String,
        newName: String,
        description: String,
        iconKey: String,
        colorHex: String
    ): Result<ZoneEntity> = withContext(Dispatchers.IO) {
        val cleanOriginal = originalName.trim()
        val cleanNew = newName.trim()
        if (cleanOriginal.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Zona original no válida"))
        }
        if (cleanNew.isBlank() || cleanNew.equals("null", ignoreCase = true) || cleanNew.equals("sin zona asignada", ignoreCase = true)) {
            return@withContext Result.failure(IllegalArgumentException("El nombre de la zona no puede estar vacío"))
        }
        database.withTransaction {
            val current = zoneDao.getZoneByNameIgnoreCase(cleanOriginal)
                ?: return@withTransaction Result.failure(IllegalArgumentException("No se encontró la zona seleccionada"))
            val collision = zoneDao.getZoneByNameIgnoreCase(cleanNew)
            if (collision != null && !collision.name.equals(current.name, ignoreCase = true)) {
                return@withTransaction Result.failure(IllegalArgumentException("Ya existe otra zona llamada «${collision.name}»"))
            }
            val cleanDescription = description.trim()
            val cleanIcon = iconKey.trim().ifBlank { "shelves" }
            val cleanColor = colorHex.trim().ifBlank { current.colorHex }
            zoneDao.updateZoneIdentity(
                oldName = current.name,
                newName = cleanNew,
                description = cleanDescription,
                iconKey = cleanIcon,
                colorHex = cleanColor
            )
            if (current.name != cleanNew) {
                boxDao.renameZoneInBoxesIgnoreCase(current.name, cleanNew)
                itemDao.renameZoneInItemsIgnoreCase(current.name, cleanNew)
            }
            Result.success(
                current.copy(
                    name = cleanNew,
                    description = cleanDescription,
                    iconKey = cleanIcon,
                    colorHex = cleanColor
                )
            )
        }
    }

    suspend fun renameZone(oldName: String, newName: String): Result<ZoneEntity> = withContext(Dispatchers.IO) {
        val current = zoneDao.getZoneByNameIgnoreCase(oldName)
        updateZone(
            originalName = current?.name ?: oldName,
            newName = newName,
            description = current?.description.orEmpty(),
            iconKey = current?.iconKey ?: "shelves",
            colorHex = current?.colorHex ?: "#F59E0B"
        )
    }

    suspend fun deleteZone(name: String, reassignToZone: String? = null): Result<Unit> = withContext(Dispatchers.IO) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Nombre de zona no válido"))
        }
        val cleanReassign = reassignToZone?.trim()?.takeIf {
            it.isNotBlank() && !it.equals("null", ignoreCase = true) && !it.equals(cleanName, ignoreCase = true)
        }
        database.withTransaction {
            val resolvedTarget = cleanReassign?.let { target ->
                zoneDao.getZoneByNameIgnoreCase(target)?.name ?: target
            }
            val existing = zoneDao.getZoneByNameIgnoreCase(cleanName)
            if (existing != null) {
                zoneDao.deleteZone(existing.name)
            } else {
                zoneDao.deleteZoneIgnoreCase(cleanName)
            }
            if (resolvedTarget != null) {
                boxDao.renameZoneInBoxesIgnoreCase(cleanName, resolvedTarget)
                itemDao.renameZoneInItemsIgnoreCase(cleanName, resolvedTarget)
            } else {
                boxDao.clearZoneInBoxesIgnoreCase(cleanName)
                itemDao.clearZoneInItemsIgnoreCase(cleanName)
            }
            Result.success(Unit)
        }
    }

    suspend fun reorderZones(orderedZoneNames: List<String>): Result<Unit> = withContext(Dispatchers.IO) {
        database.withTransaction {
            val allZones = zoneDao.getAllZonesSync()
            val byNameLower = allZones.associateBy { it.name.trim().lowercase() }
            val seen = mutableSetOf<String>()
            var orderIndex = 0
            orderedZoneNames.forEach { rawName ->
                val key = rawName.trim().lowercase()
                val entity = byNameLower[key]
                if (entity != null && seen.add(key)) {
                    zoneDao.updateSortOrder(entity.name, orderIndex++)
                }
            }
            allZones.forEach { remaining ->
                val key = remaining.name.trim().lowercase()
                if (seen.add(key)) {
                    zoneDao.updateSortOrder(remaining.name, orderIndex++)
                }
            }
            Result.success(Unit)
        }
    }

    private suspend fun resolveOrCreateZoneName(rawZone: String?): String? {
        val trimmed = rawZone?.trim()?.takeIf {
            it.isNotBlank() &&
                !it.equals("null", ignoreCase = true) &&
                !it.equals("none", ignoreCase = true) &&
                !it.equals("sin zona", ignoreCase = true) &&
                !it.equals("sin zona asignada", ignoreCase = true)
        } ?: return null

        val existing = zoneDao.getZoneByNameIgnoreCase(trimmed)
        if (existing != null) {
            return existing.name
        }
        val nextSortOrder = (zoneDao.getMaxSortOrder() ?: -1) + 1
        zoneDao.insertZone(
            ZoneEntity(
                name = trimmed,
                description = "",
                iconKey = "shelves",
                colorHex = "#F59E0B",
                sortOrder = nextSortOrder
            )
        )
        return trimmed
    }

    // CRUD Box
    suspend fun createBox(
        name: String,
        description: String?,
        parentBoxId: String?,
        primaryPhotoUri: String?,
        colorHex: String,
        zone: String? = null,
        iconName: String = "inventory_2",
        isFragile: Boolean = false
    ): String = withContext(Dispatchers.IO) {
        val id = UUID.randomUUID().toString()
        val cleanIcon = iconName.trim().ifBlank { "inventory_2" }
        database.withTransaction {
            val canonicalZone = resolveOrCreateZoneName(zone)
            val box = BoxEntity(
                id = id,
                name = name.trim(),
                description = description?.takeIf { it.isNotBlank() }?.trim(),
                parentBoxId = parentBoxId,
                primaryPhotoUri = primaryPhotoUri,
                colorHex = colorHex,
                iconName = cleanIcon,
                isFragile = isFragile,
                zone = canonicalZone
            )
            boxDao.insertBox(box)
        }
        id
    }

    suspend fun updateBox(box: BoxEntity) = withContext(Dispatchers.IO) {
        database.withTransaction {
            val canonicalZone = resolveOrCreateZoneName(box.zone)
            boxDao.updateBox(box.copy(zone = canonicalZone))
            itemDao.syncItemsZoneForBox(box.id, canonicalZone)
        }
    }

    private suspend fun collectSubtreeBoxesSync(rootBoxId: String): List<BoxEntity> {
        val allBoxes = boxDao.getAllBoxesSync()
        val childrenByParent = allBoxes.groupBy { it.parentBoxId }
        val result = mutableListOf<BoxEntity>()
        val byId = allBoxes.associateBy { it.id }
        val root = byId[rootBoxId] ?: return emptyList()
        val queue = ArrayDeque<BoxEntity>()
        val visited = mutableSetOf<String>()
        queue.add(root)
        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            if (!visited.add(current.id)) continue
            result.add(current)
            childrenByParent[current.id].orEmpty().forEach { child ->
                queue.add(child)
            }
        }
        return result
    }

    suspend fun deleteBox(boxId: String) = withContext(Dispatchers.IO) {
        database.withTransaction {
            val subtreeIds = collectSubtreeBoxesSync(boxId).map { it.id }.ifEmpty { listOf(boxId) }
            itemDao.deleteItemsByBoxIds(subtreeIds)
            boxDao.deleteBoxById(boxId)
        }
    }

    suspend fun deleteBoxAndContents(context: Context, boxId: String): Int = withContext(Dispatchers.IO) {
        val photosToCleanup = mutableSetOf<String>()
        var deletedItemsCount = 0
        database.withTransaction {
            val subtreeBoxes = collectSubtreeBoxesSync(boxId)
            val subtreeIds = subtreeBoxes.map { it.id }.ifEmpty { listOf(boxId) }
            subtreeBoxes.mapNotNull { it.primaryPhotoUri }.forEach { photosToCleanup.add(it) }
            val affectedItems = itemDao.getItemsByBoxIdsSync(subtreeIds)
            deletedItemsCount = affectedItems.size
            affectedItems.mapNotNull { it.primaryPhotoUri }.forEach { photosToCleanup.add(it) }
            itemDao.deleteItemsByBoxIds(subtreeIds)
            boxDao.deleteBoxById(boxId)
        }
        photosToCleanup.forEach { deleteUnreferencedInternalPhoto(context, it) }
        deletedItemsCount
    }

    suspend fun deleteBoxAndMoveItemsToBox(
        context: Context,
        boxId: String,
        targetBoxId: String
    ): Result<Int> = withContext(Dispatchers.IO) {
        val photosToCleanup = mutableSetOf<String>()
        var movedCount = 0
        val err = database.withTransaction {
            val subtreeBoxes = collectSubtreeBoxesSync(boxId)
            val subtreeIds = subtreeBoxes.map { it.id }.ifEmpty { listOf(boxId) }
            if (targetBoxId in subtreeIds) {
                return@withTransaction IllegalArgumentException("No se pueden mover los objetos a la misma caja o a una subcaja que se va a eliminar.")
            }
            val targetBox = boxDao.getBoxById(targetBoxId)
                ?: return@withTransaction IllegalArgumentException("La caja destino seleccionada no existe.")
            subtreeBoxes.mapNotNull { it.primaryPhotoUri }.forEach { photosToCleanup.add(it) }
            val affectedItems = itemDao.getItemsByBoxIdsSync(subtreeIds)
            movedCount = affectedItems.size
            if (subtreeIds.isNotEmpty()) {
                itemDao.moveItemsToBox(subtreeIds, targetBox.id, targetBox.zone)
            }
            boxDao.deleteBoxById(boxId)
            null
        }
        if (err != null) {
            return@withContext Result.failure(err)
        }
        photosToCleanup.forEach { deleteUnreferencedInternalPhoto(context, it) }
        Result.success(movedCount)
    }

    suspend fun deleteBoxAndLeaveItemsLooseInZone(
        context: Context,
        boxId: String
    ): Result<Int> = withContext(Dispatchers.IO) {
        val photosToCleanup = mutableSetOf<String>()
        var unlinkedCount = 0
        database.withTransaction {
            val subtreeBoxes = collectSubtreeBoxesSync(boxId)
            val subtreeById = subtreeBoxes.associateBy { it.id }
            val subtreeIds = subtreeBoxes.map { it.id }.ifEmpty { listOf(boxId) }
            val rootBox = subtreeById[boxId] ?: boxDao.getBoxById(boxId)
            subtreeBoxes.mapNotNull { it.primaryPhotoUri }.forEach { photosToCleanup.add(it) }
            val affectedItems = itemDao.getItemsByBoxIdsSync(subtreeIds)
            unlinkedCount = affectedItems.size
            // Group items by their resolved zone so items inherit their box's zone (or root box's zone)
            val itemsByZone = affectedItems.groupBy { item ->
                item.boxId?.let { bId -> subtreeById[bId]?.zone }
                    ?: rootBox?.zone
                    ?: item.zone
            }
            itemsByZone.forEach { (zoneName, groupItems) ->
                val canonicalZone = resolveOrCreateZoneName(zoneName)
                groupItems.forEach { item ->
                    itemDao.moveItem(item.id, null, canonicalZone)
                }
            }
            boxDao.deleteBoxById(boxId)
        }
        photosToCleanup.forEach { deleteUnreferencedInternalPhoto(context, it) }
        Result.success(unlinkedCount)
    }

    suspend fun deleteBoxAndMoveItemsToZoneLoose(
        context: Context,
        boxId: String,
        targetZoneName: String
    ): Result<Int> = withContext(Dispatchers.IO) {
        val photosToCleanup = mutableSetOf<String>()
        var movedCount = 0
        val err = database.withTransaction {
            val canonicalZone = resolveOrCreateZoneName(targetZoneName)
                ?: return@withTransaction IllegalArgumentException("Selecciona una zona destino válida.")
            val subtreeBoxes = collectSubtreeBoxesSync(boxId)
            val subtreeIds = subtreeBoxes.map { it.id }.ifEmpty { listOf(boxId) }
            subtreeBoxes.mapNotNull { it.primaryPhotoUri }.forEach { photosToCleanup.add(it) }
            val affectedItems = itemDao.getItemsByBoxIdsSync(subtreeIds)
            movedCount = affectedItems.size
            if (subtreeIds.isNotEmpty()) {
                itemDao.unlinkItemsFromBoxesToZone(subtreeIds, canonicalZone)
            }
            boxDao.deleteBoxById(boxId)
            null
        }
        if (err != null) {
            return@withContext Result.failure(err)
        }
        photosToCleanup.forEach { deleteUnreferencedInternalPhoto(context, it) }
        Result.success(movedCount)
    }

    suspend fun moveBox(
        boxId: String,
        targetParentBoxId: String?,
        targetZone: String? = null
    ): MoveBoxResult = withContext(Dispatchers.IO) {
        moveBoxUseCase.execute(boxId, targetParentBoxId, targetZone)
    }

    fun canMoveBox(boxId: String, targetParentBoxId: String?, allBoxes: List<BoxEntity>): Pair<Boolean, String?> =
        moveBoxUseCase.isValidMove(boxId, targetParentBoxId, allBoxes)

    // CRUD Item
    suspend fun createItem(
        name: String,
        description: String?,
        boxId: String?,
        categoryId: String?,
        primaryPhotoUri: String?,
        quantity: Int,
        tags: String,
        zone: String? = null
    ): String = withContext(Dispatchers.IO) {
        val id = UUID.randomUUID().toString()
        val normalizedTags = TagUtils.formatTags(TagUtils.parseTags(tags))
        database.withTransaction {
            val cleanBoxId = boxId?.trim()?.takeIf { it.isNotBlank() }
            val resolvedZone = if (cleanBoxId != null) {
                boxDao.getBoxById(cleanBoxId)?.zone ?: resolveOrCreateZoneName(zone)
            } else {
                resolveOrCreateZoneName(zone)
            }
            val item = ItemEntity(
                id = id,
                name = name.trim(),
                description = description?.takeIf { it.isNotBlank() }?.trim(),
                boxId = cleanBoxId,
                zone = resolvedZone,
                categoryId = categoryId,
                primaryPhotoUri = primaryPhotoUri,
                quantity = quantity.coerceAtLeast(1),
                tags = normalizedTags
            )
            itemDao.insertItem(item)
        }
        id
    }

    suspend fun updateItem(item: ItemEntity) = withContext(Dispatchers.IO) {
        val normalizedTags = TagUtils.formatTags(TagUtils.parseTags(item.tags))
        database.withTransaction {
            val cleanBoxId = item.boxId?.trim()?.takeIf { it.isNotBlank() }
            val resolvedZone = if (cleanBoxId != null) {
                boxDao.getBoxById(cleanBoxId)?.zone ?: resolveOrCreateZoneName(item.zone)
            } else {
                resolveOrCreateZoneName(item.zone)
            }
            itemDao.updateItem(
                item.copy(
                    boxId = cleanBoxId,
                    zone = resolvedZone,
                    tags = normalizedTags
                )
            )
        }
    }

    suspend fun deleteUnreferencedInternalPhoto(context: Context, photoUri: String?) =
        withContext(Dispatchers.IO) {
            val targetFile = PhotoStorageHelper.resolveInternalInventoryPhotoFile(context, photoUri)
                ?: return@withContext
            val targetPath = runCatching { targetFile.canonicalPath }.getOrNull() ?: return@withContext
            val isUsedByBoxes = boxDao.getAllBoxesSync().any { box ->
                PhotoStorageHelper.resolveInternalInventoryPhotoFile(context, box.primaryPhotoUri)
                    ?.let { runCatching { it.canonicalPath }.getOrNull() } == targetPath
            }
            if (isUsedByBoxes) return@withContext
            val isUsedByItems = itemDao.getAllItemsSync().any { item ->
                PhotoStorageHelper.resolveInternalInventoryPhotoFile(context, item.primaryPhotoUri)
                    ?.let { runCatching { it.canonicalPath }.getOrNull() } == targetPath
            }
            if (!isUsedByItems && targetFile.exists()) {
                runCatching { targetFile.delete() }
            }
        }

    /**
     * Atomically renames a tag across all items in Room, normalizing and deduplicating
     * automatically if the new name already exists on an item.
     */
    suspend fun renameTagGlobally(oldTag: String, newTag: String): Result<Int> = withContext(Dispatchers.IO) {
        val cleanOld = TagUtils.normalizeTag(oldTag)
        val cleanNew = TagUtils.normalizeTag(newTag)
        if (cleanOld.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("La etiqueta original no es válida"))
        }
        if (cleanNew.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("El nuevo nombre de la etiqueta no puede estar vacío"))
        }

        database.withTransaction {
            val allItems = itemDao.getAllItemsSync()
            var updatedCount = 0
            allItems.forEach { item ->
                val parsed = TagUtils.parseTags(item.tags)
                if (parsed.any { it.equals(cleanOld, ignoreCase = true) }) {
                    val replaced = parsed.map { tag ->
                        if (tag.equals(cleanOld, ignoreCase = true)) cleanNew else tag
                    }
                    val formatted = TagUtils.formatTags(replaced)
                    if (formatted != item.tags) {
                        itemDao.updateItem(item.copy(tags = formatted))
                        updatedCount++
                    }
                }
            }
            Result.success(updatedCount)
        }
    }

    /**
     * Atomically removes a tag from all items in Room without deleting the items themselves.
     */
    suspend fun deleteTagGlobally(tagToDelete: String): Result<Int> = withContext(Dispatchers.IO) {
        val cleanTarget = TagUtils.normalizeTag(tagToDelete)
        if (cleanTarget.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("La etiqueta no es válida"))
        }

        database.withTransaction {
            val allItems = itemDao.getAllItemsSync()
            var updatedCount = 0
            allItems.forEach { item ->
                val parsed = TagUtils.parseTags(item.tags)
                if (parsed.any { it.equals(cleanTarget, ignoreCase = true) }) {
                    val remaining = parsed.filterNot { it.equals(cleanTarget, ignoreCase = true) }
                    val formatted = TagUtils.formatTags(remaining)
                    itemDao.updateItem(item.copy(tags = formatted))
                    updatedCount++
                }
            }
            Result.success(updatedCount)
        }
    }

    suspend fun deleteItem(itemId: String) = withContext(Dispatchers.IO) {
        itemDao.deleteItemById(itemId)
    }

    suspend fun updateItemQuantity(itemId: String, quantity: Int) = withContext(Dispatchers.IO) {
        if (quantity <= 0) {
            itemDao.deleteItemById(itemId)
        } else {
            itemDao.updateQuantity(itemId, quantity)
        }
    }

    suspend fun moveItem(
        itemId: String,
        targetBoxId: String?,
        targetZone: String? = null
    ) = withContext(Dispatchers.IO) {
        database.withTransaction {
            val cleanBoxId = targetBoxId?.trim()?.takeIf { it.isNotBlank() }
            val resolvedZone = if (cleanBoxId != null) {
                boxDao.getBoxById(cleanBoxId)?.zone ?: resolveOrCreateZoneName(targetZone)
            } else {
                resolveOrCreateZoneName(targetZone)
            }
            itemDao.moveItem(itemId, cleanBoxId, resolvedZone)
        }
    }

    // Loans
    suspend fun loanItem(itemId: String, loanedTo: String, notes: String?) = withContext(Dispatchers.IO) {
        itemDao.loanItem(
            itemId = itemId,
            loanedTo = loanedTo.trim(),
            loanedAt = System.currentTimeMillis(),
            notes = notes?.trim()
        )
    }

    suspend fun returnLoanedItem(itemId: String) = withContext(Dispatchers.IO) {
        itemDao.returnLoanedItem(itemId)
    }

    // Backup & Export
    suspend fun exportJson(context: Context? = null, onProgress: ((String) -> Unit)? = null): String =
        backupManager.exportJson(context, onProgress)

    suspend fun exportJsonToStream(
        context: Context,
        outputStream: OutputStream,
        onProgress: ((String) -> Unit)? = null
    ) = backupManager.exportJsonToStream(context, outputStream, onProgress)

    suspend fun exportCsv(): String = backupManager.exportCsv()

    suspend fun exportCsvToStream(outputStream: OutputStream) =
        backupManager.exportCsvToStream(outputStream)

    suspend fun exportPdfToStream(outputStream: OutputStream) =
        pdfExportHelper.generatePdf(outputStream)

    suspend fun importJson(
        content: String,
        context: Context? = null,
        onProgress: ((String) -> Unit)? = null
    ): ImportResult = backupManager.importJson(content, context, onProgress)

    suspend fun importJsonFromStream(
        context: Context,
        inputStream: InputStream,
        onProgress: ((String) -> Unit)? = null
    ): ImportResult = backupManager.importJsonFromStream(context, inputStream, onProgress)

    suspend fun importCsv(
        content: String,
        onProgress: ((String) -> Unit)? = null
    ): ImportResult = backupManager.importCsv(content, onProgress)

    // Initial seeding
    suspend fun seedInitialDataIfNeeded() = withContext(Dispatchers.IO) {
        val existingBoxes = boxDao.getAllBoxesSync()
        if (existingBoxes.isNotEmpty()) return@withContext

        // Default categories
        val catDefault = CategoryEntity(DEFAULT_CATEGORY_ID, DEFAULT_CATEGORY_NAME, DEFAULT_CATEGORY_ICON, DEFAULT_CATEGORY_COLOR)
        val catElec = CategoryEntity("cat_elec", "Electrónica", "memory", "#3B82F6")
        val catHerr = CategoryEntity("cat_herr", "Herramientas", "build", "#F59E0B")
        val catRopa = CategoryEntity("cat_ropa", "Ropa", "checkroom", "#EC4899")
        val catDocs = CategoryEntity("cat_docs", "Documentos", "description", "#10B981")
        val catHogar = CategoryEntity("cat_hogar", "Hogar", "home", "#8B5CF6")
        val catCables = CategoryEntity("cat_cables", "Cables y Conexiones", "cable", "#06B6D4")

        categoryDao.insertCategories(listOf(catDefault, catElec, catHerr, catRopa, catDocs, catHogar, catCables))

        val defaultZones = listOf(
            ZoneEntity(
                name = "Trastero",
                description = "Estantería metálica · Sótano",
                iconKey = "shelves",
                colorHex = "#F59E0B",
                sortOrder = 0
            ),
            ZoneEntity(
                name = "Taller",
                description = "Mesa de trabajo y garaje",
                iconKey = "garage",
                colorHex = "#EF4444",
                sortOrder = 1
            ),
            ZoneEntity(
                name = "Estudio",
                description = "Despacho principal",
                iconKey = "desk",
                colorHex = "#8B5CF6",
                sortOrder = 2
            ),
            ZoneEntity(
                name = "Dormitorio",
                description = "Armario superior / Altillo",
                iconKey = "door_front",
                colorHex = "#3B82F6",
                sortOrder = 3
            )
        )
        zoneDao.insertZones(defaultZones)

        val seedNow = System.currentTimeMillis()
        val hourMs = 3_600_000L

        val boxTrastero = BoxEntity(
            id = "box_trastero",
            name = "Trastero Principal",
            description = "Estantería metálica del fondo, balda 2",
            parentBoxId = null,
            colorHex = "#F59E0B",
            iconName = "inventory_2",
            zone = "Trastero",
            createdAt = seedNow - 6 * hourMs
        )
        val boxHerramientas = BoxEntity(
            id = "box_herramientas",
            name = "Herramientas Taller",
            description = "Maletín de llaves, tornillería y taladro",
            parentBoxId = "box_trastero",
            colorHex = "#EF4444",
            iconName = "build",
            primaryPhotoUri = "https://lh3.googleusercontent.com/aida-public/AB6AXuCAew30R10pnSi74P-3gS6FwxtvW-QjepoKz-jmgBPY7DEP6iLOcG22hxX-a7ucTOuIJRk8UcE3AlZn5inE-aj_ZNiwctuFLmLHLZ-Ww0Lb_ftR7vjeOR3nOu9rGWaAhD5KP3vsvVpsFAxjlKl4rW74diWttEVxo644O_BGFDMSIoaThon86W0Nt2NGary8tJDNlD-6vLsjqYp725yQ1MZpgVeW5SWHPVjIMPIzrU_y",
            zone = "Taller",
            createdAt = seedNow - 5 * hourMs
        )
        val boxCables = BoxEntity(
            id = "box_cables",
            name = "Periféricos & Audio",
            description = "HDMI, USB-C, adaptadores y regletas",
            parentBoxId = "box_trastero",
            colorHex = "#3B82F6",
            iconName = "cable",
            primaryPhotoUri = "https://lh3.googleusercontent.com/aida-public/AB6AXuBUj9geDQBhgmf756qfUrtwUrHfkAMA0Y4KzQpon1nLUhaR-0ZzXAthPQjmJif3yaLxfa7jhI6-ImK1pLEh4ipmJc358uK3Pg_4J6eO9Ts_zdp-lmqu6yM_k0-x6tqHsXahTQ59wE2op6s0YNFVpKjlpzuXEaOFxC0qdUt11OCFCPeiAETg2FixYBL2i_AsR61Zo1nw_JwKiNCVZW37Fj7ScbegI-pTw9NuWZxH_e3r",
            zone = "Taller",
            createdAt = seedNow - 4 * hourMs
        )
        val boxArmario = BoxEntity(
            id = "box_armario",
            name = "Armario Estudio",
            description = "Cajonera blanca junto al escritorio",
            parentBoxId = null,
            colorHex = "#8B5CF6",
            iconName = "home",
            zone = "Estudio",
            createdAt = seedNow - 3 * hourMs
        )
        val boxArchivo = BoxEntity(
            id = "box_archivo",
            name = "Archivo Fiscal & Facturas",
            description = "Carpetas 2024-2026 ordenadas alfabéticamente",
            parentBoxId = "box_armario",
            colorHex = "#10B981",
            iconName = "folder",
            zone = "Estudio",
            createdAt = seedNow - 2 * hourMs
        )
        val boxRopa = BoxEntity(
            id = "box_ropa",
            name = "Ropa Temporada Invierno",
            description = "Abrigos de montaña, guantes y bufandas al vacío",
            parentBoxId = null,
            colorHex = "#EC4899",
            iconName = "package_2",
            zone = "Dormitorio",
            createdAt = seedNow - 1 * hourMs
        )

        boxDao.insertBoxes(listOf(boxTrastero, boxHerramientas, boxCables, boxArmario, boxArchivo, boxRopa))

        val items = listOf(
            ItemEntity(
                id = UUID.randomUUID().toString(),
                name = "Juego destornilladores precisión",
                description = "Puntas Torx, Phillips y planas en estuche negro",
                boxId = "box_herramientas",
                zone = "Taller",
                categoryId = "cat_herr",
                primaryPhotoUri = "https://lh3.googleusercontent.com/aida-public/AB6AXuDwk-ILGGFWq3RT5sQFnxGlTmu3h3-Jc4RrZ5EHsKkbtSxfHr8sQvkSTtikkvmMKrHUXRFIbWrWM5Tb2Ip6Eb99QMfSZlTTyAJB_Wo6roNl7UPlDxPMqXXx6Sxm-uWtL73MCCouFWRCu2Dp6sRDSaHzYPzrGWU9ItCVU8LxU5tXeaDNcDOg36H_0jBBPiuVzamwVUYRe9_Wse0IaRDbfoUpccEJ8VvUPui2ZghaBlb_",
                quantity = 1,
                tags = "Bricolaje, Reparación"
            ),
            ItemEntity(
                id = UUID.randomUUID().toString(),
                name = "Taladro percutor 18V",
                description = "Con 2 baterías y cargador rápido",
                boxId = "box_herramientas",
                zone = "Taller",
                categoryId = "cat_herr",
                primaryPhotoUri = "https://lh3.googleusercontent.com/aida-public/AB6AXuD7_R_cqUvDyQULOuhwA-_1iZ3Qg4CUoIJyo3a75MYSw3S9qE8mDCEcToxW7FrtJAFsR70CC_z4kKcLHosxvOrQSoNk5Xj_ZZoGI-XfS13C2RGCPkBsoEGfHgZLm6T8wxpB7ladlvEixFzqvzrwxx-bKHpBeYSsegtZ-T2oYVMNUu9QWXyjAUnEKU67Q3gyEJe9igzp8hShkpkHJiAp1rA5E_m-L-HZVLFJGHDvnFpF",
                quantity = 1,
                tags = "Eléctrico, Taller",
                isLoaned = true,
                loanedTo = "Carlos (Vecino)",
                loanedAt = System.currentTimeMillis() - 86400000L * 2,
                notes = "Prometió devolverlo este viernes"
            ),
            ItemEntity(
                id = UUID.randomUUID().toString(),
                name = "Juego de llaves fijas",
                description = "Medidas métricas 6-22 mm",
                boxId = "box_herramientas",
                zone = "Taller",
                categoryId = "cat_herr",
                primaryPhotoUri = "https://lh3.googleusercontent.com/aida-public/AB6AXuBagPPcK6hdlm9dcF3-HJVYgmmT6FSTL8cDb0XLafqQSb0Qo0B_pvGJv0KKk22x6OcWP0AGVw7bIYHduSm2B9iA0gPGXqX0W3hWEkGWaMJck8o9GorUAxkrtn_7ZxoQEX5daNJmauHnnhBz1X0u_6gizq7SFUtU3VHzBG3Fz_J9X-SsIDTLBHQw8nXhzoaaVrn2hR8SvZ1g__3xbyI207CnP9Oy8SyKRobiRzuxJxFX",
                quantity = 1,
                tags = "Herramientas"
            ),
            ItemEntity(
                id = UUID.randomUUID().toString(),
                name = "Metro láser digital",
                description = "Alcance 50m con Bluetooth",
                boxId = "box_herramientas",
                zone = "Taller",
                categoryId = "cat_herr",
                primaryPhotoUri = "https://lh3.googleusercontent.com/aida-public/AB6AXuAL7Mcvd2YzqEMtQnhQ3HdekW2O6fW_gVf-k-bjcFRTbAlXkr4SIiNiw0MWO3_5pRPYGO9BcG7mf4hPqN0tHFzsxELgR9K3vvn7NNigj1VACZUKgwRiqwylcAamoMTDkk7WSx98C4wtvm0ZSGnJ2bWpKrGNoabbRozOU6g6SyNcEJeiW0nSYQyxSPwh_3nW28H-xTpB-y963XWPwy4FUJwoc0GlQXy_W_dP4eaVlhI0",
                quantity = 1,
                tags = "Medición"
            ),
            ItemEntity(
                id = UUID.randomUUID().toString(),
                name = "Soldador estaño 60W",
                description = "Temperatura regulable con soporte",
                boxId = "box_herramientas",
                zone = "Taller",
                categoryId = "cat_herr",
                primaryPhotoUri = "https://lh3.googleusercontent.com/aida-public/AB6AXuA4Cc6nV-Wjrrg-O9Zq-G0J-Vkfz2Y2yn2dVC3pKE9kSeUHx9NPsbGsGIgxStAKxj0iRLW7vBLQX9_kVSEYeVsSbh1kQ5vwsSM53XH_DeBn6BAEaT6gVRyHkT7jgUzDMRFFWENtj5urshpaMVH_JYGGCiBuVJTi8nXuQo1rt4_MDQ61Gkn1UEv7XFiZR8aZ9mGMSVEBH3g0yxnNO3tem01ffTNhSyrG3fSWLSca3WWE",
                quantity = 1,
                tags = "Electrónica"
            ),
            ItemEntity(
                id = UUID.randomUUID().toString(),
                name = "Cable HDMI 2.1 4K 120Hz (2 metros)",
                description = "Trenzado de nylon ultra resistente",
                boxId = "box_cables",
                zone = "Taller",
                categoryId = "cat_cables",
                primaryPhotoUri = "https://lh3.googleusercontent.com/aida-public/AB6AXuC5c_eotg_L7-SgM5x8QHAoGRvckDezg3GNUL-IdDcSzxT5T1GJDje_bzcQBzhKQs6VS8DYor4R1A-KzUy2V5ckrEJkj8GuqOeYD5ETAIzejOOVPSDbikFD9SDoYBhziHdHskHpO0xm0sagCbaeUUW2-ip1pxDesTui6-mvhYNyovqcw7xOdzlC7OdT2o3FW3C86r2c7s2xQGaoMpznpUwhR1tXIlCIotT4b6MANPmF",
                quantity = 3,
                tags = "Monitor, TV, Video"
            ),
            ItemEntity(
                id = UUID.randomUUID().toString(),
                name = "Switches Mecánicos y Teclado",
                description = "Switches lubricados y keycaps PBT",
                boxId = "box_cables",
                zone = "Taller",
                categoryId = "cat_elec",
                primaryPhotoUri = "https://lh3.googleusercontent.com/aida-public/AB6AXuAnHsmtGkAHoP61NzA5uVby1Y5fKg2Dbs1ZdgQw2LsX_TU5xh1s9JNrgAjMWrJKnMeGDGceyT25TGOw4XzM7t9bIA4cwKT9WgOUtQfiajY9JipJ5jHcd_TivSZ_Lp1XK79cOHCycp0Xp_tiPYqMY0ullnetyP547Y2h9qjPRNN1rcXLLNCpsv8MG5qY-jsOXWVXwFy3JpFRetvPM4IVy1q6nz6XuBNu3bUzqGf5a6PX",
                quantity = 1,
                tags = "Teclado, PC"
            ),
            ItemEntity(
                id = UUID.randomUUID().toString(),
                name = "Pinceles & Rotuladores Caligrafía",
                description = "Pelo sintético de precisión",
                boxId = "box_cables",
                zone = "Taller",
                categoryId = "cat_elec",
                primaryPhotoUri = "https://lh3.googleusercontent.com/aida-public/AB6AXuCR34FFaXdllXOspcft5Lsc1Y_AACpTlvLROB9FHKJxt9UqG7w_Axy7XKp3HQUCMoJpbcDQYHRZjRzrZ6rPi-4PltN2FQVpsz0yOTw0lLIWcHR6AC3doY0rnvYyr4LLpY0CcFnSb286KpDFC8_faHUTPfPuiqgWwHhCSo62yNDluxyYEQMPBsO_CPdkQjyLz4ArenYuevyOWA_eI7Gd2l1aJVeN2YqRF0-3tFK8Ne2z",
                quantity = 4,
                tags = "Arte"
            ),
            ItemEntity(
                id = UUID.randomUUID().toString(),
                name = "Paleta Mezclas Cerámica",
                description = "Superficie blanca esmaltada",
                boxId = "box_cables",
                zone = "Taller",
                categoryId = "cat_elec",
                primaryPhotoUri = "https://lh3.googleusercontent.com/aida-public/AB6AXuCcu-_HZ6sZHG6IKCBiKXNo2JZNNR0XjicyoF4SoEXLvIke9G_OI5OYV2FmrVmvAgZ2UEwJsJ7GsYkGc0viayBqjZA308XW2y3QWJTIPSoJFzI95SVsCAE7URWI4MWRBN3u-Q22P1WwCkXjX8VITnlLs8DTtvhREoJMg46PMa5NQZbGrrya3y4y8DWB1IoMr1FteX3Djy6JKrzDHBf7VD4aTMKp3nbhTbaVp6a0HbM9",
                quantity = 1,
                tags = "Arte"
            ),
            ItemEntity(
                id = UUID.randomUUID().toString(),
                name = "Cuadernos Acuarela Grano Fino",
                description = "Papel 300g 100% algodón",
                boxId = "box_cables",
                zone = "Taller",
                categoryId = "cat_elec",
                primaryPhotoUri = "https://lh3.googleusercontent.com/aida-public/AB6AXuBvNIZTdt6d1k4sFVLbeJwB4TxDvZkY3Rl4NHQADwU0ScvcB-U_EcDalFrtijg3DmQFXf7qhTVqMFZsrSbVAjse4zuCUu9CWPF-QqVa4itniDDKIHmuNvamF9m-Kv_dUNIhdFeoVPx8SfTXezDIJVAQWMHI0YaRoUnVmpukF2YKeCpAhxydjqb-5xS7_BLjNEZ2CilmdnLG8Kha5jr_4pJo6EsAcaYnqc78j8FGcRfb",
                quantity = 2,
                tags = "Arte"
            ),
            ItemEntity(
                id = UUID.randomUUID().toString(),
                name = "Organizador Cables Velcro",
                description = "Bobina 5 metros reutilizable",
                boxId = "box_cables",
                zone = "Taller",
                categoryId = "cat_cables",
                primaryPhotoUri = "https://lh3.googleusercontent.com/aida-public/AB6AXuDwk-ILGGFWq3RT5sQFnxGlTmu3h3-Jc4RrZ5EHsKkbtSxfHr8sQvkSTtikkvmMKrHUXRFIbWrWM5Tb2Ip6Eb99QMfSZlTTyAJB_Wo6roNl7UPlDxPMqXXx6Sxm-uWtL73MCCouFWRCu2Dp6sRDSaHzYPzrGWU9ItCVU8LxU5tXeaDNcDOg36H_0jBBPiuVzamwVUYRe9_Wse0IaRDbfoUpccEJ8VvUPui2ZghaBlb_",
                quantity = 1,
                tags = "Organización"
            ),
            ItemEntity(
                id = UUID.randomUUID().toString(),
                name = "Adaptador USB-C a Ethernet Gigabit",
                description = "Aluminio gris espacial",
                boxId = "box_cables",
                zone = "Taller",
                categoryId = "cat_elec",
                primaryPhotoUri = "https://lh3.googleusercontent.com/aida-public/AB6AXuCxwIWmOX9ha0pNj9uGYeX2-Tl8Ai02PTQFpikmNWaEmRWmiWEOqdxaKKB9Y5I_aApeQLHL3pjpITug21aDRPCP3UDpoffUg4G0NeVYV8vY00u9_918gTjibDzVa5Ocve7X5ixuOA56Tl4beMy47bk11k-dhIoSGv1W_4q-NE5JK-iSwSW9bqRVPqOJj3qMzz62ZSlKYC42g6ReIF8Lr-0KTBs_QvKx_OSiwXNe5m78",
                quantity = 2,
                tags = "Red, Portátil"
            ),
            ItemEntity(
                id = UUID.randomUUID().toString(),
                name = "Escrituras y contratos de alquiler",
                description = "Sobre ignífugo etiquetado 'Casa'",
                boxId = "box_archivo",
                zone = "Estudio",
                categoryId = "cat_docs",
                primaryPhotoUri = "https://lh3.googleusercontent.com/aida-public/AB6AXuBUj9geDQBhgmf756qfUrtwUrHfkAMA0Y4KzQpon1nLUhaR-0ZzXAthPQjmJif3yaLxfa7jhI6-ImK1pLEh4ipmJc358uK3Pg_4J6eO9Ts_zdp-lmqu6yM_k0-x6tqHsXahTQ59wE2op6s0YNFVpKjlpzuXEaOFxC0qdUt11OCFCPeiAETg2FixYBL2i_AsR61Zo1nw_JwKiNCVZW37Fj7ScbegI-pTw9NuWZxH_e3r",
                quantity = 1,
                tags = "Importante, Legal"
            ),
            ItemEntity(
                id = UUID.randomUUID().toString(),
                name = "Certificados de garantía electrodomésticos",
                description = "Carpeta azul de anillas",
                boxId = "box_archivo",
                zone = "Estudio",
                categoryId = "cat_docs",
                primaryPhotoUri = "https://lh3.googleusercontent.com/aida-public/AB6AXuCAew30R10pnSi74P-3gS6FwxtvW-QjepoKz-jmgBPY7DEP6iLOcG22hxX-a7ucTOuIJRk8UcE3AlZn5inE-aj_ZNiwctuFLmLHLZ-Ww0Lb_ftR7vjeOR3nOu9rGWaAhD5KP3vsvVpsFAxjlKl4rW74diWttEVxo644O_BGFDMSIoaThon86W0Nt2NGary8tJDNlD-6vLsjqYp725yQ1MZpgVeW5SWHPVjIMPIzrU_y",
                quantity = 1,
                tags = "Garantías, Hogar"
            ),
            ItemEntity(
                id = UUID.randomUUID().toString(),
                name = "Abrigo térmico de plumas",
                description = "Talla L, impermeable con capucha",
                boxId = "box_ropa",
                zone = "Dormitorio",
                categoryId = "cat_ropa",
                primaryPhotoUri = "https://lh3.googleusercontent.com/aida-public/AB6AXuCR34FFaXdllXOspcft5Lsc1Y_AACpTlvLROB9FHKJxt9UqG7w_Axy7XKp3HQUCMoJpbcDQYHRZjRzrZ6rPi-4PltN2FQVpsz0yOTw0lLIWcHR6AC3doY0rnvYyr4LLpY0CcFnSb286KpDFC8_faHUTPfPuiqgWwHhCSo62yNDluxyYEQMPBsO_CPdkQjyLz4ArenYuevyOWA_eI7Gd2l1aJVeN2YqRF0-3tFK8Ne2z",
                quantity = 1,
                tags = "Montaña, Nieve"
            ),
            ItemEntity(
                id = UUID.randomUUID().toString(),
                name = "Juego de sábanas térmicas de franela",
                description = "Para cama de 150 cm",
                boxId = "box_ropa",
                zone = "Dormitorio",
                categoryId = "cat_hogar",
                quantity = 2,
                tags = "Invierno, Cama"
            )
        )

        itemDao.insertItems(items)
    }
}
