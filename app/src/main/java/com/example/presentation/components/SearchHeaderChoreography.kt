package com.example.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp as lerpDp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.BoxEntity
import com.example.data.local.entity.ItemEntity
import com.example.domain.model.BoxDisplayFormat
import com.example.domain.model.BoxGroupingMode
import com.example.domain.util.TagUtils

/**
 * Constantes de movimiento y curvas Material 3 para la coreografía de cabecera,
 * búsqueda rápida y filtros avanzados.
 */
object SearchMotion {
    const val ENTER_DURATION_MS = 250
    const val CLEARANCE_DURATION_MS = 80
    const val STAGGER_DELAY_MS = 120
    const val STAGGER_DURATION_MS = 130
    const val FILTER_ACCORDION_DURATION_MS = 220
    const val EXIT_DURATION_MS = 200
    const val TEXT_CLEAR_DURATION_MS = 120

    val EmphasizedEnterEasing: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val EmphasizedExitEasing: Easing = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)
}

fun computeActiveSearchTags(
    selectedTags: Set<String>,
    itemsInInventory: List<ItemEntity>
): Set<String> {
    val activeTagLowerSet = TagUtils.computeTagStats(itemsInInventory)
        .map { it.name.lowercase() }
        .toSet()
    return selectedTags.filter { it.lowercase() in activeTagLowerSet }.toSet()
}

fun countActiveSearchFilters(
    selectedZone: String?,
    selectedCategories: Set<String>,
    effectiveSelectedTags: Set<String>,
    selectedStatus: String?
): Int {
    return (if (selectedZone != null) 1 else 0) +
        selectedCategories.size +
        effectiveSelectedTags.size +
        (if (selectedStatus != null) 1 else 0)
}

fun computeMatchingSearchBoxes(
    allBoxes: List<BoxEntity>,
    searchQuery: String,
    selectedZone: String?,
    selectedCategories: Set<String>,
    effectiveSelectedTags: Set<String>,
    selectedStatus: String?,
    selectedSort: BoxSortOption,
    itemsInInventory: List<ItemEntity>
): List<BoxEntity> {
    val query = searchQuery.trim().lowercase()

    val filtered = allBoxes.filter { box ->
        val matchesQuery = if (query.isBlank()) {
            true
        } else {
            box.name.lowercase().contains(query) ||
                (box.zone?.lowercase()?.contains(query) == true) ||
                (box.description?.lowercase()?.contains(query) == true) ||
                itemsInInventory.any {
                    it.boxId == box.id && (
                        it.name.lowercase().contains(query) ||
                            (it.description?.lowercase()?.contains(query) == true) ||
                            it.tags.lowercase().contains(query)
                        )
                }
        }

        val matchesZone = if (selectedZone == null) {
            true
        } else if (selectedZone == "Sin zona asignada") {
            box.zone.isNullOrBlank() || box.zone.equals("null", ignoreCase = true)
        } else {
            box.zone?.equals(selectedZone, ignoreCase = true) == true
        }

        val matchesCategory = if (selectedCategories.isEmpty()) {
            true
        } else {
            val boxItems = itemsInInventory.filter { it.boxId == box.id }
            boxItems.any { it.categoryId in selectedCategories }
        }

        val matchesTag = if (effectiveSelectedTags.isEmpty()) {
            true
        } else {
            val boxItems = itemsInInventory.filter { it.boxId == box.id }
            boxItems.any { item ->
                val itemTagsLower = TagUtils.parseTags(item.tags).map { it.lowercase() }.toSet()
                effectiveSelectedTags.any { it.lowercase() in itemTagsLower }
            }
        }

        val matchesStatus = when (selectedStatus) {
            "Frecuente" -> itemsInInventory.count { it.boxId == box.id } >= 5
            "En préstamo" -> itemsInInventory.any { it.boxId == box.id && it.isLoaned }
            "Casi lleno (>80%)" -> itemsInInventory.count { it.boxId == box.id } >= 8
            else -> true
        }

        matchesQuery && matchesZone && matchesCategory && matchesTag && matchesStatus
    }

    return when (selectedSort) {
        BoxSortOption.RELEVANCE -> {
            if (query.isBlank()) {
                filtered
            } else {
                filtered.sortedWith(
                    compareByDescending<BoxEntity> { it.name.lowercase().contains(query) }
                        .thenByDescending { box -> itemsInInventory.count { it.boxId == box.id } }
                )
            }
        }
        BoxSortOption.RECENT -> filtered.sortedByDescending { it.createdAt }
        BoxSortOption.NAME_AZ -> filtered.sortedBy { it.name.lowercase() }
        BoxSortOption.CAPACITY -> filtered.sortedByDescending { box -> itemsInInventory.count { it.boxId == box.id } }
    }
}

