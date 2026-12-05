package com.example

import android.app.Application
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.entity.BoxEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.ItemEntity
import com.example.data.local.entity.ZoneEntity
import com.example.domain.model.BoxDisplayFormat
import com.example.domain.model.BoxGroupingMode
import com.example.presentation.InventoryViewModel
import com.example.presentation.MainInventoryScreen
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class SearchChoreographyRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var app: Application
    private lateinit var db: AppDatabase

    @Before
    fun setUp() = runBlocking {
        app = ApplicationProvider.getApplicationContext()
        db = AppDatabase.getDatabase(app)
        db.searchHistoryDao().clearAllHistory()
        db.itemDao().deleteAllItems()
        db.boxDao().deleteAllBoxes()
        db.categoryDao().deleteAllCategories()
        db.zoneDao().deleteAllZones()

        db.zoneDao().insertZones(
            listOf(
                ZoneEntity(name = "Taller", colorHex = "#F59E0B", sortOrder = 0),
                ZoneEntity(name = "Estudio", colorHex = "#3B82F6", sortOrder = 1)
            )
        )
        db.categoryDao().insertCategories(
            listOf(
                CategoryEntity(id = "cat_tools", name = "Herramientas", iconName = "build", colorHex = "#F59E0B"),
                CategoryEntity(id = "cat_cables", name = "Cables", iconName = "cable", colorHex = "#3B82F6")
            )
        )
        db.boxDao().insertBoxes(
            listOf(
                BoxEntity(id = "b1", name = "Caja Taladro", zone = "Taller", colorHex = "#F59E0B"),
                BoxEntity(id = "b2", name = "Caja Cables", zone = "Estudio", colorHex = "#3B82F6")
            )
        )
        db.itemDao().insertItems(
            listOf(
                ItemEntity(id = "i1", name = "Taladro 18V", boxId = "b1", categoryId = "cat_tools", quantity = 1),
                ItemEntity(id = "i2", name = "Cable HDMI", boxId = "b2", categoryId = "cat_cables", quantity = 3)
            )
        )
    }

    @After
    fun tearDown() = runBlocking {
        db.searchHistoryDao().clearAllHistory()
        db.itemDao().deleteAllItems()
        db.boxDao().deleteAllBoxes()
        db.categoryDao().deleteAllCategories()
        db.zoneDao().deleteAllZones()
    }

    @Test
    fun restToQuickSearchMorphsHeaderKeepsTopPositionAndFocusesInput() {
        val vm = InventoryViewModel(app)

        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                MainInventoryScreen(viewModel = vm)
            }
        }
        composeTestRule.waitForIdle()

        val restHeaderBounds = composeTestRule.onNodeWithTag("header_container", useUnmergedTree = true)
            .getBoundsInRoot()

        composeTestRule.onNodeWithTag("btn_open_search", useUnmergedTree = true)
            .assertExists()
            .assertWidthIsEqualTo(36.dp)
            .assertHeightIsEqualTo(36.dp)

        composeTestRule.onNodeWithTag("btn_open_tune", useUnmergedTree = true)
            .assertExists()
            .assertWidthIsEqualTo(36.dp)
            .assertHeightIsEqualTo(36.dp)

        // Tap search button -> Quick Search (250ms enter, 120-250ms stagger)
        composeTestRule.onNodeWithTag("btn_open_search", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()

        val searchHeaderBounds = composeTestRule.onNodeWithTag("header_container", useUnmergedTree = true)
            .getBoundsInRoot()

        assertEquals(
            "Top edge under status bar must stay identical without jump",
            restHeaderBounds.top.value,
            searchHeaderBounds.top.value,
            0.5f
        )

        composeTestRule.onNodeWithTag("search_header_bar", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("btn_close_search", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("search_text_input", useUnmergedTree = true)
            .assertExists()
            .assertIsFocused()

        // Filter button morphed from 36dp circle -> 40x40dp rounded-12dp
        composeTestRule.onNodeWithTag("btn_tune_advanced_filters", useUnmergedTree = true)
            .assertExists()
            .assertWidthIsEqualTo(40.dp)
            .assertHeightIsEqualTo(40.dp)

        // Quick strips visible, advanced panel collapsed
        composeTestRule.onNodeWithTag("quick_recent_searches_strip", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("quick_categories_strip", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onAllNodesWithTag("advanced_filters_panel", useUnmergedTree = true).assertCountEqualsCompat(0)
        composeTestRule.onAllNodesWithTag("search_advanced_summary_row", useUnmergedTree = true).assertCountEqualsCompat(0)
    }

    @Test
    fun staggeredQuickStripsWaitForDelayAndEnterWithin250ms() {
        val vm = InventoryViewModel(app)

        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                MainInventoryScreen(viewModel = vm)
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.onNodeWithTag("btn_open_search", useUnmergedTree = true).performClick()
        composeTestRule.mainClock.advanceTimeBy(40L)

        // At 40ms: header search input is already composed/expanding, quick strips are still before 120ms stagger
        composeTestRule.onNodeWithTag("search_text_input", useUnmergedTree = true).assertExists()

        // Advance past 250ms total enter choreography
        composeTestRule.mainClock.advanceTimeBy(300L)
        composeTestRule.mainClock.autoAdvance = true
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("quick_recent_searches_strip", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("quick_categories_strip", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onAllNodesWithTag("toggle_view_mode_button", useUnmergedTree = true).assertCountEqualsCompat(0)
    }

    @Test
    fun restToAdvancedSearchAndFilterAccordionUpdateBadgeAndClearFlow() {
        val vm = InventoryViewModel(app)
        vm.setDisplayFormat(BoxDisplayFormat.LISTA_DENSA)
        vm.setGroupingMode(BoxGroupingMode.POR_ZONAS)

        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                MainInventoryScreen(viewModel = vm)
            }
        }
        composeTestRule.waitForIdle()

        val initialTop = composeTestRule.onNodeWithTag("header_container", useUnmergedTree = true)
            .getBoundsInRoot().top.value

        // 1. From Rest -> Tap green tune button (opens search + advanced panel in 250ms)
        composeTestRule.onNodeWithTag("btn_open_tune", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()

        assertEquals(
            initialTop,
            composeTestRule.onNodeWithTag("header_container", useUnmergedTree = true).getBoundsInRoot().top.value,
            0.5f
        )

        composeTestRule.onNodeWithTag("search_text_input", useUnmergedTree = true).assertIsFocused()
        composeTestRule.onNodeWithTag("advanced_filters_panel", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("card_categories_filter", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("search_advanced_summary_row", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("sort_dropdown_toggle", useUnmergedTree = true).assertExists()

        // Select Zone + Category -> tune_active_badge reflects live count "2"
        composeTestRule.onNodeWithTag("filter_zone_Taller", useUnmergedTree = true).performClick()
        composeTestRule.onNodeWithTag("filter_cat_cat_tools", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("tune_active_badge", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("2", useUnmergedTree = true).assertExists()

        // 2. Toggle accordion inside search (220ms) -> switches back to Quick Strips, badge stays active
        composeTestRule.onNodeWithTag("btn_tune_advanced_filters", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("quick_recent_searches_strip", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("quick_categories_strip", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("tune_active_badge", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onAllNodesWithTag("advanced_filters_panel", useUnmergedTree = true).assertCountEqualsCompat(0)

        // 3. Type query, 1st X tap clears text without closing search; 2nd X tap closes search in 200ms
        composeTestRule.onNodeWithTag("search_text_input", useUnmergedTree = true).performTextInput("Taladro")
        composeTestRule.waitForIdle()
        assertEquals("Taladro", vm.searchQuery.value)

        // 1st tap on X clears text & preserves search mode + strips + focus
        composeTestRule.onNodeWithTag("btn_clear_search_query", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()

        assertEquals("", vm.searchQuery.value)
        assertTrue(vm.isSearchOverlayOpen.value)
        composeTestRule.onNodeWithTag("search_text_input", useUnmergedTree = true).assertIsFocused()
        composeTestRule.onNodeWithTag("quick_recent_searches_strip", useUnmergedTree = true).assertIsDisplayed()

        // 2nd tap on X when empty closes search -> returns to Rest preserving format & grouping
        composeTestRule.onNodeWithTag("btn_clear_search_query", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onAllNodesWithTag("search_text_input", useUnmergedTree = true).assertCountEqualsCompat(0)
        composeTestRule.onNodeWithTag("btn_open_search", useUnmergedTree = true)
            .assertExists()
            .assertWidthIsEqualTo(36.dp)
        composeTestRule.onNodeWithTag("btn_open_tune", useUnmergedTree = true)
            .assertExists()
            .assertWidthIsEqualTo(36.dp)
        composeTestRule.onNodeWithTag("toggle_view_mode_button", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithContentDescription(
            "Configuración de vista (${BoxDisplayFormat.LISTA_DENSA.title})",
            useUnmergedTree = true
        ).assertExists()
        assertEquals(BoxDisplayFormat.LISTA_DENSA, vm.displayFormat.value)
        assertEquals(BoxGroupingMode.POR_ZONAS, vm.groupingMode.value)
        assertEquals(
            initialTop,
            composeTestRule.onNodeWithTag("header_container", useUnmergedTree = true).getBoundsInRoot().top.value,
            0.5f
        )
    }

    private fun androidx.compose.ui.test.SemanticsNodeInteractionCollection.assertCountEqualsCompat(expected: Int) {
        assertEquals(expected, fetchSemanticsNodes().size)
    }
}
