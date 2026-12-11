package com.example.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.BoxEntity
import com.example.data.local.entity.ItemEntity
import com.example.data.local.entity.ZoneEntity

data class HierarchicalBoxNode(
    val box: BoxEntity,
    val children: List<HierarchicalBoxNode>,
    val depth: Int
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MoveItemSheet(
    itemToMove: ItemEntity,
    allBoxes: List<BoxEntity>,
    allZones: List<ZoneEntity> = emptyList(),
    onConfirm: (targetBoxId: String?, targetZone: String?) -> Unit,
    onDismiss: () -> Unit,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
) {
    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val sheetBgColor = if (isDarkTheme) Color(0xFF120E0A) else MaterialTheme.colorScheme.surface
    val cardBgColor = if (isDarkTheme) Color(0xFF1C1713) else MaterialTheme.colorScheme.surfaceVariant

    var searchQuery by remember { mutableStateOf("") }
    var selectedZoneFilter by remember { mutableStateOf<String?>(null) }
    var selectedBoxId by remember { mutableStateOf(itemToMove.boxId) }
    var moveLooseToZone by remember { mutableStateOf(itemToMove.boxId == null) }
    var selectedZoneForLoose by remember {
        mutableStateOf(itemToMove.zone?.takeIf { it.isNotBlank() } ?: allZones.firstOrNull()?.name)
    }

    val expandedBoxIds = remember { mutableStateMapOf<String, Boolean>() }

    val zoneNames = remember(allZones, allBoxes, itemToMove.zone) {
        val list = mutableListOf<String>()
        val seen = mutableSetOf<String>()
        allZones.forEach { z ->
            val clean = z.name.trim()
            if (clean.isNotBlank() && seen.add(clean.lowercase())) list.add(clean)
        }
        (allBoxes.mapNotNull { it.zone } + listOfNotNull(itemToMove.zone)).forEach { z ->
            val clean = z.trim()
            if (clean.isNotBlank() && seen.add(clean.lowercase())) list.add(clean)
        }
        list
    }

    val boxMap = remember(allBoxes) { allBoxes.associateBy { it.id } }

    val currentLocationText = remember(itemToMove.boxId, itemToMove.zone, boxMap) {
        val bId = itemToMove.boxId
        if (bId != null) {
            val box = boxMap[bId]
            val boxName = box?.name ?: "Caja"
            val boxCode = formatBoxCode(bId)
            val z = box?.zone?.takeIf { it.isNotBlank() } ?: itemToMove.zone
            if (z != null) "Zona: $z › $boxCode · $boxName" else "Caja: $boxCode · $boxName"
        } else {
            val z = itemToMove.zone?.takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
            if (z != null) "Zona: $z (Sin caja)" else "Sin caja (Suelto)"
        }
    }

    val selectedDestinationText = remember(moveLooseToZone, selectedBoxId, selectedZoneForLoose, boxMap) {
        if (moveLooseToZone) {
            val z = selectedZoneForLoose ?: "Sin zona"
            "Destino: Zona «$z» (Sin caja)"
        } else {
            val bId = selectedBoxId
            if (bId != null) {
                val box = boxMap[bId]
                val name = box?.name ?: "Caja"
                val code = formatBoxCode(bId)
                "Destino: $code · $name"
            } else {
                "Ningún destino seleccionado"
            }
        }
    }

    val hasChanged = remember(moveLooseToZone, selectedBoxId, selectedZoneForLoose, itemToMove) {
        if (moveLooseToZone) {
            itemToMove.boxId != null || selectedZoneForLoose != itemToMove.zone
        } else {
            selectedBoxId != null && selectedBoxId != itemToMove.boxId
        }
    }

    val filteredBoxNodes by remember(allBoxes, searchQuery, selectedZoneFilter, boxMap) {
        derivedStateOf {
            val query = searchQuery.trim().lowercase()
            val zoneFilter = selectedZoneFilter?.trim()?.lowercase()

            val matchingBoxes = allBoxes.filter { box ->
                val matchesZone = zoneFilter == null || (box.zone?.trim()?.lowercase() == zoneFilter)
                val matchesQuery = query.isEmpty() ||
                    box.name.lowercase().contains(query) ||
                    formatBoxCode(box.id).lowercase().contains(query) ||
                    (box.description?.lowercase()?.contains(query) == true)
                matchesZone && matchesQuery
            }.toMutableSet()

            if (query.isNotEmpty()) {
                val ancestorsToAdd = mutableSetOf<String>()
                matchingBoxes.forEach { box ->
                    var currParentId = box.parentBoxId
                    val visitedAncestors = HashSet<String>()
                    while (currParentId != null && visitedAncestors.add(currParentId)) {
                        val parentBox = boxMap[currParentId]
                        if (parentBox != null) {
                            val matchesZone = zoneFilter == null || (parentBox.zone?.trim()?.lowercase() == zoneFilter)
                            if (matchesZone) {
                                ancestorsToAdd.add(currParentId)
                            }
                            currParentId = parentBox.parentBoxId
                        } else {
                            break
                        }
                    }
                }
                ancestorsToAdd.forEach { parentId ->
                    boxMap[parentId]?.let { matchingBoxes.add(it) }
                }
            }

            val baseBoxes = if (query.isEmpty() && zoneFilter == null) allBoxes else matchingBoxes.toList()

            fun buildSubTree(parentId: String?, depth: Int): List<HierarchicalBoxNode> {
                return baseBoxes
                    .filter { it.parentBoxId == parentId }
                    .sortedBy { it.sortOrder }
                    .map { box ->
                        HierarchicalBoxNode(
                            box = box,
                            children = buildSubTree(box.id, depth + 1),
                            depth = depth
                        )
                    }
            }

            buildSubTree(null, 0)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBgColor,
        scrimColor = Color.Black.copy(alpha = 0.82f),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 8.dp)
                    .size(width = 48.dp, height = 5.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF3E3125))
            )
        },
        modifier = Modifier.testTag("move_item_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Cambiar de Caja",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Localiza por zona, icono de caja o subcaja para «${itemToMove.name}»",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_move_sheet_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Cerrar",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = cardBgColor,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("move_item_location_summary_card")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Place,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Ubicación actual: $currentLocationText",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = Color(0xFF10B981),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = selectedDestinationText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Buscar por nombre, código o subcaja...", fontSize = 13.sp) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Limpiar búsqueda", modifier = Modifier.size(16.dp))
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = cardBgColor,
                    unfocusedContainerColor = cardBgColor,
                    disabledContainerColor = cardBgColor,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("move_item_search_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = moveLooseToZone,
                    onClick = {
                        moveLooseToZone = true
                        selectedBoxId = null
                    },
                    label = { Text("Sin caja (Zona)", fontSize = 12.sp) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Home,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                    },
                    modifier = Modifier.testTag("move_item_chip_no_box")
                )

                if (zoneNames.isNotEmpty()) {
                    Box(modifier = Modifier.weight(1f)) {
                        androidx.compose.foundation.lazy.LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            item {
                                FilterChip(
                                    selected = selectedZoneFilter == null && !moveLooseToZone,
                                    onClick = { selectedZoneFilter = null },
                                    label = { Text("Todas", fontSize = 12.sp) },
                                    modifier = Modifier.testTag("move_item_chip_zone_all")
                                )
                            }
                            items(zoneNames) { zoneName ->
                                FilterChip(
                                    selected = selectedZoneFilter?.equals(zoneName, ignoreCase = true) == true,
                                    onClick = {
                                        selectedZoneFilter = if (selectedZoneFilter?.equals(zoneName, ignoreCase = true) == true) null else zoneName
                                    },
                                    label = { Text(zoneName, fontSize = 12.sp) },
                                    modifier = Modifier.testTag("move_item_chip_zone_$zoneName")
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (moveLooseToZone) {
                Text(
                    text = "Selecciona la zona de destino:",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(zoneNames) { zoneName ->
                        val isSelected = selectedZoneForLoose?.equals(zoneName, ignoreCase = true) == true
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else cardBgColor
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedZoneForLoose = zoneName }
                                .testTag("move_item_zone_card_$zoneName")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Place,
                                    contentDescription = null,
                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = zoneName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Seleccionada",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Text(
                    text = "Selecciona caja o subcaja de destino:",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
                if (filteredBoxNodes.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.Inventory2,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "No se encontraron cajas con esos criterios",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 300.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        fun renderBoxNodes(nodes: List<HierarchicalBoxNode>) {
                            nodes.forEach { node ->
                                val box = node.box
                                val isCurrent = itemToMove.boxId == box.id
                                val isSelected = selectedBoxId == box.id
                                val hasChildren = node.children.isNotEmpty()
                                val isExpanded = expandedBoxIds[box.id] ?: true
                                val targetBoxColor = parseColorSafe(box.colorHex)
                                val targetBoxIcon = IconMapper.getBoxIconOption(box.iconName)
                                val boxCode = formatBoxCode(box.id)

                                item(key = "move_node_${box.id}") {
                                    Card(
                                        shape = RoundedCornerShape(12.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else cardBgColor
                                        ),
                                        border = BorderStroke(
                                            1.dp,
                                            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = (node.depth * 16).dp)
                                            .clickable {
                                                moveLooseToZone = false
                                                selectedBoxId = box.id
                                            }
                                            .testTag("move_item_target_${box.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (hasChildren) {
                                                IconButton(
                                                    onClick = { expandedBoxIds[box.id] = !isExpanded },
                                                    modifier = Modifier.size(24.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (isExpanded) Icons.Default.ExpandMore else Icons.Default.ChevronRight,
                                                        contentDescription = if (isExpanded) "Contraer" else "Expandir",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            } else {
                                                Spacer(modifier = Modifier.width(24.dp))
                                            }

                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(targetBoxColor.copy(alpha = 0.18f))
                                                    .border(1.dp, targetBoxColor.copy(alpha = 0.4f), RoundedCornerShape(8.dp)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = targetBoxIcon.vector,
                                                    contentDescription = null,
                                                    tint = targetBoxColor,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = boxCode,
                                                        fontSize = 11.sp,
                                                        fontFamily = FontFamily.Monospace,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary
                                                    )
                                                    Text(
                                                        text = box.name,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                if (isCurrent) {
                                                    Text(
                                                        text = "(Ubicación actual del objeto)",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                } else {
                                                    val subtitle = box.zone?.takeIf { it.isNotBlank() } ?: box.description
                                                    if (!subtitle.isNullOrBlank()) {
                                                        Text(
                                                            text = subtitle,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = "Seleccionado",
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                }

                                if (hasChildren && isExpanded) {
                                    renderBoxNodes(node.children)
                                }
                            }
                        }

                        renderBoxNodes(filteredBoxNodes)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .testTag("move_item_cancel_btn")
                ) {
                    Text("Cancelar", fontWeight = FontWeight.SemiBold)
                }

                Button(
                    onClick = {
                        if (moveLooseToZone) {
                            onConfirm(null, selectedZoneForLoose)
                        } else {
                            val destBox = boxMap[selectedBoxId]
                            onConfirm(selectedBoxId, destBox?.zone)
                        }
                    },
                    enabled = hasChanged && (!moveLooseToZone || !selectedZoneForLoose.isNullOrBlank()),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .testTag("confirm_move_item_button")
                ) {
                    Text("Confirmar Traslado", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
