package com.example

import com.example.data.local.dao.BoxWithDetails
import com.example.data.local.entity.BoxEntity
import com.example.data.local.entity.ZoneEntity
import com.example.presentation.buildZoneGroups
import com.example.presentation.components.formatBoxCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class InventoryCoreUnitTest {

    // =========================================================================
    // 1. formatBoxCode(boxId)
    // =========================================================================

    @Test
    fun formatBoxCodeIsDeterministicAndMatchesExpectedFormat() {
        val sampleId = "550e8400-e29b-41d4-a716-446655440000"
        val first = formatBoxCode(sampleId)
        val second = formatBoxCode(sampleId)

        assertEquals(first, second)
        assertTrue(
            "El código generado ($first) debe cumplir #BX-[0-9A-Z]{4,6}",
            first.matches(Regex("^#BX-[0-9A-Z]{4,6}$"))
        )
    }

    @Test
    fun formatBoxCodeHandlesEmptyBlankAndWhitespaceTrimmingConsistently() {
        assertEquals("#BX-0000", formatBoxCode(""))
        assertEquals("#BX-0000", formatBoxCode("   "))
        assertEquals("#BX-0000", formatBoxCode("\t\n "))

        val canonical = formatBoxCode("box-estudio-01")
        assertEquals(canonical, formatBoxCode("  box-estudio-01  "))
        assertEquals(canonical, formatBoxCode("\tbox-estudio-01\n"))
    }

    @Test
    fun formatBoxCodeGeneratesDistinctCodesAcrossDistinctIds() {
        val generatedIds = List(200) { idx ->
            UUID(0x1000L + idx, 0x2000L + idx * 31L).toString()
        }
        val codes = generatedIds.map { formatBoxCode(it) }

        assertTrue(codes.all { it.matches(Regex("^#BX-[0-9A-Z]{4,6}$")) })
        // En 200 UUIDs distintos sobre CRC32 (2^32 espacios), las colisiones deben ser nulas
        assertEquals(200, codes.distinct().size)
    }

    @Test
    fun formatBoxCodeRemainsStableWhenBoxIsReorderedEditedOrMoved() {
        val original = BoxEntity(
            id = "box-stable-123",
            name = "Cables Estudio",
            description = "Original",
            parentBoxId = null,
            colorHex = "#3B82F6",
            zone = "Estudio",
            sortOrder = 0
        )
        val reordered = original.copy(sortOrder = 5)
        val edited = original.copy(
            name = "Cables & Adaptadores",
            description = "Editado",
            colorHex = "#F59E0B",
            zone = "Taller"
        )
        val moved = original.copy(parentBoxId = "parent-armario")

        val expectedCode = formatBoxCode(original.id)
        assertEquals(expectedCode, formatBoxCode(reordered.id))
        assertEquals(expectedCode, formatBoxCode(edited.id))
        assertEquals(expectedCode, formatBoxCode(moved.id))
    }

    @Test
    fun formatBoxCodeChangesWhenRecreatedWithNewIdAndPreservesWhenIdKept() {
        val originalId = UUID.nameUUIDFromBytes("caja-original".toByteArray()).toString()
        val recreatedWithNewId = UUID.nameUUIDFromBytes("caja-recreada".toByteArray()).toString()

        val originalCode = formatBoxCode(originalId)
        val keptIdCode = formatBoxCode(originalId)
        val newIdCode = formatBoxCode(recreatedWithNewId)

        assertEquals(originalCode, keptIdCode)
        assertNotEquals(
            "Si una importación o recreación genera un nuevo UUID, el código #BX-... debe reflejar el nuevo ID",
            originalCode,
            newIdCode
        )
    }

    // =========================================================================
    // 2. Consistencia de conteo de zonas visibles y caso borde 0 cajas + N zonas
    // =========================================================================

    @Test
    fun buildZoneGroupsIncludesAllConfiguredZonesEvenWithZeroVisibleBoxes() {
        val configuredZones = listOf(
            ZoneEntity(name = "Estudio", sortOrder = 0),
            ZoneEntity(name = "Taller", sortOrder = 1),
            ZoneEntity(name = "Trastero", sortOrder = 2)
        )

        val groups = buildZoneGroups(
            currentBoxId = null,
            visibleRootBoxes = emptyList(),
            allZoneEntities = configuredZones,
            activeZoneFilter = null
        )

        // Por Zonas (3) debe coincidir exactamente con las 3 cabeceras renderizadas
        assertEquals(3, groups.size)
        assertEquals(listOf("Estudio", "Taller", "Trastero"), groups.map { it.first })
        assertTrue(groups.all { it.second.isEmpty() })
    }

    @Test
    fun buildZoneGroupsPreservesManualOrderAppendsOrphansAndUnassignedAndRespectsFilter() {
        val configuredZones = listOf(
            ZoneEntity(name = "Trastero", sortOrder = 0),
            ZoneEntity(name = "Estudio", sortOrder = 1)
        )
        val boxes = listOf(
            BoxWithDetails(BoxEntity(id = "b1", name = "C1", zone = "estudio"), 0, 1),
            BoxWithDetails(BoxEntity(id = "b2", name = "C2", zone = "Garaje"), 0, 0),
            BoxWithDetails(BoxEntity(id = "b3", name = "C3", zone = null), 0, 0),
            BoxWithDetails(BoxEntity(id = "b4", name = "C4", zone = "null"), 0, 0)
        )

        val unfiltered = buildZoneGroups(
            currentBoxId = null,
            visibleRootBoxes = boxes,
            allZoneEntities = configuredZones,
            activeZoneFilter = null
        )

        assertEquals(
            listOf("Trastero", "Estudio", "Garaje", "Cajas sin zona asignada"),
            unfiltered.map { it.first }
        )
        assertEquals(0, unfiltered[0].second.size) // Trastero vacía
        assertEquals(listOf("b1"), unfiltered[1].second.map { it.box.id }) // Match case-insensitive
        assertEquals(listOf("b2"), unfiltered[2].second.map { it.box.id }) // Zona huérfana
        assertEquals(listOf("b3", "b4"), unfiltered[3].second.map { it.box.id }) // Sin zona / "null"

        // Con filtro activo de zona, solo debe mostrarse esa zona (conteo Por Zonas (1))
        val filtered = buildZoneGroups(
            currentBoxId = null,
            visibleRootBoxes = boxes,
            allZoneEntities = configuredZones,
            activeZoneFilter = "Estudio"
        )
        assertEquals(1, filtered.size)
        assertEquals("Estudio", filtered[0].first)
        assertEquals(listOf("b1"), filtered[0].second.map { it.box.id })

        // Dentro de una subcaja (currentBoxId != null), no hay agrupación por zonas raíz
        val insideBox = buildZoneGroups(
            currentBoxId = "parent_1",
            visibleRootBoxes = boxes,
            allZoneEntities = configuredZones,
            activeZoneFilter = null
        )
        assertTrue(insideBox.isEmpty())
    }
}
