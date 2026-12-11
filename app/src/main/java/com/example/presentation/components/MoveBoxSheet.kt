package com.example.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import com.example.data.local.entity.ZoneEntity
import com.example.domain.usecase.MoveBoxUseCase

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoveBoxSheet(
    boxToMove: BoxEntity,
    allBoxes: List<BoxEntity>,
    allZones: List<ZoneEntity> = emptyList(),
    validator: (boxId: String, targetParentId: String?) -> Pair<Boolean, String?>,
    isSubmitting: Boolean = false,
    onConfirm: (targetParentId: String?, targetZone: String?) -> Unit,
    onDismiss: () -> Unit,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
) {
    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val sheetBgColor = if (isDarkTheme) Color(0xFF120E0A) else MaterialTheme.colorScheme.surface
    val cardBgColor = if (isDarkTheme) Color(0xFF1C1713) else MaterialTheme.colorScheme.surfaceVariant
    val handleColor = if (isDarkTheme) Color(0xFF3E3125) else MaterialTheme.colorScheme.outlineVariant

    val sourceColor = remember(boxToMove.colorHex) { parseColorSafe(boxToMove.colorHex) }
    val sourceIconOption = remember(boxToMove.iconName) { IconMapper.getBoxIconOption(boxToMove.iconName) }
    val sourceCode = remember(boxToMove.id) { formatBoxCode(boxToMove.id) }
    val currentNormalizedZone = remember(boxToMove.zone) { MoveBoxUseCase.sanitizeZone(boxToMove.zone) }

    var searchQuery by remember(boxToMove.id) { mutableStateOf("") }
    var selectedZoneFilter by remember(boxToMove.id) { mutableStateOf<String?>(null) }
    var moveToRoot by remember(boxToMove.id) { mutableStateOf(false) }
    var selectedTargetParentId by remember(boxToMove.id) { mutableStateOf(boxToMove.parentBoxId) }
    var selectedRootZone by remember(boxToMove.id) { mutableStateOf(currentNormalizedZone) }
    var clickConsumed by remember(boxToMove.id) { mutableStateOf(false) }

    LaunchedEffect(isSubmitting) {
        if (!isSubmitting) {
            clickConsumed = false
        }
    }
    LaunchedEffect(moveToRoot, selectedTargetParentId, selectedRootZone) {
        clickConsumed = false
    }

    val expandedBoxIds = remember(boxToMove.id) { mutableStateMapOf<String, Boolean>() }
    val boxMap = remember(allBoxes) { allBoxes.associateBy { it.id } }

    val descendantCount = remember(boxToMove.id, allBoxes) {
        val childrenByParent = allBoxes.groupBy { it.parentBoxId }
        val visited = mutableSetOf(boxToMove.id)
        val queue = ArrayDeque<String>()
        childrenByParent[boxToMove.id].orEmpty().forEach { queue.add(it.id) }
        var count = 0
        while (queue.isNotEmpty()) {
            val id = queue.removeFirst()
            if (visited.add(id)) {
                count++
                childrenByParent[id].orEmpty().forEach { queue.add(it.id) }
            }
        }
        count
    }

    val zoneNames = remember(allZones, allBoxes, boxToMove.zone) {
        val list = mutableListOf<String>()
        val seen = mutableSetOf<String>()
        allZones.forEach { z ->
            val clean = MoveBoxUseCase.sanitizeZone(z.name)
            if (clean != null && seen.add(clean.lowercase())) list.add(clean)
        }
        (allBoxes.mapNotNull { it.zone } + listOfNotNull(boxToMove.zone)).forEach { z ->
            val clean = MoveBoxUseCase.sanitizeZone(z)
            if (clean != null && seen.add(clean.lowercase())) list.add(clean)
        }
        list
    }

    val zoneEntityMap = remember(allZones) {
        allZones.associateBy { it.name.trim().lowercase() }
    }

    val currentLocationText = remember(boxToMove.parentBoxId, currentNormalizedZone, boxMap) {
        val parentBox = boxToMove.parentBoxId?.let { boxMap[it] }
        val zoneLabel = currentNormalizedZone ?: "Sin zona asignada"
        if (parentBox != null) {
            "$zoneLabel › ${formatBoxCode(parentBox.id)} · ${parentBox.name}"
        } else {
            "Raíz · $zoneLabel"
        }
    }

    val selectedDestinationText = remember(
        moveToRoot,
        selectedTargetParentId,
        selectedRootZone,
        boxToMove.parentBoxId,
        currentNormalizedZone,
        boxMap
    ) {
        if (moveToRoot) {
            val zoneLabel = MoveBoxUseCase.sanitizeZone(selectedRootZone)?.let { "Zona «$it»" }
                ?: "Sin zona asignada"
            "Destino: Raíz › $zoneLabel"
        } else {
            val tId = selectedTargetParentId
            when {
                tId == null || tId == boxToMove.parentBoxId -> "Selecciona un destino nuevo"
                else -> {
                    val destBox = boxMap[tId]
                    val destName = destBox?.name ?: "Caja"
                    val destCode = formatBoxCode(tId)
                    val destZone = MoveBoxUseCase.sanitizeZone(destBox?.zone) ?: "Sin zona asignada"
                    "Destino: $destCode · $destName (hereda «$destZone»)"
                }
            }
        }
    }

    val hasValidChange = remember(
        moveToRoot,
        selectedTargetParentId,
        selectedRootZone,
        boxToMove.id,
        boxToMove.parentBoxId,
        currentNormalizedZone,
        allBoxes
    ) {
        if (moveToRoot) {
            val cleanTarget = MoveBoxUseCase.sanitizeZone(selectedRootZone)
            if (boxToMove.parentBoxId != null) {
                cleanTarget != null || currentNormalizedZone == null
            } else {
                cleanTarget != null && !cleanTarget.equals(currentNormalizedZone, ignoreCase = true)
            }
        } else {
            val targetId = selectedTargetParentId
            targetId != null &&
                targetId != boxToMove.id &&
                targetId != boxToMove.parentBoxId &&
                validator(boxToMove.id, targetId).first
        }
    }

    val filteredBoxNodes by remember(allBoxes, searchQuery, selectedZoneFilter, boxMap) {
        derivedStateOf {
            val query = searchQuery.trim().lowercase()
            val zoneFilter = selectedZoneFilter?.trim()?.lowercase()

            val matchingBoxes = allBoxes.filter { box ->
                val matchesZone = zoneFilter == null || (box.zone?.trim()?.lowercase() == zoneFilter)
                val boxCode = formatBoxCode(box.id).lowercase()
                val matchesQuery = query.isEmpty() ||
                    box.name.lowercase().contains(query) ||
                    boxCode.contains(query) ||
                    box.id.lowercase().contains(query) ||
                    (box.zone?.lowercase()?.contains(query) == true) ||
                    (box.description?.lowercase()?.contains(query) == true)
                matchesZone && matchesQuery
            }.toMutableSet()

            if (query.isNotEmpty()) {
                val ancestorsToAdd = mutableSetOf<String>()
                matchingBoxes.forEach { box ->
                    var currParentId = box.parentBoxId
                    val visitedAncestors = HashSet<String>()
                    while (currParentId != null && visitedAncestors.add(currParentId)) {
                        val parentBox = boxMap[currParentId] ?: break
                        val matchesZone = zoneFilter == null || (parentBox.zone?.trim()?.lowercase() == zoneFilter)
                        if (matchesZone) {
                            ancestorsToAdd.add(currParentId)
                        }
                        currParentId = parentBox.parentBoxId
                    }
                }
                ancestorsToAdd.forEach { parentId ->
                    boxMap[parentId]?.let { matchingBoxes.add(it) }
                }
            }

            val baseBoxes = if (query.isEmpty() && zoneFilter == null) allBoxes else matchingBoxes.toList()
            val baseIds = baseBoxes.map { it.id }.toSet()
            val childrenByParent = baseBoxes.groupBy { it.parentBoxId }
            val visited = mutableSetOf<String>()

            fun buildNode(box: BoxEntity, depth: Int): HierarchicalBoxNode? {
                if (!visited.add(box.id)) return null
                val children = childrenByParent[box.id].orEmpty()
                    .sortedWith(compareBy<BoxEntity> { it.sortOrder }.thenBy { it.name.lowercase() })
                    .mapNotNull { buildNode(it, depth + 1) }
                return HierarchicalBoxNode(
                    box = box,
                    children = children,
                    depth = depth
                )
            }

            baseBoxes
                .filter { it.parentBoxId == null || it.parentBoxId !in baseIds }
                .sortedWith(compareBy<BoxEntity> { it.sortOrder }.thenBy { it.name.lowercase() })
                .mapNotNull { buildNode(it, 0) }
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
                    .background(handleColor)
            )
        },
        modifier = Modifier.testTag("move_box_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .navigationBarsPadding()
                .testTag("move_box_sheet_content")
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Mover caja",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (descendantCount > 0) {
                            "Traslada esta caja y sus $descendantCount subcaja(s) heredando zona"
                        } else {
                            "Elige otra caja padre o muévela a raíz en una zona"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_move_box_sheet_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Cerrar",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Source Box Header & Location Summary Card (AMOLED)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = cardBgColor,
                border = BorderStroke(1.dp, sourceColor.copy(alpha = 0.42f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("move_box_source_summary_card")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(sourceColor.copy(alpha = 0.18f))
                                .border(1.dp, sourceColor.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                .testTag("move_box_source_icon_${boxToMove.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = sourceIconOption.vector,
                                contentDescription = sourceIconOption.label,
                                tint = sourceColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = sourceCode,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = boxToMove.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = buildString {
                                    append(sourceIconOption.shortLabel)
                                    if (descendantCount > 0) {
                                        append(" · $descendantCount subcaja(s)")
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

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
                            tint = if (hasValidChange) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = selectedDestinationText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (hasValidChange) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Dynamic Search Bar by Name and #BX- Code
            OutlinedTextField(
                value = searchQuery,
                onValueChange = {
                    searchQuery = it
                    if (moveToRoot && it.isNotBlank()) {
                        moveToRoot = false
                    }
                },
                placeholder = { Text("Buscar caja destino por nombre o #BX-...", fontSize = 13.sp) },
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
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier.testTag("move_box_clear_search_btn")
                        ) {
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
                    .testTag("move_box_search_input")
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Horizontal Mode + Zone Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = moveToRoot,
                    onClick = {
                        moveToRoot = true
                        selectedTargetParentId = null
                    },
                    label = { Text("A raíz (Zona)", fontSize = 12.sp) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Home,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                    },
                    modifier = Modifier.testTag("move_box_chip_root")
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    item {
                        FilterChip(
                            selected = !moveToRoot && selectedZoneFilter == null,
                            onClick = {
                                moveToRoot = false
                                selectedZoneFilter = null
                            },
                            label = { Text("Todas", fontSize = 12.sp) },
                            modifier = Modifier.testTag("move_box_chip_zone_all")
                        )
                    }
                    items(zoneNames) { zoneName ->
                        val isZoneChipSelected = !moveToRoot &&
                            selectedZoneFilter?.equals(zoneName, ignoreCase = true) == true
                        FilterChip(
                            selected = isZoneChipSelected,
                            onClick = {
                                moveToRoot = false
                                selectedZoneFilter = if (isZoneChipSelected) null else zoneName
                            },
                            label = { Text(zoneName, fontSize = 12.sp) },
                            modifier = Modifier.testTag("move_box_chip_zone_$zoneName")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (moveToRoot) {
                Text(
                    text = "Selecciona la zona en raíz:",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(vertical = 4.dp)
                )

                if (zoneNames.isEmpty() && currentNormalizedZone != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No hay zonas registradas todavía",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .heightIn(min = 80.dp, max = 280.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (currentNormalizedZone == null && boxToMove.parentBoxId != null) {
                            item(key = "root_keep_unzoned") {
                                val isSelected = selectedRootZone == null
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
                                        .clickable { selectedRootZone = null }
                                        .testTag("move_box_root_keep_unzoned_card")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Home,
                                            contentDescription = null,
                                            tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Sin zona asignada (conservar actual)",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "Pasa a raíz manteniendo su estado sin zona",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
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

                        items(zoneNames, key = { "root_zone_$it" }) { zoneName ->
                            val isSelected = selectedRootZone?.equals(zoneName, ignoreCase = true) == true
                            val isCurrentZone = currentNormalizedZone?.equals(zoneName, ignoreCase = true) == true
                            val zoneEntity = zoneEntityMap[zoneName.trim().lowercase()]
                            val zoneColor = zoneEntity?.colorHex?.let { parseColorSafe(it) }
                                ?: MaterialTheme.colorScheme.primary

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
                                    .clickable { selectedRootZone = zoneName }
                                    .testTag("move_box_root_zone_card_$zoneName")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(zoneColor.copy(alpha = 0.16f))
                                            .border(1.dp, zoneColor.copy(alpha = 0.4f), RoundedCornerShape(8.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Place,
                                            contentDescription = null,
                                            tint = zoneColor,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = zoneName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                        )
                                        if (isCurrentZone) {
                                            Text(
                                                text = if (boxToMove.parentBoxId == null) {
                                                    "(Ubicación actual en raíz)"
                                                } else {
                                                    "(Zona actual · conserva zona al pasar a raíz)"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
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
                            .height(160.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.Inventory2,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(38.dp)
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
                            .weight(1f, fill = false)
                            .heightIn(min = 80.dp, max = 280.dp)
                            .testTag("move_box_tree_list"),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        fun renderBoxNodes(nodes: List<HierarchicalBoxNode>) {
                            nodes.forEach { node ->
                                val box = node.box
                                val isSelf = box.id == boxToMove.id
                                val (isValidTarget, _) = validator(boxToMove.id, box.id)
                                val isAllowed = !isSelf && isValidTarget
                                val isCurrentParent = boxToMove.parentBoxId == box.id
                                val isSelected = isAllowed && selectedTargetParentId == box.id
                                val hasChildren = node.children.isNotEmpty()
                                val isExpanded = if (searchQuery.isNotBlank()) true else (expandedBoxIds[box.id] ?: true)
                                val targetBoxColor = parseColorSafe(box.colorHex)
                                val targetBoxIcon = IconMapper.getBoxIconOption(box.iconName)
                                val boxCode = formatBoxCode(box.id)
                                val indentDp = (minOf(node.depth, 5) * 14).dp

                                item(key = "move_box_node_${box.id}") {
                                    Card(
                                        shape = RoundedCornerShape(12.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = when {
                                                !isAllowed -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.18f)
                                                isSelected -> MaterialTheme.colorScheme.primaryContainer
                                                else -> cardBgColor
                                            }
                                        ),
                                        border = BorderStroke(
                                            1.dp,
                                            when {
                                                !isAllowed -> MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
                                                isSelected -> MaterialTheme.colorScheme.primary
                                                else -> MaterialTheme.colorScheme.outlineVariant
                                            }
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = indentDp)
                                            .alpha(if (isAllowed) 1f else 0.72f)
                                            .then(
                                                if (isAllowed) {
                                                    Modifier.clickable {
                                                        moveToRoot = false
                                                        selectedTargetParentId = box.id
                                                    }
                                                } else {
                                                    Modifier
                                                }
                                            )
                                            .testTag("move_box_target_${box.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (hasChildren) {
                                                IconButton(
                                                    onClick = { expandedBoxIds[box.id] = !isExpanded },
                                                    modifier = Modifier
                                                        .size(26.dp)
                                                        .testTag("move_box_expand_${box.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = if (isExpanded) Icons.Default.ExpandMore else Icons.Default.ChevronRight,
                                                        contentDescription = if (isExpanded) "Contraer" else "Expandir",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            } else {
                                                Spacer(modifier = Modifier.width(26.dp))
                                            }

                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(
                                                        if (!isAllowed) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
                                                        else targetBoxColor.copy(alpha = 0.18f)
                                                    )
                                                    .border(
                                                        1.dp,
                                                        if (!isAllowed) MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
                                                        else targetBoxColor.copy(alpha = 0.4f),
                                                        RoundedCornerShape(8.dp)
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = if (!isAllowed) Icons.Default.Block else targetBoxIcon.vector,
                                                    contentDescription = targetBoxIcon.label,
                                                    tint = if (!isAllowed) MaterialTheme.colorScheme.error else targetBoxColor,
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
                                                        color = when {
                                                            !isAllowed -> MaterialTheme.colorScheme.error
                                                            isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
                                                            else -> MaterialTheme.colorScheme.primary
                                                        }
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

                                                when {
                                                    isSelf -> {
                                                        Text(
                                                            text = "Esta caja (no se puede mover dentro de sí misma)",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.error,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    !isValidTarget -> {
                                                        Text(
                                                            text = "No permitido: subcaja descendiente (crearía ciclo)",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.error,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    isCurrentParent -> {
                                                        Text(
                                                            text = "(Ubicación actual · ${MoveBoxUseCase.sanitizeZone(box.zone) ?: "Sin zona"})",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.primary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    else -> {
                                                        val subtitle = MoveBoxUseCase.sanitizeZone(box.zone)
                                                            ?: box.description?.takeIf { it.isNotBlank() }
                                                            ?: "Sin zona asignada"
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

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    enabled = !isSubmitting,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("move_box_cancel_btn")
                ) {
                    Text(
                        text = "Cancelar",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = {
                        if (!isSubmitting && !clickConsumed && hasValidChange) {
                            clickConsumed = true
                            if (moveToRoot) {
                                onConfirm(null, selectedRootZone)
                            } else {
                                onConfirm(selectedTargetParentId, boxMap[selectedTargetParentId]?.zone)
                            }
                        }
                    },
                    enabled = hasValidChange && !isSubmitting && !clickConsumed,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("confirm_move_box_button")
                ) {
                    Text(
                        text = "Confirmar traslado",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
