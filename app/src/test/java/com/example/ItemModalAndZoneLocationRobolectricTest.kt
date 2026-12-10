package com.example

import android.app.Application
import android.content.Context
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.dao.BoxWithCounts
import com.example.data.local.entity.BoxEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.ItemEntity
import com.example.data.local.entity.ZoneEntity
import com.example.data.repository.InventoryRepository
import com.example.domain.model.BoxDisplayFormat
import com.example.domain.model.BoxGroupingMode
import com.example.presentation.BoxDeletionAction
import com.example.presentation.DeleteTarget
import com.example.presentation.InventoryViewModel
import com.example.presentation.MainInventoryScreen
import com.example.presentation.components.DeleteConfirmDialog
import com.example.presentation.components.EditItemDialog
import com.example.presentation.components.SearchScreen
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class ItemModalAndZoneLocationRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var app: Application
    private lateinit var db: AppDatabase

    @Before
    fun setUp(): Unit = runBlocking {
        app = ApplicationProvider.getApplicationContext()
        app.getSharedPreferences("inventory_user_prefs", Context.MODE_PRIVATE)
            .edit().clear().commit()
        db = AppDatabase.getDatabase(app)
        db.itemDao().deleteAllItems()
        db.boxDao().deleteAllBoxes()
        db.zoneDao().deleteAllZones()
        db.categoryDao().deleteAllCategories()
    }

    @After
    fun tearDown(): Unit = runBlocking {
        db.itemDao().deleteAllItems()
        db.boxDao().deleteAllBoxes()
        db.zoneDao().deleteAllZones()
        db.categoryDao().deleteAllCategories()
        app.getSharedPreferences("inventory_user_prefs", Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    @Test
    fun migration8To9BackfillsItemZoneAndSupportsLooseItems(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbFile = context.getDatabasePath("migration_test_8_9.db")
        if (dbFile.exists()) dbFile.delete()
        dbFile.parentFile?.mkdirs()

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
                sort_order INTEGER NOT NULL DEFAULT 0,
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
            CREATE TABLE IF NOT EXISTS zones (
                name TEXT NOT NULL PRIMARY KEY,
                description TEXT NOT NULL DEFAULT '',
                icon_key TEXT NOT NULL DEFAULT 'shelves',
                color_hex TEXT NOT NULL,
                sort_order INTEGER NOT NULL DEFAULT 0,
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        rawSqlite.execSQL(
            """
            CREATE TABLE IF NOT EXISTS search_history (
                `query` TEXT NOT NULL PRIMARY KEY,
                timestamp INTEGER NOT NULL
            )
            """.trimIndent()
        )
        rawSqlite.execSQL(
            "INSERT INTO zones (name, description, icon_key, color_hex, sort_order, created_at) " +
                "VALUES ('Estudio Norte', '', 'desk', '#3B82F6', 0, 100)"
        )
        rawSqlite.execSQL(
            "INSERT INTO boxes (id, name, description, parent_box_id, primary_photo_uri, color_hex, icon_name, is_fragile, zone, sort_order, created_at) " +
                "VALUES ('v8_b1', 'Armario Estudio', NULL, NULL, NULL, '#F59E0B', 'inventory_2', 0, 'Estudio Norte', 0, 200)"
        )
        rawSqlite.execSQL(
            "INSERT INTO items (id, name, description, box_id, category_id, primary_photo_uri, quantity, tags, is_loaned, loaned_to, loaned_at, notes, created_at) " +
                "VALUES ('v8_i1', 'Micrófono Rode', 'XLR', 'v8_b1', NULL, NULL, 1, 'Audio', 0, NULL, NULL, NULL, 300)"
        )
        rawSqlite.version = 8
        rawSqlite.close()

        val migratedDb = Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "migration_test_8_9.db"
        )
            .addMigrations(AppDatabase.MIGRATION_8_9)
            .allowMainThreadQueries()
            .build()

        // Existing item preserved and zone backfilled from parent box
        val migratedItem = migratedDb.itemDao().getItemById("v8_i1")
        assertNotNull(migratedItem)
        assertEquals("v8_b1", migratedItem?.boxId)
        assertEquals("Estudio Norte", migratedItem?.zone)
        assertEquals("Micrófono Rode", migratedItem?.name)

        // Loose item with boxId = null inserts cleanly into v9 schema
        val looseItem = ItemEntity(
            id = "v9_loose_1",
            boxId = null,
            zone = "Estudio Norte",
            name = "Trípode suelto",
            quantity = 1
        )
        migratedDb.itemDao().insertItem(looseItem)
        val fetchedLoose = migratedDb.itemDao().getItemById("v9_loose_1")
        assertNotNull(fetchedLoose)
        assertNull(fetchedLoose?.boxId)
        assertEquals("Estudio Norte", fetchedLoose?.zone)

        migratedDb.close()
        dbFile.delete()
        Unit
    }

    @Test
    fun repositoryAndViewModelHandleLooseItemsMoveBoxZoneSyncAndAllFourBoxDeletionActions(): Unit = runBlocking {
        val repo = InventoryRepository(db)
        repo.createZone("Garaje", "", "garage", "#3B82F6")
        repo.createZone("Trastero", "", "shelves", "#F59E0B")

        val boxSrcId = repo.createBox(
            name = "Caja Fuente",
            description = null,
            parentBoxId = null,
            primaryPhotoUri = null,
            colorHex = "#3B82F6",
            zone = "Garaje"
        )
        val subBoxId = repo.createBox(
            name = "Subcaja Tornillos",
            description = null,
            parentBoxId = boxSrcId,
            primaryPhotoUri = null,
            colorHex = "#3B82F6",
            zone = "Garaje"
        )
        val boxDestId = repo.createBox(
            name = "Caja Destino",
            description = null,
            parentBoxId = null,
            primaryPhotoUri = null,
            colorHex = "#F59E0B",
            zone = "Trastero"
        )

        // Creating loose item without box in Garaje
        val looseId = repo.createItem(
            boxId = null,
            zone = "Garaje",
            name = "Escalera Plegable",
            description = "Aluminio",
            categoryId = null,
            tags = "Hogar",
            quantity = 1,
            primaryPhotoUri = null
        )
        val looseItem = db.itemDao().getItemById(looseId)
        assertNotNull(looseItem)
        assertNull(looseItem?.boxId)
        assertEquals("Garaje", looseItem?.zone)

        // Moving loose item -> Box Destino -> syncs zone to Trastero
        repo.moveItem(looseId, boxDestId)
        val movedToBox = db.itemDao().getItemById(looseId)
        assertEquals(boxDestId, movedToBox?.boxId)
        assertEquals("Trastero", movedToBox?.zone)

        // Updating Box Destino zone syncs contained items' zone automatically
        val destBox = db.boxDao().getBoxById(boxDestId)!!
        repo.updateBox(destBox.copy(zone = "Garaje"))
        assertEquals("Garaje", db.itemDao().getItemById(looseId)?.zone)

        // Create ViewModel and keep WhileSubscribed flows active during deletion tests
        val vm = InventoryViewModel(app)
        val boxCollector = launch { vm.allBoxes.collect {} }
        val itemCollector = launch { vm.allInventoryItems.collect {} }

        // Option 3: LeaveItemsLooseInCurrentZone when deleting boxSrc (with item in sub-box!)
        val iParentId = repo.createItem(boxId = boxSrcId, name = "Taladro", description = null, categoryId = null, tags = "", quantity = 1, primaryPhotoUri = null)
        val iSubId = repo.createItem(boxId = subBoxId, name = "Brocas", description = null, categoryId = null, tags = "", quantity = 4, primaryPhotoUri = null)

        var syncWait = 0
        while ((vm.allBoxes.value.none { it.id == subBoxId } || vm.allInventoryItems.value.none { it.id == iSubId }) && syncWait < 60) {
            ShadowLooper.idleMainLooper()
            delay(25)
            syncWait++
        }

        vm.requestDeleteBox(
            BoxWithCounts(
                box = db.boxDao().getBoxById(boxSrcId)!!,
                itemsCount = 1,
                childBoxesCount = 1
            )
        )
        vm.resolveBoxDeletion(BoxDeletionAction.LeaveItemsLooseInCurrentZone)

        var waitCycles = 0
        while (db.boxDao().getBoxById(boxSrcId) != null && waitCycles < 60) {
            ShadowLooper.idleMainLooper()
            delay(25)
            waitCycles++
        }
        assertNull(db.boxDao().getBoxById(boxSrcId))
        assertNull(db.boxDao().getBoxById(subBoxId))
        assertNull(db.itemDao().getItemById(iParentId)?.boxId)
        assertEquals("Garaje", db.itemDao().getItemById(iParentId)?.zone)
        assertNull(db.itemDao().getItemById(iSubId)?.boxId)
        assertEquals("Garaje", db.itemDao().getItemById(iSubId)?.zone)

        // Option 2: MoveItemsToBox (from another box into boxDestId)
        val box2Id = repo.createBox(
            name = "Caja Temporal",
            description = null,
            parentBoxId = null,
            primaryPhotoUri = null,
            colorHex = "#F59E0B",
            zone = "Trastero"
        )
        val sub2Id = repo.createBox(
            name = "Subcaja Temp",
            description = null,
            parentBoxId = box2Id,
            primaryPhotoUri = null,
            colorHex = "#F59E0B",
            zone = "Trastero"
        )
        val iMoveId = repo.createItem(boxId = sub2Id, name = "Llave Inglesa", description = null, categoryId = null, tags = "", quantity = 1, primaryPhotoUri = null)

        syncWait = 0
        while ((vm.allBoxes.value.none { it.id == sub2Id } || vm.allInventoryItems.value.none { it.id == iMoveId }) && syncWait < 60) {
            ShadowLooper.idleMainLooper()
            delay(25)
            syncWait++
        }

        vm.requestDeleteBox(
            BoxWithCounts(
                box = db.boxDao().getBoxById(box2Id)!!,
                itemsCount = 0,
                childBoxesCount = 1
            )
        )
        vm.resolveBoxDeletion(BoxDeletionAction.MoveItemsToBox(boxDestId))

        waitCycles = 0
        while (db.boxDao().getBoxById(box2Id) != null && waitCycles < 60) {
            ShadowLooper.idleMainLooper()
            delay(25)
            waitCycles++
        }
        assertNull(db.boxDao().getBoxById(box2Id))
        assertEquals(boxDestId, db.itemDao().getItemById(iMoveId)?.boxId)
        assertEquals("Garaje", db.itemDao().getItemById(iMoveId)?.zone)

        // Option 4: MoveItemsToZoneLoose
        val box3Id = repo.createBox(
            name = "Caja Mudanza",
            description = null,
            parentBoxId = null,
            primaryPhotoUri = null,
            colorHex = "#3B82F6",
            zone = "Garaje"
        )
        val iZoneId = repo.createItem(boxId = box3Id, name = "Casco", description = null, categoryId = null, tags = "", quantity = 1, primaryPhotoUri = null)
        vm.requestDeleteBox(
            BoxWithCounts(
                box = db.boxDao().getBoxById(box3Id)!!,
                itemsCount = 1,
                childBoxesCount = 0
            )
        )
        vm.resolveBoxDeletion(BoxDeletionAction.MoveItemsToZoneLoose("Trastero"))

        waitCycles = 0
        while (db.boxDao().getBoxById(box3Id) != null && waitCycles < 60) {
            ShadowLooper.idleMainLooper()
            delay(25)
            waitCycles++
        }
        assertNull(db.boxDao().getBoxById(box3Id))
        val movedLoose = db.itemDao().getItemById(iZoneId)
        assertNull(movedLoose?.boxId)
        assertEquals("Trastero", movedLoose?.zone)

        // Option 1: DeleteWithContents
        val box4Id = repo.createBox(
            name = "Caja Descarte",
            description = null,
            parentBoxId = null,
            primaryPhotoUri = null,
            colorHex = "#3B82F6",
            zone = "Garaje"
        )
        val iDeleteId = repo.createItem(boxId = box4Id, name = "Restos", description = null, categoryId = null, tags = "", quantity = 1, primaryPhotoUri = null)
        vm.requestDeleteBox(
            BoxWithCounts(
                box = db.boxDao().getBoxById(box4Id)!!,
                itemsCount = 1,
                childBoxesCount = 0
            )
        )
        vm.resolveBoxDeletion(BoxDeletionAction.DeleteWithContents)

        waitCycles = 0
        while (db.boxDao().getBoxById(box4Id) != null && waitCycles < 60) {
            ShadowLooper.idleMainLooper()
            delay(25)
            waitCycles++
        }
        assertNull(db.boxDao().getBoxById(box4Id))
        assertNull(db.itemDao().getItemById(iDeleteId))

        boxCollector.cancel()
        itemCollector.cancel()
    }

    @Test
    fun amoledEditItemDialogSupportsZoneSelectionSubboxNoBoxSwitchTagsAndSave(): Unit = runBlocking {
        val zoneEstudio = ZoneEntity(name = "Estudio Norte", iconKey = "desk", colorHex = "#3B82F6")
        val zonePasillo = ZoneEntity(name = "Armario Pasillo", iconKey = "shelves", colorHex = "#F59E0B")
        val boxPrincipal = BoxEntity(id = "bx_armario", name = "Armario Estudio", zone = "Estudio Norte")
        val subBoxAudio = BoxEntity(id = "bx_sub_audio", name = "Subcaja Audio", parentBoxId = "bx_armario", zone = "Estudio Norte")
        val catAudio = CategoryEntity(id = "cat_audio", name = "Audio / Creativo", iconName = "headphones", colorHex = "#A855F7")

        var savedName = ""
        var savedQty = 0
        var savedBoxId: String? = "unset"
        var savedZone: String? = null
        var savedTags = ""
        var savedCategoryId: String? = null

        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                EditItemDialog(
                    itemToEdit = null,
                    currentBox = null,
                    allBoxes = listOf(boxPrincipal, subBoxAudio),
                    categories = listOf(catAudio),
                    allZones = listOf(zoneEstudio, zonePasillo),
                    initialZone = "Estudio Norte",
                    onSave = { name, _, qty, catId, tags, _, targetBoxId, targetZone ->
                        savedName = name
                        savedQty = qty
                        savedCategoryId = catId
                        savedTags = tags
                        savedBoxId = targetBoxId
                        savedZone = targetZone
                    },
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // Initially save button is disabled when name is empty
        composeTestRule.onNodeWithTag("save_item_button", useUnmergedTree = true).assertIsNotEnabled()

        // Type name + increment qty to 2
        composeTestRule.onNodeWithTag("item_name_input", useUnmergedTree = true)
            .performTextInput("Micrófono Rode NT1-A")
        composeTestRule.onNodeWithTag("item_qty_plus_button", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("2", useUnmergedTree = true).assertExists()

        // Scroll location preview (direct child of verticalScroll) into view, then select sub-box
        composeTestRule.onNodeWithTag("item_location_path_preview", useUnmergedTree = true)
            .performScrollTo()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("item_subbox_option_bx_sub_audio", useUnmergedTree = true)
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Guardar en: Estudio Norte › Armario Estudio (#BX-", substring = true, useUnmergedTree = true)
            .assertExists()
        composeTestRule.onAllNodesWithText("› Subcaja Audio", substring = true, useUnmergedTree = true)
            .assertCountEquals(2)

        // Scroll back up to Ubicación header, switch to "Armario Pasillo" and toggle "Sin caja (directo en la zona)"
        composeTestRule.onNodeWithText("UBICACIÓN", useUnmergedTree = true)
            .performScrollTo()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("zone_pill_Armario Pasillo", useUnmergedTree = true)
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("item_no_box_switch_card", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Guardar en: Armario Pasillo · Sin caja", useUnmergedTree = true)
            .assertExists()

        // Select category + add custom tag
        composeTestRule.onNodeWithTag("category_chip_cat_audio", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithTag("tag_input_field", useUnmergedTree = true)
            .performScrollTo()
            .performTextInput("Estudio")
        composeTestRule.onNodeWithTag("btn_add_tag_input", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        // Save
        composeTestRule.onNodeWithTag("save_item_button", useUnmergedTree = true)
            .assertIsEnabled()
            .performClick()
        composeTestRule.waitForIdle()

        assertEquals("Micrófono Rode NT1-A", savedName)
        assertEquals(2, savedQty)
        assertEquals("cat_audio", savedCategoryId)
        assertTrue(savedTags.contains("Estudio"))
        assertNull(savedBoxId)
        assertEquals("Armario Pasillo", savedZone)
    }

    @Test
    fun amoledEditItemDialogAllowsQuickZoneCreationWhenZeroZonesExist() {
        var savedZone: String? = null
        var savedBoxId: String? = "unset"

        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                EditItemDialog(
                    itemToEdit = null,
                    currentBox = null,
                    allBoxes = emptyList(),
                    categories = emptyList(),
                    allZones = emptyList(),
                    onQuickCreateZone = { name, iconKey, colorHex, onCreated ->
                        onCreated(ZoneEntity(name = name, iconKey = iconKey, colorHex = colorHex))
                    },
                    onSave = { _, _, _, _, _, _, targetBoxId, targetZone ->
                        savedBoxId = targetBoxId
                        savedZone = targetZone
                    },
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // Inline quick zone creator appears automatically when 0 zones exist
        composeTestRule.onNodeWithTag("quick_zone_creator_card", useUnmergedTree = true).assertExists()

        // Fill item name + quick zone name and create zone
        composeTestRule.onNodeWithTag("item_name_input", useUnmergedTree = true)
            .performTextInput("Maleta Cabina")
        composeTestRule.onNodeWithTag("quick_zone_name_input", useUnmergedTree = true)
            .performScrollTo()
            .performTextInput("Vestidor")
        composeTestRule.onNodeWithTag("quick_zone_create_button", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        // Activate "Sin caja" in newly created empty zone and save
        composeTestRule.onNodeWithTag("btn_activate_no_box_empty_zone", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("save_item_button", useUnmergedTree = true)
            .assertIsEnabled()
            .performClick()
        composeTestRule.waitForIdle()

        assertEquals("Vestidor", savedZone)
        assertNull(savedBoxId)
    }

    @Test
    fun boxDeletionModalShowsFourOptionsAndHierarchicalPickerWorks() {
        val zoneTrastero = ZoneEntity(name = "Trastero", iconKey = "shelves", colorHex = "#F59E0B")
        val zoneGaraje = ZoneEntity(name = "Garaje", iconKey = "garage", colorHex = "#3B82F6")
        val boxDeleting = BoxEntity(id = "bx_del", name = "Caja Vieja", zone = "Trastero")
        val boxGarajeRoot = BoxEntity(id = "bx_garaje_root", name = "Estante Garaje", zone = "Garaje")
        val subGarajeChild = BoxEntity(id = "bx_garaje_sub", name = "Cajón Llaves", parentBoxId = "bx_garaje_root", zone = "Garaje")

        var resolvedAction: BoxDeletionAction? = null

        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                DeleteConfirmDialog(
                    target = DeleteTarget.Box(
                        box = boxDeleting,
                        subBoxesCount = 0,
                        itemsCount = 3,
                        descendantBoxIds = emptySet(),
                        totalAffectedItemsCount = 3
                    ),
                    allBoxes = listOf(boxDeleting, boxGarajeRoot, subGarajeChild),
                    allZones = listOf(zoneTrastero, zoneGaraje),
                    onConfirm = {},
                    onDismiss = {},
                    onResolveBoxDeletion = { resolvedAction = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        // All 4 options are rendered
        composeTestRule.onNodeWithTag("box_delete_option_all", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("box_delete_option_move_box", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("box_delete_option_loose_same_zone", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("box_delete_option_move_zone", useUnmergedTree = true).assertExists()

        // Option 2 -> Hierarchical Zona -> Caja -> Subcaja picker
        composeTestRule.onNodeWithTag("box_delete_option_move_box", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("hierarchy_zone_Garaje", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("hierarchy_drill_bx_garaje_root", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("hierarchy_box_bx_garaje_sub", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("confirm_box_delete_move_box_button", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()

        assertEquals(BoxDeletionAction.MoveItemsToBox("bx_garaje_sub"), resolvedAction)
    }

    @Test
    fun mainScreenDisplaysLooseItemsUnderZonesObjetosCatalogAndSearchResults(): Unit = runBlocking {
        val vm = InventoryViewModel(app)
        var seedWait = 0
        while (db.boxDao().getAllBoxesSync().isEmpty() && seedWait < 40) {
            delay(25)
            seedWait++
        }
        db.itemDao().deleteAllItems()
        db.boxDao().deleteAllBoxes()
        db.zoneDao().deleteAllZones()

        db.zoneDao().insertZone(ZoneEntity(name = "Pasillo", iconKey = "home", colorHex = "#F59E0B", sortOrder = 0))
        db.boxDao().insertBox(BoxEntity(id = "b_pasillo", name = "Caja Ropa", zone = "Pasillo"))
        db.itemDao().insertItems(
            listOf(
                ItemEntity(id = "it_in_box", name = "Bufanda Lana", boxId = "b_pasillo", zone = "Pasillo", quantity = 1),
                ItemEntity(id = "it_loose_1", name = "Patinete Eléctrico", boxId = null, zone = "Pasillo", quantity = 1)
            )
        )
        vm.setGroupingMode(BoxGroupingMode.POR_ZONAS)

        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                MainInventoryScreen(viewModel = vm)
            }
        }

        var attempts = 0
        while (attempts < 80) {
            ShadowLooper.idleMainLooper()
            composeTestRule.waitForIdle()
            val ready = composeTestRule.onAllNodesWithText("Patinete Eléctrico", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
            if (ready) break
            delay(25)
            attempts++
        }

        // Unified + Nuevo FAB hides Objeto & Nueva Caja until tapped, then reveals both upward
        composeTestRule.onNodeWithTag("add_root_new_fab", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onAllNodesWithTag("add_root_box_fab", useUnmergedTree = true).assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("add_root_item_fab", useUnmergedTree = true).assertCountEquals(0)

        composeTestRule.onNodeWithTag("add_root_new_fab", useUnmergedTree = true).performClick()
        ShadowLooper.idleMainLooper()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("add_root_item_fab", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("add_root_box_fab", useUnmergedTree = true).assertIsDisplayed()

        composeTestRule.onNodeWithTag("root_add_menu_scrim", useUnmergedTree = true).performClick()
        ShadowLooper.idleMainLooper()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithTag("add_root_box_fab", useUnmergedTree = true).assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("add_root_item_fab", useUnmergedTree = true).assertCountEquals(0)

        // Loose item shown below boxes inside expanded Zone "Pasillo"
        composeTestRule.onNodeWithTag("zone_loose_items_header_Pasillo", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText("Patinete Eléctrico", useUnmergedTree = true).assertIsDisplayed()

        // Switching to OBJETOS grouping shows loose item with "Pasillo · Sin caja" and catalog FAB
        vm.setGroupingMode(BoxGroupingMode.OBJETOS)
        ShadowLooper.idleMainLooper()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("add_catalog_item_fab", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Patinete Eléctrico", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Pasillo · Sin caja", useUnmergedTree = true).assertExists()
    }

    @Test
    fun searchScreenShowsLooseItemZoneBadge() {
        val looseItem = ItemEntity(
            id = "s_loose_1",
            boxId = null,
            zone = "Terraza",
            name = "Barbacoa Portátil",
            quantity = 1
        )
        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                SearchScreen(
                    searchQuery = "Barbacoa",
                    onQueryChange = {},
                    allBoxes = emptyList(),
                    allZones = listOf("Terraza"),
                    zoneEntities = listOf(ZoneEntity(name = "Terraza", colorHex = "#10B981")),
                    categories = emptyList(),
                    boxItemPhotos = emptyMap(),
                    itemsInInventory = listOf(looseItem),
                    onBoxClick = {},
                    onItemClick = {},
                    onNewBoxWithFilters = {},
                    onCloseSearch = {},
                    onMoveBox = {},
                    onEditBox = {},
                    onDeleteBox = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("search_item_loose_location_s_loose_1", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText("Ubicación: Terraza · Sin caja", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun zoneFooterButtonsAreRenderedSideBySideInCuadricula(): Unit = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = AppDatabase.getDatabase(app)
        val vm = InventoryViewModel(app)
        var seedWait = 0
        while (db.boxDao().getAllBoxesSync().isEmpty() && seedWait < 40) {
            delay(25)
            seedWait++
        }
        db.itemDao().deleteAllItems()
        db.boxDao().deleteAllBoxes()
        db.zoneDao().deleteAllZones()

        db.zoneDao().insertZones(
            listOf(ZoneEntity(name = "Garaje", iconKey = "warehouse", colorHex = "#3B82F6", sortOrder = 0))
        )
        db.boxDao().insertBox(BoxEntity(id = "g_b1", name = "Herramientas", zone = "Garaje", iconName = "build"))
        db.boxDao().insertBox(BoxEntity(id = "g_b2", name = "Bicicleta", zone = "Garaje", iconName = "inventory_2"))

        vm.setGroupingMode(BoxGroupingMode.POR_ZONAS)
        vm.setDisplayFormat(BoxDisplayFormat.CUADRICULA)

        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                MainInventoryScreen(viewModel = vm)
            }
        }

        var attempts = 0
        while (attempts < 80) {
            ShadowLooper.idleMainLooper()
            composeTestRule.waitForIdle()
            val ready = composeTestRule.onAllNodesWithTag("zone_footer_actions_row_Garaje", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
            if (ready) break
            delay(25)
            attempts++
        }

        val addBoxNode = composeTestRule.onNodeWithTag("zone_add_box_Garaje", useUnmergedTree = true)
        val addLooseNode = composeTestRule.onNodeWithTag("zone_add_loose_item_Garaje", useUnmergedTree = true)
        addBoxNode.assertIsDisplayed()
        addLooseNode.assertIsDisplayed()
        composeTestRule.onNodeWithText("Añadir caja a Garaje", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText("+ Objeto suelto en Garaje", useUnmergedTree = true).assertExists()

        val boxBounds = addBoxNode.getBoundsInRoot()
        val looseBounds = addLooseNode.getBoundsInRoot()
        assertTrue(
            "Los botones deben estar uno al lado del otro horizontalmente: box=$boxBounds, loose=$looseBounds",
            boxBounds.right <= looseBounds.left &&
                kotlin.math.abs(boxBounds.top.value - looseBounds.top.value) < 4f
        )
    }

    @Test
    fun zoneWithSingleBoxSplitsRightSlotHeightBetweenAssignBoxAndLooseItem(): Unit = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = AppDatabase.getDatabase(app)
        val vm = InventoryViewModel(app)
        var seedWait = 0
        while (db.boxDao().getAllBoxesSync().isEmpty() && seedWait < 40) {
            delay(25)
            seedWait++
        }
        db.itemDao().deleteAllItems()
        db.boxDao().deleteAllBoxes()
        db.zoneDao().deleteAllZones()

        db.zoneDao().insertZones(
            listOf(ZoneEntity(name = "Trastero", iconKey = "warehouse", colorHex = "#F59E0B", sortOrder = 0))
        )
        db.boxDao().insertBox(BoxEntity(id = "t_b1", name = "Maletas", zone = "Trastero", iconName = "luggage"))

        vm.setGroupingMode(BoxGroupingMode.POR_ZONAS)
        vm.setDisplayFormat(BoxDisplayFormat.CUADRICULA)

        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                MainInventoryScreen(viewModel = vm)
            }
        }

        var attempts = 0
        while (attempts < 80) {
            ShadowLooper.idleMainLooper()
            composeTestRule.waitForIdle()
            val ready = composeTestRule.onAllNodesWithTag("zone_grid_split_actions_Trastero", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
            if (ready) break
            delay(25)
            attempts++
        }

        val boxCardNode = composeTestRule.onNodeWithTag("box_grid_t_b1", useUnmergedTree = true)
        val splitContainerNode = composeTestRule.onNodeWithTag("zone_grid_split_actions_Trastero", useUnmergedTree = true)
        val assignBoxNode = composeTestRule.onNodeWithTag("zone_grid_add_box_Trastero", useUnmergedTree = true)
        val addLooseNode = composeTestRule.onNodeWithTag("zone_add_loose_item_Trastero", useUnmergedTree = true)

        boxCardNode.assertIsDisplayed()
        splitContainerNode.assertIsDisplayed()
        assignBoxNode.assertIsDisplayed()
        addLooseNode.assertIsDisplayed()
        composeTestRule.onNodeWithText("Asignar Caja", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText("+ Objeto suelto en Trastero", useUnmergedTree = true).assertExists()

        val cardBounds = boxCardNode.getBoundsInRoot()
        val splitBounds = splitContainerNode.getBoundsInRoot()
        val assignBounds = assignBoxNode.getBoundsInRoot()
        val looseBounds = addLooseNode.getBoundsInRoot()

        assertTrue(
            "El espacio derecho debe estar a la derecha de la caja y compartir toda su altura: card=$cardBounds, split=$splitBounds",
            cardBounds.right <= splitBounds.left &&
                kotlin.math.abs(cardBounds.top.value - splitBounds.top.value) < 4f &&
                kotlin.math.abs(cardBounds.bottom.value - splitBounds.bottom.value) < 4f
        )
        assertTrue(
            "Asignar Caja arriba y + Objeto suelto abajo dentro del espacio derecho: assign=$assignBounds, loose=$looseBounds",
            assignBounds.bottom <= looseBounds.top &&
                kotlin.math.abs(assignBounds.left.value - looseBounds.left.value) < 4f
        )
    }

    @Test
    fun zoneFooterButtonsHiddenInDossierAndListaDensaButKeptInCuadricula(): Unit = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = AppDatabase.getDatabase(app)
        val vm = InventoryViewModel(app)
        var seedWait = 0
        while (db.boxDao().getAllBoxesSync().isEmpty() && seedWait < 40) {
            delay(25)
            seedWait++
        }
        db.itemDao().deleteAllItems()
        db.boxDao().deleteAllBoxes()
        db.zoneDao().deleteAllZones()

        db.zoneDao().insertZones(
            listOf(
                ZoneEntity(name = "Desván", iconKey = "warehouse", colorHex = "#8B5CF6", sortOrder = 0),
                ZoneEntity(name = "Salón", iconKey = "home", colorHex = "#10B981", sortOrder = 1)
            )
        )
        db.boxDao().insertBox(BoxEntity(id = "s_b1", name = "Libros", zone = "Salón", iconName = "book"))

        vm.setGroupingMode(BoxGroupingMode.POR_ZONAS)
        vm.setDisplayFormat(BoxDisplayFormat.DOSSIER)

        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                MainInventoryScreen(viewModel = vm)
            }
        }

        var attempts = 0
        while (attempts < 80) {
            ShadowLooper.idleMainLooper()
            composeTestRule.waitForIdle()
            val ready = composeTestRule.onAllNodesWithTag("empty_zone_label_Desván", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
            if (ready) break
            delay(25)
            attempts++
        }

        // Dossier: sin botones inferiores en zonas vacías ni con cajas
        composeTestRule.onNodeWithTag("empty_zone_label_Desván", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onAllNodesWithTag("zone_add_box_Desván", useUnmergedTree = true).assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("zone_add_loose_item_Desván", useUnmergedTree = true).assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("zone_add_box_Salón", useUnmergedTree = true).assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("zone_add_loose_item_Salón", useUnmergedTree = true).assertCountEquals(0)

        // Lista Densa: tampoco muestra botones inferiores en zonas vacías ni con cajas
        vm.setDisplayFormat(BoxDisplayFormat.LISTA_DENSA)
        ShadowLooper.idleMainLooper()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("empty_zone_label_Desván", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onAllNodesWithTag("zone_add_box_Desván", useUnmergedTree = true).assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("zone_add_loose_item_Desván", useUnmergedTree = true).assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("zone_add_box_Salón", useUnmergedTree = true).assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("zone_add_loose_item_Salón", useUnmergedTree = true).assertCountEquals(0)

        // Cuadrícula: conserva los botones en las zonas
        vm.setDisplayFormat(BoxDisplayFormat.CUADRICULA)
        ShadowLooper.idleMainLooper()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("zone_add_box_Desván", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("zone_add_loose_item_Desván", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("zone_grid_add_box_Salón", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("zone_add_loose_item_Salón", useUnmergedTree = true).assertIsDisplayed()
    }
}
