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
import com.example.presentation.components.MoveItemSheet
import com.example.presentation.components.formatBoxCode
import com.example.ui.theme.MyApplicationTheme
import java.io.File
import java.io.FileOutputStream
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

private object MoveItemSheetTestFixture {
    val zoneEstudio = ZoneEntity(name = "Estudio Norte", iconKey = "desk", colorHex = "#8B5CF6", sortOrder = 0)
    val zoneTrastero = ZoneEntity(name = "Trastero Principal", iconKey = "shelves", colorHex = "#F59E0B", sortOrder = 1)
    val zoneGaraje = ZoneEntity(name = "Garaje", iconKey = "garage", colorHex = "#3B82F6", sortOrder = 2)
    val allZones = listOf(zoneEstudio, zoneTrastero, zoneGaraje)

    val boxArmario = BoxEntity(
        id = "bx_armario_est",
        name = "Armario Estudio",
        parentBoxId = null,
        zone = "Estudio Norte",
        colorHex = "#8B5CF6",
        iconName = "inventory_2",
        sortOrder = 0
    )
    val boxSubAudio = BoxEntity(
        id = "bx_sub_audio",
        name = "Subcaja Audio & Óptica",
        parentBoxId = "bx_armario_est",
        zone = "Estudio Norte",
        colorHex = "#A855F7",
        iconName = "headphones",
        sortOrder = 0
    )
    val boxCables = BoxEntity(
        id = "bx_cables",
        name = "Cables & Conexiones",
        parentBoxId = null,
        zone = "Estudio Norte",
        colorHex = "#3B82F6",
        iconName = "cable",
        sortOrder = 1
    )
    val boxHerramientas = BoxEntity(
        id = "bx_herramientas",
        name = "Caja de Herramientas",
        parentBoxId = null,
        zone = "Trastero Principal",
        colorHex = "#F59E0B",
        iconName = "build",
        sortOrder = 2
    )
    val boxDocs = BoxEntity(
        id = "bx_docs",
        name = "Documentación Antigua",
        parentBoxId = null,
        zone = "Trastero Principal",
        colorHex = "#14B8A6",
        iconName = "folder",
        sortOrder = 3
    )
    val boxFacturas = BoxEntity(
        id = "bx_facturas",
        name = "Subcaja Facturas 2024",
        parentBoxId = "bx_docs",
        zone = "Trastero Principal",
        colorHex = "#06B6D4",
        iconName = "description",
        sortOrder = 0
    )
    val boxBancoGaraje = BoxEntity(
        id = "bx_banco_garaje",
        name = "Banco Garaje",
        parentBoxId = null,
        zone = "Garaje",
        colorHex = "#3B82F6",
        iconName = "build",
        sortOrder = 4
    )

    val allBoxes = listOf(
        boxArmario,
        boxSubAudio,
        boxCables,
        boxHerramientas,
        boxDocs,
        boxFacturas,
        boxBancoGaraje
    )

    val itemInSubbox = ItemEntity(
        id = "it_cam_1",
        name = "Cámara Sony Alpha A7 IV",
        boxId = "bx_sub_audio",
        zone = "Estudio Norte",
        primaryPhotoUri = null
    )

    val looseItemInEstudio = ItemEntity(
        id = "it_tripode_loose",
        name = "Trípode Carbono",
        boxId = null,
        zone = "Estudio Norte",
        primaryPhotoUri = null
    )

