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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewDay
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.example.data.local.dao.BoxWithCounts
import com.example.data.local.dao.BoxWithDetails
import com.example.data.local.entity.BoxEntity
import com.example.data.local.entity.ZoneEntity
import com.example.domain.model.BoxDisplayFormat
import com.example.domain.model.BoxGroupingMode

fun displayFormatIcon(format: BoxDisplayFormat): ImageVector {
    return when (format) {
        BoxDisplayFormat.DOSSIER -> Icons.Default.ViewDay
        BoxDisplayFormat.CUADRICULA -> Icons.Default.GridView
        BoxDisplayFormat.LISTA_DENSA -> Icons.AutoMirrored.Filled.FormatListBulleted
    }
}

internal fun formatSubtitleForPopover(
    format: BoxDisplayFormat,
    groupingMode: BoxGroupingMode,
    gridColumns: Int,
    showGroupingSection: Boolean
): String {
    val safeCols = if (gridColumns == 3) 3 else 2
    if (!showGroupingSection) {
        return when (format) {
            BoxDisplayFormat.DOSSIER -> "Tarjetas expandidas con contenido"
            BoxDisplayFormat.CUADRICULA -> "$safeCols columnas con foto y etiquetas"
            BoxDisplayFormat.LISTA_DENSA -> format.description
        }
    }
    return when (groupingMode) {
        BoxGroupingMode.POR_ZONAS -> when (format) {
            BoxDisplayFormat.DOSSIER -> "Tarjetas expandidas por zona"
            BoxDisplayFormat.CUADRICULA -> "$safeCols columnas con foto de portada"
            BoxDisplayFormat.LISTA_DENSA -> "Escaneo rápido por zona y caja"
        }
        BoxGroupingMode.TODAS_LAS_CAJAS -> when (format) {
            BoxDisplayFormat.DOSSIER -> "Tarjetas expandidas con contenido"
            BoxDisplayFormat.CUADRICULA -> "$safeCols columnas con foto y etiquetas"
            BoxDisplayFormat.LISTA_DENSA -> "Escaneo rápido y compacto"
        }
        BoxGroupingMode.OBJETOS -> when (format) {
            BoxDisplayFormat.DOSSIER -> "Tarjetas con ruta de caja y estado"
            BoxDisplayFormat.CUADRICULA -> "$safeCols columnas con foto, caja y uds"
            BoxDisplayFormat.LISTA_DENSA -> "Escaneo rápido por nombre y caja"
        }
    }
}

