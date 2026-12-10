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
                    .padding(innerPadding)
            ) {
            when (currentBottomTab) {
                // =============================================================
                // TAB 1: ZONAS
                // =============================================================
                AppBottomTab.ZONAS -> {
                    ZonesView(
                        zones = allZoneEntities,
                        allBoxes = allBoxes,
                        allItems = allInventoryItems,
                        onZoneClick = { zoneName ->
                            viewModel.selectZoneFilterForBoxes(zoneName)
                            currentBottomTab = AppBottomTab.CAJAS
                        },
                        onBoxClick = { boxId ->
                            viewModel.openBox(boxId)
                            currentBottomTab = AppBottomTab.CAJAS
                        },
                        onAssignBoxZone = { box, targetZoneName ->
                            viewModel.assignBoxToZone(box, targetZoneName)
                        },
                        onCreateZone = { name, description, iconKey, colorHex ->
                            viewModel.createZone(name, description, iconKey, colorHex)
                        },
                        onUpdateZone = { originalName, newName, description, iconKey, colorHex ->
                            viewModel.updateZone(originalName, newName, description, iconKey, colorHex)
                        },
                        onDeleteZone = { name ->
                            viewModel.deleteZone(name)
                        },
                        onReorderZones = { orderedZoneNames ->
                            viewModel.reorderZones(orderedZoneNames)
                        },
                        onAddItem = { zoneName ->
                            viewModel.openCreateItemDialog(initialZone = zoneName)
                        },
                        startInReorderMode = openZonesTabInReorderMode,
                        onStartInReorderModeConsumed = {
                            openZonesTabInReorderMode = false
                        }
                    )
                }

                // =============================================================
                // TAB 2: PRÉSTAMOS (Contenido embebido con TopBar y BottomBar visibles)
                // =============================================================
                AppBottomTab.PRESTAMOS -> {
                    LoansScreenContent(
                        loanedItems = loanedItems,
                        totalInventoryItemsCount = totalItemsCount,
                        onReturnItem = { item -> viewModel.returnItem(item) },
                        onItemClick = { item -> selectedItemForDetail = item },
                        showHeader = false,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("loans_tab_content")
                    )
                }

                // =============================================================
                // TAB 3: AJUSTES
                // =============================================================
                AppBottomTab.AJUSTES -> {
                    SettingsScreen(
                        totalBoxesCount = totalBoxesCount,
                        totalItemsCount = totalItemsCount,
                        totalItemUnitsCount = totalItemUnitsCount ?: 0,
                        storageUsageMb = storageUsageMb,
                        onRefreshStorageStats = { viewModel.refreshStorageStats() },
                        boxViewMode = boxViewMode,
                        displayFormat = boxDisplayFormat,
                        gridColumns = gridColumns,
                        onViewModeChange = { viewModel.setBoxViewMode(it) },
                        onDisplayFormatChange = { viewModel.setBoxDisplayFormat(it) },
                        onGridColumnsChange = { viewModel.setGridColumns(it) },
                        themeMode = themeMode,
                        onThemeModeChange = { viewModel.setThemeMode(it) },
                        onOpenBackup = { viewModel.openBackupDialog() },
                        onExportCsvToFile = { uri -> viewModel.exportCsvToUri(uri, context) },
                        onExportPdfToFile = { uri -> viewModel.exportPdfToUri(uri, context) },
                        onImportJsonFromFile = { uri -> viewModel.importJsonFromUri(uri, context) },
                        categoryStats = categoryStats,
                        allBoxes = allBoxes,
                        zoneEntities = allZoneEntities,
                        tagsCount = allTagStats.size,
                        categoriesCount = categories.size,
                        onManageTags = { viewModel.openTagManagement() },
                        onManageCategories = { viewModel.openCategoryManagement() }
                    )
                }

                // =============================================================
                // TAB 0: CAJAS (MAIN CUADRÍCULA POR ZONAS CON FOTO PORTADA)
                // =============================================================
                AppBottomTab.CAJAS -> {
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (currentBoxId == null) {
                        // =============================================================
                        // VISTA PRINCIPAL RAÍZ: POR ZONAS / TODAS LAS CAJAS
                        // =============================================================
                        val zonePalette = remember {
                            listOf(
                                Color(0xFFF59E0B), // Amber
                                Color(0xFF3B82F6), // Blue
                                Color(0xFF10B981), // Emerald
                                Color(0xFFA855F7), // Purple
                                Color(0xFFEF4444), // Red
                                Color(0xFF14B8A6), // Teal
                                Color(0xFFC26343), // Terracotta
                                Color(0xFFEAB308), // Yellow
                                Color(0xFF6366F1)  // Indigo
                            )
                        }

                        LazyColumn(
                            contentPadding = PaddingValues(vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            // Sub-barra compacta: Agrupación activa + colapsar zonas + Ordenar (desacoplada)
                            item(key = "inventory_sub_bar") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp)
                                        .testTag("inventory_sub_bar"),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AccountTree,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        val groupingSummary = buildAnnotatedString {
                                            append("Agrupación: ")
                                            withStyle(
                                                SpanStyle(
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onBackground
                                                )
                                            ) {
                                                when (groupingMode) {
                                                    BoxGroupingMode.POR_ZONAS -> append("Por Zonas ($activeZonesCount)")
                                                    BoxGroupingMode.TODAS_LAS_CAJAS -> append("Todas las Cajas (${visibleRootBoxes.size})")
                                                    BoxGroupingMode.OBJETOS -> append("Objetos ($catalogItemsCount)")
                                                }
                                            }
                                        }
                                        Text(
                                            text = groupingSummary,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    InventorySortDropdownMenu(
                                        currentSort = sortOption,
                                        onSelectSort = { viewModel.setSortOption(it) }
                                    )
                                }
                            }

                            // Banner de filtro activo por zona (cuando se navega desde Administrar Zonas)
                            if (activeZoneFilter != null) {
                                item(key = "active_zone_filter_banner") {
                                    val filteredEntity = zoneEntityMap[activeZoneFilter.orEmpty().trim().lowercase()]
                                    val zoneColor = filteredEntity?.colorHex?.let { parseColorSafe(it) }
                                        ?: MaterialTheme.colorScheme.primary
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = zoneColor.copy(alpha = 0.12f),
                                        border = BorderStroke(1.dp, zoneColor.copy(alpha = 0.4f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp)
                                            .testTag("active_zone_filter_banner")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                                    .background(zoneColor.copy(alpha = 0.18f), CircleShape)
                                                    .border(1.dp, zoneColor.copy(alpha = 0.4f), CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = IconMapper.getZoneIcon(filteredEntity?.iconKey),
                                                    contentDescription = null,
                                                    tint = zoneColor,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Zona: ${filteredEntity?.name ?: activeZoneFilter}",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (!filteredEntity?.description.isNullOrBlank()) {
                                                    Text(
                                                        text = filteredEntity!!.description,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            IconButton(
                                                onClick = { viewModel.clearZoneFilterForBoxes() },
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("clear_zone_filter_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Quitar filtro de zona",
                                                    tint = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Estado vacío / rama de contenido principal según agrupación activa
                            if (groupingMode == BoxGroupingMode.OBJETOS) {
                                if (catalogItems.isEmpty()) {
                                    item(key = "empty_items_catalog_state") {
                                        Surface(
                                            shape = RoundedCornerShape(20.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(32.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Category,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                                                    modifier = Modifier.size(56.dp)
                                                )
                                                Spacer(modifier = Modifier.height(14.dp))
                                                Text(
                                                    text = if (activeZoneFilter != null) {
                                                        "No hay objetos en «$activeZoneFilter»"
                                                    } else {
                                                        "No tienes objetos todavía"
                                                    },
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Text(
                                                    text = "Pulsa «Nuevo Objeto» para registrarlo directamente en una zona o dentro de una caja.",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                                )
                                                Spacer(modifier = Modifier.height(14.dp))
                                                Button(
                                                    onClick = { viewModel.openCreateItemDialog(initialZone = activeZoneFilter) },
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier.testTag("empty_catalog_add_item_btn")
                                                ) {
                                                    Icon(Icons.Default.PostAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("Nuevo Objeto", fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                } else if (activeDisplayFormat == BoxDisplayFormat.CUADRICULA) {
                                    val safeCols = if (gridColumns == 3) 3 else 2
                                    val chunkedCatalog = catalogItems.chunked(safeCols)
                                    items(
                                        count = chunkedCatalog.size,
                                        key = { idx -> "catalog_row_${chunkedCatalog[idx].joinToString("_") { it.id }}" }
                                    ) { rowIdx ->
                                        val rowItems = chunkedCatalog[rowIdx]
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp),
                                            horizontalArrangement = Arrangement.spacedBy(if (safeCols == 3) 8.dp else 10.dp)
                                        ) {
                                            rowItems.forEach { item ->
                                                val category = categories.find { it.id == item.categoryId }
                                                val locLabel = remember(item.boxId, item.zone, allBoxes) {
                                                    item.boxId?.let { bId ->
                                                        allBoxes.find { it.id == bId }?.let { b ->
                                                            val z = b.zone?.takeIf { it.isNotBlank() }
                                                            if (z != null) "$z › ${b.name}" else b.name
                                                        }
                                                    } ?: run {
                                                        val z = item.zone?.takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
                                                        if (z != null) "$z · Sin caja" else "Sin caja"
                                                    }
                                                }
                                                Box(modifier = Modifier.weight(1f)) {
                                                    ItemGridCard(
                                                        item = item,
                                                        category = category,
                                                        locationLabel = locLabel,
                                                        onQuantityChange = { delta -> viewModel.adjustItemQuantity(item, delta) },
                                                        onMove = { viewModel.openMoveItemDialog(item) },
                                                        onEdit = { viewModel.openEditItemDialog(item) },
                                                        onDelete = { viewModel.requestDeleteItem(item) },
                                                        onLoan = { viewModel.openLoanDialog(item) },
                                                        onReturnLoan = { viewModel.returnItem(item) },
                                                        onClick = { selectedItemForDetail = item }
                                                    )
                                                }
                                            }
                                            repeat(safeCols - rowItems.size) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                } else if (activeDisplayFormat == BoxDisplayFormat.LISTA_DENSA) {
                                    items(catalogItems, key = { "catalog_dense_${it.id}" }) { item ->
                                        val category = categories.find { it.id == item.categoryId }
                                        val locLabel = remember(item.boxId, item.zone, allBoxes) {
                                            item.boxId?.let { bId ->
                                                allBoxes.find { it.id == bId }?.let { b ->
                                                    val z = b.zone?.takeIf { it.isNotBlank() }
                                                    if (z != null) "$z › ${b.name}" else b.name
                                                }
                                            } ?: run {
                                                val z = item.zone?.takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
                                                if (z != null) "$z · Sin caja" else "Sin caja"
                                            }
                                        }
                                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                            ItemDenseRow(
                                                item = item,
                                                category = category,
                                                locationLabel = locLabel,
                                                onClick = { selectedItemForDetail = item }
                                            )
                                        }
                                    }
                                } else {
                                    items(catalogItems, key = { "catalog_${it.id}" }) { item ->
                                        val category = categories.find { it.id == item.categoryId }
                                        val locLabel = remember(item.boxId, item.zone, allBoxes) {
                                            item.boxId?.let { bId ->
                                                allBoxes.find { it.id == bId }?.let { b ->
                                                    val z = b.zone?.takeIf { it.isNotBlank() }
                                                    if (z != null) "$z › ${b.name}" else b.name
                                                }
                                            } ?: run {
                                                val z = item.zone?.takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
                                                if (z != null) "$z · Sin caja" else "Sin caja"
                                            }
                                        }
                                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                            ItemCard(
                                                item = item,
                                                category = category,
                                                locationLabel = locLabel,
                                                onQuantityChange = { delta -> viewModel.adjustItemQuantity(item, delta) },
                                                onMove = { viewModel.openMoveItemDialog(item) },
                                                onEdit = { viewModel.openEditItemDialog(item) },
                                                onDelete = { viewModel.requestDeleteItem(item) },
                                                onLoan = { viewModel.openLoanDialog(item) },
                                                onReturnLoan = { viewModel.returnItem(item) },
                                                onClick = { selectedItemForDetail = item }
                                            )
                                        }
                                    }
                                }
                            } else if (visibleRootBoxes.isEmpty() && (groupingMode != BoxGroupingMode.POR_ZONAS || zoneGroups.isEmpty())) {
                                item(key = "empty_boxes_state") {
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(32.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Inventory2,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                                                modifier = Modifier.size(56.dp)
                                            )
                                            Spacer(modifier = Modifier.height(14.dp))
                                            Text(
                                                text = if (activeZoneFilter != null) {
                                                    "No hay cajas en «$activeZoneFilter»"
                                                } else {
                                                    "No tienes cajas todavía"
                                                },
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = if (activeZoneFilter != null) {
                                                    "Pulsa «Nueva Caja» para añadir una aquí o quita el filtro de zona."
                                                } else {
                                                    "Pulsa «Nueva Caja» para empezar a organizar tu inventario por zonas."
                                                },
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            } else if (groupingMode == BoxGroupingMode.TODAS_LAS_CAJAS) {
                                // Listado continuo respetando sortOption y displayFormat/gridColumns
                                boxesFormatItems(
                                    boxes = visibleRootBoxes,
                                    displayFormat = activeDisplayFormat,
                                    gridColumns = gridColumns,
                                    loanedCountsByBox = loanedCountsByBox,
                                    showZoneInCards = true,
                                    showZoneInGridCards = true,
                                    groupingMode = BoxGroupingMode.TODAS_LAS_CAJAS,
                                    keyPrefix = "all_boxes",
                                    zoneEntities = zoneEntityMap,
                                    itemModifier = Modifier.padding(horizontal = 16.dp),
                                    onBoxClick = { viewModel.openBox(it) },
                                    onMoveBox = { viewModel.openMoveBoxDialog(it) },
                                    onEditBox = { viewModel.openEditBoxDialog(it) },
                                    onDeleteBox = { viewModel.requestDeleteBox(it) }
                                )
                            } else {
                                // =============================================================
                                // POR ZONAS: Acordeones por zona en orden manual usando formato visual activo
                                // =============================================================
                                zoneGroups.forEach { (zoneName, displayBoxes) ->
                                    item(key = "zone_$zoneName") {
                                        val isCollapsed = collapsedZones[zoneName] ?: false
                                        val zoneEntity = zoneEntityMap[zoneName.trim().lowercase()]
                                        val zoneColorIndex = kotlin.math.abs(zoneName.hashCode()) % zonePalette.size
                                        val zoneTagColor = zoneEntity?.colorHex?.let { parseColorSafe(it) }
                                            ?: zonePalette[zoneColorIndex]
                                        val isUnassignedGroup = zoneName == "Cajas sin zona asignada" || zoneName == "Sin estancia asignada"
                                        val targetZone = if (isUnassignedGroup) null else zoneName
                                        val looseItemsInZone = remember(looseInventoryItems, zoneName, isUnassignedGroup) {
                                            if (isUnassignedGroup) {
                                                looseInventoryItems.filter { it.zone.isNullOrBlank() || it.zone.equals("null", ignoreCase = true) }
                                            } else {
                                                looseInventoryItems.filter {
                                                    it.zone?.trim().equals(zoneName.trim(), ignoreCase = true)
                                                }
                                            }
                                        }

                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            ZoneGroupHeader(
                                                zoneName = zoneName,
                                                boxesCount = displayBoxes.size,
                                                zoneEntity = zoneEntity,
                                                zoneColor = zoneTagColor,
                                                isCollapsed = isCollapsed,
                                                onToggleExpand = {
                                                    collapsedZones[zoneName] = !isCollapsed
                                                },
                                                looseItemsCount = looseItemsInZone.size,
                                                onAddBoxHere = if (!isUnassignedGroup && targetZone != null) {
                                                    {
                                                        createBoxInitialZone = targetZone
                                                        viewModel.openCreateBoxDialog(initialZone = targetZone)
                                                    }
                                                } else {
                                                    null
                                                },
                                                onEditZone = if (!isUnassignedGroup) {
                                                    {
                                                        zoneToEditInMain = zoneEntity ?: ZoneEntity(name = zoneName)
                                                        zoneToEditIsNewFallback = (zoneEntity == null)
                                                    }
                                                } else {
                                                    null
                                                },
                                                onReorderZones = if (!isUnassignedGroup) {
                                                    {
                                                        openZonesTabInReorderMode = allZoneEntities.size > 1
                                                        currentBottomTab = AppBottomTab.ZONAS
                                                    }
                                                } else {
                                                    null
                                                },
                                                onManageAllZones = if (!isUnassignedGroup) {
                                                    {
                                                        openZonesTabInReorderMode = false
                                                        currentBottomTab = AppBottomTab.ZONAS
                                                    }
                                                } else {
                                                    null
                                                },
                                                onDeleteZone = if (!isUnassignedGroup) {
                                                    {
                                                        zoneToDeleteFromMain = zoneName
                                                    }
                                                } else {
                                                    null
                                                }
                                            )

                                            AnimatedVisibility(
                                                visible = !isCollapsed,
                                                enter = fadeIn(),
                                                exit = fadeOut()
                                            ) {
                                                val isEmptyDossierOrList = displayBoxes.isEmpty() &&
                                                    (activeDisplayFormat == BoxDisplayFormat.DOSSIER || activeDisplayFormat == BoxDisplayFormat.LISTA_DENSA)
                                                val willRenderSideBySideLooseButton = targetZone != null &&
                                                    looseItemsInZone.isEmpty() &&
                                                    activeDisplayFormat == BoxDisplayFormat.CUADRICULA
                                                Column(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    if (isEmptyDossierOrList) {
                                                        Text(
                                                            text = "Sin cajas en esta zona",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .padding(horizontal = 16.dp, vertical = 2.dp)
                                                                .testTag("empty_zone_label_$zoneName")
                                                        )
                                                    } else {
                                                        BoxesFormatSection(
                                                            boxes = displayBoxes,
                                                            displayFormat = activeDisplayFormat,
                                                            gridColumns = gridColumns,
                                                            loanedCountsByBox = loanedCountsByBox,
                                                            showZoneInCards = false,
                                                            showZoneInGridCards = false,
                                                            groupingMode = BoxGroupingMode.POR_ZONAS,
                                                            onBoxClick = { viewModel.openBox(it) },
                                                            onMoveBox = { viewModel.openMoveBoxDialog(it) },
                                                            onEditBox = { viewModel.openEditBoxDialog(it) },
                                                            onDeleteBox = { viewModel.requestDeleteBox(it) },
                                                            zoneNameForAddAction = zoneName,
                                                            onAddBoxToZone = {
                                                                createBoxInitialZone = targetZone
                                                                viewModel.openCreateBoxDialog(initialZone = targetZone)
                                                            },
                                                            onAddLooseItemToZone = if (willRenderSideBySideLooseButton) {
                                                                { viewModel.openCreateItemDialog(initialZone = targetZone) }
                                                            } else {
                                                                null
                                                            },
                                                            zoneEntities = zoneEntityMap,
                                                            modifier = Modifier.padding(horizontal = 16.dp)
                                                        )
                                                    }

                                                    // Objetos sin caja dentro de esta zona (debajo de las cajas)
                                                    if (looseItemsInZone.isNotEmpty()) {
                                                        Row(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .padding(horizontal = 16.dp)
                                                                .padding(top = 4.dp)
                                                                .testTag("zone_loose_items_header_$zoneName"),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Default.LocationOn,
                                                                    contentDescription = null,
                                                                    tint = zoneTagColor,
                                                                    modifier = Modifier.size(15.dp)
                                                                )
                                                                Text(
                                                                    text = "Objetos sin caja (${looseItemsInZone.size})",
                                                                    style = MaterialTheme.typography.labelLarge,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = MaterialTheme.colorScheme.onSurface
                                                                )
                                                            }
                                                            if (targetZone != null) {
                                                                Surface(
                                                                    shape = RoundedCornerShape(8.dp),
                                                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                                                                    modifier = Modifier
                                                                        .minimumInteractiveComponentSize()
                                                                        .clip(RoundedCornerShape(8.dp))
                                                                        .clickable { viewModel.openCreateItemDialog(initialZone = targetZone) }
                                                                        .testTag("zone_add_loose_item_$zoneName")
                                                                ) {
                                                                    Row(
                                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                                        verticalAlignment = Alignment.CenterVertically,
                                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                                    ) {
                                                                        Icon(
                                                                            imageVector = Icons.Default.Add,
                                                                            contentDescription = null,
                                                                            tint = MaterialTheme.colorScheme.primary,
                                                                            modifier = Modifier.size(13.dp)
                                                                        )
                                                                        Text(
                                                                            text = "Objeto",
                                                                            style = MaterialTheme.typography.labelSmall,
                                                                            fontWeight = FontWeight.Bold,
                                                                            color = MaterialTheme.colorScheme.primary
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                        }

                                                        if (activeDisplayFormat == BoxDisplayFormat.CUADRICULA) {
                                                            val safeCols = if (gridColumns == 3) 3 else 2
                                                            looseItemsInZone.chunked(safeCols).forEach { rowItems ->
                                                                Row(
                                                                    modifier = Modifier
                                                                        .fillMaxWidth()
                                                                        .padding(horizontal = 16.dp),
                                                                    horizontalArrangement = Arrangement.spacedBy(if (safeCols == 3) 8.dp else 10.dp)
                                                                ) {
                                                                    rowItems.forEach { looseItem ->
                                                                        val category = categories.find { it.id == looseItem.categoryId }
                                                                        Box(modifier = Modifier.weight(1f)) {
                                                                            ItemGridCard(
                                                                                item = looseItem,
                                                                                category = category,
                                                                                locationLabel = "Directo en zona",
                                                                                onQuantityChange = { delta -> viewModel.adjustItemQuantity(looseItem, delta) },
                                                                                onMove = { viewModel.openMoveItemDialog(looseItem) },
                                                                                onEdit = { viewModel.openEditItemDialog(looseItem) },
                                                                                onDelete = { viewModel.requestDeleteItem(looseItem) },
                                                                                onLoan = { viewModel.openLoanDialog(looseItem) },
                                                                                onReturnLoan = { viewModel.returnItem(looseItem) },
                                                                                onClick = { selectedItemForDetail = looseItem }
                                                                            )
                                                                        }
                                                                    }
                                                                    repeat(safeCols - rowItems.size) {
                                                                        Spacer(modifier = Modifier.weight(1f))
                                                                    }
                                                                }
                                                            }
                                                        } else {
                                                            looseItemsInZone.forEach { looseItem ->
                                                                val category = categories.find { it.id == looseItem.categoryId }
                                                                ItemCard(
                                                                    item = looseItem,
                                                                    category = category,
                                                                    locationLabel = "Directo en zona · Sin caja",
                                                                    onQuantityChange = { delta -> viewModel.adjustItemQuantity(looseItem, delta) },
                                                                    onMove = { viewModel.openMoveItemDialog(looseItem) },
                                                                    onEdit = { viewModel.openEditItemDialog(looseItem) },
                                                                    onDelete = { viewModel.requestDeleteItem(looseItem) },
                                                                    onLoan = { viewModel.openLoanDialog(looseItem) },
                                                                    onReturnLoan = { viewModel.returnItem(looseItem) },
                                                                    onClick = { selectedItemForDetail = looseItem },
                                                                    modifier = Modifier.padding(horizontal = 16.dp)
                                                                )
                                                            }
                                                        }
                                                    } else if (targetZone != null && activeDisplayFormat == BoxDisplayFormat.CUADRICULA && !willRenderSideBySideLooseButton) {
                                                        Row(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .padding(horizontal = 16.dp),
                                                            horizontalArrangement = Arrangement.End
                                                        ) {
                                                            Surface(
                                                                shape = RoundedCornerShape(8.dp),
                                                                color = MaterialTheme.colorScheme.surface,
                                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                                                modifier = Modifier
                                                                    .minimumInteractiveComponentSize()
                                                                    .clip(RoundedCornerShape(8.dp))
                                                                    .clickable { viewModel.openCreateItemDialog(initialZone = targetZone) }
                                                                    .testTag("zone_add_loose_item_$zoneName")
                                                            ) {
                                                                Row(
                                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                                ) {
                                                                    Icon(
                                                                        imageVector = Icons.Default.PostAdd,
                                                                        contentDescription = null,
                                                                        tint = MaterialTheme.colorScheme.primary,
                                                                        modifier = Modifier.size(14.dp)
                                                                    )
                                                                    Text(
                                                                        text = "+ Objeto suelto en $zoneName",
                                                                        style = MaterialTheme.typography.labelSmall,
                                                                        fontWeight = FontWeight.SemiBold,
                                                                        color = MaterialTheme.colorScheme.primary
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
                            }
                            item(key = "root_inventory_bottom_spacer") {
                                Spacer(modifier = Modifier.height(76.dp))
                            }
                        }
                    } else {
                        // =============================================================
                        // VISTA DENTRO DE UNA CAJA (Navegación con subcajas / objetos)
                        // =============================================================
                        val activeBox = currentBox
                        if (activeBox == null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                androidx.compose.material3.CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            }
                        } else {
                            val accentColor = remember(activeBox.colorHex) { parseColorSafe(activeBox.colorHex) }

                            LazyColumn(
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                // Banner de caja activa
                                item {
                                    Card(
                                        shape = RoundedCornerShape(20.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                val activeBoxIcon = remember(activeBox.iconName) {
                                                    IconMapper.getBoxIconOption(activeBox.iconName)
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .size(46.dp)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(accentColor.copy(alpha = 0.2f))
                                                        .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                                        .testTag("detail_box_icon_${activeBox.id}"),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = activeBoxIcon.vector,
                                                        contentDescription = activeBoxIcon.label,
                                                        tint = accentColor,
                                                        modifier = Modifier.size(24.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Text(
                                                            text = activeBox.name,
                                                            style = MaterialTheme.typography.titleMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f, fill = false)
                                                        )
                                                        if (activeBox.isFragile) {
                                                            FragileBoxBadge(
                                                                modifier = Modifier.testTag("fragile_badge_${activeBox.id}")
                                                            )
                                                        }
                                                    }
                                                    if (!activeBox.description.isNullOrBlank()) {
                                                        Text(
                                                            text = activeBox.description,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }

                                                IconButton(onClick = { viewModel.openEditBoxDialog(activeBox) }) {
                                                    Icon(
                                                        imageVector = Icons.Default.Edit,
                                                        contentDescription = "Editar detalles",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(10.dp))

                                            // Quick Action Bar
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Button(
                                                    onClick = { viewModel.openMoveBoxDialog(activeBox) },
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                                        contentColor = MaterialTheme.colorScheme.primary
                                                    ),
                                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(40.dp)
                                                ) {
                                                    Icon(Icons.AutoMirrored.Filled.DriveFileMove, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("Mover de Zona", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                                }

                                                IconButton(
                                                    onClick = {
                                                        val shareIntent = Intent().apply {
                                                            action = Intent.ACTION_SEND
                                                            type = "text/plain"
                                                            putExtra(Intent.EXTRA_TEXT, "Caja: ${activeBox.name}\n${activeBox.description ?: ""}\nContenido: ${itemsInBox.size} objetos")
                                                        }
                                                        context.startActivity(Intent.createChooser(shareIntent, "Compartir caja"))
                                                    },
                                                    modifier = Modifier
                                                        .size(40.dp)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Share,
                                                        contentDescription = "Compartir",
                                                        tint = MaterialTheme.colorScheme.onSurface,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }

                                                Button(
                                                    onClick = { viewModel.openCreateItemDialog() },
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = MaterialTheme.colorScheme.primary,
                                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                                    ),
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier.height(40.dp)
                                                ) {
                                                    Icon(Icons.Default.AddBox, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("+ Objeto", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }

                                // Primary Tab Row (Todo / Subcajas / Objetos)
                                item {
                                    PrimaryTabRow(
                                        selectedTabIndex = selectedTab,
                                        containerColor = MaterialTheme.colorScheme.background,
                                        contentColor = MaterialTheme.colorScheme.primary
                                    ) {
                                        Tab(
                                            selected = selectedTab == 0,
                                            onClick = { selectedTab = 0 },
                                            text = { Text("Todo (${rootBoxesWithDetails.size + itemsInBox.size})", fontWeight = FontWeight.SemiBold) }
                                        )
                                        Tab(
                                            selected = selectedTab == 1,
                                            onClick = { selectedTab = 1 },
                                            text = { Text("Subcajas (${rootBoxesWithDetails.size})", fontWeight = FontWeight.SemiBold) }
                                        )
                                        Tab(
                                            selected = selectedTab == 2,
                                            onClick = { selectedTab = 2 },
                                            text = { Text("Objetos (${itemsInBox.size})", fontWeight = FontWeight.SemiBold) }
                                        )
                                    }
                                }

                                if (rootBoxesWithDetails.isNotEmpty() || itemsInBox.isNotEmpty()) {
                                    item {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Ordenar contenido",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            InventorySortDropdownMenu(
                                                currentSort = sortOption,
                                                onSelectSort = { viewModel.setSortOption(it) }
                                            )
                                        }
                                    }
                                }

                                val showBoxes = selectedTab == 0 || selectedTab == 1
                                val showItems = selectedTab == 0 || selectedTab == 2

                                // Subcajas respetando displayFormat y gridColumns
                                if (showBoxes && rootBoxesWithDetails.isNotEmpty()) {
                                    item {
                                        Text(
                                            text = "Subcajas (${rootBoxesWithDetails.size})",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                    }

                                    boxesFormatItems(
                                        boxes = rootBoxesWithDetails,
                                        displayFormat = activeDisplayFormat,
                                        gridColumns = gridColumns,
                                        loanedCountsByBox = loanedCountsByBox,
                                        showZoneInCards = false,
                                        groupingMode = groupingMode,
                                        keyPrefix = "subbox_${activeBox.id}",
                                        zoneEntities = zoneEntityMap,
                                        onBoxClick = { viewModel.openBox(it) },
                                        onMoveBox = { viewModel.openMoveBoxDialog(it) },
                                        onEditBox = { viewModel.openEditBoxDialog(it) },
                                        onDeleteBox = { viewModel.requestDeleteBox(it) }
                                    )
                                }

                                // Objetos contenidos en esta caja (lista en LISTA_DENSA, rejilla con gridColumns en DOSSIER/CUADRICULA)
                                if (showItems && itemsInBox.isNotEmpty()) {
                                    item {
                                        Text(
                                            text = "Objetos en esta caja (${itemsInBox.size})",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                    }

                                    if (activeDisplayFormat == BoxDisplayFormat.LISTA_DENSA) {
                                        items(itemsInBox, key = { it.id }) { item ->
                                            val category = categories.find { it.id == item.categoryId }
                                            ItemCard(
                                                item = item,
                                                category = category,
                                                onQuantityChange = { delta -> viewModel.adjustItemQuantity(item, delta) },
                                                onMove = { viewModel.openMoveItemDialog(item) },
                                                onEdit = { viewModel.openEditItemDialog(item) },
                                                onDelete = { viewModel.requestDeleteItem(item) },
                                                onLoan = { viewModel.openLoanDialog(item) },
                                                onReturnLoan = { viewModel.returnItem(item) },
                                                onClick = { selectedItemForDetail = item }
                                            )
                                        }
                                    } else {
                                        val safeCols = if (gridColumns == 3) 3 else 2
                                        val chunkedItems = itemsInBox.chunked(safeCols)
                                        items(
                                            count = chunkedItems.size,
                                            key = { idx -> "items_row_${chunkedItems[idx].joinToString("_") { it.id }}" }
                                        ) { rowIdx ->
                                            val rowItems = chunkedItems[rowIdx]
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(if (safeCols == 3) 8.dp else 10.dp)
                                            ) {
                                                rowItems.forEach { item ->
                                                    val category = categories.find { it.id == item.categoryId }
                                                    Box(modifier = Modifier.weight(1f)) {
                                                        ItemGridCard(
                                                            item = item,
                                                            category = category,
                                                            onQuantityChange = { delta -> viewModel.adjustItemQuantity(item, delta) },
                                                            onMove = { viewModel.openMoveItemDialog(item) },
                                                            onEdit = { viewModel.openEditItemDialog(item) },
                                                            onDelete = { viewModel.requestDeleteItem(item) },
                                                            onLoan = { viewModel.openLoanDialog(item) },
                                                            onReturnLoan = { viewModel.returnItem(item) },
                                                            onClick = { selectedItemForDetail = item }
                                                        )
                                                    }
                                                }
                                                repeat(safeCols - rowItems.size) {
                                                    Spacer(modifier = Modifier.weight(1f))
                                                }
                                            }
                                        }
                                    }
                                }

                                if (rootBoxesWithDetails.isEmpty() && itemsInBox.isEmpty()) {
                                    item {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(32.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Icon(
                                                    imageVector = Icons.Default.Inventory2,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(48.dp)
                                                )
                                                Spacer(modifier = Modifier.height(10.dp))
                                                Text(
                                                    text = "Esta caja está vacía",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onBackground
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = "Añade objetos o subcajas usando el botón «+».",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                        androidx.compose.animation.AnimatedVisibility(
                            visible = isViewPopoverOpen && !isSearchAndFilterOpen,
                            enter = fadeIn(tween(150)),
                            exit = fadeOut(tween(150)),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.58f))
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = { isViewPopoverOpen = false }
                                    )
                                    .testTag("view_popover_scrim")
                            )
                        }

                        androidx.compose.animation.AnimatedVisibility(
                            visible = isSearchAndFilterOpen,
                            enter = fadeIn(
                                animationSpec = tween(
                                    durationMillis = SearchMotion.ENTER_DURATION_MS,
                                    easing = SearchMotion.EmphasizedEnterEasing
                                )
                            ),
                            exit = fadeOut(
                                animationSpec = tween(
                                    durationMillis = SearchMotion.EXIT_DURATION_MS,
                                    easing = SearchMotion.EmphasizedExitEasing
                                )
                            ),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            SearchScreen(
                                showHeader = false,
                                isSearchOpen = isSearchAndFilterOpen,
                                searchQuery = searchQuery,
                                onQueryChange = { viewModel.setSearchQuery(it) },
                                isAdvancedFiltersExpanded = isAdvancedFiltersExpanded,
                                onToggleAdvancedFilters = { viewModel.toggleAdvancedFilters() },
                                recentSearches = recentSearches,
                                onRecordSearchQuery = { viewModel.recordSearchQuery(it) },
                                onDeleteRecentSearch = { viewModel.deleteRecentSearch(it) },
                                onClearSearchHistory = { viewModel.clearSearchHistory() },
                                selectedZone = searchFilterZone,
                                onZoneChange = { viewModel.setSearchFilterZone(it) },
                                selectedCategories = searchFilterCategories,
                                onToggleCategory = { viewModel.toggleSearchFilterCategory(it) },
                                selectedTags = searchFilterTags,
                                onToggleTag = { viewModel.toggleSearchFilterTag(it) },
                                selectedStatus = searchFilterStatus,
                                onStatusChange = { viewModel.setSearchFilterStatus(it) },
                                selectedSort = searchSortOption,
                                onSortChange = { viewModel.setSearchSortOption(it) },
                                onClearFilters = { viewModel.clearSearchFilters() },
                                allBoxes = allBoxes,
                                allZones = allZones,
                                zoneEntities = allZoneEntities,
                                categories = categories,
                                boxItemPhotos = boxItemPhotos,
                                itemsInInventory = allInventoryItems,
                                onBoxClick = { boxId ->
                                    viewModel.closeSearchOverlay()
                                    viewModel.openBox(boxId)
                                },
                                onItemClick = { item ->
                                    selectedItemForDetail = item
                                },
                                onNewBoxWithFilters = { zone ->
                                    viewModel.openCreateBoxDialog(initialZone = zone)
                                },
                                onCloseSearch = {
                                    viewModel.closeSearchOverlay()
                                },
                                onMoveBox = { box -> viewModel.openMoveBoxDialog(box) },
                                onEditBox = { box -> viewModel.openEditBoxDialog(box) },
                                onDeleteBox = { box -> viewModel.requestDeleteBox(BoxWithCounts(box, 0, 0)) },
                                onManageCategories = { viewModel.openCategoryManagement() },
                                onManageTags = { viewModel.openTagManagement() }
                            )
                        }
                    }
                }
            }
        }

            AnimatedVisibility(
                visible = rootAddMenuExpanded &&
                    currentBottomTab == AppBottomTab.CAJAS &&
                    !isSearchAndFilterOpen &&
                    currentBoxId == null &&
                    !isFiltering &&
                    groupingMode != BoxGroupingMode.OBJETOS,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(140))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.45f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { rootAddMenuExpanded = false }
                        )
                        .testTag("root_add_menu_scrim")
                )
            }
        }
    }

    // Modal 2: Ficha Detallada de Objeto (Stitch AI Modal)
    selectedItemForDetail?.let { selectedItem ->
        val liveItem = allInventoryItems.find { it.id == selectedItem.id } ?: selectedItem
        val cat = categories.find { it.id == liveItem.categoryId }
        val locationPath = liveItem.boxId?.let { bId ->
            boxPaths[bId] ?: allBoxes.find { it.id == bId }?.name ?: currentBox?.name ?: "Caja"
        } ?: run {
            val z = liveItem.zone?.takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
            if (z != null) "$z · Sin caja" else "Sin caja"
        }
        ObjectDetailSheet(
            item = liveItem,
            category = cat,
            boxLocationPath = locationPath,
            onQuantityChange = { delta -> viewModel.adjustItemQuantity(liveItem, delta) },
            onMove = { viewModel.openMoveItemDialog(liveItem) },
            onEdit = { viewModel.openEditItemDialog(liveItem) },
            onDelete = { viewModel.requestDeleteItem(liveItem) },
            onLoan = { viewModel.openLoanDialog(liveItem) },
            onReturnLoan = { viewModel.returnItem(liveItem) },
            onDismiss = { selectedItemForDetail = null }
        )
    }

    // Diálogos y Modales CRUD
    if (isBoxDialogOpen) {
        EditBoxDialog(
            boxToEdit = boxToEdit,
            currentParentBox = currentBox,
            existingZones = allZones,
            existingZoneEntities = allZoneEntities,
            initialZone = prefilledZone ?: createBoxInitialZone,
            onSave = { name, desc, color, photo, zone, iconName, isFragile ->
                viewModel.saveBox(name, desc, color, photo, zone, iconName, isFragile)
                createBoxInitialZone = null
            },
            onDismiss = {
                createBoxInitialZone = null
                viewModel.dismissBoxDialog()
            }
        )
    }

    if (isItemDialogOpen) {
        EditItemDialog(
            itemToEdit = itemToEdit,
            currentBox = currentBox,
            allBoxes = allBoxes,
            categories = categories,
            allZones = allZoneEntities,
            initialZone = prefilledItemZone ?: activeZoneFilter,
            initialBoxId = prefilledItemBoxId,
            boxItemCounts = boxItemCounts,
            onQuickCreateZone = { zName, iconKey, colorHex, onCreated ->
                viewModel.quickCreateZoneFromModal(
                    name = zName,
                    iconKey = iconKey,
                    colorHex = colorHex
                ) { res ->
                    res.onSuccess(onCreated)
                }
            },
            onManageCategories = { viewModel.openCategoryManagement() },
            suggestedTags = suggestedTags,
            onManageTags = { viewModel.openTagManagement() },
            lastTagMutation = lastTagMutation,
            onSave = { name, desc, qty, catId, tags, photo, targetBoxId, targetZone ->
                viewModel.saveItem(name, desc, qty, catId, tags, photo, targetBoxId, targetZone)
            },
            onDismiss = { viewModel.dismissItemDialog() }
        )
    }

    boxToMove?.let { box ->
        val liveBoxToMove = allBoxes.find { it.id == box.id } ?: box
        MoveBoxDialog(
            boxToMove = liveBoxToMove,
            allBoxes = allBoxes,
            validator = { bId, targetParentId -> viewModel.canMoveBoxTo(bId, targetParentId) },
            onConfirm = { targetParentId -> viewModel.executeMoveBox(liveBoxToMove.id, targetParentId) },
            onDismiss = { viewModel.dismissMoveBoxDialog() }
        )
    }

    itemToMove?.let { item ->
        MoveItemDialog(
            itemToMove = item,
            allBoxes = allBoxes,
            allZones = allZoneEntities,
            onConfirm = { targetBoxId, targetZone -> viewModel.executeMoveItem(item.id, targetBoxId, targetZone) },
            onDismiss = { viewModel.dismissMoveItemDialog() }
        )
    }

    itemToLoan?.let { item ->
        LoanDialog(
            item = item,
            onConfirm = { to, notes -> viewModel.confirmLoan(item, to, notes) },
            onDismiss = { viewModel.dismissLoanDialog() }
        )
    }

    if (isLoansSheetOpen) {
        LoansSheet(
            loanedItems = loanedItems,
            totalInventoryItemsCount = totalItemsCount,
            onReturnItem = { item -> viewModel.returnItem(item) },
            onItemClick = { item -> selectedItemForDetail = item },
            onDismiss = { viewModel.dismissLoansSheet() }
        )
    }

    if (isStatsDialogOpen) {
        StatsDashboardDialog(
            totalBoxes = totalBoxesCount,
            totalItems = totalItemsCount,
            totalUnits = totalItemUnitsCount ?: 0,
            totalLoaned = totalLoanedCount,
            categoryStats = categoryStats,
            onDismiss = { viewModel.dismissStatsDialog() }
        )
    }

    if (isBackupDialogOpen) {
        BackupDialog(
            progressState = backupProgressState,
            initialTab = backupDialogInitialTab,
            onExportJsonToFile = { uri -> viewModel.exportJsonToUri(uri, context) },
            onExportCsvToFile = { uri -> viewModel.exportCsvToUri(uri, context) },
            onImportJsonFromFile = { uri -> viewModel.importJsonFromUri(uri, context) },
            onResetProgress = { viewModel.resetBackupProgress() },
            onDismiss = { viewModel.dismissBackupDialog() }
        )
    }

    deleteTarget?.let { target ->
        DeleteConfirmDialog(
            target = target,
            allBoxes = allBoxes,
            allZones = allZoneEntities,
            onConfirm = { viewModel.confirmDelete() },
            onResolveBoxDeletion = { action -> viewModel.resolveBoxDeletion(action) },
            onDismiss = { viewModel.dismissDeleteDialog() }
        )
    }

    if (isCategoryManagementOpen) {
        CategoryManagementBottomSheet(
            categories = categories,
            itemsInInventory = allInventoryItems,
            onCreateCategory = { name, colorHex, iconName -> viewModel.createCategory(name, colorHex, iconName) },
            onUpdateCategory = { id, name, colorHex, iconName -> viewModel.updateCategory(id, name, colorHex, iconName) },
            onDeleteCategory = { categoryId -> viewModel.deleteCategory(categoryId) },
            onDismiss = { viewModel.closeCategoryManagement() }
        )
    }

    if (isTagManagementOpen) {
        TagManagementBottomSheet(
            tagStats = allTagStats,
            onRenameTag = { oldTag, newTag -> viewModel.renameTagGlobally(oldTag, newTag) },
            onDeleteTag = { tagName -> viewModel.deleteTagGlobally(tagName) },
            onDismiss = { viewModel.closeTagManagement() }
        )
    }

    zoneToEditInMain?.let { editZone ->
        val boxesInZoneCount = allBoxes.count { it.zone.equals(editZone.name, ignoreCase = true) }
        ZoneEditorSheet(
            zoneToEdit = editZone,
            existingZones = allZoneEntities,
            boxesCountInZone = boxesInZoneCount,
            onSave = { name, description, iconKey, colorHex ->
                if (zoneToEditIsNewFallback) {
                    viewModel.createZone(name, description, iconKey, colorHex)
                } else {
                    viewModel.updateZone(editZone.name, name, description, iconKey, colorHex)
                }
                zoneToEditInMain = null
                zoneToEditIsNewFallback = false
            },
            onDismiss = {
                zoneToEditInMain = null
                zoneToEditIsNewFallback = false
            }
        )
    }

    zoneToDeleteFromMain?.let { targetZoneName ->
        val boxesCountInZone = allBoxes.count { it.zone.equals(targetZoneName, ignoreCase = true) }
        val looseItemsCountInZone = allInventoryItems.count {
            it.boxId == null && it.zone.equals(targetZoneName, ignoreCase = true)
        }
        val otherZones = allZoneEntities.filter { !it.name.equals(targetZoneName, ignoreCase = true) }
        DeleteZoneConfirmDialog(
            zoneName = targetZoneName,
            boxesCount = boxesCountInZone,
            looseItemsCount = looseItemsCountInZone,
            otherZones = otherZones,
            onConfirmDelete = { reassignToZone ->
                viewModel.deleteZone(targetZoneName, reassignToZone = reassignToZone)
                zoneToDeleteFromMain = null
            },
            onDismiss = {
                zoneToDeleteFromMain = null
            }
        )
    }
}

@Composable
private fun InventorySortDropdownMenu(
    currentSort: InventorySortOption,
    onSelectSort: (InventorySortOption) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Surface(
            shape = RoundedCornerShape(9999.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(9999.dp))
                .clickable { expanded = true }
                .testTag("sort_dropdown_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.SwapVert,
                    contentDescription = "Ordenar por",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = currentSort.label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(
                    imageVector = Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            InventorySortOption.entries.forEach { option ->
                val isSelected = option == currentSort
                val optionIcon = when (option) {
                    InventorySortOption.CREATED_DATE -> Icons.Default.CalendarToday
                    InventorySortOption.NAME_ASC -> Icons.Default.SortByAlpha
                    InventorySortOption.MOST_RECENT -> Icons.Default.Schedule
                }
                DropdownMenuItem(
                    text = {
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = optionIcon,
                            contentDescription = null,
                            tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Seleccionado",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    },
                    onClick = {
                        expanded = false
                        onSelectSort(option)
                    },
                    modifier = Modifier.testTag("sort_option_${option.name}")
                )
            }
        }
    }
}

/**
 * Encabezado de grupo de zona en una sola línea limpia para la vista agrupada "Por Zonas":
 * icono relleno directo de 20.dp, título en negrita (16.sp), píldora de conteo, botón de
 * menú contextual de 3 puntos verticales a la izquierda y flecha acordeón a la derecha.
 */
@Composable
fun ZoneGroupHeader(
    zoneName: String,
    boxesCount: Int,
    zoneEntity: ZoneEntity?,
    zoneColor: Color,
    isCollapsed: Boolean,
    onToggleExpand: () -> Unit,
    modifier: Modifier = Modifier,
    looseItemsCount: Int = 0,
    onAddBoxHere: (() -> Unit)? = null,
    onEditZone: (() -> Unit)? = null,
    onReorderZones: (() -> Unit)? = null,
    onManageAllZones: (() -> Unit)? = null,
    onDeleteZone: (() -> Unit)? = null
) {
    val isUnassignedGroup = zoneName == "Cajas sin zona asignada" || zoneName == "Sin estancia asignada"
    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val iconTintColor = if (isUnassignedGroup) {
        MaterialTheme.colorScheme.onSurfaceVariant
    } else {
        zoneColor
    }

    val chevronRotation by animateFloatAsState(
        targetValue = if (isCollapsed) 0f else 90f,
        label = "zone_chevron_rotation"
    )

    val hasOverflowMenu = !isUnassignedGroup && (
        onAddBoxHere != null ||
            onEditZone != null ||
            onReorderZones != null ||
            onManageAllZones != null ||
            onDeleteZone != null
        )
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(
                role = Role.Button,
                onClick = onToggleExpand
            )
            .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 2.dp)
            .testTag("zone_group_header_$zoneName"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = if (isUnassignedGroup) {
                    Icons.Default.Inventory2
                } else {
                    IconMapper.getZoneIcon(zoneEntity?.iconKey)
                },
                contentDescription = null,
                tint = iconTintColor,
                modifier = Modifier
                    .size(20.dp)
                    .testTag("zone_group_icon_$zoneName")
            )

            Text(
                text = zoneName,
                style = MaterialTheme.typography.titleMedium,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )

            Surface(
                shape = CircleShape,
                color = if (isDarkTheme) Color(0xFF1C1C1C) else MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(
                    1.dp,
                    if (isDarkTheme) Color(0xFF2A2A2A) else MaterialTheme.colorScheme.outlineVariant
                )
            ) {
                val countSummary = if (looseItemsCount > 0) {
                    "$boxesCount ${if (boxesCount == 1) "caja" else "cajas"} · $looseItemsCount sueltos"
                } else {
                    "$boxesCount ${if (boxesCount == 1) "caja" else "cajas"}"
                }
                Text(
                    text = countSummary,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (hasOverflowMenu) {
                Box {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable(
                                role = Role.Button,
                                onClickLabel = "Opciones de la zona $zoneName",
                                onClick = { menuExpanded = true }
                            )
                            .testTag("zone_menu_button_$zoneName"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Opciones de la zona $zoneName",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        if (onAddBoxHere != null) {
                            DropdownMenuItem(
                                text = { Text("Añadir caja aquí") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.AddBox,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onAddBoxHere()
                                },
                                modifier = Modifier.testTag("zone_menu_add_box_$zoneName")
                            )
                        }
                        if (onEditZone != null) {
                            DropdownMenuItem(
                                text = { Text("Editar zona") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onEditZone()
                                },
                                modifier = Modifier.testTag("zone_menu_edit_$zoneName")
                            )
                        }
                        if (onReorderZones != null) {
                            DropdownMenuItem(
                                text = { Text("Reordenar zonas") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.SwapVert,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onReorderZones()
                                },
                                modifier = Modifier.testTag("zone_menu_reorder_$zoneName")
                            )
                        }
                        if (onManageAllZones != null) {
                            DropdownMenuItem(
                                text = { Text("Administrar todas las zonas") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.GridView,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onManageAllZones()
                                },
                                modifier = Modifier.testTag("zone_menu_manage_all_$zoneName")
                            )
                        }
                        if (onDeleteZone != null) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Eliminar zona",
                                        color = MaterialTheme.colorScheme.error
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onDeleteZone()
                                },
                                modifier = Modifier.testTag("zone_menu_delete_$zoneName")
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clickable(
                        role = Role.Button,
                        onClickLabel = if (isCollapsed) "Expandir" else "Contraer",
                        onClick = onToggleExpand
                    )
                    .testTag("zone_toggle_button_$zoneName"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = if (isCollapsed) "Expandir" else "Contraer",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(20.dp)
                        .rotate(chevronRotation)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DeleteZoneConfirmDialog(
    zoneName: String,
    boxesCount: Int,
    looseItemsCount: Int,
    otherZones: List<ZoneEntity>,
    onConfirmDelete: (reassignToZone: String?) -> Unit,
    onDismiss: () -> Unit
) {
    val hasContent = boxesCount > 0 || looseItemsCount > 0
    var reassignBoxes by remember(zoneName) { mutableStateOf(false) }
    var selectedTargetZone by remember(zoneName, otherZones) {
        mutableStateOf(otherZones.firstOrNull()?.name)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "¿Eliminar zona «$zoneName»?",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!hasContent) {
                    Text(
                        text = "Esta zona está vacía y se quitará de la lista.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    val contentSummary = buildString {
                        if (boxesCount > 0) {
                            append("$boxesCount ${if (boxesCount == 1) "caja" else "cajas"}")
                        }
                        if (looseItemsCount > 0) {
                            if (boxesCount > 0) append(" y ")
                            append("$looseItemsCount ${if (looseItemsCount == 1) "objeto suelto" else "objetos sueltos"}")
                        }
                    }
                    Text(
                        text = "Esta zona todavía contiene $contentSummary. Elige qué hacer con su ubicación:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { reassignBoxes = false }
                            .padding(vertical = 4.dp)
                            .testTag("delete_zone_option_unassigned")
                    ) {
                        RadioButton(
                            selected = !reassignBoxes,
                            onClick = { reassignBoxes = false }
                        )
                        Text(
                            text = "Dejar sin zona asignada",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    if (otherZones.isNotEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { reassignBoxes = true }
                                .padding(vertical = 4.dp)
                                .testTag("delete_zone_option_reassign")
                        ) {
                            RadioButton(
                                selected = reassignBoxes,
                                onClick = { reassignBoxes = true }
                            )
                            Text(
                                text = "Reubicar a otra zona",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        if (reassignBoxes) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(start = 12.dp)
                            ) {
                                otherZones.forEach { candidate ->
                                    val isSelected = selectedTargetZone.equals(candidate.name, ignoreCase = true)
                                    val zColor = parseColorSafe(candidate.colorHex)
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isSelected) zColor.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isSelected) zColor else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { selectedTargetZone = candidate.name }
                                            .testTag("delete_zone_target_${candidate.name}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = IconMapper.getZoneIcon(candidate.iconKey),
                                                contentDescription = null,
                                                tint = zColor,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = candidate.name,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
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
                    val target = if (hasContent && reassignBoxes) selectedTargetZone else null
                    onConfirmDelete(target)
                },
                enabled = !hasContent || !reassignBoxes || selectedTargetZone != null,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("confirm_delete_zone_button")
            ) {
                Text(if (hasContent && reassignBoxes) "Reubicar y Eliminar" else "Eliminar Zona")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

internal fun buildZoneGroups(
    currentBoxId: String?,
    visibleRootBoxes: List<BoxWithDetails>,
    allZoneEntities: List<ZoneEntity>,
    activeZoneFilter: String?,
    looseItems: List<ItemEntity> = emptyList()
): List<Pair<String, List<BoxWithDetails>>> {
    if (currentBoxId != null) return emptyList()

    val groupedByLower = linkedMapOf<String, Pair<String, MutableList<BoxWithDetails>>>()
    val unassigned = mutableListOf<BoxWithDetails>()

    visibleRootBoxes.forEach { bwd ->
        val rawZone = bwd.box.zone?.trim()
        if (!rawZone.isNullOrBlank() && !rawZone.equals("null", ignoreCase = true)) {
            val key = rawZone.lowercase()
            val existing = groupedByLower[key]
            if (existing == null) {
                groupedByLower[key] = rawZone to mutableListOf(bwd)
            } else {
                existing.second.add(bwd)
            }
        } else {
            unassigned.add(bwd)
        }
    }

    var hasUnzonedLooseItems = false
    looseItems.forEach { item ->
        val rawZone = item.zone?.trim()
        if (!rawZone.isNullOrBlank() && !rawZone.equals("null", ignoreCase = true)) {
            val key = rawZone.lowercase()
            if (!groupedByLower.containsKey(key)) {
                groupedByLower[key] = rawZone to mutableListOf()
            }
        } else {
            hasUnzonedLooseItems = true
        }
    }

    val result = mutableListOf<Pair<String, List<BoxWithDetails>>>()
    val filterLower = activeZoneFilter?.trim()?.lowercase()

    allZoneEntities.forEach { entity ->
        val lowerKey = entity.name.trim().lowercase()
        if (filterLower == null || filterLower == lowerKey) {
            val matchedBoxes = groupedByLower.remove(lowerKey)?.second?.toList().orEmpty()
            result.add(entity.name to matchedBoxes)
        }
    }

    // Append any orphan zone names not present in zones table (alphabetical fallback)
    groupedByLower.values
        .sortedBy { it.first.lowercase() }
        .forEach { (displayName, boxesList) ->
            if (filterLower == null || filterLower == displayName.lowercase()) {
                result.add(displayName to boxesList.toList())
            }
        }

    if (filterLower == null && (unassigned.isNotEmpty() || hasUnzonedLooseItems)) {
        result.add("Cajas sin zona asignada" to unassigned)
    }
    return result.toList()
}



