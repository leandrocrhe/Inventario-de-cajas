package com.example.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.dao.BoxWithCounts
import com.example.data.local.entity.BoxEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.ItemEntity
import com.example.data.local.entity.SearchHistoryEntity
import com.example.data.local.entity.ZoneEntity
import com.example.domain.util.TagUtils

enum class BoxSortOption(val label: String, val icon: ImageVector) {
    RELEVANCE("Por relevancia", Icons.Default.AutoAwesome),
    RECENT("Más recientes", Icons.Default.Schedule),
    NAME_AZ("Nombre (A - Z)", Icons.Default.SortByAlpha),
    CAPACITY("Capacidad (% lleno)", Icons.Default.PieChart)
}

/**
 * Screen 2: Inventario - Búsqueda Expandida & Filtros Avanzados AMOLED
 * Strict 2-column grid layout with contextual box creation and tune filters.
 */
@Composable
fun SearchScreen(
    searchQuery: String,
    onQueryChange: (String) -> Unit,
    isAdvancedFiltersExpanded: Boolean = false,
    onToggleAdvancedFilters: () -> Unit = {},
    recentSearches: List<SearchHistoryEntity> = emptyList(),
    onRecordSearchQuery: (String) -> Unit = {},
    onDeleteRecentSearch: (String) -> Unit = {},
    onClearSearchHistory: () -> Unit = {},
    selectedZone: String? = null,
    onZoneChange: (String?) -> Unit = {},
    selectedCategories: Set<String> = emptySet(),
    onToggleCategory: (String) -> Unit = {},
    selectedTags: Set<String> = emptySet(),
    onToggleTag: (String) -> Unit = {},
    selectedStatus: String? = null,
    onStatusChange: (String?) -> Unit = {},
    selectedSort: BoxSortOption = BoxSortOption.RELEVANCE,
    onSortChange: (BoxSortOption) -> Unit = {},
    onClearFilters: () -> Unit = {},
    allBoxes: List<BoxEntity>,
    allZones: List<String>,
    zoneEntities: List<ZoneEntity> = emptyList(),
    categories: List<CategoryEntity>,
    boxItemPhotos: Map<String, List<String>>,
    itemsInInventory: List<ItemEntity>,
    onBoxClick: (String) -> Unit,
    onItemClick: (ItemEntity) -> Unit,
    onNewBoxWithFilters: (zone: String?) -> Unit,
    onCloseSearch: () -> Unit,
    onMoveBox: (BoxEntity) -> Unit,
    onEditBox: (BoxEntity) -> Unit,
    onDeleteBox: (BoxEntity) -> Unit,
    onManageCategories: (() -> Unit)? = null,
    onManageTags: (() -> Unit)? = null,
    showHeader: Boolean = true,
    isSearchOpen: Boolean = true,
    modifier: Modifier = Modifier
) {
    var isSortMenuOpen by remember { mutableStateOf(false) }
    val searchFocusRequester = remember { FocusRequester() }
    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val density = LocalDensity.current
    val zoneEntityMap = remember(zoneEntities) {
        zoneEntities.associateBy { it.name.trim().lowercase() }
    }
    val orderedZoneNames = remember(zoneEntities, allZones) {
        if (zoneEntities.isNotEmpty()) {
            (zoneEntities.map { it.name } + allZones).distinctBy { it.trim().lowercase() }
        } else {
            allZones
        }
    }

    var entered by remember { mutableStateOf(showHeader) }
    var initialAdvancedState by remember { mutableStateOf(isAdvancedFiltersExpanded) }
    var hasToggledInsideSearch by remember { mutableStateOf(false) }

    LaunchedEffect(isSearchOpen) {
        if (isSearchOpen) {
            entered = true
        }
    }

    LaunchedEffect(isAdvancedFiltersExpanded) {
        if (isAdvancedFiltersExpanded != initialAdvancedState) {
            hasToggledInsideSearch = true
        }
    }

    LaunchedEffect(showHeader, isSearchOpen) {
        if (showHeader && isSearchOpen) {
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

    // Reactive tag statistics derived from live Room items
    val tagStats = remember(itemsInInventory) {
        TagUtils.computeTagStats(itemsInInventory)
    }

    // Keep selectedTags automatically synced if a tag was renamed/deleted in TagManagementBottomSheet
    val effectiveSelectedTags = remember(selectedTags, itemsInInventory) {
        computeActiveSearchTags(selectedTags, itemsInInventory)
    }

    // Active filters badge count on tune button
    val activeFilterBadgeCount = remember(selectedZone, selectedCategories, effectiveSelectedTags, selectedStatus) {
        countActiveSearchFilters(selectedZone, selectedCategories, effectiveSelectedTags, selectedStatus)
    }

    // Filter boxes
    val matchingBoxes = remember(
        allBoxes,
        searchQuery,
        selectedZone,
        selectedCategories,
        effectiveSelectedTags,
        selectedStatus,
        selectedSort,
        itemsInInventory
    ) {
        computeMatchingSearchBoxes(
            allBoxes = allBoxes,
            searchQuery = searchQuery,
            selectedZone = selectedZone,
            selectedCategories = selectedCategories,
            effectiveSelectedTags = effectiveSelectedTags,
            selectedStatus = selectedStatus,
            selectedSort = selectedSort,
            itemsInInventory = itemsInInventory
        )
    }

    // Matching Items (if search query, categories, tags, zone or status are active)
    val matchingItems = remember(
        searchQuery,
        selectedCategories,
        effectiveSelectedTags,
        itemsInInventory,
        selectedZone,
        allBoxes,
        selectedStatus
    ) {
        computeMatchingSearchItems(
            searchQuery = searchQuery,
            selectedCategories = selectedCategories,
            effectiveSelectedTags = effectiveSelectedTags,
            itemsInInventory = itemsInInventory,
            selectedZone = selectedZone,
            allBoxes = allBoxes,
            selectedStatus = selectedStatus
        )
    }

    val distinctZonesCount = remember(matchingBoxes) {
        matchingBoxes.mapNotNull { it.zone?.takeIf { z -> z.isNotBlank() && !z.equals("null", ignoreCase = true) } }
            .distinct().size
    }

    val showQuickStrips = entered && isSearchOpen && !isAdvancedFiltersExpanded
    val showAdvancedPanel = entered && isSearchOpen && isAdvancedFiltersExpanded

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (showHeader) {
                // =================================================================
                // STANDALONE HEADER BAR (cuando se usa SearchScreen de forma aislada)
                // =================================================================
                val standalonePlaceholderAlpha by animateFloatAsState(
                    targetValue = if (searchQuery.isEmpty()) 1f else 0f,
                    animationSpec = tween(
                        durationMillis = SearchMotion.TEXT_CLEAR_DURATION_MS,
                        easing = SearchMotion.EmphasizedEnterEasing
                    ),
                    label = "standalone_placeholder_alpha"
                )
                Surface(
                    color = MaterialTheme.colorScheme.background.copy(alpha = 0.95f),
                    tonalElevation = 3.dp,
                    shadowElevation = 4.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_header_bar")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp)
                            .padding(top = 10.dp, bottom = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Top Input Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Back Button
                            IconButton(
                                onClick = onCloseSearch,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                    .testTag("btn_close_search")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Volver",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            // Search Text Field Container
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Box(modifier = Modifier.weight(1f)) {
                                        if (standalonePlaceholderAlpha > 0.01f) {
                                            Text(
                                                text = "Taladro, cables o ropa...",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.alpha(standalonePlaceholderAlpha)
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
                                    IconButton(
                                        onClick = {
                                            if (searchQuery.isNotEmpty()) {
                                                onQueryChange("")
                                                runCatching { searchFocusRequester.requestFocus() }
                                            } else {
                                                onCloseSearch()
                                            }
                                        },
                                        modifier = Modifier
                                            .size(24.dp)
                                            .alpha(if (searchQuery.isNotEmpty()) 1f else 0.55f)
                                            .testTag("btn_clear_search_query")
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

                            // Tune Button (40x40 rounded-12dp, ámbar activo con contador numérico)
                            val isTuneHighlighted = isAdvancedFiltersExpanded || activeFilterBadgeCount > 0
                            val tuneBg = when {
                                isTuneHighlighted && isDarkTheme -> Color(0xFF241B14)
                                isTuneHighlighted -> MaterialTheme.colorScheme.primaryContainer
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            }
                            val tuneBorder = when {
                                isTuneHighlighted && isDarkTheme -> Color(0xFFFFB77C)
                                isTuneHighlighted -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.outlineVariant
                            }
                            val tuneIconTint = when {
                                isTuneHighlighted && isDarkTheme -> Color(0xFFFFB77C)
                                isTuneHighlighted -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }

                            Box(contentAlignment = Alignment.TopEnd) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = tuneBg,
                                    border = BorderStroke(1.dp, tuneBorder),
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onToggleAdvancedFilters() }
                                        .testTag("btn_tune_advanced_filters")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Tune,
                                            contentDescription = if (isAdvancedFiltersExpanded) "Ocultar filtros avanzados" else "Filtros avanzados",
                                            tint = tuneIconTint,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                if (activeFilterBadgeCount > 0) {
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

                        // Summary & Clear Filters Row (visible solo cuando el panel avanzado está desplegado)
                        AnimatedVisibility(
                            visible = isAdvancedFiltersExpanded,
                            enter = expandVertically(
                                tween(SearchMotion.FILTER_ACCORDION_DURATION_MS, easing = SearchMotion.EmphasizedEnterEasing)
                            ) + fadeIn(tween(SearchMotion.FILTER_ACCORDION_DURATION_MS)),
                            exit = shrinkVertically(
                                tween(SearchMotion.EXIT_DURATION_MS, easing = SearchMotion.EmphasizedExitEasing)
                            ) + fadeOut(tween(SearchMotion.EXIT_DURATION_MS))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp)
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
                                        text = "${matchingBoxes.size} cajas encontradas",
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
                    }
                }
            }

            // =================================================================
            // MAIN 2-COLUMN GRID WITH FILTERS & RESULTS
            // =================================================================
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("search_results_grid")
            ) {
                item(span = { GridItemSpan(2) }, key = "search_strips_and_filters_slot") {
                    val quickSlidePx = with(density) { 10.dp.roundToPx() }
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Tiras rápidas: entrada escalonada 120-250ms (+10dp -> 0dp + fadeIn),
                        // acordeón 220ms al alternar filtros y salida 200ms al volver a reposo.
                        AnimatedVisibility(
                            visible = showQuickStrips,
                            enter = if (!hasToggledInsideSearch) {
                                slideInVertically(
                                    animationSpec = tween(
                                        durationMillis = SearchMotion.STAGGER_DURATION_MS,
                                        delayMillis = SearchMotion.STAGGER_DELAY_MS,
                                        easing = SearchMotion.EmphasizedEnterEasing
                                    ),
                                    initialOffsetY = { quickSlidePx }
                                ) + fadeIn(
                                    animationSpec = tween(
                                        durationMillis = SearchMotion.STAGGER_DURATION_MS,
                                        delayMillis = SearchMotion.STAGGER_DELAY_MS,
                                        easing = SearchMotion.EmphasizedEnterEasing
                                    )
                                ) + expandVertically(
                                    animationSpec = tween(
                                        durationMillis = SearchMotion.STAGGER_DURATION_MS,
                                        delayMillis = SearchMotion.STAGGER_DELAY_MS,
                                        easing = SearchMotion.EmphasizedEnterEasing
                                    )
                                )
                            } else {
                                expandVertically(
                                    animationSpec = tween(
                                        durationMillis = SearchMotion.FILTER_ACCORDION_DURATION_MS,
                                        easing = SearchMotion.EmphasizedEnterEasing
                                    )
                                ) + fadeIn(
                                    animationSpec = tween(
                                        durationMillis = SearchMotion.FILTER_ACCORDION_DURATION_MS,
                                        easing = SearchMotion.EmphasizedEnterEasing
                                    )
                                )
                            },
                            exit = shrinkVertically(
                                animationSpec = tween(
                                    durationMillis = if (!isSearchOpen) SearchMotion.EXIT_DURATION_MS else SearchMotion.FILTER_ACCORDION_DURATION_MS,
                                    easing = if (!isSearchOpen) SearchMotion.EmphasizedExitEasing else SearchMotion.EmphasizedEnterEasing
                                )
                            ) + fadeOut(
                                animationSpec = tween(
                                    durationMillis = if (!isSearchOpen) SearchMotion.EXIT_DURATION_MS else SearchMotion.FILTER_ACCORDION_DURATION_MS,
                                    easing = if (!isSearchOpen) SearchMotion.EmphasizedExitEasing else SearchMotion.EmphasizedEnterEasing
                                )
                            )
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Quick Strip 1: Recientes
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("quick_recent_searches_strip"),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 2.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.History,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = "RECIENTES",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                letterSpacing = 0.5.sp
                                            )
                                        }
                                        if (recentSearches.isNotEmpty()) {
                                            Text(
                                                text = "Borrar",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier
                                                    .clickable { onClearSearchHistory() }
                                                    .testTag("btn_clear_recent_searches")
                                            )
                                        }
                                    }

                                    if (recentSearches.isEmpty()) {
                                        Text(
                                            text = "Sin búsquedas recientes todavía",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                            modifier = Modifier.padding(horizontal = 2.dp)
                                        )
                                    } else {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            recentSearches.forEach { entry ->
                                                Surface(
                                                    shape = RoundedCornerShape(9999.dp),
                                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(9999.dp))
                                                        .clickable { onQueryChange(entry.query) }
                                                        .testTag("recent_search_chip_${entry.query}")
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Text(
                                                            text = entry.query,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Medium,
                                                            color = MaterialTheme.colorScheme.onSurface
                                                        )
                                                        Icon(
                                                            imageVector = Icons.Default.Close,
                                                            contentDescription = "Eliminar búsqueda reciente",
                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier
                                                                .size(14.dp)
                                                                .clickable { onDeleteRecentSearch(entry.query) }
                                                                .testTag("btn_delete_recent_${entry.query}")
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Quick Strip 2: Categorías rápidas
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("quick_categories_strip"),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "CATEGORÍAS RÁPIDAS",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        letterSpacing = 0.5.sp,
                                        modifier = Modifier.padding(horizontal = 2.dp)
                                    )

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        categories.forEach { cat ->
                                            val isSelected = selectedCategories.contains(cat.id)
                                            Surface(
                                                shape = RoundedCornerShape(9999.dp),
                                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                                ),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(9999.dp))
                                                    .clickable { onToggleCategory(cat.id) }
                                                    .testTag("quick_cat_${cat.id}")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = IconMapper.getCategoryIcon(cat.iconName, cat.name),
                                                        contentDescription = null,
                                                        tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Text(
                                                        text = cat.name,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Panel de filtros avanzados:
                        // - Desde reposo (btn_open_tune): 250ms continuo con la expansión de cabecera
                        // - Dentro de búsqueda (btn_tune_advanced_filters): acordeón vertical 220ms
                        // - Al salir: repliegue 200ms
                        AnimatedVisibility(
                            visible = showAdvancedPanel,
                            enter = expandVertically(
                                animationSpec = tween(
                                    durationMillis = if (!hasToggledInsideSearch) SearchMotion.ENTER_DURATION_MS else SearchMotion.FILTER_ACCORDION_DURATION_MS,
                                    easing = SearchMotion.EmphasizedEnterEasing
                                )
                            ) + fadeIn(
                                animationSpec = tween(
                                    durationMillis = if (!hasToggledInsideSearch) SearchMotion.ENTER_DURATION_MS else SearchMotion.FILTER_ACCORDION_DURATION_MS,
                                    easing = SearchMotion.EmphasizedEnterEasing
                                )
                            ),
                            exit = shrinkVertically(
                                animationSpec = tween(
                                    durationMillis = if (!isSearchOpen) SearchMotion.EXIT_DURATION_MS else SearchMotion.FILTER_ACCORDION_DURATION_MS,
                                    easing = if (!isSearchOpen) SearchMotion.EmphasizedExitEasing else SearchMotion.EmphasizedEnterEasing
                                )
                            ) + fadeOut(
                                animationSpec = tween(
                                    durationMillis = if (!isSearchOpen) SearchMotion.EXIT_DURATION_MS else SearchMotion.FILTER_ACCORDION_DURATION_MS,
                                    easing = if (!isSearchOpen) SearchMotion.EmphasizedExitEasing else SearchMotion.EmphasizedEnterEasing
                                )
                            )
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Section 1: FILTRAR POR ZONA
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("advanced_filters_panel"),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 2.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "FILTRAR POR ZONA",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            letterSpacing = 0.5.sp
                                        )
                                        Text(
                                            text = if (selectedZone == null) "Todas (${allBoxes.size})" else selectedZone,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Todas pill
                                val isAllSelected = selectedZone == null
                                Surface(
                                    shape = RoundedCornerShape(9999.dp),
                                    color = if (isAllSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isAllSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(9999.dp))
                                        .clickable { onZoneChange(null) }
                                        .testTag("filter_zone_all")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.GridView,
                                            contentDescription = null,
                                            tint = if (isAllSelected) Color(0xFF2F1500) else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = "Todas (${allBoxes.size})",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (isAllSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isAllSelected) Color(0xFF2F1500) else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                // Individual Zones
                                orderedZoneNames.forEach { zoneName ->
                                    val isSelected = selectedZone?.equals(zoneName, ignoreCase = true) == true
                                    val count = allBoxes.count { it.zone?.equals(zoneName, ignoreCase = true) == true }
                                    val zEntity = zoneEntityMap[zoneName.trim().lowercase()]
                                    val zColor = zEntity?.colorHex?.let { parseColorSafe(it) }
                                    Surface(
                                        shape = RoundedCornerShape(9999.dp),
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isSelected) MaterialTheme.colorScheme.primary
                                            else zColor?.copy(alpha = 0.45f) ?: MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(9999.dp))
                                            .clickable {
                                                onZoneChange(if (isSelected) null else zoneName)
                                            }
                                            .testTag("filter_zone_$zoneName")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = IconMapper.getZoneIcon(zEntity?.iconKey),
                                                contentDescription = null,
                                                tint = if (isSelected) {
                                                    Color(0xFF2F1500)
                                                } else {
                                                    zColor ?: MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = "$zoneName ($count)",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) Color(0xFF2F1500) else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                                }

                                // Section 2: CATEGORÍAS & ETIQUETAS CARD
                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("card_categories_filter")
                                ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Category,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Categorías & Etiquetas",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (selectedCategories.isNotEmpty()) {
                                            Surface(
                                                shape = RoundedCornerShape(9999.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                                            ) {
                                                Text(
                                                    text = "${selectedCategories.size} sel",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                    fontSize = 11.sp
                                                )
                                            }
                                        }

                                        if (onManageCategories != null) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant,
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable { onManageCategories() }
                                                    .testTag("btn_manage_categories_search")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Tune,
                                                        contentDescription = "Gestionar categorías",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Text(
                                                        text = "Gestionar",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        fontSize = 11.sp
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Category chips row
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    categories.forEach { cat ->
                                        val isSelected = selectedCategories.contains(cat.id)
                                        val catItemCount = itemsInInventory.count { it.categoryId == cat.id }
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                            border = BorderStroke(
                                                1.dp,
                                                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                            ),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { onToggleCategory(cat.id) }
                                                .testTag("filter_cat_${cat.id}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = IconMapper.getCategoryIcon(cat.iconName, cat.name),
                                                    contentDescription = null,
                                                    tint = if (isSelected) Color(0xFF2F1500) else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Text(
                                                    text = "${cat.name} ($catItemCount)",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isSelected) Color(0xFF2F1500) else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                if (isSelected) {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = null,
                                                        tint = Color(0xFF2F1500),
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Reactive Tag filter row
                                if (tagStats.isNotEmpty() || onManageTags != null) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(1.dp)
                                            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                    )

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "Etiquetas:",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 11.sp
                                        )

                                        if (onManageTags != null) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant,
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable { onManageTags() }
                                                    .testTag("btn_manage_tags_search")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Tag,
                                                        contentDescription = "Gestionar etiquetas",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                    Text(
                                                        text = "Gestionar",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        fontSize = 11.sp
                                                    )
                                                }
                                            }
                                        }

                                        tagStats.forEach { stat ->
                                            val isTagSelected = effectiveSelectedTags.any { it.equals(stat.name, ignoreCase = true) }
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (isTagSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (isTagSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                                ),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable { onToggleTag(stat.name) }
                                                    .testTag("filter_tag_${stat.name}")
                                            ) {
                                                Text(
                                                    text = "#${stat.name} (${stat.itemCount})",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = if (isTagSelected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isTagSelected) Color(0xFF2F1500) else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    fontSize = 11.sp
                                                )
                                            }
                                        }
                                    }
                                }

                                // Estado / Status quick filter row
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(1.dp)
                                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                )

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Estado:",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 11.sp
                                    )

                                    val statusOptions = listOf(
                                        Pair("Frecuente", Color(0xFF10B981)),
                                        Pair("En préstamo", Color(0xFF3B82F6)),
                                        Pair("Casi lleno (>80%)", Color(0xFFF59E0B))
                                    )

                                    statusOptions.forEach { (statusName, statusColor) ->
                                        val isSelected = selectedStatus == statusName
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (isSelected) statusColor.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                                            border = BorderStroke(
                                                1.dp,
                                                if (isSelected) statusColor else MaterialTheme.colorScheme.outlineVariant
                                            ),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { onStatusChange(statusName) }
                                                .testTag("filter_status_$statusName")
                                        ) {
                                            Text(
                                                text = statusName,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) statusColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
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
            }

                // Section 3: COINCIDENCIAS ENCONTRADAS HEADER & SORT DROPDOWN (selector de Orden en modo avanzado)
                item(span = { GridItemSpan(2) }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Coincidencias encontradas",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                shape = RoundedCornerShape(9999.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Text(
                                    text = "${matchingBoxes.size} cajas",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    fontSize = 11.sp
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = showAdvancedPanel,
                            enter = fadeIn(
                                tween(SearchMotion.FILTER_ACCORDION_DURATION_MS, easing = SearchMotion.EmphasizedEnterEasing)
                            ) + expandHorizontally(
                                tween(SearchMotion.FILTER_ACCORDION_DURATION_MS, easing = SearchMotion.EmphasizedEnterEasing)
                            ),
                            exit = fadeOut(
                                tween(SearchMotion.EXIT_DURATION_MS, easing = SearchMotion.EmphasizedExitEasing)
                            ) + shrinkHorizontally(
                                tween(SearchMotion.EXIT_DURATION_MS, easing = SearchMotion.EmphasizedExitEasing)
                            )
                        ) {
                            // Sort Dropdown Button
                            Box {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { isSortMenuOpen = !isSortMenuOpen }
                                        .testTag("sort_dropdown_toggle")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.FilterList,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = selectedSort.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontSize = 12.sp
                                        )
                                        Icon(
                                            imageVector = Icons.Default.ExpandMore,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }

                                DropdownMenu(
                                    expanded = isSortMenuOpen,
                                    onDismissRequest = { isSortMenuOpen = false }
                                ) {
                                    BoxSortOption.entries.forEach { option ->
                                        val isSelected = selectedSort == option
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = option.label,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = option.icon,
                                                    contentDescription = null,
                                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            },
                                            trailingIcon = if (isSelected) {
                                                {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            } else null,
                                            onClick = {
                                                onSortChange(option)
                                                isSortMenuOpen = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Section 4: 2-COLUMN GRID OF MATCHING BOXES
                items(matchingBoxes, key = { it.id }) { box ->
                    val childCount = allBoxes.count { it.parentBoxId == box.id }
                    val itemCount = itemsInInventory.count { it.boxId == box.id }
                    val boxLoanedCount = itemsInInventory.count { it.boxId == box.id && it.isLoaned }
                    BoxGridCard(
                        boxWithCounts = BoxWithCounts(box, childCount, itemCount),
                        itemPhotos = boxItemPhotos[box.id] ?: emptyList(),
                        loanedCount = boxLoanedCount,
                        zoneEntities = zoneEntityMap,
                        onClick = {
                            if (searchQuery.isNotBlank()) onRecordSearchQuery(searchQuery)
                            onBoxClick(box.id)
                        },
                        onMove = { onMoveBox(box) },
                        onEdit = { onEditBox(box) },
                        onDelete = { onDeleteBox(box) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Section 5: CONTEXTUAL CARD: "Nueva Caja (Con estos filtros)"
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(230.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                onNewBoxWithFilters(selectedZone)
                            }
                            .testTag("btn_new_box_with_filters")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Nueva Caja",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Con estos filtros",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Section 6: MATCHING ITEMS (If found)
                if (matchingItems.isNotEmpty()) {
                    item(span = { GridItemSpan(2) }) {
                        Text(
                            text = "Objetos coincidentes (${matchingItems.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 14.dp, bottom = 4.dp)
                        )
                    }

                    items(matchingItems, key = { "item_${it.id}" }, span = { GridItemSpan(2) }) { item ->
                        val cat = categories.find { it.id == item.categoryId }
                        val box = item.boxId?.let { bId -> allBoxes.find { it.id == bId } }

                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (searchQuery.isNotBlank()) onRecordSearchQuery(searchQuery)
                                    onItemClick(item)
                                }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                ItemCard(
                                    item = item,
                                    category = cat,
                                    onQuantityChange = { },
                                    onMove = { },
                                    onEdit = { },
                                    onDelete = { },
                                    onLoan = { },
                                    onReturnLoan = { },
                                    onClick = {
                                        if (searchQuery.isNotBlank()) onRecordSearchQuery(searchQuery)
                                        onItemClick(item)
                                    }
                                )
                                if (box != null) {
                                    val boxColor = parseColorSafe(box.colorHex)
                                    val boxIconOption = IconMapper.getBoxIconOption(box.iconName)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(boxColor.copy(alpha = 0.18f))
                                                .border(1.dp, boxColor.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                                                .testTag("search_item_box_icon_${box.id}"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = boxIconOption.vector,
                                                contentDescription = boxIconOption.label,
                                                tint = boxColor,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                        Text(
                                            text = "Ubicación: ${box.name}${if (!box.zone.isNullOrBlank()) " (${box.zone})" else ""}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = 11.sp
                                        )
                                    }
                                } else {
                                    val looseZone = item.zone?.takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
                                    val zEntity = looseZone?.let { zoneEntityMap[it.trim().lowercase()] }
                                    val zColor = zEntity?.colorHex?.let { parseColorSafe(it) } ?: MaterialTheme.colorScheme.primary
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.testTag("search_item_loose_location_${item.id}")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(zColor.copy(alpha = 0.16f))
                                                .border(1.dp, zColor.copy(alpha = 0.38f), RoundedCornerShape(6.dp)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.LocationOn,
                                                contentDescription = null,
                                                tint = zColor,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                        Text(
                                            text = if (looseZone != null) {
                                                "Ubicación: $looseZone · Sin caja"
                                            } else {
                                                "Ubicación: Sin caja"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Spacer at bottom so content is never covered by bottom bar or FAB
                item(span = { GridItemSpan(2) }) {
                    Spacer(modifier = Modifier.height(80.dp))
                }
            }
        }

        // Floating Action Button at Bottom Right (above dock)
        FloatingActionButton(
            onClick = { onNewBoxWithFilters(selectedZone) },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = Color(0xFF2F1500),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = if (showHeader) 76.dp else 16.dp, end = 16.dp)
                .testTag("btn_fab_new_box_search")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Nueva Caja",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleSmall
                )
            }
        }
    }
}