@Composable
fun ViewSettingsPopover(
    expanded: Boolean,
    groupingMode: BoxGroupingMode,
    displayFormat: BoxDisplayFormat,
    gridColumns: Int,
    activeZonesCount: Int,
    totalBoxesCount: Int,
    showGroupingSection: Boolean,
    onSelectGrouping: (BoxGroupingMode) -> Unit,
    onSelectFormat: (BoxDisplayFormat) -> Unit,
    onDismiss: () -> Unit,
    totalItemsCount: Int = 0,
    totalUnitsCount: Int = 0
) {
    if (!expanded) return

    Popup(
        alignment = Alignment.TopEnd,
        offset = IntOffset(0, 12),
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true)
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 14.dp,
            tonalElevation = 6.dp,
            modifier = Modifier
                .widthIn(min = 308.dp, max = 348.dp)
                .padding(end = 4.dp)
                .testTag("view_settings_popover")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "CONFIGURACIÓN DE VISTA",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            letterSpacing = 0.6.sp
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .testTag("popover_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Cerrar configuración de vista",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

                // Sección 1: Agrupación de 3 vías (Zonas, Cajas, Objetos)
                if (showGroupingSection) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "AGRUPACIÓN",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                letterSpacing = 0.5.sp
                            )
                            Text(
                                text = groupingMode.activeStatusLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag("popover_grouping_active_label")
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                GroupingSegmentButton(
                                    label = "Zonas ($activeZonesCount)",
                                    icon = Icons.Default.LocationOn,
                                    selected = groupingMode == BoxGroupingMode.POR_ZONAS,
                                    onClick = {
                                        onSelectGrouping(BoxGroupingMode.POR_ZONAS)
                                        onDismiss()
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("popover_grouping_por_zonas")
                                )
                                GroupingSegmentButton(
                                    label = "Cajas ($totalBoxesCount)",
                                    icon = Icons.Default.Inventory2,
                                    selected = groupingMode == BoxGroupingMode.TODAS_LAS_CAJAS,
                                    onClick = {
                                        onSelectGrouping(BoxGroupingMode.TODAS_LAS_CAJAS)
                                        onDismiss()
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("popover_grouping_todas")
                                )
                                GroupingSegmentButton(
                                    label = "Objetos ($totalItemsCount)",
                                    icon = Icons.Default.Category,
                                    selected = groupingMode == BoxGroupingMode.OBJETOS,
                                    onClick = {
                                        onSelectGrouping(BoxGroupingMode.OBJETOS)
                                        onDismiss()
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("popover_grouping_objetos")
                                )
                            }
                        }
                    }

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                        thickness = 1.dp
                    )
                }

                // Sección 2: Formato Visual
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "FORMATO VISUAL",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            letterSpacing = 0.5.sp
                        )
                        Text(
                            text = if (showGroupingSection) groupingMode.formatScopeBadge else "Vista de Subcajas",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 10.sp,
                            modifier = Modifier.testTag("popover_format_scope_badge")
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        BoxDisplayFormat.entries.forEach { format ->
                            val isSelected = displayFormat == format
                            val subtitle = formatSubtitleForPopover(
                                format = format,
                                groupingMode = groupingMode,
                                gridColumns = gridColumns,
                                showGroupingSection = showGroupingSection
                            )

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                } else {
                                    Color.Transparent
                                },
                                border = if (isSelected) {
                                    BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                                } else {
                                    null
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onSelectFormat(format)
                                        onDismiss()
                                    }
                                    .testTag("popover_format_${format.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                if (isSelected) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.surfaceVariant
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = displayFormatIcon(format),
                                            contentDescription = null,
                                            tint = if (isSelected) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = format.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (isSelected) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                                                ) {
                                                    Text(
                                                        text = "Activa",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        fontSize = 10.sp,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.surfaceVariant
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = "Seleccionado",
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Footer info
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val footerText = if (!showGroupingSection) {
                        "$totalBoxesCount subcajas"
                    } else {
                        when (groupingMode) {
                            BoxGroupingMode.POR_ZONAS -> {
                                val boxWord = if (totalBoxesCount == 1) "caja" else "cajas"
                                "Zonas activas: $activeZonesCount · $totalBoxesCount $boxWord"
                            }
                            BoxGroupingMode.TODAS_LAS_CAJAS -> "Cajas activas: $totalBoxesCount"
                            BoxGroupingMode.OBJETOS -> "Objetos activos: $totalItemsCount · $totalUnitsCount uds"
                        }
                    }
                    Text(
                        text = footerText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("popover_footer_count")
                    )
                    Text(
                        text = "Aplicación inmediata",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                    )
                }
            }
        }
    }
}

@Composable
private fun GroupingSegmentButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        shadowElevation = if (selected) 2.dp else 0.dp,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Renderiza una colección de cajas según el formato visual activo (DOSSIER, CUADRICULA con 2 o 3 columnas, LISTA_DENSA).
 * Usado en Por Zonas, Todas las Cajas y dentro de Subcajas.
 */
