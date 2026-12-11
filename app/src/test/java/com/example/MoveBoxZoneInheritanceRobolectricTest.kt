package com.example

import android.app.Application
import android.content.Context
import androidx.room.withTransaction
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.dao.ItemDao
import com.example.data.local.entity.BoxEntity
import com.example.data.local.entity.ItemEntity
import com.example.data.local.entity.ZoneEntity
import com.example.data.repository.InventoryRepository
import com.example.domain.usecase.MoveBoxResult
import com.example.domain.usecase.MoveBoxUseCase
import com.example.presentation.InventoryViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class MoveBoxZoneInheritanceRobolectricTest {

    private lateinit var app: Application
    private lateinit var db: AppDatabase
    private lateinit var repo: InventoryRepository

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
        repo = InventoryRepository(db)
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
    fun moveBoxAcrossZonesPropagatesZoneToFourLevelsAndSyncsItemsWithoutChangingBoxIds(): Unit = runBlocking {
        db.zoneDao().insertZones(
            listOf(
                ZoneEntity(name = "Trastero", sortOrder = 0),
                ZoneEntity(name = "Estudio", sortOrder = 1)
            )
        )

        val destStudyBox = BoxEntity(id = "dest_study", name = "Armario Estudio", parentBoxId = null, zone = "Estudio")
        val n1 = BoxEntity(id = "n1", name = "Nivel 1", parentBoxId = null, zone = "Trastero")
        val n2 = BoxEntity(id = "n2", name = "Nivel 2", parentBoxId = "n1", zone = "Trastero")
        val n3 = BoxEntity(id = "n3", name = "Nivel 3", parentBoxId = "n2", zone = "Trastero")
        val n4 = BoxEntity(id = "n4", name = "Nivel 4", parentBoxId = "n3", zone = "Trastero")
        val unrelated = BoxEntity(id = "other_trastero", name = "Caja Hermana", parentBoxId = null, zone = "Trastero")
        db.boxDao().insertBoxes(listOf(destStudyBox, n1, n2, n3, n4, unrelated))

        val itemN1 = ItemEntity(id = "it_n1", name = "Objeto N1", boxId = "n1", zone = "Trastero")
        val itemN2 = ItemEntity(id = "it_n2", name = "Objeto N2", boxId = "n2", zone = "Trastero")
        val itemN3 = ItemEntity(id = "it_n3", name = "Objeto N3", boxId = "n3", zone = "Trastero")
        val itemN4 = ItemEntity(id = "it_n4", name = "Objeto N4", boxId = "n4", zone = "Trastero")
        val itemUnrelated = ItemEntity(id = "it_other", name = "Objeto Hermano", boxId = "other_trastero", zone = "Trastero")
        val itemLoose = ItemEntity(id = "it_loose", name = "Objeto Suelto", boxId = null, zone = "Trastero")
        db.itemDao().insertItems(listOf(itemN1, itemN2, itemN3, itemN4, itemUnrelated, itemLoose))

        val result = repo.moveBox("n1", "dest_study")
        assertTrue(result is MoveBoxResult.Success)

        // Parent link updated on moved box only; internal hierarchy intact
        assertEquals("dest_study", db.boxDao().getBoxById("n1")?.parentBoxId)
        assertEquals("n1", db.boxDao().getBoxById("n2")?.parentBoxId)
        assertEquals("n2", db.boxDao().getBoxById("n3")?.parentBoxId)
        assertEquals("n3", db.boxDao().getBoxById("n4")?.parentBoxId)

        // All 4 subtree boxes inherited destination zone
        assertEquals("Estudio", db.boxDao().getBoxById("n1")?.zone)
        assertEquals("Estudio", db.boxDao().getBoxById("n2")?.zone)
        assertEquals("Estudio", db.boxDao().getBoxById("n3")?.zone)
        assertEquals("Estudio", db.boxDao().getBoxById("n4")?.zone)

        // All subtree items synced items.zone while keeping original boxId
        listOf("it_n1" to "n1", "it_n2" to "n2", "it_n3" to "n3", "it_n4" to "n4").forEach { (itemId, expectedBoxId) ->
            val fetched = db.itemDao().getItemById(itemId)!!
            assertEquals(expectedBoxId, fetched.boxId)
            assertEquals("Estudio", fetched.zone)
        }

        // Unrelated box and loose item remained in Trastero
        assertEquals("Trastero", db.boxDao().getBoxById("other_trastero")?.zone)
        assertEquals("Trastero", db.itemDao().getItemById("it_other")?.zone)
        assertEquals("Trastero", db.itemDao().getItemById("it_loose")?.zone)
    }

    @Test
    fun moveBoxToUnzonedTargetBoxClearsZoneAcrossSubtreeAndItems(): Unit = runBlocking {
        db.zoneDao().insertZone(ZoneEntity(name = "Trastero", sortOrder = 0))

        val unzonedDest = BoxEntity(id = "dest_unzoned", name = "Sin Zona Destino", parentBoxId = null, zone = null)
        val srcParent = BoxEntity(id = "src_p", name = "Origen", parentBoxId = null, zone = "Trastero")
        val srcChild = BoxEntity(id = "src_c", name = "Suborigen", parentBoxId = "src_p", zone = "Trastero")
        val srcGrandChild = BoxEntity(id = "src_gc", name = "Nieto", parentBoxId = "src_c", zone = "Trastero")
        db.boxDao().insertBoxes(listOf(unzonedDest, srcParent, srcChild, srcGrandChild))

        db.itemDao().insertItems(
            listOf(
                ItemEntity(id = "i1", name = "Item 1", boxId = "src_p", zone = "Trastero"),
                ItemEntity(id = "i2", name = "Item 2", boxId = "src_gc", zone = "Trastero")
            )
        )

        val result = repo.moveBox("src_p", "dest_unzoned")
        assertTrue(result is MoveBoxResult.Success)

        assertEquals("dest_unzoned", db.boxDao().getBoxById("src_p")?.parentBoxId)
        assertNull(db.boxDao().getBoxById("src_p")?.zone)
        assertEquals("src_p", db.boxDao().getBoxById("src_c")?.parentBoxId)
        assertNull(db.boxDao().getBoxById("src_c")?.zone)
        assertEquals("src_c", db.boxDao().getBoxById("src_gc")?.parentBoxId)
        assertNull(db.boxDao().getBoxById("src_gc")?.zone)

        assertEquals("src_p", db.itemDao().getItemById("i1")?.boxId)
        assertNull(db.itemDao().getItemById("i1")?.zone)
        assertEquals("src_gc", db.itemDao().getItemById("i2")?.boxId)
        assertNull(db.itemDao().getItemById("i2")?.zone)
    }

    @Test
    fun moveSubboxToRootWithoutExplicitZonePreservesZoneAndNormalizesDescendants(): Unit = runBlocking {
        db.zoneDao().insertZones(
            listOf(
                ZoneEntity(name = "Trastero", sortOrder = 0),
                ZoneEntity(name = "Taller", sortOrder = 1)
            )
        )

        val rootParent = BoxEntity(id = "root_p", name = "Estantería", parentBoxId = null, zone = "Trastero")
        val sub = BoxEntity(id = "sub", name = "Caja Hija", parentBoxId = "root_p", zone = "Trastero")
        val grandInconsistent = BoxEntity(id = "grand", name = "Subcaja Desfasada", parentBoxId = "sub", zone = "Taller")
        db.boxDao().insertBoxes(listOf(rootParent, sub, grandInconsistent))

        db.itemDao().insertItems(
            listOf(
                ItemEntity(id = "it_sub", name = "Tornillos", boxId = "sub", zone = "Trastero"),
                ItemEntity(id = "it_grand", name = "Brocas", boxId = "grand", zone = "Taller")
            )
        )

        // Move to root without specifying targetZone -> must NOT clear zone to null; preserves "Trastero"
        val result = repo.moveBox("sub", targetParentBoxId = null, targetZone = null)
        assertTrue(result is MoveBoxResult.Success)

        assertNull(db.boxDao().getBoxById("sub")?.parentBoxId)
        assertEquals("Trastero", db.boxDao().getBoxById("sub")?.zone)
        assertEquals("sub", db.boxDao().getBoxById("grand")?.parentBoxId)
        assertEquals("Trastero", db.boxDao().getBoxById("grand")?.zone)

        assertEquals("sub", db.itemDao().getItemById("it_sub")?.boxId)
        assertEquals("Trastero", db.itemDao().getItemById("it_sub")?.zone)
        assertEquals("grand", db.itemDao().getItemById("it_grand")?.boxId)
        assertEquals("Trastero", db.itemDao().getItemById("it_grand")?.zone)
    }

    @Test
    fun moveBoxToRootWithExplicitDifferentZonePropagatesAcrossSubtreeAndViewModel(): Unit = runBlocking {
        db.zoneDao().insertZones(
            listOf(
                ZoneEntity(name = "Trastero", sortOrder = 0),
                ZoneEntity(name = "Garaje", sortOrder = 1)
            )
        )

        val oldParent = BoxEntity(id = "old_p", name = "Estantería", parentBoxId = null, zone = "Trastero")
        val sub = BoxEntity(id = "sub_move", name = "Caja Mudanza", parentBoxId = "old_p", zone = "Trastero")
        val grand = BoxEntity(id = "grand_move", name = "Subcaja Interna", parentBoxId = "sub_move", zone = "Trastero")
        val greatGrand = BoxEntity(id = "gg_move", name = "Bisnieta", parentBoxId = "grand_move", zone = "Trastero")
        db.boxDao().insertBoxes(listOf(oldParent, sub, grand, greatGrand))

        db.itemDao().insertItems(
            listOf(
                ItemEntity(id = "i_sub", name = "Linterna", boxId = "sub_move", zone = "Trastero"),
                ItemEntity(id = "i_gg", name = "Pilas", boxId = "gg_move", zone = "Trastero")
            )
        )

        // 1. Subbox -> root with explicit zone "Garaje"
        val vm = InventoryViewModel(app)
        vm.executeMoveBox("sub_move", targetParentBoxId = null, targetZone = "Garaje")

        var wait = 0
        while (db.boxDao().getBoxById("sub_move")?.parentBoxId != null && wait < 60) {
            ShadowLooper.idleMainLooper()
            delay(25)
            wait++
        }
        // Wait briefly for zone propagation commit inside transaction
        wait = 0
        while (db.boxDao().getBoxById("gg_move")?.zone != "Garaje" && wait < 60) {
            ShadowLooper.idleMainLooper()
            delay(25)
            wait++
        }

        assertNull(db.boxDao().getBoxById("sub_move")?.parentBoxId)
        assertEquals("Garaje", db.boxDao().getBoxById("sub_move")?.zone)
        assertEquals("sub_move", db.boxDao().getBoxById("grand_move")?.parentBoxId)
        assertEquals("Garaje", db.boxDao().getBoxById("grand_move")?.zone)
        assertEquals("grand_move", db.boxDao().getBoxById("gg_move")?.parentBoxId)
        assertEquals("Garaje", db.boxDao().getBoxById("gg_move")?.zone)

        assertEquals("sub_move", db.itemDao().getItemById("i_sub")?.boxId)
        assertEquals("Garaje", db.itemDao().getItemById("i_sub")?.zone)
        assertEquals("gg_move", db.itemDao().getItemById("i_gg")?.boxId)
        assertEquals("Garaje", db.itemDao().getItemById("i_gg")?.zone)

        // 2. Box already at root -> explicitly changing zone to "Desván" (new zone auto-registered)
        val rootMoveRes = repo.moveBox("sub_move", targetParentBoxId = null, targetZone = "Desván")
        assertTrue(rootMoveRes is MoveBoxResult.Success)
        assertNull(db.boxDao().getBoxById("sub_move")?.parentBoxId)
        assertEquals("Desván", db.boxDao().getBoxById("sub_move")?.zone)
        assertEquals("Desván", db.boxDao().getBoxById("gg_move")?.zone)
        assertEquals("Desván", db.itemDao().getItemById("i_gg")?.zone)
    }

    @Test
    fun moveBoxWithinSameZoneNormalizesInconsistentDescendantsAndItems(): Unit = runBlocking {
        db.zoneDao().insertZones(
            listOf(
                ZoneEntity(name = "Trastero", sortOrder = 0),
                ZoneEntity(name = "Taller", sortOrder = 1)
            )
        )

        val destSameZone = BoxEntity(id = "dest_same", name = "Estantería A", parentBoxId = null, zone = "Trastero")
        val movedRoot = BoxEntity(id = "moved_root", name = "Caja Principal", parentBoxId = null, zone = "Trastero")
        val childTaller = BoxEntity(id = "child_taller", name = "Subcaja Taller", parentBoxId = "moved_root", zone = "Taller")
        val grandNull = BoxEntity(id = "grand_null", name = "Subcaja Sin Zona", parentBoxId = "child_taller", zone = null)
        db.boxDao().insertBoxes(listOf(destSameZone, movedRoot, childTaller, grandNull))

        db.itemDao().insertItems(
            listOf(
                ItemEntity(id = "it_taller", name = "Martillo", boxId = "child_taller", zone = "Taller"),
                ItemEntity(id = "it_null", name = "Cinta", boxId = "grand_null", zone = null)
            )
        )

        val result = repo.moveBox("moved_root", "dest_same")
        assertTrue(result is MoveBoxResult.Success)

        assertEquals("dest_same", db.boxDao().getBoxById("moved_root")?.parentBoxId)
        assertEquals("moved_root", db.boxDao().getBoxById("child_taller")?.parentBoxId)
        assertEquals("child_taller", db.boxDao().getBoxById("grand_null")?.parentBoxId)

        assertEquals("Trastero", db.boxDao().getBoxById("moved_root")?.zone)
        assertEquals("Trastero", db.boxDao().getBoxById("child_taller")?.zone)
        assertEquals("Trastero", db.boxDao().getBoxById("grand_null")?.zone)

        assertEquals("child_taller", db.itemDao().getItemById("it_taller")?.boxId)
        assertEquals("Trastero", db.itemDao().getItemById("it_taller")?.zone)
        assertEquals("grand_null", db.itemDao().getItemById("it_null")?.boxId)
        assertEquals("Trastero", db.itemDao().getItemById("it_null")?.zone)
    }

    @Test
    fun moveBoxRejectsHierarchyCyclesWithoutModifyingDatabase(): Unit = runBlocking {
        db.zoneDao().insertZone(ZoneEntity(name = "Trastero", sortOrder = 0))

        val b1 = BoxEntity(id = "b1", name = "B1", parentBoxId = null, zone = "Trastero")
        val b2 = BoxEntity(id = "b2", name = "B2", parentBoxId = "b1", zone = "Trastero")
        val b3 = BoxEntity(id = "b3", name = "B3", parentBoxId = "b2", zone = "Trastero")
        db.boxDao().insertBoxes(listOf(b1, b2, b3))
        db.itemDao().insertItem(ItemEntity(id = "i_b1", name = "Objeto", boxId = "b1", zone = "Trastero"))

        assertTrue(repo.moveBox("b1", "b1") is MoveBoxResult.Error)
        assertTrue(repo.moveBox("b1", "b2") is MoveBoxResult.Error)
        assertTrue(repo.moveBox("b1", "b3") is MoveBoxResult.Error)

        assertNull(db.boxDao().getBoxById("b1")?.parentBoxId)
        assertEquals("b1", db.boxDao().getBoxById("b2")?.parentBoxId)
        assertEquals("b2", db.boxDao().getBoxById("b3")?.parentBoxId)
        assertEquals("Trastero", db.itemDao().getItemById("i_b1")?.zone)
    }

    @Test
    fun moveBoxFailureMidOperationRollsBackEntireRoomTransaction(): Unit = runBlocking {
        db.zoneDao().insertZones(
            listOf(
                ZoneEntity(name = "Trastero", sortOrder = 0),
                ZoneEntity(name = "Estudio", sortOrder = 1)
            )
        )

        val destBox = BoxEntity(id = "dest_rb", name = "Destino Estudio", parentBoxId = null, zone = "Estudio")
        val srcBox = BoxEntity(id = "src_rb", name = "Origen", parentBoxId = null, zone = "Trastero")
        val childBox = BoxEntity(id = "child_rb", name = "Hija", parentBoxId = "src_rb", zone = "Trastero")
        val grandBox = BoxEntity(id = "grand_rb", name = "Nieta", parentBoxId = "child_rb", zone = "Trastero")
        db.boxDao().insertBoxes(listOf(destBox, srcBox, childBox, grandBox))

        db.itemDao().insertItems(
            listOf(
                ItemEntity(id = "item_src", name = "Item Origen", boxId = "src_rb", zone = "Trastero"),
                ItemEntity(id = "item_grand", name = "Item Nieta", boxId = "grand_rb", zone = "Trastero")
            )
        )

        // Wrap real ItemDao so syncItemsZoneForBoxes fails AFTER boxDao.updateBox & boxDao.updateBoxesZone ran inside db.withTransaction
        val failingItemDao = object : ItemDao by db.itemDao() {
            override suspend fun syncItemsZoneForBoxes(boxIds: List<String>, zone: String?) {
                throw IllegalStateException("Simulated SQLite/DAO failure during item zone sync")
            }
        }

        val failingUseCase = MoveBoxUseCase(
            boxDao = db.boxDao(),
            itemDao = failingItemDao,
            transactionRunner = { block -> db.withTransaction { block() } },
            zoneResolver = { raw -> raw }
        )

        var caughtException: Throwable? = null
        try {
            failingUseCase.execute("src_rb", "dest_rb")
        } catch (t: Throwable) {
            caughtException = t
        }
        assertTrue(caughtException is IllegalStateException)

        // Room must roll back ALL writes performed before syncItemsZoneForBoxes threw
        val afterSrc = db.boxDao().getBoxById("src_rb")!!
        val afterChild = db.boxDao().getBoxById("child_rb")!!
        val afterGrand = db.boxDao().getBoxById("grand_rb")!!

        assertNull(afterSrc.parentBoxId)
        assertEquals("Trastero", afterSrc.zone)
        assertEquals("src_rb", afterChild.parentBoxId)
        assertEquals("Trastero", afterChild.zone)
        assertEquals("child_rb", afterGrand.parentBoxId)
        assertEquals("Trastero", afterGrand.zone)

        assertEquals("Trastero", db.itemDao().getItemById("item_src")?.zone)
        assertEquals("Trastero", db.itemDao().getItemById("item_grand")?.zone)
    }
}
