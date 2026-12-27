package com.example

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.view.inspector.WindowInspector
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.entity.BoxEntity
import com.example.data.local.entity.ItemEntity
import com.example.data.local.entity.ZoneEntity
import com.example.domain.model.BoxDisplayFormat
import com.example.domain.model.BoxGroupingMode
import com.example.domain.usecase.MoveBoxUseCase
import com.example.presentation.InventoryViewModel
import com.example.presentation.MainInventoryScreen
import com.example.presentation.components.MoveBoxSheet
import com.example.presentation.components.formatBoxCode
import com.example.ui.theme.MyApplicationTheme
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper

private object MoveBoxSheetTestFixture {
    val zoneTrastero = ZoneEntity(name = "Trastero", iconKey = "shelves", colorHex = "#F59E0B", sortOrder = 0)
    val zoneEstudio = ZoneEntity(name = "Estudio", iconKey = "desk", colorHex = "#8B5CF6", sortOrder = 1)
    val zoneGaraje = ZoneEntity(name = "Garaje", iconKey = "garage", colorHex = "#3B82F6", sortOrder = 2)
    val allZones = listOf(zoneTrastero, zoneEstudio, zoneGaraje)

    val boxTrasteroParent = BoxEntity(
        id = "bx_trastero_root",
        name = "Estantería Trastero",
        parentBoxId = null,
        zone = "Trastero",
        colorHex = "#F59E0B",
        iconName = "inventory_2",
        sortOrder = 0
    )
    val boxToMove = BoxEntity(
        id = "bx_move_source",
        name = "Caja Herramientas",
        parentBoxId = "bx_trastero_root",
        zone = "Trastero",
        colorHex = "#EF4444",
        iconName = "build",
        sortOrder = 1
    )
    val boxChild = BoxEntity(
        id = "bx_move_child",
        name = "Cajón Tornillos",
        parentBoxId = "bx_move_source",
        zone = "Trastero",
        colorHex = "#3B82F6",
        iconName = "folder",
        sortOrder = 0
    )
    val boxGrandChild = BoxEntity(
        id = "bx_move_grandchild",
        name = "Brocas Finas",
        parentBoxId = "bx_move_child",
        zone = "Trastero",
        colorHex = "#10B981",
        iconName = "package_2",
        sortOrder = 0
    )
    val boxEstudioDest = BoxEntity(
        id = "bx_estudio_dest",
        name = "Armario Estudio",
        parentBoxId = null,
        zone = "Estudio",
        colorHex = "#8B5CF6",
        iconName = "home",
        sortOrder = 2
    )
    val boxEstudioSub = BoxEntity(
        id = "bx_estudio_sub",
        name = "Cajón Cables Audio",
        parentBoxId = "bx_estudio_dest",
        zone = "Estudio",
        colorHex = "#06B6D4",
        iconName = "cable",
        sortOrder = 0
    )
    val boxGarajeDest = BoxEntity(
        id = "bx_garaje_dest",
        name = "Banco Garaje",
        parentBoxId = null,
        zone = "Garaje",
        colorHex = "#3B82F6",
        iconName = "build",
        sortOrder = 3
    )

    val allBoxes = listOf(
        boxTrasteroParent,
        boxToMove,
        boxChild,
        boxGrandChild,
        boxEstudioDest,
        boxEstudioSub,
        boxGarajeDest
    )

    val allItems = listOf(
        ItemEntity(id = "it_src_1", name = "Taladro Percutor", boxId = "bx_move_source", zone = "Trastero"),
        ItemEntity(id = "it_child_1", name = "Caja Tornillos 4mm", boxId = "bx_move_child", zone = "Trastero"),
        ItemEntity(id = "it_gc_1", name = "Broca HSS 8mm", boxId = "bx_move_grandchild", zone = "Trastero"),
        ItemEntity(id = "it_est_1", name = "Cable XLR", boxId = "bx_estudio_sub", zone = "Estudio")
    )

