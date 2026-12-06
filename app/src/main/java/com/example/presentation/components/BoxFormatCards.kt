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
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.outlined.Description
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
import androidx.compose.ui.graphics.lerp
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

internal fun resolveCoilModel(uri: String): Any {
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
 * Tarjeta expandida unificada para POR_ZONAS y TODAS_LAS_CAJAS:
 * - Fila superior: portada 64.dp x 64.dp (8.dp radio) con foto de la caja (ContentScale.Crop) o
 *   fallback limpio con fondo tintado de categoría + icono 28.dp (sin usar fotos de objetos arriba)
 *   y el chip compacto #BX-... anclado en la esquina inferior derecha.
 * - Fila inferior: tira de hasta 3 miniaturas circulares directas (36.dp, solapamiento -8.dp,
 *   borde 2.dp del color de tarjeta) + chip neutro "+N", o icono neutro 32.dp + "Sin fotos".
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
    val badgeTextColor = remember(tagColor, isDarkTheme) {
        if (isDarkTheme) {
            lerp(tagColor, Color.White, 0.52f)
        } else {
            lerp(tagColor, Color.Black, 0.30f)
        }
    }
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
            // Cabecera unificada de Tarjeta Dossier (POR_ZONAS y TODAS_LAS_CAJAS)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                var boxPhotoLoadFailed by remember(validBoxPhoto) { mutableStateOf(false) }
                val hasVisibleCoverPhoto = validBoxPhoto != null && !boxPhotoLoadFailed

                val coverContainerColor = if (hasVisibleCoverPhoto) {
                    if (isDarkTheme) Color(0xFF241B14) else MaterialTheme.colorScheme.primaryContainer
                } else {
                    tagColor.copy(alpha = if (isDarkTheme) 0.16f else 0.14f)
                }
                val coverBorderColor = if (hasVisibleCoverPhoto) {
                    MaterialTheme.colorScheme.outlineVariant
                } else {
                    tagColor.copy(alpha = if (isDarkTheme) 0.35f else 0.30f)
                }

                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(coverContainerColor)
                        .border(1.dp, coverBorderColor, RoundedCornerShape(8.dp))
                        .testTag("box_dossier_thumbnail_${box.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    if (hasVisibleCoverPhoto) {
                        AsyncImage(
                            model = resolveCoilModel(validBoxPhoto!!),
                            contentDescription = box.name,
                            contentScale = ContentScale.Crop,
                            alignment = Alignment.Center,
                            onError = { boxPhotoLoadFailed = true },
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("box_dossier_thumb_box_${box.id}")
                        )
                    } else {
                        Icon(
                            imageVector = boxIconOption.vector,
                            contentDescription = boxIconOption.label,
                            tint = tagColor,
                            modifier = Modifier
                                .size(28.dp)
                                .testTag("box_dossier_fallback_icon_${box.id}")
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = if (isDarkTheme) {
                            Color(0xE6000000)
                        } else {
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                        },
                        border = BorderStroke(
                            0.75.dp,
                            if (isDarkTheme) {
                                Color(0xFF2C2622)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f)
                            }
                        ),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(3.dp)
                            .testTag("box_code_badge_${box.id}")
                    ) {
                        Text(
                            text = boxCode,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = if (isDarkTheme) {
                                Color(0xFFECE0DA)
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
                            color = tagColor.copy(alpha = if (isDarkTheme) 0.20f else 0.14f),
                            border = BorderStroke(1.dp, tagColor.copy(alpha = if (isDarkTheme) 0.40f else 0.35f))
                        ) {
                            Text(
                                text = boxIconOption.shortLabel.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = badgeTextColor,
                                fontSize = 10.sp,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }

                        if (showZoneChip && !box.zone.isNullOrBlank()) {
                            val zoneColor = zoneEntity?.colorHex?.let { parseColorSafe(it) }
                                ?: MaterialTheme.colorScheme.primary
                            val zoneChipTextColor = remember(zoneColor, isDarkTheme) {
                                if (isDarkTheme) lerp(zoneColor, Color.White, 0.45f)
                                else lerp(zoneColor, Color.Black, 0.25f)
                            }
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
                                        color = if (zoneEntity != null) zoneChipTextColor else MaterialTheme.colorScheme.onSurfaceVariant,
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

            // Previsualización de contenido (tira de objetos o estado sin fotos) y estado real (sin barra de capacidad)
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
                    if (validItemPhotos.isNotEmpty()) {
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
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Icon(
                                            imageVector = boxIconOption.vector,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .border(2.dp, cardSurfaceColor, CircleShape)
                                    )
                                }
                            }
                            if (remaining > 0) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .zIndex(previewPhotos.size.toFloat())
                                        .clip(CircleShape)
                                        .background(
                                            if (isDarkTheme) Color(0xFF222222)
                                            else MaterialTheme.colorScheme.surfaceVariant,
                                            CircleShape
                                        )
                                        .border(2.dp, cardSurfaceColor, CircleShape)
                                        .testTag("box_miniatures_more_${box.id}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "+$remaining",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontSize = 11.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isDarkTheme) Color(0xFF1C1C1C)
                                    else MaterialTheme.colorScheme.surfaceVariant,
                                    CircleShape
                                )
                                .border(
                                    1.dp,
                                    if (isDarkTheme) Color(0xFF2A2A2A)
                                    else MaterialTheme.colorScheme.outlineVariant,
                                    CircleShape
                                )
                                .testTag("box_no_photos_icon_${box.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Description,
                                contentDescription = "Sin fotos",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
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
                        val subBoxesLabel = "${boxWithDetails.childBoxesCount} ${if (boxWithDetails.childBoxesCount == 1) "subcaja" else "subcajas"}"
                        Text(
                            text = if (validItemPhotos.isEmpty()) "$subBoxesLabel · Sin fotos" else subBoxesLabel,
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
                        val loanBg = if (isDarkTheme) Color(0xFF2B1B15) else Color(0xFFF59E0B).copy(alpha = 0.14f)
                        val loanBorder = if (isDarkTheme) Color(0xFF592F1F) else Color(0xFFF59E0B).copy(alpha = 0.4f)
                        val loanText = if (isDarkTheme) Color(0xFFFF9E80) else Color(0xFFB45309)
                        Surface(
                            shape = CircleShape,
                            color = loanBg,
                            border = BorderStroke(1.dp, loanBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Schedule,
                                    contentDescription = null,
                                    tint = loanText,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "$loanedCount en préstamo",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = loanText,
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
                    boxWithDetails.itemsCount >= 10 -> {
                        val freqBg = if (isDarkTheme) Color(0xFF261E14) else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        val freqBorder = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                        Surface(
                            shape = CircleShape,
                            color = freqBg,
                            border = BorderStroke(1.dp, freqBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Build,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "Frecuente",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                    else -> {
                        val activeGreen = if (isDarkTheme) Color(0xFF86EFAC) else Color(0xFF047857)
                        val activeGreenDot = if (isDarkTheme) Color(0xFF4ADE80) else Color(0xFF10B981)
                        val activeGreenBg = if (isDarkTheme) Color(0xFF1C2618) else Color(0xFF10B981).copy(alpha = 0.14f)
                        val activeGreenBorder = if (isDarkTheme) Color(0xFF2E4822) else Color(0xFF10B981).copy(alpha = 0.35f)
                        Surface(
                            shape = CircleShape,
                            color = activeGreenBg,
                            border = BorderStroke(1.dp, activeGreenBorder)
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
                                        .background(activeGreenDot)
                                )
                                Text(
                                    text = "Organizada",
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
    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val tagColor = remember(box.colorHex) { parseColorSafe(box.colorHex) }
    val badgeTextColor = remember(tagColor, isDarkTheme) {
        if (isDarkTheme) lerp(tagColor, Color.White, 0.52f)
        else lerp(tagColor, Color.Black, 0.30f)
    }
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
                                color = tagColor.copy(alpha = if (isDarkTheme) 0.20f else 0.14f),
                                border = BorderStroke(1.dp, tagColor.copy(alpha = if (isDarkTheme) 0.40f else 0.35f))
                            ) {
                                Text(
                                    text = boxIconOption.shortLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = badgeTextColor,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }

                            if (showZoneText && !box.zone.isNullOrBlank()) {
                                val zoneColor = zoneEntity?.colorHex?.let { parseColorSafe(it) }
                                    ?: MaterialTheme.colorScheme.primary
                                val zoneTextColor = remember(zoneColor, isDarkTheme) {
                                    if (isDarkTheme) lerp(zoneColor, Color.White, 0.45f)
                                    else lerp(zoneColor, Color.Black, 0.25f)
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = IconMapper.getZoneIcon(zoneEntity?.iconKey),
                                        contentDescription = null,
                                        tint = if (zoneEntity != null) zoneColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = box.zone,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (zoneEntity != null) zoneTextColor else MaterialTheme.colorScheme.onSurfaceVariant,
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

                    // Único botón de acción contextual circular (coherente con Dossier)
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
                            val loanBg = if (isDarkTheme) Color(0xFF2B1B15) else Color(0xFFF59E0B).copy(alpha = 0.14f)
                            val loanBorder = if (isDarkTheme) Color(0xFF592F1F) else Color(0xFFF59E0B).copy(alpha = 0.4f)
                            val loanText = if (isDarkTheme) Color(0xFFFF9E80) else Color(0xFFB45309)
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = loanBg,
                                border = BorderStroke(1.dp, loanBorder)
                            ) {
                                Text(
                                    text = "$loanedCount en préstamo",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = loanText,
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