fun computeMatchingSearchItems(
    searchQuery: String,
    selectedCategories: Set<String>,
    effectiveSelectedTags: Set<String>,
    itemsInInventory: List<ItemEntity>,
    selectedZone: String? = null,
    allBoxes: List<BoxEntity> = emptyList(),
    selectedStatus: String? = null
): List<ItemEntity> {
    val query = searchQuery.trim().lowercase()
    return if (
        query.isBlank() &&
        selectedCategories.isEmpty() &&
        effectiveSelectedTags.isEmpty() &&
        selectedZone == null &&
        selectedStatus == null
    ) {
        emptyList()
    } else {
        val boxesById = if (selectedZone != null || query.isNotBlank()) {
            allBoxes.associateBy { it.id }
        } else {
            emptyMap()
        }
        itemsInInventory.filter { item ->
            val parentBox = item.boxId?.let { boxesById[it] }
            val effectiveZone = parentBox?.zone ?: item.zone
            val matchesQuery = query.isBlank() ||
                item.name.lowercase().contains(query) ||
                (item.description?.lowercase()?.contains(query) == true) ||
                item.tags.lowercase().contains(query) ||
                (effectiveZone?.lowercase()?.contains(query) == true)
            val matchesCat = selectedCategories.isEmpty() || item.categoryId in selectedCategories
            val matchesTag = if (effectiveSelectedTags.isEmpty()) {
                true
            } else {
                val itemTagsLower = TagUtils.parseTags(item.tags).map { it.lowercase() }.toSet()
                effectiveSelectedTags.any { it.lowercase() in itemTagsLower }
            }
            val matchesZone = when (selectedZone) {
                null -> true
                "Sin zona asignada" -> effectiveZone.isNullOrBlank() || effectiveZone.equals("null", ignoreCase = true)
                else -> effectiveZone?.equals(selectedZone, ignoreCase = true) == true
            }
            val matchesStatus = when (selectedStatus) {
                "En préstamo" -> item.isLoaned
                else -> true
            }
            matchesQuery && matchesCat && matchesTag && matchesZone && matchesStatus
        }
    }
}

/**
 * Cabecera unificada de Inventario que ejecuta la coreografía continua entre:
 * - Reposo (identidad izquierda + tríada circular de 36.dp [Vista, Buscar, Filtros])
 * - Búsqueda rápida / avanzada (campo expandido con foco automático + botón filtro 40x40 rounded-12dp)
 * manteniendo exactamente la misma posición superior bajo statusBarsPadding() sin saltos ni doble inset.
 */
