package com.example.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.BoxEntity
import com.example.data.local.entity.ItemEntity
import com.example.data.local.entity.ZoneEntity
import com.example.domain.usecase.MoveBoxUseCase

private sealed interface MoveBoxDestinationSelection {
    data object None : MoveBoxDestinationSelection
    data class RootZone(val zoneName: String?) : MoveBoxDestinationSelection
    data class ParentBox(val boxId: String) : MoveBoxDestinationSelection
}

private data class MoveBoxZoneSection(
    val zoneName: String?,
    val rootNodes: List<HierarchicalBoxNode>,
    val totalBoxesInZone: Int
)

private fun formatSpanishCount(count: Int, singular: String, plural: String): String {
    return "$count ${if (count == 1) singular else plural}"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoveBoxSheet(
    boxToMove: BoxEntity,
    allBoxes: List<BoxEntity>,
    allZones: List<ZoneEntity> = emptyList(),
    allItems: List<ItemEntity> = emptyList(),
    validator: (boxId: String, targetParentId: String?) -> Pair<Boolean, String?>,
    isSubmitting: Boolean = false,
    onConfirm: (targetParentId: String?, targetZone: String?) -> Unit,
    onDismiss: () -> Unit,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
) {
    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f

    // Stitch AMOLED palette tokens (with graceful light-mode fallback)
    val sheetBgColor = if (isDarkTheme) Color(0xFF141210) else MaterialTheme.colorScheme.surface
    val cardBgColor = if (isDarkTheme) Color(0xFF1A1816) else MaterialTheme.colorScheme.surfaceVariant
    val secondarySurfaceColor = if (isDarkTheme) Color(0xFF12100E) else MaterialTheme.colorScheme.surface
    val disabledSurfaceColor = if (isDarkTheme) Color(0xFF141210) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    val borderColor = if (isDarkTheme) Color(0xFF2C2622) else MaterialTheme.colorScheme.outlineVariant
    val handleColor = if (isDarkTheme) Color(0xFF3A332E) else MaterialTheme.colorScheme.outlineVariant
    val primaryAmber = if (isDarkTheme) Color(0xFFFFB77C) else MaterialTheme.colorScheme.primary
    val onPrimaryAmber = if (isDarkTheme) Color(0xFF2F1500) else MaterialTheme.colorScheme.onPrimary
    val selectedSurfaceColor = if (isDarkTheme) Color(0xFF241B14) else MaterialTheme.colorScheme.primaryContainer
    val selectedTitleColor = if (isDarkTheme) Color(0xFFFFDCC1) else MaterialTheme.colorScheme.onPrimaryContainer
    val primaryTextColor = if (isDarkTheme) Color(0xFFECE0DA) else MaterialTheme.colorScheme.onSurface
    val strongTextColor = if (isDarkTheme) Color.White else MaterialTheme.colorScheme.onSurface
    val secondaryTextColor = if (isDarkTheme) Color(0xFFA89F95) else MaterialTheme.colorScheme.onSurfaceVariant
    val closeBtnBg = if (isDarkTheme) Color(0xFF1C1A17) else MaterialTheme.colorScheme.surfaceVariant
    val iconRestingBg = if (isDarkTheme) Color(0xFF1C1A17) else MaterialTheme.colorScheme.surfaceVariant
    val selectedIconBg = if (isDarkTheme) Color(0xFF2A1F16) else MaterialTheme.colorScheme.primaryContainer
    val badgeBgColor = if (isDarkTheme) Color(0xFF241B14) else MaterialTheme.colorScheme.secondaryContainer
    val badgeBorderColor = if (isDarkTheme) Color(0xFF3A2E24) else MaterialTheme.colorScheme.outlineVariant
    val blockedBgColor = if (isDarkTheme) Color(0xFF1A1212) else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.16f)
    val blockedBorderColor = if (isDarkTheme) Color(0xFF5C2A2A) else MaterialTheme.colorScheme.error.copy(alpha = 0.42f)
    val blockedAccentColor = if (isDarkTheme) Color(0xFFF29B9B) else MaterialTheme.colorScheme.error
    val blockedBadgeBg = if (isDarkTheme) Color(0xFF2A1717) else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
    val disabledBtnBg = if (isDarkTheme) Color(0xFF26211D) else MaterialTheme.colorScheme.surfaceVariant
    val disabledBtnContent = if (isDarkTheme) Color(0xFF7D746B) else MaterialTheme.colorScheme.onSurfaceVariant

    val sourceColor = remember(boxToMove.colorHex) { parseColorSafe(boxToMove.colorHex) }
    val sourceIconOption = remember(boxToMove.iconName) { IconMapper.getBoxIconOption(boxToMove.iconName) }
    val sourceCode = remember(boxToMove.id) { formatBoxCode(boxToMove.id) }
    val currentNormalizedZone = remember(boxToMove.zone) { MoveBoxUseCase.sanitizeZone(boxToMove.zone) }

    var searchQuery by remember(boxToMove.id) { mutableStateOf("") }
    var selectedZoneFilter by remember(boxToMove.id) { mutableStateOf<String?>(null) }
    var onlyRootDestinations by remember(boxToMove.id) { mutableStateOf(false) }
    var selection by remember(boxToMove.id) { mutableStateOf<MoveBoxDestinationSelection>(MoveBoxDestinationSelection.None) }
    var clickConsumed by remember(boxToMove.id) { mutableStateOf(false) }

    LaunchedEffect(isSubmitting) {
        if (!isSubmitting) {
            clickConsumed = false
        }
    }
    LaunchedEffect(selection) {
        clickConsumed = false
    }

    val expandedBoxIds = remember(boxToMove.id) { mutableStateMapOf<String, Boolean>() }
    val boxMap = remember(allBoxes) { allBoxes.associateBy { it.id } }

    // Real subtree IDs & descendant count for the source box
    val subtreeInfo = remember(boxToMove.id, allBoxes) {
        val childrenByParent = allBoxes.groupBy { it.parentBoxId }
        val visited = linkedSetOf(boxToMove.id)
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
        visited to count
    }
    val subtreeBoxIds = subtreeInfo.first
    val descendantCount = subtreeInfo.second

    // Real preserved item count across the source box + all its descendants
    val preservedItemsCount = remember(subtreeBoxIds, allItems) {
        allItems.count { it.boxId != null && it.boxId in subtreeBoxIds }
    }

    val directItemsByBox = remember(allItems) {
        allItems.mapNotNull { it.boxId }.groupingBy { it }.eachCount()
    }
    val directSubboxesByBox = remember(allBoxes) {
        allBoxes.mapNotNull { it.parentBoxId }.groupingBy { it }.eachCount()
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
            "$zoneLabel › Dentro de ${parentBox.name} (${formatBoxCode(parentBox.id)})"
        } else {
            "$zoneLabel · Raíz de zona"
        }
    }

    val hasValidChange = remember(
        selection,
        boxToMove.id,
        boxToMove.parentBoxId,
        currentNormalizedZone,
        allBoxes
    ) {
        when (val sel = selection) {
            MoveBoxDestinationSelection.None -> false
            is MoveBoxDestinationSelection.RootZone -> {
                val cleanTarget = MoveBoxUseCase.sanitizeZone(sel.zoneName)
                if (boxToMove.parentBoxId != null) {
                    cleanTarget != null || currentNormalizedZone == null
                } else {
                    cleanTarget != null && !cleanTarget.equals(currentNormalizedZone, ignoreCase = true)
                }
            }
            is MoveBoxDestinationSelection.ParentBox -> {
                val targetId = sel.boxId
                targetId != boxToMove.id &&
                    targetId != boxToMove.parentBoxId &&
                    validator(boxToMove.id, targetId).first
            }
        }
    }

    val selectedDestinationText = remember(
        selection,
        hasValidChange,
        boxMap
    ) {
        if (!hasValidChange) {
            "Selecciona una zona o caja destino"
        } else {
            when (val sel = selection) {
                MoveBoxDestinationSelection.None -> "Selecciona una zona o caja destino"
                is MoveBoxDestinationSelection.RootZone -> {
                    val zoneLabel = MoveBoxUseCase.sanitizeZone(sel.zoneName)
                    if (zoneLabel != null) {
                        "$zoneLabel · Raíz de zona (nivel principal)"
                    } else {
                        "Raíz · Sin zona asignada"
                    }
                }
                is MoveBoxDestinationSelection.ParentBox -> {
                    val destBox = boxMap[sel.boxId]
                    if (destBox == null) {
                        "Selecciona una zona o caja destino"
                    } else {
                        val destZone = MoveBoxUseCase.sanitizeZone(destBox.zone) ?: "Sin zona"
                        val ancestors = mutableListOf<String>()
                        var cursor = destBox.parentBoxId
                        val visited = HashSet<String>()
                        while (cursor != null && visited.add(cursor)) {
                            val p = boxMap[cursor] ?: break
                            ancestors.add(0, p.name)
                            cursor = p.parentBoxId
                        }
                        val destLabel = "${destBox.name} (${formatBoxCode(destBox.id)})"
                        if (ancestors.isEmpty()) {
                            "$destZone › Dentro de $destLabel"
                        } else {
                            "$destZone › ${ancestors.joinToString(" › ")} › Dentro de $destLabel"
                        }
                    }
                }
            }
        }
    }

    val zoneSections by remember(allBoxes, zoneNames, searchQuery, selectedZoneFilter, boxMap) {
        derivedStateOf {
            val query = searchQuery.trim().lowercase()
            val zoneFilter = selectedZoneFilter?.trim()?.lowercase()

            val matchingBoxes = allBoxes.filter { box ->
                val boxZoneClean = MoveBoxUseCase.sanitizeZone(box.zone)
                val matchesZone = zoneFilter == null || (boxZoneClean?.lowercase() == zoneFilter)
                val boxCode = formatBoxCode(box.id).lowercase()
                val matchesQuery = query.isEmpty() ||
                    box.name.lowercase().contains(query) ||
                    boxCode.contains(query) ||
                    box.id.lowercase().contains(query) ||
                    (boxZoneClean?.lowercase()?.contains(query) == true) ||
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
                        val parentZoneClean = MoveBoxUseCase.sanitizeZone(parentBox.zone)
                        val matchesZone = zoneFilter == null || (parentZoneClean?.lowercase() == zoneFilter)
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

            val allRootNodes = baseBoxes
                .filter { it.parentBoxId == null || it.parentBoxId !in baseIds }
                .sortedWith(compareBy<BoxEntity> { it.sortOrder }.thenBy { it.name.lowercase() })
                .mapNotNull { buildNode(it, 0) }

            val nodesByZoneKey = allRootNodes.groupBy {
                MoveBoxUseCase.sanitizeZone(it.box.zone)?.lowercase()
            }
            val totalBoxesCountByZoneKey = baseBoxes.groupingBy {
                MoveBoxUseCase.sanitizeZone(it.zone)?.lowercase()
            }.eachCount()

            val sections = mutableListOf<MoveBoxZoneSection>()
            val visibleZoneNames = zoneNames.filter { z ->
                zoneFilter == null || z.lowercase() == zoneFilter
            }

            visibleZoneNames.forEach { zoneName ->
                val zKey = zoneName.lowercase()
                val zoneNodes = nodesByZoneKey[zKey].orEmpty()
                val matchesZoneRoot = query.isEmpty() ||
                    zoneName.lowercase().contains(query) ||
                    "raíz".contains(query) ||
                    "raiz".contains(query)
                if (matchesZoneRoot || zoneNodes.isNotEmpty()) {
                    sections.add(
                        MoveBoxZoneSection(
                            zoneName = zoneName,
                            rootNodes = zoneNodes,
                            totalBoxesInZone = totalBoxesCountByZoneKey[zKey] ?: 0
                        )
                    )
                }
            }

            // Also include unzoned boxes if present when viewing all zones
            val unzonedNodes = nodesByZoneKey[null].orEmpty()
            if (zoneFilter == null && unzonedNodes.isNotEmpty()) {
                sections.add(
                    MoveBoxZoneSection(
                        zoneName = null,
                        rootNodes = unzonedNodes,
                        totalBoxesInZone = totalBoxesCountByZoneKey[null] ?: 0
                    )
                )
            }

            sections
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBgColor,
        scrimColor = Color.Black.copy(alpha = 0.80f),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .size(width = 40.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(handleColor)
            )
        },
        modifier = Modifier
            .statusBarsPadding()
            .testTag("move_box_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .padding(horizontal = 16.dp, vertical = 2.dp)
                .navigationBarsPadding()
                .imePadding()
                .testTag("move_box_sheet_content")
        ) {
            // Cabecera Stitch AMOLED
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Mover Caja",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryAmber,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Elige otra zona o métela dentro de otra caja",
                        fontSize = 12.sp,
                        color = secondaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("close_move_box_sheet_btn")
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(closeBtnBg)
                            .border(1.dp, borderColor, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Cerrar selector",
                            tint = primaryTextColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Tarjeta Origen -> Destino + Elementos Conservados (Datos reales)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cardBgColor,
                border = BorderStroke(1.dp, borderColor),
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
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(sourceColor.copy(alpha = 0.16f))
                                .border(1.dp, sourceColor.copy(alpha = 0.42f), RoundedCornerShape(12.dp))
                                .testTag("move_box_source_icon_${boxToMove.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = sourceIconOption.vector,
                                contentDescription = sourceIconOption.label,
                                tint = sourceColor,
                                modifier = Modifier.size(21.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = boxToMove.name,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = strongTextColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Text(
                                    text = sourceCode,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = primaryAmber
                                )
                            }
                            Text(
                                text = "Actual: $currentLocationText",
                                fontSize = 11.sp,
                                color = secondaryTextColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Badge de elementos conservados (real counts)
                    val itemsLabel = formatSpanishCount(preservedItemsCount, "objeto", "objetos")
                    val subboxesLabel = formatSpanishCount(descendantCount, "subcaja", "subcajas")
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(secondarySurfaceColor)
                            .border(1.dp, borderColor, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("move_box_preserved_counts_badge")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF4ADE80),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(SpanStyle(color = primaryTextColor)) {
                                        append("Conserva ")
                                    }
                                    withStyle(SpanStyle(color = strongTextColor, fontWeight = FontWeight.Bold)) {
                                        append(itemsLabel)
                                    }
                                    withStyle(SpanStyle(color = primaryTextColor)) {
                                        append(" y ")
                                    }
                                    withStyle(SpanStyle(color = strongTextColor, fontWeight = FontWeight.Bold)) {
                                        append(subboxesLabel)
                                    }
                                    withStyle(SpanStyle(color = primaryTextColor)) {
                                        append(" al moverse")
                                    }
                                },
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Previsualización del destino
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(selectedSurfaceColor)
                            .border(1.dp, primaryAmber.copy(alpha = 0.30f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("move_box_destination_preview")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = primaryAmber,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = selectedDestinationText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = selectedTitleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Buscador Stitch
            OutlinedTextField(
                value = searchQuery,
                onValueChange = {
                    searchQuery = it
                    if (onlyRootDestinations && it.isNotBlank()) {
                        onlyRootDestinations = false
                    }
                },
                placeholder = {
                    Text(
                        text = "Buscar zona, caja, subcaja o código...",
                        fontSize = 12.sp,
                        color = secondaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = secondaryTextColor,
                        modifier = Modifier.size(17.dp)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier.testTag("move_box_clear_search_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Limpiar búsqueda",
                                tint = secondaryTextColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.sp,
                    color = strongTextColor
                ),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = cardBgColor,
                    unfocusedContainerColor = cardBgColor,
                    disabledContainerColor = cardBgColor,
                    focusedBorderColor = primaryAmber.copy(alpha = 0.60f),
                    unfocusedBorderColor = borderColor,
                    cursorColor = primaryAmber
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("move_box_search_input")
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Filtros horizontales de zona (estilo Stitch + acceso a «A raíz (Zona)»)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                contentPadding = PaddingValues(end = 4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("move_box_zone_chips_row")
            ) {
                item(key = "chip_all") {
                    StitchFilterPillChip(
                        label = "Todas las zonas",
                        selected = !onlyRootDestinations && selectedZoneFilter == null,
                        primaryAmber = primaryAmber,
                        onPrimaryAmber = onPrimaryAmber,
                        inactiveBg = cardBgColor,
                        inactiveBorder = borderColor,
                        inactiveText = secondaryTextColor,
                        onClick = {
                            onlyRootDestinations = false
                            selectedZoneFilter = null
                        },
                        modifier = Modifier.testTag("move_box_chip_zone_all")
                    )
                }

                item(key = "chip_root") {
                    StitchFilterPillChip(
                        label = "A raíz (Zona)",
                        selected = onlyRootDestinations,
                        leadingIcon = Icons.Default.Home,
                        primaryAmber = primaryAmber,
                        onPrimaryAmber = onPrimaryAmber,
                        inactiveBg = cardBgColor,
                        inactiveBorder = borderColor,
                        inactiveText = secondaryTextColor,
                        onClick = {
                            onlyRootDestinations = true
                            selectedZoneFilter = null
                            if (selection is MoveBoxDestinationSelection.ParentBox) {
                                selection = MoveBoxDestinationSelection.None
                            }
                        },
                        modifier = Modifier.testTag("move_box_chip_root")
                    )
                }

                items(zoneNames, key = { "chip_zone_$it" }) { zoneName ->
                    val isZoneSelected = !onlyRootDestinations &&
                        selectedZoneFilter?.equals(zoneName, ignoreCase = true) == true
                    StitchFilterPillChip(
                        label = zoneName,
                        selected = isZoneSelected,
                        primaryAmber = primaryAmber,
                        onPrimaryAmber = onPrimaryAmber,
                        inactiveBg = cardBgColor,
                        inactiveBorder = borderColor,
                        inactiveText = secondaryTextColor,
                        onClick = {
                            onlyRootDestinations = false
                            selectedZoneFilter = if (isZoneSelected) null else zoneName
                        },
                        modifier = Modifier.testTag("move_box_chip_zone_$zoneName")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // D. Explorador de destinos: ocupa dinámicamente todo el espacio vertical restante
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("move_box_explorer_container")
            ) {
                if (onlyRootDestinations) {
                    if (zoneNames.isEmpty() && currentNormalizedZone != null) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No hay zonas registradas todavía",
                                fontSize = 12.sp,
                                color = secondaryTextColor
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("move_box_root_list"),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(bottom = 8.dp)
                        ) {
                            if (currentNormalizedZone == null && boxToMove.parentBoxId != null) {
                                item(key = "root_keep_unzoned") {
                                    val isSelected = selection == MoveBoxDestinationSelection.RootZone(null)
                                    RootZoneDestinationCard(
                                        title = "Mover a raíz sin zona asignada",
                                        subtitle = "Pasa a raíz manteniendo su estado sin zona",
                                        zoneColor = primaryAmber,
                                        isCurrentLocation = false,
                                        isSelected = isSelected,
                                        cardBgColor = cardBgColor,
                                        disabledSurfaceColor = disabledSurfaceColor,
                                        borderColor = borderColor,
                                        selectedSurfaceColor = selectedSurfaceColor,
                                        selectedTitleColor = selectedTitleColor,
                                        primaryAmber = primaryAmber,
                                        onPrimaryAmber = onPrimaryAmber,
                                        strongTextColor = strongTextColor,
                                        secondaryTextColor = secondaryTextColor,
                                        iconRestingBg = iconRestingBg,
                                        selectedIconBg = selectedIconBg,
                                        badgeBgColor = badgeBgColor,
                                        badgeBorderColor = badgeBorderColor,
                                        primaryTextColor = primaryTextColor,
                                        onClick = { selection = MoveBoxDestinationSelection.RootZone(null) },
                                        modifier = Modifier.testTag("move_box_root_keep_unzoned_card")
                                    )
                                }
                            }

                            items(zoneNames, key = { "only_root_zone_$it" }) { zoneName ->
                                val isCurrentRoot = boxToMove.parentBoxId == null &&
                                    currentNormalizedZone?.equals(zoneName, ignoreCase = true) == true
                                val isSelected = !isCurrentRoot &&
                                    (selection as? MoveBoxDestinationSelection.RootZone)
                                        ?.zoneName?.equals(zoneName, ignoreCase = true) == true
                                val zoneEntity = zoneEntityMap[zoneName.trim().lowercase()]
                                val zoneColor = zoneEntity?.colorHex?.let { parseColorSafe(it) } ?: primaryAmber
                                val zoneIcon = IconMapper.getZoneIcon(zoneEntity?.iconKey)

                                RootZoneDestinationCard(
                                    title = if (isCurrentRoot) "Raíz de $zoneName" else "Mover a raíz de $zoneName",
                                    subtitle = if (isCurrentRoot) {
                                        "Ubicación actual · Nivel principal"
                                    } else {
                                        "Nivel principal · Conserva sus elementos"
                                    },
                                    zoneColor = zoneColor,
                                    zoneIcon = zoneIcon,
                                    isCurrentLocation = isCurrentRoot,
                                    isSelected = isSelected,
                                    cardBgColor = cardBgColor,
                                    disabledSurfaceColor = disabledSurfaceColor,
                                    borderColor = borderColor,
                                    selectedSurfaceColor = selectedSurfaceColor,
                                    selectedTitleColor = selectedTitleColor,
                                    primaryAmber = primaryAmber,
                                    onPrimaryAmber = onPrimaryAmber,
                                    strongTextColor = strongTextColor,
                                    secondaryTextColor = secondaryTextColor,
                                    iconRestingBg = iconRestingBg,
                                    selectedIconBg = selectedIconBg,
                                    badgeBgColor = badgeBgColor,
                                    badgeBorderColor = badgeBorderColor,
                                    primaryTextColor = primaryTextColor,
                                    onClick = {
                                        if (!isCurrentRoot) {
                                            selection = MoveBoxDestinationSelection.RootZone(zoneName)
                                        }
                                    },
                                    modifier = Modifier.testTag("move_box_root_zone_card_$zoneName")
                                )
                            }
                        }
                    }
                } else if (zoneSections.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(12.dp))
                            .background(cardBgColor)
                            .border(1.dp, borderColor, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Inventory2,
                                contentDescription = null,
                                tint = secondaryTextColor,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (searchQuery.isNotBlank()) {
                                    "No hay zonas o cajas que coincidan con «${searchQuery.trim()}»."
                                } else {
                                    "No se encontraron destinos disponibles"
                                },
                                fontSize = 12.sp,
                                color = secondaryTextColor
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("move_box_tree_list"),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 8.dp)
                    ) {
                    fun renderBoxNodes(nodes: List<HierarchicalBoxNode>) {
                        nodes.forEach { node ->
                            val box = node.box
                            val isSelf = box.id == boxToMove.id
                            val (isValidTarget, _) = validator(boxToMove.id, box.id)
                            val isCurrentParent = boxToMove.parentBoxId == box.id
                            val isAllowed = !isSelf && isValidTarget && !isCurrentParent
                            val isSelected = isAllowed &&
                                (selection as? MoveBoxDestinationSelection.ParentBox)?.boxId == box.id
                            val hasChildren = node.children.isNotEmpty()
                            val isExpanded = if (searchQuery.isNotBlank()) true else (expandedBoxIds[box.id] ?: true)
                            val targetBoxColor = parseColorSafe(box.colorHex)
                            val targetBoxIcon = IconMapper.getBoxIconOption(box.iconName)
                            val boxCode = formatBoxCode(box.id)
                            val indentDp = (minOf(node.depth, 5) * 14).dp
                            val directItems = directItemsByBox[box.id] ?: 0
                            val directSubboxes = directSubboxesByBox[box.id] ?: 0
                            val countsSummary = "${formatSpanishCount(directItems, "objeto", "objetos")} · ${formatSpanishCount(directSubboxes, "subcaja", "subcajas")}"

                            item(key = "move_box_node_${box.id}") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = indentDp)
                                        .then(
                                            if (node.depth > 0) {
                                                Modifier
                                                    .drawBehind {
                                                        drawLine(
                                                            color = borderColor,
                                                            start = Offset(4.dp.toPx(), 0f),
                                                            end = Offset(4.dp.toPx(), size.height),
                                                            strokeWidth = 2.dp.toPx()
                                                        )
                                                    }
                                                    .padding(start = 10.dp)
                                            } else {
                                                Modifier
                                            }
                                        )
                                ) {
                                    val containerBg = when {
                                        isSelf || !isValidTarget -> blockedBgColor
                                        isCurrentParent -> disabledSurfaceColor
                                        isSelected -> selectedSurfaceColor
                                        else -> cardBgColor
                                    }
                                    val containerBorder = when {
                                        isSelf || !isValidTarget -> blockedBorderColor
                                        isCurrentParent -> borderColor
                                        isSelected -> primaryAmber.copy(alpha = 0.50f)
                                        else -> borderColor
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = containerBg,
                                        border = BorderStroke(1.dp, containerBorder),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(
                                                if (isAllowed) {
                                                    Modifier.clickable {
                                                        selection = MoveBoxDestinationSelection.ParentBox(box.id)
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
                                                        tint = secondaryTextColor,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            } else {
                                                Spacer(modifier = Modifier.width(26.dp))
                                            }

                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(
                                                        when {
                                                            isSelf || !isValidTarget -> blockedBadgeBg
                                                            else -> targetBoxColor.copy(alpha = 0.16f)
                                                        }
                                                    )
                                                    .border(
                                                        1.dp,
                                                        when {
                                                            isSelf || !isValidTarget -> blockedBorderColor
                                                            else -> targetBoxColor.copy(alpha = 0.38f)
                                                        },
                                                        RoundedCornerShape(10.dp)
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = if (isSelf || !isValidTarget) Icons.Default.Block else targetBoxIcon.vector,
                                                    contentDescription = targetBoxIcon.label,
                                                    tint = if (isSelf || !isValidTarget) blockedAccentColor else targetBoxColor,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }

                                            Spacer(modifier = Modifier.width(10.dp))

                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    Text(
                                                        text = box.name,
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = when {
                                                            isSelf || !isValidTarget -> primaryTextColor.copy(alpha = 0.85f)
                                                            isCurrentParent -> secondaryTextColor
                                                            isSelected -> selectedTitleColor
                                                            else -> strongTextColor
                                                        },
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f, fill = false)
                                                    )
                                                    Text(
                                                        text = boxCode,
                                                        fontSize = 10.sp,
                                                        fontFamily = FontFamily.Monospace,
                                                        fontWeight = FontWeight.Bold,
                                                        color = when {
                                                            isSelf || !isValidTarget -> blockedAccentColor
                                                            isSelected -> primaryAmber
                                                            else -> secondaryTextColor
                                                        }
                                                    )
                                                }

                                                when {
                                                    isSelf -> {
                                                        Text(
                                                            text = "Esta caja no se puede mover dentro de sí misma",
                                                            fontSize = 11.sp,
                                                            color = blockedAccentColor,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    !isValidTarget -> {
                                                        Text(
                                                            text = "No permitido: subcaja descendiente (crearía un ciclo)",
                                                            fontSize = 11.sp,
                                                            color = blockedAccentColor,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    isCurrentParent -> {
                                                        Text(
                                                            text = "Ubicación actual · $countsSummary",
                                                            fontSize = 11.sp,
                                                            color = secondaryTextColor,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    else -> {
                                                        val prefix = if (node.depth > 0) "Subcaja" else "Meter como subcaja"
                                                        Text(
                                                            text = "$prefix · $countsSummary",
                                                            fontSize = 11.sp,
                                                            color = secondaryTextColor,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }

                                            Spacer(modifier = Modifier.width(8.dp))

                                            when {
                                                isSelf -> {
                                                    StatusPillBadge(
                                                        label = "Esta caja",
                                                        bg = blockedBadgeBg,
                                                        border = blockedBorderColor,
                                                        textColor = blockedAccentColor
                                                    )
                                                }
                                                !isValidTarget -> {
                                                    StatusPillBadge(
                                                        label = "Ciclo",
                                                        bg = blockedBadgeBg,
                                                        border = blockedBorderColor,
                                                        textColor = blockedAccentColor
                                                    )
                                                }
                                                isCurrentParent -> {
                                                    StatusPillBadge(
                                                        label = "Actual",
                                                        bg = badgeBgColor,
                                                        border = badgeBorderColor,
                                                        textColor = primaryTextColor
                                                    )
                                                }
                                                else -> {
                                                    RadioCircleIndicator(
                                                        selected = isSelected,
                                                        primaryAmber = primaryAmber,
                                                        onPrimaryAmber = onPrimaryAmber,
                                                        unselectedColor = borderColor
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (hasChildren && isExpanded) {
                                renderBoxNodes(node.children)
                            }
                        }
                    }

                    zoneSections.forEach { section ->
                        val sectionZone = section.zoneName
                        val sectionKey = sectionZone ?: "__unzoned__"
                        val zoneEntity = sectionZone?.let { zoneEntityMap[it.trim().lowercase()] }
                        val zoneColor = zoneEntity?.colorHex?.let { parseColorSafe(it) } ?: primaryAmber
                        val zoneIcon = IconMapper.getZoneIcon(zoneEntity?.iconKey)

                        item(key = "zone_header_$sectionKey") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                                    .testTag("move_box_zone_header_$sectionKey"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = zoneIcon,
                                        contentDescription = null,
                                        tint = zoneColor,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = (sectionZone ?: "Sin zona asignada").uppercase(),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp,
                                        color = primaryTextColor
                                    )
                                }
                                Text(
                                    text = formatSpanishCount(section.totalBoxesInZone, "caja", "cajas"),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = secondaryTextColor
                                )
                            }
                        }

                        if (sectionZone != null) {
                            item(key = "zone_root_$sectionZone") {
                                val isCurrentRoot = boxToMove.parentBoxId == null &&
                                    currentNormalizedZone?.equals(sectionZone, ignoreCase = true) == true
                                val isSelected = !isCurrentRoot &&
                                    (selection as? MoveBoxDestinationSelection.RootZone)
                                        ?.zoneName?.equals(sectionZone, ignoreCase = true) == true

                                RootZoneDestinationCard(
                                    title = if (isCurrentRoot) "Raíz de $sectionZone" else "Mover a raíz de $sectionZone",
                                    subtitle = if (isCurrentRoot) {
                                        "Ubicación actual · Nivel principal"
                                    } else {
                                        "Nivel principal · Conserva sus elementos"
                                    },
                                    zoneColor = zoneColor,
                                    zoneIcon = zoneIcon,
                                    isCurrentLocation = isCurrentRoot,
                                    isSelected = isSelected,
                                    cardBgColor = cardBgColor,
                                    disabledSurfaceColor = disabledSurfaceColor,
                                    borderColor = borderColor,
                                    selectedSurfaceColor = selectedSurfaceColor,
                                    selectedTitleColor = selectedTitleColor,
                                    primaryAmber = primaryAmber,
                                    onPrimaryAmber = onPrimaryAmber,
                                    strongTextColor = strongTextColor,
                                    secondaryTextColor = secondaryTextColor,
                                    iconRestingBg = iconRestingBg,
                                    selectedIconBg = selectedIconBg,
                                    badgeBgColor = badgeBgColor,
                                    badgeBorderColor = badgeBorderColor,
                                    primaryTextColor = primaryTextColor,
                                    onClick = {
                                        if (!isCurrentRoot) {
                                            selection = MoveBoxDestinationSelection.RootZone(sectionZone)
                                        }
                                    },
                                    modifier = Modifier.testTag("move_box_root_zone_card_$sectionZone")
                                )
                            }
                        }

                        renderBoxNodes(section.rootNodes)
                    }
                }
            }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Barra de acciones inferior (siempre accesible y con proporciones Stitch)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    enabled = !isSubmitting,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, borderColor),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = cardBgColor,
                        contentColor = primaryTextColor
                    ),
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
                            when (val sel = selection) {
                                is MoveBoxDestinationSelection.RootZone -> {
                                    onConfirm(null, sel.zoneName)
                                }
                                is MoveBoxDestinationSelection.ParentBox -> {
                                    onConfirm(sel.boxId, boxMap[sel.boxId]?.zone)
                                }
                                MoveBoxDestinationSelection.None -> Unit
                            }
                        }
                    },
                    enabled = hasValidChange && !isSubmitting && !clickConsumed,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = primaryAmber,
                        contentColor = onPrimaryAmber,
                        disabledContainerColor = disabledBtnBg,
                        disabledContentColor = disabledBtnContent
                    ),
                    modifier = Modifier
                        .weight(1.6f)
                        .height(48.dp)
                        .testTag("confirm_move_box_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.DriveFileMove,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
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

@Composable
private fun StitchFilterPillChip(
    label: String,
    selected: Boolean,
    primaryAmber: Color,
    onPrimaryAmber: Color,
    inactiveBg: Color,
    inactiveBorder: Color,
    inactiveText: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    Surface(
        shape = CircleShape,
        color = if (selected) primaryAmber else inactiveBg,
        border = if (selected) null else BorderStroke(1.dp, inactiveBorder),
        modifier = modifier
            .heightIn(min = 32.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (selected) onPrimaryAmber else inactiveText,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) onPrimaryAmber else inactiveText,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun RootZoneDestinationCard(
    title: String,
    subtitle: String,
    zoneColor: Color,
    isCurrentLocation: Boolean,
    isSelected: Boolean,
    cardBgColor: Color,
    disabledSurfaceColor: Color,
    borderColor: Color,
    selectedSurfaceColor: Color,
    selectedTitleColor: Color,
    primaryAmber: Color,
    onPrimaryAmber: Color,
    strongTextColor: Color,
    secondaryTextColor: Color,
    iconRestingBg: Color,
    selectedIconBg: Color,
    badgeBgColor: Color,
    badgeBorderColor: Color,
    primaryTextColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    zoneIcon: androidx.compose.ui.graphics.vector.ImageVector = Icons.Default.Home
) {
    val bgColor = when {
        isCurrentLocation -> disabledSurfaceColor
        isSelected -> selectedSurfaceColor
        else -> cardBgColor
    }
    val strokeColor = when {
        isCurrentLocation -> borderColor
        isSelected -> primaryAmber.copy(alpha = 0.50f)
        else -> borderColor
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = BorderStroke(1.dp, strokeColor),
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (!isCurrentLocation) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                }
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isSelected) selectedIconBg else iconRestingBg)
                    .border(
                        1.dp,
                        if (isSelected) primaryAmber.copy(alpha = 0.40f) else borderColor,
                        RoundedCornerShape(10.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = zoneIcon,
                    contentDescription = null,
                    tint = if (isSelected) primaryAmber else zoneColor,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = when {
                        isCurrentLocation -> secondaryTextColor
                        isSelected -> selectedTitleColor
                        else -> strongTextColor
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = secondaryTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (isCurrentLocation) {
                StatusPillBadge(
                    label = "Actual",
                    bg = badgeBgColor,
                    border = badgeBorderColor,
                    textColor = primaryTextColor
                )
            } else {
                RadioCircleIndicator(
                    selected = isSelected,
                    primaryAmber = primaryAmber,
                    onPrimaryAmber = onPrimaryAmber,
                    unselectedColor = borderColor
                )
            }
        }
    }
}

@Composable
private fun StatusPillBadge(
    label: String,
    bg: Color,
    border: Color,
    textColor: Color
) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, border, CircleShape)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = textColor,
            maxLines = 1
        )
    }
}

@Composable
private fun RadioCircleIndicator(
    selected: Boolean,
    primaryAmber: Color,
    onPrimaryAmber: Color,
    unselectedColor: Color
) {
    Box(
        modifier = Modifier
            .size(20.dp)
            .clip(CircleShape)
            .background(if (selected) primaryAmber else unselectedColor),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(onPrimaryAmber)
            )
        }
    }
}
