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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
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
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.local.entity.BoxEntity
import com.example.data.local.entity.ItemEntity
import com.example.data.local.entity.ZoneEntity
import com.example.domain.usecase.MoveBoxUseCase

data class HierarchicalBoxNode(
    val box: BoxEntity,
    val children: List<HierarchicalBoxNode>,
    val depth: Int
)

private data class MoveItemZoneSection(
    val zoneName: String?,
    val rootNodes: List<HierarchicalBoxNode>,
    val totalBoxesInZone: Int
)

private fun formatItemCountLabel(count: Int, singular: String, plural: String): String {
    return "$count ${if (count == 1) singular else plural}"
}

@OptIn(ExperimentalMaterial3Api::class)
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

    // Shared AMOLED palette tokens matching MoveBoxSheet and Stitch reference
    val sheetBgColor = if (isDarkTheme) Color(0xFF141210) else MaterialTheme.colorScheme.surface
    val cardBgColor = if (isDarkTheme) Color(0xFF1A1816) else MaterialTheme.colorScheme.surfaceVariant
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
    val disabledBtnBg = if (isDarkTheme) Color(0xFF26211D) else MaterialTheme.colorScheme.surfaceVariant
    val disabledBtnContent = if (isDarkTheme) Color(0xFF7D746B) else MaterialTheme.colorScheme.onSurfaceVariant

    var searchQuery by remember(itemToMove.id) { mutableStateOf("") }
    var selectedZoneFilter by remember(itemToMove.id) { mutableStateOf<String?>(null) }
    var selectedBoxId by remember(itemToMove.id) { mutableStateOf(itemToMove.boxId) }
    var moveLooseToZone by remember(itemToMove.id) { mutableStateOf(itemToMove.boxId == null) }
    var selectedZoneForLoose by remember(itemToMove.id) {
        mutableStateOf(
            MoveBoxUseCase.sanitizeZone(itemToMove.zone)
                ?: allZones.firstOrNull()?.name?.let { MoveBoxUseCase.sanitizeZone(it) }
        )
    }
    var clickConsumed by remember(itemToMove.id) { mutableStateOf(false) }

    LaunchedEffect(selectedBoxId, moveLooseToZone, selectedZoneForLoose) {
        clickConsumed = false
    }

    val expandedBoxIds = remember(itemToMove.id) { mutableStateMapOf<String, Boolean>() }

    val zoneNames = remember(allZones, allBoxes, itemToMove.zone) {
        val list = mutableListOf<String>()
        val seen = mutableSetOf<String>()
        allZones.forEach { z ->
            val clean = MoveBoxUseCase.sanitizeZone(z.name)
            if (clean != null && seen.add(clean.lowercase())) list.add(clean)
        }
        (allBoxes.mapNotNull { it.zone } + listOfNotNull(itemToMove.zone)).forEach { z ->
            val clean = MoveBoxUseCase.sanitizeZone(z)
            if (clean != null && seen.add(clean.lowercase())) list.add(clean)
        }
        list
    }

    val zoneEntityMap = remember(allZones) {
        allZones.associateBy { it.name.trim().lowercase() }
    }

    val boxMap = remember(allBoxes) { allBoxes.associateBy { it.id } }

    val directSubboxesByBox = remember(allBoxes) {
        allBoxes.mapNotNull { it.parentBoxId }.groupingBy { it }.eachCount()
    }

    val currentLocationText = remember(itemToMove.boxId, itemToMove.zone, boxMap) {
        val bId = itemToMove.boxId
        if (bId != null) {
            val box = boxMap[bId]
            val boxName = box?.name ?: "Caja"
            val boxCode = formatBoxCode(bId)
            val zoneLabel = MoveBoxUseCase.sanitizeZone(box?.zone) ?: MoveBoxUseCase.sanitizeZone(itemToMove.zone)
            val ancestors = mutableListOf<String>()
            var cursor = box?.parentBoxId
            val visited = HashSet<String>()
            while (cursor != null && visited.add(cursor)) {
                val parent = boxMap[cursor] ?: break
                ancestors.add(0, parent.name)
                cursor = parent.parentBoxId
            }
            val boxSegment = "$boxName ($boxCode)"
            val hierarchy = if (ancestors.isEmpty()) boxSegment else "${ancestors.joinToString(" › ")} › $boxSegment"
            if (zoneLabel != null) "$zoneLabel › $hierarchy" else hierarchy
        } else {
            val z = MoveBoxUseCase.sanitizeZone(itemToMove.zone)
            if (z != null) "$z · Sin caja" else "Sin caja (Suelto)"
        }
    }

    val hasChanged = remember(moveLooseToZone, selectedBoxId, selectedZoneForLoose, itemToMove) {
        if (moveLooseToZone) {
            itemToMove.boxId != null || selectedZoneForLoose != itemToMove.zone
        } else {
            selectedBoxId != null && selectedBoxId != itemToMove.boxId
        }
    }

    val selectedDestinationText = remember(
        moveLooseToZone,
        selectedBoxId,
        selectedZoneForLoose,
        hasChanged,
        boxMap
    ) {
        if (!hasChanged) {
            "Selecciona un destino nuevo"
        } else if (moveLooseToZone) {
            val z = MoveBoxUseCase.sanitizeZone(selectedZoneForLoose) ?: "Sin zona"
            "Destino: $z (Sin caja)"
        } else {
            val bId = selectedBoxId
            val box = bId?.let { boxMap[it] }
            if (box != null) {
                val zoneLabel = MoveBoxUseCase.sanitizeZone(box.zone)
                val ancestors = mutableListOf<String>()
                var cursor = box.parentBoxId
                val visited = HashSet<String>()
                while (cursor != null && visited.add(cursor)) {
                    val parent = boxMap[cursor] ?: break
                    ancestors.add(0, parent.name)
                    cursor = parent.parentBoxId
                }
                val path = (listOfNotNull(zoneLabel) + ancestors + "${box.name} (${formatBoxCode(box.id)})")
                    .joinToString(" › ")
                "Destino: $path"
            } else {
                "Selecciona un destino nuevo"
            }
        }
    }

    val filteredZonesForLoose by remember(zoneNames, searchQuery) {
        derivedStateOf {
            val query = searchQuery.trim().lowercase()
            if (query.isEmpty()) zoneNames else zoneNames.filter { it.lowercase().contains(query) }
        }
    }

    val zoneSections by remember(allBoxes, zoneNames, searchQuery, selectedZoneFilter, boxMap) {
        derivedStateOf {
            val query = searchQuery.trim().lowercase()
            val zoneFilter = selectedZoneFilter?.trim()?.lowercase()

            val matchingBoxes = allBoxes.filter { box ->
                val cleanZone = MoveBoxUseCase.sanitizeZone(box.zone)
                val matchesZone = zoneFilter == null || (cleanZone?.lowercase() == zoneFilter)
                val matchesQuery = query.isEmpty() ||
                    box.name.lowercase().contains(query) ||
                    formatBoxCode(box.id).lowercase().contains(query) ||
                    box.id.lowercase().contains(query) ||
                    (cleanZone?.lowercase()?.contains(query) == true) ||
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

            val sections = mutableListOf<MoveItemZoneSection>()
            val visibleZoneNames = zoneNames.filter { z ->
                zoneFilter == null || z.lowercase() == zoneFilter
            }

            visibleZoneNames.forEach { zoneName ->
                val zKey = zoneName.lowercase()
                val zoneNodes = nodesByZoneKey[zKey].orEmpty()
                if (zoneNodes.isNotEmpty()) {
                    sections.add(
                        MoveItemZoneSection(
                            zoneName = zoneName,
                            rootNodes = zoneNodes,
                            totalBoxesInZone = totalBoxesCountByZoneKey[zKey] ?: 0
                        )
                    )
                }
            }

            val unzonedNodes = nodesByZoneKey[null].orEmpty()
            if (zoneFilter == null && unzonedNodes.isNotEmpty()) {
                sections.add(
                    MoveItemZoneSection(
                        zoneName = null,
                        rootNodes = unzonedNodes,
                        totalBoxesInZone = totalBoxesCountByZoneKey[null] ?: 0
                    )
                )
            }

            sections
        }
    }

    val validPhotoUri = remember(itemToMove.primaryPhotoUri) {
        itemToMove.primaryPhotoUri?.trim()
            ?.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
    }
    var photoLoadFailed by remember(validPhotoUri) { mutableStateOf(false) }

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
            .testTag("move_item_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .padding(horizontal = 16.dp, vertical = 2.dp)
                .navigationBarsPadding()
                .imePadding()
                .testTag("move_item_sheet_content")
        ) {
            // A. Cabecera Stitch AMOLED
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Cambiar de Caja",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryAmber,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Localiza por zona, caja o subcaja",
                        fontSize = 12.sp,
                        color = secondaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_move_sheet_btn")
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

            // B. Tarjeta de objeto y ubicación (Actual -> Destino)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cardBgColor,
                border = BorderStroke(1.dp, borderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("move_item_location_summary_card")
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
                                .background(selectedSurfaceColor)
                                .border(1.dp, borderColor, RoundedCornerShape(12.dp))
                                .testTag("move_item_source_thumb"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (validPhotoUri != null && !photoLoadFailed) {
                                AsyncImage(
                                    model = resolveCoilModel(validPhotoUri),
                                    contentDescription = itemToMove.name,
                                    contentScale = ContentScale.Crop,
                                    onError = { photoLoadFailed = true },
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Inventory2,
                                    contentDescription = itemToMove.name,
                                    tint = primaryAmber,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = itemToMove.name,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = strongTextColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Actual: $currentLocationText",
                                fontSize = 11.sp,
                                color = secondaryTextColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Previsualización del destino seleccionado
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(selectedSurfaceColor)
                            .border(1.dp, primaryAmber.copy(alpha = 0.30f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("move_item_destination_preview")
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

            // C. Buscador AMOLED
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        text = if (moveLooseToZone) {
                            "Buscar zona destino..."
                        } else {
                            "Buscar caja, subcaja o código..."
                        },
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
                            modifier = Modifier.testTag("move_item_clear_search_btn")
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
                    .testTag("move_item_search_input")
            )

            Spacer(modifier = Modifier.height(4.dp))

            // D. Filtros horizontales de zona (con touch target >= 48dp)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                contentPadding = PaddingValues(end = 4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("move_item_zone_chips_row")
            ) {
                item(key = "chip_no_box") {
                    ItemFilterPillChip(
                        label = "Sin caja (Zona)",
                        selected = moveLooseToZone,
                        leadingIcon = Icons.Default.Home,
                        primaryAmber = primaryAmber,
                        onPrimaryAmber = onPrimaryAmber,
                        inactiveBg = cardBgColor,
                        inactiveBorder = borderColor,
                        inactiveText = secondaryTextColor,
                        onClick = {
                            moveLooseToZone = true
                            selectedBoxId = null
                        },
                        modifier = Modifier.testTag("move_item_chip_no_box")
                    )
                }

                item(key = "chip_all") {
                    ItemFilterPillChip(
                        label = "Todas",
                        selected = !moveLooseToZone && selectedZoneFilter == null,
                        primaryAmber = primaryAmber,
                        onPrimaryAmber = onPrimaryAmber,
                        inactiveBg = cardBgColor,
                        inactiveBorder = borderColor,
                        inactiveText = secondaryTextColor,
                        onClick = {
                            moveLooseToZone = false
                            selectedZoneFilter = null
                        },
                        modifier = Modifier.testTag("move_item_chip_zone_all")
                    )
                }

                items(zoneNames, key = { "chip_zone_$it" }) { zoneName ->
                    val isZoneSelected = !moveLooseToZone &&
                        selectedZoneFilter?.equals(zoneName, ignoreCase = true) == true
                    ItemFilterPillChip(
                        label = zoneName,
                        selected = isZoneSelected,
                        primaryAmber = primaryAmber,
                        onPrimaryAmber = onPrimaryAmber,
                        inactiveBg = cardBgColor,
                        inactiveBorder = borderColor,
                        inactiveText = secondaryTextColor,
                        onClick = {
                            moveLooseToZone = false
                            selectedZoneFilter = if (isZoneSelected) null else zoneName
                        },
                        modifier = Modifier.testTag("move_item_chip_zone_$zoneName")
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // E. Explorador de cajas / zonas: ocupa dinámicamente todo el espacio vertical restante
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("move_item_explorer_container")
            ) {
                if (moveLooseToZone) {
                    if (filteredZonesForLoose.isEmpty()) {
                        EmptyExplorerStateCard(
                            message = if (searchQuery.isNotBlank()) {
                                "No hay zonas que coincidan con «${searchQuery.trim()}»."
                            } else {
                                "No hay zonas registradas todavía"
                            },
                            cardBgColor = cardBgColor,
                            borderColor = borderColor,
                            secondaryTextColor = secondaryTextColor
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("move_item_zone_list"),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(bottom = 8.dp)
                        ) {
                            item(key = "loose_zone_header") {
                                Text(
                                    text = "SELECCIONA LA ZONA DE DESTINO",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                    color = primaryTextColor,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }

                            items(filteredZonesForLoose, key = { "loose_zone_$it" }) { zoneName ->
                                val isCurrentLoose = itemToMove.boxId == null &&
                                    MoveBoxUseCase.sanitizeZone(itemToMove.zone)
                                        ?.equals(zoneName, ignoreCase = true) == true
                                val isSelected = !isCurrentLoose &&
                                    selectedZoneForLoose?.equals(zoneName, ignoreCase = true) == true
                                val zoneEntity = zoneEntityMap[zoneName.trim().lowercase()]
                                val zoneColor = zoneEntity?.colorHex?.let { parseColorSafe(it) } ?: primaryAmber
                                val zoneIcon = IconMapper.getZoneIcon(zoneEntity?.iconKey)

                                LooseZoneOptionCard(
                                    zoneName = zoneName,
                                    subtitle = if (isCurrentLoose) {
                                        "Ubicación actual · Sin caja"
                                    } else {
                                        "Directo en la zona (sin asignar caja)"
                                    },
                                    zoneIcon = zoneIcon,
                                    zoneColor = zoneColor,
                                    isCurrentLocation = isCurrentLoose,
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
                                        if (!isCurrentLoose) {
                                            selectedZoneForLoose = zoneName
                                        }
                                    },
                                    modifier = Modifier.testTag("move_item_zone_card_$zoneName")
                                )
                            }
                        }
                    }
                } else if (zoneSections.isEmpty()) {
                    EmptyExplorerStateCard(
                        message = if (searchQuery.isNotBlank()) {
                            "No hay cajas que coincidan con «${searchQuery.trim()}»."
                        } else {
                            "No se encontraron cajas con esos criterios"
                        },
                        cardBgColor = cardBgColor,
                        borderColor = borderColor,
                        secondaryTextColor = secondaryTextColor
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("move_item_tree_list"),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 8.dp)
                    ) {
                        fun renderBoxNodes(nodes: List<HierarchicalBoxNode>) {
                            nodes.forEach { node ->
                                val box = node.box
                                val isCurrent = itemToMove.boxId == box.id
                                val isSelected = !isCurrent && !moveLooseToZone && selectedBoxId == box.id
                                val hasChildren = node.children.isNotEmpty()
                                val isExpanded = if (searchQuery.isNotBlank()) true else (expandedBoxIds[box.id] ?: true)
                                val targetBoxColor = parseColorSafe(box.colorHex)
                                val targetBoxIcon = IconMapper.getBoxIconOption(box.iconName)
                                val boxCode = formatBoxCode(box.id)
                                val indentDp = (minOf(node.depth, 5) * 14).dp
                                val directSubboxes = directSubboxesByBox[box.id] ?: 0
                                val boxZoneLabel = MoveBoxUseCase.sanitizeZone(box.zone) ?: "Sin zona"
                                val metaSubtitle = buildString {
                                    if (isCurrent) {
                                        append("Ubicación actual del objeto")
                                    } else {
                                        append(boxZoneLabel)
                                        if (directSubboxes > 0) {
                                            append(" · ")
                                            append(formatItemCountLabel(directSubboxes, "subcaja", "subcajas"))
                                        } else if (node.depth > 0) {
                                            append(" · Subcaja")
                                        }
                                    }
                                }

                                item(key = "move_node_${box.id}") {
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
                                            isCurrent -> disabledSurfaceColor
                                            isSelected -> selectedSurfaceColor
                                            else -> cardBgColor
                                        }
                                        val containerBorder = when {
                                            isCurrent -> borderColor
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
                                                    if (!isCurrent) {
                                                        Modifier.clickable {
                                                            moveLooseToZone = false
                                                            selectedBoxId = box.id
                                                        }
                                                    } else {
                                                        Modifier
                                                    }
                                                )
                                                .testTag("move_item_target_${box.id}")
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                if (hasChildren) {
                                                    IconButton(
                                                        onClick = { expandedBoxIds[box.id] = !isExpanded },
                                                        modifier = Modifier.testTag("move_item_expand_${box.id}")
                                                    ) {
                                                        Icon(
                                                            imageVector = if (isExpanded) Icons.Default.ExpandMore else Icons.Default.ChevronRight,
                                                            contentDescription = if (isExpanded) "Contraer subcajas" else "Expandir subcajas",
                                                            tint = secondaryTextColor,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                } else {
                                                    Spacer(modifier = Modifier.width(12.dp))
                                                }

                                                Box(
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(targetBoxColor.copy(alpha = 0.16f))
                                                        .border(
                                                            1.dp,
                                                            targetBoxColor.copy(alpha = 0.38f),
                                                            RoundedCornerShape(10.dp)
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = targetBoxIcon.vector,
                                                        contentDescription = targetBoxIcon.label,
                                                        tint = targetBoxColor,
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
                                                                isCurrent -> secondaryTextColor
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
                                                            color = if (isSelected) primaryAmber else secondaryTextColor
                                                        )
                                                    }
                                                    Text(
                                                        text = metaSubtitle,
                                                        fontSize = 11.sp,
                                                        color = if (isCurrent) primaryAmber.copy(alpha = 0.85f) else secondaryTextColor,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }

                                                Spacer(modifier = Modifier.width(8.dp))

                                                if (isCurrent) {
                                                    ItemStatusPillBadge(
                                                        label = "Actual",
                                                        bg = badgeBgColor,
                                                        border = badgeBorderColor,
                                                        textColor = primaryTextColor
                                                    )
                                                } else {
                                                    ItemSelectionCheckCircle(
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

                            item(key = "item_zone_header_$sectionKey") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                        .testTag("move_item_zone_header_$sectionKey"),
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
                                        text = formatItemCountLabel(section.totalBoxesInZone, "caja", "cajas"),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = secondaryTextColor
                                    )
                                }
                            }

                            renderBoxNodes(section.rootNodes)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // F. Acciones inferiores fijas fuera de la lista desplazable
            val canConfirm = hasChanged &&
                (!moveLooseToZone || !selectedZoneForLoose.isNullOrBlank()) &&
                !clickConsumed

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, borderColor),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = cardBgColor,
                        contentColor = primaryTextColor
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("move_item_cancel_btn")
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
                        if (canConfirm) {
                            clickConsumed = true
                            if (moveLooseToZone) {
                                onConfirm(null, selectedZoneForLoose)
                            } else {
                                val destBox = boxMap[selectedBoxId]
                                onConfirm(selectedBoxId, destBox?.zone)
                            }
                        }
                    },
                    enabled = hasChanged && (!moveLooseToZone || !selectedZoneForLoose.isNullOrBlank()) && !clickConsumed,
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
                        .testTag("confirm_move_item_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.SwapHoriz,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Confirmar Traslado",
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
private fun ItemFilterPillChip(
    label: String,
    selected: Boolean,
    primaryAmber: Color,
    onPrimaryAmber: Color,
    inactiveBg: Color,
    inactiveBorder: Color,
    inactiveText: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = if (selected) primaryAmber else inactiveBg,
            border = if (selected) null else BorderStroke(1.dp, inactiveBorder),
            modifier = Modifier.heightIn(min = 34.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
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
}

@Composable
private fun LooseZoneOptionCard(
    zoneName: String,
    subtitle: String,
    zoneIcon: ImageVector,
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
    modifier: Modifier = Modifier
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
                .padding(horizontal = 10.dp, vertical = 10.dp),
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
                    text = zoneName,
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
                ItemStatusPillBadge(
                    label = "Actual",
                    bg = badgeBgColor,
                    border = badgeBorderColor,
                    textColor = primaryTextColor
                )
            } else {
                ItemSelectionCheckCircle(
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
private fun EmptyExplorerStateCard(
    message: String,
    cardBgColor: Color,
    borderColor: Color,
    secondaryTextColor: Color
) {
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
                text = message,
                fontSize = 12.sp,
                color = secondaryTextColor
            )
        }
    }
}

@Composable
private fun ItemStatusPillBadge(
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
private fun ItemSelectionCheckCircle(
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
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "Seleccionado",
                tint = onPrimaryAmber,
                modifier = Modifier.size(13.dp)
            )
        }
    }
}