@Composable
fun UnifiedInventoryTopBar(
    isCajasTab: Boolean,
    isSearchOpen: Boolean,
    isAdvancedFiltersExpanded: Boolean,
    searchQuery: String,
    activeFilterBadgeCount: Int,
    matchingBoxesCount: Int,
    distinctZonesCount: Int,
    title: String,
    subtitle: String,
    showBackArrowAtRest: Boolean,
    onBackAtRest: () -> Unit,
    displayFormat: BoxDisplayFormat,
    groupingMode: BoxGroupingMode,
    gridColumns: Int,
    activeZonesCount: Int,
    totalVisibleBoxesCount: Int,
    showGroupingSection: Boolean,
    isViewPopoverOpen: Boolean,
    onToggleViewPopover: () -> Unit,
    onDismissViewPopover: () -> Unit,
    onSelectGrouping: (BoxGroupingMode) -> Unit,
    onSelectFormat: (BoxDisplayFormat) -> Unit,
    onOpenQuickSearch: () -> Unit,
    onOpenAdvancedSearch: () -> Unit,
    onCloseSearch: () -> Unit,
    onQueryChange: (String) -> Unit,
    onRecordSearchQuery: (String) -> Unit,
    onToggleAdvancedFilters: () -> Unit,
    onClearFilters: () -> Unit,
    breadcrumbs: List<BoxEntity>,
    showBreadcrumbs: Boolean,
    onRootBreadcrumbClick: () -> Unit,
    onBreadcrumbClick: (BoxEntity) -> Unit,
    modifier: Modifier = Modifier,
    brandIcon: ImageVector = Icons.Default.Inventory2,
    totalItemsCount: Int = 0,
    totalUnitsCount: Int = 0
) {
    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val searchFocusRequester = remember { FocusRequester() }

    val searchTransition = updateTransition(
        targetState = isCajasTab && isSearchOpen,
        label = "unified_header_search_transition"
    )

    // 0f = Reposo, 1f = Búsqueda expandida
    val searchProgress by searchTransition.animateFloat(
        transitionSpec = {
            if (targetState) {
                tween(
                    durationMillis = SearchMotion.ENTER_DURATION_MS,
                    easing = SearchMotion.EmphasizedEnterEasing
                )
            } else {
                tween(
                    durationMillis = SearchMotion.EXIT_DURATION_MS,
                    easing = SearchMotion.EmphasizedExitEasing
                )
            }
        },
        label = "search_expansion_progress"
    ) { expanded -> if (expanded) 1f else 0f }

    // Despeje 0-80ms al entrar en búsqueda; reaparición limpia al volver a reposo
    val restingChromeAlpha by searchTransition.animateFloat(
        transitionSpec = {
            if (targetState) {
                tween(
                    durationMillis = SearchMotion.CLEARANCE_DURATION_MS,
                    easing = SearchMotion.EmphasizedExitEasing
                )
            } else {
                tween(
                    durationMillis = SearchMotion.EXIT_DURATION_MS - 40,
                    delayMillis = 40,
                    easing = SearchMotion.EmphasizedEnterEasing
                )
            }
        },
        label = "resting_chrome_alpha"
    ) { expanded -> if (expanded) 0f else 1f }

    // Solicita foco automático al entrar a búsqueda (rápida o avanzada)
    LaunchedEffect(isCajasTab, isSearchOpen) {
        if (isCajasTab && isSearchOpen) {
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

    val isTuneHighlighted = isSearchOpen && (isAdvancedFiltersExpanded || activeFilterBadgeCount > 0)
    val tuneBg by animateColorAsState(
        targetValue = when {
            !isSearchOpen -> if (isDarkTheme) Color(0xFF181512) else MaterialTheme.colorScheme.surfaceVariant
            isTuneHighlighted && isDarkTheme -> Color(0xFF241B14)
            isTuneHighlighted -> MaterialTheme.colorScheme.primaryContainer
            else -> MaterialTheme.colorScheme.surfaceVariant
        },
        animationSpec = tween(
            durationMillis = if (isSearchOpen) SearchMotion.FILTER_ACCORDION_DURATION_MS else SearchMotion.EXIT_DURATION_MS,
            easing = SearchMotion.EmphasizedEnterEasing
        ),
        label = "tune_bg_color"
    )
    val tuneBorder by animateColorAsState(
        targetValue = when {
            !isSearchOpen -> if (isDarkTheme) Color(0xFF34D399).copy(alpha = 0.40f) else Color(0xFF059669).copy(alpha = 0.35f)
            isTuneHighlighted && isDarkTheme -> Color(0xFFFFB77C)
            isTuneHighlighted -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.outlineVariant
        },
        animationSpec = tween(
            durationMillis = if (isSearchOpen) SearchMotion.FILTER_ACCORDION_DURATION_MS else SearchMotion.EXIT_DURATION_MS,
            easing = SearchMotion.EmphasizedEnterEasing
        ),
        label = "tune_border_color"
    )
    val tuneIconTint by animateColorAsState(
        targetValue = when {
            !isSearchOpen -> if (isDarkTheme) Color(0xFF34D399) else Color(0xFF059669)
            isTuneHighlighted && isDarkTheme -> Color(0xFFFFB77C)
            isTuneHighlighted -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(
            durationMillis = if (isSearchOpen) SearchMotion.FILTER_ACCORDION_DURATION_MS else SearchMotion.EXIT_DURATION_MS,
            easing = SearchMotion.EmphasizedEnterEasing
        ),
        label = "tune_tint_color"
    )

    val placeholderAlpha by animateFloatAsState(
        targetValue = if (searchQuery.isEmpty()) 1f else 0f,
        animationSpec = tween(
            durationMillis = SearchMotion.TEXT_CLEAR_DURATION_MS,
            easing = SearchMotion.EmphasizedEnterEasing
        ),
        label = "search_placeholder_clear_alpha"
    )
    val clearIconAlpha by animateFloatAsState(
        targetValue = if (searchQuery.isNotEmpty()) 1f else 0.55f,
        animationSpec = tween(
            durationMillis = SearchMotion.TEXT_CLEAR_DURATION_MS,
            easing = SearchMotion.EmphasizedEnterEasing
        ),
        label = "search_clear_icon_alpha"
    )

    Surface(
        color = MaterialTheme.colorScheme.background.copy(alpha = 0.95f),
        tonalElevation = 3.dp,
        shadowElevation = 4.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("header_container")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .then(
                    if (isCajasTab && (isSearchOpen || searchProgress > 0f)) {
                        Modifier.testTag("search_header_bar")
                    } else {
                        Modifier
                    }
                )
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .padding(horizontal = 16.dp)
            ) {
                val rowWidth = maxWidth
                val filterSize = lerpDp(36.dp, 40.dp, searchProgress)
                val filterCorner = lerpDp(18.dp, 12.dp, searchProgress)
                val filterGap = lerpDp(6.dp, 8.dp, searchProgress)

                // Espacio reservado a la derecha para [Buscar/Pill] + gap + [Filtros]
                val triadRightOffsetForView = 36.dp + 6.dp + 36.dp + 6.dp

                // -------------------------------------------------------------
                // 1. BLOQUE IZQUIERDO EN REPOSO (0-80ms fade out + -8dp slide)
                // -------------------------------------------------------------
                if (restingChromeAlpha > 0.01f || !isCajasTab) {
                    val leftReservedEnd = if (isCajasTab) 120.dp + 12.dp else 0.dp
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .fillMaxWidth()
                            .padding(end = leftReservedEnd)
                            .graphicsLayer {
                                val effectiveAlpha = if (isCajasTab) restingChromeAlpha else 1f
                                alpha = effectiveAlpha
                                translationX = if (isCajasTab) (1f - effectiveAlpha) * (-8.dp.toPx()) else 0f
                            }
                    ) {
                        if (showBackArrowAtRest) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isDarkTheme) Color(0xFF181512)
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .border(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable(enabled = !isSearchOpen, role = Role.Button) {
                                        onBackAtRest()
                                    }
                                    .testTag("nav_back_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Atrás",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isDarkTheme) Color(0xFF241B14)
                                        else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                    )
                                    .border(
                                        1.dp,
                                        if (isDarkTheme) Color(0xFFFFB77C).copy(alpha = 0.35f)
                                        else MaterialTheme.colorScheme.primary.copy(alpha = 0.30f),
                                        RoundedCornerShape(12.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = brandIcon,
                                    contentDescription = "Logo",
                                    tint = if (isDarkTheme) Color(0xFFFFB77C) else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .testTag("header_brand_icon")
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("header_title")
                            )
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("header_summary")
                            )
                        }
                    }
                }

                // -------------------------------------------------------------
                // 2. ACCIONES DERECHAS Y COREOGRAFÍA DE EXPANSIÓN (SOLO TAB CAJAS)
                // -------------------------------------------------------------
                if (isCajasTab) {
                    // 2A. Botón de Vista (Ámbar, 36.dp) — despeja en 0-80ms con salida sutil
                    if (restingChromeAlpha > 0.01f) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = triadRightOffsetForView)
                                .graphicsLayer {
                                    alpha = restingChromeAlpha
                                    translationX = (1f - restingChromeAlpha) * (-8.dp.toPx())
                                }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isDarkTheme) Color(0xFF241B14)
                                        else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                    )
                                    .border(
                                        1.dp,
                                        if (isDarkTheme) Color(0xFFFFB77C).copy(alpha = 0.50f)
                                        else MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                                        CircleShape
                                    )
                                    .clickable(enabled = !isSearchOpen, role = Role.Button) {
                                        onToggleViewPopover()
                                    }
                                    .testTag("toggle_view_mode_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = displayFormatIcon(displayFormat),
                                    contentDescription = "Configuración de vista (${displayFormat.title})",
                                    tint = if (isDarkTheme) Color(0xFFFFB77C) else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            ViewSettingsPopover(
                                expanded = isViewPopoverOpen && !isSearchOpen,
                                groupingMode = groupingMode,
                                displayFormat = displayFormat,
                                gridColumns = gridColumns,
                                activeZonesCount = activeZonesCount,
                                totalBoxesCount = totalVisibleBoxesCount,
                                showGroupingSection = showGroupingSection,
                                onSelectGrouping = onSelectGrouping,
                                onSelectFormat = onSelectFormat,
                                onDismiss = onDismissViewPopover,
                                totalItemsCount = totalItemsCount,
                                totalUnitsCount = totalUnitsCount
                            )
                        }
                    }

                    // 2B. Botón Atrás de búsqueda (40.dp círculo, entra desde la izquierda del campo)
                    val backButtonAlpha = ((searchProgress - 0.25f) / 0.75f).coerceIn(0f, 1f)
                    if (isSearchOpen || backButtonAlpha > 0.01f) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .graphicsLayer {
                                    alpha = backButtonAlpha
                                    val s = 0.82f + 0.18f * backButtonAlpha
                                    scaleX = s
                                    scaleY = s
                                    translationX = (1f - backButtonAlpha) * 10.dp.toPx()
                                }
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                .clickable(enabled = isSearchOpen, role = Role.Button) {
                                    onCloseSearch()
                                }
                                .testTag("btn_close_search"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Volver",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // 2C. Botón circular azul (36.dp) -> Barra de búsqueda expandida hacia la izquierda (0-250ms)
                    val backReserve = 40.dp + 8.dp
                    val expandedPillWidth = (rowWidth - filterSize - filterGap - backReserve).coerceAtLeast(36.dp)
                    val pillWidth = lerpDp(36.dp, expandedPillWidth, searchProgress)
                    val pillHeight = lerpDp(36.dp, 40.dp, searchProgress)
                    val pillCorner = lerpDp(18.dp, 14.dp, searchProgress)

                    val restSearchBg = if (isDarkTheme) Color(0xFF181512) else MaterialTheme.colorScheme.surfaceVariant
                    val activeSearchBg = MaterialTheme.colorScheme.surfaceVariant
                    val searchPillBg = lerpColor(restSearchBg, activeSearchBg, searchProgress)

                    val restSearchBorder = if (isDarkTheme) {
                        Color(0xFF60A5FA).copy(alpha = 0.40f)
                    } else {
                        Color(0xFF2563EB).copy(alpha = 0.35f)
                    }
                    val activeSearchBorder = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                    val searchPillBorder = lerpColor(restSearchBorder, activeSearchBorder, searchProgress)

                    val restSearchIconTint = if (isDarkTheme) Color(0xFF60A5FA) else Color(0xFF2563EB)
                    val searchIconTint = lerpColor(restSearchIconTint, MaterialTheme.colorScheme.primary, searchProgress)

                    val inputContentAlpha = ((searchProgress - 0.15f) / 0.85f).coerceIn(0f, 1f)
                    val restingIconAlpha = (1f - (searchProgress / 0.22f)).coerceIn(0f, 1f)
                    val isRestingSearchButton = !isSearchOpen && searchProgress < 0.05f

                    Surface(
                        shape = RoundedCornerShape(pillCorner),
                        color = searchPillBg,
                        border = BorderStroke(1.dp, searchPillBorder),
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = filterSize + filterGap)
                            .width(pillWidth)
                            .height(pillHeight)
                            .clip(RoundedCornerShape(pillCorner))
                            .then(
                                if (isRestingSearchButton) {
                                    Modifier
                                        .clickable(role = Role.Button) { onOpenQuickSearch() }
                                        .testTag("btn_open_search")
                                } else {
                                    Modifier
                                }
                            )
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            if (restingIconAlpha > 0.01f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .alpha(restingIconAlpha),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = if (isRestingSearchButton) "Buscar" else null,
                                        tint = searchIconTint,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            if (isSearchOpen || searchProgress >= 0.15f) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 12.dp)
                                        .alpha(inputContentAlpha),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = null,
                                        tint = searchIconTint,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Box(
                                        modifier = Modifier.weight(1f),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        if (placeholderAlpha > 0.01f) {
                                            Text(
                                                text = "Taladro, cables o ropa...",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.alpha(placeholderAlpha)
                                            )
                                        }
                                        BasicTextField(
                                            value = searchQuery,
                                            onValueChange = onQueryChange,
                                            textStyle = TextStyle(
                                                color = MaterialTheme.colorScheme.onSurface,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Medium
                                            ),
                                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                            keyboardActions = KeyboardActions(
                                                onSearch = {
                                                    if (searchQuery.isNotBlank()) {
                                                        onRecordSearchQuery(searchQuery)
                                                    }
                                                }
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .focusRequester(searchFocusRequester)
                                                .testTag("search_text_input")
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .alpha(clearIconAlpha)
                                            .clickable(
                                                enabled = isSearchOpen,
                                                role = Role.Button
                                            ) {
                                                if (searchQuery.isNotEmpty()) {
                                                    onQueryChange("")
                                                    runCatching { searchFocusRequester.requestFocus() }
                                                } else {
                                                    onCloseSearch()
                                                }
                                            }
                                            .testTag("btn_clear_search_query"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = if (searchQuery.isNotEmpty()) "Limpiar" else "Cerrar búsqueda",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 2D. Botón Filtros: Morph 36.dp círculo verde -> 40x40.dp rounded-12dp ámbar activo + badge numérico
                    Box(
                        modifier = Modifier.align(Alignment.CenterEnd),
                        contentAlignment = Alignment.TopEnd
                    ) {
                        Box(
                            modifier = Modifier
                                .size(filterSize)
                                .clip(RoundedCornerShape(filterCorner))
                                .background(tuneBg)
                                .border(1.dp, tuneBorder, RoundedCornerShape(filterCorner))
                                .clickable(role = Role.Button) {
                                    if (isSearchOpen) {
                                        onToggleAdvancedFilters()
                                    } else {
                                        onOpenAdvancedSearch()
                                    }
                                }
                                .testTag(if (isSearchOpen) "btn_tune_advanced_filters" else "btn_open_tune"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = when {
                                    !isSearchOpen -> "Búsqueda avanzada"
                                    isAdvancedFiltersExpanded -> "Ocultar filtros avanzados"
                                    else -> "Filtros avanzados"
                                },
                                tint = tuneIconTint,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        androidx.compose.animation.AnimatedVisibility(
                            visible = isSearchOpen && activeFilterBadgeCount > 0,
                            enter = scaleIn(
                                animationSpec = tween(
                                    durationMillis = 180,
                                    easing = SearchMotion.EmphasizedEnterEasing
                                )
                            ) + fadeIn(tween(150)),
                            exit = scaleOut(
                                animationSpec = tween(
                                    durationMillis = 140,
                                    easing = SearchMotion.EmphasizedExitEasing
                                )
                            ) + fadeOut(tween(120))
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(if (isDarkTheme) Color(0xFFFFB77C) else MaterialTheme.colorScheme.primary)
                                    .testTag("tune_active_badge"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$activeFilterBadgeCount",
                                    color = if (isDarkTheme) Color(0xFF2F1500) else MaterialTheme.colorScheme.onPrimary,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }
            }

            // Fila resumen en cabecera cuando el panel avanzado está desplegado (acordeón 220ms / salida 200ms)
            AnimatedVisibility(
                visible = isCajasTab && isSearchOpen && isAdvancedFiltersExpanded,
                enter = expandVertically(
                    animationSpec = tween(
                        durationMillis = SearchMotion.FILTER_ACCORDION_DURATION_MS,
                        easing = SearchMotion.EmphasizedEnterEasing
                    )
                ) + fadeIn(
                    animationSpec = tween(
                        durationMillis = SearchMotion.FILTER_ACCORDION_DURATION_MS,
                        easing = SearchMotion.EmphasizedEnterEasing
                    )
                ),
                exit = shrinkVertically(
                    animationSpec = tween(
                        durationMillis = SearchMotion.EXIT_DURATION_MS,
                        easing = SearchMotion.EmphasizedExitEasing
                    )
                ) + fadeOut(
                    animationSpec = tween(
                        durationMillis = SearchMotion.EXIT_DURATION_MS,
                        easing = SearchMotion.EmphasizedExitEasing
                    )
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 10.dp)
                        .testTag("search_advanced_summary_row"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        Text(
                            text = "$matchingBoxesCount cajas encontradas",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (distinctZonesCount > 0) {
                            Text(
                                text = "en $distinctZonesCount zonas",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = "Limpiar filtros",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clickable { onClearFilters() }
                            .testTag("btn_clear_filters")
                    )
                }
            }

            // Breadcrumbs si estamos dentro de una subcaja en reposo
            AnimatedVisibility(
                visible = !isSearchOpen && showBreadcrumbs && breadcrumbs.isNotEmpty(),
                enter = expandVertically(tween(200, easing = SearchMotion.EmphasizedEnterEasing)) + fadeIn(tween(200)),
                exit = shrinkVertically(tween(150, easing = SearchMotion.EmphasizedExitEasing)) + fadeOut(tween(150))
            ) {
                BreadcrumbBar(
                    breadcrumbs = breadcrumbs,
                    onRootClick = onRootBreadcrumbClick,
                    onCrumbClick = onBreadcrumbClick
                )
            }
        }
    }
}
