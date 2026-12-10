package com.example

import android.app.Application
import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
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
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.dao.BoxWithDetails
import com.example.data.local.entity.BoxEntity
import com.example.data.local.entity.ItemEntity
import com.example.data.local.entity.ZoneEntity
import com.example.data.repository.InventoryRepository
import com.example.domain.model.BoxDisplayFormat
import com.example.domain.model.BoxGroupingMode
import com.example.domain.model.InventorySortOption
import com.example.presentation.InventoryViewModel
import com.example.presentation.MainInventoryScreen
import com.example.presentation.ZoneGroupHeader
import com.example.presentation.components.BoxDenseCard
import com.example.presentation.components.BoxDossierCard
import com.example.presentation.components.BoxGridCard
import com.example.presentation.components.formatBoxCode
import com.example.data.local.dao.BoxWithCounts
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class DossierViewRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun repositoryAndViewModelPopulateBoxAndValidItemPhotoUrisEfficiently(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val repo = InventoryRepository(db)

        db.boxDao().insertBoxes(
            listOf(
                BoxEntity(
                    id = "box_with_cover",
                    name = "Caja Portada",
                    primaryPhotoUri = "content://photos/box_cover.jpg",
                    zone = "Estudio"
                ),
                BoxEntity(
                    id = "box_items_only",
                    name = "Caja Objetos",
                    primaryPhotoUri = null,
                    zone = "Taller"
                ),
                BoxEntity(
                    id = "box_empty_photos",
                    name = "Caja Sin Fotos",
                    primaryPhotoUri = "",
                    zone = "Trastero"
                )
            )
        )

        db.itemDao().insertItems(
            listOf(
                ItemEntity(
                    id = "it_1",
                    name = "Taladro",
                    boxId = "box_items_only",
                    primaryPhotoUri = "content://photos/item_1.jpg",
                    createdAt = 100L
                ),
                ItemEntity(
                    id = "it_2",
                    name = "Llaves",
                    boxId = "box_items_only",
                    primaryPhotoUri = "   ",
                    createdAt = 200L
                ),
                ItemEntity(
                    id = "it_3",
                    name = "Sierra",
                    boxId = "box_items_only",
                    primaryPhotoUri = "content://photos/item_2.jpg",
                    createdAt = 300L
                ),
                ItemEntity(
                    id = "it_4",
                    name = "Sin foto",
                    boxId = "box_empty_photos",
                    primaryPhotoUri = null,
                    createdAt = 400L
                ),
                ItemEntity(
                    id = "it_5",
                    name = "Texto null",
                    boxId = "box_empty_photos",
                    primaryPhotoUri = "null",
                    createdAt = 500L
                )
            )
        )

        val rootDetails = repo.getRootBoxesWithDetails(InventorySortOption.NAME_ASC).first()
        assertEquals(3, rootDetails.size)

        val coverBox = rootDetails.first { it.box.id == "box_with_cover" }
        assertEquals("content://photos/box_cover.jpg", coverBox.box.primaryPhotoUri)
        assertEquals("content://photos/box_cover.jpg", coverBox.box.photoUri)
        assertEquals("content://photos/box_cover.jpg", coverBox.photoUri)
        assertTrue(coverBox.itemPhotoUris.isEmpty())

        val itemsOnlyBox = rootDetails.first { it.box.id == "box_items_only" }
        assertEquals(3, itemsOnlyBox.itemsCount)
        assertEquals(
            listOf("content://photos/item_2.jpg", "content://photos/item_1.jpg"),
            itemsOnlyBox.itemPhotoUris
        )

        val emptyPhotosBox = rootDetails.first { it.box.id == "box_empty_photos" }
        assertEquals(2, emptyPhotosBox.itemsCount)
        assertTrue(emptyPhotosBox.itemPhotoUris.isEmpty())

        db.close()

        // Verify InventoryViewModel.currentBoxesWithDetails emits reactively from Room
        val app = ApplicationProvider.getApplicationContext<Application>()
        val singletonDb = AppDatabase.getDatabase(app)
        singletonDb.itemDao().deleteAllItems()
        singletonDb.boxDao().deleteAllBoxes()
        singletonDb.boxDao().insertBox(
            BoxEntity(id = "vm_box", name = "Caja VM", primaryPhotoUri = "content://vm/box.jpg")
        )
        singletonDb.itemDao().insertItem(
            ItemEntity(id = "vm_item", name = "Objeto VM", boxId = "vm_box", primaryPhotoUri = "content://vm/item.jpg")
        )

        val vm = InventoryViewModel(app)
        val job = launch(Dispatchers.Unconfined) {
            vm.currentBoxesWithDetails.collect {}
        }
        try {
            var attempts = 0
            while (vm.currentBoxesWithDetails.value.none { it.box.id == "vm_box" && it.itemPhotoUris.isNotEmpty() } && attempts < 80) {
                ShadowLooper.idleMainLooper()
                delay(25)
                attempts++
            }
            val vmBox = vm.currentBoxesWithDetails.value.firstOrNull { it.box.id == "vm_box" }
            assertEquals("content://vm/box.jpg", vmBox?.box?.primaryPhotoUri)
            assertEquals("content://vm/box.jpg", vmBox?.box?.photoUri)
            assertEquals(listOf("content://vm/item.jpg"), vmBox?.itemPhotoUris)
        } finally {
            job.cancel()
            singletonDb.itemDao().deleteAllItems()
            singletonDb.boxDao().deleteAllBoxes()
        }
    }

    @Test
    fun dossierUnifiedTopThumbnailUsesBoxPhotoOrCategoryIconAndNeverItemPhotos() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val cacheDir = java.io.File(context.cacheDir, "dossier_test_imgs").apply { mkdirs() }
        fun createTestPngUri(name: String): String {
            val file = java.io.File(cacheDir, "$name.png")
            file.outputStream().use { out ->
                android.graphics.Bitmap.createBitmap(4, 4, android.graphics.Bitmap.Config.ARGB_8888)
                    .compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
            }
            return android.net.Uri.fromFile(file).toString()
        }

        val coverUri = createTestPngUri("cover")
        val itemUri = createTestPngUri("item")

        val boxWithCover = BoxWithDetails(
            box = BoxEntity(
                id = "b_cover",
                name = "Con Portada",
                primaryPhotoUri = coverUri,
                iconName = "build",
                zone = "Taller"
            ),
            childBoxesCount = 0,
            itemsCount = 2,
            itemPhotoUris = listOf(itemUri)
        )
        val boxWithItemOnly = BoxWithDetails(
            box = BoxEntity(
                id = "b_item",
                name = "Solo Objeto",
                primaryPhotoUri = null,
                iconName = "cable",
                zone = "Estudio"
            ),
            childBoxesCount = 0,
            itemsCount = 1,
            itemPhotoUris = listOf(itemUri)
        )
        val boxNoPhotos = BoxWithDetails(
            box = BoxEntity(
                id = "b_empty",
                name = "Solo Icono",
                primaryPhotoUri = "",
                iconName = "memory",
                zone = "Trastero"
            ),
            childBoxesCount = 1,
            itemsCount = 0,
            itemPhotoUris = emptyList()
        )

        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    BoxDossierCard(
                        boxWithDetails = boxWithCover,
                        groupingMode = BoxGroupingMode.TODAS_LAS_CAJAS,
                        showZoneChip = true,
                        onClick = {},
                        onMove = {},
                        onEdit = {},
                        onDelete = {}
                    )
                    BoxDossierCard(
                        boxWithDetails = boxWithItemOnly,
                        groupingMode = BoxGroupingMode.POR_ZONAS,
                        showZoneChip = false,
                        onClick = {},
                        onMove = {},
                        onEdit = {},
                        onDelete = {}
                    )
                    BoxDossierCard(
                        boxWithDetails = boxNoPhotos,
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
        composeTestRule.waitForIdle()

        // Box with cover photo shows 64dp cover thumbnail + #BX code + bottom item strip
        composeTestRule.onNodeWithTag("box_dossier_thumbnail_b_cover", useUnmergedTree = true)
            .assertExists()
            .assertWidthIsEqualTo(64.dp)
            .assertHeightIsEqualTo(64.dp)
        composeTestRule.onNodeWithTag("box_dossier_thumb_box_b_cover", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("box_code_badge_b_cover", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText(formatBoxCode("b_cover"), useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("box_miniatures_b_cover", useUnmergedTree = true).assertExists()

        // Box without cover photo (even with item photos) falls back to category icon in 64dp slot;
        // item photos appear exclusively in the bottom strip
        composeTestRule.onNodeWithTag("box_dossier_thumbnail_b_item", useUnmergedTree = true)
            .assertExists()
            .assertWidthIsEqualTo(64.dp)
            .assertHeightIsEqualTo(64.dp)
        composeTestRule.onAllNodesWithTag("box_dossier_thumb_box_b_item", useUnmergedTree = true).assertCountEquals(0)
        composeTestRule.onNodeWithTag("box_dossier_fallback_icon_b_item", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("box_code_badge_b_item", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("box_miniatures_b_item", useUnmergedTree = true).assertExists()

        // Box with neither cover nor item photos shows 64dp icon fallback + bottom 32dp Sin fotos indicator
        composeTestRule.onNodeWithTag("box_dossier_thumbnail_b_empty", useUnmergedTree = true)
            .assertExists()
            .assertWidthIsEqualTo(64.dp)
            .assertHeightIsEqualTo(64.dp)
        composeTestRule.onNodeWithTag("box_dossier_fallback_icon_b_empty", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("box_code_badge_b_empty", useUnmergedTree = true).assertExists()
        composeTestRule.onAllNodesWithTag("box_miniatures_b_empty", useUnmergedTree = true).assertCountEquals(0)
        composeTestRule.onNodeWithTag("box_no_photos_icon_b_empty", useUnmergedTree = true)
            .assertExists()
            .assertWidthIsEqualTo(32.dp)
            .assertHeightIsEqualTo(32.dp)
        composeTestRule.onNodeWithText("1 subcaja · Sin fotos", useUnmergedTree = true).assertExists()
    }

    @Test
    fun dossierPorZonasShows36DpItemStripWithNeutralPlusNAndSinFotosFallback() {
        val boxWith5ItemPhotos = BoxWithDetails(
            box = BoxEntity(
                id = "z_photos",
                name = "Cables Estudio",
                primaryPhotoUri = "content://box_cover.jpg",
                iconName = "cable",
                zone = "Estudio"
            ),
            childBoxesCount = 1,
            itemsCount = 5,
            itemPhotoUris = listOf("u1", "u2", "u3", "u4", "u5")
        )
        val boxWithoutItemPhotos = BoxWithDetails(
            box = BoxEntity(
                id = "z_no_photos",
                name = "Documentos",
                primaryPhotoUri = "content://box_cover_only.jpg",
                iconName = "folder",
                zone = "Estudio"
            ),
            childBoxesCount = 2,
            itemsCount = 3,
            itemPhotoUris = emptyList()
        )

        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = false) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    BoxDossierCard(
                        boxWithDetails = boxWith5ItemPhotos,
                        groupingMode = BoxGroupingMode.POR_ZONAS,
                        loanedCount = 1,
                        showZoneChip = false,
                        onClick = {},
                        onMove = {},
                        onEdit = {},
                        onDelete = {}
                    )
                    BoxDossierCard(
                        boxWithDetails = boxWithoutItemPhotos,
                        groupingMode = BoxGroupingMode.POR_ZONAS,
                        showZoneChip = false,
                        onClick = {},
                        onMove = {},
                        onEdit = {},
                        onDelete = {}
                    )
                    MyApplicationTheme(darkTheme = true) {
                        BoxDossierCard(
                            boxWithDetails = boxWith5ItemPhotos.copy(
                                box = boxWith5ItemPhotos.box.copy(id = "z_photos_dark")
                            ),
                            groupingMode = BoxGroupingMode.POR_ZONAS,
                            loanedCount = 1,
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

        // Top thumbnail in POR_ZONAS is unified 64dp x 64dp with #BX-... badge inside
        composeTestRule.onNodeWithTag("box_dossier_thumbnail_z_photos", useUnmergedTree = true)
            .assertExists()
            .assertWidthIsEqualTo(64.dp)
            .assertHeightIsEqualTo(64.dp)
        composeTestRule.onNodeWithTag("box_dossier_thumbnail_z_no_photos", useUnmergedTree = true)
            .assertExists()
            .assertWidthIsEqualTo(64.dp)
            .assertHeightIsEqualTo(64.dp)
        composeTestRule.onNodeWithTag("box_code_badge_z_photos", useUnmergedTree = true).assertExists()

        // With 5 item photos: renders 3 circles (36.dp) + "+2" overflow badge (36.dp) overlapped by 8.dp
        composeTestRule.onNodeWithTag("box_miniatures_z_photos", useUnmergedTree = true).assertExists()
        val circle0 = composeTestRule.onNodeWithTag("box_miniature_item_z_photos_0", useUnmergedTree = true)
            .assertExists()
            .assertWidthIsEqualTo(36.dp)
            .assertHeightIsEqualTo(36.dp)
        val circle1 = composeTestRule.onNodeWithTag("box_miniature_item_z_photos_1", useUnmergedTree = true)
            .assertExists()
            .assertWidthIsEqualTo(36.dp)
            .assertHeightIsEqualTo(36.dp)
        composeTestRule.onNodeWithTag("box_miniature_item_z_photos_2", useUnmergedTree = true).assertExists()
        val moreBadge = composeTestRule.onNodeWithTag("box_miniatures_more_z_photos", useUnmergedTree = true)
            .assertExists()
            .assertWidthIsEqualTo(36.dp)
            .assertHeightIsEqualTo(36.dp)

        val bounds0 = circle0.getUnclippedBoundsInRoot()
        val bounds1 = circle1.getUnclippedBoundsInRoot()
        val overlap = bounds0.right - bounds1.left
        assertTrue("Se esperaba solapamiento de 8.dp entre círculos, actual=$overlap", overlap >= 7.5.dp && overlap <= 8.5.dp)

        val boundsMore = moreBadge.getUnclippedBoundsInRoot()
        assertTrue("El círculo +N debe colocarse después del 3er círculo", boundsMore.left > bounds1.left)

        // Verifica que también renderiza correctamente en tema Oscuro/AMOLED y estado préstamo
        composeTestRule.onNodeWithTag("box_miniatures_z_photos_dark", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("box_miniatures_more_z_photos_dark", useUnmergedTree = true).assertExists()
        composeTestRule.onAllNodesWithText("+2", useUnmergedTree = true).assertCountEquals(2)
        composeTestRule.onAllNodesWithText("1 en préstamo", useUnmergedTree = true).assertCountEquals(2)

        // Without item photos (even if box has primaryPhotoUri): hides circle strip and shows 32dp Sin fotos fallback
        composeTestRule.onAllNodesWithTag("box_miniatures_z_no_photos", useUnmergedTree = true).assertCountEquals(0)
        composeTestRule.onNodeWithTag("box_no_photos_icon_z_no_photos", useUnmergedTree = true)
            .assertExists()
            .assertWidthIsEqualTo(32.dp)
            .assertHeightIsEqualTo(32.dp)
        composeTestRule.onNodeWithText("3 objetos", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText("2 subcajas · Sin fotos", useUnmergedTree = true).assertExists()
    }

    @Test
    fun zoneGroupHeaderRendersSingleLineDirectIconMenuLeftOfChevronWithoutContraerExpandirText() {
        var toggleCount = 0
        var addBoxClicks = 0
        val sampleZone = ZoneEntity(
            name = "Trastero",
            description = "Estantería metálica · Sótano",
            iconKey = "warehouse",
            colorHex = "#F59E0B"
        )

        composeTestRule.setContent {
            Column {
                // Tema Oscuro / AMOLED (expandida -> chevron contentDescription = Contraer)
                MyApplicationTheme(darkTheme = true) {
                    ZoneGroupHeader(
                        zoneName = "Trastero",
                        boxesCount = 2,
                        zoneEntity = sampleZone,
                        zoneColor = Color(0xFFF59E0B),
                        isCollapsed = false,
                        onToggleExpand = { toggleCount++ },
                        onAddBoxHere = { addBoxClicks++ },
                        onEditZone = {},
                        onReorderZones = {},
                        onManageAllZones = {},
                        onDeleteZone = {}
                    )
                }
                // Tema Claro (contraída -> chevron contentDescription = Expandir)
                MyApplicationTheme(darkTheme = false) {
                    ZoneGroupHeader(
                        zoneName = "Estudio",
                        boxesCount = 1,
                        zoneEntity = ZoneEntity(
                            name = "Estudio",
                            description = "Despacho principal",
                            iconKey = "desk",
                            colorHex = "#3B82F6"
                        ),
                        zoneColor = Color(0xFF3B82F6),
                        isCollapsed = true,
                        onToggleExpand = {},
                        onAddBoxHere = {},
                        onEditZone = {},
                        onReorderZones = {},
                        onManageAllZones = {},
                        onDeleteZone = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        // Icono relleno directo de 20.dp x 20.dp con margen izquierdo >= 16.dp
        val trasteroIconNode = composeTestRule.onNodeWithTag("zone_group_icon_Trastero", useUnmergedTree = true)
        trasteroIconNode.assertExists()
            .assertWidthIsEqualTo(20.dp)
            .assertHeightIsEqualTo(20.dp)
        val trasteroBounds = trasteroIconNode.getUnclippedBoundsInRoot()
        assertTrue(
            "El icono de zona debe tener margen izquierdo >= 16.dp, actual=${trasteroBounds.left}",
            trasteroBounds.left >= 15.5.dp
        )

        val estudioIconNode = composeTestRule.onNodeWithTag("zone_group_icon_Estudio", useUnmergedTree = true)
        estudioIconNode.assertExists()
            .assertWidthIsEqualTo(20.dp)
            .assertHeightIsEqualTo(20.dp)
        val estudioBounds = estudioIconNode.getUnclippedBoundsInRoot()
        assertTrue(
            "El icono de zona en tema claro debe tener margen izquierdo >= 16.dp, actual=${estudioBounds.left}",
            estudioBounds.left >= 15.5.dp
        )

        // Una sola línea sin subtítulo ni texto visible "Contraer"/"Expandir"
        composeTestRule.onNodeWithText("Trastero", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText("2 cajas", useUnmergedTree = true).assertExists()
        composeTestRule.onAllNodesWithText("Estantería metálica · Sótano", useUnmergedTree = true).assertCountEquals(0)
        composeTestRule.onAllNodesWithText("Contraer", useUnmergedTree = true).assertCountEquals(0)
        composeTestRule.onAllNodesWithText("Expandir", useUnmergedTree = true).assertCountEquals(0)

        // El botón de 3 puntos (32x32dp circular) está exactamente 4dp a la izquierda de la flecha acordeón (20x20dp)
        val menuButton = composeTestRule.onNodeWithTag("zone_menu_button_Trastero", useUnmergedTree = true)
            .assertExists()
            .assertWidthIsEqualTo(32.dp)
            .assertHeightIsEqualTo(32.dp)
        val toggleButton = composeTestRule.onNodeWithTag("zone_toggle_button_Trastero", useUnmergedTree = true)
            .assertExists()
            .assertWidthIsEqualTo(20.dp)
            .assertHeightIsEqualTo(20.dp)
        val menuBounds = menuButton.getUnclippedBoundsInRoot()
        val toggleBounds = toggleButton.getUnclippedBoundsInRoot()
        val buttonGap = toggleBounds.left - menuBounds.right
        assertTrue(
            "El menú de 3 puntos debe separarse exactamente 4.dp a la izquierda del botón acordeón (actual=$buttonGap)",
            buttonGap >= 3.5.dp && buttonGap <= 4.5.dp
        )

        composeTestRule.onNodeWithContentDescription("Contraer", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithContentDescription("Expandir", useUnmergedTree = true).assertExists()

        // Pulsar el botón de 3 puntos abre el menú contextual sin activar el acordeón
        menuButton.performClick()
        composeTestRule.waitForIdle()
        assertEquals(0, toggleCount)

        composeTestRule.onNodeWithTag("zone_menu_add_box_Trastero", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("zone_menu_edit_Trastero", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("zone_menu_reorder_Trastero", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("zone_menu_manage_all_Trastero", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("zone_menu_delete_Trastero", useUnmergedTree = true).assertExists()

        // Al pulsar una opción se ejecuta y cierra el menú; después pulsar la flecha alterna el acordeón
        composeTestRule.onNodeWithTag("zone_menu_add_box_Trastero", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, addBoxClicks)
        assertEquals(0, toggleCount)

        composeTestRule.onNodeWithTag("zone_toggle_button_Trastero", useUnmergedTree = true).performClick()
        assertEquals(1, toggleCount)
    }

    @Test
    fun formatBoxCodeIsDeterministicAndDistinctForDifferentIds() {
        val code1 = formatBoxCode("box-1")
        val code2 = formatBoxCode("box-2")
        assertTrue("Códigos distintos esperados para box-1 y box-2", code1 != code2)
        assertEquals(code1, formatBoxCode("box-1"))
        assertEquals(code1, formatBoxCode("  box-1  "))
        assertEquals(code2, formatBoxCode("box-2"))

        val uuid1 = "550e8400-e29b-41d4-a716-446655440000"
        val uuid2 = "550e8400-e29b-41d4-a716-446655440001"
        val uuidCode1 = formatBoxCode(uuid1)
        val uuidCode2 = formatBoxCode(uuid2)
        assertTrue("Códigos distintos esperados para UUIDs distintos", uuidCode1 != uuidCode2)
        assertEquals(uuidCode1, formatBoxCode(uuid1))
        assertTrue(uuidCode1.matches(Regex("^#BX-[0-9A-Z]{4,6}$")))
        assertTrue(uuidCode2.matches(Regex("^#BX-[0-9A-Z]{4,6}$")))

        assertEquals("#BX-0000", formatBoxCode(""))
        assertEquals("#BX-0000", formatBoxCode("   "))
    }

    @Test
    fun mainInventoryDossierPorZonasMatchesZoneCountBottomPillAndLoansBadge(): Unit = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = AppDatabase.getDatabase(app)
        db.itemDao().deleteAllItems()
        db.boxDao().deleteAllBoxes()
        db.zoneDao().deleteAllZones()

        // 2 zonas configuradas: una con caja y préstamo, otra vacía
        db.zoneDao().insertZones(
            listOf(
                ZoneEntity(name = "Estudio Norte", iconKey = "desk", colorHex = "#8B5CF6", sortOrder = 0),
                ZoneEntity(name = "Dormitorio", iconKey = "bed", colorHex = "#EC4899", sortOrder = 1)
            )
        )
        db.boxDao().insertBox(
            BoxEntity(id = "dossier_b1", name = "Cables Estudio", zone = "Estudio Norte", iconName = "cable")
        )
        db.itemDao().insertItem(
            ItemEntity(id = "dossier_i1", name = "Hub USB-C", boxId = "dossier_b1", isLoaned = true, loanedTo = "Ana")
        )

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
            val hasZones = composeTestRule.onAllNodesWithTag("zone_group_header_Estudio Norte", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
            val hasLoanBadge = composeTestRule.onAllNodesWithTag("loans_nav_badge", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
            if (hasZones && hasLoanBadge) {
                break
            }
            delay(25)
            attempts++
        }

        try {
            // Sub-bar matches exact visible zone groups count (2) and has no collapse-all button
            composeTestRule.onNodeWithText("Agrupación: Por Zonas (2)", useUnmergedTree = true).assertIsDisplayed()
            composeTestRule.onAllNodesWithTag("collapse_all_zones_button", useUnmergedTree = true).assertCountEquals(0)
            composeTestRule.onAllNodesWithText("Añadir caja a Estudio Norte", useUnmergedTree = true).assertCountEquals(0)

            // Both zone groups render cleanly and toggle button updates label
            composeTestRule.onNodeWithTag("zone_group_header_Estudio Norte", useUnmergedTree = true).assertExists()
            composeTestRule.onNodeWithTag("zone_group_header_Dormitorio", useUnmergedTree = true).assertExists()

            // Popover shows matching "Zonas (2)" alongside "Cajas" and "Objetos"
            composeTestRule.onNodeWithTag("toggle_view_mode_button", useUnmergedTree = true).performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("popover_grouping_por_zonas", useUnmergedTree = true).assertExists()
            composeTestRule.onNodeWithText("Zonas (2)", useUnmergedTree = true).assertExists()
            composeTestRule.onNodeWithTag("popover_close_button", useUnmergedTree = true).performClick()
            composeTestRule.waitForIdle()

            // Bottom bar M3 active pill on Cajas, numeric badge on Préstamos, and expandable + Nuevo FAB
            composeTestRule.onNodeWithTag("bottom_nav_active_pill_cajas", useUnmergedTree = true).assertExists()
            composeTestRule.onNodeWithTag("loans_nav_badge", useUnmergedTree = true).assertExists()
            composeTestRule.onNodeWithText("1", useUnmergedTree = true).assertExists()
            composeTestRule.onNodeWithTag("add_root_new_fab", useUnmergedTree = true).assertExists()
            composeTestRule.onAllNodesWithTag("add_root_box_fab", useUnmergedTree = true).assertCountEquals(0)
            composeTestRule.onAllNodesWithTag("add_root_item_fab", useUnmergedTree = true).assertCountEquals(0)

            composeTestRule.onNodeWithTag("add_root_new_fab", useUnmergedTree = true).performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("add_root_item_fab", useUnmergedTree = true).assertExists()
            composeTestRule.onNodeWithTag("add_root_box_fab", useUnmergedTree = true).assertExists()
            composeTestRule.onNodeWithTag("root_add_menu_scrim", useUnmergedTree = true).performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onAllNodesWithTag("add_root_box_fab", useUnmergedTree = true).assertCountEquals(0)
        } finally {
            db.itemDao().deleteAllItems()
            db.boxDao().deleteAllBoxes()
            db.zoneDao().deleteAllZones()
        }
    }

    @Test
    fun mainInventoryPorZonasWithZeroBoxesAndExistingZonesShowsZoneHeadersNotEmptyState(): Unit = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = AppDatabase.getDatabase(app)
        db.itemDao().deleteAllItems()
        db.boxDao().deleteAllBoxes()
        db.zoneDao().deleteAllZones()

        val vm = InventoryViewModel(app)
        // Esperar a que seedInitialDataIfNeeded() termine si la BD estaba vacía, y luego simular usuario con 0 cajas y 2 zonas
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
                ZoneEntity(name = "Trastero", iconKey = "warehouse", colorHex = "#F59E0B", sortOrder = 1)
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
            val hasZone = composeTestRule.onAllNodesWithTag("zone_group_header_Estudio", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
            val noBoxesLeft = composeTestRule.onAllNodesWithText("Agrupación: Por Zonas (2)", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
            if (hasZone && noBoxesLeft) break
            delay(25)
            attempts++
        }

        try {
            composeTestRule.onNodeWithText("Agrupación: Por Zonas (2)", useUnmergedTree = true).assertIsDisplayed()
            composeTestRule.onNodeWithTag("zone_group_header_Estudio", useUnmergedTree = true).assertExists()
            composeTestRule.onNodeWithTag("zone_group_header_Trastero", useUnmergedTree = true).assertExists()
            composeTestRule.onNodeWithTag("empty_zone_label_Estudio", useUnmergedTree = true).assertExists()
            composeTestRule.onAllNodesWithText("Sin cajas en esta zona", useUnmergedTree = true).assertCountEquals(2)
            composeTestRule.onAllNodesWithText("No tienes cajas todavía", useUnmergedTree = true).assertCountEquals(0)
        } finally {
            db.itemDao().deleteAllItems()
            db.boxDao().deleteAllBoxes()
            db.zoneDao().deleteAllZones()
        }
    }

    @Test
    fun boxDenseCardAndBoxGridCardAlignLoanedCountAndTouchTargets() {
        val boxCounts = BoxWithCounts(
            box = BoxEntity(
                id = "alt_box_1",
                name = "Herramientas Pro",
                zone = "Taller",
                colorHex = "#3B82F6",
                iconName = "build",
                isFragile = true
            ),
            childBoxesCount = 1,
            itemsCount = 4
        )
        val zoneMap = mapOf(
            "taller" to ZoneEntity(
                name = "Taller",
                iconKey = "build",
                colorHex = "#F59E0B"
            )
        )

        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    BoxDenseCard(
                        boxWithCounts = boxCounts,
                        loanedCount = 1,
                        showZoneText = true,
                        zoneEntities = zoneMap,
                        onClick = {},
                        onMove = {},
                        onEdit = {},
                        onDelete = {}
                    )
                    BoxGridCard(
                        boxWithCounts = boxCounts.copy(
                            box = boxCounts.box.copy(id = "alt_grid_1")
                        ),
                        loanedCount = 1,
                        zoneEntities = zoneMap,
                        onClick = {},
                        onMove = {},
                        onEdit = {},
                        onDelete = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("box_dense_alt_box_1", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("box_grid_alt_grid_1", useUnmergedTree = true).assertExists()
        composeTestRule.onAllNodesWithText("1 en préstamo", useUnmergedTree = true).assertCountEquals(2)
        composeTestRule.onNodeWithTag("fragile_badge_alt_box_1", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("fragile_badge_alt_grid_1", useUnmergedTree = true).assertExists()

        val gridMenuBounds = composeTestRule.onNodeWithTag("box_menu_alt_grid_1", useUnmergedTree = true)
            .assertExists()
            .getUnclippedBoundsInRoot()
        assertTrue(
            "El botón contextual de BoxGridCard debe tener área táctil >= 48dp",
            (gridMenuBounds.right - gridMenuBounds.left) >= 47.5.dp &&
                (gridMenuBounds.bottom - gridMenuBounds.top) >= 47.5.dp
        )
    }

    @Test
    fun mainInventoryPrestamosTabStaysEmbeddedAndComputesRealAvailability(): Unit = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = AppDatabase.getDatabase(app)
        db.itemDao().deleteAllItems()
        db.boxDao().deleteAllBoxes()
        db.zoneDao().deleteAllZones()

        db.boxDao().insertBox(BoxEntity(id = "loan_box", name = "Caja Audio", zone = "Estudio"))
        db.itemDao().insertItems(
            listOf(
                ItemEntity(id = "li_1", name = "Micrófono", boxId = "loan_box", isLoaned = true, loanedTo = "Carlos", loanedAt = 1000L),
                ItemEntity(id = "li_2", name = "Cable XLR", boxId = "loan_box", isLoaned = false),
                ItemEntity(id = "li_3", name = "Interfaz USB", boxId = "loan_box", isLoaned = false),
                ItemEntity(id = "li_4", name = "Soporte", boxId = "loan_box", isLoaned = false)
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
            val hasLoanBadge = composeTestRule.onAllNodesWithTag("loans_nav_badge", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
            if (hasLoanBadge) break
            delay(25)
            attempts++
        }

        try {
            composeTestRule.onNodeWithTag("bottom_nav_prestamos", useUnmergedTree = true).performClick()
            composeTestRule.waitForIdle()

            // Permanece en pestaña embebida de Préstamos sin expulsar a Cajas
            composeTestRule.onNodeWithTag("loans_tab_content", useUnmergedTree = true).assertExists()
            composeTestRule.onNodeWithTag("bottom_nav_active_pill_prestamos", useUnmergedTree = true).assertExists()
            composeTestRule.onAllNodesWithTag("bottom_nav_active_pill_cajas", useUnmergedTree = true).assertCountEquals(0)

            // Muestra métrica real de disponibilidad (3/4 = 75%) y no "100% Trazabilidad"
            composeTestRule.onNodeWithText("75%", useUnmergedTree = true).assertExists()
            composeTestRule.onNodeWithText("3/4 disp.", useUnmergedTree = true).assertExists()
            composeTestRule.onAllNodesWithText("100%", useUnmergedTree = true).assertCountEquals(0)
            composeTestRule.onAllNodesWithText("Trazabilidad", useUnmergedTree = true).assertCountEquals(0)

            // Tarjeta de préstamo y píldora visibles
            composeTestRule.onNodeWithTag("loan_card_li_1", useUnmergedTree = true).assertExists()
            composeTestRule.onNodeWithTag("loan_status_pill_li_1", useUnmergedTree = true).assertExists()
            composeTestRule.onNodeWithText("En préstamo", useUnmergedTree = true).assertExists()
        } finally {
            db.itemDao().deleteAllItems()
            db.boxDao().deleteAllBoxes()
            db.zoneDao().deleteAllZones()
        }
    }
}
