package com.example

import android.app.Application
import android.content.Context
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.entity.BoxEntity
import com.example.data.local.entity.ItemEntity
import com.example.data.local.entity.ZoneEntity
import com.example.domain.model.BoxDisplayFormat
import com.example.domain.model.BoxGroupingMode
import com.example.presentation.InventoryViewModel
import com.example.presentation.MainInventoryScreen
import com.example.presentation.components.formatSubtitleForPopover
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class ViewConfigPhase1RobolectricTest {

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
    }

    @After
    fun tearDown(): Unit = runBlocking {
        db.itemDao().deleteAllItems()
        db.boxDao().deleteAllBoxes()
        db.zoneDao().deleteAllZones()
        app.getSharedPreferences("inventory_user_prefs", Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    @Test
    fun formatMemoryIsolatesObjetosFromBoxesAndPreservesSettingsDefault() {
        val vm = InventoryViewModel(app)
        assertEquals(BoxGroupingMode.POR_ZONAS, vm.groupingMode.value)
        assertEquals(BoxDisplayFormat.CUADRICULA, vm.displayFormat.value)
        assertEquals(BoxDisplayFormat.CUADRICULA, vm.boxDisplayFormat.value)

        // Switching to OBJETOS activates catalog's remembered format (DOSSIER by default)
        vm.setGroupingMode(BoxGroupingMode.OBJETOS)
        assertEquals(BoxDisplayFormat.DOSSIER, vm.displayFormat.value)
        assertEquals(BoxDisplayFormat.CUADRICULA, vm.boxDisplayFormat.value)

        // Selecting LISTA_DENSA in OBJETOS does not overwrite boxDisplayFormat or Settings boxViewMode
        vm.setDisplayFormat(BoxDisplayFormat.LISTA_DENSA)
        assertEquals(BoxDisplayFormat.LISTA_DENSA, vm.displayFormat.value)
        assertEquals(BoxDisplayFormat.LISTA_DENSA, vm.catalogDisplayFormat.value)
        assertEquals(BoxDisplayFormat.CUADRICULA, vm.boxDisplayFormat.value)
        assertEquals("Cuadrícula", vm.boxViewMode.value)

        // Updating Settings default box format while in OBJETOS preserves catalog's remembered format
        vm.setBoxDisplayFormat(BoxDisplayFormat.DOSSIER)
        assertEquals(BoxDisplayFormat.DOSSIER, vm.boxDisplayFormat.value)
        assertEquals("Dossier", vm.boxViewMode.value)
        assertEquals(BoxDisplayFormat.LISTA_DENSA, vm.displayFormat.value)

        // Switching to TODAS_LAS_CAJAS / POR_ZONAS restores box format (DOSSIER)
        vm.setGroupingMode(BoxGroupingMode.TODAS_LAS_CAJAS)
        assertEquals(BoxDisplayFormat.DOSSIER, vm.displayFormat.value)
        vm.setGroupingMode(BoxGroupingMode.POR_ZONAS)
        assertEquals(BoxDisplayFormat.DOSSIER, vm.displayFormat.value)

        // Switching back to OBJETOS restores catalog format (LISTA_DENSA)
        vm.setGroupingMode(BoxGroupingMode.OBJETOS)
        assertEquals(BoxDisplayFormat.LISTA_DENSA, vm.displayFormat.value)

        // Recreating ViewModel persists both formats and active grouping
        val vmRestored = InventoryViewModel(app)
        assertEquals(BoxGroupingMode.OBJETOS, vmRestored.groupingMode.value)
        assertEquals(BoxDisplayFormat.LISTA_DENSA, vmRestored.displayFormat.value)
        assertEquals(BoxDisplayFormat.DOSSIER, vmRestored.boxDisplayFormat.value)
    }

    @Test
    fun gridDensityDescriptionsReflectConfiguredColumnsAcrossAllThreeGroupings() {
        assertEquals(
            "2 columnas con foto de portada",
            formatSubtitleForPopover(BoxDisplayFormat.CUADRICULA, BoxGroupingMode.POR_ZONAS, 2, true)
        )
        assertEquals(
            "3 columnas con foto de portada",
            formatSubtitleForPopover(BoxDisplayFormat.CUADRICULA, BoxGroupingMode.POR_ZONAS, 3, true)
        )
        assertEquals(
            "2 columnas con foto y etiquetas",
            formatSubtitleForPopover(BoxDisplayFormat.CUADRICULA, BoxGroupingMode.TODAS_LAS_CAJAS, 2, true)
        )
        assertEquals(
            "3 columnas con foto y etiquetas",
            formatSubtitleForPopover(BoxDisplayFormat.CUADRICULA, BoxGroupingMode.TODAS_LAS_CAJAS, 3, true)
        )
        assertEquals(
            "2 columnas con foto, caja y uds",
            formatSubtitleForPopover(BoxDisplayFormat.CUADRICULA, BoxGroupingMode.OBJETOS, 2, true)
        )
        assertEquals(
            "3 columnas con foto, caja y uds",
            formatSubtitleForPopover(BoxDisplayFormat.CUADRICULA, BoxGroupingMode.OBJETOS, 3, true)
        )
    }

    @Test
    fun popoverThreeWayGroupingAutoDismissesAndSyncsHeaderFeedbackAndBottomBar(): Unit = runBlocking {
        // Wait for initial seed if any, then populate deterministic data: 2 zonas, 3 cajas, 4 objetos (9 uds en 2 cajas)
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
                ZoneEntity(name = "Estudio", iconKey = "desk", colorHex = "#3B82F6", sortOrder = 0),
                ZoneEntity(name = "Taller", iconKey = "build", colorHex = "#F59E0B", sortOrder = 1)
            )
        )
        db.boxDao().insertBoxes(
            listOf(
                BoxEntity(id = "p1_b1", name = "Caja 1", zone = "Estudio"),
                BoxEntity(id = "p1_b2", name = "Caja 2", zone = "Estudio"),
                BoxEntity(id = "p1_b3", name = "Caja 3", zone = "Taller")
            )
        )
        db.itemDao().insertItems(
            listOf(
                ItemEntity(id = "p1_i1", name = "Cable USB-C", boxId = "p1_b1", quantity = 3),
                ItemEntity(id = "p1_i2", name = "Ratón", boxId = "p1_b1", quantity = 1),
                ItemEntity(id = "p1_i3", name = "Taladro", boxId = "p1_b3", quantity = 2),
                ItemEntity(id = "p1_i4", name = "Brocas", boxId = "p1_b3", quantity = 3)
            )
        )

        vm.setGroupingMode(BoxGroupingMode.POR_ZONAS)
        vm.setBoxDisplayFormat(BoxDisplayFormat.CUADRICULA)
        vm.setCatalogDisplayFormat(BoxDisplayFormat.DOSSIER)
        vm.setGridColumns(3)

        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                MainInventoryScreen(viewModel = vm)
            }
        }

        var attempts = 0
        while (attempts < 80) {
            ShadowLooper.idleMainLooper()
            composeTestRule.waitForIdle()
            val ready = composeTestRule.onAllNodesWithText("Agrupación: Por Zonas (2)", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty() &&
                composeTestRule.onAllNodesWithText("2 zonas · 3 cajas (9 uds)", useUnmergedTree = true)
                    .fetchSemanticsNodes().isNotEmpty()
            if (ready) break
            delay(25)
            attempts++
        }

        // Bottom bar remains 4 tabs (Cajas, Zonas, Préstamos, Ajustes)
        composeTestRule.onNodeWithTag("bottom_nav_cajas", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("bottom_nav_zonas", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("bottom_nav_prestamos", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("bottom_nav_ajustes", useUnmergedTree = true).assertExists()

        // 1. Open ViewConfigPopover in POR_ZONAS (CUADRICULA, 3 cols)
        composeTestRule.onNodeWithTag("toggle_view_mode_button", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("view_settings_popover", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("popover_grouping_active_label", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText("Activa: Zonas", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText("Vista por Zonas", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText("Zonas (2)", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText("Cajas (3)", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText("Objetos (4)", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText("3 columnas con foto de portada", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText("Zonas activas: 2 · 3 cajas", useUnmergedTree = true).assertExists()

        // 2. Tap "Objetos (4)" -> applies immediately and auto-dismisses popover
        composeTestRule.onNodeWithTag("popover_grouping_objetos", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onAllNodesWithTag("view_settings_popover", useUnmergedTree = true).assertCountEquals(0)
        assertEquals(BoxGroupingMode.OBJETOS, vm.groupingMode.value)
        assertEquals(BoxDisplayFormat.DOSSIER, vm.displayFormat.value)

        // Header synchronized to "Todos los Objetos", "4 objetos · 9 uds en 2 cajas", and Dossier Visual icon
        composeTestRule.onNodeWithText("Todos los Objetos", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("4 objetos · 9 uds en 2 cajas", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription(
            "Configuración de vista (${BoxDisplayFormat.DOSSIER.title})",
            useUnmergedTree = true
        ).assertExists()

        // 3. Reopen popover in OBJETOS -> verify 3-point feedback & 3-col catalog text, then switch to Lista Densa (auto-dismiss)
        composeTestRule.onNodeWithTag("toggle_view_mode_button", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Activa: Catálogo", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText("Vista de Objetos", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText("3 columnas con foto, caja y uds", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText("Objetos activos: 4 · 9 uds", useUnmergedTree = true).assertExists()

        composeTestRule.onNodeWithTag("popover_format_lista_densa", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onAllNodesWithTag("view_settings_popover", useUnmergedTree = true).assertCountEquals(0)
        assertEquals(BoxDisplayFormat.LISTA_DENSA, vm.displayFormat.value)
        composeTestRule.onNodeWithContentDescription(
            "Configuración de vista (${BoxDisplayFormat.LISTA_DENSA.title})",
            useUnmergedTree = true
        ).assertExists()

        // 4. Reopen and switch to "Cajas (3)" -> restores box format (CUADRICULA), auto-dismisses, syncs header
        composeTestRule.onNodeWithTag("toggle_view_mode_button", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("popover_grouping_todas", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onAllNodesWithTag("view_settings_popover", useUnmergedTree = true).assertCountEquals(0)
        assertEquals(BoxGroupingMode.TODAS_LAS_CAJAS, vm.groupingMode.value)
        assertEquals(BoxDisplayFormat.CUADRICULA, vm.displayFormat.value)
        composeTestRule.onNodeWithText("Inventario de Cajas", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("3 cajas · 4 objetos (9 uds)", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription(
            "Configuración de vista (${BoxDisplayFormat.CUADRICULA.title})",
            useUnmergedTree = true
        ).assertExists()

        // 5. Reopen popover and dismiss via scrim without changing grouping or format
        composeTestRule.onNodeWithTag("toggle_view_mode_button", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Activa: Cajas", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText("Vista de Cajas", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText("Cajas activas: 3", useUnmergedTree = true).assertExists()

        composeTestRule.onNodeWithTag("view_popover_scrim", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithTag("view_settings_popover", useUnmergedTree = true).assertCountEquals(0)
        assertEquals(BoxGroupingMode.TODAS_LAS_CAJAS, vm.groupingMode.value)
        assertEquals(BoxDisplayFormat.CUADRICULA, vm.displayFormat.value)
    }
}
