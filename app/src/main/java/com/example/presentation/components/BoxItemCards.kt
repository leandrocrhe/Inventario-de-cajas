package com.example.presentation.components

import android.net.Uri
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AssignmentInd
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.local.dao.BoxWithCounts
import com.example.data.local.entity.BoxEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.ItemEntity
import com.example.data.local.entity.ZoneEntity
import com.example.domain.util.TagUtils

fun parseColorSafe(hex: String, fallback: Color = Color(0xFFF59E0B)): Color {
    return try {
        val cleanHex = hex.trim().removePrefix("#")
        if (cleanHex.isEmpty()) return fallback
        val longVal = cleanHex.toLong(16)
        if (cleanHex.length == 6) {
            Color(longVal or 0xFF000000)
        } else {
            Color(longVal)
        }
    } catch (_: Exception) {
        fallback
    }
}

fun computeContrastingBadgeContentColor(backgroundColor: Color): Color {
    val bgLum = backgroundColor.luminance()
    val darkInk = Color(0xFF14100D)
    val whiteInk = Color.White
    val darkLum = darkInk.luminance()
    val whiteLum = whiteInk.luminance()
    val contrastWithDark = (maxOf(bgLum, darkLum) + 0.05f) / (minOf(bgLum, darkLum) + 0.05f)
    val contrastWithWhite = (maxOf(bgLum, whiteLum) + 0.05f) / (minOf(bgLum, whiteLum) + 0.05f)
    return if (contrastWithDark >= contrastWithWhite) darkInk else whiteInk
}

/**
 * Modifier extension providing immediate tactile feedback with smooth spring scale animation on press/click.
 */
@Composable
fun Modifier.pressScaleEffect(
    scaleDown: Float = 0.96f,
    onClick: (() -> Unit)? = null
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) scaleDown else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "press_scale_anim"
    )

    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .then(
            if (onClick != null) {
                Modifier.clickable(
                    interactionSource = interactionSource,
                    indication = androidx.compose.foundation.LocalIndication.current,
                    onClick = onClick
                )
            } else {
                Modifier
            }
        )
}

@Composable
fun FragileBoxBadge(
    modifier: Modifier = Modifier
) {
    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val bgColor = if (isDarkTheme) Color(0xFF2B1B15).copy(alpha = 0.94f) else Color(0xFFFFF3E0)
    val borderColor = if (isDarkTheme) Color(0xFFFF8A65).copy(alpha = 0.6f) else Color(0xFFEA580C).copy(alpha = 0.45f)
    val iconTint = if (isDarkTheme) Color(0xFFFF8A65) else Color(0xFFC2410C)
    val textColor = if (isDarkTheme) Color(0xFFFFB77C) else Color(0xFF9A3412)

    Surface(
        shape = RoundedCornerShape(9999.dp),
        color = bgColor,
        border = androidx.compose.foundation.BorderStroke(1.dp, borderColor),
        shadowElevation = 2.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = Icons.Default.WarningAmber,
                contentDescription = "Contenido frágil",
                tint = iconTint,
                modifier = Modifier.size(11.dp)
            )
            Text(
                text = "Frágil",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = textColor,
                fontSize = 10.sp,
                maxLines = 1
            )
        }
    }
}

