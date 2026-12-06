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
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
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
import com.example.domain.model.BoxGroupingMode
import com.example.domain.model.InventorySortOption
import com.example.presentation.InventoryViewModel
import com.example.presentation.ZoneGroupHeader
import com.example.presentation.components.BoxDossierCard
import com.example.presentation.components.formatBoxCode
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
    fun dossierTodasLasCajasRespectsThreeTierThumbnailPriorityAndCodeChip() {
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
                        groupingMode = BoxGroupingMode.TODAS_LAS_CAJAS,
                        showZoneChip = true,
                        onClick = {},
                        onMove = {},
                        onEdit = {},
                        onDelete = {}
                    )
                    BoxDossierCard(
                        boxWithDetails = boxNoPhotos,
                        groupingMode = BoxGroupingMode.TODAS_LAS_CAJAS,
                        showZoneChip = true,
                        onClick = {},
                        onMove = {},
                        onEdit = {},
                        onDelete = {}
                    )
                }
            }
        }

        // Priority 1: Box photo wins over item photo in 64.dp x 64.dp thumbnail
        composeTestRule.onNodeWithTag("box_dossier_thumbnail_b_cover", useUnmergedTree = true)
            .assertExists()
            .assertWidthIsEqualTo(64.dp)
            .assertHeightIsEqualTo(64.dp)
        composeTestRule.onNodeWithTag("box_dossier_thumb_box_b_cover", useUnmergedTree = true).assertExists()
        composeTestRule.onAllNodesWithTag("box_dossier_thumb_item_b_cover", useUnmergedTree = true).assertCountEquals(0)
        composeTestRule.onNodeWithTag("box_code_badge_b_cover", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText(formatBoxCode("b_cover"), useUnmergedTree = true).assertExists()

        // Priority 2: First item photo when box photo is absent
        composeTestRule.onNodeWithTag("box_dossier_thumbnail_b_item", useUnmergedTree = true)
            .assertExists()
            .assertWidthIsEqualTo(64.dp)
            .assertHeightIsEqualTo(64.dp)
        composeTestRule.onNodeWithTag("box_dossier_thumb_item_b_item", useUnmergedTree = true).assertExists()
        composeTestRule.onAllNodesWithTag("box_dossier_thumb_box_b_item", useUnmergedTree = true).assertCountEquals(0)
        composeTestRule.onNodeWithTag("box_code_badge_b_item", useUnmergedTree = true).assertExists()

        // Priority 3: Warm icon fallback when neither box nor item has photos
        composeTestRule.onNodeWithTag("box_dossier_thumbnail_b_empty", useUnmergedTree = true)
            .assertExists()
            .assertWidthIsEqualTo(64.dp)
            .assertHeightIsEqualTo(64.dp)
        composeTestRule.onNodeWithTag("box_dossier_fallback_icon_b_empty", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("box_code_badge_b_empty", useUnmergedTree = true).assertExists()

        // Never renders bottom circle strip in TODAS_LAS_CAJAS mode
        composeTestRule.onAllNodesWithTag("box_miniatures_b_cover", useUnmergedTree = true).assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("box_miniatures_b_item", useUnmergedTree = true).assertCountEquals(0)
    }

    @Test
    fun dossierPorZonasShowsCirclesOnlyWhenItemPhotosExistAndHidesStripOtherwise() {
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
            childBoxesCount = 0,
            itemsCount = 3,
            itemPhotoUris = emptyList()
        )

        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = false) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    BoxDossierCard(
                        boxWithDetails = boxWith5ItemPhotos,
                        groupingMode = BoxGroupingMode.POR_ZONAS,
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

        // Top badge is 48dp category icon badge in POR_ZONAS
        composeTestRule.onNodeWithTag("box_icon_badge_z_photos", useUnmergedTree = true)
            .assertExists()
            .assertWidthIsEqualTo(48.dp)
            .assertHeightIsEqualTo(48.dp)
        composeTestRule.onNodeWithTag("box_icon_badge_z_no_photos", useUnmergedTree = true)
            .assertExists()
            .assertWidthIsEqualTo(48.dp)
            .assertHeightIsEqualTo(48.dp)
        composeTestRule.onAllNodesWithTag("box_dossier_thumbnail_z_photos", useUnmergedTree = true).assertCountEquals(0)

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

        // Verifica que también renderiza correctamente en tema Oscuro/AMOLED
        composeTestRule.onNodeWithTag("box_miniatures_z_photos_dark", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("box_miniatures_more_z_photos_dark", useUnmergedTree = true).assertExists()
        composeTestRule.onAllNodesWithText("+2", useUnmergedTree = true).assertCountEquals(2)

        // Without item photos (even if box has primaryPhotoUri): completely hides circle strip
        composeTestRule.onAllNodesWithTag("box_miniatures_z_no_photos", useUnmergedTree = true).assertCountEquals(0)
        composeTestRule.onNodeWithText("3 objetos", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText("0 subcajas", useUnmergedTree = true).assertExists()
    }

    @Test
    fun zoneGroupHeaderRendersCircularIconWithHorizontalPaddingAndNoLeftClipping() {
        var toggleCount = 0
        val sampleZone = ZoneEntity(
            name = "Trastero",
            description = "Estantería metálica · Sótano",
            iconKey = "warehouse",
            colorHex = "#F59E0B"
        )

        composeTestRule.setContent {
            Column {
                // Tema Oscuro / AMOLED
                MyApplicationTheme(darkTheme = true) {
                    ZoneGroupHeader(
                        zoneName = "Trastero",
                        boxesCount = 2,
                        zoneEntity = sampleZone,
                        zoneColor = Color(0xFFF59E0B),
                        isCollapsed = false,
                        onToggleExpand = { toggleCount++ }
                    )
                }
                // Tema Claro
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
                        onToggleExpand = {}
                    )
                }
            }
        }

        // Verifica que el icono circular tenga dimensiones cuadradas exactas (38.dp x 38.dp) y margen izquierdo >= 16.dp
        val trasteroIconNode = composeTestRule.onNodeWithTag("zone_group_icon_Trastero", useUnmergedTree = true)
        trasteroIconNode.assertExists()
            .assertWidthIsEqualTo(38.dp)
            .assertHeightIsEqualTo(38.dp)
        val trasteroBounds = trasteroIconNode.getUnclippedBoundsInRoot()
        assertTrue(
            "El icono de zona debe tener margen izquierdo >= 16.dp, actual=${trasteroBounds.left}",
            trasteroBounds.left >= 15.5.dp
        )

        val estudioIconNode = composeTestRule.onNodeWithTag("zone_group_icon_Estudio", useUnmergedTree = true)
        estudioIconNode.assertExists()
            .assertWidthIsEqualTo(38.dp)
            .assertHeightIsEqualTo(38.dp)
        val estudioBounds = estudioIconNode.getUnclippedBoundsInRoot()
        assertTrue(
            "El icono de zona en tema claro debe tener margen izquierdo >= 16.dp, actual=${estudioBounds.left}",
            estudioBounds.left >= 15.5.dp
        )

        // Verifica contenido textual y clic de expansión/colapso
        composeTestRule.onNodeWithText("Trastero", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText("2 cajas", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText("Estantería metálica · Sótano", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("zone_group_header_Trastero").performClick()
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
}
