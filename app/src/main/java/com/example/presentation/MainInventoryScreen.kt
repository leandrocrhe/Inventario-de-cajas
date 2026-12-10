package com.example.presentation

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PostAdd
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.dao.BoxWithCounts
import com.example.data.local.dao.BoxWithDetails
import com.example.data.local.entity.BoxEntity
import com.example.data.local.entity.ItemEntity
import com.example.data.local.entity.ZoneEntity
import com.example.domain.model.BoxDisplayFormat
import com.example.domain.model.BoxGroupingMode
import com.example.domain.model.InventorySortOption
import com.example.presentation.components.BackupDialog
import com.example.presentation.components.BoxesFormatSection
import com.example.presentation.components.BreadcrumbBar
import com.example.presentation.components.CategoryManagementBottomSheet
import com.example.presentation.components.DeleteConfirmDialog
import com.example.presentation.components.EditBoxDialog
import com.example.presentation.components.EditItemDialog
import com.example.presentation.components.FragileBoxBadge
import com.example.presentation.components.IconMapper
import com.example.presentation.components.ItemCard
import com.example.presentation.components.ItemDenseRow
import com.example.presentation.components.ItemGridCard
import com.example.presentation.components.LoanDialog
import com.example.presentation.components.LoansScreenContent
import com.example.presentation.components.LoansSheet
import com.example.presentation.components.MoveBoxDialog
import com.example.presentation.components.MoveItemDialog
import com.example.presentation.components.ObjectDetailSheet
import com.example.presentation.components.SearchMotion
import com.example.presentation.components.SearchScreen
import com.example.presentation.components.SettingsScreen
import com.example.presentation.components.StatsDashboardDialog
import com.example.presentation.components.TagManagementBottomSheet
import com.example.presentation.components.UnifiedInventoryTopBar
import com.example.presentation.components.ZoneEditorSheet
import com.example.presentation.components.ZonesView
import com.example.presentation.components.boxesFormatItems
import com.example.presentation.components.computeActiveSearchTags
import com.example.presentation.components.computeMatchingSearchBoxes
import com.example.presentation.components.countActiveSearchFilters
import com.example.presentation.components.displayFormatIcon
import com.example.presentation.components.parseColorSafe

enum class AppBottomTab {
    CAJAS,
    ZONAS,
    PRESTAMOS,
    AJUSTES
}

