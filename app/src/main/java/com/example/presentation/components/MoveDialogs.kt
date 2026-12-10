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

@Composable
fun MoveItemDialog(
    itemToMove: ItemEntity,
    allBoxes: List<BoxEntity>,
    allZones: List<com.example.data.local.entity.ZoneEntity> = emptyList(),
    onConfirm: (targetBoxId: String?, targetZone: String?) -> Unit,
    onDismiss: () -> Unit
) {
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

    var selectedBoxId by remember { mutableStateOf(itemToMove.boxId) }
    var moveLooseToZone by remember { mutableStateOf(itemToMove.boxId == null) }
    var selectedZone by remember {
        mutableStateOf(
            itemToMove.zone?.takeIf { it.isNotBlank() } ?: zoneNames.firstOrNull()
        )
    }

    val hasChanged = if (moveLooseToZone) {
        itemToMove.boxId != null || selectedZone != itemToMove.zone
    } else {
        selectedBoxId != null && selectedBoxId != itemToMove.boxId
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Column {
                Text(
                    text = "Mover objeto",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Elige una caja o déjalo directo en una zona para «${itemToMove.name}»",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Direct-to-zone (Sin caja) option card
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (moveLooseToZone) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        }
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (moveLooseToZone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .clickable {
                            moveLooseToZone = true
                            selectedBoxId = null
                            if (selectedZone == null) selectedZone = zoneNames.firstOrNull()
                        }
                        .testTag("move_item_no_box_option")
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
                            tint = if (moveLooseToZone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Sin caja (directo en la zona)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (moveLooseToZone) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = selectedZone?.let { "Zona: $it" } ?: "Elige una zona debajo",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (moveLooseToZone) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Seleccionado",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                if (moveLooseToZone && zoneNames.isNotEmpty()) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(zoneNames) { zoneName ->
                            val isSelected = selectedZone?.equals(zoneName, ignoreCase = true) == true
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
                                    .clickable { selectedZone = zoneName }
                                    .testTag("move_item_zone_$zoneName")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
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
                                            contentDescription = "Seleccionado",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(allBoxes) { box ->
                            val isCurrent = itemToMove.boxId == box.id
                            val isSelected = !moveLooseToZone && selectedBoxId == box.id
                            val targetBoxColor = parseColorSafe(box.colorHex)
                            val targetBoxIcon = IconMapper.getBoxIconOption(box.iconName)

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
                                    .clickable {
                                        moveLooseToZone = false
                                        selectedBoxId = box.id
                                    }
                                    .testTag("move_item_target_${box.id}")
                            ) {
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
                                            .background(targetBoxColor.copy(alpha = 0.18f))
                                            .border(1.dp, targetBoxColor.copy(alpha = 0.4f), RoundedCornerShape(10.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = targetBoxIcon.vector,
                                            contentDescription = targetBoxIcon.label,
                                            tint = targetBoxColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${formatBoxCode(box.id)} · ${box.name}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                        )
                                        if (isCurrent) {
                                            Text(
                                                text = "(Caja actual)",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        } else {
                                            val subtitle = box.zone?.takeIf { it.isNotBlank() } ?: box.description
                                            if (!subtitle.isNullOrBlank()) {
                                                Text(
                                                    text = subtitle,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (moveLooseToZone) {
                        onConfirm(null, selectedZone)
                    } else {
                        val destBox = allBoxes.find { it.id == selectedBoxId }
                        onConfirm(selectedBoxId, destBox?.zone)
                    }
                },
                enabled = hasChanged && (!moveLooseToZone || !selectedZone.isNullOrBlank()),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("confirm_move_item_button")
            ) {
                Text("Reubicar", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
