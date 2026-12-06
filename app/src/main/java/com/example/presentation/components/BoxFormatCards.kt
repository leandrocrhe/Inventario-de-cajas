package com.example.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.filled.AssignmentInd
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.net.toUri
import coil.compose.AsyncImage
import com.example.data.local.dao.BoxWithCounts
import com.example.data.local.dao.BoxWithDetails
import com.example.data.local.entity.ZoneEntity
import com.example.domain.model.BoxGroupingMode
import java.io.File
import java.util.zip.CRC32

private fun resolveCoilModel(uri: String): Any {
    val clean = uri.trim()
    return if (clean.startsWith("/")) File(clean) else clean.toUri()
}

fun formatBoxCode(boxId: String): String {
    val cleanId = boxId.trim()
    if (cleanId.isEmpty()) return "#BX-0000"

    val crc = CRC32().apply {
        update(cleanId.toByteArray(Charsets.UTF_8))
    }.value

    val codePart = crc.toString(36).uppercase().padStart(4, '0').takeLast(6)
    return "#BX-$codePart"
}

@Composable
internal fun BoxContextualMenuButton(
    boxId: String,
    boxName: String,
    onMove: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    circularContainer: Boolean = true
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        IconButton(
            onClick = { menuExpanded = true },
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(40.dp)
                .clip(if (circularContainer) CircleShape else RoundedCornerShape(10.dp))
                .then(
                    if (circularContainer) {
                        Modifier
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                    } else {
                        Modifier
                    }
                )
                .testTag("box_menu_$boxId")
        ) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = "Opciones de $boxName",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }

        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false }
        ) {
            DropdownMenuItem(
                text = { Text("Mover caja") },
                leadingIcon = { Icon(Icons.AutoMirrored.Filled.DriveFileMove, contentDescription = null) },
                onClick = {
                    menuExpanded = false
                    onMove()
                }
            )
            DropdownMenuItem(
                text = { Text("Editar detalles") },
                leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                onClick = {
                    menuExpanded = false
                    onEdit()
                }
            )
            DropdownMenuItem(
                text = { Text("Eliminar", color = MaterialTheme.colorScheme.error) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                },
                onClick = {
                    menuExpanded = false
                    onDelete()
                }
            )
        }
    }
}

/**
 * Formato Visual: DOSSIER VISUAL
 * Tarjeta expandida diferenciada por agrupación:
 * - TODAS_LAS_CAJAS: miniatura 64.dp (8.dp radio) con prioridad 1) foto caja, 2) 1ª foto de objeto,
 *   3) fallback cálido + icono 28.dp, siempre con chip #BX-... en la esquina inferior derecha.
 * - POR_ZONAS: badge de categoría 48.dp (16.dp radio, icono 28.dp) y, debajo del divisor,
 *   tira de hasta 3 círculos de 36.dp solapados -8.dp solo si existen fotos de objetos válidas.
 */
