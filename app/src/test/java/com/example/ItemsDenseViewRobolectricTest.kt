package com.example

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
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
import com.example.presentation.components.formatBoxCode
import com.example.presentation.components.resolveItemDenseLocation
import com.example.ui.theme.MyApplicationTheme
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
import org.robolectric.shadows.ShadowLooper
import java.io.File
import java.io.FileOutputStream

internal object DenseCatalogTestHelper {

    fun createSamplePngFile(context: Context, name: String): String {
        val file = File(context.cacheDir, name)
        val bmp = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
        FileOutputStream(file).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        return file.absolutePath
    }

    suspend fun seedDeterministicInventory(
        app: Application,
        db: AppDatabase,
        vm: InventoryViewModel
    ): String {
        var seedWait = 0
        while (db.boxDao().getAllBoxesSync().isEmpty() && seedWait < 40) {
            delay(25)
            seedWait++
        }
        db.itemDao().deleteAllItems()
        db.boxDao().deleteAllBoxes()
        db.zoneDao().deleteAllZones()
        db.categoryDao().deleteAllCategories()

        val catTools = CategoryEntity(
            id = "dense_cat_tools",
            name = "Herramientas",
            iconName = "build",
            colorHex = "#F59E0B"
        )
        val catElec = CategoryEntity(
            id = "dense_cat_elec",
            name = "Electrónica",
            iconName = "memory",
            colorHex = "#3B82F6"
        )
        db.categoryDao().insertCategories(listOf(catTools, catElec))

        db.zoneDao().insertZones(
            listOf(
                ZoneEntity(name = "Taller", iconKey = "build", colorHex = "#F59E0B", sortOrder = 0),
                ZoneEntity(name = "Estudio", iconKey = "desk", colorHex = "#3B82F6", sortOrder = 1)
            )
        )

        val rootBox = BoxEntity(
            id = "dense_box_root",
            name = "Armario Herramientas",
            zone = "Taller",
            colorHex = "#F59E0B"
        )
        val subBox = BoxEntity(
            id = "dense_box_sub",
            name = "Estuche Brocas HSS",
            parentBoxId = "dense_box_root",
            zone = null,
            colorHex = "#F59E0B"
        )
        val noZoneBox = BoxEntity(
            id = "dense_box_no_zone",
            name = "Caja Auxiliar Sin Zona",
            zone = null,
            colorHex = "#10B981"
        )
        db.boxDao().insertBoxes(listOf(rootBox, subBox, noZoneBox))

        val photoPath = createSamplePngFile(app, "dense_item_photo.png")

        val items = listOf(
            // 1. Objeto con foto real, disponible, en caja raíz con nombre largo
            ItemEntity(
                id = "dense_i_photo",
                name = "Taladro Percutor Inalámbrico Profesional 20V Brushless",
                boxId = "dense_box_root",
                categoryId = "dense_cat_tools",
                primaryPhotoUri = photoPath,
                quantity = 2,
                isLoaned = false
            ),
            // 2. Objeto sin foto, prestado, en subcaja
            ItemEntity(
                id = "dense_i_subbox_loaned",
                name = "Juego Brocas Titanio 1-10mm",
                boxId = "dense_box_sub",
                categoryId = "dense_cat_tools",
                primaryPhotoUri = null,
                quantity = 1,
                isLoaned = true,
                loanedTo = "Carlos"
            ),
            // 3. Objeto con URI rota (fallback icono), en caja sin zona y ruta larga
            ItemEntity(
                id = "dense_i_broken_photo_nozone",
                name = "Multímetro Digital True RMS Auto-Rango",
                boxId = "dense_box_no_zone",
                categoryId = "dense_cat_elec",
                primaryPhotoUri = "/nonexistent/path/broken_image_123.jpg",
                quantity = 4,
                isLoaned = false
            ),
            // 4. Objeto suelto con zona pero sin caja
            ItemEntity(
                id = "dense_i_loose_zone",
                name = "Regleta Protegida 6 Tomas",
                boxId = null,
                zone = "Estudio",
                categoryId = "dense_cat_elec",
                primaryPhotoUri = null,
                quantity = 3,
                isLoaned = false
            ),
            // 5. Objeto suelto sin zona ni caja
            ItemEntity(
                id = "dense_i_loose_none",
                name = "Cinta Métrica Láser",
                boxId = null,
                zone = null,
                categoryId = "dense_cat_tools",
                primaryPhotoUri = null,
                quantity = 1,
                isLoaned = true,
                loanedTo = null
            )
        )
        db.itemDao().insertItems(items)

        // Independent settings: Boxes stay in CUADRICULA, Catalog uses LISTA_DENSA
        vm.setBoxDisplayFormat(BoxDisplayFormat.CUADRICULA)
        vm.setCatalogDisplayFormat(BoxDisplayFormat.LISTA_DENSA)
        vm.setGroupingMode(BoxGroupingMode.OBJETOS)

        return photoPath
    }