    fun saveCaptureIfRequested(rule: ComposeContentTestRule, tag: String, fileName: String) {
        val outputDir = File("build/test-screenshots")
        outputDir.mkdirs()
        runCatching {
            rule.waitForIdle()
            ShadowLooper.idleMainLooper()
            val windowViews = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                WindowInspector.getGlobalWindowViews()
            } else {
                emptyList()
            }
            val targetView = windowViews.lastOrNull { it.width > 0 && it.height > 0 }
                ?: error("No laid-out window view found for $tag (${windowViews.size} views)")
            val bitmap = Bitmap.createBitmap(targetView.width, targetView.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            targetView.draw(canvas)
            FileOutputStream(File(outputDir, fileName)).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
        }.onFailure { err ->
            System.err.println("CAPTURE_DIAG [$fileName]: ${err::class.java.name}: ${err.message}")
        }
    }

    fun assertSheetLayoutFits(
        rule: ComposeContentTestRule,
        maxViewportHeightDp: Float = 884f,
        minExplorerHeightDp: Float = 140f
    ) {
        val sheetBounds = rule.onNodeWithTag("move_box_sheet", useUnmergedTree = true).getBoundsInRoot()
        val contentBounds = rule.onNodeWithTag("move_box_sheet_content", useUnmergedTree = true).getBoundsInRoot()
        val summaryBounds = rule.onNodeWithTag("move_box_source_summary_card", useUnmergedTree = true).getBoundsInRoot()
        val preservedBadgeBounds = rule.onNodeWithTag("move_box_preserved_counts_badge", useUnmergedTree = true).getBoundsInRoot()
        val previewBounds = rule.onNodeWithTag("move_box_destination_preview", useUnmergedTree = true).getBoundsInRoot()
        val searchBounds = rule.onNodeWithTag("move_box_search_input", useUnmergedTree = true).getBoundsInRoot()
        val chipsRowBounds = rule.onNodeWithTag("move_box_zone_chips_row", useUnmergedTree = true).getBoundsInRoot()
        val explorerBounds = rule.onNodeWithTag("move_box_explorer_container", useUnmergedTree = true).getBoundsInRoot()
        val cancelBounds = rule.onNodeWithTag("move_box_cancel_btn", useUnmergedTree = true).getBoundsInRoot()
        val confirmBounds = rule.onNodeWithTag("confirm_move_box_button", useUnmergedTree = true).getBoundsInRoot()

        val explorerHeight = explorerBounds.bottom - explorerBounds.top
        assertTrue("Preserved badge ($preservedBadgeBounds) must be above preview ($previewBounds)", preservedBadgeBounds.bottom <= previewBounds.top)
        assertTrue("Summary ($summaryBounds) must be above search ($searchBounds)", summaryBounds.bottom <= searchBounds.top)
        assertTrue("Search ($searchBounds) must be above chips ($chipsRowBounds)", searchBounds.bottom <= chipsRowBounds.top)
        assertTrue("Chips ($chipsRowBounds) must be above explorer ($explorerBounds)", chipsRowBounds.bottom <= explorerBounds.top)
        assertTrue("Explorer ($explorerBounds) must be above bottom actions ($cancelBounds)", explorerBounds.bottom <= cancelBounds.top)
        assertTrue(
            "Explorer height ($explorerHeight) must dynamically expand (>= $minExplorerHeightDp.dp)",
            explorerHeight >= minExplorerHeightDp.dp
        )
        assertTrue("Cancel ($cancelBounds) and Confirm ($confirmBounds) must sit side-by-side", cancelBounds.right <= confirmBounds.left)
        assertTrue("Confirm ($confirmBounds) must fit inside sheet width ($sheetBounds)", confirmBounds.right <= sheetBounds.right)
        assertTrue("Confirm ($confirmBounds) must fit inside content height ($contentBounds)", confirmBounds.bottom <= contentBounds.bottom)
        assertTrue(
            "Sheet height (${sheetBounds.bottom - sheetBounds.top}) must fit viewport (<= $maxViewportHeightDp.dp)",
            (sheetBounds.bottom - sheetBounds.top) <= maxViewportHeightDp.dp
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MoveBoxSheetRobolectricTest {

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
    fun moveBoxSheetDisplaysHierarchyIndentationExpandCollapseCycleBlocksAndSearchByNameAndCode() {
        val validatorUseCase = MoveBoxUseCase(object : com.example.data.local.dao.BoxDao by db.boxDao() {})
        var confirmCalls = 0
        var confirmedParentId: String? = "unset"
        var confirmedZone: String? = null

        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                MoveBoxSheet(
                    boxToMove = MoveBoxSheetTestFixture.boxToMove,
                    allBoxes = MoveBoxSheetTestFixture.allBoxes,
                    allZones = MoveBoxSheetTestFixture.allZones,
                    allItems = MoveBoxSheetTestFixture.allItems,
                    validator = { bId, targetId ->
                        validatorUseCase.isValidMove(bId, targetId, MoveBoxSheetTestFixture.allBoxes)
                    },
                    onConfirm = { targetParentId, targetZone ->
                        confirmCalls++
                        confirmedParentId = targetParentId
                        confirmedZone = targetZone
                    },
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // Stitch header, real preserved item/subbox counts & initial destination preview
        composeTestRule.onNodeWithText("Mover Caja", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Elige otra zona o métela dentro de otra caja", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Conserva 3 objetos y 2 subcajas al moverse", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Selecciona una zona o caja destino", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Buscar zona, caja, subcaja o código...", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Actual: Trastero › Dentro de Estantería Trastero (${formatBoxCode("bx_trastero_root")})", useUnmergedTree = true)
            .assertIsDisplayed()

        // Confirm disabled initially & fits cleanly at 411dp with expanded explorer (> 400dp)
        composeTestRule.onNodeWithTag("confirm_move_box_button", useUnmergedTree = true).assertIsNotEnabled()
        MoveBoxSheetTestFixture.assertSheetLayoutFits(
            composeTestRule,
            maxViewportHeightDp = 915f,
            minExplorerHeightDp = 400f
        )

        // Scrolling reaches the very last destination (Garaje) while bottom actions stay visible
        composeTestRule.onNodeWithTag("move_box_tree_list", useUnmergedTree = true)
            .performScrollToNode(hasTestTag("move_box_target_bx_garaje_dest"))
        composeTestRule.onNodeWithTag("move_box_target_bx_garaje_dest", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("confirm_move_box_button", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("move_box_tree_list", useUnmergedTree = true)
            .performScrollToNode(hasTestTag("move_box_target_bx_trastero_root"))

        // Indentation increases with depth (Estantería Trastero < Caja Herramientas < Cajón Tornillos < Brocas Finas)
        composeTestRule.onNodeWithTag("move_box_tree_list", useUnmergedTree = true)
            .performScrollToNode(hasTestTag("move_box_target_bx_move_source"))
        val rootBounds = composeTestRule.onNodeWithTag("move_box_target_bx_trastero_root", useUnmergedTree = true).getBoundsInRoot()
        val selfInitialBounds = composeTestRule.onNodeWithTag("move_box_target_bx_move_source", useUnmergedTree = true).getBoundsInRoot()
        assertTrue(selfInitialBounds.left > rootBounds.left)

        composeTestRule.onNodeWithTag("move_box_tree_list", useUnmergedTree = true)
            .performScrollToNode(hasTestTag("move_box_target_bx_move_grandchild"))
        val childBounds = composeTestRule.onNodeWithTag("move_box_target_bx_move_child", useUnmergedTree = true).getBoundsInRoot()
        val grandBounds = composeTestRule.onNodeWithTag("move_box_target_bx_move_grandchild", useUnmergedTree = true).getBoundsInRoot()
        assertTrue(childBounds.left > selfInitialBounds.left)
        assertTrue(grandBounds.left > childBounds.left)

        // Cycle-blocked self and descendant boxes show discreet Stitch errors and cannot be selected
        composeTestRule.onAllNodesWithText("No permitido: subcaja descendiente (crearía un ciclo)", useUnmergedTree = true)
            .assertCountEquals(2)
        composeTestRule.onNodeWithTag("move_box_target_bx_move_grandchild", useUnmergedTree = true).performClick()
        composeTestRule.onNodeWithTag("move_box_tree_list", useUnmergedTree = true)
            .performScrollToNode(hasTestTag("move_box_target_bx_move_source"))
        composeTestRule.onNodeWithText("Esta caja no se puede mover dentro de sí misma", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("move_box_target_bx_move_source", useUnmergedTree = true).performClick()
        composeTestRule.onNodeWithTag("move_box_tree_list", useUnmergedTree = true)
            .performScrollToNode(hasTestTag("move_box_target_bx_trastero_root"))
        composeTestRule.onNodeWithTag("move_box_target_bx_trastero_root", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("confirm_move_box_button", useUnmergedTree = true).assertIsNotEnabled()

        // Collapse Armario Estudio hides Cajón Cables Audio; expanding restores it
        composeTestRule.onNodeWithTag("move_box_tree_list", useUnmergedTree = true)
            .performScrollToNode(hasTestTag("move_box_target_bx_estudio_sub"))
        composeTestRule.onNodeWithTag("move_box_target_bx_estudio_sub", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("move_box_tree_list", useUnmergedTree = true)
            .performScrollToNode(hasTestTag("move_box_expand_bx_estudio_dest"))
        composeTestRule.onNodeWithTag("move_box_expand_bx_estudio_dest", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithTag("move_box_target_bx_estudio_sub", useUnmergedTree = true).assertCountEquals(0)
        composeTestRule.onNodeWithTag("move_box_expand_bx_estudio_dest", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("move_box_tree_list", useUnmergedTree = true)
            .performScrollToNode(hasTestTag("move_box_target_bx_estudio_sub"))
        composeTestRule.onNodeWithTag("move_box_target_bx_estudio_sub", useUnmergedTree = true).assertExists()

        // Zone filter chip filters grouped destinations to Estudio (both root & boxes)
        composeTestRule.onNodeWithTag("move_box_chip_zone_Estudio", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("move_box_root_zone_card_Estudio", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("move_box_target_bx_estudio_dest", useUnmergedTree = true).assertExists()
        composeTestRule.onAllNodesWithTag("move_box_target_bx_garaje_dest", useUnmergedTree = true).assertCountEquals(0)

        // Reset zone filter to Todas las zonas and search by #BX- code of subbox
        composeTestRule.onNodeWithTag("move_box_chip_zone_all", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        val audioBoxCode = formatBoxCode("bx_estudio_sub")
        composeTestRule.onNodeWithTag("move_box_search_input", useUnmergedTree = true)
            .performTextInput(audioBoxCode)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("move_box_target_bx_estudio_dest", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("move_box_target_bx_estudio_sub", useUnmergedTree = true).assertExists()
        composeTestRule.onAllNodesWithTag("move_box_target_bx_garaje_dest", useUnmergedTree = true).assertCountEquals(0)

        // Clear search and select destination subbox in Estudio -> verify full destination path preview
        composeTestRule.onNodeWithTag("move_box_search_input", useUnmergedTree = true).performTextClearance()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("move_box_tree_list", useUnmergedTree = true)
            .performScrollToNode(hasTestTag("move_box_target_bx_estudio_sub"))
        composeTestRule.onNodeWithTag("move_box_target_bx_estudio_sub", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("confirm_move_box_button", useUnmergedTree = true).assertIsEnabled()
        composeTestRule.onNodeWithText(
            "Estudio › Armario Estudio › Dentro de Cajón Cables Audio (${formatBoxCode("bx_estudio_sub")})",
            useUnmergedTree = true
        ).assertIsDisplayed()

        // Capture screenshot in tree mode (selected destination in Estudio) at 411dp
        MoveBoxSheetTestFixture.saveCaptureIfRequested(
            composeTestRule,
            tag = "move_box_sheet",
            fileName = "move_box_sheet_tree_411dp.png"
        )

        // Double tap confirm must invoke onConfirm only once
        composeTestRule.onNodeWithTag("confirm_move_box_button", useUnmergedTree = true).performClick()
        composeTestRule.onNodeWithTag("confirm_move_box_button", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()

        assertEquals(1, confirmCalls)
        assertEquals("bx_estudio_sub", confirmedParentId)
        assertEquals("Estudio", confirmedZone)
    }

    @Test
    fun moveBoxSheetSupportsRootZoneSelectionForRootAndSubbox(): Unit = runBlocking {
        val validatorUseCase = MoveBoxUseCase(object : com.example.data.local.dao.BoxDao by db.boxDao() {})
        var confirmedParentId: String? = "unset"
        var confirmedZone: String? = null

        val rootBox = MoveBoxSheetTestFixture.boxTrasteroParent

        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                MoveBoxSheet(
                    boxToMove = rootBox,
                    allBoxes = MoveBoxSheetTestFixture.allBoxes,
                    allZones = MoveBoxSheetTestFixture.allZones,
                    allItems = MoveBoxSheetTestFixture.allItems,
                    validator = { bId, targetId ->
                        validatorUseCase.isValidMove(bId, targetId, MoveBoxSheetTestFixture.allBoxes)
                    },
                    onConfirm = { targetParentId, targetZone ->
                        confirmedParentId = targetParentId
                        confirmedZone = targetZone
                    },
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // Root box preserves all 3 items across its 3 descendant subboxes
        composeTestRule.onNodeWithText("Conserva 3 objetos y 3 subcajas al moverse", useUnmergedTree = true).assertIsDisplayed()

        // Switch to "A raíz (Zona)" mode
        composeTestRule.onNodeWithTag("move_box_chip_root", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()

        // Already at root in Trastero -> Confirm stays disabled and shows Ubicación actual
        composeTestRule.onNodeWithTag("move_box_root_zone_card_Trastero", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("confirm_move_box_button", useUnmergedTree = true).assertIsNotEnabled()

        // Select Garaje -> Confirm becomes enabled and preview updates
        composeTestRule.onNodeWithTag("move_box_root_zone_card_Garaje", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("confirm_move_box_button", useUnmergedTree = true).assertIsEnabled()
        composeTestRule.onNodeWithText("Garaje · Raíz de zona (nivel principal)", useUnmergedTree = true).assertIsDisplayed()

        // Capture screenshot in root-zone mode at 411dp
        MoveBoxSheetTestFixture.saveCaptureIfRequested(
            composeTestRule,
            tag = "move_box_sheet",
            fileName = "move_box_sheet_root_zones_411dp.png"
        )

        composeTestRule.onNodeWithTag("confirm_move_box_button", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()

        assertNull(confirmedParentId)
        assertEquals("Garaje", confirmedZone)
    }

    @Test
    fun allEntryPointsInMainInventoryScreenOpenMoveBoxSheetAndPropagateZoneEndToEnd(): Unit = runBlocking {
        val vm = InventoryViewModel(app)
        var seedWait = 0
        while (db.boxDao().getAllBoxesSync().isEmpty() && seedWait < 40) {
            delay(25)
            seedWait++
        }
        db.itemDao().deleteAllItems()
        db.boxDao().deleteAllBoxes()
        db.zoneDao().deleteAllZones()

        db.zoneDao().insertZones(MoveBoxSheetTestFixture.allZones)
        db.boxDao().insertBoxes(MoveBoxSheetTestFixture.allBoxes)
        db.itemDao().insertItems(
            listOf(
                ItemEntity(id = "it_root_src", name = "Taladro Pro", boxId = "bx_move_source", zone = "Trastero"),
                ItemEntity(id = "it_gc_src", name = "Broca 8mm", boxId = "bx_move_grandchild", zone = "Trastero")
            )
        )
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
            val ready = composeTestRule.onAllNodesWithText("Estantería Trastero", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
            if (ready) break
            delay(25)
            attempts++
        }

        // 1. Entry point: POR_ZONAS -> box menu -> "Mover caja" opens MoveBoxSheet
        composeTestRule.onNodeWithTag("box_menu_bx_trastero_root", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Mover caja", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("move_box_sheet", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("close_move_box_sheet_btn", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()

        // 2. Entry point: TODAS_LAS_CAJAS -> box menu -> "Mover caja" opens MoveBoxSheet
        vm.setGroupingMode(BoxGroupingMode.TODAS_LAS_CAJAS)
        ShadowLooper.idleMainLooper()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("box_menu_bx_trastero_root", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Mover caja", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("move_box_sheet", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("close_move_box_sheet_btn", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()

        // 3. Entry point: SearchScreen -> box menu -> "Mover caja" opens MoveBoxSheet
        vm.openQuickSearch()
        vm.setSearchQuery("Armario Estudio")
        ShadowLooper.idleMainLooper()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithTag("box_menu_bx_estudio_dest", useUnmergedTree = true)
            .onLast()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Mover caja", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("move_box_sheet", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("close_move_box_sheet_btn", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        vm.closeSearchOverlay()
        ShadowLooper.idleMainLooper()
        composeTestRule.waitForIdle()

        // 4. Entry point: Inside a Box -> Subbox menu & "Mover de Zona" button open MoveBoxSheet
        vm.openBox("bx_trastero_root")
        ShadowLooper.idleMainLooper()
        composeTestRule.waitForIdle()

        // Subbox menu
        composeTestRule.onNodeWithTag("box_menu_bx_move_source", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Mover caja", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("move_box_sheet", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("close_move_box_sheet_btn", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()

        // "Mover de Zona" button inside parent box -> move Caja Herramientas's parent (Estantería Trastero) to root in Garaje
        composeTestRule.onNodeWithText("Mover de Zona", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("move_box_sheet", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("move_box_chip_root", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("move_box_root_zone_card_Garaje", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("confirm_move_box_button", useUnmergedTree = true).performClick()

        var wait = 0
        while (db.boxDao().getBoxById("bx_move_grandchild")?.zone != "Garaje" && wait < 80) {
            ShadowLooper.idleMainLooper()
            delay(25)
            wait++
        }

        // Verify entire 4-box hierarchy and contained items inherited "Garaje" while keeping boxIds & parent links
        assertEquals("Garaje", db.boxDao().getBoxById("bx_trastero_root")?.zone)
        assertEquals("Garaje", db.boxDao().getBoxById("bx_move_source")?.zone)
        assertEquals("Garaje", db.boxDao().getBoxById("bx_move_child")?.zone)
        assertEquals("Garaje", db.boxDao().getBoxById("bx_move_grandchild")?.zone)
        assertEquals("bx_trastero_root", db.boxDao().getBoxById("bx_move_source")?.parentBoxId)
        assertEquals("bx_move_source", db.boxDao().getBoxById("bx_move_child")?.parentBoxId)
        assertEquals("bx_move_child", db.boxDao().getBoxById("bx_move_grandchild")?.parentBoxId)
        assertEquals("bx_move_source", db.itemDao().getItemById("it_root_src")?.boxId)
        assertEquals("Garaje", db.itemDao().getItemById("it_root_src")?.zone)
        assertEquals("bx_move_grandchild", db.itemDao().getItemById("it_gc_src")?.boxId)
        assertEquals("Garaje", db.itemDao().getItemById("it_gc_src")?.zone)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h884dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MoveBoxSheet390dpRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun moveBoxSheetFitsCleanlyAt390dpInBothTreeAndRootModes() {
        var sheetValue: SheetValue? = null
        composeTestRule.setContent {
            val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            sheetValue = state.currentValue
            MyApplicationTheme(darkTheme = true) {
                MoveBoxSheet(
                    boxToMove = MoveBoxSheetTestFixture.boxToMove,
                    allBoxes = MoveBoxSheetTestFixture.allBoxes,
                    allZones = MoveBoxSheetTestFixture.allZones,
                    allItems = MoveBoxSheetTestFixture.allItems,
                    sheetState = state,
                    validator = { bId, targetId ->
                        MoveBoxUseCase(
                            boxDao = object : com.example.data.local.dao.BoxDao {
                                override fun getAllValidItemPhotos() = error("unused")
                                override fun getRootBoxesWithCounts() = error("unused")
                                override fun getRootBoxesWithCountsByNameAsc() = error("unused")
                                override fun getRootBoxesWithCountsByCreatedAsc() = error("unused")
                                override fun getRootBoxesWithCountsByRecentDesc() = error("unused")
                                override fun getChildBoxesWithCounts(parentId: String) = error("unused")
                                override fun getChildBoxesWithCountsByNameAsc(parentId: String) = error("unused")
                                override fun getChildBoxesWithCountsByCreatedAsc(parentId: String) = error("unused")
                                override fun getChildBoxesWithCountsByRecentDesc(parentId: String) = error("unused")
                                override suspend fun getBoxById(id: String) = null
                                override fun getBoxFlowById(id: String) = error("unused")
                                override fun getAllBoxes() = error("unused")
                                override fun getAllBoxesByCreatedAsc() = error("unused")
                                override fun getAllBoxesByRecentDesc() = error("unused")
                                override suspend fun getAllBoxesSync() = MoveBoxSheetTestFixture.allBoxes
                                override fun getBoxHierarchy(boxId: String) = error("unused")
                                override fun getBoxWithItems(boxId: String) = error("unused")
                                override fun getBoxWithChildren(boxId: String) = error("unused")
                                override fun getRootBoxesHierarchy() = error("unused")
                                override suspend fun insertBox(box: BoxEntity) {}
                                override suspend fun insertBoxes(boxes: List<BoxEntity>) {}
                                override suspend fun updateBox(box: BoxEntity) {}
                                override suspend fun deleteBox(box: BoxEntity) {}
                                override suspend fun deleteBoxById(boxId: String) {}
                                override suspend fun deleteAllBoxes() {}
                                override fun getTotalBoxesCount() = error("unused")
                                override fun getAllZones() = error("unused")
                                override suspend fun renameZoneInBoxes(oldName: String, newName: String) {}
                                override suspend fun renameZoneInBoxesIgnoreCase(oldName: String, newName: String) {}
                                override suspend fun clearZoneInBoxes(name: String) {}
                                override suspend fun clearZoneInBoxesIgnoreCase(name: String) {}
                                override suspend fun updateBoxesZone(boxIds: List<String>, zone: String?) {}
                                override fun searchBoxes(query: String) = error("unused")
                            }
                        ).isValidMove(bId, targetId, MoveBoxSheetTestFixture.allBoxes)
                    },
                    onConfirm = { _, _ -> },
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        assertEquals(SheetValue.Expanded, sheetValue)
        MoveBoxSheetTestFixture.assertSheetLayoutFits(
            composeTestRule,
            maxViewportHeightDp = 884f,
            minExplorerHeightDp = 380f
        )
        composeTestRule.onNodeWithTag("move_box_cancel_btn", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("confirm_move_box_button", useUnmergedTree = true).assertIsDisplayed()

        MoveBoxSheetTestFixture.saveCaptureIfRequested(
            composeTestRule,
            tag = "move_box_sheet",
            fileName = "move_box_sheet_tree_390dp.png"
        )

        // Scroll to last destination at 390dp and ensure actions remain pinned
        composeTestRule.onNodeWithTag("move_box_tree_list", useUnmergedTree = true)
            .performScrollToNode(hasTestTag("move_box_target_bx_garaje_dest"))
        composeTestRule.onNodeWithTag("move_box_target_bx_garaje_dest", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("confirm_move_box_button", useUnmergedTree = true).assertIsDisplayed()

        // Switch to Root mode and confirm layout still fits cleanly at 390dp
        composeTestRule.onNodeWithTag("move_box_chip_root", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        MoveBoxSheetTestFixture.assertSheetLayoutFits(
            composeTestRule,
            maxViewportHeightDp = 884f,
            minExplorerHeightDp = 380f
        )
        composeTestRule.onNodeWithTag("move_box_root_zone_card_Estudio", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Estudio · Raíz de zona (nivel principal)", useUnmergedTree = true).assertIsDisplayed()

        MoveBoxSheetTestFixture.saveCaptureIfRequested(
            composeTestRule,
            tag = "move_box_sheet",
            fileName = "move_box_sheet_root_zones_390dp.png"
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h640dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MoveBoxSheetCompact640dpRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun moveBoxSheetAdaptsToCompactScreenAndSearchInputWithoutHidingActions() {
        var confirmedParentId: String? = null
        var confirmedZone: String? = null

        composeTestRule.setContent {
            val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            MyApplicationTheme(darkTheme = true) {
                MoveBoxSheet(
                    boxToMove = MoveBoxSheetTestFixture.boxToMove,
                    allBoxes = MoveBoxSheetTestFixture.allBoxes,
                    allZones = MoveBoxSheetTestFixture.allZones,
                    allItems = MoveBoxSheetTestFixture.allItems,
                    sheetState = state,
                    validator = { bId, targetId ->
                        MoveBoxUseCase(
                            boxDao = object : com.example.data.local.dao.BoxDao {
                                override fun getAllValidItemPhotos() = error("unused")
                                override fun getRootBoxesWithCounts() = error("unused")
                                override fun getRootBoxesWithCountsByNameAsc() = error("unused")
                                override fun getRootBoxesWithCountsByCreatedAsc() = error("unused")
                                override fun getRootBoxesWithCountsByRecentDesc() = error("unused")
                                override fun getChildBoxesWithCounts(parentId: String) = error("unused")
                                override fun getChildBoxesWithCountsByNameAsc(parentId: String) = error("unused")
                                override fun getChildBoxesWithCountsByCreatedAsc(parentId: String) = error("unused")
                                override fun getChildBoxesWithCountsByRecentDesc(parentId: String) = error("unused")
                                override suspend fun getBoxById(id: String) = null
                                override fun getBoxFlowById(id: String) = error("unused")
                                override fun getAllBoxes() = error("unused")
                                override fun getAllBoxesByCreatedAsc() = error("unused")
                                override fun getAllBoxesByRecentDesc() = error("unused")
                                override suspend fun getAllBoxesSync() = MoveBoxSheetTestFixture.allBoxes
                                override fun getBoxHierarchy(boxId: String) = error("unused")
                                override fun getBoxWithItems(boxId: String) = error("unused")
                                override fun getBoxWithChildren(boxId: String) = error("unused")
                                override fun getRootBoxesHierarchy() = error("unused")
                                override suspend fun insertBox(box: BoxEntity) {}
                                override suspend fun insertBoxes(boxes: List<BoxEntity>) {}
                                override suspend fun updateBox(box: BoxEntity) {}
                                override suspend fun deleteBox(box: BoxEntity) {}
                                override suspend fun deleteBoxById(boxId: String) {}
                                override suspend fun deleteAllBoxes() {}
                                override fun getTotalBoxesCount() = error("unused")
                                override fun getAllZones() = error("unused")
                                override suspend fun renameZoneInBoxes(oldName: String, newName: String) {}
                                override suspend fun renameZoneInBoxesIgnoreCase(oldName: String, newName: String) {}
                                override suspend fun clearZoneInBoxes(name: String) {}
                                override suspend fun clearZoneInBoxesIgnoreCase(name: String) {}
                                override suspend fun updateBoxesZone(boxIds: List<String>, zone: String?) {}
                                override fun searchBoxes(query: String) = error("unused")
                            }
                        ).isValidMove(bId, targetId, MoveBoxSheetTestFixture.allBoxes)
                    },
                    onConfirm = { targetParentId, targetZone ->
                        confirmedParentId = targetParentId
                        confirmedZone = targetZone
                    },
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        MoveBoxSheetTestFixture.assertSheetLayoutFits(
            composeTestRule,
            maxViewportHeightDp = 640f,
            minExplorerHeightDp = 140f
        )
        composeTestRule.onNodeWithTag("move_box_cancel_btn", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("confirm_move_box_button", useUnmergedTree = true).assertIsDisplayed()

        MoveBoxSheetTestFixture.saveCaptureIfRequested(
            composeTestRule,
            tag = "move_box_sheet",
            fileName = "move_box_sheet_compact_360x640dp.png"
        )

        // Focus search input and filter while keeping explorer and bottom actions cleanly separated
        composeTestRule.onNodeWithTag("move_box_search_input", useUnmergedTree = true).performClick()
        composeTestRule.onNodeWithTag("move_box_search_input", useUnmergedTree = true).performTextInput("Banco")
        composeTestRule.waitForIdle()

        MoveBoxSheetTestFixture.assertSheetLayoutFits(
            composeTestRule,
            maxViewportHeightDp = 640f,
            minExplorerHeightDp = 140f
        )
        composeTestRule.onNodeWithTag("move_box_target_bx_garaje_dest", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("confirm_move_box_button", useUnmergedTree = true).assertIsEnabled().performClick()
        composeTestRule.waitForIdle()

        assertEquals("bx_garaje_dest", confirmedParentId)
        assertEquals("Garaje", confirmedZone)
    }
}
