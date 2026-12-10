package com.example

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.converter.Converters
import com.example.data.local.entity.BoxEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.ItemEntity
import com.example.data.local.entity.ZoneEntity
import com.example.data.local.relation.BoxHierarchy
import com.example.data.local.relation.ItemWithBox
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Date

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun readStringFromContext() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Inventario de Cajas", appName)
    }

    @Test
    fun testRoomTypeConverters() {
        val converters = Converters()

        // 1. Date <-> Timestamp converter
        val now = System.currentTimeMillis()
        val date = Date(now)
        val timestamp = converters.dateToTimestamp(date)
        assertEquals(now, timestamp)
        val backToDate = converters.fromTimestamp(timestamp)
        assertEquals(date, backToDate)
        assertNull(converters.dateToTimestamp(null))
        assertNull(converters.fromTimestamp(null))

        // 2. List<String> <-> JSON String converter
        val tags = listOf("Herramientas", "Bricolaje", "Taller")
        val jsonStr = converters.fromStringList(tags)
        assertNotNull(jsonStr)
        val backToTags = converters.toStringList(jsonStr)
        assertEquals(tags, backToTags)
        assertNull(converters.fromStringList(null))
        assertNull(converters.toStringList(null))

        // 3. Uri <-> String converter
        val photoUri = Uri.parse("file:///data/user/0/com.example/cache/camera_photos/test_box.jpg")
        val uriString = converters.fromUri(photoUri)
        assertEquals("file:///data/user/0/com.example/cache/camera_photos/test_box.jpg", uriString)
        val backToUri = converters.toUri(uriString)
        assertEquals(photoUri, backToUri)
        assertNull(converters.fromUri(null))
        assertNull(converters.toUri(null))
    }

    @Test
    fun testBoxAndItemHierarchicalRelationsAndImagePreservation() {
        val parentPhoto = "content://media/external/images/media/101"
        val childPhoto = "content://media/external/images/media/102"
        val itemPhoto = "content://media/external/images/media/103"

        // Parent Box (Container)
        val parentBox = BoxEntity(
            id = "parent_box_1",
            name = "Trastero Balda 1",
            description = "Balda superior del trastero",
            parentBoxId = null,
            primaryPhotoUri = parentPhoto,
            zone = "Trastero"
        )

        // Nested Child Box (Hierarchy)
        val childBox = BoxEntity(
            id = "child_box_1",
            name = "Caja Tornillería",
            description = "Subcaja con tornillos y tuercas",
            parentBoxId = "parent_box_1",
            primaryPhotoUri = childPhoto,
            zone = "Trastero"
        )

        // Item in Container
        val item = ItemEntity(
            id = "item_1",
            name = "Tornillos M4 20mm",
            boxId = "child_box_1",
            primaryPhotoUri = itemPhoto,
            quantity = 50,
            tags = "Tornillería, Metal"
        )

        // Verify relational representations
        val hierarchy = BoxHierarchy(
            box = parentBox,
            childBoxes = listOf(childBox),
            items = emptyList()
        )
        val itemWithBox = ItemWithBox(
            item = item,
            box = childBox
        )

        // Verify container-object hierarchy
        assertEquals("parent_box_1", hierarchy.box.id)
        assertEquals(1, hierarchy.childBoxes.size)
        assertEquals("child_box_1", hierarchy.childBoxes[0].id)
        assertEquals("parent_box_1", hierarchy.childBoxes[0].parentBoxId)

        assertEquals("item_1", itemWithBox.item.id)
        assertEquals("child_box_1", itemWithBox.box?.id)
        assertEquals(itemWithBox.item.boxId, itemWithBox.box?.id)

        // Verify image persistence
        assertEquals(parentPhoto, hierarchy.box.primaryPhotoUri)
        assertEquals(childPhoto, hierarchy.childBoxes[0].primaryPhotoUri)
        assertEquals(itemPhoto, itemWithBox.item.primaryPhotoUri)
    }

    @Test
    fun testBackupManagerExportAndImportWithBase64Images() = kotlinx.coroutines.runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = androidx.room.Room.inMemoryDatabaseBuilder(context, com.example.data.local.AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val backupManager = com.example.data.backup.BackupManager(db)

        // Setup a temporary photo file
        val photosDir = java.io.File(context.cacheDir, "test_photos").apply { mkdirs() }
        val testPhotoFile = java.io.File(photosDir, "test_box_image.jpg")
        testPhotoFile.writeBytes(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 0x00, 0x10))

        val cat = CategoryEntity("cat_1", "Herramientas", "build", "#F59E0B")
        val zone = ZoneEntity("Taller", "#EF4444")
        val box = BoxEntity(
            id = "box_1",
            name = "Caja Herramientas",
            description = "Taller",
            primaryPhotoUri = Uri.fromFile(testPhotoFile).toString(),
            zone = "Taller"
        )
        val item = ItemEntity(
            id = "item_1",
            name = "Martillo",
            boxId = "box_1",
            categoryId = "cat_1",
            primaryPhotoUri = Uri.fromFile(testPhotoFile).toString(),
            quantity = 2
        )

        db.categoryDao().insertCategory(cat)
        db.zoneDao().insertZone(zone)
        db.boxDao().insertBox(box)
        db.itemDao().insertItem(item)

        // 1. Export JSON with Context
        val jsonOutput = backupManager.exportJson(context)
        assertNotNull(jsonOutput)
        val root = org.json.JSONObject(jsonOutput)
        assertEquals("Inventario de Cajas", root.getString("app"))
        assertEquals(3, root.getInt("version"))
        assertEquals(1, root.getJSONArray("boxes").length())
        assertEquals(1, root.getJSONArray("items").length())
        assertEquals(1, root.getJSONArray("zones").length())
        assertEquals(1, root.getJSONArray("categories").length())

        // 2. Clear Database
        db.itemDao().deleteItemById("item_1")
        db.boxDao().deleteBoxById("box_1")
        assertEquals(0, db.boxDao().getAllBoxesSync().size)
        assertEquals(0, db.itemDao().getAllItemsSync().size)

        // 3. Import JSON with Context
        val importResult = backupManager.importJson(jsonOutput, context)
        assertTrue(importResult.success)
        assertEquals(1, importResult.boxesCount)
        assertEquals(1, importResult.itemsCount)

        // 4. Verify entities restored in Room
        val restoredBoxes = db.boxDao().getAllBoxesSync()
        val restoredItems = db.itemDao().getAllItemsSync()
        assertEquals(1, restoredBoxes.size)
        assertEquals("Caja Herramientas", restoredBoxes[0].name)
        assertEquals(1, restoredItems.size)
        assertEquals("Martillo", restoredItems[0].name)

        db.close()
    }

    @Test
    fun testBackupManagerRejectsCircularReference() = kotlinx.coroutines.runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = androidx.room.Room.inMemoryDatabaseBuilder(context, com.example.data.local.AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val backupManager = com.example.data.backup.BackupManager(db)

        val circularJson = """
            {
              "app": "Inventario de Cajas",
              "version": 3,
              "boxes": [
                { "id": "A", "name": "Box A", "parentBoxId": "B" },
                { "id": "B", "name": "Box B", "parentBoxId": "A" }
              ],
              "items": []
            }
        """.trimIndent()

        val result = backupManager.importJson(circularJson, context)
        org.junit.Assert.assertFalse(result.success)
        assertTrue(result.message.contains("circular", ignoreCase = true))

        db.close()
    }

    @Test
    fun testBackupManagerRestoresReverseHierarchyTopologically() = kotlinx.coroutines.runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = androidx.room.Room.inMemoryDatabaseBuilder(context, com.example.data.local.AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val backupManager = com.example.data.backup.BackupManager(db)

        // Child box appears BEFORE parent box in the JSON array
        val reverseHierarchyJson = """
            {
              "app": "Inventario de Cajas",
              "version": 3,
              "boxes": [
                { "id": "child_box_1", "name": "Caja Hija", "parentBoxId": "parent_box_1" },
                { "id": "parent_box_1", "name": "Caja Padre", "parentBoxId": null }
              ],
              "items": [
                { "id": "item_in_child", "name": "Cable HDMI", "boxId": "child_box_1", "quantity": 1 }
              ]
            }
        """.trimIndent()

        val result = backupManager.importJson(reverseHierarchyJson, context)
        assertTrue(result.success)
        assertEquals(2, result.boxesCount)
        assertEquals(1, result.itemsCount)
        assertTrue(result.message.contains("Copia de seguridad restaurada con éxito", ignoreCase = true))

        val boxesInDb = db.boxDao().getAllBoxesSync()
        val itemsInDb = db.itemDao().getAllItemsSync()
        assertEquals(2, boxesInDb.size)
        assertEquals(1, itemsInDb.size)

        db.close()
    }

    @Test
    fun testBackupManagerHandlesCorruptedOrEmptyJsonGracefully() = kotlinx.coroutines.runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = androidx.room.Room.inMemoryDatabaseBuilder(context, com.example.data.local.AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val backupManager = com.example.data.backup.BackupManager(db)

        // 1. Corrupt JSON
        val corruptResult = backupManager.importJson("{ broken json ...", context)
        assertFalse(corruptResult.success)
        assertTrue(corruptResult.message.contains("inválido", ignoreCase = true))

        // 2. Empty JSON
        val emptyResult = backupManager.importJson("", context)
        assertFalse(emptyResult.success)
        assertTrue(emptyResult.message.contains("vacío", ignoreCase = true))

        db.close()
    }

    @Test
    fun testBackupManagerImportsCsvCatalogWithHierarchicalBoxes() = kotlinx.coroutines.runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = androidx.room.Room.inMemoryDatabaseBuilder(context, com.example.data.local.AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val backupManager = com.example.data.backup.BackupManager(db)

        val csvContent = """
            ID,Nombre,Cantidad,Categoria,Ruta_Caja,Etiquetas,Prestado,Prestado_A,Fecha_Prestamo,Descripcion,Notas
            item_csv_1,"Taladro Percutor",1,Herramientas,"Taller > Estante A > Herramientas Pesadas","taller, eléctrico",SI,"Carlos Gómez",2026-11-10 10:00,"Taladro Bosch 750W","Revisar brocas"
            item_csv_2,"Cinta Aislante",5,Electricidad,"Taller > Estante B","cables, manual",NO,"",,"Cinta negra 20m",""
        """.trimIndent()

        val result = backupManager.importCsv(csvContent)
        assertTrue(result.success)
        assertEquals(2, result.itemsCount)
        assertTrue(result.message.contains("CSV", ignoreCase = true))

        // Verify boxes were created hierarchically
        val boxes = db.boxDao().getAllBoxesSync()
        val boxNames = boxes.map { it.name }.toSet()
        assertTrue(boxNames.contains("Taller"))
        assertTrue(boxNames.contains("Estante A"))
        assertTrue(boxNames.contains("Herramientas Pesadas"))
        assertTrue(boxNames.contains("Estante B"))

        // Verify parent-child relations
        val rootBox = boxes.find { it.name == "Taller" }
        assertNotNull(rootBox)
        assertEquals(null, rootBox?.parentBoxId)

        val estanteA = boxes.find { it.name == "Estante A" }
        assertNotNull(estanteA)
        assertEquals(rootBox?.id, estanteA?.parentBoxId)

        val pesadas = boxes.find { it.name == "Herramientas Pesadas" }
        assertNotNull(pesadas)
        assertEquals(estanteA?.id, pesadas?.parentBoxId)

        // Verify items
        val items = db.itemDao().getAllItemsSync()
        assertEquals(2, items.size)
        val taladro = items.find { it.id == "item_csv_1" }
        assertNotNull(taladro)
        assertEquals("Taladro Percutor", taladro?.name)
        assertEquals(pesadas?.id, taladro?.boxId)
        assertEquals(true, taladro?.isLoaned)
        assertEquals("Carlos Gómez", taladro?.loanedTo)

        // Verify categories
        val categories = db.categoryDao().getAllCategoriesSync()
        val catNames = categories.map { it.name }
        assertTrue(catNames.contains("Herramientas"))
        assertTrue(catNames.contains("Electricidad"))

        db.close()
    }

    @Test
    fun testBackupManagerStreamAutoDetectsCsvAndImportsSuccessfully() = kotlinx.coroutines.runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = androidx.room.Room.inMemoryDatabaseBuilder(context, com.example.data.local.AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val backupManager = com.example.data.backup.BackupManager(db)

        val csvData = """
            Nombre,Cantidad,Categoria,Ruta_Caja
            "Multímetro Digital",2,Electrónica,"Laboratorio > Mesa 1"
        """.trimIndent()

        val inputStream = java.io.ByteArrayInputStream(csvData.toByteArray(Charsets.UTF_8))
        val result = backupManager.importJsonFromStream(context, inputStream)
        assertTrue(result.success)
        assertEquals(1, result.itemsCount)

        val items = db.itemDao().getAllItemsSync()
        assertEquals(1, items.size)
        assertEquals("Multímetro Digital", items[0].name)
        assertEquals(2, items[0].quantity)

        val boxes = db.boxDao().getAllBoxesSync()
        val mesa = boxes.find { it.name == "Mesa 1" }
        assertNotNull(mesa)
        assertEquals(mesa?.id, items[0].boxId)

        db.close()
    }

    @Test
    fun testBackupManagerDoesNotCreateNullZoneForOrphanBoxes() = kotlinx.coroutines.runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = androidx.room.Room.inMemoryDatabaseBuilder(context, com.example.data.local.AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val backupManager = com.example.data.backup.BackupManager(db)

        val jsonWithNullZone = """
            {
              "app": "Inventario de Cajas",
              "version": 3,
              "boxes": [
                {
                  "id": "box_orphan_1",
                  "name": "Caja Sin Zona",
                  "zone": null,
                  "parentBoxId": null
                },
                {
                  "id": "box_orphan_2",
                  "name": "Caja Literal Null",
                  "zone": "null",
                  "parentBoxId": null
                },
                {
                  "id": "box_with_real_zone",
                  "name": "Caja en Taller",
                  "zone": "Taller",
                  "parentBoxId": null
                }
              ],
              "items": []
            }
        """.trimIndent()

        val result = backupManager.importJson(jsonWithNullZone, context)
        assertTrue(result.success)
        assertEquals(3, result.boxesCount)

        val allBoxes = db.boxDao().getAllBoxesSync()
        assertEquals(3, allBoxes.size)

        val orphan1 = allBoxes.find { it.id == "box_orphan_1" }
        assertNotNull(orphan1)
        assertNull(orphan1?.zone)

        val orphan2 = allBoxes.find { it.id == "box_orphan_2" }
        assertNotNull(orphan2)
        assertNull(orphan2?.zone)

        val withZone = allBoxes.find { it.id == "box_with_real_zone" }
        assertNotNull(withZone)
        assertEquals("Taller", withZone?.zone)

        // Ensure no "null" zone entity was created
        val allZones = db.zoneDao().getAllZonesSync()
        assertTrue(allZones.none { it.name.equals("null", ignoreCase = true) })
        assertEquals(1, allZones.size)
        assertEquals("Taller", allZones[0].name)

        db.close()
    }

    @Test
    fun testCuratedIconMapperHasNoDuplicatesAndResolvesAllInventorySymbols() {
        val options = com.example.presentation.components.IconMapper.curatedIconOptions
        val keys = options.map { it.key.lowercase() }
        assertEquals("Icon keys must have zero duplicates", keys.size, keys.distinct().size)

        val vectors = options.map { it.vector }
        assertEquals("Icon vectors must have zero duplicates", vectors.size, vectors.distinct().size)

        // Ensure sports/leisure/health icons are excluded from selector
        assertFalse(keys.contains("hiking"))
        assertFalse(keys.contains("medical_services"))
        assertFalse(keys.contains("sports_soccer"))

        val requiredKeys = listOf(
            "build", "hardware", "bolt", "construction", "settings", "tune", "precision_manufacturing",
            "memory", "cable", "devices", "smartphone", "router", "power", "headphones", "speaker",
            "description", "article", "folder", "folder_special", "receipt_long", "badge", "menu_book", "book",
            "home", "checkroom", "kitchen", "microwave", "inventory_2", "package_2", "lightbulb", "cleaning_services"
        )
        requiredKeys.forEach { key ->
            assertTrue("Missing required icon key: $key", keys.contains(key))
            val resolved = com.example.presentation.components.IconMapper.getCategoryIcon(key)
            assertNotNull(resolved)
        }
    }

    @Test
    fun testTagUtilsNormalizationAntiDuplicateAndDynamicSuggestions() {
        // Normalization: trims & collapses internal spaces
        assertEquals("Cables HDMI", com.example.domain.util.TagUtils.normalizeTag("   Cables   HDMI  "))

        // Case-insensitive deduplication on parse & add
        val parsed = com.example.domain.util.TagUtils.parseTags("  cables , Cables,  HDMI ,  hdmi  ,   Audio   Pro ")
        assertEquals(listOf("cables", "HDMI", "Audio Pro"), parsed)

        val afterAddDuplicate = com.example.domain.util.TagUtils.addTag(parsed, "CABLES")
        assertEquals(parsed, afterAddDuplicate)

        val afterAddNew = com.example.domain.util.TagUtils.addTag(parsed, "  Video   4K ")
        assertEquals(listOf("cables", "HDMI", "Audio Pro", "Video 4K"), afterAddNew)

        val afterRemove = com.example.domain.util.TagUtils.removeTag(afterAddNew, "hdmi")
        assertEquals(listOf("cables", "Audio Pro", "Video 4K"), afterRemove)

        // Dynamic suggestions fallback when no tags exist
        val fallback = com.example.domain.util.TagUtils.computeSuggestedTags(emptyList())
        assertEquals(com.example.domain.util.TagUtils.DEFAULT_FALLBACK_TAGS, fallback)

        // Dynamic suggestions sorted by usage frequency
        val items = listOf(
            ItemEntity("1", "A", boxId = "b1", tags = "Taller, Eléctrico"),
            ItemEntity("2", "B", boxId = "b1", tags = "Taller, Manual"),
            ItemEntity("3", "C", boxId = "b1", tags = "Eléctrico")
        )
        val stats = com.example.domain.util.TagUtils.computeTagStats(items)
        assertEquals(3, stats.size)
        assertEquals("Eléctrico", stats[0].name)
        assertEquals(2, stats[0].itemCount)
        assertEquals("Taller", stats[1].name)
        assertEquals(2, stats[1].itemCount)
        assertEquals("Manual", stats[2].name)
        assertEquals(1, stats[2].itemCount)
    }

    @Test
    fun testRepositoryAtomicBulkRenameMergeAndDeleteTags() = kotlinx.coroutines.runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = androidx.room.Room.inMemoryDatabaseBuilder(context, com.example.data.local.AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val repo = com.example.data.repository.InventoryRepository(db)

        db.boxDao().insertBox(BoxEntity(id = "box_1", name = "Caja Test"))
        db.itemDao().insertItems(
            listOf(
                ItemEntity(id = "i1", name = "Cable A", boxId = "box_1", tags = "cables, HDMI"),
                ItemEntity(id = "i2", name = "Cable B", boxId = "box_1", tags = "Cables, Cableado"),
                ItemEntity(id = "i3", name = "Martillo", boxId = "box_1", tags = "Taller")
            )
        )

        // 1. Bulk rename "cables" -> "Cableado" (should merge without duplicate "Cableado" on i2)
        val renameResult = repo.renameTagGlobally("cables", "  Cableado  ")
        assertTrue(renameResult.isSuccess)
        assertEquals(2, renameResult.getOrNull())

        val i1AfterRename = db.itemDao().getItemById("i1")!!
        val i2AfterRename = db.itemDao().getItemById("i2")!!
        val i3AfterRename = db.itemDao().getItemById("i3")!!

        assertEquals("Cableado, HDMI", i1AfterRename.tags)
        assertEquals("Cableado", i2AfterRename.tags)
        assertEquals("Taller", i3AfterRename.tags)

        // 2. Bulk delete "Cableado" (items must remain in DB, only the tag is removed)
        val deleteResult = repo.deleteTagGlobally("cableado")
        assertTrue(deleteResult.isSuccess)
        assertEquals(2, deleteResult.getOrNull())

        val allItemsAfterDelete = db.itemDao().getAllItemsSync()
        assertEquals(3, allItemsAfterDelete.size)
        assertEquals("HDMI", db.itemDao().getItemById("i1")!!.tags)
        assertEquals("", db.itemDao().getItemById("i2")!!.tags)
        assertEquals("Taller", db.itemDao().getItemById("i3")!!.tags)

        db.close()
    }

    @Test
    fun testRepositorySortsBoxesAndItemsByCreatedDateNameAndMostRecent() = kotlinx.coroutines.runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = androidx.room.Room.inMemoryDatabaseBuilder(context, com.example.data.local.AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val repo = com.example.data.repository.InventoryRepository(db)

        // Insert root boxes with intentionally non-alphabetical creation timestamps
        val boxZetaOldest = BoxEntity(id = "b_zeta", name = "Zeta Caja", createdAt = 1_000L, zone = "Zona 1")
        val boxAlfaMiddle = BoxEntity(id = "b_alfa", name = "alfa Caja", createdAt = 2_000L, zone = "Zona 1")
        val boxBetaNewest = BoxEntity(id = "b_beta", name = "Beta Caja", createdAt = 3_000L, zone = "Zona 2")
        db.boxDao().insertBoxes(listOf(boxZetaOldest, boxAlfaMiddle, boxBetaNewest))

        // Insert child boxes inside b_alfa
        val childZ = BoxEntity(id = "c_z", name = "Zeta Sub", parentBoxId = "b_alfa", createdAt = 1_000L)
        val childA = BoxEntity(id = "c_a", name = "Alfa Sub", parentBoxId = "b_alfa", createdAt = 3_000L)
        val childM = BoxEntity(id = "c_m", name = "Medio Sub", parentBoxId = "b_alfa", createdAt = 2_000L)
        db.boxDao().insertBoxes(listOf(childZ, childA, childM))

        // Insert items inside b_alfa
        val itemZ = ItemEntity(id = "it_z", name = "Zapatillas", boxId = "b_alfa", createdAt = 1_000L)
        val itemA = ItemEntity(id = "it_a", name = "auriculares", boxId = "b_alfa", createdAt = 2_000L)
        val itemM = ItemEntity(id = "it_m", name = "Martillo", boxId = "b_alfa", createdAt = 3_000L)
        db.itemDao().insertItems(listOf(itemZ, itemA, itemM))

        // 1. Root boxes sorting
        val rootByCreated = repo.getRootBoxesWithCounts(com.example.domain.model.InventorySortOption.CREATED_DATE).first()
        assertEquals(listOf("b_zeta", "b_alfa", "b_beta"), rootByCreated.map { it.box.id })

        val rootByName = repo.getRootBoxesWithCounts(com.example.domain.model.InventorySortOption.NAME_ASC).first()
        assertEquals(listOf("b_alfa", "b_beta", "b_zeta"), rootByName.map { it.box.id })

        val rootByRecent = repo.getRootBoxesWithCounts(com.example.domain.model.InventorySortOption.MOST_RECENT).first()
        assertEquals(listOf("b_beta", "b_alfa", "b_zeta"), rootByRecent.map { it.box.id })

        // 2. Child boxes sorting
        val childByCreated = repo.getChildBoxesWithCounts("b_alfa", com.example.domain.model.InventorySortOption.CREATED_DATE).first()
        assertEquals(listOf("c_z", "c_m", "c_a"), childByCreated.map { it.box.id })

        val childByName = repo.getChildBoxesWithCounts("b_alfa", com.example.domain.model.InventorySortOption.NAME_ASC).first()
        assertEquals(listOf("c_a", "c_m", "c_z"), childByName.map { it.box.id })

        val childByRecent = repo.getChildBoxesWithCounts("b_alfa", com.example.domain.model.InventorySortOption.MOST_RECENT).first()
        assertEquals(listOf("c_a", "c_m", "c_z"), childByRecent.map { it.box.id })

        // 3. Items in box sorting
        val itemsByCreated = repo.getItemsInBox("b_alfa", com.example.domain.model.InventorySortOption.CREATED_DATE).first()
        assertEquals(listOf("it_z", "it_a", "it_m"), itemsByCreated.map { it.id })

        val itemsByName = repo.getItemsInBox("b_alfa", com.example.domain.model.InventorySortOption.NAME_ASC).first()
        assertEquals(listOf("it_a", "it_m", "it_z"), itemsByName.map { it.id })

        val itemsByRecent = repo.getItemsInBox("b_alfa", com.example.domain.model.InventorySortOption.MOST_RECENT).first()
        assertEquals(listOf("it_m", "it_a", "it_z"), itemsByRecent.map { it.id })

        // 4. Global items search sorting
        val allByRecent = repo.searchItems("", sortOption = com.example.domain.model.InventorySortOption.MOST_RECENT).first()
        assertEquals(listOf("it_m", "it_a", "it_z"), allByRecent.map { it.id })

        db.close()
    }

    @Test
    fun testSemanticBoxColorPaletteAndPersistence() = kotlinx.coroutines.runBlocking {
        val colors = com.example.presentation.components.SEMANTIC_BOX_COLORS
        assertTrue(colors.size >= 8)
        assertEquals(colors.size, colors.map { it.hex.uppercase() }.distinct().size)
        colors.forEach {
            assertTrue(it.colorName.isNotBlank())
            assertTrue(it.meaning.isNotBlank())
            assertTrue(it.shortBadge.isNotBlank())
        }

        // Known semantic meanings
        val purple = com.example.presentation.components.resolveSemanticBoxColor("#8B5CF6")
        assertEquals("Púrpura", purple.colorName)
        assertEquals("Creativo", purple.meaning)
        assertEquals("Púrpura · Creativo", purple.headerDisplayLabel)

        val legacyPurple = com.example.presentation.components.resolveSemanticBoxColor("#a855f7")
        assertEquals("Púrpura", legacyPurple.colorName)
        assertEquals("Creativo", legacyPurple.meaning)

        val fallback = com.example.presentation.components.resolveSemanticBoxColor("#123456")
        assertEquals("Personalizado", fallback.colorName)

        // Room persistence of selected semantic colorHex
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = androidx.room.Room.inMemoryDatabaseBuilder(context, com.example.data.local.AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val box = BoxEntity(id = "box_sem", name = "Cables Estudio", colorHex = "#3B82F6", zone = "Estudio")
        db.boxDao().insertBox(box)
        val loaded = db.boxDao().getBoxById("box_sem")
        assertNotNull(loaded)
        assertEquals("#3B82F6", loaded?.colorHex)
        assertEquals("Tecnología", com.example.presentation.components.resolveSemanticBoxColor(loaded?.colorHex).meaning)
        db.close()
    }

    @Test
    fun testSemanticColorAutoScrollHelpers() {
        // Not in visibleItemsInfo -> not visible
        assertFalse(
            com.example.presentation.components.isColorSwatchFullyVisible(
                itemOffset = null,
                itemSize = null,
                viewportEndOffset = 300,
                afterContentPadding = 10
            )
        )

        // Partially clipped on the left (offset < 0) -> not visible
        assertFalse(
            com.example.presentation.components.isColorSwatchFullyVisible(
                itemOffset = -12,
                itemSize = 48,
                viewportEndOffset = 300,
                afterContentPadding = 10
            )
        )

        // Partially clipped on the right (48dp item starting at 260, safeEnd = 290) -> not visible
        assertFalse(
            com.example.presentation.components.isColorSwatchFullyVisible(
                itemOffset = 260,
                itemSize = 48,
                viewportEndOffset = 300,
                afterContentPadding = 10
            )
        )

        // Completely within visible safe viewport -> visible
        assertTrue(
            com.example.presentation.components.isColorSwatchFullyVisible(
                itemOffset = 60,
                itemSize = 48,
                viewportEndOffset = 300,
                afterContentPadding = 10
            )
        )

        // Centering target calculation: viewport=260, item=48, stride=60 -> (260-48)/2 / 60 = 1 item before
        assertEquals(
            7,
            com.example.presentation.components.computeTargetScrollIndexForSwatch(
                selectedIndex = 8,
                totalCount = 10,
                viewportWidth = 260,
                itemSize = 48,
                itemStride = 60
            )
        )
        assertEquals(
            0,
            com.example.presentation.components.computeTargetScrollIndexForSwatch(
                selectedIndex = 0,
                totalCount = 10,
                viewportWidth = 260,
                itemSize = 48,
                itemStride = 60
            )
        )
    }

    @Test
    fun testBoxIconCatalogPersistenceAndMigration(): Unit = kotlinx.coroutines.runBlocking {
        // 1. Verify 6 primary + 6 additional box icons without duplicates
        val primary = com.example.presentation.components.IconMapper.primaryBoxIcons
        val additional = com.example.presentation.components.IconMapper.additionalBoxIcons
        assertEquals(6, primary.size)
        assertEquals(6, additional.size)
        assertEquals("inventory_2", primary.first().key)

        val allKeys = (primary + additional).map { it.key }
        assertEquals(12, allKeys.distinct().size)
        allKeys.forEach { key ->
            assertNotNull(com.example.presentation.components.IconMapper.getBoxIcon(key))
        }
        // Fallback resolves cleanly to standard inventory_2 icon
        assertEquals(
            com.example.presentation.components.IconMapper.getBoxIcon("inventory_2"),
            com.example.presentation.components.IconMapper.getBoxIcon("unknown_icon")
        )

        // 2. Verify Room persistence + BackupManager export/import roundtrip
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = androidx.room.Room.inMemoryDatabaseBuilder(context, com.example.data.local.AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val repo = com.example.data.repository.InventoryRepository(db)
        val createdId = repo.createBox(
            name = "Caja Audio",
            description = "Micrófonos",
            parentBoxId = null,
            primaryPhotoUri = null,
            colorHex = "#3B82F6",
            zone = "Estudio",
            iconName = "headphones"
        )
        val loaded = db.boxDao().getBoxById(createdId)
        assertNotNull(loaded)
        assertEquals("headphones", loaded?.iconName)

        val backupManager = com.example.data.backup.BackupManager(db)
        val exportedJson = backupManager.exportJson(context)
        db.boxDao().deleteAllBoxes()
        val importResult = backupManager.importJson(exportedJson, context)
        assertTrue(importResult.success)
        val restored = db.boxDao().getBoxById(createdId)
        assertEquals("headphones", restored?.iconName)
        db.close()

        // 3. Verify MIGRATION_5_6 adds icon_name column without losing existing rows
        val dbFile = context.getDatabasePath("migration_test_5_6.db")
        if (dbFile.exists()) dbFile.delete()
        val rawSqlite = android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        rawSqlite.execSQL(
            """
            CREATE TABLE IF NOT EXISTS boxes (
                id TEXT NOT NULL PRIMARY KEY,
                name TEXT NOT NULL,
                description TEXT,
                parent_box_id TEXT,
                primary_photo_uri TEXT,
                color_hex TEXT NOT NULL,
                zone TEXT,
                sort_order INTEGER NOT NULL,
                created_at INTEGER NOT NULL,
                FOREIGN KEY(parent_box_id) REFERENCES boxes(id) ON DELETE CASCADE
            )
            """.trimIndent()
        )
        rawSqlite.execSQL("CREATE INDEX IF NOT EXISTS index_boxes_parent_box_id ON boxes(parent_box_id)")
        rawSqlite.execSQL("CREATE INDEX IF NOT EXISTS index_boxes_name ON boxes(name)")
        rawSqlite.execSQL("CREATE INDEX IF NOT EXISTS index_boxes_zone ON boxes(zone)")
        rawSqlite.execSQL(
            """
            CREATE TABLE IF NOT EXISTS categories (
                id TEXT NOT NULL PRIMARY KEY,
                name TEXT NOT NULL,
                icon_name TEXT NOT NULL,
                color_hex TEXT NOT NULL
            )
            """.trimIndent()
        )
        rawSqlite.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_categories_name ON categories(name)")
        rawSqlite.execSQL(
            """
            CREATE TABLE IF NOT EXISTS items (
                id TEXT NOT NULL PRIMARY KEY,
                name TEXT NOT NULL,
                description TEXT,
                box_id TEXT NOT NULL,
                category_id TEXT,
                primary_photo_uri TEXT,
                quantity INTEGER NOT NULL,
                tags TEXT NOT NULL,
                is_loaned INTEGER NOT NULL,
                loaned_to TEXT,
                loaned_at INTEGER,
                notes TEXT,
                created_at INTEGER NOT NULL,
                FOREIGN KEY(box_id) REFERENCES boxes(id) ON DELETE CASCADE,
                FOREIGN KEY(category_id) REFERENCES categories(id) ON DELETE SET NULL
            )
            """.trimIndent()
        )
        rawSqlite.execSQL("CREATE INDEX IF NOT EXISTS index_items_box_id ON items(box_id)")
        rawSqlite.execSQL("CREATE INDEX IF NOT EXISTS index_items_category_id ON items(category_id)")
        rawSqlite.execSQL("CREATE INDEX IF NOT EXISTS index_items_name ON items(name)")
        rawSqlite.execSQL("CREATE INDEX IF NOT EXISTS index_items_is_loaned ON items(is_loaned)")
        rawSqlite.execSQL(
            """
            CREATE TABLE IF NOT EXISTS search_history (
                `query` TEXT NOT NULL PRIMARY KEY,
                timestamp INTEGER NOT NULL
            )
            """.trimIndent()
        )
        rawSqlite.execSQL(
            """
            CREATE TABLE IF NOT EXISTS zones (
                name TEXT NOT NULL PRIMARY KEY,
                color_hex TEXT NOT NULL,
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        rawSqlite.execSQL(
            "INSERT INTO boxes (id, name, description, parent_box_id, primary_photo_uri, color_hex, zone, sort_order, created_at) " +
                "VALUES ('old_box_1', 'Caja Legacy', 'Desc', NULL, NULL, '#F59E0B', 'Taller', 0, 1000)"
        )
        rawSqlite.version = 5
        rawSqlite.close()

        val migratedDb = androidx.room.Room.databaseBuilder(
            context,
            com.example.data.local.AppDatabase::class.java,
            "migration_test_5_6.db"
        )
            .addMigrations(
                com.example.data.local.AppDatabase.MIGRATION_5_6,
                com.example.data.local.AppDatabase.MIGRATION_6_7,
                com.example.data.local.AppDatabase.MIGRATION_7_8,
                com.example.data.local.AppDatabase.MIGRATION_8_9
            )
            .allowMainThreadQueries()
            .build()
        val migratedBox = migratedDb.boxDao().getBoxById("old_box_1")
        assertNotNull(migratedBox)
        assertEquals("Caja Legacy", migratedBox?.name)
        assertEquals("inventory_2", migratedBox?.iconName)
        assertFalse(migratedBox?.isFragile ?: true)
        migratedDb.close()
        dbFile.delete()
        Unit
    }

    @Test
    fun testFragileBoxPersistenceBackupAndMigration6To7(): Unit = kotlinx.coroutines.runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = androidx.room.Room.inMemoryDatabaseBuilder(context, com.example.data.local.AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val repo = com.example.data.repository.InventoryRepository(db)

        // 1. Default isFragile == false, explicit isFragile == true
        val normalId = repo.createBox(
            name = "Caja Libros",
            description = "Novelas",
            parentBoxId = null,
            primaryPhotoUri = null,
            colorHex = "#10B981",
            zone = "Estudio"
        )
        val fragileId = repo.createBox(
            name = "Cristalería",
            description = "Copas de vino",
            parentBoxId = null,
            primaryPhotoUri = null,
            colorHex = "#EF4444",
            zone = "Cocina",
            iconName = "inventory_2",
            isFragile = true
        )

        val normalBox = db.boxDao().getBoxById(normalId)
        val fragileBox = db.boxDao().getBoxById(fragileId)
        assertNotNull(normalBox)
        assertNotNull(fragileBox)
        assertFalse(normalBox!!.isFragile)
        assertTrue(fragileBox!!.isFragile)

        // Update toggling fragile on and off
        repo.updateBox(normalBox.copy(isFragile = true))
        assertTrue(db.boxDao().getBoxById(normalId)!!.isFragile)
        repo.updateBox(normalBox.copy(isFragile = false))
        assertFalse(db.boxDao().getBoxById(normalId)!!.isFragile)

        // 2. BackupManager JSON export / import roundtrip preserves isFragile
        val backupManager = com.example.data.backup.BackupManager(db)
        val exportedJson = backupManager.exportJson(context)
        db.boxDao().deleteAllBoxes()
        val importResult = backupManager.importJson(exportedJson, context)
        assertTrue(importResult.success)
        assertFalse(db.boxDao().getBoxById(normalId)!!.isFragile)
        assertTrue(db.boxDao().getBoxById(fragileId)!!.isFragile)
        db.close()

        // 3. Verify MIGRATION_6_7 adds is_fragile column without losing existing v6 rows
        val dbFile = context.getDatabasePath("migration_test_6_7.db")
        if (dbFile.exists()) dbFile.delete()
        val rawSqlite = android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        rawSqlite.execSQL(
            """
            CREATE TABLE IF NOT EXISTS boxes (
                id TEXT NOT NULL PRIMARY KEY,
                name TEXT NOT NULL,
                description TEXT,
                parent_box_id TEXT,
                primary_photo_uri TEXT,
                color_hex TEXT NOT NULL,
                icon_name TEXT NOT NULL DEFAULT 'inventory_2',
                zone TEXT,
                sort_order INTEGER NOT NULL,
                created_at INTEGER NOT NULL,
                FOREIGN KEY(parent_box_id) REFERENCES boxes(id) ON DELETE CASCADE
            )
            """.trimIndent()
        )
        rawSqlite.execSQL("CREATE INDEX IF NOT EXISTS index_boxes_parent_box_id ON boxes(parent_box_id)")
        rawSqlite.execSQL("CREATE INDEX IF NOT EXISTS index_boxes_name ON boxes(name)")
        rawSqlite.execSQL("CREATE INDEX IF NOT EXISTS index_boxes_zone ON boxes(zone)")
        rawSqlite.execSQL(
            """
            CREATE TABLE IF NOT EXISTS categories (
                id TEXT NOT NULL PRIMARY KEY,
                name TEXT NOT NULL,
                icon_name TEXT NOT NULL,
                color_hex TEXT NOT NULL
            )
            """.trimIndent()
        )
        rawSqlite.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_categories_name ON categories(name)")
        rawSqlite.execSQL(
            """
            CREATE TABLE IF NOT EXISTS items (
                id TEXT NOT NULL PRIMARY KEY,
                name TEXT NOT NULL,
                description TEXT,
                box_id TEXT NOT NULL,
                category_id TEXT,
                primary_photo_uri TEXT,
                quantity INTEGER NOT NULL,
                tags TEXT NOT NULL,
                is_loaned INTEGER NOT NULL,
                loaned_to TEXT,
                loaned_at INTEGER,
                notes TEXT,
                created_at INTEGER NOT NULL,
                FOREIGN KEY(box_id) REFERENCES boxes(id) ON DELETE CASCADE,
                FOREIGN KEY(category_id) REFERENCES categories(id) ON DELETE SET NULL
            )
            """.trimIndent()
        )
        rawSqlite.execSQL("CREATE INDEX IF NOT EXISTS index_items_box_id ON items(box_id)")
        rawSqlite.execSQL("CREATE INDEX IF NOT EXISTS index_items_category_id ON items(category_id)")
        rawSqlite.execSQL("CREATE INDEX IF NOT EXISTS index_items_name ON items(name)")
        rawSqlite.execSQL("CREATE INDEX IF NOT EXISTS index_items_is_loaned ON items(is_loaned)")
        rawSqlite.execSQL(
            """
            CREATE TABLE IF NOT EXISTS search_history (
                `query` TEXT NOT NULL PRIMARY KEY,
                timestamp INTEGER NOT NULL
            )
            """.trimIndent()
        )
        rawSqlite.execSQL(
            """
            CREATE TABLE IF NOT EXISTS zones (
                name TEXT NOT NULL PRIMARY KEY,
                color_hex TEXT NOT NULL,
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        rawSqlite.execSQL(
            "INSERT INTO boxes (id, name, description, parent_box_id, primary_photo_uri, color_hex, icon_name, zone, sort_order, created_at) " +
                "VALUES ('v6_box_1', 'Caja v6', 'Desc v6', NULL, NULL, '#3B82F6', 'build', 'Taller', 0, 2000)"
        )
        rawSqlite.version = 6
        rawSqlite.close()

        val migratedDb = androidx.room.Room.databaseBuilder(
            context,
            com.example.data.local.AppDatabase::class.java,
            "migration_test_6_7.db"
        )
            .addMigrations(
                com.example.data.local.AppDatabase.MIGRATION_6_7,
                com.example.data.local.AppDatabase.MIGRATION_7_8,
                com.example.data.local.AppDatabase.MIGRATION_8_9
            )
            .allowMainThreadQueries()
            .build()
        val migratedBox = migratedDb.boxDao().getBoxById("v6_box_1")
        assertNotNull(migratedBox)
        assertEquals("Caja v6", migratedBox?.name)
        assertEquals("build", migratedBox?.iconName)
        assertFalse(migratedBox?.isFragile ?: true)
        migratedDb.close()
        dbFile.delete()
        Unit
    }

    @Test
    fun testBoxGridCardBadgeIconMappingAndContrast() {
        // 1. All 12 box icons resolve directly with concise shortLabel and matching vector
        val expectedLabels = mapOf(
            "inventory_2" to "Estándar",
            "build" to "Taller",
            "memory" to "Electrónica",
            "cable" to "Cables",
            "folder" to "Documentos",
            "home" to "Hogar",
            "headphones" to "Audio",
            "lightbulb" to "Iluminación",
            "cleaning_services" to "Limpieza",
            "menu_book" to "Manuales",
            "description" to "Oficina",
            "package_2" to "Miscelánea"
        )
        expectedLabels.forEach { (key, expectedShort) ->
            val resolved = com.example.presentation.components.IconMapper.getBoxIconOption(key)
            assertEquals(expectedShort, resolved.shortLabel)
            assertEquals(com.example.presentation.components.IconMapper.getBoxIcon(key), resolved.vector)
        }

        // 2. Null, blank, and unknown iconName safely fall back to Estándar / Caja
        listOf(null, "", "   ", "nonexistent_icon_xyz").forEach { invalidKey ->
            val fallback = com.example.presentation.components.IconMapper.getBoxIconOption(invalidKey)
            assertEquals("inventory_2", fallback.key)
            assertEquals("Estándar", fallback.shortLabel)
            assertEquals("Estándar / Caja", fallback.label)
        }

        // 3. Semantic color fallback for blank/invalid hex + contrast color computation
        val defaultAmber = com.example.presentation.components.parseColorSafe("")
        assertEquals(androidx.compose.ui.graphics.Color(0xFFF59E0B), defaultAmber)
        assertEquals(
            androidx.compose.ui.graphics.Color(0xFF14100D),
            com.example.presentation.components.computeContrastingBadgeContentColor(defaultAmber)
        )
        assertEquals(
            androidx.compose.ui.graphics.Color(0xFF14100D),
            com.example.presentation.components.computeContrastingBadgeContentColor(
                androidx.compose.ui.graphics.Color(0xFFFFB77C)
            )
        )
        assertEquals(
            androidx.compose.ui.graphics.Color.White,
            com.example.presentation.components.computeContrastingBadgeContentColor(
                androidx.compose.ui.graphics.Color(0xFF64748B)
            )
        )
        assertEquals(
            androidx.compose.ui.graphics.Color.White,
            com.example.presentation.components.computeContrastingBadgeContentColor(
                androidx.compose.ui.graphics.Color(0xFF6366F1)
            )
        )
        assertEquals(
            androidx.compose.ui.graphics.Color.White,
            com.example.presentation.components.computeContrastingBadgeContentColor(
                androidx.compose.ui.graphics.Color(0xFF181512)
            )
        )
    }

    @Test
    fun testReactiveCurrentBoxAndBreadcrumbsReflectIconAndColorUpdates(): Unit = kotlinx.coroutines.runBlocking {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val db = com.example.data.local.AppDatabase.getDatabase(app)

        val parentBox = BoxEntity(
            id = "reactive_parent",
            name = "Estantería Taller",
            parentBoxId = null,
            colorHex = "#F59E0B",
            iconName = "build",
            zone = "Taller"
        )
        val childBox = BoxEntity(
            id = "reactive_child",
            name = "Subcaja Cables",
            parentBoxId = "reactive_parent",
            colorHex = "#3B82F6",
            iconName = "cable",
            zone = "Taller"
        )
        db.boxDao().insertBoxes(listOf(parentBox, childBox))

        val vm = com.example.presentation.InventoryViewModel(app)
        var attempts = 0
        while (
            (!vm.allBoxes.value.any { it.id == "reactive_parent" } ||
                !vm.allBoxes.value.any { it.id == "reactive_child" }) &&
            attempts < 80
        ) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            kotlinx.coroutines.delay(25)
            attempts++
        }
        assertTrue(vm.allBoxes.value.any { it.id == "reactive_parent" })
        assertTrue(vm.allBoxes.value.any { it.id == "reactive_child" })

        vm.openBox("reactive_child")
        attempts = 0
        while (vm.breadcrumbs.value.size < 2 && attempts < 80) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            kotlinx.coroutines.delay(25)
            attempts++
        }

        assertEquals("reactive_child", vm.currentBox.value?.id)
        assertEquals("cable", vm.currentBox.value?.iconName)
        assertEquals("#3B82F6", vm.currentBox.value?.colorHex)
        assertEquals(listOf("reactive_parent", "reactive_child"), vm.breadcrumbs.value.map { it.id })
        assertEquals(listOf("build", "cable"), vm.breadcrumbs.value.map { it.iconName })

        // Edit parent and child iconName + colorHex directly in Room; reactive flows must update live
        db.boxDao().updateBox(parentBox.copy(iconName = "memory", colorHex = "#8B5CF6"))
        db.boxDao().updateBox(childBox.copy(iconName = "headphones", colorHex = "#10B981"))

        attempts = 0
        while (
            (vm.currentBox.value?.iconName != "headphones" ||
                vm.breadcrumbs.value.firstOrNull()?.iconName != "memory") &&
            attempts < 80
        ) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            kotlinx.coroutines.delay(25)
            attempts++
        }

        assertEquals("headphones", vm.currentBox.value?.iconName)
        assertEquals("#10B981", vm.currentBox.value?.colorHex)
        assertEquals(listOf("memory", "headphones"), vm.breadcrumbs.value.map { it.iconName })
        assertEquals(listOf("#8B5CF6", "#10B981"), vm.breadcrumbs.value.map { it.colorHex })

        // Verify navigateBack steps up to parent
        assertTrue(vm.navigateBack())
        attempts = 0
        while (vm.currentBox.value?.id != "reactive_parent" && attempts < 80) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            kotlinx.coroutines.delay(25)
            attempts++
        }
        assertEquals(listOf("reactive_parent"), vm.breadcrumbs.value.map { it.id })

        db.boxDao().deleteBoxById("reactive_child")
        db.boxDao().deleteBoxById("reactive_parent")
        Unit
    }

    @Test
    fun testUnifiedViewAndGroupingPreferencesPersistenceAndLegacyMapping() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val prefs = app.getSharedPreferences("inventory_user_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        // 1. Verify legacy string mapping via BoxDisplayFormat.fromStored
        assertEquals(
            com.example.domain.model.BoxDisplayFormat.CUADRICULA,
            com.example.domain.model.BoxDisplayFormat.fromStored("Portadas")
        )
        assertEquals(
            com.example.domain.model.BoxDisplayFormat.CUADRICULA,
            com.example.domain.model.BoxDisplayFormat.fromStored("Mosaico")
        )
        assertEquals(
            com.example.domain.model.BoxDisplayFormat.LISTA_DENSA,
            com.example.domain.model.BoxDisplayFormat.fromStored("Densa")
        )
        assertEquals(
            com.example.domain.model.BoxDisplayFormat.LISTA_DENSA,
            com.example.domain.model.BoxDisplayFormat.fromStored("Lista Densa")
        )
        assertEquals(
            com.example.domain.model.BoxDisplayFormat.DOSSIER,
            com.example.domain.model.BoxDisplayFormat.fromStored("Dossier Visual")
        )

        // 2. Verify defaults and mutations on first ViewModel instance
        val vm1 = com.example.presentation.InventoryViewModel(app)
        assertEquals(com.example.domain.model.BoxGroupingMode.POR_ZONAS, vm1.groupingMode.value)
        assertEquals(com.example.domain.model.BoxDisplayFormat.CUADRICULA, vm1.displayFormat.value)
        assertEquals(2, vm1.gridColumns.value)
        assertTrue(vm1.isGridView.value)

        vm1.setGroupingMode(com.example.domain.model.BoxGroupingMode.TODAS_LAS_CAJAS)
        vm1.setDisplayFormat(com.example.domain.model.BoxDisplayFormat.DOSSIER)
        vm1.setGridColumns(3)

        assertEquals(com.example.domain.model.BoxGroupingMode.TODAS_LAS_CAJAS, vm1.groupingMode.value)
        assertEquals(com.example.domain.model.BoxDisplayFormat.DOSSIER, vm1.displayFormat.value)
        assertEquals("Dossier", vm1.boxViewMode.value)
        assertEquals(3, vm1.gridColumns.value)

        // 3. Re-instantiate ViewModel and verify SharedPreferences persistence
        val vm2 = com.example.presentation.InventoryViewModel(app)
        assertEquals(com.example.domain.model.BoxGroupingMode.TODAS_LAS_CAJAS, vm2.groupingMode.value)
        assertEquals(com.example.domain.model.BoxDisplayFormat.DOSSIER, vm2.displayFormat.value)
        assertEquals(3, vm2.gridColumns.value)

        // 4. Verify gridColumns clamps invalid numbers and toggleViewMode cycles cleanly
        vm2.setGridColumns(99)
        assertEquals(2, vm2.gridColumns.value)
        vm2.toggleViewMode() // DOSSIER -> CUADRICULA
        assertEquals(com.example.domain.model.BoxDisplayFormat.CUADRICULA, vm2.displayFormat.value)
        vm2.toggleViewMode() // CUADRICULA -> LISTA_DENSA
        assertEquals(com.example.domain.model.BoxDisplayFormat.LISTA_DENSA, vm2.displayFormat.value)
        assertFalse(vm2.isGridView.value)

        // 5. Verify legacy setBoxViewMode bridge syncs displayFormat
        vm2.setBoxViewMode("Portadas")
        assertEquals(com.example.domain.model.BoxDisplayFormat.CUADRICULA, vm2.displayFormat.value)

        // 6. Verify groupingMode and sortOption remain decoupled
        vm2.setSortOption(com.example.domain.model.InventorySortOption.CREATED_DATE)
        vm2.setGroupingMode(com.example.domain.model.BoxGroupingMode.POR_ZONAS)
        assertEquals(com.example.domain.model.InventorySortOption.CREATED_DATE, vm2.sortOption.value)
        vm2.setGroupingMode(com.example.domain.model.BoxGroupingMode.TODAS_LAS_CAJAS)
        assertEquals(com.example.domain.model.InventorySortOption.CREATED_DATE, vm2.sortOption.value)
    }

    @Test
    fun testLoanedCountsByBoxTracksActiveLoansReactively(): Unit = kotlinx.coroutines.runBlocking {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val db = com.example.data.local.AppDatabase.getDatabase(app)

        val box = BoxEntity(
            id = "loan_count_box",
            name = "Caja Préstamos Test",
            zone = "Trastero"
        )
        val item1 = ItemEntity(
            id = "loan_item_1",
            name = "Multímetro",
            boxId = box.id,
            isLoaned = true,
            loanedTo = "Lucía"
        )
        val item2 = ItemEntity(
            id = "loan_item_2",
            name = "Soldador",
            boxId = box.id,
            isLoaned = false
        )
        db.boxDao().insertBox(box)
        db.itemDao().insertItems(listOf(item1, item2))

        val vm = com.example.presentation.InventoryViewModel(app)
        val collectorJob = launch(kotlinx.coroutines.Dispatchers.Unconfined) {
            vm.loanedCountsByBox.collect {}
        }
        try {
            var attempts = 0
            while ((vm.loanedCountsByBox.value[box.id] ?: 0) != 1 && attempts < 80) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                kotlinx.coroutines.delay(25)
                attempts++
            }
            assertEquals(1, vm.loanedCountsByBox.value[box.id])

            // Loan second item -> count becomes 2
            db.itemDao().updateItem(item2.copy(isLoaned = true, loanedTo = "Marcos"))
            attempts = 0
            while ((vm.loanedCountsByBox.value[box.id] ?: 0) != 2 && attempts < 80) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                kotlinx.coroutines.delay(25)
                attempts++
            }
            assertEquals(2, vm.loanedCountsByBox.value[box.id])

            // Return both items -> count becomes 0 / absent
            vm.returnItem(item1.copy(isLoaned = true, loanedTo = "Lucía"))
            vm.returnItem(item2.copy(isLoaned = true, loanedTo = "Marcos"))
            attempts = 0
            while ((vm.loanedCountsByBox.value[box.id] ?: 0) != 0 && attempts < 80) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                kotlinx.coroutines.delay(25)
                attempts++
            }
            assertEquals(0, vm.loanedCountsByBox.value[box.id] ?: 0)
        } finally {
            collectorJob.cancel()
            db.itemDao().deleteItemById(item1.id)
            db.itemDao().deleteItemById(item2.id)
            db.boxDao().deleteBoxById(box.id)
        }
        Unit
    }

    @Test
    fun testQuickSearchVsAdvancedSearchModeToggleAndCleanReset() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val vm = com.example.presentation.InventoryViewModel(app)

        // Initial closed state
        assertFalse(vm.isSearchOverlayOpen.value)
        assertFalse(vm.isAdvancedFiltersExpanded.value)

        // 1. Botón Buscar (lupa azul) -> abre modo rápido con filtros avanzados colapsados
        vm.openQuickSearch()
        assertTrue(vm.isSearchOverlayOpen.value)
        assertFalse(vm.isAdvancedFiltersExpanded.value)

        // 2. Escribir consulta y activar categoría rápida, luego pulsar tune interno para expandir sin perder estado
        vm.setSearchQuery("Taladro")
        vm.toggleSearchFilterCategory("cat_tools")
        vm.toggleAdvancedFilters()
        assertTrue(vm.isSearchOverlayOpen.value)
        assertTrue(vm.isAdvancedFiltersExpanded.value)
        assertEquals("Taladro", vm.searchQuery.value)
        assertEquals(setOf("cat_tools"), vm.searchFilterCategories.value)

        // Seleccionar filtros avanzados combinables y ordenación
        vm.setSearchFilterZone("Taller")
        vm.toggleSearchFilterTag("Eléctrico")
        vm.setSearchFilterStatus("En préstamo")
        vm.setSearchSortOption(com.example.presentation.components.BoxSortOption.NAME_AZ)

        // 3. Replegar filtros avanzados con el botón tune interno mantiene la consulta y los filtros activos
        vm.toggleAdvancedFilters()
        assertFalse(vm.isAdvancedFiltersExpanded.value)
        assertEquals("Taladro", vm.searchQuery.value)
        assertEquals("Taller", vm.searchFilterZone.value)
        assertEquals(setOf("cat_tools"), vm.searchFilterCategories.value)
        assertEquals(setOf("Eléctrico"), vm.searchFilterTags.value)
        assertEquals("En préstamo", vm.searchFilterStatus.value)
        assertEquals(com.example.presentation.components.BoxSortOption.NAME_AZ, vm.searchSortOption.value)

        // 4. Limpiar filtros limpia búsqueda y filtros manteniendo la vista abierta
        vm.clearSearchFilters()
        assertTrue(vm.isSearchOverlayOpen.value)
        assertEquals("", vm.searchQuery.value)
        assertNull(vm.searchFilterZone.value)
        assertTrue(vm.searchFilterCategories.value.isEmpty())
        assertTrue(vm.searchFilterTags.value.isEmpty())
        assertNull(vm.searchFilterStatus.value)
        assertEquals(com.example.presentation.components.BoxSortOption.RELEVANCE, vm.searchSortOption.value)

        // 5. Botón Búsqueda avanzada (tune verde) -> abre directamente con panel avanzado desplegado
        vm.closeSearchOverlay()
        assertFalse(vm.isSearchOverlayOpen.value)
        vm.openAdvancedSearch(initialZone = "Estudio")
        assertTrue(vm.isSearchOverlayOpen.value)
        assertTrue(vm.isAdvancedFiltersExpanded.value)
        assertEquals("Estudio", vm.searchFilterZone.value)

        // 6. Cerrar búsqueda restaura limpiamente overlay, panel avanzado y filtros
        vm.setSearchQuery("Cables")
        vm.toggleSearchFilterCategory("cat_elec")
        vm.closeSearchOverlay()
        assertFalse(vm.isSearchOverlayOpen.value)
        assertFalse(vm.isAdvancedFiltersExpanded.value)
        assertEquals("", vm.searchQuery.value)
        assertNull(vm.searchFilterZone.value)
        assertTrue(vm.searchFilterCategories.value.isEmpty())
        assertTrue(vm.searchFilterTags.value.isEmpty())
        assertNull(vm.searchFilterStatus.value)
        assertEquals(com.example.presentation.components.BoxSortOption.RELEVANCE, vm.searchSortOption.value)
    }

    @Test
    fun testMigration7To8BackfillsZoneMetadataAndSortOrder(): Unit = kotlinx.coroutines.runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbFile = context.getDatabasePath("migration_test_7_8.db")
        if (dbFile.exists()) dbFile.delete()

        val rawSqlite = android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        rawSqlite.execSQL(
            """
            CREATE TABLE IF NOT EXISTS boxes (
                id TEXT NOT NULL PRIMARY KEY,
                name TEXT NOT NULL,
                description TEXT,
                parent_box_id TEXT,
                primary_photo_uri TEXT,
                color_hex TEXT NOT NULL,
                icon_name TEXT NOT NULL DEFAULT 'inventory_2',
                is_fragile INTEGER NOT NULL DEFAULT 0,
                zone TEXT,
                sort_order INTEGER NOT NULL,
                created_at INTEGER NOT NULL,
                FOREIGN KEY(parent_box_id) REFERENCES boxes(id) ON DELETE CASCADE
            )
            """.trimIndent()
        )
        rawSqlite.execSQL("CREATE INDEX IF NOT EXISTS index_boxes_parent_box_id ON boxes(parent_box_id)")
        rawSqlite.execSQL("CREATE INDEX IF NOT EXISTS index_boxes_name ON boxes(name)")
        rawSqlite.execSQL("CREATE INDEX IF NOT EXISTS index_boxes_zone ON boxes(zone)")
        rawSqlite.execSQL(
            """
            CREATE TABLE IF NOT EXISTS categories (
                id TEXT NOT NULL PRIMARY KEY,
                name TEXT NOT NULL,
                icon_name TEXT NOT NULL,
                color_hex TEXT NOT NULL
            )
            """.trimIndent()
        )
        rawSqlite.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_categories_name ON categories(name)")
        rawSqlite.execSQL(
            """
            CREATE TABLE IF NOT EXISTS items (
                id TEXT NOT NULL PRIMARY KEY,
                name TEXT NOT NULL,
                description TEXT,
                box_id TEXT NOT NULL,
                category_id TEXT,
                primary_photo_uri TEXT,
                quantity INTEGER NOT NULL,
                tags TEXT NOT NULL,
                is_loaned INTEGER NOT NULL,
                loaned_to TEXT,
                loaned_at INTEGER,
                notes TEXT,
                created_at INTEGER NOT NULL,
                FOREIGN KEY(box_id) REFERENCES boxes(id) ON DELETE CASCADE,
                FOREIGN KEY(category_id) REFERENCES categories(id) ON DELETE SET NULL
            )
            """.trimIndent()
        )
        rawSqlite.execSQL("CREATE INDEX IF NOT EXISTS index_items_box_id ON items(box_id)")
        rawSqlite.execSQL("CREATE INDEX IF NOT EXISTS index_items_category_id ON items(category_id)")
        rawSqlite.execSQL("CREATE INDEX IF NOT EXISTS index_items_name ON items(name)")
        rawSqlite.execSQL("CREATE INDEX IF NOT EXISTS index_items_is_loaned ON items(is_loaned)")
        rawSqlite.execSQL(
            """
            CREATE TABLE IF NOT EXISTS search_history (
                `query` TEXT NOT NULL PRIMARY KEY,
                timestamp INTEGER NOT NULL
            )
            """.trimIndent()
        )
        rawSqlite.execSQL(
            """
            CREATE TABLE IF NOT EXISTS zones (
                name TEXT NOT NULL PRIMARY KEY,
                color_hex TEXT NOT NULL,
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        rawSqlite.execSQL("INSERT INTO zones (name, color_hex, created_at) VALUES ('Zeta', '#3B82F6', 100)")
        rawSqlite.execSQL("INSERT INTO zones (name, color_hex, created_at) VALUES ('Alfa', '#10B981', 200)")
        rawSqlite.execSQL(
            "INSERT INTO boxes (id, name, description, parent_box_id, primary_photo_uri, color_hex, icon_name, is_fragile, zone, sort_order, created_at) " +
                "VALUES ('b1', 'Caja 1', NULL, NULL, NULL, '#EF4444', 'inventory_2', 0, 'Garaje', 0, 300)"
        )
        rawSqlite.execSQL(
            "INSERT INTO boxes (id, name, description, parent_box_id, primary_photo_uri, color_hex, icon_name, is_fragile, zone, sort_order, created_at) " +
                "VALUES ('b2', 'Caja 2', NULL, NULL, NULL, '#8B5CF6', 'inventory_2', 0, 'zeta', 1, 400)"
        )
        rawSqlite.version = 7
        rawSqlite.close()

        val migratedDb = androidx.room.Room.databaseBuilder(
            context,
            com.example.data.local.AppDatabase::class.java,
            "migration_test_7_8.db"
        )
            .addMigrations(
                com.example.data.local.AppDatabase.MIGRATION_5_6,
                com.example.data.local.AppDatabase.MIGRATION_6_7,
                com.example.data.local.AppDatabase.MIGRATION_7_8,
                com.example.data.local.AppDatabase.MIGRATION_8_9
            )
            .allowMainThreadQueries()
            .build()

        val zones = migratedDb.zoneDao().getAllZonesSync()
        assertEquals(listOf("Zeta", "Alfa", "Garaje"), zones.map { it.name })
        assertEquals(listOf(0, 1, 2), zones.map { it.sortOrder })

        val zeta = zones[0]
        assertEquals("", zeta.description)
        assertEquals("shelves", zeta.iconKey)
        assertEquals("#3B82F6", zeta.colorHex)

        val garaje = zones[2]
        assertEquals("", garaje.description)
        assertEquals("shelves", garaje.iconKey)
        assertEquals("#F59E0B", garaje.colorHex)

        migratedDb.close()
        dbFile.delete()
        Unit
    }

    @Test
    fun testZoneCrudCaseInsensitiveAndBoxColorDoesNotOverwriteZone(): Unit = kotlinx.coroutines.runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = androidx.room.Room.inMemoryDatabaseBuilder(context, com.example.data.local.AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val repo = com.example.data.repository.InventoryRepository(db)

        val created1 = repo.createZone("Trastero Principal", "Sótano -1 · Estantería A", "shelves", "#3B82F6")
        assertTrue(created1.isSuccess)
        assertEquals(0, created1.getOrThrow().sortOrder)

        val created2 = repo.createZone("Garaje", "Lateral norte", "garage", "#10B981")
        assertTrue(created2.isSuccess)
        assertEquals(1, created2.getOrThrow().sortOrder)

        // Case-insensitive duplicate rejected
        val duplicate = repo.createZone("trastero principal", "Duplicada", "home", "#EF4444")
        assertTrue(duplicate.isFailure)

        // Creating & updating boxes in Trastero Principal with #EF4444 MUST NOT overwrite zone's #3B82F6 / icon / description
        val boxId = repo.createBox(
            name = "Herramientas",
            description = null,
            parentBoxId = null,
            primaryPhotoUri = null,
            colorHex = "#EF4444",
            zone = "trastero principal"
        )
        val createdBox = db.boxDao().getBoxById(boxId)!!
        assertEquals("Trastero Principal", createdBox.zone)

        repo.updateBox(createdBox.copy(colorHex = "#8B5CF6", zone = "TRASTERO PRINCIPAL"))
        val zoneAfterBoxUpdate = db.zoneDao().getZoneByNameIgnoreCase("Trastero Principal")!!
        assertEquals("#3B82F6", zoneAfterBoxUpdate.colorHex)
        assertEquals("shelves", zoneAfterBoxUpdate.iconKey)
        assertEquals("Sótano -1 · Estantería A", zoneAfterBoxUpdate.description)

        // Updating zone identity propagates rename atomically to boxes & preserves color/icon/description
        val collisionUpdate = repo.updateZone("Trastero Principal", "garaje", "Desc", "home", "#8B5CF6")
        assertTrue(collisionUpdate.isFailure)

        val updatedResult = repo.updateZone(
            originalName = "Trastero Principal",
            newName = "Bodega Norte",
            description = "Rack B2",
            iconKey = "warehouse",
            colorHex = "#8B5CF6"
        )
        assertTrue(updatedResult.isSuccess)
        val bodega = updatedResult.getOrThrow()
        assertEquals("Bodega Norte", bodega.name)
        assertEquals("Rack B2", bodega.description)
        assertEquals("warehouse", bodega.iconKey)
        assertEquals("#8B5CF6", bodega.colorHex)
        assertEquals("Bodega Norte", db.boxDao().getBoxById(boxId)!!.zone)

        // Deleting zone clears box.zone cleanly
        val deletedResult = repo.deleteZone("Bodega Norte")
        assertTrue(deletedResult.isSuccess)
        assertNull(db.zoneDao().getZoneByNameIgnoreCase("Bodega Norte"))
        assertNull(db.boxDao().getBoxById(boxId)!!.zone)

        db.close()
        Unit
    }

    @Test
    fun testZoneReorderPersistenceAndViewModelZoneFilterState(): Unit = kotlinx.coroutines.runBlocking {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val db = com.example.data.local.AppDatabase.getDatabase(app)
        val repo = com.example.data.repository.InventoryRepository(db)

        db.zoneDao().deleteAllZones()
        repo.createZone("Zona Alfa", "Desc A", "desk", "#3B82F6")
        repo.createZone("Zona Beta", "Desc B", "garage", "#10B981")
        repo.createZone("Zona Gamma", "Desc C", "roofing", "#8B5CF6")

        // Reorder manually: Gamma (0), Alfa (1), Beta (2)
        val reorderResult = repo.reorderZones(listOf("Zona Gamma", "Zona Alfa", "Zona Beta"))
        assertTrue(reorderResult.isSuccess)

        val orderedDbZones = db.zoneDao().getAllZonesSync()
        assertEquals(listOf("Zona Gamma", "Zona Alfa", "Zona Beta"), orderedDbZones.map { it.name })
        assertEquals(listOf(0, 1, 2), orderedDbZones.map { it.sortOrder })

        val vm = com.example.presentation.InventoryViewModel(app)
        val collectorJob = launch(kotlinx.coroutines.Dispatchers.Unconfined) {
            vm.allZones.collect {}
        }
        try {
            var attempts = 0
            while (vm.allZoneEntities.value.map { it.name } != listOf("Zona Gamma", "Zona Alfa", "Zona Beta") && attempts < 80) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                kotlinx.coroutines.delay(25)
                attempts++
            }
            assertEquals(listOf("Zona Gamma", "Zona Alfa", "Zona Beta"), vm.allZoneEntities.value.map { it.name })
            assertEquals(listOf("Zona Gamma", "Zona Alfa", "Zona Beta"), vm.allZones.value)

            // Navigating to filtered boxes from ZonesView uses activeZoneFilter, not searchQuery
            vm.selectZoneFilterForBoxes("Zona Beta")
            assertEquals("Zona Beta", vm.activeZoneFilter.value)
            assertEquals("", vm.searchQuery.value)
            assertFalse(vm.isSearchActive.value)

            vm.clearZoneFilterForBoxes()
            assertNull(vm.activeZoneFilter.value)
        } finally {
            collectorJob.cancel()
            db.zoneDao().deleteAllZones()
        }
        Unit
    }

    @Test
    fun testBackupManagerZoneIdentityExportImportAndLegacyDefaults(): Unit = kotlinx.coroutines.runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = androidx.room.Room.inMemoryDatabaseBuilder(context, com.example.data.local.AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val repo = com.example.data.repository.InventoryRepository(db)
        val backupManager = com.example.data.backup.BackupManager(db)

        repo.createZone("Taller Sur", "Banco de trabajo", "warehouse", "#14B8A6")
        repo.createZone("Altillo", "Sobre dormitorio", "archive", "#8B5CF6")
        repo.reorderZones(listOf("Altillo", "Taller Sur"))
        repo.createBox("Taladros", "Maletín", null, null, "#EF4444", zone = "Taller Sur")

        val exportedJson = backupManager.exportJson(context)
        assertTrue(exportedJson.contains("Banco de trabajo"))
        assertTrue(exportedJson.contains("\"iconKey\": \"warehouse\""))
        assertTrue(exportedJson.contains("\"sortOrder\": 0"))

        // Clear DB and re-import roundtrip
        db.boxDao().deleteAllBoxes()
        db.zoneDao().deleteAllZones()

        val importRoundtrip = backupManager.importJson(exportedJson, context)
        assertTrue(importRoundtrip.success)
        val restoredZones = db.zoneDao().getAllZonesSync()
        assertEquals(listOf("Altillo", "Taller Sur"), restoredZones.map { it.name })
        assertEquals(listOf(0, 1), restoredZones.map { it.sortOrder })
        assertEquals("archive", restoredZones[0].iconKey)
        assertEquals("Banco de trabajo", restoredZones[1].description)
        assertEquals("#14B8A6", restoredZones[1].colorHex)

        // Legacy JSON backup without description/iconKey/sortOrder + unrecorded box zone
        val legacyJson = """
            {
              "app": "Inventario de Cajas",
              "version": 2,
              "categories": [],
              "zones": [
                {
                  "name": "Despensa",
                  "colorHex": "#10B981",
                  "createdAt": 1000
                }
              ],
              "boxes": [
                {
                  "id": "legacy_b1",
                  "name": "Conservas",
                  "description": "",
                  "parentBoxId": null,
                  "colorHex": "#EF4444",
                  "iconName": "inventory_2",
                  "isFragile": false,
                  "zone": "Despensa",
                  "sortOrder": 0,
                  "createdAt": 1100
                },
                {
                  "id": "legacy_b2",
                  "name": "Bici",
                  "description": "",
                  "parentBoxId": null,
                  "colorHex": "#3B82F6",
                  "iconName": "build",
                  "isFragile": false,
                  "zone": "Garaje Nuevo",
                  "sortOrder": 1,
                  "createdAt": 1200
                }
              ],
              "items": []
            }
        """.trimIndent()

        val legacyImport = backupManager.importJson(legacyJson, context)
        assertTrue(legacyImport.success)
        val legacyZones = db.zoneDao().getAllZonesSync()
        assertEquals(listOf("Despensa", "Garaje Nuevo"), legacyZones.map { it.name })
        assertEquals(listOf(0, 1), legacyZones.map { it.sortOrder })

        val despensa = legacyZones[0]
        assertEquals("", despensa.description)
        assertEquals("shelves", despensa.iconKey)
        assertEquals("#10B981", despensa.colorHex) // Preserved, not overwritten by box #EF4444

        val garajeNuevo = legacyZones[1]
        assertEquals("", garajeNuevo.description)
        assertEquals("shelves", garajeNuevo.iconKey)
        assertEquals("#F59E0B", garajeNuevo.colorHex) // Safe default, not box's #3B82F6

        db.close()
        Unit
    }
}
