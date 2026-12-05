package com.example.presentation

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PostAdd
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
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
import com.example.presentation.components.ItemGridCard
import com.example.presentation.components.LoanDialog
import com.example.presentation.components.LoansSheet
import com.example.presentation.components.MoveBoxDialog
import com.example.presentation.components.MoveItemDialog
import com.example.presentation.components.ObjectDetailSheet
import com.example.presentation.components.SearchScreen
import com.example.presentation.components.SettingsScreen
import com.example.presentation.components.StatsDashboardDialog
import com.example.presentation.components.TagManagementBottomSheet
import com.example.presentation.components.ViewSettingsPopover
import com.example.presentation.components.ZonesView
import com.example.presentation.components.boxesFormatItems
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
    val gridColumns by viewModel.gridColumns.collectAsState()
    val currentBoxId by viewModel.currentBoxId.collectAsState()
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

    // Map of collapsed state per zone name
    val collapsedZones = remember { mutableStateMapOf<String, Boolean>() }
    var allZonesCollapsed by remember { mutableStateOf(false) }
    var createBoxInitialZone by remember { mutableStateOf<String?>(null) }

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

    // Zone grouping computed in strict manual ZoneEntity.sortOrder (independent of InventorySortOption)
    val zoneGroups = remember(currentBoxId, visibleRootBoxes, allZoneEntities, activeZoneFilter) {
        if (currentBoxId != null) {
            emptyList()
        } else {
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

            if (filterLower == null && unassigned.isNotEmpty()) {
                result.add("Cajas sin zona asignada" to unassigned)
            }
            result.toList()
        }
    }
    val activeZonesCount = remember(zoneGroups) { zoneGroups.count { it.second.isNotEmpty() } }

    // Map to cache box paths for search results and item badges
    val boxPaths = remember { mutableStateMapOf<String, String>() }
    LaunchedEffect(searchResultsItems, itemsInBox) {
        val allVisibleItemBoxes = (searchResultsItems.map { it.boxId } + itemsInBox.map { it.boxId }).distinct()
        for (boxId in allVisibleItemBoxes) {
            if (!boxPaths.containsKey(boxId)) {
                boxPaths[boxId] = viewModel.getBoxBreadcrumbPath(boxId)
            }
        }
    }

    // Intercept back button for nested navigation, tabs, popover, search, zone filter, and detail modal
    BackHandler(enabled = isViewPopoverOpen || isTagManagementOpen || isCategoryManagementOpen || selectedItemForDetail != null || isSearchAndFilterOpen || isSearchActive || searchQuery.isNotBlank() || currentBottomTab != AppBottomTab.CAJAS || currentBoxId != null || activeZoneFilter != null) {
        when {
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

    // Tanto topBar como bottomBar y SearchScreen gestionan sus propios WindowInsets
    // (statusBarsPadding / navigationBarsPadding). Desactivamos los insets por defecto
    // del Scaffold para evitar doble relleno superior cuando topBar se oculta en búsqueda.
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            if (!isSearchAndFilterOpen) {
            // =====================================================================
            // STITCH AI EXACT HEADER (inventario_cuadr_cula_por_zonas_foto_portada_1)
            // =====================================================================
            Surface(
                color = MaterialTheme.colorScheme.background.copy(alpha = 0.95f),
                tonalElevation = 3.dp,
                shadowElevation = 4.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("header_container")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                ) {
                    // Header Bar (h-16 in prototype)
                    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left Identity / Navigation
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            if (currentBoxId != null || currentBottomTab != AppBottomTab.CAJAS) {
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
                                        .clickable(role = Role.Button) {
                                            if (currentBottomTab != AppBottomTab.CAJAS) {
                                                currentBottomTab = AppBottomTab.CAJAS
                                            } else {
                                                viewModel.navigateBack()
                                            }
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
                                        imageVector = Icons.Default.Inventory2,
                                        contentDescription = "Logo",
                                        tint = if (isDarkTheme) Color(0xFFFFB77C) else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = when (currentBottomTab) {
                                        AppBottomTab.ZONAS -> "Administrar Zonas"
                                        AppBottomTab.PRESTAMOS -> "Gestión de Préstamos"
                                        AppBottomTab.AJUSTES -> "Ajustes"
                                        AppBottomTab.CAJAS -> currentBox?.name ?: "Inventario de Cajas"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = when (currentBottomTab) {
                                        AppBottomTab.ZONAS -> "${allZoneEntities.size} zonas · $totalBoxesCount cajas"
                                        AppBottomTab.PRESTAMOS -> "$totalLoanedCount en préstamo"
                                        AppBottomTab.AJUSTES -> "Preferencias y respaldos"
                                        AppBottomTab.CAJAS -> if (currentBoxId == null) {
                                            "$totalBoxesCount cajas · $totalItemsCount objetos (${totalItemUnitsCount ?: 0} uds)"
                                        } else {
                                            "${rootBoxesWithDetails.size} subcajas · ${itemsInBox.size} objetos"
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Right Action Triad (36 + 6 + 36 + 6 + 36 = 120.dp): Dynamic View + Search + Tune
                        if (currentBottomTab == AppBottomTab.CAJAS) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box {
                                    HeaderCircularActionButton(
                                        icon = displayFormatIcon(displayFormat),
                                        contentDescription = "Configuración de vista (${displayFormat.title})",
                                        containerColor = if (isDarkTheme) Color(0xFF241B14)
                                        else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                        borderColor = if (isDarkTheme) Color(0xFFFFB77C).copy(alpha = 0.50f)
                                        else MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                                        iconTint = if (isDarkTheme) Color(0xFFFFB77C)
                                        else MaterialTheme.colorScheme.primary,
                                        onClick = { isViewPopoverOpen = !isViewPopoverOpen },
                                        modifier = Modifier.testTag("toggle_view_mode_button")
                                    )

                                    ViewSettingsPopover(
                                        expanded = isViewPopoverOpen,
                                        groupingMode = groupingMode,
                                        displayFormat = displayFormat,
                                        gridColumns = gridColumns,
                                        activeZonesCount = activeZonesCount,
                                        totalBoxesCount = visibleRootBoxes.size,
                                        showGroupingSection = currentBoxId == null,
                                        onSelectGrouping = { viewModel.setGroupingMode(it) },
                                        onSelectFormat = { viewModel.setDisplayFormat(it) },
                                        onDismiss = { isViewPopoverOpen = false }
                                    )
                                }

                                // Search Button -> opens quick/light SearchScreen (collapsed filters)
                                HeaderCircularActionButton(
                                    icon = Icons.Default.Search,
                                    contentDescription = "Buscar",
                                    containerColor = if (isDarkTheme) Color(0xFF181512)
                                    else MaterialTheme.colorScheme.surfaceVariant,
                                    borderColor = if (isDarkTheme) Color(0xFF60A5FA).copy(alpha = 0.40f)
                                    else Color(0xFF2563EB).copy(alpha = 0.35f),
                                    iconTint = if (isDarkTheme) Color(0xFF60A5FA) else Color(0xFF2563EB),
                                    onClick = {
                                        isViewPopoverOpen = false
                                        viewModel.openQuickSearch()
                                    },
                                    modifier = Modifier.testTag("btn_open_search")
                                )

                                // Filter Button (Tune) -> opens SearchScreen with Advanced Filters expanded
                                HeaderCircularActionButton(
                                    icon = Icons.Default.Tune,
                                    contentDescription = "Búsqueda avanzada",
                                    containerColor = if (isDarkTheme) Color(0xFF181512)
                                    else MaterialTheme.colorScheme.surfaceVariant,
                                    borderColor = if (isDarkTheme) Color(0xFF34D399).copy(alpha = 0.40f)
                                    else Color(0xFF059669).copy(alpha = 0.35f),
                                    iconTint = if (isDarkTheme) Color(0xFF34D399) else Color(0xFF059669),
                                    onClick = {
                                        isViewPopoverOpen = false
                                        viewModel.openAdvancedSearch()
                                    },
                                    modifier = Modifier.testTag("btn_open_tune")
                                )
                            }
                        }
                    }

                    // Breadcrumb Bar if inside a subbox
                    if (currentBoxId != null || breadcrumbs.isNotEmpty()) {
                        BreadcrumbBar(
                            breadcrumbs = breadcrumbs,
                            onRootClick = { viewModel.navigateToRoot() },
                            onCrumbClick = { box -> viewModel.openBox(box.id) }
                        )
                    }
                }
            }
            }
        },
        bottomBar = {
            // =====================================================================
            // BOTTOM DOCK (Matching line 370 of inventario_cuadr_cula_por_zonas)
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
                    ) {
                        Icon(
                            imageVector = Icons.Default.Inventory2,
                            contentDescription = "Cajas",
                            tint = if (isCajasActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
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
                    ) {
                        Icon(
                            imageVector = Icons.Default.GridView,
                            contentDescription = "Zonas",
                            tint = if (isZonasActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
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
                    ) {
                        Box {
                            Icon(
                                imageVector = Icons.Default.SwapHoriz,
                                contentDescription = "Préstamos",
                                tint = if (isPrestamosActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                            if (totalLoanedCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFF59E0B))
                                        .align(Alignment.TopEnd)
                                )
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
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Ajustes",
                            tint = if (isAjustesActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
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
                        Button(
                            onClick = { viewModel.openCreateBoxDialog(initialZone = activeZoneFilter) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color(0xFF2F1500)
                            ),
                            shape = RoundedCornerShape(18.dp),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp),
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("add_root_box_fab")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Nueva Caja", fontWeight = FontWeight.Bold, fontSize = 15.sp)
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
                        }
                    )
                }

                // =============================================================
                // TAB 2: PRÉSTAMOS
                // =============================================================
                AppBottomTab.PRESTAMOS -> {
                    LoansSheet(
                        loanedItems = loanedItems,
                        onReturnItem = { item -> viewModel.returnItem(item) },
                        onDismiss = { currentBottomTab = AppBottomTab.CAJAS }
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
                        displayFormat = displayFormat,
                        gridColumns = gridColumns,
                        onViewModeChange = { viewModel.setBoxViewMode(it) },
                        onDisplayFormatChange = { viewModel.setDisplayFormat(it) },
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
                    if (isSearchAndFilterOpen) {
                        SearchScreen(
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
                    } else if (currentBoxId == null) {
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
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            // Sub-barra compacta: Agrupación activa + colapsar zonas + Ordenar (desacoplada)
                            item(key = "inventory_sub_bar") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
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
                                                if (groupingMode == BoxGroupingMode.POR_ZONAS) {
                                                    append("Por Zonas ($activeZonesCount)")
                                                } else {
                                                    append("Todas las Cajas (${visibleRootBoxes.size})")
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

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (groupingMode == BoxGroupingMode.POR_ZONAS && zoneGroups.isNotEmpty()) {
                                            IconButton(
                                                onClick = {
                                                    allZonesCollapsed = !allZonesCollapsed
                                                    zoneGroups.forEach { (zoneName, _) ->
                                                        collapsedZones[zoneName] = allZonesCollapsed
                                                    }
                                                },
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.surface)
                                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                                    .testTag("collapse_all_zones_button")
                                            ) {
                                                Icon(
                                                    imageVector = if (allZonesCollapsed) Icons.Default.ExpandMore else Icons.Default.ExpandLess,
                                                    contentDescription = "Expandir o contraer todas las zonas",
                                                    tint = if (allZonesCollapsed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }

                                        InventorySortDropdownMenu(
                                            currentSort = sortOption,
                                            onSelectSort = { viewModel.setSortOption(it) }
                                        )
                                    }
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
                                                    .size(32.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(zoneColor.copy(alpha = 0.2f)),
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

                            // Estado vacío si no hay cajas
                            if (visibleRootBoxes.isEmpty() && (activeZoneFilter == null || zoneGroups.isEmpty())) {
                                item(key = "empty_boxes_state") {
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.fillMaxWidth()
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
                                    displayFormat = displayFormat,
                                    gridColumns = gridColumns,
                                    loanedCountsByBox = loanedCountsByBox,
                                    showZoneInCards = true,
                                    groupingMode = BoxGroupingMode.TODAS_LAS_CAJAS,
                                    keyPrefix = "all_boxes",
                                    zoneEntities = zoneEntityMap,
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

                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = Color.Transparent,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .clickable {
                                                        collapsedZones[zoneName] = !isCollapsed
                                                    }
                                                    .padding(horizontal = 4.dp, vertical = 4.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        val isUnassignedGroup = zoneName == "Cajas sin zona asignada"
                                                        Box(
                                                            modifier = Modifier
                                                                .size(36.dp)
                                                                .clip(RoundedCornerShape(11.dp))
                                                                .background(
                                                                    if (isUnassignedGroup) {
                                                                        MaterialTheme.colorScheme.surface
                                                                    } else {
                                                                        zoneTagColor.copy(alpha = 0.14f)
                                                                    }
                                                                )
                                                                .border(
                                                                    1.dp,
                                                                    if (isUnassignedGroup) {
                                                                        MaterialTheme.colorScheme.outlineVariant
                                                                    } else {
                                                                        zoneTagColor.copy(alpha = 0.45f)
                                                                    },
                                                                    RoundedCornerShape(11.dp)
                                                                ),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Icon(
                                                                imageVector = if (isUnassignedGroup) {
                                                                    Icons.Default.Inventory2
                                                                } else {
                                                                    IconMapper.getZoneIcon(zoneEntity?.iconKey)
                                                                },
                                                                contentDescription = null,
                                                                tint = if (isUnassignedGroup) {
                                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                                } else {
                                                                    zoneTagColor
                                                                },
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                        }
                                                        Spacer(modifier = Modifier.width(10.dp))

                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                            ) {
                                                                Text(
                                                                    text = zoneName,
                                                                    style = MaterialTheme.typography.titleMedium,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = MaterialTheme.colorScheme.onBackground,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                                Surface(
                                                                    shape = RoundedCornerShape(9999.dp),
                                                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                                                ) {
                                                                    Text(
                                                                        text = "${displayBoxes.size} ${if (displayBoxes.size == 1) "caja" else "cajas"}",
                                                                        style = MaterialTheme.typography.labelSmall,
                                                                        color = MaterialTheme.colorScheme.onSurface,
                                                                        fontSize = 10.sp,
                                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                                    )
                                                                }
                                                            }
                                                            val zoneSubtitle = when {
                                                                isUnassignedGroup -> "Cajas sin ubicación específica"
                                                                !zoneEntity?.description.isNullOrBlank() -> zoneEntity!!.description
                                                                displayBoxes.isEmpty() -> "Sin cajas asignadas todavía"
                                                                else -> "${displayBoxes.size} ${if (displayBoxes.size == 1) "caja en esta zona" else "cajas en esta zona"}"
                                                            }
                                                            Text(
                                                                text = zoneSubtitle,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                    }

                                                    val rotation by animateFloatAsState(
                                                        targetValue = if (isCollapsed) -90f else 0f,
                                                        label = "zone_chevron_rotation"
                                                    )
                                                    Icon(
                                                        imageVector = Icons.Default.ExpandMore,
                                                        contentDescription = if (isCollapsed) "Expandir" else "Contraer",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier
                                                            .size(20.dp)
                                                            .rotate(rotation)
                                                    )
                                                }
                                            }

                                            AnimatedVisibility(
                                                visible = !isCollapsed,
                                                enter = fadeIn(),
                                                exit = fadeOut()
                                            ) {
                                                val targetZone = if (zoneName == "Cajas sin zona asignada" || zoneName == "Sin estancia asignada") null else zoneName
                                                BoxesFormatSection(
                                                    boxes = displayBoxes,
                                                    displayFormat = displayFormat,
                                                    gridColumns = gridColumns,
                                                    loanedCountsByBox = loanedCountsByBox,
                                                    showZoneInCards = false,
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
                                                    zoneEntities = zoneEntityMap
                                                )
                                            }
                                        }
                                    }
                                }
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
                                        displayFormat = displayFormat,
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

                                    if (displayFormat == BoxDisplayFormat.LISTA_DENSA) {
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
                }
            }
        }
    }

    // Modal 2: Ficha Detallada de Objeto (Stitch AI Modal)
    selectedItemForDetail?.let { selectedItem ->
        val liveItem = allInventoryItems.find { it.id == selectedItem.id } ?: selectedItem
        val cat = categories.find { it.id == liveItem.categoryId }
        val locationPath = boxPaths[liveItem.boxId] ?: currentBox?.name ?: "Inventario"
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
            onManageCategories = { viewModel.openCategoryManagement() },
            suggestedTags = suggestedTags,
            onManageTags = { viewModel.openTagManagement() },
            lastTagMutation = lastTagMutation,
            onSave = { name, desc, qty, catId, tags, photo, targetBoxId ->
                viewModel.saveItem(name, desc, qty, catId, tags, photo, targetBoxId)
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
            onConfirm = { targetBoxId -> viewModel.executeMoveItem(item.id, targetBoxId) },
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
            onReturnItem = { item -> viewModel.returnItem(item) },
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
            onConfirm = { viewModel.confirmDelete() },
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

@Composable
private fun HeaderCircularActionButton(
    icon: ImageVector,
    contentDescription: String,
    containerColor: Color,
    borderColor: Color,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(containerColor)
            .border(1.dp, borderColor, CircleShape)
            .clickable(
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(20.dp)
        )
    }
}
