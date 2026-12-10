package com.example.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddLocation
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.local.entity.BoxEntity
import com.example.data.local.entity.ItemEntity
import com.example.data.local.entity.ZoneEntity

/**
 * Pantalla Administrar Zonas con soporte de identidad espacial completa (icono, color, descripción),
 * reordenación manual persistente (drag & arrows), filtro de zonas vacías y soporte Light/Dark/AMOLED.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ZonesView(
    zones: List<ZoneEntity>,
    allBoxes: List<BoxEntity>,
    allItems: List<ItemEntity> = emptyList(),
    onZoneClick: (zoneName: String) -> Unit,
    onBoxClick: (boxId: String) -> Unit,
    onAssignBoxZone: (box: BoxEntity, targetZoneName: String) -> Unit = { _, _ -> },
    onCreateZone: (name: String, description: String, iconKey: String, colorHex: String) -> Unit,
    onUpdateZone: (originalName: String, newName: String, description: String, iconKey: String, colorHex: String) -> Unit,
    onDeleteZone: (name: String) -> Unit,
    onReorderZones: (orderedZoneNames: List<String>) -> Unit = {},
    onAddItem: ((zoneName: String) -> Unit)? = null,
    startInReorderMode: Boolean = false,
    onStartInReorderModeConsumed: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var isEditorOpen by remember { mutableStateOf(false) }
    var editingZone by remember { mutableStateOf<ZoneEntity?>(null) }
    var zoneToDelete by remember { mutableStateOf<ZoneEntity?>(null) }
    var isAssignUnassignedDialogOpen by remember { mutableStateOf(false) }

    var isReorderMode by remember { mutableStateOf(false) }
    var filterHideEmpty by remember { mutableStateOf(false) }

    val localOrderedZones = remember { mutableStateListOf<ZoneEntity>() }
    var draggingZoneName by remember { mutableStateOf<String?>(null) }
    var dragAccumulatedY by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(startInReorderMode, zones.size) {
        if (startInReorderMode) {
            if (zones.size > 1) {
                filterHideEmpty = false
                localOrderedZones.clear()
                localOrderedZones.addAll(zones)
                isReorderMode = true
            }
            onStartInReorderModeConsumed()
        }
    }

    LaunchedEffect(zones, isReorderMode) {
        if (!isReorderMode || localOrderedZones.size != zones.size) {
            localOrderedZones.clear()
            localOrderedZones.addAll(zones)
        } else {
            val byName = zones.associateBy { it.name.lowercase() }
            for (i in localOrderedZones.indices) {
                byName[localOrderedZones[i].name.lowercase()]?.let { updated ->
                    localOrderedZones[i] = updated
                }
            }
        }
    }

    val unassignedBoxes = remember(allBoxes) {
        allBoxes.filter { it.zone.isNullOrBlank() || it.zone.equals("null", ignoreCase = true) }
    }
    val locatedBoxesCount = remember(allBoxes, unassignedBoxes) {
        (allBoxes.size - unassignedBoxes.size).coerceAtLeast(0)
    }

    val displayedZones = remember(zones, localOrderedZones.toList(), isReorderMode, filterHideEmpty, allBoxes, allItems) {
        val baseList = if (isReorderMode) localOrderedZones.toList() else zones
        if (filterHideEmpty && !isReorderMode) {
            baseList.filter { z ->
                allBoxes.any { it.zone.equals(z.name, ignoreCase = true) } ||
                    allItems.any { it.boxId == null && it.zone.equals(z.name, ignoreCase = true) }
            }
        } else {
            baseList
        }
    }

    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val surfaceColor = MaterialTheme.colorScheme.surface
    val surfaceVariantColor = MaterialTheme.colorScheme.surfaceVariant
    val borderColor = MaterialTheme.colorScheme.outlineVariant
    val primaryColor = MaterialTheme.colorScheme.primary
    val errorColor = MaterialTheme.colorScheme.error
    val okGreenText = if (isDarkTheme) Color(0xFF86EFAC) else Color(0xFF047857)
    val okGreenBg = if (isDarkTheme) Color(0xFF1C2618) else Color(0xFF10B981).copy(alpha = 0.14f)
    val okGreenBorder = if (isDarkTheme) Color(0xFF2E4822) else Color(0xFF10B981).copy(alpha = 0.35f)
    val fragileTint = if (isDarkTheme) Color(0xFFFF8A65) else Color(0xFFC2410C)

    fun swapZones(fromIndex: Int, toIndex: Int) {
        if (fromIndex in localOrderedZones.indices && toIndex in localOrderedZones.indices && fromIndex != toIndex) {
            val moved = localOrderedZones.removeAt(fromIndex)
            localOrderedZones.add(toIndex, moved)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("zones_view"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Barra compacta de acciones: Reordenar / + Crear Zona / Filtrar vacías
            item(key = "zones_action_toolbar") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val reorderActiveBg by animateColorAsState(
                        targetValue = if (isReorderMode) primaryColor.copy(alpha = 0.16f) else surfaceColor,
                        label = "reorder_btn_bg"
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = reorderActiveBg,
                        border = BorderStroke(
                            1.dp,
                            if (isReorderMode) primaryColor else borderColor
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = zones.size > 1) {
                                if (isReorderMode) {
                                    onReorderZones(localOrderedZones.map { it.name })
                                    isReorderMode = false
                                    draggingZoneName = null
                                } else {
                                    filterHideEmpty = false
                                    localOrderedZones.clear()
                                    localOrderedZones.addAll(zones)
                                    isReorderMode = true
                                }
                            }
                            .testTag("toggle_reorder_zones_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.SwapVert,
                                contentDescription = null,
                                tint = if (isReorderMode) primaryColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (isReorderMode) "Reordenando" else "Reordenar",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isReorderMode) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (isReorderMode) primaryColor else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = primaryColor,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                editingZone = null
                                isEditorOpen = true
                            }
                            .testTag("create_zone_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddLocation,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Crear Zona",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary,
                                maxLines = 1
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (filterHideEmpty) primaryColor.copy(alpha = 0.14f) else surfaceColor,
                        border = BorderStroke(
                            1.dp,
                            if (filterHideEmpty) primaryColor else borderColor
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = !isReorderMode) {
                                filterHideEmpty = !filterHideEmpty
                            }
                            .testTag("filter_empty_zones_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.FilterList,
                                contentDescription = "Filtrar zonas vacías",
                                tint = if (filterHideEmpty) primaryColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (filterHideEmpty) "Con cajas" else "Filtrar",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (filterHideEmpty) primaryColor else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Tarjeta de Estado de Almacenamiento (solo datos reales)
            item(key = "storage_status_card") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = surfaceColor,
                    border = BorderStroke(1.dp, borderColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Layers,
                                    contentDescription = null,
                                    tint = primaryColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Estado de Almacenamiento",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            val allLocated = unassignedBoxes.isEmpty()
                            val statusBg = if (allLocated) okGreenBg else primaryColor.copy(alpha = 0.14f)
                            val statusBorder = if (allLocated) okGreenBorder else primaryColor.copy(alpha = 0.35f)
                            val statusTextColor = if (allLocated) okGreenText else primaryColor
                            Surface(
                                shape = RoundedCornerShape(9999.dp),
                                color = statusBg,
                                border = BorderStroke(1.dp, statusBorder)
                            ) {
                                Text(
                                    text = if (allBoxes.isEmpty()) {
                                        "Sin cajas aún"
                                    } else if (allLocated) {
                                        "Todas ubicadas"
                                    } else {
                                        "$locatedBoxesCount/${allBoxes.size} ubicadas"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = statusTextColor,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Métrica 1: Zonas activas
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = surfaceVariantColor.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, borderColor),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "${zones.size}",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Zonas activas",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 10.sp
                                    )
                                }
                            }

                            // Métrica 2: Cajas ubicadas
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = surfaceVariantColor.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, borderColor),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "$locatedBoxesCount",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = primaryColor
                                    )
                                    Text(
                                        text = "Cajas ubicadas",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 10.sp
                                    )
                                }
                            }

                            // Métrica 3: Cajas sin zona
                            val hasUnassigned = unassignedBoxes.isNotEmpty()
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (hasUnassigned) errorColor.copy(alpha = 0.1f) else surfaceVariantColor.copy(alpha = 0.55f),
                                border = BorderStroke(
                                    1.dp,
                                    if (hasUnassigned) errorColor.copy(alpha = 0.45f) else borderColor
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "${unassignedBoxes.size}",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (hasUnassigned) errorColor else okGreenText
                                    )
                                    Text(
                                        text = if (unassignedBoxes.size == 1) "Caja sin zona" else "Cajas sin zona",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (hasUnassigned) errorColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }

                        // Barra segmentada real por zona (proporción de cajas clasificadas)
                        if (allBoxes.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(9999.dp))
                                    .background(surfaceVariantColor),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                zones.forEach { z ->
                                    val count = allBoxes.count { it.zone.equals(z.name, ignoreCase = true) }
                                    if (count > 0) {
                                        Box(
                                            modifier = Modifier
                                                .weight(count.toFloat())
                                                .fillMaxHeight()
                                                .background(parseColorSafe(z.colorHex))
                                        )
                                    }
                                }
                                if (unassignedBoxes.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .weight(unassignedBoxes.size.toFloat())
                                            .fillMaxHeight()
                                            .background(MaterialTheme.colorScheme.outlineVariant)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Distribución real por zona",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 10.sp
                                )
                                Text(
                                    text = "$locatedBoxesCount/${allBoxes.size} clasificadas",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }
            }

            // Tarjeta de cajas sin zona asignada (con acción directa para asignar)
            if (unassignedBoxes.isNotEmpty()) {
                item(key = "unassigned_boxes_alert") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = surfaceColor,
                        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.WarningAmber,
                                        contentDescription = null,
                                        tint = primaryColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Cajas sin zona asignada (${unassignedBoxes.size})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                unassignedBoxes.forEach { box ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = surfaceVariantColor,
                                        border = BorderStroke(1.dp, borderColor),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { onBoxClick(box.id) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = IconMapper.getBoxIcon(box.iconName),
                                                contentDescription = null,
                                                tint = parseColorSafe(box.colorHex),
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = box.name,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            if (box.isFragile) {
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Icon(
                                                    imageVector = Icons.Default.WarningAmber,
                                                    contentDescription = "Contenido frágil",
                                                    tint = fragileTint,
                                                    modifier = Modifier
                                                        .size(12.dp)
                                                        .testTag("fragile_zone_chip_${box.id}")
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (zones.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = primaryColor.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.45f)),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { isAssignUnassignedDialogOpen = true }
                                            .testTag("assign_unassigned_boxes_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Place,
                                                contentDescription = null,
                                                tint = primaryColor,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Asignar a una zona",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = primaryColor
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Banner de Modo Reordenación Activo
            if (isReorderMode) {
                item(key = "reorder_active_banner") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = primaryColor.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("zone_reorder_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "MODO REORDENACIÓN ACTIVO",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = primaryColor
                                )
                                Text(
                                    text = "Arrastra o usa las flechas para fijar el orden en «Por Zonas».",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Button(
                                onClick = {
                                    onReorderZones(localOrderedZones.map { it.name })
                                    isReorderMode = false
                                    draggingZoneName = null
                                },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 48.dp)
                                    .testTag("save_zone_order_button")
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Guardar", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Listado de Zonas
            if (displayedZones.isEmpty()) {
                item(key = "empty_zones_state") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = surfaceColor,
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.Place,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(46.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = if (filterHideEmpty && zones.isNotEmpty()) {
                                    "Ninguna zona tiene cajas asignadas"
                                } else {
                                    "No hay zonas creadas todavía"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (filterHideEmpty && zones.isNotEmpty()) {
                                    "Desactiva el filtro o asigna cajas a una de tus zonas existentes."
                                } else {
                                    "Crea zonas como «Trastero», «Taller» o «Garaje» para organizar todas tus cajas."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = {
                                    if (filterHideEmpty && zones.isNotEmpty()) {
                                        filterHideEmpty = false
                                    } else {
                                        editingZone = null
                                        isEditorOpen = true
                                    }
                                },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (filterHideEmpty && zones.isNotEmpty()) "Mostrar todas" else "Crear Primera Zona",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            } else {
                itemsIndexed(displayedZones, key = { _, z -> z.name }) { index, zone ->
                    val boxesInZone = remember(allBoxes, zone.name) {
                        allBoxes.filter { it.zone.equals(zone.name, ignoreCase = true) }
                    }
                    val boxIdsInZone = remember(boxesInZone) { boxesInZone.map { it.id }.toSet() }
                    val looseItemsInZoneCount = remember(allItems, zone.name) {
                        allItems.count { it.boxId == null && it.zone?.equals(zone.name, ignoreCase = true) == true }
                    }
                    val itemsInZoneCount = remember(allItems, boxIdsInZone, looseItemsInZoneCount) {
                        allItems.count { item ->
                            val bId = item.boxId
                            bId != null && bId in boxIdsInZone
                        } + looseItemsInZoneCount
                    }
                    val zoneColor = remember(zone.colorHex) { parseColorSafe(zone.colorHex) }
                    val zoneIcon = remember(zone.iconKey) { IconMapper.getZoneIcon(zone.iconKey) }
                    val isDragging = draggingZoneName == zone.name

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = surfaceColor,
                        border = BorderStroke(
                            width = if (isDragging) 2.dp else 1.dp,
                            color = if (isDragging) primaryColor else borderColor
                        ),
                        shadowElevation = if (isDragging) 6.dp else 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .zIndex(if (isDragging) 1f else 0f)
                            .graphicsLayer {
                                if (isDragging) {
                                    scaleX = 1.015f
                                    scaleY = 1.015f
                                }
                            }
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(enabled = !isReorderMode) { onZoneClick(zone.name) }
                            .testTag("zone_card_${zone.name}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp)
                        ) {
                            if (isDragging) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "EN MOVIMIENTO · ARRASTRANDO",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = primaryColor,
                                        fontSize = 10.sp
                                    )
                                    Text(
                                        text = "Posición ${index + 1} de ${displayedZones.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = primaryColor,
                                        fontSize = 10.sp
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    if (isReorderMode) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .pointerInput(zone.name) {
                                                    val swapThresholdPx = 110f
                                                    detectDragGestures(
                                                        onDragStart = {
                                                            draggingZoneName = zone.name
                                                            dragAccumulatedY = 0f
                                                        },
                                                        onDragEnd = {
                                                            draggingZoneName = null
                                                            dragAccumulatedY = 0f
                                                            onReorderZones(localOrderedZones.map { it.name })
                                                        },
                                                        onDragCancel = {
                                                            draggingZoneName = null
                                                            dragAccumulatedY = 0f
                                                        },
                                                        onDrag = { change, dragAmount ->
                                                            change.consume()
                                                            dragAccumulatedY += dragAmount.y
                                                            val curIdx = localOrderedZones.indexOfFirst { it.name == zone.name }
                                                            if (curIdx >= 0) {
                                                                if (dragAccumulatedY > swapThresholdPx && curIdx < localOrderedZones.lastIndex) {
                                                                    swapZones(curIdx, curIdx + 1)
                                                                    dragAccumulatedY -= swapThresholdPx
                                                                } else if (dragAccumulatedY < -swapThresholdPx && curIdx > 0) {
                                                                    swapZones(curIdx, curIdx - 1)
                                                                    dragAccumulatedY += swapThresholdPx
                                                                }
                                                            }
                                                        }
                                                    )
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.DragIndicator,
                                                contentDescription = "Arrastrar para reordenar ${zone.name}",
                                                tint = primaryColor,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }

                                    // Badge de Identidad Espacial (Icono + Color propio de ZoneEntity)
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(zoneColor.copy(alpha = 0.16f))
                                            .border(1.dp, zoneColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                            .testTag("zone_icon_badge_${zone.name}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = zoneIcon,
                                            contentDescription = null,
                                            tint = zoneColor,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = zone.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(zoneColor)
                                            )
                                        }

                                        if (zone.description.isNotBlank()) {
                                            Text(
                                                text = zone.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = surfaceVariantColor,
                                                border = BorderStroke(1.dp, borderColor)
                                            ) {
                                                Text(
                                                    text = "${boxesInZone.size} ${if (boxesInZone.size == 1) "caja" else "cajas"}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    fontSize = 10.sp,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = surfaceVariantColor,
                                                border = BorderStroke(1.dp, borderColor)
                                            ) {
                                                Text(
                                                    text = "$itemsInZoneCount ${if (itemsInZoneCount == 1) "objeto" else "objetos"}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    fontSize = 10.sp,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                            if (looseItemsInZoneCount > 0) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = primaryColor.copy(alpha = 0.14f),
                                                    border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.38f))
                                                ) {
                                                    Text(
                                                        text = "$looseItemsInZoneCount sin caja",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = primaryColor,
                                                        fontSize = 10.sp,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Botones de acción (Reordenar arriba/abajo o Editar/Eliminar)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (isReorderMode) {
                                        IconButton(
                                            onClick = { swapZones(index, index - 1) },
                                            enabled = index > 0,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("move_zone_up_${zone.name}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.KeyboardArrowUp,
                                                contentDescription = "Subir ${zone.name}",
                                                tint = if (index > 0) primaryColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                            )
                                        }
                                        IconButton(
                                            onClick = { swapZones(index, index + 1) },
                                            enabled = index < displayedZones.lastIndex,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("move_zone_down_${zone.name}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.KeyboardArrowDown,
                                                contentDescription = "Bajar ${zone.name}",
                                                tint = if (index < displayedZones.lastIndex) primaryColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                            )
                                        }
                                    } else {
                                        IconButton(
                                            onClick = {
                                                editingZone = zone
                                                isEditorOpen = true
                                            },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("edit_zone_${zone.name}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Edit,
                                                contentDescription = "Editar zona ${zone.name}",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }

                                        IconButton(
                                            onClick = { zoneToDelete = zone },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("delete_zone_${zone.name}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.DeleteOutline,
                                                contentDescription = "Eliminar zona ${zone.name}",
                                                tint = errorColor.copy(alpha = 0.85f),
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Cajas dentro de la zona (chips interactivos que abren la caja)
                            if (boxesInZone.isNotEmpty() && !isReorderMode) {
                                Spacer(modifier = Modifier.height(10.dp))
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    boxesInZone.forEach { box ->
                                        val bColor = remember(box.colorHex) { parseColorSafe(box.colorHex) }
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = surfaceVariantColor.copy(alpha = 0.7f),
                                            border = BorderStroke(1.dp, borderColor),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { onBoxClick(box.id) }
                                                .testTag("box_chip_${box.id}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = IconMapper.getBoxIcon(box.iconName),
                                                    contentDescription = null,
                                                    tint = bColor,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = box.name,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (box.isFragile) {
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Icon(
                                                        imageVector = Icons.Default.WarningAmber,
                                                        contentDescription = "Contenido frágil",
                                                        tint = fragileTint,
                                                        modifier = Modifier
                                                            .size(12.dp)
                                                            .testTag("fragile_zone_chip_${box.id}")
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (!isReorderMode && onAddItem != null) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = primaryColor.copy(alpha = 0.12f),
                                        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.4f)),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { onAddItem(zone.name) }
                                            .testTag("zone_add_item_${zone.name}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Add,
                                                contentDescription = null,
                                                tint = primaryColor,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "+ Objeto",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = primaryColor
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Consejo de organización (theme-aware)
            item(key = "zones_organization_tip") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(primaryColor.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = primaryColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Identidad y Orden Sincronizados",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "El icono, color y orden manual que definas aquí se reflejan en «Por Zonas», filtros y tarjetas.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (isReorderMode) {
                item(key = "reorder_bottom_spacer") {
                    Spacer(modifier = Modifier.height(64.dp))
                }
            }
        }

        // Botón flotante "Listo" en modo reordenación
        if (isReorderMode) {
            Button(
                onClick = {
                    onReorderZones(localOrderedZones.map { it.name })
                    isReorderMode = false
                    draggingZoneName = null
                },
                shape = RoundedCornerShape(16.dp),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .height(48.dp)
                    .testTag("done_reorder_zones_fab")
            ) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Listo", fontWeight = FontWeight.Bold)
            }
        }
    }

    // Bottom sheet unificado Crear / Editar Zona
    if (isEditorOpen) {
        val currentEdit = editingZone
        val countInEdit = currentEdit?.let { z ->
            allBoxes.count { it.zone.equals(z.name, ignoreCase = true) }
        } ?: 0

        ZoneEditorSheet(
            zoneToEdit = currentEdit,
            existingZones = zones,
            boxesCountInZone = countInEdit,
            onSave = { name, description, iconKey, colorHex ->
                if (currentEdit == null) {
                    onCreateZone(name, description, iconKey, colorHex)
                } else {
                    onUpdateZone(currentEdit.name, name, description, iconKey, colorHex)
                }
                isEditorOpen = false
                editingZone = null
            },
            onDismiss = {
                isEditorOpen = false
                editingZone = null
            }
        )
    }

    // Diálogo rápido para asignar cajas huérfanas a una zona existente
    if (isAssignUnassignedDialogOpen && unassignedBoxes.isNotEmpty() && zones.isNotEmpty()) {
        var selectedBox by remember { mutableStateOf(unassignedBoxes.first()) }
        var selectedTargetZone by remember { mutableStateOf(zones.first().name) }

        AlertDialog(
            onDismissRequest = { isAssignUnassignedDialogOpen = false },
            title = {
                Text(
                    text = "Asignar caja a una zona",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Selecciona una caja sin ubicación y la zona donde guardarla:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Caja",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        unassignedBoxes.forEach { box ->
                            val selected = selectedBox.id == box.id
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) primaryColor.copy(alpha = 0.16f) else surfaceVariantColor,
                                border = BorderStroke(1.dp, if (selected) primaryColor else borderColor),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { selectedBox = box }
                            ) {
                                Text(
                                    text = box.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) primaryColor else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = "Zona destino",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        zones.forEach { zone ->
                            val selected = selectedTargetZone.equals(zone.name, ignoreCase = true)
                            val zColor = parseColorSafe(zone.colorHex)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) zColor.copy(alpha = 0.18f) else surfaceVariantColor,
                                border = BorderStroke(1.dp, if (selected) zColor else borderColor),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { selectedTargetZone = zone.name }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = IconMapper.getZoneIcon(zone.iconKey),
                                        contentDescription = null,
                                        tint = zColor,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = zone.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAssignBoxZone(selectedBox, selectedTargetZone)
                        isAssignUnassignedDialogOpen = false
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("confirm_assign_box_zone_button")
                ) {
                    Text("Asignar")
                }
            },
            dismissButton = {
                TextButton(onClick = { isAssignUnassignedDialogOpen = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    // Modal: Eliminar Zona
    zoneToDelete?.let { zone ->
        AlertDialog(
            onDismissRequest = { zoneToDelete = null },
            title = {
                Text(
                    text = "¿Eliminar zona «${zone.name}»?",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Esta acción quitará la zona «${zone.name}» de la lista. Las cajas asociadas no se eliminarán, pero quedarán sin zona asignada.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteZone(zone.name)
                        zoneToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("confirm_delete_zone_button")
                ) {
                    Text("Eliminar Zona")
                }
            },
            dismissButton = {
                TextButton(onClick = { zoneToDelete = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}