    fun saveCapture(rule: ComposeContentTestRule, fileName: String) {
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
                ?: error("No laid-out window view found for $fileName")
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
        maxViewportHeightDp: Float,
        minExplorerHeightDp: Float
    ) {
        val sheetBounds = rule.onNodeWithTag("move_item_sheet", useUnmergedTree = true).getBoundsInRoot()
        val contentBounds = rule.onNodeWithTag("move_item_sheet_content", useUnmergedTree = true).getBoundsInRoot()
        val summaryBounds = rule.onNodeWithTag("move_item_location_summary_card", useUnmergedTree = true).getBoundsInRoot()
        val previewBounds = rule.onNodeWithTag("move_item_destination_preview", useUnmergedTree = true).getBoundsInRoot()
        val searchBounds = rule.onNodeWithTag("move_item_search_input", useUnmergedTree = true).getBoundsInRoot()
        val chipsRowBounds = rule.onNodeWithTag("move_item_zone_chips_row", useUnmergedTree = true).getBoundsInRoot()
        val explorerBounds = rule.onNodeWithTag("move_item_explorer_container", useUnmergedTree = true).getBoundsInRoot()
        val cancelBounds = rule.onNodeWithTag("move_item_cancel_btn", useUnmergedTree = true).getBoundsInRoot()
        val confirmBounds = rule.onNodeWithTag("confirm_move_item_button", useUnmergedTree = true).getBoundsInRoot()

        val explorerHeight = explorerBounds.bottom - explorerBounds.top
        assertTrue("Summary ($summaryBounds) must contain preview ($previewBounds)", previewBounds.bottom <= summaryBounds.bottom)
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
class MoveItemSheetRobolectricTest {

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
    fun moveItemSheetDisplaysHierarchySearchZoneFiltersExpandCollapseAndConfirmsMove() {
        var confirmCalls = 0
        var confirmedBoxId: String? = "unset"
        var confirmedZone: String? = null

        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                MoveItemSheet(
                    itemToMove = MoveItemSheetTestFixture.itemInSubbox,
                    allBoxes = MoveItemSheetTestFixture.allBoxes,
                    allZones = MoveItemSheetTestFixture.allZones,
                    onConfirm = { targetBoxId, targetZone ->
                        confirmCalls++
                        confirmedBoxId = targetBoxId
                        confirmedZone = targetZone
                    },
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // Header, summary card, real current path & initial state
        composeTestRule.onNodeWithText("Cambiar de Caja", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Localiza por zona, caja o subcaja", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Cámara Sony Alpha A7 IV", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Selecciona un destino nuevo", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("confirm_move_item_button", useUnmergedTree = true).assertIsNotEnabled()

        MoveItemSheetTestFixture.assertSheetLayoutFits(
            composeTestRule,
            maxViewportHeightDp = 915f,
            minExplorerHeightDp = 420f
        )

        // Indentation increases for subbox inside Armario Estudio
        val parentBounds = composeTestRule.onNodeWithTag("move_item_target_bx_armario_est", useUnmergedTree = true).getBoundsInRoot()
        val subBounds = composeTestRule.onNodeWithTag("move_item_target_bx_sub_audio", useUnmergedTree = true).getBoundsInRoot()
        assertTrue("Subbox ($subBounds) must be indented relative to parent ($parentBounds)", subBounds.left > parentBounds.left)

        // Current subbox is marked "Actual" and clicking it keeps confirm disabled
        composeTestRule.onNodeWithText("Actual", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("move_item_target_bx_sub_audio", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("confirm_move_item_button", useUnmergedTree = true).assertIsNotEnabled()

        // Expand/collapse subboxes
        composeTestRule.onNodeWithTag("move_item_expand_bx_armario_est", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithTag("move_item_target_bx_sub_audio", useUnmergedTree = true).assertCountEquals(0)
        composeTestRule.onNodeWithTag("move_item_expand_bx_armario_est", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("move_item_target_bx_sub_audio", useUnmergedTree = true).assertExists()

        // Scroll to the very last destination (Garaje) while bottom buttons remain pinned
        composeTestRule.onNodeWithTag("move_item_tree_list", useUnmergedTree = true)
            .performScrollToNode(hasTestTag("move_item_target_bx_banco_garaje"))
        composeTestRule.onNodeWithTag("move_item_target_bx_banco_garaje", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("confirm_move_item_button", useUnmergedTree = true).assertIsDisplayed()

        // Zone filter chip narrows to Trastero Principal
        composeTestRule.onNodeWithTag("move_item_chip_zone_Trastero Principal", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("move_item_target_bx_docs", useUnmergedTree = true).assertExists()
        composeTestRule.onAllNodesWithTag("move_item_target_bx_banco_garaje", useUnmergedTree = true).assertCountEquals(0)

        // Reset filter to "Todas" and search by subbox #BX- code preserving parent
        composeTestRule.onNodeWithTag("move_item_chip_zone_all", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        val facturasCode = formatBoxCode("bx_facturas")
        composeTestRule.onNodeWithTag("move_item_search_input", useUnmergedTree = true).performTextInput(facturasCode)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("move_item_target_bx_docs", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("move_item_target_bx_facturas", useUnmergedTree = true).assertExists()
        composeTestRule.onAllNodesWithTag("move_item_target_bx_banco_garaje", useUnmergedTree = true).assertCountEquals(0)

        // Clear search button restores full list and selecting Armario Estudio enables confirm
        composeTestRule.onNodeWithTag("move_item_clear_search_btn", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("move_item_tree_list", useUnmergedTree = true)
            .performScrollToNode(hasTestTag("move_item_target_bx_armario_est"))
        composeTestRule.onNodeWithTag("move_item_target_bx_armario_est", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("confirm_move_item_button", useUnmergedTree = true).assertIsEnabled()
        composeTestRule.onNodeWithText(
            "Destino: Estudio Norte › Armario Estudio (${formatBoxCode("bx_armario_est")})",
            useUnmergedTree = true
        ).assertIsDisplayed()

        // Capture 411dp tree mode screenshot
        MoveItemSheetTestFixture.saveCapture(composeTestRule, "move_item_sheet_tree_411dp.png")

        // Double tap confirm triggers onConfirm exactly once
        composeTestRule.onNodeWithTag("confirm_move_item_button", useUnmergedTree = true).performClick()
        composeTestRule.onNodeWithTag("confirm_move_item_button", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()

        assertEquals(1, confirmCalls)
        assertEquals("bx_armario_est", confirmedBoxId)
        assertEquals("Estudio Norte", confirmedZone)
    }

    @Test
    fun moveItemSheetSupportsMovingLooseToZoneAndFromLooseToBox() {
        var confirmedBoxId: String? = "unset"
        var confirmedZone: String? = null

        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                MoveItemSheet(
                    itemToMove = MoveItemSheetTestFixture.looseItemInEstudio,
                    allBoxes = MoveItemSheetTestFixture.allBoxes,
                    allZones = MoveItemSheetTestFixture.allZones,
                    onConfirm = { targetBoxId, targetZone ->
                        confirmedBoxId = targetBoxId
                        confirmedZone = targetZone
                    },
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // Loose item starts in "Sin caja (Zona)" with Estudio Norte marked Actual and Confirm disabled
        composeTestRule.onNodeWithTag("move_item_zone_list", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("confirm_move_item_button", useUnmergedTree = true).assertIsNotEnabled()
        composeTestRule.onNodeWithTag("move_item_zone_card_Estudio Norte", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("move_item_zone_card_Garaje", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("confirm_move_item_button", useUnmergedTree = true).assertIsEnabled()
        composeTestRule.onNodeWithText("Destino: Garaje (Sin caja)", useUnmergedTree = true).assertIsDisplayed()

        MoveItemSheetTestFixture.saveCapture(composeTestRule, "move_item_sheet_loose_zone_411dp.png")

        composeTestRule.onNodeWithTag("confirm_move_item_button", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()

        assertNull(confirmedBoxId)
        assertEquals("Garaje", confirmedZone)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h884dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MoveItemSheet390dpRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun moveItemSheetFitsCleanlyAt390dpInBothTreeAndLooseZoneModes() {
        var sheetValue: SheetValue? = null
        composeTestRule.setContent {
            val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            sheetValue = state.currentValue
            MyApplicationTheme(darkTheme = true) {
                MoveItemSheet(
                    itemToMove = MoveItemSheetTestFixture.itemInSubbox,
                    allBoxes = MoveItemSheetTestFixture.allBoxes,
                    allZones = MoveItemSheetTestFixture.allZones,
                    sheetState = state,
                    onConfirm = { _, _ -> },
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        assertEquals(SheetValue.Expanded, sheetValue)
        MoveItemSheetTestFixture.assertSheetLayoutFits(
            composeTestRule,
            maxViewportHeightDp = 884f,
            minExplorerHeightDp = 420f
        )

        // Select another box to show selected amber highlight at 390dp
        composeTestRule.onNodeWithTag("move_item_target_bx_armario_est", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        MoveItemSheetTestFixture.saveCapture(composeTestRule, "move_item_sheet_tree_390dp.png")

        // Scroll to last destination at 390dp and confirm actions remain visible
        composeTestRule.onNodeWithTag("move_item_tree_list", useUnmergedTree = true)
            .performScrollToNode(hasTestTag("move_item_target_bx_banco_garaje"))
        composeTestRule.onNodeWithTag("move_item_target_bx_banco_garaje", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("confirm_move_item_button", useUnmergedTree = true).assertIsDisplayed()

        // Switch to "Sin caja (Zona)" and capture
        composeTestRule.onNodeWithTag("move_item_chip_no_box", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        MoveItemSheetTestFixture.assertSheetLayoutFits(
            composeTestRule,
            maxViewportHeightDp = 884f,
            minExplorerHeightDp = 420f
        )
        composeTestRule.onNodeWithTag("move_item_zone_card_Trastero Principal", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        MoveItemSheetTestFixture.saveCapture(composeTestRule, "move_item_sheet_loose_zone_390dp.png")
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h640dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MoveItemSheetCompact640dpRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun moveItemSheetAdaptsToCompactScreenAndSearchWithoutHidingActions() {
        var confirmedBoxId: String? = null
        var confirmedZone: String? = null

        composeTestRule.setContent {
            val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            MyApplicationTheme(darkTheme = true) {
                MoveItemSheet(
                    itemToMove = MoveItemSheetTestFixture.itemInSubbox,
                    allBoxes = MoveItemSheetTestFixture.allBoxes,
                    allZones = MoveItemSheetTestFixture.allZones,
                    sheetState = state,
                    onConfirm = { targetBoxId, targetZone ->
                        confirmedBoxId = targetBoxId
                        confirmedZone = targetZone
                    },
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        MoveItemSheetTestFixture.assertSheetLayoutFits(
            composeTestRule,
            maxViewportHeightDp = 640f,
            minExplorerHeightDp = 200f
        )
        composeTestRule.onNodeWithTag("move_item_cancel_btn", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("confirm_move_item_button", useUnmergedTree = true).assertIsDisplayed()

        MoveItemSheetTestFixture.saveCapture(composeTestRule, "move_item_sheet_compact_360x640dp.png")

        composeTestRule.onNodeWithTag("move_item_search_input", useUnmergedTree = true).performClick()
        composeTestRule.onNodeWithTag("move_item_search_input", useUnmergedTree = true).performTextInput("Banco")
        composeTestRule.waitForIdle()
        MoveItemSheetTestFixture.assertSheetLayoutFits(
            composeTestRule,
            maxViewportHeightDp = 640f,
            minExplorerHeightDp = 200f
        )
        composeTestRule.onNodeWithTag("move_item_target_bx_banco_garaje", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("confirm_move_item_button", useUnmergedTree = true).assertIsEnabled().performClick()
        composeTestRule.waitForIdle()

        assertEquals("bx_banco_garaje", confirmedBoxId)
        assertEquals("Garaje", confirmedZone)
    }
}
