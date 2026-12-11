package com.example.presentation.components
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Button
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.BoxEntity
import com.example.data.local.entity.ItemEntity

@Composable
fun MoveBoxDialog(
    boxToMove: BoxEntity,
    allBoxes: List<BoxEntity>,
    validator: (boxId: String, targetParentId: String?) -> Pair<Boolean, String?>,
    onConfirm: (targetParentId: String?) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedParentId by remember { mutableStateOf<String?>(boxToMove.parentBoxId) }
    val sourceColor = remember(boxToMove.colorHex) { parseColorSafe(boxToMove.colorHex) }
    val sourceIconOption = remember(boxToMove.iconName) { IconMapper.getBoxIconOption(boxToMove.iconName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Mover caja",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                // Visual confirmation card of the box being moved (representative icon + semantic color)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, sourceColor.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("move_box_source_preview_${boxToMove.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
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
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = boxToMove.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = buildString {
                                    append(sourceIconOption.shortLabel)
                                    append(" · ")
                                    append(boxToMove.zone?.takeIf { it.isNotBlank() } ?: "Sin zona asignada")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Destinos disponibles:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 350.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Option 1: Move to Root (null parent)
                    item {
                        val isCurrent = boxToMove.parentBoxId == null
                        val isSelected = selectedParentId == null
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                }
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedParentId = null }
                                .testTag("move_target_root")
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
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Raíz (Mis Cajas)",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (isCurrent) {
                                        Text(
                                            text = "(Ubicación actual)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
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

                    // Option 2..N: Move to other boxes
                    items(allBoxes.filter { it.id != boxToMove.id }) { targetBox ->
                        val (isValid, errorReason) = validator(boxToMove.id, targetBox.id)
                        val isCurrent = boxToMove.parentBoxId == targetBox.id
                        val isSelected = selectedParentId == targetBox.id

                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = when {
                                    !isValid -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f)
                                    isSelected -> MaterialTheme.colorScheme.primaryContainer
                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                }
                            ),
                            border = BorderStroke(
                                1.dp,
                                when {
                                    !isValid -> MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                                    isSelected -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.outlineVariant
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (isValid) {
                                        Modifier.clickable { selectedParentId = targetBox.id }
                                    } else {
                                        Modifier
                                    }
                                )
                                .testTag("move_target_${targetBox.id}")
                        ) {
                            val targetColor = parseColorSafe(targetBox.colorHex)
                            val targetIconOption = IconMapper.getBoxIconOption(targetBox.iconName)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (!isValid) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f)
                                            else targetColor.copy(alpha = 0.18f)
                                        )
                                        .border(
                                            1.dp,
                                            if (!isValid) MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
                                            else targetColor.copy(alpha = 0.4f),
                                            RoundedCornerShape(10.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (!isValid) Icons.Default.Block else targetIconOption.vector,
                                        contentDescription = targetIconOption.label,
                                        tint = if (!isValid) MaterialTheme.colorScheme.error else targetColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = targetBox.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (isCurrent) {
                                        Text(
                                            text = "(Ubicación actual)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    } else if (!isValid && errorReason != null) {
                                        Text(
                                            text = "No permitido (crearía un ciclo)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.error
                                        )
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
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedParentId) },
                enabled = selectedParentId != boxToMove.parentBoxId,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("confirm_move_box_button")
            ) {
                Text("Mover Aquí", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoveItemDialog(
    itemToMove: ItemEntity,
    allBoxes: List<BoxEntity>,
    allZones: List<com.example.data.local.entity.ZoneEntity> = emptyList(),
    allItems: List<ItemEntity> = emptyList(),
    onConfirm: (targetBoxId: String?, targetZone: String?) -> Unit,
    onDismiss: () -> Unit
) {
    MoveItemBottomSheet(itemToMove, allBoxes, allZones, allItems, onConfirm, onDismiss)
}

private data class MoveBoxRow(val box: BoxEntity, val depth: Int, val zoneName: String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MoveItemBottomSheet(
    itemToMove: ItemEntity,
    allBoxes: List<BoxEntity>,
    allZones: List<com.example.data.local.entity.ZoneEntity>,
    allItems: List<ItemEntity>,
    onConfirm: (targetBoxId: String?, targetZone: String?) -> Unit,
    onDismiss: () -> Unit
) {
    val bg = Color(0xFF000000)
    val panel = Color(0xFF141210)
    val card = Color(0xFF1A1816)
    val selectedCard = Color(0xFF241B14)
    val border = Color(0xFF2C2622)
    val primaryText = Color(0xFFECE0DA)
    val mutedText = Color(0xFFA89F95)
    val accent = Color(0xFFFFB77C)
    val accentText = Color(0xFF2F1500)

    val boxesById = remember(allBoxes) { allBoxes.associateBy { it.id } }
    val childrenByParent = remember(allBoxes) {
        allBoxes.filter { it.parentBoxId != null }.groupBy { it.parentBoxId }
            .mapValues { entry -> entry.value.sortedWith(compareBy<BoxEntity> { it.sortOrder }.thenBy { it.name.lowercase() }) }
    }
    fun zoneForBox(box: BoxEntity): String {
        var current: BoxEntity? = box
        val visited = mutableSetOf<String>()
        while (current != null && visited.add(current.id)) {
            current.zone?.trim()?.takeIf { it.isNotBlank() }?.let { return it }
            current = current.parentBoxId?.let { boxesById[it] }
        }
        return "Sin zona asignada"
    }
    fun boxPath(box: BoxEntity): String {
        val path = mutableListOf<String>()
        var current: BoxEntity? = box
        val visited = mutableSetOf<String>()
        while (current != null && visited.add(current.id)) {
            path.add(current.name)
            current = current.parentBoxId?.let { boxesById[it] }
        }
        return path.asReversed().joinToString(" › ")
    }

    val zoneNames = remember(allZones, allBoxes) {
        buildList {
            allZones.sortedBy { it.sortOrder }.forEach { zone ->
                if (zone.name.isNotBlank() && none { it.equals(zone.name, true) }) add(zone.name)
            }
            allBoxes.forEach { box ->
                val name = box.zone?.trim().orEmpty()
                if (name.isNotBlank() && none { it.equals(name, true) }) add(name)
            }
        }
    }
    var searchQuery by remember { mutableStateOf("") }
    var selectedZoneFilter by remember { mutableStateOf("all") }
    var selectedBoxId by remember(itemToMove.id) { mutableStateOf(itemToMove.boxId) }
    var moveLooseToZone by remember(itemToMove.id) { mutableStateOf(itemToMove.boxId == null) }
    var selectedZone by remember(itemToMove.id, zoneNames) {
        mutableStateOf(itemToMove.zone?.takeIf { it.isNotBlank() } ?: zoneNames.firstOrNull())
    }
    val itemCounts = remember(allItems) { allItems.filter { it.boxId != null }.groupingBy { it.boxId }.eachCount() }
    val roots = remember(allBoxes) {
        allBoxes.filter { it.parentBoxId == null || it.parentBoxId !in boxesById }
            .sortedWith(compareBy<BoxEntity> { it.sortOrder }.thenBy { it.name.lowercase() })
    }
    val groupedRows = remember(roots, childrenByParent, searchQuery, selectedZoneFilter, allZones) {
        val query = searchQuery.trim().lowercase()
        val groups = linkedMapOf<String, MutableList<MoveBoxRow>>()
        fun addTree(box: BoxEntity, depth: Int, zone: String, output: MutableList<MoveBoxRow>): Boolean {
            val descendants = childrenByParent[box.id].orEmpty()
            val childMatches = descendants.map { addTree(it, depth + 1, zone, output) }.any { it }
            val matches = query.isBlank() ||
                box.name.lowercase().contains(query) ||
                formatBoxCode(box.id).lowercase().contains(query) ||
                (box.description?.lowercase()?.contains(query) == true) ||
                zone.lowercase().contains(query)
            if (matches || childMatches) output.add(output.size - if (childMatches) descendants.size else 0, MoveBoxRow(box, depth, zone))
            return matches || childMatches
        }
        roots.forEach { root ->
            val zone = zoneForBox(root)
            if (selectedZoneFilter != "all" && !zone.equals(selectedZoneFilter, true)) return@forEach
            val rows = mutableListOf<MoveBoxRow>()
            addTree(root, 0, zone, rows)
            if (rows.isNotEmpty()) groups.getOrPut(zone) { mutableListOf() }.addAll(rows)
        }
        groups
    }

    val selectedBox = selectedBoxId?.let { boxesById[it] }
    val destinationZone = if (moveLooseToZone) selectedZone else selectedBox?.let { zoneForBox(it) }
    val hasChanged = if (moveLooseToZone) {
        itemToMove.boxId != null || !selectedZone.equals(itemToMove.zone, true)
    } else selectedBoxId != null && selectedBoxId != itemToMove.boxId
    val sourceBox = itemToMove.boxId?.let { boxesById[it] }
    val sourcePath = sourceBox?.let { boxPath(it) } ?: (itemToMove.zone ?: "Sin ubicación")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = panel,
        scrimColor = bg.copy(alpha = 0.82f),
        dragHandle = {
            Box(Modifier.padding(top = 12.dp, bottom = 8.dp).size(40.dp, 4.dp)
                .clip(RoundedCornerShape(50)).background(Color(0xFF3A332E)))
        },
        modifier = Modifier.testTag("move_item_bottom_sheet")
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 20.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f)) {
                    Text("Cambiar de Caja", color = accent, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(3.dp))
                    Text("Localiza por zona, icono de caja o subcaja", color = mutedText, fontSize = 12.sp)
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(36.dp).clip(RoundedCornerShape(12.dp))
                        .background(card).border(1.dp, border, RoundedCornerShape(12.dp))
                        .testTag("close_move_item_sheet")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Cerrar selector", tint = primaryText)
                }
            }
            Spacer(Modifier.height(12.dp))
            Surface(color = card, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, border), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(Modifier.size(40.dp), shape = RoundedCornerShape(9.dp), color = selectedCard, border = BorderStroke(1.dp, border)) {
                            if (!itemToMove.primaryPhotoUri.isNullOrBlank()) {
                                coil.compose.AsyncImage(
                                    model = itemToMove.primaryPhotoUri,
                                    contentDescription = itemToMove.name,
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Inventory2, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                                }
                            }
                        }
                        Column(Modifier.weight(1f)) {
                            Text(itemToMove.name, color = primaryText, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("Actual: " + sourcePath, color = mutedText, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(selectedCard)
                            .border(1.dp, accent.copy(alpha = 0.3f), RoundedCornerShape(8.dp)).padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(7.dp))
                        val destinationLabel = when {
                            moveLooseToZone -> selectedZone?.let { "Destino: " + it + " · Sin caja" } ?: "Selecciona una zona"
                            selectedBox != null -> "Destino: " + (destinationZone ?: "Sin zona") + " › " + boxPath(selectedBox)
                            else -> "Selecciona un destino"
                        }
                        Text(destinationLabel, color = Color(0xFFFFDCC1), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Surface(color = card, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, border), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(horizontal = 12.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Search, contentDescription = null, tint = mutedText, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = primaryText, fontSize = 12.sp),
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(accent),
                        modifier = Modifier.weight(1f).padding(vertical = 12.dp),
                        decorationBox = { inner ->
                            Box {
                                if (searchQuery.isEmpty()) Text("Buscar caja, subcaja o código...", color = mutedText, fontSize = 12.sp)
                                inner()
                            }
                        }
                    )
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Limpiar búsqueda", tint = mutedText, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
            Spacer(Modifier.height(9.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), contentPadding = PaddingValues(end = 4.dp)) {
                item { MoveZoneChip("Todas las zonas", selectedZoneFilter == "all") { selectedZoneFilter = "all" } }
                items(zoneNames, key = { it.lowercase() }) { zone ->
                    MoveZoneChip(zone, selectedZoneFilter.equals(zone, true)) { selectedZoneFilter = zone }
                }
            }
            Spacer(Modifier.height(10.dp))
            Surface(
                color = if (moveLooseToZone) selectedCard else card,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, if (moveLooseToZone) accent.copy(alpha = 0.65f) else border),
                modifier = Modifier.fillMaxWidth().clickable {
                    moveLooseToZone = true
                    selectedBoxId = null
                    if (selectedZone == null) selectedZone = zoneNames.firstOrNull()
                }.testTag("move_item_no_box_option")
            ) {
                Row(Modifier.padding(11.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Home, contentDescription = null, tint = if (moveLooseToZone) accent else mutedText, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Sin caja (directo en la zona)", color = primaryText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text(selectedZone?.let { "Zona: " + it } ?: "Elige una zona", color = mutedText, fontSize = 10.sp)
                    }
                    if (moveLooseToZone) Icon(Icons.Default.Check, contentDescription = "Seleccionado", tint = accent)
                }
            }
            if (moveLooseToZone) {
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(zoneNames, key = { "loose_" + it.lowercase() }) { zone ->
                        MoveZoneChip(zone, selectedZone.equals(zone, true)) { selectedZone = zone }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 330.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                groupedRows.forEach { (zoneName, rows) ->
                    item(key = "zone_" + zoneName.lowercase()) {
                        val zoneEntity = allZones.firstOrNull { it.name.equals(zoneName, true) }
                        Row(Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                IconMapper.getZoneIconOption(zoneEntity?.iconKey).vector,
                                contentDescription = null,
                                tint = zoneEntity?.colorHex?.let { parseColorSafe(it) } ?: accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(7.dp))
                            Text(zoneName.uppercase(), color = primaryText, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                            Spacer(Modifier.weight(1f))
                            val rootCount = rows.count { it.depth == 0 }
                            Text(rootCount.toString() + if (rootCount == 1) " caja" else " cajas", color = mutedText, fontSize = 10.sp)
                        }
                    }
                    items(rows, key = { "box_" + it.box.id }) { row ->
                        val box = row.box
                        val isCurrent = itemToMove.boxId == box.id
                        val isSelected = !moveLooseToZone && selectedBoxId == box.id
                        val boxColor = parseColorSafe(box.colorHex)
                        val iconOption = IconMapper.getBoxIconOption(box.iconName)
                        val itemCount = itemCounts[box.id] ?: 0
                        Surface(
                            color = when { isCurrent -> panel; isSelected -> selectedCard; else -> card },
                            shape = RoundedCornerShape(11.dp),
                            border = BorderStroke(1.dp, if (isSelected) accent.copy(alpha = 0.6f) else border),
                            modifier = Modifier.fillMaxWidth().padding(start = (row.depth * 16).dp)
                                .then(if (isCurrent) Modifier else Modifier.clickable {
                                    moveLooseToZone = false
                                    selectedBoxId = box.id
                                }).testTag("move_item_target_" + box.id)
                        ) {
                            Row(Modifier.padding(horizontal = 9.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Surface(Modifier.size(36.dp), shape = RoundedCornerShape(10.dp), color = boxColor.copy(alpha = 0.14f), border = BorderStroke(1.dp, boxColor.copy(alpha = 0.35f))) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(if (row.depth > 0) Icons.Default.FolderOpen else iconOption.vector, contentDescription = iconOption.label, tint = boxColor, modifier = Modifier.size(19.dp))
                                    }
                                }
                                Spacer(Modifier.width(9.dp))
                                Column(Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(box.name, color = if (isCurrent) mutedText else primaryText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Spacer(Modifier.width(6.dp))
                                        Text(formatBoxCode(box.id), color = if (isSelected) accent else mutedText, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    }
                                    val childCount = childrenByParent[box.id].orEmpty().size
                                    val subtitle = when {
                                        isCurrent -> "Ubicación actual"
                                        !box.description.isNullOrBlank() -> box.description
                                        childCount > 0 -> childCount.toString() + " subcajas"
                                        itemCount > 0 -> itemCount.toString() + if (itemCount == 1) " objeto" else " objetos"
                                        else -> row.zoneName
                                    }
                                    Text(subtitle.orEmpty(), color = mutedText, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                when {
                                    isCurrent -> Surface(color = selectedCard, shape = RoundedCornerShape(50), border = BorderStroke(1.dp, border)) {
                                        Text("Actual", color = mutedText, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                    }
                                    isSelected -> Icon(Icons.Default.CheckCircle, contentDescription = "Seleccionado", tint = accent, modifier = Modifier.size(19.dp))
                                    else -> Box(Modifier.size(18.dp).border(1.dp, border, RoundedCornerShape(50)))
                                }
                            }
                        }
                    }
                }
                if (groupedRows.isEmpty()) {
                    item {
                        Surface(color = card, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, border), modifier = Modifier.fillMaxWidth()) {
                            Text(
                                if (searchQuery.isNotBlank()) "No hay cajas que coincidan con «" + searchQuery + "»." else "No hay cajas disponibles en esta zona.",
                                color = mutedText, fontSize = 12.sp, modifier = Modifier.padding(18.dp)
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("cancel_move_item_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, border),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = primaryText)
                ) { Text("Cancelar", fontWeight = FontWeight.SemiBold, fontSize = 13.sp) }
                Button(
                    onClick = {
                        if (moveLooseToZone) onConfirm(null, selectedZone)
                        else selectedBox?.let { onConfirm(it.id, destinationZone) }
                    },
                    enabled = hasChanged && (!moveLooseToZone || !selectedZone.isNullOrBlank()) && (moveLooseToZone || selectedBox != null),
                    modifier = Modifier.weight(1.6f).height(48.dp).testTag("confirm_move_item_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent, contentColor = accentText,
                        disabledContainerColor = accent.copy(alpha = 0.25f), disabledContentColor = mutedText
                    )
                ) {
                    Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Confirmar Traslado", fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun MoveZoneChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val accent = Color(0xFFFFB77C)
    val text = Color(0xFFECE0DA)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) accent else Color(0xFF1A1816),
        border = if (selected) null else BorderStroke(1.dp, Color(0xFF2C2622))
    ) {
        Text(
            label,
            color = if (selected) Color(0xFF2F1500) else text,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            maxLines = 1
        )
    }
}
