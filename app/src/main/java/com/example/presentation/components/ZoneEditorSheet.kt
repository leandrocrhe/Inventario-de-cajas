package com.example.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLocation
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.ZoneEntity

/**
 * Bottom sheet unificado para Crear ("Nueva Zona de Almacén") y Editar ("Editar Zona")
 * con nombre, descripción/ubicación exacta, selector espacial 4x2 (+ Más espacios),
 * paleta cromática de 7 tonos y vista previa en vivo (sin QR).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZoneEditorSheet(
    zoneToEdit: ZoneEntity?,
    existingZones: List<ZoneEntity>,
    boxesCountInZone: Int = 0,
    onSave: (name: String, description: String, iconKey: String, colorHex: String) -> Unit,
    onDismiss: () -> Unit
) {
    val isEditing = zoneToEdit != null
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by remember(zoneToEdit?.name) { mutableStateOf(zoneToEdit?.name.orEmpty()) }
    var description by remember(zoneToEdit?.name) { mutableStateOf(zoneToEdit?.description.orEmpty()) }
    var selectedIconKey by remember(zoneToEdit?.name) {
        mutableStateOf(IconMapper.getZoneIconOption(zoneToEdit?.iconKey).key)
    }
    var selectedColorHex by remember(zoneToEdit?.name) {
        val raw = zoneToEdit?.colorHex?.takeIf { it.isNotBlank() } ?: ZONE_COLOR_OPTIONS.first().hex
        mutableStateOf(raw)
    }
    var showMoreSpaces by remember(zoneToEdit?.name) {
        mutableStateOf(
            IconMapper.additionalZoneIcons.any { it.key.equals(selectedIconKey, ignoreCase = true) }
        )
    }
    var nameTouched by remember(zoneToEdit?.name) { mutableStateOf(false) }

    val cleanName = name.trim()
    val isInvalidReservedName = cleanName.equals("null", ignoreCase = true) ||
        cleanName.equals("sin zona asignada", ignoreCase = true)
    val duplicateZone = remember(cleanName, existingZones, zoneToEdit?.name) {
        if (cleanName.isBlank()) null
        else existingZones.firstOrNull { candidate ->
            candidate.name.equals(cleanName, ignoreCase = true) &&
                !(isEditing && candidate.name.equals(zoneToEdit?.name, ignoreCase = true))
        }
    }

    val validationError: String? = when {
        cleanName.isBlank() -> if (nameTouched) "El nombre de la zona es obligatorio" else null
        isInvalidReservedName -> "Elige un nombre válido para la zona"
        duplicateZone != null -> "Ya existe otra zona llamada «${duplicateZone.name}»"
        else -> null
    }
    val canSave = cleanName.isNotBlank() && !isInvalidReservedName && duplicateZone == null

    val selectedColor = remember(selectedColorHex) { parseColorSafe(selectedColorHex) }
    val selectedIconOption = remember(selectedIconKey) { IconMapper.getZoneIconOption(selectedIconKey) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (showMoreSpaces) 180f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "zone_icons_chevron"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        modifier = Modifier.testTag("zone_editor_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Cabecera
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(selectedColor.copy(alpha = 0.16f))
                            .border(1.dp, selectedColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isEditing) selectedIconOption.vector else Icons.Default.AddLocation,
                            contentDescription = null,
                            tint = selectedColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (isEditing) "Editar Zona" else "Nueva Zona de Almacén",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isEditing) {
                                "Personaliza la ubicación física y su apariencia"
                            } else {
                                "Organiza tus cajas en un espacio físico identificable"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .testTag("close_zone_editor_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Cerrar",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Campo Nombre
            OutlinedTextField(
                value = name,
                onValueChange = {
                    nameTouched = true
                    name = it
                },
                label = { Text("Nombre de la zona *") },
                placeholder = { Text("ej. Trastero Principal, Garaje Norte…") },
                singleLine = true,
                isError = validationError != null,
                supportingText = validationError?.let { err ->
                    { Text(err, color = MaterialTheme.colorScheme.error) }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("zone_name_input")
            )

            // Campo Descripción / Ubicación exacta
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Descripción / Ubicación exacta") },
                placeholder = { Text("ej. Estantería A (Metálica industrial)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("zone_description_input")
            )

            // Selector espacial de iconos (4x2 + Más espacios)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Icono espacial",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = RoundedCornerShape(9999.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, selectedColor.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = selectedIconOption.vector,
                                contentDescription = null,
                                tint = selectedColor,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = selectedIconOption.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconMapper.primaryZoneIcons.chunked(4).forEach { rowIcons ->
                        ZoneIconGridRow(
                            rowIcons = rowIcons,
                            selectedIconKey = selectedIconKey,
                            accentColor = selectedColor,
                            onSelectIcon = { selectedIconKey = it }
                        )
                    }

                    AnimatedVisibility(
                        visible = showMoreSpaces,
                        enter = expandVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                        exit = shrinkVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            IconMapper.additionalZoneIcons.chunked(4).forEach { rowIcons ->
                                ZoneIconGridRow(
                                    rowIcons = rowIcons,
                                    selectedIconKey = selectedIconKey,
                                    accentColor = selectedColor,
                                    onSelectIcon = { selectedIconKey = it }
                                )
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showMoreSpaces = !showMoreSpaces }
                        .testTag("toggle_more_zone_icons")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (showMoreSpaces) "- Menos espacios" else "+ Más espacios (${IconMapper.additionalZoneIcons.size})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Default.ExpandMore,
                            contentDescription = if (showMoreSpaces) "Mostrar menos espacios" else "Mostrar más espacios",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .size(18.dp)
                                .rotate(chevronRotation)
                        )
                    }
                }
            }

            // Color de zona (7 opciones con etiqueta y check)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Color de zona",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    ZONE_COLOR_OPTIONS.forEach { colorOption ->
                        val swatchColor = remember(colorOption.hex) { parseColorSafe(colorOption.hex) }
                        val isSelected = selectedColorHex.equals(colorOption.hex, ignoreCase = true)
                        val checkTint = if (swatchColor.luminance() > 0.62f) Color(0xFF1A1410) else Color.White

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(
                                    role = Role.RadioButton,
                                    onClickLabel = colorOption.label
                                ) {
                                    selectedColorHex = colorOption.hex
                                }
                                .padding(vertical = 4.dp)
                                .semantics {
                                    selected = isSelected
                                    contentDescription = colorOption.label
                                }
                                .testTag("zone_color_${colorOption.hex}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant
                                        },
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = checkTint,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Text(
                                text = colorOption.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Vista Previa en vivo (sin QR)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("zone_preview_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "VISTA\nPREVIA",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = selectedColor.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, selectedColor.copy(alpha = 0.45f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = selectedIconOption.vector,
                                    contentDescription = null,
                                    tint = selectedColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = cleanName.ifBlank { "Nombre de zona" },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (description.isNotBlank()) {
                                        Text(
                                            text = description.trim(),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Text(
                                    text = "$boxesCountInZone ${if (boxesCountInZone == 1) "caja" else "cajas"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 10.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Botones inferiores 1:2 (Cancelar / Guardar)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("cancel_zone_editor_button")
                ) {
                    Text(
                        text = "Cancelar",
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Button(
                    onClick = {
                        if (canSave) {
                            onSave(
                                cleanName,
                                description.trim(),
                                selectedIconKey,
                                selectedColorHex
                            )
                        }
                    },
                    enabled = canSave,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(2f)
                        .heightIn(min = 48.dp)
                        .testTag("save_zone_button")
                ) {
                    Text(
                        text = if (isEditing) "Guardar Cambios" else "Guardar Zona",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun ZoneIconGridRow(
    rowIcons: List<ZoneIconOption>,
    selectedIconKey: String,
    accentColor: Color,
    onSelectIcon: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        rowIcons.forEach { option ->
            val isSelected = selectedIconKey.equals(option.key, ignoreCase = true)
            val cellBg by animateColorAsState(
                targetValue = if (isSelected) accentColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "zone_icon_cell_bg"
            )
            val cellBorder by animateColorAsState(
                targetValue = if (isSelected) accentColor else MaterialTheme.colorScheme.outlineVariant,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "zone_icon_cell_border"
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = cellBg,
                border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, cellBorder),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 64.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(
                        role = Role.RadioButton,
                        onClickLabel = option.label
                    ) {
                        onSelectIcon(option.key)
                    }
                    .semantics {
                        selected = isSelected
                        contentDescription = option.label
                    }
                    .testTag("zone_icon_${option.key}")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = option.vector,
                        contentDescription = null,
                        tint = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = option.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
        repeat(4 - rowIcons.size) {
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}