/**
 * Main Inventory Screen matching 'inventario_cuadr_cula_por_zonas_foto_portada_1'
 * from Google Stitch AI Design System
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainInventoryScreen(
    viewModel: InventoryViewModel = viewModel()
) {
    val context = LocalContext.current
    val groupingMode by viewModel.groupingMode.collectAsState()
    val displayFormat by viewModel.displayFormat.collectAsState()
    val boxDisplayFormat by viewModel.boxDisplayFormat.collectAsState()
    val gridColumns by viewModel.gridColumns.collectAsState()
    val currentBoxId by viewModel.currentBoxId.collectAsState()
    val activeDisplayFormat = if (currentBoxId != null) boxDisplayFormat else displayFormat
    val currentBox by viewModel.currentBox.collectAsState()
    val breadcrumbs by viewModel.breadcrumbs.collectAsState()
    val rootBoxesWithDetails by viewModel.currentBoxesWithDetails.collectAsState()
    val itemsInBox by viewModel.currentItems.collectAsState()
    val allBoxes by viewModel.allBoxes.collectAsState()
    val allInventoryItems by viewModel.allInventoryItems.collectAsState()
    val categories by viewModel.allCategories.collectAsState()
    val allZoneEntities by viewModel.allZoneEntities.collectAsState()
    val allZones by viewModel.allZones.collectAsState()
    val activeZoneFilter by viewModel.activeZoneFilter.collectAsState()
    val boxItemPhotos by viewModel.boxItemPhotos.collectAsState()
    val loanedCountsByBox by viewModel.loanedCountsByBox.collectAsState()
    val prefilledZone by viewModel.prefilledZone.collectAsState()

    val zoneEntityMap = remember(allZoneEntities) {
        allZoneEntities.associateBy { it.name.trim().lowercase() }
    }

    val isSearchActive by viewModel.isSearchActive.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedCategoryFilter by viewModel.selectedCategoryFilter.collectAsState()
    val searchResultsItems by viewModel.searchResultsItems.collectAsState()

    val totalBoxesCount by viewModel.totalBoxesCount.collectAsState()
    val totalItemsCount by viewModel.totalItemsCount.collectAsState()
    val totalItemUnitsCount by viewModel.totalItemUnitsCount.collectAsState()
    val totalLoanedCount by viewModel.totalLoanedCount.collectAsState()
    val loanedItems by viewModel.loanedItems.collectAsState()
    val categoryStats by viewModel.categoryStats.collectAsState()

    val isBoxDialogOpen by viewModel.isBoxDialogOpen.collectAsState()
    val boxToEdit by viewModel.boxToEdit.collectAsState()
    val isItemDialogOpen by viewModel.isItemDialogOpen.collectAsState()
    val itemToEdit by viewModel.itemToEdit.collectAsState()
    val prefilledItemZone by viewModel.prefilledItemZone.collectAsState()
    val prefilledItemBoxId by viewModel.prefilledItemBoxId.collectAsState()

    val boxToMove by viewModel.boxToMove.collectAsState()
    val itemToMove by viewModel.itemToMove.collectAsState()
    val itemToLoan by viewModel.itemToLoan.collectAsState()

    val isStatsDialogOpen by viewModel.isStatsDialogOpen.collectAsState()
    val isLoansSheetOpen by viewModel.isLoansSheetOpen.collectAsState()
    val isBackupDialogOpen by viewModel.isBackupDialogOpen.collectAsState()
    val isCategoryManagementOpen by viewModel.isCategoryManagementOpen.collectAsState()
    val isTagManagementOpen by viewModel.isTagManagementOpen.collectAsState()
    val allTagStats by viewModel.allTagStats.collectAsState()
    val suggestedTags by viewModel.suggestedTags.collectAsState()
    val lastTagMutation by viewModel.lastTagMutation.collectAsState()
    val backupDialogInitialTab by viewModel.backupDialogInitialTab.collectAsState()
    val backupProgressState by viewModel.backupProgressState.collectAsState()
    val boxViewMode by viewModel.boxViewMode.collectAsState()
    val storageUsageMb by viewModel.storageUsageMb.collectAsState()
    val themeMode by viewModel.themeMode.collectAsState()
    val sortOption by viewModel.sortOption.collectAsState()

    val deleteTarget by viewModel.deleteTarget.collectAsState()
    val snackbarMessage by viewModel.snackbarMessage.collectAsState()

    val isSearchAndFilterOpen by viewModel.isSearchOverlayOpen.collectAsState()
    val isAdvancedFiltersExpanded by viewModel.isAdvancedFiltersExpanded.collectAsState()
    val recentSearches by viewModel.recentSearches.collectAsState()
    val searchFilterZone by viewModel.searchFilterZone.collectAsState()
    val searchFilterCategories by viewModel.searchFilterCategories.collectAsState()
    val searchFilterTags by viewModel.searchFilterTags.collectAsState()
    val searchFilterStatus by viewModel.searchFilterStatus.collectAsState()
    val searchSortOption by viewModel.searchSortOption.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    var currentBottomTab by remember { mutableStateOf(AppBottomTab.CAJAS) }
    var isViewPopoverOpen by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Todo, 1: Subcajas, 2: Objetos
    var fabMenuExpanded by remember { mutableStateOf(false) }
    var rootAddMenuExpanded by remember { mutableStateOf(false) }

    // Map of collapsed state per zone name
    val collapsedZones = remember { mutableStateMapOf<String, Boolean>() }
    var createBoxInitialZone by remember { mutableStateOf<String?>(null) }
    var openZonesTabInReorderMode by remember { mutableStateOf(false) }
    var zoneToEditInMain by remember { mutableStateOf<ZoneEntity?>(null) }
    var zoneToEditIsNewFallback by remember { mutableStateOf(false) }
    var zoneToDeleteFromMain by remember { mutableStateOf<String?>(null) }

    // Selected item for rich Object Detail Sheet (Stitch AI Modal 2)
    var selectedItemForDetail by remember { mutableStateOf<ItemEntity?>(null) }

    val visibleRootBoxes = remember(rootBoxesWithDetails, activeZoneFilter) {
        val filter = activeZoneFilter?.trim()
        if (filter.isNullOrBlank()) {
            rootBoxesWithDetails
        } else {
            rootBoxesWithDetails.filter { it.box.zone?.trim().equals(filter, ignoreCase = true) }
        }
    }

    val looseInventoryItems = remember(allInventoryItems) {
        allInventoryItems.filter { it.boxId == null }
    }

    val boxItemCounts = remember(allInventoryItems) {
        allInventoryItems.mapNotNull { it.boxId }.groupingBy { it }.eachCount()
    }

    // Zone grouping computed in strict manual ZoneEntity.sortOrder (independent of InventorySortOption)
    val zoneGroups = remember(currentBoxId, visibleRootBoxes, allZoneEntities, activeZoneFilter, looseInventoryItems) {
        buildZoneGroups(
            currentBoxId = currentBoxId,
            visibleRootBoxes = visibleRootBoxes,
            allZoneEntities = allZoneEntities,
            activeZoneFilter = activeZoneFilter,
            looseItems = looseInventoryItems
        )
    }
    val activeZonesCount = remember(zoneGroups) { zoneGroups.size }

    val catalogItems = remember(allInventoryItems, allBoxes, activeZoneFilter) {
        val filter = activeZoneFilter?.trim()
        if (filter.isNullOrBlank()) {
            allInventoryItems
        } else {
            val matchingBoxIds = allBoxes
                .filter { it.zone?.trim().equals(filter, ignoreCase = true) }
                .map { it.id }
                .toSet()
            allInventoryItems.filter { item ->
                val bId = item.boxId
                if (bId != null) {
                    bId in matchingBoxIds
                } else {
                    item.zone?.trim().equals(filter, ignoreCase = true)
                }
            }
        }
    }
    val catalogItemsCount = catalogItems.size
    val catalogUnitsCount = remember(catalogItems) {
        catalogItems.sumOf { it.quantity.coerceAtLeast(0) }
    }
    val catalogDistinctBoxesCount = remember(catalogItems) {
        catalogItems.mapNotNull { it.boxId }.distinct().size
    }

    // Map to cache box paths for search results, item badges, and catalog detail sheets
    val boxPaths = remember { mutableStateMapOf<String, String>() }
    LaunchedEffect(allBoxes, searchResultsItems, itemsInBox, allInventoryItems, groupingMode) {
        val catalogIds = if (groupingMode == BoxGroupingMode.OBJETOS) {
            allInventoryItems.mapNotNull { it.boxId }
        } else {
            emptyList()
        }
        val allVisibleItemBoxes = (
            searchResultsItems.mapNotNull { it.boxId } +
                itemsInBox.mapNotNull { it.boxId } +
                catalogIds
            ).distinct()
        for (boxId in allVisibleItemBoxes) {
            boxPaths[boxId] = viewModel.getBoxBreadcrumbPath(boxId)
        }
    }

    // Intercept back button for nested navigation, tabs, popover, search, zone filter, and detail modal
    BackHandler(enabled = rootAddMenuExpanded || isViewPopoverOpen || isTagManagementOpen || isCategoryManagementOpen || selectedItemForDetail != null || isSearchAndFilterOpen || isSearchActive || searchQuery.isNotBlank() || currentBottomTab != AppBottomTab.CAJAS || currentBoxId != null || activeZoneFilter != null) {
        when {
            rootAddMenuExpanded -> {
                rootAddMenuExpanded = false
            }
            isViewPopoverOpen -> {
                isViewPopoverOpen = false
            }
            isTagManagementOpen -> {
                viewModel.closeTagManagement()
            }
            isCategoryManagementOpen -> {
                viewModel.closeCategoryManagement()
            }
            selectedItemForDetail != null -> {
                selectedItemForDetail = null
            }
            isSearchAndFilterOpen -> {
                viewModel.closeSearchOverlay()
            }
            searchQuery.isNotBlank() -> {
                viewModel.setSearchQuery("")
                viewModel.setSearchActive(false)
            }
            currentBottomTab != AppBottomTab.CAJAS -> {
                currentBottomTab = AppBottomTab.CAJAS
            }
            currentBoxId != null -> {
                viewModel.navigateBack()
            }
            activeZoneFilter != null -> {
                viewModel.clearZoneFilterForBoxes()
            }
            else -> {
                viewModel.navigateBack()
            }
        }
    }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    val isFiltering = searchQuery.isNotBlank() || isSearchActive || selectedCategoryFilter != null

    LaunchedEffect(currentBottomTab, currentBoxId, isSearchAndFilterOpen, isFiltering, groupingMode, isViewPopoverOpen) {
        if (currentBottomTab != AppBottomTab.CAJAS ||
            currentBoxId != null ||
            isSearchAndFilterOpen ||
            isFiltering ||
            groupingMode == BoxGroupingMode.OBJETOS ||
            isViewPopoverOpen
        ) {
            rootAddMenuExpanded = false
        }
    }

    val effectiveSearchTags = remember(searchFilterTags, allInventoryItems, isSearchAndFilterOpen) {
        if (!isSearchAndFilterOpen) emptySet()
        else computeActiveSearchTags(searchFilterTags, allInventoryItems)
    }
    val searchActiveFilterBadgeCount = remember(
        searchFilterZone,
        searchFilterCategories,
        effectiveSearchTags,
        searchFilterStatus,
        isSearchAndFilterOpen
    ) {
        if (!isSearchAndFilterOpen) 0
        else countActiveSearchFilters(searchFilterZone, searchFilterCategories, effectiveSearchTags, searchFilterStatus)
    }
    val searchMatchingBoxes = remember(
        allBoxes,
        searchQuery,
        searchFilterZone,
        searchFilterCategories,
        effectiveSearchTags,
        searchFilterStatus,
        searchSortOption,
        allInventoryItems,
        isSearchAndFilterOpen
    ) {
        if (!isSearchAndFilterOpen) emptyList()
        else computeMatchingSearchBoxes(
            allBoxes = allBoxes,
            searchQuery = searchQuery,
            selectedZone = searchFilterZone,
            selectedCategories = searchFilterCategories,
            effectiveSelectedTags = effectiveSearchTags,
            selectedStatus = searchFilterStatus,
            selectedSort = searchSortOption,
            itemsInInventory = allInventoryItems
        )
    }
    val searchDistinctZonesCount = remember(searchMatchingBoxes) {
        searchMatchingBoxes.mapNotNull { it.zone?.takeIf { z -> z.isNotBlank() && !z.equals("null", ignoreCase = true) } }
            .distinct().size
    }

    // Tanto la cabecera unificada como bottomBar gestionan sus propios WindowInsets
    // (statusBarsPadding / navigationBarsPadding) una única vez, evitando doble relleno superior.
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            UnifiedInventoryTopBar(
                isCajasTab = currentBottomTab == AppBottomTab.CAJAS,
                isSearchOpen = isSearchAndFilterOpen,
                isAdvancedFiltersExpanded = isAdvancedFiltersExpanded,
                searchQuery = searchQuery,
                activeFilterBadgeCount = searchActiveFilterBadgeCount,
                matchingBoxesCount = searchMatchingBoxes.size,
                distinctZonesCount = searchDistinctZonesCount,
                title = when (currentBottomTab) {
                    AppBottomTab.ZONAS -> "Administrar Zonas"
                    AppBottomTab.PRESTAMOS -> "Gestión de Préstamos"
                    AppBottomTab.AJUSTES -> "Ajustes"
                    AppBottomTab.CAJAS -> currentBox?.name ?: if (groupingMode == BoxGroupingMode.OBJETOS) {
                        "Todos los Objetos"
                    } else {
                        "Inventario de Cajas"
                    }
                },
                subtitle = when (currentBottomTab) {
                    AppBottomTab.ZONAS -> "${allZoneEntities.size} zonas · $totalBoxesCount cajas"
                    AppBottomTab.PRESTAMOS -> "$totalLoanedCount en préstamo"
                    AppBottomTab.AJUSTES -> "Preferencias y respaldos"
                    AppBottomTab.CAJAS -> if (currentBoxId == null) {
                        when (groupingMode) {
                            BoxGroupingMode.POR_ZONAS -> {
                                val zoneWord = if (activeZonesCount == 1) "zona" else "zonas"
                                val boxWord = if (visibleRootBoxes.size == 1) "caja" else "cajas"
                                "$activeZonesCount $zoneWord · ${visibleRootBoxes.size} $boxWord (${totalItemUnitsCount ?: 0} uds)"
                            }
                            BoxGroupingMode.TODAS_LAS_CAJAS -> {
                                val boxWord = if (visibleRootBoxes.size == 1) "caja" else "cajas"
                                val itemWord = if (totalItemsCount == 1) "objeto" else "objetos"
                                "${visibleRootBoxes.size} $boxWord · $totalItemsCount $itemWord (${totalItemUnitsCount ?: 0} uds)"
                            }
                            BoxGroupingMode.OBJETOS -> {
                                val itemWord = if (catalogItemsCount == 1) "objeto" else "objetos"
                                val boxWord = if (catalogDistinctBoxesCount == 1) "caja" else "cajas"
                                "$catalogItemsCount $itemWord · $catalogUnitsCount uds en $catalogDistinctBoxesCount $boxWord"
                            }
                        }
                    } else {
                        "${rootBoxesWithDetails.size} subcajas · ${itemsInBox.size} objetos"
                    }
                },
                brandIcon = if (currentBottomTab == AppBottomTab.CAJAS && currentBoxId == null) {
                    when (groupingMode) {
                        BoxGroupingMode.POR_ZONAS -> Icons.Default.LocationOn
                        BoxGroupingMode.TODAS_LAS_CAJAS -> Icons.Default.Inventory2
                        BoxGroupingMode.OBJETOS -> Icons.Default.Category
                    }
                } else {
                    Icons.Default.Inventory2
                },
                showBackArrowAtRest = currentBoxId != null || currentBottomTab != AppBottomTab.CAJAS,
                onBackAtRest = {
                    if (currentBottomTab != AppBottomTab.CAJAS) {
                        currentBottomTab = AppBottomTab.CAJAS
                    } else {
                        viewModel.navigateBack()
                    }
                },
                displayFormat = activeDisplayFormat,
                groupingMode = groupingMode,
                gridColumns = gridColumns,
                activeZonesCount = activeZonesCount,
                totalVisibleBoxesCount = visibleRootBoxes.size,
                totalItemsCount = catalogItemsCount,
                totalUnitsCount = catalogUnitsCount,
                showGroupingSection = currentBoxId == null,
                isViewPopoverOpen = isViewPopoverOpen,
                onToggleViewPopover = { isViewPopoverOpen = !isViewPopoverOpen },
                onDismissViewPopover = { isViewPopoverOpen = false },
                onSelectGrouping = { viewModel.setGroupingMode(it) },
                onSelectFormat = { format ->
                    if (currentBoxId != null) {
                        viewModel.setBoxDisplayFormat(format)
                    } else {
                        viewModel.setDisplayFormat(format)
                    }
                },
                onOpenQuickSearch = {
                    isViewPopoverOpen = false
                    viewModel.openQuickSearch()
                },
                onOpenAdvancedSearch = {
                    isViewPopoverOpen = false
                    viewModel.openAdvancedSearch()
                },
                onCloseSearch = { viewModel.closeSearchOverlay() },
                onQueryChange = { viewModel.setSearchQuery(it) },
                onRecordSearchQuery = { viewModel.recordSearchQuery(it) },
                onToggleAdvancedFilters = { viewModel.toggleAdvancedFilters() },
                onClearFilters = { viewModel.clearSearchFilters() },
                breadcrumbs = breadcrumbs,
                showBreadcrumbs = currentBottomTab == AppBottomTab.CAJAS && (currentBoxId != null || breadcrumbs.isNotEmpty()),
                onRootBreadcrumbClick = { viewModel.navigateToRoot() },
                onBreadcrumbClick = { box -> viewModel.openBox(box.id) }
            )
        },
        bottomBar = {
            // =====================================================================
            // BOTTOM DOCK M3 (Píldora indicadora activa + badge numérico de préstamos)
            // =====================================================================
            Surface(
                color = MaterialTheme.colorScheme.background.copy(alpha = 0.95f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .height(64.dp)
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Tab 1: Cajas (active by default)
                    val isCajasActive = currentBottomTab == AppBottomTab.CAJAS
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                if (isFiltering) {
                                    viewModel.setSearchQuery("")
                                    viewModel.setSearchActive(false)
                                }
                                isViewPopoverOpen = false
                                if (isSearchAndFilterOpen) {
                                    viewModel.closeSearchOverlay()
                                }
                                currentBottomTab = AppBottomTab.CAJAS
                            }
                            .padding(vertical = 4.dp)
                            .testTag("bottom_nav_cajas")
                    ) {
                        Box(
                            modifier = Modifier
                                .width(48.dp)
                                .height(28.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isCajasActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)
                                    else Color.Transparent
                                )
                                .then(
                                    if (isCajasActive) Modifier.testTag("bottom_nav_active_pill_cajas")
                                    else Modifier
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Inventory2,
                                contentDescription = "Cajas",
                                tint = if (isCajasActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Cajas",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isCajasActive) FontWeight.Bold else FontWeight.Normal,
                            color = if (isCajasActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp
                        )
                    }

                    // Tab 2: Zonas
                    val isZonasActive = currentBottomTab == AppBottomTab.ZONAS
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                isViewPopoverOpen = false
                                if (isSearchAndFilterOpen) {
                                    viewModel.closeSearchOverlay()
                                }
                                currentBottomTab = AppBottomTab.ZONAS
                            }
                            .padding(vertical = 4.dp)
                            .testTag("bottom_nav_zonas")
                    ) {
                        Box(
                            modifier = Modifier
                                .width(48.dp)
                                .height(28.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isZonasActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)
                                    else Color.Transparent
                                )
                                .then(
                                    if (isZonasActive) Modifier.testTag("bottom_nav_active_pill_zonas")
                                    else Modifier
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.GridView,
                                contentDescription = "Zonas",
                                tint = if (isZonasActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Zonas",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isZonasActive) FontWeight.Bold else FontWeight.Normal,
                            color = if (isZonasActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp
                        )
                    }

                    // Tab 3: Préstamos
                    val isPrestamosActive = currentBottomTab == AppBottomTab.PRESTAMOS
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                isViewPopoverOpen = false
                                if (isSearchAndFilterOpen) {
                                    viewModel.closeSearchOverlay()
                                }
                                currentBottomTab = AppBottomTab.PRESTAMOS
                            }
                            .padding(vertical = 4.dp)
                            .testTag("bottom_nav_prestamos")
                    ) {
                        Box(
                            modifier = Modifier
                                .width(48.dp)
                                .height(28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .clip(CircleShape)
                                    .background(
                                        if (isPrestamosActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)
                                        else Color.Transparent
                                    )
                                    .then(
                                        if (isPrestamosActive) Modifier.testTag("bottom_nav_active_pill_prestamos")
                                        else Modifier
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SwapHoriz,
                                    contentDescription = "Préstamos",
                                    tint = if (isPrestamosActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            if (totalLoanedCount > 0) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = (-2).dp, y = (-2).dp)
                                        .defaultMinSize(minWidth = 16.dp, minHeight = 16.dp)
                                        .testTag("loans_nav_badge")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = if (totalLoanedCount > 99) "99+" else "$totalLoanedCount",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            fontSize = 10.sp,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Préstamos",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isPrestamosActive) FontWeight.Bold else FontWeight.Normal,
                            color = if (isPrestamosActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp
                        )
                    }

                    // Tab 4: Ajustes
                    val isAjustesActive = currentBottomTab == AppBottomTab.AJUSTES
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                isViewPopoverOpen = false
                                if (isSearchAndFilterOpen) {
                                    viewModel.closeSearchOverlay()
                                }
                                currentBottomTab = AppBottomTab.AJUSTES
                            }
                            .padding(vertical = 4.dp)
                            .testTag("bottom_nav_ajustes")
                    ) {
                        Box(
                            modifier = Modifier
                                .width(48.dp)
                                .height(28.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isAjustesActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)
                                    else Color.Transparent
                                )
                                .then(
                                    if (isAjustesActive) Modifier.testTag("bottom_nav_active_pill_ajustes")
                                    else Modifier
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Ajustes",
                                tint = if (isAjustesActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Ajustes",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isAjustesActive) FontWeight.Bold else FontWeight.Normal,
                            color = if (isAjustesActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (currentBottomTab == AppBottomTab.CAJAS && !isSearchAndFilterOpen) {
                Box {
                    if (currentBoxId == null && !isFiltering) {
                        if (groupingMode == BoxGroupingMode.OBJETOS) {
                            Button(
                                onClick = { viewModel.openCreateItemDialog(initialZone = activeZoneFilter) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                shape = RoundedCornerShape(16.dp),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp),
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("add_catalog_item_fab")
                            ) {
                                Icon(Icons.Default.PostAdd, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Nuevo Objeto", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            }
                        } else {
                            val addIconRotation by animateFloatAsState(
                                targetValue = if (rootAddMenuExpanded) 45f else 0f,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                label = "rootAddIconRotation"
                            )
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AnimatedVisibility(
                                    visible = rootAddMenuExpanded,
                                    enter = fadeIn(tween(180)) +
                                        expandVertically(expandFrom = Alignment.Bottom, animationSpec = tween(220)) +
                                        slideInVertically(initialOffsetY = { it / 3 }, animationSpec = tween(220)),
                                    exit = fadeOut(tween(140)) +
                                        shrinkVertically(shrinkTowards = Alignment.Bottom, animationSpec = tween(180)) +
                                        slideOutVertically(targetOffsetY = { it / 3 }, animationSpec = tween(180))
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.End,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Button(
                                            onClick = {
                                                rootAddMenuExpanded = false
                                                viewModel.openCreateItemDialog(initialZone = activeZoneFilter)
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.surface,
                                                contentColor = MaterialTheme.colorScheme.primary
                                            ),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                                            shape = RoundedCornerShape(16.dp),
                                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp),
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 48.dp)
                                                .height(52.dp)
                                                .testTag("add_root_item_fab")
                                        ) {
                                            Icon(Icons.Default.PostAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Objeto", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        }

                                        Button(
                                            onClick = {
                                                rootAddMenuExpanded = false
                                                viewModel.openCreateBoxDialog(initialZone = activeZoneFilter)
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = MaterialTheme.colorScheme.onPrimary
                                            ),
                                            shape = RoundedCornerShape(16.dp),
                                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp),
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 48.dp)
                                                .height(52.dp)
                                                .testTag("add_root_box_fab")
                                        ) {
                                            Icon(Icons.Default.AddBox, contentDescription = null, modifier = Modifier.size(22.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Nueva Caja", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                        }
                                    }
                                }

                                Button(
                                    onClick = {
                                        isViewPopoverOpen = false
                                        rootAddMenuExpanded = !rootAddMenuExpanded
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (rootAddMenuExpanded) {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        },
                                        contentColor = if (rootAddMenuExpanded) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.onPrimary
                                        }
                                    ),
                                    border = if (rootAddMenuExpanded) {
                                        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                    } else {
                                        null
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .height(52.dp)
                                        .testTag("add_root_new_fab")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = if (rootAddMenuExpanded) {
                                            "Cerrar menú de creación"
                                        } else {
                                            "Crear nuevo elemento"
                                        },
                                        modifier = Modifier
                                            .size(20.dp)
                                            .rotate(addIconRotation)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (rootAddMenuExpanded) "Cerrar" else "Nuevo",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                }
                            }
                        }
                    } else {
                        FloatingActionButton(
                            onClick = { fabMenuExpanded = true },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color(0xFF2F1500),
                            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .padding(bottom = 8.dp)
                                .testTag("box_add_menu_fab")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Añadir a la caja")
                        }

                        DropdownMenu(
                            expanded = fabMenuExpanded,
                            onDismissRequest = { fabMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Nuevo Objeto") },
                                leadingIcon = { Icon(Icons.Default.PostAdd, contentDescription = null) },
                                onClick = {
                                    fabMenuExpanded = false
                                    viewModel.openCreateItemDialog()
                                },
                                modifier = Modifier.testTag("menu_add_item")
                            )
                            DropdownMenuItem(
                                text = { Text("Nueva Subcaja") },
                                leadingIcon = { Icon(Icons.Default.Inventory2, contentDescription = null) },
                                onClick = {
                                    fabMenuExpanded = false
                                    viewModel.openCreateBoxDialog()
                                },
                                modifier = Modifier.testTag("menu_add_subbox")
                            )
                        }
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = Modifier.fillMaxSize()
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()