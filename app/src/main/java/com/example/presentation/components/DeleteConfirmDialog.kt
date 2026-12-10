package com.example.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.TableRows
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.entity.BoxEntity
import com.example.data.local.entity.ZoneEntity
import com.example.presentation.BoxDeletionAction
import com.example.presentation.DeleteTarget

private val DelOuterBg = Color(0xFF000000)
private val DelSheetBg = Color(0xFF0B0A09)
private val DelCardBg = Color(0xFF121110)
private val DelCardBorder = Color(0xFF23201E)
private val DelInnerBg = Color(0xFF090808)
private val DelTextPrimary = Color(0xFFECE0DA)
private val DelTextMuted = Color(0xFFA89F95)
private val DelAmber = Color(0xFFFFB77C)
private val DelOnAmber = Color(0xFF2F1500)
private val DelDanger = Color(0xFFFB7185)

private enum class BoxDeleteModalStep {
    OPTIONS,
    PICK_BOX_HIERARCHY,
    PICK_ZONE
}

private const val NO_ZONE_SENTINEL = "__NO_ZONE__"

@Composable
fun DeleteConfirmDialog(
    target: DeleteTarget,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    allBoxes: List<BoxEntity> = emptyList(),
    allZones: List<ZoneEntity> = emptyList(),
    onResolveBoxDeletion: (BoxDeletionAction) -> Unit = { onConfirm() }
) {
    if (target is DeleteTarget.Box && target.totalAffectedItemsCount > 0) {
        BoxWithItemsDeleteDialog(
            target = target,
            allBoxes = allBoxes,
            allZones = allZones,
            onResolve = onResolveBoxDeletion,
            onDismiss = onDismiss
        )
        return
    }

    val title: String
    val message: String

    when (target) {
        is DeleteTarget.Box -> {
            title = "¿Eliminar «${target.box.name}»?"
            message = if (target.subBoxesCount > 0) {
                "Esta caja contiene ${target.subBoxesCount} subcaja(s) sin objetos. ¿Deseas eliminarla?"
            } else {
                "¿Seguro que deseas eliminar esta caja vacía?"
            }
        }
        is DeleteTarget.Item -> {
            title = "¿Eliminar objeto?"
            message = "¿Deseas eliminar «${target.item.name}» definitivamente del inventario?"
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DelSheetBg,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(DelDanger.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = DelDanger,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = DelTextPrimary
                )
            }
        },
        text = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = DelTextMuted
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = DelDanger,
                    contentColor = Color(0xFF2B0209)
                ),
                modifier = Modifier.testTag("confirm_delete_button")
            ) {
                Text("Eliminar", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = DelTextPrimary)
            }
        }
    )
}

