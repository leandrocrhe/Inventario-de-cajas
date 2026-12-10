package com.example

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.dao.BoxWithCounts
import com.example.data.local.dao.BoxWithDetails
import com.example.data.local.entity.BoxEntity
import com.example.data.local.entity.ItemEntity
import com.example.data.local.entity.ZoneEntity
import com.example.domain.model.BoxDisplayFormat
import com.example.domain.model.BoxGroupingMode
import com.example.presentation.InventoryViewModel
import com.example.presentation.MainInventoryScreen
import com.example.presentation.components.BoxCard
import com.example.presentation.components.BoxDossierCard
import com.example.presentation.components.PhotoPickerSection
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class InventoryUiAndNavigationRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var app: Application
    private lateinit var db: AppDatabase

    @Before
    fun setUp(): Unit = runBlocking {
        app = ApplicationProvider.getApplicationContext()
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
    }

    private fun createTempImageUri(fileName: String): String {
        val dir = File(app.cacheDir, "ui_test_photos").apply { mkdirs() }
        val file = File(dir, "$fileName.png")
        file.outputStream().use { out ->
            Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
                .compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        return Uri.fromFile(file).toString()
    }

    @Test
    fun boxDossierCardHandlesZeroOneToThreeAndFourPlusItemPhotosWithoutDoubleRing() {
        val u1 = createTempImageUri("item_1")
        val u2 = createTempImageUri("item_2")
        val u3 = createTempImageUri("item_3")
        val u4 = createTempImageUri("item_4")
        val u5 = createTempImageUri("item_5")
        val u6 = createTempImageUri("item_6")

        val boxZero = BoxWithDetails(
            box = BoxEntity(id = "d_0", name = "Sin Fotos", zone = "Estudio"),
            childBoxesCount = 2,
            itemsCount = 4,
            itemPhotoUris = emptyList()
        )
        val boxOne = BoxWithDetails(
            box = BoxEntity(id = "d_1", name = "Una Foto", zone = "Estudio"),
            childBoxesCount = 0,
            itemsCount = 1,
            itemPhotoUris = listOf(u1)
        )
        val boxThree = BoxWithDetails(
            box = BoxEntity(id = "d_3", name = "Tres Fotos", zone = "Estudio"),
            childBoxesCount = 0,
            itemsCount = 3,
            itemPhotoUris = listOf(u1, u2, u3)
        )
        val boxSix = BoxWithDetails(
            box = BoxEntity(id = "d_6", name = "Seis Fotos", zone = "Estudio"),
            childBoxesCount = 1,
            itemsCount = 6,
            itemPhotoUris = listOf(u1, u2, u3, u4, u5, u6)
        )

        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    listOf(boxZero, boxOne, boxThree, boxSix).forEach { bwd ->
                        BoxDossierCard(
                            boxWithDetails = bwd,
                            groupingMode = BoxGroupingMode.POR_ZONAS,
                            showZoneChip = false,
                            onClick = {},
                            onMove = {},
                            onEdit = {},
                            onDelete = {}
                        )
                    }
                }
            }
        }
        composeTestRule.waitForIdle()

        // 0 fotos -> sin tira de miniaturas, muestra icono 32dp y "2 subcajas · Sin fotos"
        composeTestRule.onAllNodesWithTag("box_miniatures_d_0", useUnmergedTree = true).assertCountEquals(0)
        composeTestRule.onNodeWithTag("box_no_photos_icon_d_0", useUnmergedTree = true)
            .assertExists()
            .assertWidthIsEqualTo(32.dp)
            .assertHeightIsEqualTo(32.dp)
        composeTestRule.onNodeWithText("2 subcajas · Sin fotos", useUnmergedTree = true).assertExists()

        // 1 foto -> 1 círculo de 36dp sin chip +N
        composeTestRule.onNodeWithTag("box_miniatures_d_1", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("box_miniature_item_d_1_0", useUnmergedTree = true)
            .assertExists()
            .assertWidthIsEqualTo(36.dp)
            .assertHeightIsEqualTo(36.dp)
        composeTestRule.onAllNodesWithTag("box_miniature_item_d_1_1", useUnmergedTree = true).assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("box_miniatures_more_d_1", useUnmergedTree = true).assertCountEquals(0)

        // 3 fotos -> exactamente 3 círculos de 36dp sin chip +N
        composeTestRule.onNodeWithTag("box_miniatures_d_3", useUnmergedTree = true).assertExists()
        (0..2).forEach { idx ->
            composeTestRule.onNodeWithTag("box_miniature_item_d_3_$idx", useUnmergedTree = true)
                .assertExists()
                .assertWidthIsEqualTo(36.dp)
                .assertHeightIsEqualTo(36.dp)
        }
        composeTestRule.onAllNodesWithTag("box_miniatures_more_d_3", useUnmergedTree = true).assertCountEquals(0)

        // 6 fotos (4+) -> 3 círculos de 36dp + chip "+3" de 36dp, y cada círculo coincide exacto con el tamaño del thumbnail
        composeTestRule.onNodeWithTag("box_miniatures_d_6", useUnmergedTree = true).assertExists()
        val circle0Bounds = composeTestRule.onNodeWithTag("box_miniature_item_d_6_0", useUnmergedTree = true)
            .assertExists()
            .assertWidthIsEqualTo(36.dp)
            .assertHeightIsEqualTo(36.dp)
            .getUnclippedBoundsInRoot()
        composeTestRule.onNodeWithTag("box_miniature_item_d_6_1", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("box_miniature_item_d_6_2", useUnmergedTree = true).assertExists()
        val moreBounds = composeTestRule.onNodeWithTag("box_miniatures_more_d_6", useUnmergedTree = true)
            .assertExists()
            .assertWidthIsEqualTo(36.dp)
            .assertHeightIsEqualTo(36.dp)
            .getUnclippedBoundsInRoot()
        composeTestRule.onNodeWithText("+3", useUnmergedTree = true).assertExists()
        assertTrue(
            "Los círculos de 36dp deben tener dimensiones exactas sin anillo de padding intermedio",
            (circle0Bounds.right - circle0Bounds.left) == 36.dp &&
                (moreBounds.right - moreBounds.left) == 36.dp
        )
    }

    @Test
    fun porZonasZeroBoxesWithNZonesRendersHeadersAndCollapsibleAccordions(): Unit = runBlocking {
        // Pre-seed with 0 boxes and 3 zones after initial seed completes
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
                ZoneEntity(name = "Estudio", iconKey = "desk", colorHex = "#8B5CF6", sortOrder = 0),
                ZoneEntity(name = "Taller", iconKey = "build", colorHex = "#F59E0B", sortOrder = 1),
                ZoneEntity(name = "Trastero", iconKey = "warehouse", colorHex = "#10B981", sortOrder = 2)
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
            val ready = composeTestRule.onAllNodesWithText("Agrupación: Por Zonas (3)", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
            if (ready) break
            delay(25)
            attempts++
        }

        // Muestra las 3 cabeceras y "Sin cajas en esta zona", sin texto Contraer/Expandir visible
        composeTestRule.onNodeWithText("Agrupación: Por Zonas (3)", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("zone_group_header_Estudio", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("zone_group_header_Taller", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("zone_group_header_Trastero", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("zone_menu_button_Estudio", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("empty_zone_label_Estudio", useUnmergedTree = true).assertExists()
        composeTestRule.onAllNodesWithText("Sin cajas en esta zona", useUnmergedTree = true).assertCountEquals(3)
        composeTestRule.onAllNodesWithText("No tienes cajas todavía", useUnmergedTree = true).assertCountEquals(0)
        composeTestRule.onAllNodesWithText("Contraer", useUnmergedTree = true).assertCountEquals(0)
        composeTestRule.onAllNodesWithText("Expandir", useUnmergedTree = true).assertCountEquals(0)
        composeTestRule.onAllNodesWithContentDescription("Contraer", useUnmergedTree = true).assertCountEquals(3)

        // Al pulsar la cabecera de Estudio se pliega: cambia contentDescription a Expandir y oculta empty_zone_label_Estudio
        composeTestRule.onNodeWithTag("zone_group_header_Estudio", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onAllNodesWithTag("empty_zone_label_Estudio", useUnmergedTree = true).assertCountEquals(0)
        composeTestRule.onAllNodesWithContentDescription("Expandir", useUnmergedTree = true).assertCountEquals(1)
        composeTestRule.onAllNodesWithContentDescription("Contraer", useUnmergedTree = true).assertCountEquals(2)
        composeTestRule.onAllNodesWithText("Sin cajas en esta zona", useUnmergedTree = true).assertCountEquals(2)

        // Al pulsar de nuevo vuelve a expandirse
        composeTestRule.onNodeWithTag("zone_group_header_Estudio", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("empty_zone_label_Estudio", useUnmergedTree = true).assertExists()
        composeTestRule.onAllNodesWithContentDescription("Expandir", useUnmergedTree = true).assertCountEquals(0)
        composeTestRule.onAllNodesWithContentDescription("Contraer", useUnmergedTree = true).assertCountEquals(3)
    }

    @Test
    fun porZonasWithBoxesTogglesBoxVisibilityOnHeaderClick(): Unit = runBlocking {
        db.zoneDao().insertZone(ZoneEntity(name = "Taller", iconKey = "build", colorHex = "#F59E0B", sortOrder = 0))
        db.boxDao().insertBox(BoxEntity(id = "box_fold_1", name = "Herramientas", zone = "Taller"))

        val vm = InventoryViewModel(app)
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
            if (composeTestRule.onAllNodesWithTag("box_dossier_box_fold_1", useUnmergedTree = true)
                    .fetchSemanticsNodes().isNotEmpty()
            ) {
                break
            }
            delay(25)
            attempts++
        }

        composeTestRule.onNodeWithTag("box_dossier_box_fold_1", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Contraer", useUnmergedTree = true).assertCountEquals(0)
        composeTestRule.onNodeWithContentDescription("Contraer", useUnmergedTree = true).assertExists()

        composeTestRule.onNodeWithTag("zone_group_header_Taller", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onAllNodesWithTag("box_dossier_box_fold_1", useUnmergedTree = true).assertCountEquals(0)
        composeTestRule.onAllNodesWithText("Expandir", useUnmergedTree = true).assertCountEquals(0)
        composeTestRule.onNodeWithContentDescription("Expandir", useUnmergedTree = true).assertExists()

        composeTestRule.onNodeWithTag("zone_group_header_Taller", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("box_dossier_box_fold_1", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Contraer", useUnmergedTree = true).assertExists()
    }

    @Test
    fun bottomNavigationShowsM3ActivePillOnCajasLoansBadgeAndStaysEmbeddedInPrestamos(): Unit = runBlocking {
        db.boxDao().insertBox(BoxEntity(id = "nav_box_1", name = "Caja Audio", zone = "Estudio"))
        db.itemDao().insertItems(
            listOf(
                ItemEntity(id = "nav_l1", name = "Micrófono", boxId = "nav_box_1", isLoaned = true, loanedTo = "Ana"),
                ItemEntity(id = "nav_l2", name = "Trípode", boxId = "nav_box_1", isLoaned = true, loanedTo = "Luis"),
                ItemEntity(id = "nav_avail", name = "Cable XLR", boxId = "nav_box_1", isLoaned = false)
            )
        )

        val vm = InventoryViewModel(app)
        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                MainInventoryScreen(viewModel = vm)
            }
        }

        var attempts = 0
        while (attempts < 80) {
            ShadowLooper.idleMainLooper()
            composeTestRule.waitForIdle()
            val hasBadge = composeTestRule.onAllNodesWithTag("loans_nav_badge", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
            if (hasBadge) break
            delay(25)
            attempts++
        }

        // Estado inicial: píldora activa M3 en Cajas y badge numérico "2" en Préstamos
        composeTestRule.onNodeWithTag("bottom_nav_active_pill_cajas", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onAllNodesWithTag("bottom_nav_active_pill_prestamos", useUnmergedTree = true).assertCountEquals(0)
        composeTestRule.onNodeWithTag("loans_nav_badge", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("2", useUnmergedTree = true).assertExists()

        // Navegar a Préstamos -> permanece en la vista embebida sin expulsar a Cajas
        composeTestRule.onNodeWithTag("bottom_nav_prestamos", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        ShadowLooper.idleMainLooper()
        delay(100)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("loans_tab_content", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("bottom_nav_active_pill_prestamos", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onAllNodesWithTag("bottom_nav_active_pill_cajas", useUnmergedTree = true).assertCountEquals(0)
        composeTestRule.onNodeWithTag("loan_card_nav_l1", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("loan_card_nav_l2", useUnmergedTree = true).assertExists()

        // Volver a Cajas restaura la píldora activa en Cajas
        composeTestRule.onNodeWithTag("bottom_nav_cajas", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("bottom_nav_active_pill_cajas", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onAllNodesWithTag("loans_tab_content", useUnmergedTree = true).assertCountEquals(0)
    }

    @Test
    fun brokenPhotoUriRendersFallbackInPhotoPickerAndBoxCardWithoutCrash() {
        val missingFileUri = "file:///data/user/0/com.example/files/inventory_photos/nonexistent_photo_123.jpg"

        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                Column {
                    PhotoPickerSection(
                        photoUri = missingFileUri,
                        onPhotoSelected = {},
                        prefixTag = "test_photo"
                    )
                    BoxCard(
                        boxWithCounts = BoxWithCounts(
                            box = BoxEntity(
                                id = "broken_card",
                                name = "Caja Rota",
                                primaryPhotoUri = missingFileUri,
                                iconName = "build"
                            ),
                            childBoxesCount = 0,
                            itemsCount = 0
                        ),
                        onClick = {},
                        onMove = {},
                        onEdit = {},
                        onDelete = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        ShadowLooper.idleMainLooper()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("test_photo_remove_button", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("box_card_broken_card", useUnmergedTree = true).assertExists()
    }

    @Test
    fun editBoxDialogStandaloneIdlesWithPrefilledZone() {
        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                com.example.presentation.components.EditBoxDialog(
                    boxToEdit = null,
                    currentParentBox = null,
                    existingZones = listOf("Taller", "Estudio"),
                    existingZoneEntities = listOf(
                        ZoneEntity(name = "Taller", iconKey = "build", colorHex = "#F59E0B", sortOrder = 0)
                    ),
                    initialZone = "Taller",
                    onSave = { _, _, _, _, _, _, _ -> },
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Nueva Caja", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("box_zone_input", useUnmergedTree = true).assertTextContains("Taller")
    }

    @Test
    fun zoneHeaderThreeDotsMenuActionsWorkWithoutCollapsingAccordion(): Unit = runBlocking {
        db.zoneDao().insertZones(
            listOf(
                ZoneEntity(name = "Taller", description = "Banco de trabajo", iconKey = "build", colorHex = "#F59E0B", sortOrder = 0),
                ZoneEntity(name = "Estudio", description = "Mesa PC", iconKey = "desk", colorHex = "#3B82F6", sortOrder = 1)
            )
        )
        db.boxDao().insertBox(BoxEntity(id = "box_menu_1", name = "Herramientas", zone = "Taller"))

        val vm = InventoryViewModel(app)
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
            if (composeTestRule.onAllNodesWithTag("box_dossier_box_menu_1", useUnmergedTree = true)
                    .fetchSemanticsNodes().isNotEmpty()
            ) {
                break
            }
            delay(25)
            attempts++
        }

        // 1) Abrir menú de 3 puntos NO colapsa la caja
        composeTestRule.onNodeWithTag("zone_menu_button_Taller", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("box_dossier_box_menu_1", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("zone_menu_add_box_Taller", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("zone_menu_edit_Taller", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("zone_menu_reorder_Taller", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("zone_menu_manage_all_Taller", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("zone_menu_delete_Taller", useUnmergedTree = true).assertExists()

        // 2) "Añadir caja aquí" abre Nueva Caja preasignada a Taller
        composeTestRule.onNodeWithTag("zone_menu_add_box_Taller", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Nueva Caja", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("box_zone_input", useUnmergedTree = true).assertTextContains("Taller")
        composeTestRule.onNodeWithText("Cancelar", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()

        // 3) "Editar zona" abre ZoneEditorSheet para Taller
        composeTestRule.onNodeWithTag("zone_menu_button_Taller", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("zone_menu_edit_Taller", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("zone_editor_sheet", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Editar Zona", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("close_zone_editor_button", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()

        // 4) "Reordenar zonas" abre la pestaña Zonas directamente en modo Reordenación
        composeTestRule.onNodeWithTag("zone_menu_button_Taller", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("zone_menu_reorder_Taller", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        ShadowLooper.idleMainLooper()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("zones_view", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("done_reorder_zones_fab", useUnmergedTree = true).assertIsDisplayed()

        // Volver a Cajas -> Por Zonas -> "Administrar todas las zonas" abre Zonas en modo normal
        composeTestRule.onNodeWithTag("bottom_nav_cajas", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("zone_menu_button_Taller", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("zone_menu_manage_all_Taller", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        ShadowLooper.idleMainLooper()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("zones_view", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onAllNodesWithTag("done_reorder_zones_fab", useUnmergedTree = true).assertCountEquals(0)
    }

    @Test
    fun zoneHeaderDeleteZoneMenuRelocatesBoxesAndRemovesZone(): Unit = runBlocking {
        db.zoneDao().insertZones(
            listOf(
                ZoneEntity(name = "Taller", iconKey = "build", colorHex = "#F59E0B", sortOrder = 0),
                ZoneEntity(name = "Estudio", iconKey = "desk", colorHex = "#3B82F6", sortOrder = 1)
            )
        )
        db.boxDao().insertBox(BoxEntity(id = "box_del_1", name = "Taladro", zone = "Taller"))

        val vm = InventoryViewModel(app)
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
            if (composeTestRule.onAllNodesWithTag("zone_menu_button_Taller", useUnmergedTree = true)
                    .fetchSemanticsNodes().isNotEmpty()
            ) {
                break
            }
            delay(25)
            attempts++
        }

        composeTestRule.onNodeWithTag("zone_menu_button_Taller", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("zone_menu_delete_Taller", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("delete_zone_option_unassigned", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("delete_zone_option_reassign", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("delete_zone_target_Estudio", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("confirm_delete_zone_button", useUnmergedTree = true).performClick()

        var deletedAttempts = 0
        while (deletedAttempts < 80) {
            ShadowLooper.idleMainLooper()
            composeTestRule.waitForIdle()
            val stillExists = db.zoneDao().getAllZonesSync().any { it.name == "Taller" }
            val boxZone = db.boxDao().getBoxById("box_del_1")?.zone
            if (!stillExists && boxZone == "Estudio") break
            delay(25)
            deletedAttempts++
        }

        assertFalse(db.zoneDao().getAllZonesSync().any { it.name == "Taller" })
        assertEquals("Estudio", db.boxDao().getBoxById("box_del_1")?.zone)
    }
}