// =====================================================================
// =====================================================================
// BOX GRID CARD (Matching inventario_cuadr_cula_por_zonas_foto_portada_1)
// =====================================================================
@Composable
fun BoxGridCard(
    boxWithCounts: BoxWithCounts,
    onClick: () -> Unit,
    onMove: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    categoryName: String? = null,
    categoryColorHex: String? = null,
    itemPhotos: List<String> = emptyList(),
    loanedCount: Int = 0,
    compactMode: Boolean = false,
    zoneEntities: Map<String, ZoneEntity> = emptyMap(),
    showZoneInCard: Boolean = true
) {
    val box = boxWithCounts.box
    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val tagColor = remember(box.colorHex) { parseColorSafe(box.colorHex) }
    val zoneEntity = remember(box.zone, zoneEntities) {
        box.zone?.trim()?.lowercase()?.let { zoneEntities[it] }
    }
    val boxIconOption = remember(box.iconName) { IconMapper.getBoxIconOption(box.iconName) }
    val badgeBgColor = remember(categoryColorHex, tagColor) {
        categoryColorHex?.let { parseColorSafe(it) } ?: tagColor
    }
    val badgeContentColor = remember(badgeBgColor) {
        computeContrastingBadgeContentColor(badgeBgColor)
    }
    val badgeLabel = categoryName?.takeIf { it.isNotBlank() } ?: boxIconOption.shortLabel

    var menuExpanded by remember { mutableStateOf(false) }

    val cardSurfaceColor = MaterialTheme.colorScheme.surface
    val cardBorderColor = MaterialTheme.colorScheme.outlineVariant
    val stageBgColor = MaterialTheme.colorScheme.surfaceVariant

    Card(
        shape = RoundedCornerShape(if (compactMode) 14.dp else 16.dp),
        colors = CardDefaults.cardColors(containerColor = cardSurfaceColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .pressScaleEffect(scaleDown = 0.96f, onClick = onClick)
            .clip(RoundedCornerShape(if (compactMode) 14.dp else 16.dp))
            .border(1.dp, cardBorderColor, RoundedCornerShape(if (compactMode) 14.dp else 16.dp))
            .testTag("box_grid_${box.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Visual Box Stage (Aspect Ratio 4:3 matching Stitch design)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(if (compactMode) 1.15f else 4f / 3f)
                    .background(stageBgColor),
                contentAlignment = Alignment.Center
            ) {
                val validCoverPhoto = remember(box.primaryPhotoUri) {
                    box.primaryPhotoUri?.trim()
                        ?.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
                }
                var coverPhotoLoadFailed by remember(validCoverPhoto) { mutableStateOf(false) }
                val hasVisibleCoverPhoto = validCoverPhoto != null && !coverPhotoLoadFailed
                if (hasVisibleCoverPhoto) {
                    AsyncImage(
                        model = resolveCoilModel(validCoverPhoto!!),
                        contentDescription = box.name,
                        contentScale = ContentScale.Crop,
                        onError = { coverPhotoLoadFailed = true },
                        modifier = Modifier.fillMaxSize()
                    )
                    // Gradient Overlay for photo legibility
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                androidx.compose.ui.graphics.Brush.verticalGradient(
                                    listOf(
                                        Color.Black.copy(alpha = 0.35f),
                                        Color.Transparent,
                                        cardSurfaceColor.copy(alpha = 0.85f)
                                    )
                                )
                            )
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                androidx.compose.ui.graphics.Brush.radialGradient(
                                    listOf(tagColor.copy(alpha = 0.2f), cardSurfaceColor)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        val iconBoxSize = if (compactMode) 42.dp else 56.dp
                        Box(
                            modifier = Modifier
                                .size(iconBoxSize)
                                .clip(RoundedCornerShape(if (compactMode) 12.dp else 16.dp))
                                .background(tagColor.copy(alpha = 0.16f))
                                .border(1.dp, tagColor.copy(alpha = 0.35f), RoundedCornerShape(if (compactMode) 12.dp else 16.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = IconMapper.getBoxIcon(box.iconName),
                                contentDescription = null,
                                tint = tagColor,
                                modifier = Modifier.size(if (compactMode) 22.dp else 30.dp)
                            )
                        }
                    }
                }

                // Top-Left Representative Icon + Semantic Color Pill
                Surface(
                    shape = CircleShape,
                    color = badgeBgColor.copy(alpha = 0.94f),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        badgeContentColor.copy(alpha = 0.2f)
                    ),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(
                            start = if (compactMode) 6.dp else 8.dp,
                            top = if (compactMode) 6.dp else 8.dp,
                            end = if (compactMode) 34.dp else 44.dp
                        )
                        .testTag("box_icon_badge_${box.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(
                            horizontal = if (compactMode) 6.dp else 8.dp,
                            vertical = if (compactMode) 3.dp else 4.dp
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = boxIconOption.vector,
                            contentDescription = boxIconOption.label,
                            tint = badgeContentColor,
                            modifier = Modifier.size(if (compactMode) 10.dp else 12.dp)
                        )
                        if (!compactMode) {
                            Text(
                                text = badgeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = badgeContentColor,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Top-Right Contextual Options Menu (48dp touch target, compact visual circle)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                ) {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("box_menu_${box.id}")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (compactMode) 26.dp else 30.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isDarkTheme) Color.Black.copy(alpha = 0.65f)
                                    else cardSurfaceColor.copy(alpha = 0.88f)
                                )
                                .border(1.dp, cardBorderColor, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "Opciones de ${box.name}",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(if (compactMode) 14.dp else 16.dp)
                            )
                        }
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
                            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }

                // Bottom-Left Fragile Badge (only when isFragile == true)
                if (box.isFragile && !compactMode) {
                    FragileBoxBadge(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                            .testTag("fragile_badge_${box.id}")
                    )
                }

                // Bottom-Right Mini Objects Preview Capsule (Real Coil Photos from Room)
                val validItemPhotos = remember(itemPhotos) {
                    itemPhotos.map { it.trim() }
                        .filter { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
                }

                if (validItemPhotos.isNotEmpty() && !compactMode) {
                    val displayedPhotos = remember(validItemPhotos) {
                        validItemPhotos.take(3)
                    }
                    val remainingCount = remember(validItemPhotos) {
                        if (validItemPhotos.size > 3) validItemPhotos.size - 3 else 0
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isDarkTheme) Color(0xFF14110E).copy(alpha = 0.88f) else cardSurfaceColor.copy(alpha = 0.92f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, cardBorderColor),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                            .testTag("box_miniatures_${box.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy((-6).dp)
                        ) {
                            displayedPhotos.forEachIndexed { index, photoUri ->
                                var miniLoadFailed by remember(photoUri) { mutableStateOf(false) }
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(cardSurfaceColor)
                                        .border(1.dp, cardSurfaceColor, RoundedCornerShape(6.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (!miniLoadFailed) {
                                        AsyncImage(
                                            model = resolveCoilModel(photoUri),
                                            contentDescription = "Miniatura objeto ${index + 1}",
                                            contentScale = ContentScale.Crop,
                                            onError = { miniLoadFailed = true },
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Tag,
                                            contentDescription = null,
                                            tint = tagColor,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                            }
                            if (remainingCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (isDarkTheme) Color(0xFF222222) else stageBgColor)
                                        .border(1.dp, cardSurfaceColor, RoundedCornerShape(6.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "+$remainingCount",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Card Body (Theme-aware Information & Metrics)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (compactMode) 8.dp else 10.dp, vertical = if (compactMode) 8.dp else 10.dp),
                verticalArrangement = Arrangement.spacedBy(if (compactMode) 3.dp else 4.dp)
            ) {
                Text(
                    text = box.name,
                    style = if (compactMode) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (showZoneInCard && !box.zone.isNullOrBlank()) {
                    val zoneColor = zoneEntity?.colorHex?.let { parseColorSafe(it) } ?: tagColor
                    val zoneTextColor = remember(zoneColor, isDarkTheme) {
                        if (isDarkTheme) lerp(zoneColor, Color.White, 0.45f)
                        else lerp(zoneColor, Color.Black, 0.25f)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = if (compactMode) 0.dp else 2.dp)
                    ) {
                        Icon(
                            imageVector = IconMapper.getZoneIcon(zoneEntity?.iconKey),
                            contentDescription = null,
                            tint = zoneColor,
                            modifier = Modifier.size(if (compactMode) 11.dp else 12.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = box.zone,
                            style = MaterialTheme.typography.labelSmall,
                            color = zoneTextColor,
                            fontWeight = FontWeight.Medium,
                            fontSize = if (compactMode) 10.sp else 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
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
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Inventory2,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(if (compactMode) 11.dp else 13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (compactMode) "${boxWithCounts.itemsCount}" else "${boxWithCounts.itemsCount} objetos",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = if (compactMode) 10.sp else 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (!compactMode) {
                        Spacer(modifier = Modifier.width(4.dp))
                        when {
                            loanedCount > 0 -> {
                                val loanBg = if (isDarkTheme) Color(0xFF2B1B15) else Color(0xFFF59E0B).copy(alpha = 0.14f)
                                val loanBorder = if (isDarkTheme) Color(0xFF592F1F) else Color(0xFFF59E0B).copy(alpha = 0.4f)
                                val loanText = if (isDarkTheme) Color(0xFFFF9E80) else Color(0xFFB45309)
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = loanBg,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, loanBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Schedule,
                                            contentDescription = null,
                                            tint = loanText,
                                            modifier = Modifier.size(10.dp)
                                        )
                                        Text(
                                            text = "$loanedCount en préstamo",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = loanText,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 10.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            boxWithCounts.itemsCount == 0 && boxWithCounts.childBoxesCount == 0 -> {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = stageBgColor,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, cardBorderColor)
                                ) {
                                    Text(
                                        text = "Vacía",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 10.sp,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            boxWithCounts.itemsCount >= 10 -> {
                                val freqBg = if (isDarkTheme) Color(0xFF261E14) else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                val freqBorder = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = freqBg,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, freqBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Build,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(10.dp)
                                        )
                                        Text(
                                            text = "Frecuente",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                            }
                            else -> {
                                val activeGreen = if (isDarkTheme) Color(0xFF86EFAC) else Color(0xFF047857)
                                val activeGreenBg = if (isDarkTheme) Color(0xFF1C2618) else Color(0xFF10B981).copy(alpha = 0.14f)
                                val activeGreenBorder = if (isDarkTheme) Color(0xFF2E4822) else Color(0xFF10B981).copy(alpha = 0.35f)
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = activeGreenBg,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, activeGreenBorder)
                                ) {
                                    Text(
                                        text = "Organizada",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = activeGreen,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 10.sp,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    } else if (loanedCount > 0) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = "$loanedCount en préstamo",
                            tint = if (isDarkTheme) Color(0xFFFF9E80) else Color(0xFFB45309),
                            modifier = Modifier.size(12.dp)
                        )
                    } else if (box.isFragile) {
                        Icon(
                            imageVector = Icons.Default.WarningAmber,
                            contentDescription = "Contenido frágil",
                            tint = if (isDarkTheme) Color(0xFFFF8A65) else Color(0xFFC2410C),
                            modifier = Modifier
                                .size(13.dp)
                                .testTag("fragile_badge_${box.id}")
                        )
                    }
                }
            }
        }
    }
}

// =====================================================================
// BOX CARD (Stitch AI List View Row)
// =====================================================================
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BoxCard(
    boxWithCounts: BoxWithCounts,
    onClick: () -> Unit,
    onMove: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    itemPhotos: List<String> = emptyList(),
    zoneEntities: Map<String, ZoneEntity> = emptyMap()
) {
    val box = boxWithCounts.box
    val tagColor = remember(box.colorHex) { parseColorSafe(box.colorHex) }
    val zoneEntity = remember(box.zone, zoneEntities) {
        box.zone?.trim()?.lowercase()?.let { zoneEntities[it] }
    }
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .pressScaleEffect(scaleDown = 0.97f, onClick = onClick)
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .testTag("box_card_${box.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Semantic Accent Strip
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(tagColor)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Box thumbnail / icon stage
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(tagColor.copy(alpha = 0.18f))
                        .border(1.dp, tagColor.copy(alpha = 0.3f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    val validPhoto = remember(box.primaryPhotoUri) {
                        box.primaryPhotoUri?.trim()
                            ?.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
                    }
                    var photoLoadFailed by remember(validPhoto) { mutableStateOf(false) }
                    if (validPhoto != null && !photoLoadFailed) {
                        AsyncImage(
                            model = resolveCoilModel(validPhoto),
                            contentDescription = box.name,
                            contentScale = ContentScale.Crop,
                            onError = { photoLoadFailed = true },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = IconMapper.getBoxIcon(box.iconName),
                            contentDescription = null,
                            tint = tagColor,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = box.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (!box.description.isNullOrBlank()) {
                        Text(
                            text = box.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (box.isFragile) {
                            FragileBoxBadge(
                                modifier = Modifier.testTag("fragile_badge_${box.id}")
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Text(
                                text = "${boxWithCounts.childBoxesCount} subcajas",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }

                        val hasItems = boxWithCounts.itemsCount > 0
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (hasItems) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            border = if (hasItems) {
                                androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                            } else {
                                androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            }
                        ) {
                            Text(
                                text = "${boxWithCounts.itemsCount} objetos",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (hasItems) FontWeight.Bold else FontWeight.Normal,
                                color = if (hasItems) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }

                        if (!box.zone.isNullOrBlank()) {
                            val zoneColor = zoneEntity?.colorHex?.let { parseColorSafe(it) }
                                ?: MaterialTheme.colorScheme.primary
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = zoneColor.copy(alpha = 0.14f),
                                border = androidx.compose.foundation.BorderStroke(1.dp, zoneColor.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = IconMapper.getZoneIcon(zoneEntity?.iconKey),
                                        contentDescription = null,
                                        tint = zoneColor,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = box.zone,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (zoneEntity != null) zoneColor else MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.testTag("box_menu_${box.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Opciones de caja",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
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
                                Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }
            }
        }
    }
}

// =====================================================================
// ITEM GRID CARD
// =====================================================================
@Composable
fun ItemGridCard(
    item: ItemEntity,
    category: CategoryEntity?,
    onQuantityChange: (Int) -> Unit,
    onMove: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onLoan: () -> Unit,
    onReturnLoan: () -> Unit,
    modifier: Modifier = Modifier,
    locationLabel: String? = null,
    onClick: (() -> Unit)? = null
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val defaultCatColor = MaterialTheme.colorScheme.primary
    val catColor = remember(category?.colorHex, defaultCatColor) {
        category?.colorHex?.let { parseColorSafe(it) } ?: defaultCatColor
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .pressScaleEffect(scaleDown = 0.96f, onClick = onClick)
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .testTag("item_grid_${item.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.35f)
                    .background(catColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                val validPhoto = remember(item.primaryPhotoUri) {
                    item.primaryPhotoUri?.trim()
                        ?.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
                }
                var photoLoadFailed by remember(validPhoto) { mutableStateOf(false) }
                if (validPhoto != null && !photoLoadFailed) {
                    AsyncImage(
                        model = resolveCoilModel(validPhoto),
                        contentDescription = item.name,
                        contentScale = ContentScale.Crop,
                        onError = { photoLoadFailed = true },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(catColor.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tag,
                            contentDescription = null,
                            tint = catColor,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                // Loan banner if borrowed
                if (item.isLoaned) {
                    Surface(
                        shape = RoundedCornerShape(bottomEnd = 10.dp),
                        color = Color(0xFF2563EB),
                        modifier = Modifier.align(Alignment.TopStart)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.AssignmentInd,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "Prestado",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }

                // Options menu button
                Box(modifier = Modifier.align(Alignment.TopEnd).padding(4.dp)) {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Opciones",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        if (item.isLoaned) {
                            DropdownMenuItem(
                                text = { Text(if (item.boxId != null) "Devolver a caja" else "Marcar devuelto") },
                                leadingIcon = { Icon(Icons.Default.Restore, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onReturnLoan()
                                }
                            )
                        } else {
                            DropdownMenuItem(
                                text = { Text("Prestar objeto") },
                                leadingIcon = { Icon(Icons.Default.AssignmentInd, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onLoan()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Mover objeto") },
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
                            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }
            }

            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (category != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = IconMapper.getCategoryIcon(category.iconName, category.name),
                            contentDescription = null,
                            tint = catColor,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = category.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = catColor,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (!locationLabel.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(top = 3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Place,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = locationLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Quantity stepper with Stitch rounded buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${item.quantity} ud(s)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FilledIconButton(
                            onClick = { onQuantityChange(-1) },
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.size(26.dp)
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "Menos", modifier = Modifier.size(14.dp))
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        FilledIconButton(
                            onClick = { onQuantityChange(1) },
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier.size(26.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Más", modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
        }
    }
}

// =====================================================================
// ITEM CARD (Stitch AI List View Row)
// =====================================================================
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ItemCard(
    item: ItemEntity,
    category: CategoryEntity?,
    onQuantityChange: (Int) -> Unit,
    onMove: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onLoan: () -> Unit,
    onReturnLoan: () -> Unit,
    modifier: Modifier = Modifier,
    locationLabel: String? = null,
    onClick: (() -> Unit)? = null
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val defaultCatColor = MaterialTheme.colorScheme.primary
    val catColor = remember(category?.colorHex, defaultCatColor) {
        category?.colorHex?.let { parseColorSafe(it) } ?: defaultCatColor
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .pressScaleEffect(scaleDown = 0.97f, onClick = onClick)
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .testTag("item_card_${item.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                // Item thumbnail
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(catColor.copy(alpha = 0.16f))
                        .border(1.dp, catColor.copy(alpha = 0.3f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    val validPhoto = remember(item.primaryPhotoUri) {
                        item.primaryPhotoUri?.trim()
                            ?.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
                    }
                    var photoLoadFailed by remember(validPhoto) { mutableStateOf(false) }
                    if (validPhoto != null && !photoLoadFailed) {
                        AsyncImage(
                            model = resolveCoilModel(validPhoto),
                            contentDescription = item.name,
                            contentScale = ContentScale.Crop,
                            onError = { photoLoadFailed = true },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Tag,
                            contentDescription = null,
                            tint = catColor,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (!item.description.isNullOrBlank()) {
                        Text(
                            text = item.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }

                    if (!locationLabel.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Place,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = locationLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Loan badge if borrowed
                    if (item.isLoaned) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFF2563EB).copy(alpha = 0.15f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF2563EB).copy(alpha = 0.3f)),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AssignmentInd,
                                    contentDescription = null,
                                    tint = Color(0xFF2563EB),
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Prestado a ${item.loanedTo ?: "alguien"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF2563EB)
                                )
                            }
                        }
                    }
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("item_menu_${item.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Opciones del objeto",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        if (item.isLoaned) {
                            DropdownMenuItem(
                                text = { Text(if (item.boxId != null) "Devolver a caja" else "Marcar devuelto") },
                                leadingIcon = { Icon(Icons.Default.Restore, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onReturnLoan()
                                }
                            )
                        } else {
                            DropdownMenuItem(
                                text = { Text("Prestar objeto") },
                                leadingIcon = { Icon(Icons.Default.AssignmentInd, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onLoan()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Mover objeto") },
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
                                Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    if (category != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = catColor.copy(alpha = 0.16f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, catColor.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = IconMapper.getCategoryIcon(category.iconName, category.name),
                                    contentDescription = null,
                                    tint = catColor,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = category.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = catColor
                                )
                            }
                        }
                    }

                    if (item.tags.isNotBlank()) {
                        TagUtils.parseTags(item.tags).take(2).forEach { tag ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Text(
                                    text = "#$tag",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Stepper in pill container
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    FilledIconButton(
                        onClick = { onQuantityChange(-1) },
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier.size(28.dp).testTag("decrease_qty_${item.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Remove,
                            contentDescription = "Restar unidad",
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Text(
                        text = "${item.quantity}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    )

                    FilledIconButton(
                        onClick = { onQuantityChange(1) },
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier.size(28.dp).testTag("increase_qty_${item.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Añadir unidad",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

data class ItemDenseLocationInfo(
    val locationText: String,
    val boxCode: String?,
    val isSubBox: Boolean,
    val hasBox: Boolean
)

private fun String?.cleanZoneLabel(): String? =
    this?.trim()?.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }

fun resolveItemDenseLocation(
    item: ItemEntity,
    boxMap: Map<String, BoxEntity>
): ItemDenseLocationInfo {
    val boxId = item.boxId
    val targetBox = boxId?.let { boxMap[it] }
    if (targetBox != null) {
        val chainBottomUp = ArrayList<BoxEntity>()
        val visited = HashSet<String>()
        var cursor: BoxEntity? = targetBox
        while (cursor != null && visited.add(cursor.id)) {
            chainBottomUp.add(cursor)
            cursor = cursor.parentBoxId?.let { boxMap[it] }
        }
        val chain = chainBottomUp.asReversed()
        val effectiveZone = chain.firstNotNullOfOrNull { it.zone.cleanZoneLabel() }
            ?: item.zone.cleanZoneLabel()
        val boxChainPath = chain.joinToString(" › ") { it.name }
        val fullPath = if (effectiveZone != null) {
            "$effectiveZone › $boxChainPath"
        } else {
            "Sin zona › $boxChainPath"
        }
        return ItemDenseLocationInfo(
            locationText = fullPath,
            boxCode = formatBoxCode(targetBox.id),
            isSubBox = chain.size > 1,
            hasBox = true
        )
    }

    val itemZone = item.zone.cleanZoneLabel()
    val looseLocation = if (itemZone != null) "$itemZone · Sin caja" else "Sin caja"
    return ItemDenseLocationInfo(
        locationText = looseLocation,
        boxCode = null,
        isSubBox = false,
        hasBox = false
    )
}

// =====================================================================
// ITEM DENSE ROW (Catálogo: Todos los Objetos — Lista Densa AMOLED)
// =====================================================================
@Composable
fun ItemDenseRow(
    item: ItemEntity,
    category: CategoryEntity?,
    boxMap: Map<String, BoxEntity>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val rowBgColor = if (isDarkTheme) Color(0xFF141414) else MaterialTheme.colorScheme.surface
    val rowBorderColor = if (isDarkTheme) Color(0xFF262626) else MaterialTheme.colorScheme.outlineVariant
    val primaryAccent = if (isDarkTheme) Color(0xFFFFB77C) else MaterialTheme.colorScheme.primary
    val catColor = remember(category?.colorHex, primaryAccent) {
        category?.colorHex?.let { parseColorSafe(it, fallback = primaryAccent) } ?: primaryAccent
    }
    val locationInfo = remember(item.boxId, item.zone, boxMap) {
        resolveItemDenseLocation(item, boxMap)
    }

    val validPhoto = remember(item.primaryPhotoUri) {
        item.primaryPhotoUri?.trim()
            ?.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
    }
    var photoLoadFailed by remember(validPhoto) { mutableStateOf(false) }

    val availableGreen = if (isDarkTheme) Color(0xFF4ADE80) else Color(0xFF15803D)
    val availableBg = if (isDarkTheme) Color(0xFF0E2417) else Color(0xFF16A34A).copy(alpha = 0.12f)
    val availableBorder = if (isDarkTheme) Color(0xFF1D4D31) else Color(0xFF16A34A).copy(alpha = 0.35f)

    val loanedTextColor = if (isDarkTheme) Color(0xFFFF9E80) else Color(0xFFC2410C)
    val loanedBg = if (isDarkTheme) Color(0xFF2B1810) else Color(0xFFFFF3E0)
    val loanedBorder = if (isDarkTheme) Color(0xFF5A2E1D) else Color(0xFFFF9E80).copy(alpha = 0.6f)

    val unitsLabel = if (item.quantity == 1) "1 ud" else "${item.quantity} uds"
    val loanedLabel = remember(item.isLoaned, item.loanedTo) {
        val borrower = item.loanedTo?.trim()?.takeIf { it.isNotEmpty() }
        if (borrower != null) "Prestado · $borrower" else "Prestado"
    }

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = rowBgColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDarkTheme) 0.dp else 1.dp),
        border = BorderStroke(1.dp, rowBorderColor),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .pressScaleEffect(scaleDown = 0.985f, onClick = onClick)
            .clip(RoundedCornerShape(12.dp))
            .testTag("item_dense_${item.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Franja lateral de color de categoría (4 dp)
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(catColor)
                    .testTag("item_dense_stripe_${item.id}")
            )

            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Miniatura 40 x 40 dp con fallback a icono de categoría o etiqueta
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (isDarkTheme) Color(0xFF1E1E1E) else catColor.copy(alpha = 0.12f)
                        )
                        .border(
                            width = 1.dp,
                            color = if (isDarkTheme) Color(0xFF2E2E2E) else catColor.copy(alpha = 0.25f),
                            shape = RoundedCornerShape(8.dp)
                        )
                        .testTag("item_dense_thumb_${item.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    if (validPhoto != null && !photoLoadFailed) {
                        AsyncImage(
                            model = resolveCoilModel(validPhoto),
                            contentDescription = item.name,
                            contentScale = ContentScale.Crop,
                            onError = { photoLoadFailed = true },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = if (category != null) {
                                IconMapper.getCategoryIcon(category.iconName, category.name)
                            } else {
                                Icons.Default.Tag
                            },
                            contentDescription = category?.name ?: item.name,
                            tint = catColor,
                            modifier = Modifier
                                .size(20.dp)
                                .testTag("item_dense_fallback_icon_${item.id}")
                        )
                    }
                }

                // Contenido principal: Nombre + Estado (línea 1), Cantidad + Código caja + Ruta ubicación (línea 2)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = item.name,
                            fontSize = 14.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isDarkTheme) Color(0xFFF5F5F5) else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("item_dense_name_${item.id}")
                        )

                        // Indicador de disponibilidad o préstamo
                        if (item.isLoaned) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = loanedBg,
                                border = BorderStroke(1.dp, loanedBorder),
                                modifier = Modifier.testTag("item_dense_status_${item.id}")
                            ) {
                                Text(
                                    text = loanedLabel,
                                    fontSize = 10.sp,
                                    lineHeight = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = loanedTextColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .widthIn(max = 120.dp)
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = availableBg,
                                border = BorderStroke(1.dp, availableBorder),
                                modifier = Modifier.testTag("item_dense_status_${item.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(availableGreen)
                                    )
                                    Text(
                                        text = "Disponible",
                                        fontSize = 10.sp,
                                        lineHeight = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = availableGreen,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Cantidad de unidades
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = if (isDarkTheme) Color(0xFF241B14) else primaryAccent.copy(alpha = 0.12f),
                            border = BorderStroke(
                                1.dp,
                                if (isDarkTheme) Color(0xFF3E2B1C) else primaryAccent.copy(alpha = 0.30f)
                            ),
                            modifier = Modifier.testTag("item_dense_qty_${item.id}")
                        ) {
                            Text(
                                text = unitsLabel,
                                fontSize = 10.sp,
                                lineHeight = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryAccent,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }

                        // Código identificable de caja cuando el objeto pertenece a una caja
                        if (locationInfo.boxCode != null) {
                            Surface(
                                shape = RoundedCornerShape(5.dp),
                                color = if (isDarkTheme) Color(0xFF1F1F1F) else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(
                                    1.dp,
                                    if (isDarkTheme) Color(0xFF333333) else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier.testTag("item_dense_box_code_${item.id}")
                            ) {
                                Text(
                                    text = locationInfo.boxCode,
                                    fontSize = 10.sp,
                                    lineHeight = 12.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isDarkTheme) Color(0xFFE5E5E5) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }

                        // Ruta de ubicación: zona, caja y subcaja o suelto sin caja
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = if (locationInfo.isSubBox) Icons.Default.FolderOpen else Icons.Default.Place,
                                contentDescription = null,
                                tint = if (locationInfo.hasBox) primaryAccent.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = locationInfo.locationText,
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
                                color = if (isDarkTheme) Color(0xFFA3A3A3) else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("item_dense_location_${item.id}")
                            )
                        }
                    }
                }

                // Indicador de navegación a la ficha del objeto
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "Ver detalle de ${item.name}",
                    tint = if (isDarkTheme) Color(0xFF737373) else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(18.dp)
                        .testTag("item_dense_chevron_${item.id}")
                )
            }
        }
    }
}