@Composable
private fun BoxWithItemsDeleteDialog(
    target: DeleteTarget.Box,
    allBoxes: List<BoxEntity>,
    allZones: List<ZoneEntity>,
    onResolve: (BoxDeletionAction) -> Unit,
    onDismiss: () -> Unit
) {
    val excludedIds = remember(target.box.id, target.descendantBoxIds) {
        target.descendantBoxIds + target.box.id
    }
    val validBoxes = remember(allBoxes, excludedIds) {
        allBoxes.filter { it.id !in excludedIds }
    }
    val validBoxById = remember(validBoxes) { validBoxes.associateBy { it.id } }

    val mergedZones = remember(allZones, validBoxes, target.box.zone) {
        val list = mutableListOf<ZoneEntity>()
        val seen = mutableSetOf<String>()
        allZones.forEach { z ->
            val clean = z.name.trim()
            if (clean.isNotBlank() && seen.add(clean.lowercase())) {
                list.add(z.copy(name = clean))
            }
        }
        (validBoxes.mapNotNull { it.zone } + listOfNotNull(target.box.zone)).forEach { zName ->
            val clean = zName.trim()
            if (clean.isNotBlank() && seen.add(clean.lowercase())) {
                list.add(ZoneEntity(name = clean, iconKey = "shelves", colorHex = "#F59E0B"))
            }
        }
        list
    }

    val currentZoneName = remember(target.box.zone, mergedZones) {
        val raw = target.box.zone?.trim()?.takeIf { it.isNotBlank() } ?: return@remember null
        mergedZones.find { it.name.equals(raw, ignoreCase = true) }?.name ?: raw
    }

    val otherZones = remember(mergedZones, currentZoneName) {
        mergedZones.filter { z ->
            currentZoneName == null || !z.name.equals(currentZoneName, ignoreCase = true)
        }
    }

    var step by remember(target.box.id) { mutableStateOf(BoxDeleteModalStep.OPTIONS) }

    // Hierarchical navigation state for Option 2: Zona -> Caja -> Subcaja
    var selectedHierarchyZoneKey by remember(target.box.id) { mutableStateOf<String?>(null) }
    val hierarchyBoxTrail = remember(target.box.id) { mutableStateListOf<BoxEntity>() }
    var selectedTargetBoxId by remember(target.box.id) { mutableStateOf<String?>(null) }

    // Zone picker state for Option 4
    var selectedTargetZoneName by remember(target.box.id) {
        mutableStateOf(otherZones.firstOrNull()?.name ?: mergedZones.firstOrNull()?.name)
    }

    fun navigateBackInModal() {
        when (step) {
            BoxDeleteModalStep.OPTIONS -> onDismiss()
            BoxDeleteModalStep.PICK_ZONE -> step = BoxDeleteModalStep.OPTIONS
            BoxDeleteModalStep.PICK_BOX_HIERARCHY -> {
                if (hierarchyBoxTrail.isNotEmpty()) {
                    hierarchyBoxTrail.removeAt(hierarchyBoxTrail.lastIndex)
                } else if (selectedHierarchyZoneKey != null) {
                    selectedHierarchyZoneKey = null
                } else {
                    step = BoxDeleteModalStep.OPTIONS
                }
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            val modalMaxHeight = (maxHeight * 0.90f).coerceAtLeast(360.dp)
            Surface(
                color = DelSheetBg,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, DelCardBorder),
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .heightIn(max = modalMaxHeight)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(DelSheetBg)
                            .padding(start = 16.dp, end = 12.dp, top = 14.dp, bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (step != BoxDeleteModalStep.OPTIONS) {
                            IconButton(
                                onClick = { navigateBackInModal() },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("box_delete_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Volver",
                                    tint = DelAmber
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(DelDanger.copy(alpha = 0.14f))
                                    .border(1.dp, DelDanger.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = DelDanger,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when (step) {
                                    BoxDeleteModalStep.OPTIONS -> "¿Eliminar «${target.box.name}»?"
                                    BoxDeleteModalStep.PICK_BOX_HIERARCHY -> "Mover objetos a otra caja"
                                    BoxDeleteModalStep.PICK_ZONE -> "Mover objetos a otra zona"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = DelTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val countSummary = buildString {
                                append("${target.totalAffectedItemsCount} objeto(s)")
                                if (target.subBoxesCount > 0) {
                                    append(" · ${target.subBoxesCount} subcaja(s)")
                                }
                            }
                            Text(
                                text = countSummary,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = DelAmber
                            )
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(DelCardBg)
                                    .border(1.dp, DelCardBorder, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Cerrar",
                                    tint = DelTextMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = DelCardBorder)

                    // Body
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .fillMaxWidth()
                            .background(DelOuterBg)
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        when (step) {
                            BoxDeleteModalStep.OPTIONS -> {
                                Text(
                                    text = "Esta caja contiene objetos. Elige qué hacer con ellos:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DelTextMuted
                                )

                                // Option 1: Delete together
                                DeleteResolutionOptionCard(
                                    icon = Icons.Default.DeleteForever,
                                    iconTint = DelDanger,
                                    title = "1. Eliminar junto con la caja",
                                    subtitle = "Borra la caja, subcajas y sus ${target.totalAffectedItemsCount} objeto(s) permanentemente.",
                                    enabled = true,
                                    borderColor = DelDanger.copy(alpha = 0.40f),
                                    onClick = { onResolve(BoxDeletionAction.DeleteWithContents) },
                                    testTag = "box_delete_option_all"
                                )

                                // Option 2: Move to another box (Hierarchy picker: Zonas -> Cajas -> Subcajas)
                                DeleteResolutionOptionCard(
                                    icon = Icons.Default.DriveFileMove,
                                    iconTint = DelAmber,
                                    title = "2. Moverlo a otra caja",
                                    subtitle = if (validBoxes.isNotEmpty()) {
                                        "Explora Zonas › Cajas › Subcajas para elegir destino."
                                    } else {
                                        "No hay otras cajas disponibles en tu inventario."
                                    },
                                    enabled = validBoxes.isNotEmpty(),
                                    borderColor = DelCardBorder,
                                    showChevron = validBoxes.isNotEmpty(),
                                    onClick = {
                                        selectedHierarchyZoneKey = null
                                        hierarchyBoxTrail.clear()
                                        selectedTargetBoxId = null
                                        step = BoxDeleteModalStep.PICK_BOX_HIERARCHY
                                    },
                                    testTag = "box_delete_option_move_box"
                                )

                                // Option 3: Leave loose in current zone
                                DeleteResolutionOptionCard(
                                    icon = Icons.Default.TableRows,
                                    iconTint = DelAmber,
                                    title = "3. Dejarlos sueltos en su Zona",
                                    subtitle = if (currentZoneName != null) {
                                        "Los objetos quedarán en «$currentZoneName» sin caja asignada."
                                    } else {
                                        "Esta caja no tiene una zona asignada."
                                    },
                                    enabled = currentZoneName != null,
                                    borderColor = DelCardBorder,
                                    onClick = { onResolve(BoxDeletionAction.LeaveItemsLooseInCurrentZone) },
                                    testTag = "box_delete_option_loose_same_zone"
                                )

                                // Option 4: Move to another Zone (loose)
                                DeleteResolutionOptionCard(
                                    icon = Icons.Default.Place,
                                    iconTint = DelAmber,
                                    title = "4. Mover a otra Zona",
                                    subtitle = if (mergedZones.isNotEmpty()) {
                                        "Elige una zona destino para guardar los objetos sueltos (Sin caja)."
                                    } else {
                                        "No hay zonas disponibles."
                                    },
                                    enabled = mergedZones.isNotEmpty(),
                                    borderColor = DelCardBorder,
                                    showChevron = mergedZones.isNotEmpty(),
                                    onClick = {
                                        selectedTargetZoneName = otherZones.firstOrNull()?.name ?: mergedZones.firstOrNull()?.name
                                        step = BoxDeleteModalStep.PICK_ZONE
                                    },
                                    testTag = "box_delete_option_move_zone"
                                )
                            }

                            BoxDeleteModalStep.PICK_BOX_HIERARCHY -> {
                                // Breadcrumb strip: Zonas > [Zona] > [Caja] > [Subcaja]
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Surface(
                                        color = if (selectedHierarchyZoneKey == null) DelAmber.copy(alpha = 0.18f) else DelCardBg,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, DelCardBorder),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                selectedHierarchyZoneKey = null
                                                hierarchyBoxTrail.clear()
                                            }
                                            .testTag("hierarchy_crumb_zones")
                                    ) {
                                        Text(
                                            text = "Zonas",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selectedHierarchyZoneKey == null) DelAmber else DelTextPrimary,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                        )
                                    }

                                    if (selectedHierarchyZoneKey != null) {
                                        Text("›", color = DelTextMuted, fontSize = 12.sp)
                                        val zoneTitle = if (selectedHierarchyZoneKey == NO_ZONE_SENTINEL) {
                                            "Sin zona"
                                        } else {
                                            selectedHierarchyZoneKey!!
                                        }
                                        Surface(
                                            color = if (hierarchyBoxTrail.isEmpty()) DelAmber.copy(alpha = 0.18f) else DelCardBg,
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, DelCardBorder),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { hierarchyBoxTrail.clear() }
                                                .testTag("hierarchy_crumb_selected_zone")
                                        ) {
                                            Text(
                                                text = zoneTitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (hierarchyBoxTrail.isEmpty()) DelAmber else DelTextPrimary,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                            )
                                        }
                                    }

                                    hierarchyBoxTrail.forEachIndexed { idx, trailBox ->
                                        Text("›", color = DelTextMuted, fontSize = 12.sp)
                                        val isLast = idx == hierarchyBoxTrail.lastIndex
                                        Surface(
                                            color = if (isLast) DelAmber.copy(alpha = 0.18f) else DelCardBg,
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, DelCardBorder),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    while (hierarchyBoxTrail.size > idx + 1) {
                                                        hierarchyBoxTrail.removeAt(hierarchyBoxTrail.lastIndex)
                                                    }
                                                }
                                        ) {
                                            Text(
                                                text = trailBox.name,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isLast) DelAmber else DelTextPrimary,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }

                                HorizontalDivider(color = DelCardBorder)

                                when {
                                    // Step 2a: Choose Zone
                                    selectedHierarchyZoneKey == null -> {
                                        Text(
                                            text = "1. Elige una Zona:",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = DelTextMuted
                                        )

                                        val zonesWithValidBoxes = mergedZones.filter { z ->
                                            validBoxes.any { b -> b.zone?.equals(z.name, ignoreCase = true) == true }
                                        }
                                        val unzonedBoxes = validBoxes.filter { it.zone.isNullOrBlank() }

                                        zonesWithValidBoxes.forEach { z ->
                                            val countInZone = validBoxes.count { it.zone?.equals(z.name, ignoreCase = true) == true }
                                            val zTint = parseColorSafe(z.colorHex, DelAmber)
                                            Surface(
                                                color = DelCardBg,
                                                shape = RoundedCornerShape(14.dp),
                                                border = BorderStroke(1.dp, DelCardBorder),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .defaultMinSize(minHeight = 56.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .clickable(role = Role.Button) {
                                                        selectedHierarchyZoneKey = z.name
                                                        hierarchyBoxTrail.clear()
                                                    }
                                                    .testTag("hierarchy_zone_${z.name}")
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(12.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(36.dp)
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .background(zTint.copy(alpha = 0.16f)),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = IconMapper.getZoneIcon(z.iconKey),
                                                            contentDescription = null,
                                                            tint = zTint,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = z.name,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            color = DelTextPrimary
                                                        )
                                                        Text(
                                                            text = if (countInZone == 1) "1 caja disponible" else "$countInZone cajas disponibles",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = DelTextMuted
                                                        )
                                                    }
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                        contentDescription = null,
                                                        tint = DelTextMuted
                                                    )
                                                }
                                            }
                                        }

                                        if (unzonedBoxes.isNotEmpty()) {
                                            Surface(
                                                color = DelCardBg,
                                                shape = RoundedCornerShape(14.dp),
                                                border = BorderStroke(1.dp, DelCardBorder),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .defaultMinSize(minHeight = 56.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .clickable {
                                                        selectedHierarchyZoneKey = NO_ZONE_SENTINEL
                                                        hierarchyBoxTrail.clear()
                                                    }
                                                    .testTag("hierarchy_zone_sin_zona")
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(12.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    Icon(Icons.Default.FolderOpen, contentDescription = null, tint = DelTextMuted)
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text("Sin zona asignada", fontWeight = FontWeight.Bold, color = DelTextPrimary)
                                                        Text("${unzonedBoxes.size} caja(s)", style = MaterialTheme.typography.labelSmall, color = DelTextMuted)
                                                    }
                                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = DelTextMuted)
                                                }
                                            }
                                        }
                                    }

                                    // Step 2b & 2c: Boxes inside Zone OR Subboxes inside current parent Box
                                    else -> {
                                        val currentParent = hierarchyBoxTrail.lastOrNull()
                                        if (currentParent != null) {
                                            val parentSelected = selectedTargetBoxId == currentParent.id
                                            Text(
                                                text = "Guardar directamente aquí o abrir una subcaja:",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = DelTextMuted
                                            )
                                            HierarchyBoxOptionCard(
                                                box = currentParent,
                                                subtitle = "Usar esta caja como destino",
                                                isSelected = parentSelected,
                                                hasChildren = false,
                                                onSelect = { selectedTargetBoxId = currentParent.id },
                                                onOpenChildren = {},
                                                testTag = "hierarchy_select_current_${currentParent.id}"
                                            )
                                        } else {
                                            Text(
                                                text = "Elige una caja destino (toca › para ver subcajas):",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = DelTextMuted
                                            )
                                        }

                                        val boxesAtLevel = if (currentParent != null) {
                                            validBoxes.filter { it.parentBoxId == currentParent.id }
                                        } else {
                                            val zoneBoxes = if (selectedHierarchyZoneKey == NO_ZONE_SENTINEL) {
                                                validBoxes.filter { it.zone.isNullOrBlank() }
                                            } else {
                                                validBoxes.filter {
                                                    it.zone?.equals(selectedHierarchyZoneKey, ignoreCase = true) == true
                                                }
                                            }
                                            val zoneBoxIds = zoneBoxes.map { it.id }.toSet()
                                            zoneBoxes.filter { b ->
                                                b.parentBoxId == null || b.parentBoxId !in zoneBoxIds
                                            }
                                        }

                                        boxesAtLevel.forEach { box ->
                                            val directChildren = validBoxes.filter { it.parentBoxId == box.id }
                                            val isSelected = selectedTargetBoxId == box.id
                                            val subLabel = buildString {
                                                append(box.zone?.takeIf { it.isNotBlank() } ?: "Sin zona")
                                                if (directChildren.isNotEmpty()) {
                                                    append(" · ${directChildren.size} subcaja(s)")
                                                }
                                            }
                                            HierarchyBoxOptionCard(
                                                box = box,
                                                subtitle = subLabel,
                                                isSelected = isSelected,
                                                hasChildren = directChildren.isNotEmpty(),
                                                onSelect = { selectedTargetBoxId = box.id },
                                                onOpenChildren = {
                                                    hierarchyBoxTrail.add(box)
                                                    selectedTargetBoxId = box.id
                                                },
                                                testTag = "hierarchy_box_${box.id}"
                                            )
                                        }
                                    }
                                }
                            }

                            BoxDeleteModalStep.PICK_ZONE -> {
                                Text(
                                    text = "Los objetos quedarán sueltos (Sin caja) en la zona elegida:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DelTextMuted
                                )

                                val targetZoneCandidates = if (otherZones.isNotEmpty()) otherZones else mergedZones
                                targetZoneCandidates.forEach { z ->
                                    val isSelected = selectedTargetZoneName?.equals(z.name, ignoreCase = true) == true
                                    val zTint = parseColorSafe(z.colorHex, DelAmber)
                                    Surface(
                                        color = if (isSelected) Color(0xFF1A140E) else DelCardBg,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, if (isSelected) DelAmber else DelCardBorder),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 56.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable(role = Role.RadioButton) {
                                                selectedTargetZoneName = z.name
                                            }
                                            .testTag("box_delete_zone_target_${z.name}")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(zTint.copy(alpha = 0.16f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = IconMapper.getZoneIcon(z.iconKey),
                                                    contentDescription = null,
                                                    tint = zTint,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = z.name,
                                                    fontWeight = FontWeight.Bold,
                                                    color = DelTextPrimary
                                                )
                                                if (z.description.isNotBlank()) {
                                                    Text(
                                                        text = z.description,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = DelTextMuted,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .clip(CircleShape)
                                                    .background(if (isSelected) DelAmber else Color.Transparent)
                                                    .border(
                                                        1.5.dp,
                                                        if (isSelected) DelAmber else DelTextMuted.copy(alpha = 0.5f),
                                                        CircleShape
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (isSelected) {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = null,
                                                        tint = DelOnAmber,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = DelCardBorder)

                    // Footer
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(DelSheetBg)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        when (step) {
                            BoxDeleteModalStep.OPTIONS -> {
                                OutlinedButton(
                                    onClick = onDismiss,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = DelCardBg,
                                        contentColor = DelTextPrimary
                                    ),
                                    border = BorderStroke(1.dp, DelCardBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("cancel_box_delete_modal")
                                ) {
                                    Text("Cancelar", fontWeight = FontWeight.SemiBold)
                                }
                            }

                            BoxDeleteModalStep.PICK_BOX_HIERARCHY -> {
                                OutlinedButton(
                                    onClick = { navigateBackInModal() },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = DelCardBg,
                                        contentColor = DelTextPrimary
                                    ),
                                    border = BorderStroke(1.dp, DelCardBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Text("Atrás", fontWeight = FontWeight.SemiBold)
                                }

                                val selectedBoxName = selectedTargetBoxId?.let { validBoxById[it]?.name }
                                Button(
                                    onClick = {
                                        selectedTargetBoxId?.let { targetId ->
                                            onResolve(BoxDeletionAction.MoveItemsToBox(targetId))
                                        }
                                    },
                                    enabled = selectedTargetBoxId != null,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = DelAmber,
                                        contentColor = DelOnAmber,
                                        disabledContainerColor = Color(0xFF241E19),
                                        disabledContentColor = Color(0xFF7B7066)
                                    ),
                                    modifier = Modifier
                                        .weight(1.5f)
                                        .height(48.dp)
                                        .testTag("confirm_box_delete_move_box_button")
                                ) {
                                    Text(
                                        text = if (selectedBoxName != null) "Mover a $selectedBoxName" else "Mover aquí",
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            BoxDeleteModalStep.PICK_ZONE -> {
                                OutlinedButton(
                                    onClick = { step = BoxDeleteModalStep.OPTIONS },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = DelCardBg,
                                        contentColor = DelTextPrimary
                                    ),
                                    border = BorderStroke(1.dp, DelCardBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Text("Atrás", fontWeight = FontWeight.SemiBold)
                                }

                                Button(
                                    onClick = {
                                        selectedTargetZoneName?.let { zName ->
                                            onResolve(BoxDeletionAction.MoveItemsToZoneLoose(zName))
                                        }
                                    },
                                    enabled = !selectedTargetZoneName.isNullOrBlank(),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = DelAmber,
                                        contentColor = DelOnAmber
                                    ),
                                    modifier = Modifier
                                        .weight(1.5f)
                                        .height(48.dp)
                                        .testTag("confirm_box_delete_move_zone_button")
                                ) {
                                    Text(
                                        text = "Mover a ${selectedTargetZoneName ?: "zona"}",
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeleteResolutionOptionCard(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    enabled: Boolean,
    borderColor: Color,
    showChevron: Boolean = false,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        color = if (enabled) DelCardBg else DelInnerBg.copy(alpha = 0.65f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (enabled) borderColor else DelCardBorder.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 62.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (enabled) iconTint.copy(alpha = 0.14f) else DelInnerBg
                    )
                    .border(
                        1.dp,
                        if (enabled) iconTint.copy(alpha = 0.30f) else DelCardBorder,
                        RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) iconTint else DelTextMuted.copy(alpha = 0.45f),
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (enabled) DelTextPrimary else DelTextMuted.copy(alpha = 0.5f)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (enabled) DelTextMuted else DelTextMuted.copy(alpha = 0.4f),
                    fontSize = 11.sp
                )
            }

            if (showChevron && enabled) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = DelTextMuted
                )
            }
        }
    }
}

@Composable
private fun HierarchyBoxOptionCard(
    box: BoxEntity,
    subtitle: String,
    isSelected: Boolean,
    hasChildren: Boolean,
    onSelect: () -> Unit,
    onOpenChildren: () -> Unit,
    testTag: String
) {
    Surface(
        color = if (isSelected) Color(0xFF1A140E) else DelCardBg,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (isSelected) DelAmber else DelCardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 58.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.RadioButton, onClick = onSelect)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isSelected) DelAmber.copy(alpha = 0.2f) else DelInnerBg)
                    .border(1.dp, if (isSelected) DelAmber.copy(alpha = 0.4f) else DelCardBorder, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = IconMapper.getBoxIcon(box.iconName),
                    contentDescription = null,
                    tint = if (isSelected) DelAmber else DelTextMuted,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = DelAmber.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = formatBoxCode(box.id),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = DelAmber,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = box.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = DelTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = DelTextMuted,
                    fontSize = 11.sp
                )
            }

            if (hasChildren) {
                Surface(
                    color = DelInnerBg,
                    shape = RoundedCornerShape(9.dp),
                    border = BorderStroke(1.dp, DelCardBorder),
                    modifier = Modifier
                        .defaultMinSize(minWidth = 40.dp, minHeight = 40.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .clickable { onOpenChildren() }
                        .testTag("hierarchy_drill_${box.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Abrir",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = DelAmber,
                            fontSize = 11.sp
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Abrir subcajas de ${box.name}",
                            tint = DelAmber,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) DelAmber else Color.Transparent)
                    .border(
                        1.5.dp,
                        if (isSelected) DelAmber else DelTextMuted.copy(alpha = 0.5f),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = DelOnAmber,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}