    suspend fun waitForDenseCatalog(composeTestRule: ComposeContentTestRule) {
        var attempts = 0
        while (attempts < 100) {
            ShadowLooper.idleMainLooper()
            composeTestRule.waitForIdle()
            val ready = composeTestRule
                .onAllNodesWithTag("item_dense_dense_i_photo", useUnmergedTree = true)
                .fetchSemanticsNodes()
                .isNotEmpty()
            if (ready) break
            delay(25)
            attempts++
        }
    }

    fun assertDenseListBehaviorAndLayout(
        composeTestRule: ComposeContentTestRule,
        vm: InventoryViewModel
    ) {
        // 1. Exclusive LISTA_DENSA presentation: Dossier & Grid cards are NOT rendered
        composeTestRule.onAllNodesWithTag("item_card_dense_i_photo", useUnmergedTree = true)
            .assertCountEquals(0)
        composeTestRule.onAllNodesWithTag("item_grid_dense_i_photo", useUnmergedTree = true)
            .assertCountEquals(0)

        // 2. Photo item: thumbnail present, no fallback icon, available status, quantity, root box code & path
        composeTestRule.onNodeWithTag("item_dense_dense_i_photo", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("item_dense_stripe_dense_i_photo", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("item_dense_thumb_dense_i_photo", useUnmergedTree = true).assertExists()
        composeTestRule.onAllNodesWithTag("item_dense_fallback_icon_dense_i_photo", useUnmergedTree = true)
            .assertCountEquals(0)
        composeTestRule.onNodeWithTag("item_dense_qty_dense_i_photo", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText("2 uds", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText(formatBoxCode("dense_box_root"), useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText("Taller › Armario Herramientas", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("item_dense_chevron_dense_i_photo", useUnmergedTree = true).assertExists()

        // Assert zero overlap on row 1 (long name vs status badge, and badges vs location/chevron)
        val nameBounds = composeTestRule.onNodeWithTag("item_dense_name_dense_i_photo", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        val statusBounds = composeTestRule.onNodeWithTag("item_dense_status_dense_i_photo", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        assertTrue("Name width should remain legible (> 80dp)", (nameBounds.right - nameBounds.left).value > 80f)
        assertTrue("Name must not overlap status badge", nameBounds.right <= statusBounds.left)

        val qtyBounds = composeTestRule.onNodeWithTag("item_dense_qty_dense_i_photo", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        val boxCodeBounds = composeTestRule.onNodeWithTag("item_dense_box_code_dense_i_photo", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        val locBounds = composeTestRule.onNodeWithTag("item_dense_location_dense_i_photo", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        val chevronBounds = composeTestRule.onNodeWithTag("item_dense_chevron_dense_i_photo", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        val locWidth = (locBounds.right - locBounds.left).value
        assertTrue(
            "Location width should remain legible (> 40dp), was=$locWidth " +
                "(qty=$qtyBounds, box=$boxCodeBounds, loc=$locBounds, chev=$chevronBounds, name=$nameBounds, status=$statusBounds)",
            locWidth > 40f
        )
        assertTrue("Location ($locBounds) must not overlap chevron ($chevronBounds)", locBounds.right <= chevronBounds.left)

        // 3. Sub-box loaned item: fallback icon, loaned state with borrower, sub-box hierarchy, box code
        composeTestRule.onNodeWithTag("item_dense_dense_i_subbox_loaned", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("item_dense_fallback_icon_dense_i_subbox_loaned", useUnmergedTree = true)
            .assertExists()
        composeTestRule.onNodeWithText("Prestado · Carlos", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText(formatBoxCode("dense_box_sub"), useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText("Taller › Armario Herramientas › Estuche Brocas HSS", useUnmergedTree = true)
            .assertExists()

        // 4. Broken photo URI & box without zone: renders cleanly without crash and shows Sin zona path
        composeTestRule.onNodeWithTag("item_dense_dense_i_broken_photo_nozone", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("4 uds", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText(formatBoxCode("dense_box_no_zone"), useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText("Sin zona › Caja Auxiliar Sin Zona", useUnmergedTree = true).assertExists()

        // 5. Loose item with zone & loose item without zone: no box code badge, proper location text
        composeTestRule.onNodeWithTag("item_dense_dense_i_loose_zone", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onAllNodesWithTag("item_dense_box_code_dense_i_loose_zone", useUnmergedTree = true)
            .assertCountEquals(0)
        composeTestRule.onNodeWithText("Estudio · Sin caja", useUnmergedTree = true).assertExists()

        composeTestRule.onNodeWithTag("item_dense_dense_i_loose_none", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onAllNodesWithTag("item_dense_box_code_dense_i_loose_none", useUnmergedTree = true)
            .assertCountEquals(0)
        composeTestRule.onNodeWithText("Sin caja", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText("Prestado", useUnmergedTree = true).assertExists()

        // 6. Tapping a row opens ObjectDetailSheet for that exact item
        composeTestRule.onNodeWithTag("item_dense_dense_i_subbox_loaned", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("object_detail_sheet", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Juego Brocas Titanio 1-10mm", useUnmergedTree = true)
            .fetchSemanticsNodes()
            .let { assertTrue("Detail sheet should show tapped item name", it.size >= 2) }

        // 7. Check catalogDisplayFormat vs boxDisplayFormat independence
        assertEquals(BoxDisplayFormat.LISTA_DENSA, vm.catalogDisplayFormat.value)
        assertEquals(BoxDisplayFormat.CUADRICULA, vm.boxDisplayFormat.value)
        vm.setGroupingMode(BoxGroupingMode.TODAS_LAS_CAJAS)
        assertEquals(BoxDisplayFormat.CUADRICULA, vm.displayFormat.value)
        assertEquals(BoxDisplayFormat.LISTA_DENSA, vm.catalogDisplayFormat.value)
        vm.setGroupingMode(BoxGroupingMode.OBJETOS)
        assertEquals(BoxDisplayFormat.LISTA_DENSA, vm.displayFormat.value)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h884dp")
class ItemsDenseView390dpRobolectricTest {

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
    fun denseObjectCatalogRendersAndNavigatesCorrectlyAt390dp(): Unit = runBlocking {
        val vm = InventoryViewModel(app)
        DenseCatalogTestHelper.seedDeterministicInventory(app, db, vm)

        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                MainInventoryScreen(viewModel = vm)
            }
        }

        DenseCatalogTestHelper.waitForDenseCatalog(composeTestRule)
        DenseCatalogTestHelper.assertDenseListBehaviorAndLayout(composeTestRule, vm)
    }

    @Test
    fun resolveItemDenseLocationHandlesAllHierarchyCases() {
        val root = BoxEntity(id = "b_root", name = "Herramientas", zone = "Taller")
        val sub = BoxEntity(id = "b_sub", name = "Cajón 2", parentBoxId = "b_root", zone = null)
        val deepSub = BoxEntity(id = "b_deep", name = "Brocas", parentBoxId = "b_sub", zone = null)
        val noZone = BoxEntity(id = "b_nz", name = "Cajón Suelto", zone = null)
        val cycleA = BoxEntity(id = "cyc_a", name = "Ciclo A", parentBoxId = "cyc_b", zone = "Z1")
        val cycleB = BoxEntity(id = "cyc_b", name = "Ciclo B", parentBoxId = "cyc_a", zone = null)

        val map = listOf(root, sub, deepSub, noZone, cycleA, cycleB).associateBy { it.id }

        val deepInfo = resolveItemDenseLocation(
            ItemEntity(id = "i1", name = "Broca 5mm", boxId = "b_deep"),
            map
        )
        assertEquals("Taller › Herramientas › Cajón 2 › Brocas", deepInfo.locationText)
        assertEquals(formatBoxCode("b_deep"), deepInfo.boxCode)
        assertTrue(deepInfo.isSubBox)

        val noZoneInfo = resolveItemDenseLocation(
            ItemEntity(id = "i2", name = "Tornillos", boxId = "b_nz"),
            map
        )
        assertEquals("Sin zona › Cajón Suelto", noZoneInfo.locationText)
        assertEquals(formatBoxCode("b_nz"), noZoneInfo.boxCode)

        val looseZoneInfo = resolveItemDenseLocation(
            ItemEntity(id = "i3", name = "Flexo", boxId = null, zone = "Estudio"),
            map
        )
        assertEquals("Estudio · Sin caja", looseZoneInfo.locationText)
        assertNull(looseZoneInfo.boxCode)

        val looseNoneInfo = resolveItemDenseLocation(
            ItemEntity(id = "i4", name = "Llave", boxId = null, zone = null),
            map
        )
        assertEquals("Sin caja", looseNoneInfo.locationText)
        assertNull(looseNoneInfo.boxCode)

        // Cycle protection terminates safely
        val cycleInfo = resolveItemDenseLocation(
            ItemEntity(id = "i5", name = "Loop", boxId = "cyc_b"),
            map
        )
        assertEquals("Z1 › Ciclo A › Ciclo B", cycleInfo.locationText)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class ItemsDenseView411dpRobolectricTest {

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
    fun denseObjectCatalogRendersAndNavigatesCorrectlyAt411dp(): Unit = runBlocking {
        val vm = InventoryViewModel(app)
        DenseCatalogTestHelper.seedDeterministicInventory(app, db, vm)

        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                MainInventoryScreen(viewModel = vm)
            }
        }

        DenseCatalogTestHelper.waitForDenseCatalog(composeTestRule)
        DenseCatalogTestHelper.assertDenseListBehaviorAndLayout(composeTestRule, vm)
    }
}