@Composable
fun BoxesFormatSection(
    boxes: List<BoxWithDetails>,
    displayFormat: BoxDisplayFormat,
    gridColumns: Int,
    loanedCountsByBox: Map<String, Int>,
    showZoneInCards: Boolean,
    onBoxClick: (String) -> Unit,
    onMoveBox: (BoxEntity) -> Unit,
    onEditBox: (BoxEntity) -> Unit,
    onDeleteBox: (BoxWithDetails) -> Unit,
    groupingMode: BoxGroupingMode = BoxGroupingMode.POR_ZONAS,
    zoneNameForAddAction: String? = null,
    onAddBoxToZone: (() -> Unit)? = null,
    zoneEntities: Map<String, ZoneEntity> = emptyMap(),
    showZoneInGridCards: Boolean = true,
    modifier: Modifier = Modifier
) {
    val safeCols = if (gridColumns == 3) 3 else 2

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (displayFormat == BoxDisplayFormat.LISTA_DENSA) 8.dp else 10.dp)
    ) {
        when (displayFormat) {
            BoxDisplayFormat.DOSSIER -> {
                boxes.forEach { bwd ->
                    BoxDossierCard(
                        boxWithDetails = bwd,
                        groupingMode = groupingMode,
                        loanedCount = loanedCountsByBox[bwd.box.id] ?: 0,
                        showZoneChip = showZoneInCards,
                        zoneEntities = zoneEntities,
                        onClick = { onBoxClick(bwd.box.id) },
                        onMove = { onMoveBox(bwd.box) },
                        onEdit = { onEditBox(bwd.box) },
                        onDelete = { onDeleteBox(bwd) }
                    )
                }
            }

            BoxDisplayFormat.LISTA_DENSA -> {
                boxes.forEach { bwd ->
                    BoxDenseCard(
                        boxWithCounts = bwd.toBoxWithCounts(),
                        loanedCount = loanedCountsByBox[bwd.box.id] ?: 0,
                        showZoneText = showZoneInCards,
                        zoneEntities = zoneEntities,
                        onClick = { onBoxClick(bwd.box.id) },
                        onMove = { onMoveBox(bwd.box) },
                        onEdit = { onEditBox(bwd.box) },
                        onDelete = { onDeleteBox(bwd) }
                    )
                }
                if (onAddBoxToZone != null && zoneNameForAddAction != null) {
                    ZoneWideAddBoxBar(
                        zoneName = zoneNameForAddAction,
                        onClick = onAddBoxToZone
                    )
                }
            }

            BoxDisplayFormat.CUADRICULA -> {
                val chunkedBoxes = boxes.chunked(safeCols)
                chunkedBoxes.forEachIndexed { rowIndex, rowBoxes ->
                    val isLastRow = rowIndex == chunkedBoxes.lastIndex
                    val hasRemainder = rowBoxes.size < safeCols
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(if (safeCols == 3) 8.dp else 10.dp)
                    ) {
                        rowBoxes.forEach { bwd ->
                            Box(modifier = Modifier.weight(1f)) {
                                BoxGridCard(
                                    boxWithCounts = bwd.toBoxWithCounts(),
                                    itemPhotos = bwd.itemPhotoUris,
                                    loanedCount = loanedCountsByBox[bwd.box.id] ?: 0,
                                    compactMode = safeCols >= 3,
                                    zoneEntities = zoneEntities,
                                    showZoneInCard = showZoneInGridCards,
                                    onClick = { onBoxClick(bwd.box.id) },
                                    onMove = { onMoveBox(bwd.box) },
                                    onEdit = { onEditBox(bwd.box) },
                                    onDelete = { onDeleteBox(bwd) }
                                )
                            }
                        }

                        if (hasRemainder) {
                            val remainingSlots = safeCols - rowBoxes.size
                            if (isLastRow && onAddBoxToZone != null && zoneNameForAddAction != null) {
                                ZoneGridAddBoxCard(
                                    zoneName = zoneNameForAddAction,
                                    compactMode = safeCols >= 3,
                                    onClick = onAddBoxToZone,
                                    modifier = Modifier.weight(1f)
                                )
                                repeat(remainingSlots - 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            } else {
                                repeat(remainingSlots) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                if (onAddBoxToZone != null && zoneNameForAddAction != null && boxes.size % safeCols == 0) {
                    ZoneWideAddBoxBar(
                        zoneName = zoneNameForAddAction,
                        onClick = onAddBoxToZone
                    )
                }
            }
        }
    }
}

@Composable
private fun ZoneGridAddBoxCard(
    zoneName: String,
    compactMode: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(if (compactMode) 14.dp else 16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .clip(RoundedCornerShape(if (compactMode) 14.dp else 16.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (compactMode) 10.dp else 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(if (compactMode) 36.dp else 46.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Asignar caja",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(if (compactMode) 20.dp else 24.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (compactMode) "Asignar" else "Asignar Caja",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = if (compactMode) zoneName else "Añadir a $zoneName",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ZoneWideAddBoxBar(
    zoneName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Añadir caja a $zoneName",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

/**
 * Extensión para renderizar colecciones de cajas directamente en un LazyColumn con reciclado nativo.
 */
fun androidx.compose.foundation.lazy.LazyListScope.boxesFormatItems(
    boxes: List<BoxWithDetails>,
    displayFormat: BoxDisplayFormat,
    gridColumns: Int,
    loanedCountsByBox: Map<String, Int>,
    showZoneInCards: Boolean,
    groupingMode: BoxGroupingMode = BoxGroupingMode.POR_ZONAS,
    keyPrefix: String = "box",
    zoneEntities: Map<String, ZoneEntity> = emptyMap(),
    showZoneInGridCards: Boolean = true,
    itemModifier: Modifier = Modifier,
    onBoxClick: (String) -> Unit,
    onMoveBox: (BoxEntity) -> Unit,
    onEditBox: (BoxEntity) -> Unit,
    onDeleteBox: (BoxWithDetails) -> Unit
) {
    val safeCols = if (gridColumns == 3) 3 else 2
    when (displayFormat) {
        BoxDisplayFormat.DOSSIER -> {
            items(
                count = boxes.size,
                key = { idx -> "${keyPrefix}_dossier_${boxes[idx].box.id}" }
            ) { idx ->
                val bwd = boxes[idx]
                BoxDossierCard(
                    boxWithDetails = bwd,
                    groupingMode = groupingMode,
                    loanedCount = loanedCountsByBox[bwd.box.id] ?: 0,
                    showZoneChip = showZoneInCards,
                    zoneEntities = zoneEntities,
                    onClick = { onBoxClick(bwd.box.id) },
                    onMove = { onMoveBox(bwd.box) },
                    onEdit = { onEditBox(bwd.box) },
                    onDelete = { onDeleteBox(bwd) },
                    modifier = itemModifier
                )
            }
        }

        BoxDisplayFormat.LISTA_DENSA -> {
            items(
                count = boxes.size,
                key = { idx -> "${keyPrefix}_dense_${boxes[idx].box.id}" }
            ) { idx ->
                val bwd = boxes[idx]
                BoxDenseCard(
                    boxWithCounts = bwd.toBoxWithCounts(),
                    loanedCount = loanedCountsByBox[bwd.box.id] ?: 0,
                    showZoneText = showZoneInCards,
                    zoneEntities = zoneEntities,
                    onClick = { onBoxClick(bwd.box.id) },
                    onMove = { onMoveBox(bwd.box) },
                    onEdit = { onEditBox(bwd.box) },
                    onDelete = { onDeleteBox(bwd) },
                    modifier = itemModifier
                )
            }
        }

        BoxDisplayFormat.CUADRICULA -> {
            val chunked = boxes.chunked(safeCols)
            items(
                count = chunked.size,
                key = { rowIdx -> "${keyPrefix}_grid_${chunked[rowIdx].joinToString("_") { it.box.id }}" }
            ) { rowIdx ->
                val rowBoxes = chunked[rowIdx]
                Row(
                    modifier = itemModifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(if (safeCols == 3) 8.dp else 10.dp)
                ) {
                    rowBoxes.forEach { bwd ->
                        Box(modifier = Modifier.weight(1f)) {
                            BoxGridCard(
                                boxWithCounts = bwd.toBoxWithCounts(),
                                itemPhotos = bwd.itemPhotoUris,
                                loanedCount = loanedCountsByBox[bwd.box.id] ?: 0,
                                compactMode = safeCols >= 3,
                                zoneEntities = zoneEntities,
                                showZoneInCard = showZoneInGridCards,
                                onClick = { onBoxClick(bwd.box.id) },
                                onMove = { onMoveBox(bwd.box) },
                                onEdit = { onEditBox(bwd.box) },
                                onDelete = { onDeleteBox(bwd) }
                            )
                        }
                    }
                    repeat(safeCols - rowBoxes.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