@Composable
fun BoxDossierCard(
    boxWithCounts: BoxWithCounts,
    itemPhotos: List<String> = emptyList(),
    groupingMode: BoxGroupingMode = BoxGroupingMode.POR_ZONAS,
    loanedCount: Int = 0,
    showZoneChip: Boolean = false,
    zoneEntities: Map<String, ZoneEntity> = emptyMap(),
    onClick: () -> Unit,
    onMove: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxDossierCard(
        boxWithDetails = BoxWithDetails(
            box = boxWithCounts.box,
            childBoxesCount = boxWithCounts.childBoxesCount,
            itemsCount = boxWithCounts.itemsCount,
            itemPhotoUris = itemPhotos
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
        ),
        groupingMode = groupingMode,
        loanedCount = loanedCount,
        showZoneChip = showZoneChip,
        zoneEntities = zoneEntities,
        onClick = onClick,
        onMove = onMove,
        onEdit = onEdit,
        onDelete = onDelete,
        modifier = modifier
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BoxDossierCard(
    boxWithDetails: BoxWithDetails,
    groupingMode: BoxGroupingMode = BoxGroupingMode.POR_ZONAS,
    loanedCount: Int = 0,
    showZoneChip: Boolean = false,
    zoneEntities: Map<String, ZoneEntity> = emptyMap(),
    onClick: () -> Unit,
    onMove: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val box = boxWithDetails.box
    val cardSurfaceColor = MaterialTheme.colorScheme.surface
    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val tagColor = remember(box.colorHex) { parseColorSafe(box.colorHex) }
    val boxIconOption = remember(box.iconName) { IconMapper.getBoxIconOption(box.iconName) }
    val validBoxPhoto = remember(box.photoUri) {
        box.photoUri?.trim()?.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
    }
    val validItemPhotos = remember(boxWithDetails.itemPhotoUris) {
        boxWithDetails.itemPhotoUris
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
    }
    val zoneEntity = remember(box.zone, zoneEntities) {
        box.zone?.trim()?.lowercase()?.let { zoneEntities[it] }
    }
    val boxCode = remember(box.id) { formatBoxCode(box.id) }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = cardSurfaceColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .pressScaleEffect(scaleDown = 0.985f, onClick = onClick)
            .clip(RoundedCornerShape(20.dp))
            .testTag("box_dossier_${box.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Cabecera de Tarjeta Dossier
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (groupingMode == BoxGroupingMode.TODAS_LAS_CAJAS) {
                    var boxPhotoLoadFailed by remember(validBoxPhoto) { mutableStateOf(false) }
                    val firstItemPhoto = validItemPhotos.firstOrNull()
                    var itemPhotoLoadFailed by remember(firstItemPhoto) { mutableStateOf(false) }

                    val fallbackContainerColor = if (isDarkTheme) {
                        Color(0xFF241B14)
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    }
                    val fallbackIconTint = if (isDarkTheme) {
                        Color(0xFFFFB77C)
                    } else {
                        MaterialTheme.colorScheme.primary
                    }

                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(fallbackContainerColor)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                            .testTag("box_dossier_thumbnail_${box.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            validBoxPhoto != null && !boxPhotoLoadFailed -> {
                                AsyncImage(
                                    model = resolveCoilModel(validBoxPhoto),
                                    contentDescription = box.name,
                                    contentScale = ContentScale.Crop,
                                    alignment = Alignment.Center,
                                    onError = { boxPhotoLoadFailed = true },
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("box_dossier_thumb_box_${box.id}")
                                )
                            }
                            firstItemPhoto != null && !itemPhotoLoadFailed -> {
                                AsyncImage(
                                    model = resolveCoilModel(firstItemPhoto),
                                    contentDescription = "Miniatura de objeto en ${box.name}",
                                    contentScale = ContentScale.Crop,
                                    alignment = Alignment.Center,
                                    onError = { itemPhotoLoadFailed = true },
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("box_dossier_thumb_item_${box.id}")
                                )
                            }
                            else -> {
                                Icon(
                                    imageVector = boxIconOption.vector,
                                    contentDescription = boxIconOption.label,
                                    tint = fallbackIconTint,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .testTag("box_dossier_fallback_icon_${box.id}")
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = if (isDarkTheme) {
                                Color(0xD9141210)
                            } else {
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                            },
                            border = BorderStroke(
                                0.75.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)
                            ),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(3.dp)
                                .testTag("box_code_badge_${box.id}")
                        ) {
                            Text(
                                text = boxCode,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isDarkTheme) {
                                    Color(0xFFF3EFEA)
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                fontSize = 9.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(tagColor.copy(alpha = 0.15f))
                            .border(1.dp, tagColor.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                            .testTag("box_icon_badge_${box.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = boxIconOption.vector,
                            contentDescription = boxIconOption.label,
                            tint = tagColor,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = tagColor.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, tagColor.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = boxIconOption.shortLabel.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = tagColor,
                                fontSize = 10.sp,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }

                        if (groupingMode == BoxGroupingMode.POR_ZONAS) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.testTag("box_code_badge_${box.id}")
                            ) {
                                Text(
                                    text = boxCode,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        if (showZoneChip && !box.zone.isNullOrBlank()) {
                            val zoneColor = zoneEntity?.colorHex?.let { parseColorSafe(it) }
                                ?: MaterialTheme.colorScheme.primary
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (zoneEntity != null) zoneColor.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(
                                    1.dp,
                                    if (zoneEntity != null) zoneColor.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = IconMapper.getZoneIcon(zoneEntity?.iconKey),
                                        contentDescription = null,
                                        tint = zoneColor,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = box.zone,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (zoneEntity != null) zoneColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = if (zoneEntity != null) FontWeight.SemiBold else FontWeight.Normal,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        if (box.isFragile) {
                            FragileBoxBadge(
                                modifier = Modifier.testTag("fragile_badge_${box.id}")
                            )
                        }
                    }

                    Text(
                        text = box.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    val subtitle = box.description?.takeIf { it.isNotBlank() }
                        ?: box.zone?.takeIf { !showZoneChip && it.isNotBlank() }?.let { "Ubicación: $it" }

                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                BoxContextualMenuButton(
                    boxId = box.id,
                    boxName = box.name,
                    onMove = onMove,
                    onEdit = onEdit,
                    onDelete = onDelete,
                    circularContainer = true
                )
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                thickness = 1.dp
            )

            // Previsualización de contenido y estado real (sin barra de capacidad)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (groupingMode == BoxGroupingMode.POR_ZONAS && validItemPhotos.isNotEmpty()) {
                        val previewPhotos = validItemPhotos.take(3)
                        val remaining = (validItemPhotos.size - 3).coerceAtLeast(0)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy((-8).dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.testTag("box_miniatures_${box.id}")
                        ) {
                            previewPhotos.forEachIndexed { idx, uri ->
                                var itemThumbError by remember(uri) { mutableStateOf(false) }
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .zIndex(idx.toFloat())
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                                        .border(2.dp, cardSurfaceColor, CircleShape)
                                        .testTag("box_miniature_item_${box.id}_$idx"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (!itemThumbError) {
                                        AsyncImage(
                                            model = resolveCoilModel(uri),
                                            contentDescription = "Objeto ${idx + 1} en ${box.name}",
                                            contentScale = ContentScale.Crop,
                                            alignment = Alignment.Center,
                                            onError = { itemThumbError = true },
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(2.dp)
                                                .clip(CircleShape)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = boxIconOption.vector,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                            if (remaining > 0) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .zIndex(previewPhotos.size.toFloat())
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
                                        .border(2.dp, cardSurfaceColor, CircleShape)
                                        .testTag("box_miniatures_more_${box.id}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "+$remaining",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontSize = 11.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = "${boxWithDetails.itemsCount} ${if (boxWithDetails.itemsCount == 1) "objeto" else "objetos"}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${boxWithDetails.childBoxesCount} ${if (boxWithDetails.childBoxesCount == 1) "subcaja" else "subcajas"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Estado real basado exclusivamente en préstamos o conteos reales
                when {
                    loanedCount > 0 -> {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFFF59E0B).copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AssignmentInd,
                                    contentDescription = null,
                                    tint = Color(0xFFF59E0B),
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "$loanedCount en préstamo",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFFF59E0B),
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                    boxWithDetails.itemsCount == 0 && boxWithDetails.childBoxesCount == 0 -> {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Text(
                                text = "Vacía",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                    else -> {
                        val activeGreen = Color(0xFF10B981)
                        Surface(
                            shape = CircleShape,
                            color = activeGreen.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, activeGreen.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(activeGreen)
                                )
                                Text(
                                    text = if (boxWithDetails.itemsCount >= 10) "Frecuente" else "Organizada",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = activeGreen,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Formato Visual: LISTA DENSA
 * Fila compacta de escaneo rápido con franja de color semántico, icono, zona y conteos reales.
 * Sin botón QR ni barra/porcentaje de capacidad.
 */
@Composable
fun BoxDenseCard(
    boxWithCounts: BoxWithCounts,
    loanedCount: Int = 0,
    showZoneText: Boolean = true,
    zoneEntities: Map<String, ZoneEntity> = emptyMap(),
    onClick: () -> Unit,
    onMove: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val box = boxWithCounts.box
    val tagColor = remember(box.colorHex) { parseColorSafe(box.colorHex) }
    val boxIconOption = remember(box.iconName) { IconMapper.getBoxIconOption(box.iconName) }
    val zoneEntity = remember(box.zone, zoneEntities) {
        box.zone?.trim()?.lowercase()?.let { zoneEntities[it] }
    }

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .pressScaleEffect(scaleDown = 0.985f, onClick = onClick)
            .clip(RoundedCornerShape(12.dp))
            .testTag("box_dense_${box.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            // Franja lateral izquierda de color semántico
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .fillMaxHeight()
                    .background(tagColor)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(tagColor.copy(alpha = 0.15f))
                            .border(1.dp, tagColor.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                            .testTag("box_icon_badge_${box.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = boxIconOption.vector,
                            contentDescription = boxIconOption.label,
                            tint = tagColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = tagColor.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, tagColor.copy(alpha = 0.3f))
                            ) {
                                Text(
                                    text = boxIconOption.shortLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = tagColor,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }

                            if (showZoneText && !box.zone.isNullOrBlank()) {
                                val zoneColor = zoneEntity?.colorHex?.let { parseColorSafe(it) }
                                    ?: MaterialTheme.colorScheme.onSurfaceVariant
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = IconMapper.getZoneIcon(zoneEntity?.iconKey),
                                        contentDescription = null,
                                        tint = zoneColor,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = box.zone,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = zoneColor,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Text(
                            text = box.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Único botón de acción contextual (sin botón QR)
                    BoxContextualMenuButton(
                        boxId = box.id,
                        boxName = box.name,
                        onMove = onMove,
                        onEdit = onEdit,
                        onDelete = onDelete,
                        circularContainer = false
                    )
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    thickness = 1.dp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.FolderOpen,
                                contentDescription = null,
                                tint = if (boxWithCounts.childBoxesCount > 0) tagColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "${boxWithCounts.childBoxesCount} ${if (boxWithCounts.childBoxesCount == 1) "subcaja" else "subcajas"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.sp
                            )
                        }

                        Text(
                            text = "·",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Category,
                                contentDescription = null,
                                tint = if (boxWithCounts.itemsCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "${boxWithCounts.itemsCount} ${if (boxWithCounts.itemsCount == 1) "objeto" else "objetos"}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (boxWithCounts.itemsCount > 0) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (boxWithCounts.itemsCount > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (box.isFragile) {
                            FragileBoxBadge(
                                modifier = Modifier.testTag("fragile_badge_${box.id}")
                            )
                        }
                        if (loanedCount > 0) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFFF59E0B).copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.35f))
                            ) {
                                Text(
                                    text = "$loanedCount prést.",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFF59E0B),
                                    fontSize = 10.sp,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
