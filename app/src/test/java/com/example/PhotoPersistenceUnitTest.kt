package com.example

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.entity.BoxEntity
import com.example.data.local.entity.ItemEntity
import com.example.data.storage.PhotoStorageHelper
import com.example.presentation.InventoryViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PhotoPersistenceUnitTest {

    private lateinit var app: Application
    private lateinit var db: AppDatabase

    @Before
    fun setUp(): Unit = runBlocking {
        app = ApplicationProvider.getApplicationContext()
        db = AppDatabase.getDatabase(app)
        db.itemDao().deleteAllItems()
        db.boxDao().deleteAllBoxes()
        db.zoneDao().deleteAllZones()
        PhotoStorageHelper.getInventoryPhotosDir(app).listFiles()?.forEach { it.delete() }
        PhotoStorageHelper.getCameraTempDir(app).listFiles()?.forEach { it.delete() }
    }

    @After
    fun tearDown(): Unit = runBlocking {
        db.itemDao().deleteAllItems()
        db.boxDao().deleteAllBoxes()
        db.zoneDao().deleteAllZones()
        PhotoStorageHelper.getInventoryPhotosDir(app).listFiles()?.forEach { it.delete() }
        PhotoStorageHelper.getCameraTempDir(app).listFiles()?.forEach { it.delete() }
    }

    private fun createInternalPhotoFile(fileName: String): Pair<File, String> {
        val dir = PhotoStorageHelper.getInventoryPhotosDir(app)
        val file = File(dir, fileName)
        file.outputStream().use { out ->
            Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888)
                .compress(Bitmap.CompressFormat.JPEG, 90, out)
        }
        return file to Uri.fromFile(file).toString()
    }

    private suspend fun waitUntil(timeoutMs: Long = 3_000L, condition: suspend () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (!condition() && System.currentTimeMillis() < deadline) {
            ShadowLooper.idleMainLooper()
            delay(20)
        }
        ShadowLooper.idleMainLooper()
    }

    @Test
    fun persistCameraAndPickedPhotoCopyToFilesDirAndSurviveCacheClear(): Unit = runBlocking {
        // 1. Cámara: archivo temporal en cacheDir/camera_photos -> copia a filesDir/inventory_photos y borra temporal
        val tempCamFile = PhotoStorageHelper.createCameraTempFile(app)
        tempCamFile.outputStream().use { out ->
            Bitmap.createBitmap(16, 12, Bitmap.Config.ARGB_8888)
                .compress(Bitmap.CompressFormat.JPEG, 90, out)
        }
        val persistedCamUri = PhotoStorageHelper.persistCameraPhoto(
            context = app,
            tempFile = tempCamFile,
            tempUri = Uri.fromFile(tempCamFile)
        )
        assertNotNull(persistedCamUri)
        assertFalse("El archivo temporal de cámara debe eliminarse", tempCamFile.exists())

        val persistedCamFile = File(Uri.parse(persistedCamUri).path!!)
        assertTrue(persistedCamFile.exists())
        assertTrue(
            persistedCamFile.canonicalPath.startsWith(
                PhotoStorageHelper.getInventoryPhotosDir(app).canonicalPath
            )
        )

        // 2. Galería / PickVisualMedia: copia stream desde URI externa hacia filesDir/inventory_photos
        val externalGalleryFile = File(app.cacheDir, "mock_gallery_photo.jpg")
        externalGalleryFile.outputStream().use { out ->
            Bitmap.createBitmap(20, 10, Bitmap.Config.ARGB_8888)
                .compress(Bitmap.CompressFormat.JPEG, 90, out)
        }
        val persistedGalleryUri = PhotoStorageHelper.persistPickedPhoto(
            context = app,
            sourceUri = Uri.fromFile(externalGalleryFile)
        )
        assertNotNull(persistedGalleryUri)
        val persistedGalleryFile = File(Uri.parse(persistedGalleryUri).path!!)
        assertTrue(persistedGalleryFile.exists())

        // Vaciar cacheDir y borrar origen externo no debe afectar a las fotos persistidas
        app.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
        assertTrue(persistedCamFile.exists())
        assertTrue(persistedGalleryFile.exists())
    }

    @Test
    fun saveBoxPreservesClearsAndReplacesPrimaryPhotoUriAndCleansUpOrphanedFiles(): Unit = runBlocking {
        val (photoFile1, photoUri1) = createInternalPhotoFile("box_photo_1.jpg")
        val (photoFile2, photoUri2) = createInternalPhotoFile("box_photo_2.jpg")
        val box = BoxEntity(
            id = "box_edit_photo",
            name = "Caja Original",
            primaryPhotoUri = photoUri1,
            zone = "Taller"
        )
        db.boxDao().insertBox(box)

        val vm = InventoryViewModel(app)

        // 1. Editar nombre conservando la misma foto -> mantiene primaryPhotoUri y el archivo en disco
        vm.openEditBoxDialog(box)
        vm.saveBox(
            name = "Caja Renombrada",
            description = "Desc",
            colorHex = "#F59E0B",
            photoUri = photoUri1,
            zone = "Taller",
            iconName = "inventory_2",
            isFragile = false
        )
        waitUntil { db.boxDao().getBoxById(box.id)?.name == "Caja Renombrada" }
        val afterKeep = db.boxDao().getBoxById(box.id)!!
        assertEquals(photoUri1, afterKeep.primaryPhotoUri)
        assertTrue(photoFile1.exists())

        // 2. Reemplazar foto por photoUri2 -> actualiza URI y borra photoFile1 huérfano
        vm.openEditBoxDialog(afterKeep)
        vm.saveBox(
            name = "Caja Con Nueva Foto",
            description = "Desc",
            colorHex = "#F59E0B",
            photoUri = photoUri2,
            zone = "Taller",
            iconName = "inventory_2",
            isFragile = false
        )
        waitUntil { db.boxDao().getBoxById(box.id)?.primaryPhotoUri == photoUri2 && !photoFile1.exists() }
        val afterReplace = db.boxDao().getBoxById(box.id)!!
        assertEquals(photoUri2, afterReplace.primaryPhotoUri)
        assertFalse("La foto anterior sin referencias debe eliminarse", photoFile1.exists())
        assertTrue(photoFile2.exists())

        // 3. Quitar foto (photoUri = null) -> debe persistir null en Room y borrar photoFile2
        vm.openEditBoxDialog(afterReplace)
        vm.saveBox(
            name = "Caja Sin Foto",
            description = "Desc",
            colorHex = "#F59E0B",
            photoUri = null,
            zone = "Taller",
            iconName = "inventory_2",
            isFragile = false
        )
        waitUntil { db.boxDao().getBoxById(box.id)?.primaryPhotoUri == null && !photoFile2.exists() }
        val afterClear = db.boxDao().getBoxById(box.id)!!
        assertNull("Quitar la foto al editar debe persistir null en Room", afterClear.primaryPhotoUri)
        assertFalse("El archivo local eliminado debe borrarse de filesDir/inventory_photos", photoFile2.exists())
    }

    @Test
    fun saveItemClearsPrimaryPhotoUriOnlyDeletesUnreferencedFileAndPreservesSharedFile(): Unit = runBlocking {
        val (sharedFile, sharedUri) = createInternalPhotoFile("shared_item_photo.jpg")
        val (uniqueFile, uniqueUri) = createInternalPhotoFile("unique_item_photo.jpg")

        db.boxDao().insertBox(BoxEntity(id = "parent_box", name = "Caja Test"))
        val itemShared = ItemEntity(
            id = "item_shared",
            name = "Cable A",
            boxId = "parent_box",
            primaryPhotoUri = sharedUri
        )
        val itemOther = ItemEntity(
            id = "item_other",
            name = "Cable B",
            boxId = "parent_box",
            primaryPhotoUri = sharedUri
        )
        val itemUnique = ItemEntity(
            id = "item_unique",
            name = "Taladro",
            boxId = "parent_box",
            primaryPhotoUri = uniqueUri
        )
        db.itemDao().insertItems(listOf(itemShared, itemOther, itemUnique))

        val vm = InventoryViewModel(app)

        // 1. Quitar foto en itemShared mientras itemOther aún la usa -> itemShared queda en null pero sharedFile NO se borra
        vm.openEditItemDialog(itemShared)
        vm.saveItem(
            name = "Cable A",
            description = null,
            quantity = 1,
            categoryId = null,
            tags = "",
            photoUri = null,
            targetBoxId = "parent_box"
        )
        waitUntil { db.itemDao().getItemById("item_shared")?.primaryPhotoUri == null }
        assertNull(db.itemDao().getItemById("item_shared")?.primaryPhotoUri)
        assertTrue(
            "No debe borrarse el archivo si otro objeto aún lo referencia",
            sharedFile.exists()
        )

        // 2. Quitar foto en itemUnique (único dueño) -> itemUnique queda en null y uniqueFile SÍ se borra
        vm.openEditItemDialog(itemUnique)
        vm.saveItem(
            name = "Taladro",
            description = null,
            quantity = 1,
            categoryId = null,
            tags = "",
            photoUri = null,
            targetBoxId = "parent_box"
        )
        waitUntil { db.itemDao().getItemById("item_unique")?.primaryPhotoUri == null && !uniqueFile.exists() }
        assertNull(db.itemDao().getItemById("item_unique")?.primaryPhotoUri)
        assertFalse(
            "El archivo huérfano único debe eliminarse de filesDir/inventory_photos",
            uniqueFile.exists()
        )
    }
}
