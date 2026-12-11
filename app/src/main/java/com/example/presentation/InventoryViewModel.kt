package com.example.presentation

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.dao.BoxWithCounts
import com.example.data.local.dao.BoxWithDetails
import com.example.data.local.entity.BoxEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.ItemEntity
import com.example.data.local.entity.SearchHistoryEntity
import com.example.data.local.entity.ZoneEntity
import com.example.data.repository.CategoryStat
import com.example.data.repository.InventoryRepository
import com.example.domain.model.BoxDisplayFormat
import com.example.domain.model.BoxGroupingMode
import com.example.domain.model.InventorySortOption
import com.example.domain.usecase.MoveBoxResult
import com.example.domain.util.TagStat
import com.example.domain.util.TagUtils
import com.example.presentation.components.BoxSortOption
import com.example.ui.theme.ThemeMode
import java.io.File
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed class BackupProgressState {
    object Idle : BackupProgressState()
    data class Loading(val message: String) : BackupProgressState()
    data class Success(val message: String) : BackupProgressState()
    data class Error(val message: String) : BackupProgressState()
}

sealed class BoxDeletionAction {
    data object DeleteWithContents : BoxDeletionAction()
    data class MoveItemsToBox(val targetBoxId: String) : BoxDeletionAction()
    data object LeaveItemsLooseInCurrentZone : BoxDeletionAction()
    data class MoveItemsToZoneLoose(val targetZoneName: String) : BoxDeletionAction()
}

sealed class DeleteTarget {
    data class Box(
        val box: BoxEntity,
        val subBoxesCount: Int,
        val itemsCount: Int,
        val descendantBoxIds: Set<String> = emptySet(),
        val totalAffectedItemsCount: Int = itemsCount
    ) : DeleteTarget()
    data class Item(val item: ItemEntity) : DeleteTarget()
}

sealed class TagMutationEvent {
    data class Renamed(val oldTag: String, val newTag: String) : TagMutationEvent()
    data class Deleted(val tag: String) : TagMutationEvent()
}

class InventoryViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = InventoryRepository(AppDatabase.getDatabase(application))

    // Preferences: Unified view, grouping, grid density & theme
    private val prefs = application.getSharedPreferences("inventory_user_prefs", Context.MODE_PRIVATE)

    private val _themeMode = MutableStateFlow(
        when (prefs.getString("theme_mode", "SYSTEM")) {
            "DARK" -> ThemeMode.DARK
            "LIGHT" -> ThemeMode.LIGHT
            else -> ThemeMode.SYSTEM
        }
    )
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {
        _themeMode.value = mode
        prefs.edit().putString("theme_mode", mode.name).apply()
    }

    private val _groupingMode = MutableStateFlow(
        BoxGroupingMode.fromStored(prefs.getString("box_grouping_mode", BoxGroupingMode.POR_ZONAS.name))
    )
    val groupingMode: StateFlow<BoxGroupingMode> = _groupingMode.asStateFlow()

    private val _boxDisplayFormat = MutableStateFlow(
        BoxDisplayFormat.fromStored(
            prefs.getString("box_display_format", prefs.getString("box_view_mode", BoxDisplayFormat.CUADRICULA.name))
        )
    )
    val boxDisplayFormat: StateFlow<BoxDisplayFormat> = _boxDisplayFormat.asStateFlow()

    private val _catalogDisplayFormat = MutableStateFlow(
        BoxDisplayFormat.fromStored(
            prefs.getString("catalog_display_format", BoxDisplayFormat.DOSSIER.name)
        )
    )
    val catalogDisplayFormat: StateFlow<BoxDisplayFormat> = _catalogDisplayFormat.asStateFlow()

    private fun resolveActiveDisplayFormat(
        grouping: BoxGroupingMode = _groupingMode.value,
        boxId: String? = _currentBoxId.value
    ): BoxDisplayFormat {
        return if (grouping == BoxGroupingMode.OBJETOS && boxId == null) {
            _catalogDisplayFormat.value
        } else {
            _boxDisplayFormat.value
        }
    }

    private val _displayFormat = MutableStateFlow(
        if (_groupingMode.value == BoxGroupingMode.OBJETOS) {
            _catalogDisplayFormat.value
        } else {
            _boxDisplayFormat.value
        }
    )
    val displayFormat: StateFlow<BoxDisplayFormat> = _displayFormat.asStateFlow()

    fun setGroupingMode(mode: BoxGroupingMode) {
        _groupingMode.value = mode
        _displayFormat.value = resolveActiveDisplayFormat(grouping = mode, boxId = _currentBoxId.value)
        prefs.edit().putString("box_grouping_mode", mode.name).apply()
    }

    fun setDisplayFormat(format: BoxDisplayFormat) {
        if (_groupingMode.value == BoxGroupingMode.OBJETOS && _currentBoxId.value == null) {
            setCatalogDisplayFormat(format)
        } else {
            setBoxDisplayFormat(format)
        }
    }

    fun setBoxDisplayFormat(format: BoxDisplayFormat) {
        _boxDisplayFormat.value = format
        if (_groupingMode.value != BoxGroupingMode.OBJETOS || _currentBoxId.value != null) {
            _displayFormat.value = format
        }
        prefs.edit()
            .putString("box_display_format", format.name)
            .putString("box_view_mode", format.legacySettingsKey)
            .apply()
    }

    fun setCatalogDisplayFormat(format: BoxDisplayFormat) {
        _catalogDisplayFormat.value = format
        if (_groupingMode.value == BoxGroupingMode.OBJETOS && _currentBoxId.value == null) {
            _displayFormat.value = format
        }
        prefs.edit()
            .putString("catalog_display_format", format.name)
            .apply()
    }

    private val _gridColumns = MutableStateFlow(
        prefs.getInt("grid_columns", 2).let { if (it == 3) 3 else 2 }
    )
    val gridColumns: StateFlow<Int> = _gridColumns.asStateFlow()

    fun setGridColumns(cols: Int) {
        val sanitized = if (cols == 3) 3 else 2
        _gridColumns.value = sanitized
        prefs.edit().putInt("grid_columns", sanitized).apply()
    }

    // Derived compatibility bridges for legacy callers/tests & Settings ("Vista predeterminada de cajas")
    val isGridView: StateFlow<Boolean> = _displayFormat
        .map { it != BoxDisplayFormat.LISTA_DENSA }
        .stateIn(viewModelScope, SharingStarted.Eagerly, _displayFormat.value != BoxDisplayFormat.LISTA_DENSA)

    val boxViewMode: StateFlow<String> = _boxDisplayFormat
        .map { it.legacySettingsKey }
        .stateIn(viewModelScope, SharingStarted.Eagerly, _boxDisplayFormat.value.legacySettingsKey)

    fun setBoxViewMode(mode: String) {
        setBoxDisplayFormat(BoxDisplayFormat.fromStored(mode))
    }

    // Inventory sort preference (Fecha de creación, Nombre A-Z, Más recientes)
    private val _sortOption = MutableStateFlow(
        when (prefs.getString("inventory_sort_option", InventorySortOption.NAME_ASC.name)) {
            InventorySortOption.CREATED_DATE.name -> InventorySortOption.CREATED_DATE
            InventorySortOption.MOST_RECENT.name -> InventorySortOption.MOST_RECENT
            else -> InventorySortOption.NAME_ASC
        }
    )
    val sortOption: StateFlow<InventorySortOption> = _sortOption.asStateFlow()

    fun setSortOption(option: InventorySortOption) {
        _sortOption.value = option
        prefs.edit().putString("inventory_sort_option", option.name).apply()
    }

    // Navigation state: null = Root ("Mis Cajas")
    private val _currentBoxId = MutableStateFlow<String?>(null)
    val currentBoxId: StateFlow<String?> = _currentBoxId.asStateFlow()

    // Dedicated zone filter for "Cajas" tab (navigated from ZonesView)
    private val _activeZoneFilter = MutableStateFlow<String?>(null)
    val activeZoneFilter: StateFlow<String?> = _activeZoneFilter.asStateFlow()

    // Search & Advanced Filter state
    private val _isSearchOverlayOpen = MutableStateFlow(false)
    val isSearchOverlayOpen: StateFlow<Boolean> = _isSearchOverlayOpen.asStateFlow()

    private val _isAdvancedFiltersExpanded = MutableStateFlow(false)
    val isAdvancedFiltersExpanded: StateFlow<Boolean> = _isAdvancedFiltersExpanded.asStateFlow()

    private val _isSearchActive = MutableStateFlow(false)
    val isSearchActive: StateFlow<Boolean> = _isSearchActive.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategoryFilter = MutableStateFlow<String?>(null)
    val selectedCategoryFilter: StateFlow<String?> = _selectedCategoryFilter.asStateFlow()

    private val _searchFilterZone = MutableStateFlow<String?>(null)
    val searchFilterZone: StateFlow<String?> = _searchFilterZone.asStateFlow()

    private val _searchFilterCategories = MutableStateFlow<Set<String>>(emptySet())
    val searchFilterCategories: StateFlow<Set<String>> = _searchFilterCategories.asStateFlow()

    private val _searchFilterTags = MutableStateFlow<Set<String>>(emptySet())
    val searchFilterTags: StateFlow<Set<String>> = _searchFilterTags.asStateFlow()

    private val _searchFilterStatus = MutableStateFlow<String?>(null)
    val searchFilterStatus: StateFlow<String?> = _searchFilterStatus.asStateFlow()

    private val _searchSortOption = MutableStateFlow(BoxSortOption.RELEVANCE)
    val searchSortOption: StateFlow<BoxSortOption> = _searchSortOption.asStateFlow()

    // Dialog & Feedback state
    private val _boxToEdit = MutableStateFlow<BoxEntity?>(null)
    val boxToEdit: StateFlow<BoxEntity?> = _boxToEdit.asStateFlow()
    private val _prefilledZone = MutableStateFlow<String?>(null)
    val prefilledZone: StateFlow<String?> = _prefilledZone.asStateFlow()
    val isBoxDialogOpen = MutableStateFlow(false)

    private val _itemToEdit = MutableStateFlow<ItemEntity?>(null)
    val itemToEdit: StateFlow<ItemEntity?> = _itemToEdit.asStateFlow()
    private val _prefilledItemZone = MutableStateFlow<String?>(null)
    val prefilledItemZone: StateFlow<String?> = _prefilledItemZone.asStateFlow()
    private val _prefilledItemBoxId = MutableStateFlow<String?>(null)
    val prefilledItemBoxId: StateFlow<String?> = _prefilledItemBoxId.asStateFlow()
    val isItemDialogOpen = MutableStateFlow(false)

    private val _boxToMove = MutableStateFlow<BoxEntity?>(null)
    val boxToMove: StateFlow<BoxEntity?> = _boxToMove.asStateFlow()

    private val _isMovingBox = MutableStateFlow(false)
    val isMovingBox: StateFlow<Boolean> = _isMovingBox.asStateFlow()

    private val _itemToMove = MutableStateFlow<ItemEntity?>(null)
    val itemToMove: StateFlow<ItemEntity?> = _itemToMove.asStateFlow()

    // Loans and Stats
    private val _itemToLoan = MutableStateFlow<ItemEntity?>(null)
    val itemToLoan: StateFlow<ItemEntity?> = _itemToLoan.asStateFlow()

    val isStatsDialogOpen = MutableStateFlow(false)
    val isLoansSheetOpen = MutableStateFlow(false)
    val isBackupDialogOpen = MutableStateFlow(false)
    val isCategoryManagementOpen = MutableStateFlow(false)
    val isTagManagementOpen = MutableStateFlow(false)
    private val _lastTagMutation = MutableStateFlow<Pair<Long, TagMutationEvent>?>(null)
    val lastTagMutation: StateFlow<Pair<Long, TagMutationEvent>?> = _lastTagMutation.asStateFlow()
    private val _backupDialogInitialTab = MutableStateFlow(0)
    val backupDialogInitialTab: StateFlow<Int> = _backupDialogInitialTab.asStateFlow()
    private val _backupProgressState = MutableStateFlow<BackupProgressState>(BackupProgressState.Idle)
    val backupProgressState: StateFlow<BackupProgressState> = _backupProgressState.asStateFlow()

    fun resetBackupProgress() {
        _backupProgressState.value = BackupProgressState.Idle
    }

    fun openCategoryManagement() {
        isCategoryManagementOpen.value = true
    }

    fun closeCategoryManagement() {
        isCategoryManagementOpen.value = false
    }

    fun openTagManagement() {
        isTagManagementOpen.value = true
    }

    fun closeTagManagement() {
        isTagManagementOpen.value = false
    }

    private val _categoryStats = MutableStateFlow<List<CategoryStat>>(emptyList())
    val categoryStats: StateFlow<List<CategoryStat>> = _categoryStats.asStateFlow()

    private val _deleteTarget = MutableStateFlow<DeleteTarget?>(null)
    val deleteTarget: StateFlow<DeleteTarget?> = _deleteTarget.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    // Dynamic queries based on currentBoxId and sortOption (enriched with real item photo URIs)
    @OptIn(ExperimentalCoroutinesApi::class)
    val currentBoxesWithDetails: StateFlow<List<BoxWithDetails>> = combine(_currentBoxId, _sortOption) { boxId, sort ->
        Pair(boxId, sort)
    }.flatMapLatest { (boxId, sort) ->
        if (boxId == null) {
            repository.getRootBoxesWithDetails(sort)
        } else {
            repository.getChildBoxesWithDetails(boxId, sort)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentBoxesWithCounts: StateFlow<List<BoxWithCounts>> = currentBoxesWithDetails
        .map { details -> details.map { it.toBoxWithCounts() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val currentItems: StateFlow<List<ItemEntity>> = combine(_currentBoxId, _sortOption) { boxId, sort ->
        Pair(boxId, sort)
    }.flatMapLatest { (boxId, sort) ->
        if (boxId == null) {
            repository.searchItems("", sortOption = sort)
        } else {
            repository.getItemsInBox(boxId, sort)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val allBoxes: StateFlow<List<BoxEntity>> = _sortOption
        .flatMapLatest { sort -> repository.getAllBoxes(sort) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // Reactive current box entity synced live with Room updates (iconName, colorHex, name, isFragile, zone)
    val currentBox: StateFlow<BoxEntity?> = combine(_currentBoxId, allBoxes) { boxId, boxes ->
        boxId?.let { id -> boxes.find { it.id == id } }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    // Reactive breadcrumbs path synced live with Room updates for all ancestor boxes
    val breadcrumbs: StateFlow<List<BoxEntity>> = combine(_currentBoxId, allBoxes) { boxId, boxes ->
        if (boxId == null) {
            emptyList()
        } else {
            val map = boxes.associateBy { it.id }
            val path = mutableListOf<BoxEntity>()
            var current = map[boxId]
            val visited = mutableSetOf<String>()
            while (current != null && visited.add(current.id)) {
                path.add(0, current)
                current = current.parentBoxId?.let { map[it] }
            }
            path
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val allInventoryItems: StateFlow<List<ItemEntity>> = _sortOption
        .flatMapLatest { sort -> repository.searchItems("", sortOption = sort) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allTagStats: StateFlow<List<TagStat>> = allInventoryItems
        .map { items -> TagUtils.computeTagStats(items) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val suggestedTags: StateFlow<List<String>> = allInventoryItems
        .map { items -> TagUtils.computeSuggestedTags(items) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TagUtils.DEFAULT_FALLBACK_TAGS)

    val allCategories: StateFlow<List<CategoryEntity>> = repository.getAllCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val loanedItems: StateFlow<List<ItemEntity>> = repository.getLoanedItems()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val loanedCountsByBox: StateFlow<Map<String, Int>> = loanedItems
        .map { items -> items.mapNotNull { it.boxId }.groupingBy { it }.eachCount() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val boxItemPhotos: StateFlow<Map<String, List<String>>> = repository.getAllValidItemPhotosByBox()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val totalBoxesCount: StateFlow<Int> = repository.getTotalBoxesCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val totalItemsCount: StateFlow<Int> = repository.getTotalItemsCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val totalItemUnitsCount: StateFlow<Int?> = repository.getTotalItemUnitsCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val totalLoanedCount: StateFlow<Int> = repository.getTotalLoanedCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _storageUsageMb = MutableStateFlow("1.4 MB")
    val storageUsageMb: StateFlow<String> = _storageUsageMb.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val searchResultsItems: StateFlow<List<ItemEntity>> = combine(_searchQuery, _selectedCategoryFilter, _sortOption) { q, cat, sort ->
        Triple(q, cat, sort)
    }.flatMapLatest { (q, cat, sort) ->
        repository.searchItems(q, cat, sort)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val searchResultsBoxes: StateFlow<List<BoxEntity>> = _searchQuery
        .flatMapLatest { q -> repository.searchBoxes(q) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentSearches: StateFlow<List<SearchHistoryEntity>> = repository.getRecentSearches()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allZoneEntities: StateFlow<List<ZoneEntity>> = repository.getAllZoneEntities()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val allZones: StateFlow<List<String>> = allZoneEntities
        .map { zones -> zones.map { it.name } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            repository.seedInitialDataIfNeeded()
            repository.ensureDefaultCategoryExists()
            refreshStats()
            refreshStorageStats()
        }
    }

    fun toggleViewMode() {
        val next = when (_displayFormat.value) {
            BoxDisplayFormat.DOSSIER -> BoxDisplayFormat.CUADRICULA
            BoxDisplayFormat.CUADRICULA -> BoxDisplayFormat.LISTA_DENSA
            BoxDisplayFormat.LISTA_DENSA -> BoxDisplayFormat.DOSSIER
        }
        setDisplayFormat(next)
    }

    fun openBox(boxId: String) {
        _currentBoxId.value = boxId
        _displayFormat.value = resolveActiveDisplayFormat(boxId = boxId)
        _isSearchActive.value = false
    }

    fun navigateBack(): Boolean {
        if (_isSearchActive.value) {
            _isSearchActive.value = false
            return true
        }

        val currentCrumbs = breadcrumbs.value
        return if (currentCrumbs.size > 1) {
            val parentBox = currentCrumbs[currentCrumbs.size - 2]
            openBox(parentBox.id)
            true
        } else if (currentCrumbs.size == 1 || _currentBoxId.value != null) {
            navigateToRoot()
            true
        } else {
            false
        }
    }

    fun navigateToRoot() {
        _currentBoxId.value = null
        _displayFormat.value = resolveActiveDisplayFormat(boxId = null)
        _isSearchActive.value = false
    }

    fun selectZoneFilterForBoxes(zoneName: String?) {
        _activeZoneFilter.value = zoneName?.trim()?.takeIf { it.isNotBlank() }
        _currentBoxId.value = null
        _displayFormat.value = resolveActiveDisplayFormat(boxId = null)
        _isSearchActive.value = false
        _isSearchOverlayOpen.value = false
    }

    fun clearZoneFilterForBoxes() {
        _activeZoneFilter.value = null
    }

    fun openQuickSearch() {
        _isAdvancedFiltersExpanded.value = false
        _isSearchOverlayOpen.value = true
    }

    fun openAdvancedSearch(initialZone: String? = null) {
        if (initialZone != null) {
            _searchFilterZone.value = initialZone
        }
        _isAdvancedFiltersExpanded.value = true
        _isSearchOverlayOpen.value = true
    }

    fun toggleAdvancedFilters() {
        _isAdvancedFiltersExpanded.value = !_isAdvancedFiltersExpanded.value
    }

    fun setSearchFilterZone(zone: String?) {
        _searchFilterZone.value = zone
    }

    fun toggleSearchFilterCategory(categoryId: String) {
        val current = _searchFilterCategories.value
        _searchFilterCategories.value = if (current.contains(categoryId)) {
            current - categoryId
        } else {
            current + categoryId
        }
    }

    fun toggleSearchFilterTag(tagName: String) {
        val current = _searchFilterTags.value
        val alreadySelected = current.any { it.equals(tagName, ignoreCase = true) }
        _searchFilterTags.value = if (alreadySelected) {
            current.filterNot { it.equals(tagName, ignoreCase = true) }.toSet()
        } else {
            current + tagName
        }
    }

    fun setSearchFilterStatus(status: String?) {
        _searchFilterStatus.value = if (_searchFilterStatus.value == status) null else status
    }

    fun setSearchSortOption(option: BoxSortOption) {
        _searchSortOption.value = option
    }

    fun clearSearchFilters() {
        _searchQuery.value = ""
        _searchFilterZone.value = null
        _searchFilterCategories.value = emptySet()
        _searchFilterTags.value = emptySet()
        _searchFilterStatus.value = null
        _searchSortOption.value = BoxSortOption.RELEVANCE
    }

    fun closeSearchOverlay() {
        _isSearchOverlayOpen.value = false
        _isAdvancedFiltersExpanded.value = false
        _isSearchActive.value = false
        clearSearchFilters()
    }

    fun setSearchActive(active: Boolean) {
        _isSearchActive.value = active
        if (!active) {
            _searchQuery.value = ""
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun recordSearchQuery(query: String) {
        val trimmed = query.trim()
        if (trimmed.isNotBlank()) {
            viewModelScope.launch {
                repository.recordSearch(trimmed)
            }
        }
    }

    fun deleteRecentSearch(query: String) {
        viewModelScope.launch {
            repository.deleteSearch(query)
        }
    }

    fun clearSearchHistory() {
        viewModelScope.launch {
            repository.clearSearchHistory()
        }
    }

    fun setCategoryFilter(categoryId: String?) {
        _selectedCategoryFilter.value = if (_selectedCategoryFilter.value == categoryId) null else categoryId
    }

    // Dialog triggers
    fun openCreateBoxDialog(initialZone: String? = null) {
        _boxToEdit.value = null
        _prefilledZone.value = initialZone
        isBoxDialogOpen.value = true
    }

    fun openEditBoxDialog(box: BoxEntity) {
        _boxToEdit.value = box
        _prefilledZone.value = null
        isBoxDialogOpen.value = true
    }

    fun dismissBoxDialog() {
        isBoxDialogOpen.value = false
        _boxToEdit.value = null
        _prefilledZone.value = null
    }

    fun openCreateItemDialog(initialZone: String? = null, initialBoxId: String? = null) {
        _itemToEdit.value = null
        _prefilledItemZone.value = initialZone
        _prefilledItemBoxId.value = initialBoxId
        isItemDialogOpen.value = true
    }

    fun openEditItemDialog(item: ItemEntity) {
        _itemToEdit.value = item
        _prefilledItemZone.value = null
        _prefilledItemBoxId.value = null
        isItemDialogOpen.value = true
    }

    fun dismissItemDialog() {
        isItemDialogOpen.value = false
        _itemToEdit.value = null
        _prefilledItemZone.value = null
        _prefilledItemBoxId.value = null
    }

    fun openMoveBoxDialog(box: BoxEntity) {
        _boxToMove.value = box
    }

    fun dismissMoveBoxDialog() {
        _boxToMove.value = null
    }

    fun openMoveItemDialog(item: ItemEntity) {
        _itemToMove.value = item
    }

    fun dismissMoveItemDialog() {
        _itemToMove.value = null
    }

    fun openLoanDialog(item: ItemEntity) {
        _itemToLoan.value = item
    }

    fun dismissLoanDialog() {
        _itemToLoan.value = null
    }

    fun openStatsDialog() {
        viewModelScope.launch {
            refreshStats()
            isStatsDialogOpen.value = true
        }
    }

    fun dismissStatsDialog() {
        isStatsDialogOpen.value = false
    }

    fun openLoansSheet() {
        isLoansSheetOpen.value = true
    }

    fun dismissLoansSheet() {
        isLoansSheetOpen.value = false
    }

    fun openBackupDialog(initialTab: Int = 0) {
        resetBackupProgress()
        _backupDialogInitialTab.value = initialTab
        isBackupDialogOpen.value = true
    }

    fun dismissBackupDialog() {
        isBackupDialogOpen.value = false
        resetBackupProgress()
    }

    private fun computeBoxSubtreeDeletionStats(boxId: String, directItemsCount: Int): Pair<Set<String>, Int> {
        val childrenByParent = allBoxes.value.groupBy { it.parentBoxId }
        val descendants = mutableSetOf<String>()
        val queue = ArrayDeque<String>()
        childrenByParent[boxId].orEmpty().forEach { queue.add(it.id) }
        while (queue.isNotEmpty()) {
            val id = queue.removeFirst()
            if (descendants.add(id)) {
                childrenByParent[id].orEmpty().forEach { queue.add(it.id) }
            }
        }
        val affectedBoxIds = descendants + boxId
        val itemsInSubtree = allInventoryItems.value.count { item ->
            val bId = item.boxId
            bId != null && bId in affectedBoxIds
        }
        val totalAffectedItems = maxOf(directItemsCount, itemsInSubtree)
        return Pair(descendants, totalAffectedItems)
    }

    fun requestDeleteBox(boxWithCounts: BoxWithCounts) {
        val (descendants, totalAffectedItems) = computeBoxSubtreeDeletionStats(
            boxWithCounts.box.id,
            boxWithCounts.itemsCount
        )
        _deleteTarget.value = DeleteTarget.Box(
            box = boxWithCounts.box,
            subBoxesCount = maxOf(boxWithCounts.childBoxesCount, descendants.size),
            itemsCount = boxWithCounts.itemsCount,
            descendantBoxIds = descendants,
            totalAffectedItemsCount = totalAffectedItems
        )
    }

    fun requestDeleteBox(boxWithDetails: BoxWithDetails) {
        val (descendants, totalAffectedItems) = computeBoxSubtreeDeletionStats(
            boxWithDetails.box.id,
            boxWithDetails.itemsCount
        )
        _deleteTarget.value = DeleteTarget.Box(
            box = boxWithDetails.box,
            subBoxesCount = maxOf(boxWithDetails.childBoxesCount, descendants.size),
            itemsCount = boxWithDetails.itemsCount,
            descendantBoxIds = descendants,
            totalAffectedItemsCount = totalAffectedItems
        )
    }

    fun requestDeleteItem(item: ItemEntity) {
        _deleteTarget.value = DeleteTarget.Item(item)
    }

    fun dismissDeleteDialog() {
        _deleteTarget.value = null
    }

    // CRUD actions
    fun saveBox(
        name: String,
        description: String?,
        colorHex: String,
        photoUri: String?,
        zone: String? = null,
        iconName: String = "inventory_2",
        isFragile: Boolean = false
    ) {
        viewModelScope.launch {
            val cleanZone = zone?.trim()?.takeIf {
                it.isNotBlank() && !it.equals("null", ignoreCase = true) && !it.equals("sin zona asignada", ignoreCase = true)
            }
            val cleanIcon = iconName.trim().ifBlank { "inventory_2" }
            val editing = _boxToEdit.value
            if (editing != null) {
                val previousPhotoUri = editing.primaryPhotoUri
                repository.updateBox(
                    editing.copy(
                        name = name.trim(),
                        description = description?.takeIf { it.isNotBlank() }?.trim(),
                        colorHex = colorHex,
                        iconName = cleanIcon,
                        isFragile = isFragile,
                        primaryPhotoUri = photoUri,
                        zone = cleanZone
                    )
                )
                if (previousPhotoUri != photoUri) {
                    repository.deleteUnreferencedInternalPhoto(getApplication(), previousPhotoUri)
                }
                _snackbarMessage.value = "Caja actualizada: $name"
            } else {
                repository.createBox(
                    name = name,
                    description = description,
                    parentBoxId = _currentBoxId.value,
                    primaryPhotoUri = photoUri,
                    colorHex = colorHex,
                    zone = cleanZone,
                    iconName = cleanIcon,
                    isFragile = isFragile
                )
                _snackbarMessage.value = "Caja creada: $name"
            }
            dismissBoxDialog()
            refreshStats()
        }
    }

    fun assignBoxToZone(box: BoxEntity, targetZoneName: String?) {
        val cleanZone = targetZoneName?.trim()?.takeIf {
            it.isNotBlank() && !it.equals("null", ignoreCase = true) && !it.equals("sin zona asignada", ignoreCase = true)
        }
        viewModelScope.launch {
            repository.updateBox(box.copy(zone = cleanZone))
            _snackbarMessage.value = if (cleanZone != null) {
                "«${box.name}» asignada a $cleanZone"
            } else {
                "Zona quitada de «${box.name}»"
            }
            refreshStats()
        }
    }

    fun createZone(
        name: String,
        description: String = "",
        iconKey: String = "shelves",
        colorHex: String = "#F59E0B"
    ) {
        val cleanName = name.trim()
        if (cleanName.isBlank() || cleanName.equals("null", ignoreCase = true)) return
        viewModelScope.launch {
            val result = repository.createZone(cleanName, description, iconKey, colorHex)
            result.fold(
                onSuccess = { zone ->
                    _snackbarMessage.value = "Zona creada: ${zone.name}"
                },
                onFailure = { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "No se pudo crear la zona"
                }
            )
        }
    }

    fun quickCreateZoneFromModal(
        name: String,
        description: String = "",
        iconKey: String = "shelves",
        colorHex: String = "#F59E0B",
        onResult: (Result<ZoneEntity>) -> Unit = {}
    ) {
        val cleanName = name.trim()
        if (cleanName.isBlank() || cleanName.equals("null", ignoreCase = true)) {
            onResult(Result.failure(IllegalArgumentException("Escribe un nombre para la zona")))
            return
        }
        viewModelScope.launch {
            val result = repository.createZone(cleanName, description, iconKey, colorHex)
            result.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "No se pudo crear la zona"
            }
            onResult(result)
        }
    }

    fun updateZone(
        originalName: String,
        newName: String,
        description: String,
        iconKey: String,
        colorHex: String
    ) {
        viewModelScope.launch {
            val result = repository.updateZone(originalName, newName, description, iconKey, colorHex)
            result.fold(
                onSuccess = { updated ->
                    val currentFilter = _activeZoneFilter.value
                    if (currentFilter != null && currentFilter.equals(originalName, ignoreCase = true)) {
                        _activeZoneFilter.value = updated.name
                    }
                    val currentSearchZone = _searchFilterZone.value
                    if (currentSearchZone != null && currentSearchZone.equals(originalName, ignoreCase = true)) {
                        _searchFilterZone.value = updated.name
                    }
                    _snackbarMessage.value = "Zona actualizada: ${updated.name}"
                },
                onFailure = { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "No se pudo actualizar la zona"
                }
            )
        }
    }

    fun renameZone(oldName: String, newName: String) {
        val cleanOld = oldName.trim()
        val cleanNew = newName.trim()
        if (cleanNew.isBlank() || cleanNew.equals("null", ignoreCase = true)) return
        viewModelScope.launch {
            val result = repository.renameZone(cleanOld, cleanNew)
            result.fold(
                onSuccess = { updated ->
                    val currentFilter = _activeZoneFilter.value
                    if (currentFilter != null && currentFilter.equals(cleanOld, ignoreCase = true)) {
                        _activeZoneFilter.value = updated.name
                    }
                    _snackbarMessage.value = "Zona renombrada a: ${updated.name}"
                },
                onFailure = { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "No se pudo renombrar la zona"
                }
            )
        }
    }

    fun deleteZone(name: String, reassignToZone: String? = null) {
        viewModelScope.launch {
            val result = repository.deleteZone(name, reassignToZone)
            result.fold(
                onSuccess = {
                    val cleanReassign = reassignToZone?.trim()?.takeIf {
                        it.isNotBlank() && !it.equals("null", ignoreCase = true) && !it.equals(name.trim(), ignoreCase = true)
                    }
                    val currentFilter = _activeZoneFilter.value
                    if (currentFilter != null && currentFilter.equals(name, ignoreCase = true)) {
                        _activeZoneFilter.value = cleanReassign
                    }
                    val currentSearchZone = _searchFilterZone.value
                    if (currentSearchZone != null && currentSearchZone.equals(name, ignoreCase = true)) {
                        _searchFilterZone.value = cleanReassign
                    }
                    _snackbarMessage.value = if (cleanReassign != null) {
                        "Zona eliminada: $name · Reubicada a $cleanReassign"
                    } else {
                        "Zona eliminada: $name"
                    }
                },
                onFailure = { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "No se pudo eliminar la zona"
                }
            )
        }
    }

    fun reorderZones(orderedNames: List<String>) {
        viewModelScope.launch {
            repository.reorderZones(orderedNames).onSuccess {
                _snackbarMessage.value = "Orden de zonas guardado"
            }
        }
    }

    // Category CRUD actions
    fun createCategory(name: String, colorHex: String, iconName: String) {
        viewModelScope.launch {
            val result = repository.createCategory(name, colorHex, iconName)
            result.fold(
                onSuccess = { cat ->
                    _snackbarMessage.value = "Categoría creada: ${cat.name}"
                    refreshStats()
                },
                onFailure = { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Error al crear categoría"
                }
            )
        }
    }

    fun updateCategory(id: String, name: String, colorHex: String, iconName: String) {
        viewModelScope.launch {
            val result = repository.updateCategory(id, name, colorHex, iconName)
            result.fold(
                onSuccess = { cat ->
                    _snackbarMessage.value = "Categoría actualizada: ${cat.name}"
                    refreshStats()
                },
                onFailure = { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Error al actualizar categoría"
                }
            )
        }
    }

    fun deleteCategory(categoryId: String) {
        viewModelScope.launch {
            val result = repository.deleteCategory(categoryId)
            result.fold(
                onSuccess = { count ->
                    if (count > 0) {
                        _snackbarMessage.value = "Categoría eliminada. $count objeto(s) reasignados a «Sin categoría»"
                    } else {
                        _snackbarMessage.value = "Categoría eliminada"
                    }
                    refreshStats()
                },
                onFailure = { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Error al eliminar categoría"
                }
            )
        }
    }

    suspend fun getCategoryItemCount(categoryId: String): Int {
        return repository.getCategoryItemCount(categoryId)
    }

    // Tag bulk management actions
    fun renameTagGlobally(oldTag: String, newTag: String) {
        val cleanOld = TagUtils.normalizeTag(oldTag)
        val cleanNew = TagUtils.normalizeTag(newTag)
        viewModelScope.launch {
            val result = repository.renameTagGlobally(cleanOld, cleanNew)
            result.fold(
                onSuccess = { count ->
                    _lastTagMutation.value = System.nanoTime() to TagMutationEvent.Renamed(cleanOld, cleanNew)
                    _itemToEdit.value?.let { editing ->
                        val updatedTags = TagUtils.formatTags(
                            TagUtils.parseTags(editing.tags).map {
                                if (it.equals(cleanOld, ignoreCase = true)) cleanNew else it
                            }
                        )
                        _itemToEdit.value = editing.copy(tags = updatedTags)
                    }
                    _snackbarMessage.value = if (count > 0) {
                        "Etiqueta «$cleanOld» actualizada a «$cleanNew» en $count objeto(s)"
                    } else {
                        "Etiqueta actualizada a «$cleanNew»"
                    }
                },
                onFailure = { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Error al renombrar etiqueta"
                }
            )
        }
    }

    fun deleteTagGlobally(tagToDelete: String) {
        val cleanTarget = TagUtils.normalizeTag(tagToDelete)
        viewModelScope.launch {
            val result = repository.deleteTagGlobally(cleanTarget)
            result.fold(
                onSuccess = { count ->
                    _lastTagMutation.value = System.nanoTime() to TagMutationEvent.Deleted(cleanTarget)
                    _itemToEdit.value?.let { editing ->
                        val updatedTags = TagUtils.formatTags(
                            TagUtils.removeTag(TagUtils.parseTags(editing.tags), cleanTarget)
                        )
                        _itemToEdit.value = editing.copy(tags = updatedTags)
                    }
                    _snackbarMessage.value = if (count > 0) {
                        "Etiqueta «$cleanTarget» eliminada de $count objeto(s)"
                    } else {
                        "Etiqueta eliminada"
                    }
                },
                onFailure = { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Error al eliminar etiqueta"
                }
            )
        }
    }

    fun saveItem(
        name: String,
        description: String?,
        quantity: Int,
        categoryId: String?,
        tags: String,
        photoUri: String?,
        targetBoxId: String? = null,
        targetZone: String? = null
    ) {
        viewModelScope.launch {
            val cleanExplicitZone = targetZone?.trim()?.takeIf {
                it.isNotBlank() && !it.equals("null", ignoreCase = true) && !it.equals("sin zona asignada", ignoreCase = true)
            }
            val cleanTargetBoxId = targetBoxId?.trim()?.takeIf { it.isNotBlank() }
            val editing = _itemToEdit.value

            // Distinguish explicit Zone+Box/Loose selection from legacy callers that only pass targetBoxId or rely on _currentBoxId
            val resolvedBoxId: String?
            val resolvedZone: String?
            if (cleanExplicitZone != null) {
                resolvedBoxId = cleanTargetBoxId
                resolvedZone = cleanTargetBoxId?.let { id ->
                    allBoxes.value.find { it.id == id }?.zone ?: cleanExplicitZone
                } ?: cleanExplicitZone
            } else {
                resolvedBoxId = cleanTargetBoxId ?: _currentBoxId.value ?: editing?.boxId
                resolvedZone = resolvedBoxId?.let { id ->
                    allBoxes.value.find { it.id == id }?.zone
                } ?: editing?.zone
            }

            if (resolvedZone == null && resolvedBoxId == null) {
                _snackbarMessage.value = "Selecciona una zona para almacenar el objeto."
                return@launch
            }

            val normalizedTags = TagUtils.formatTags(TagUtils.parseTags(tags))
            if (editing != null) {
                val previousPhotoUri = editing.primaryPhotoUri
                repository.updateItem(
                    editing.copy(
                        name = name.trim(),
                        description = description?.takeIf { it.isNotBlank() }?.trim(),
                        boxId = resolvedBoxId,
                        zone = resolvedZone,
                        quantity = quantity.coerceAtLeast(1),
                        categoryId = categoryId,
                        tags = normalizedTags,
                        primaryPhotoUri = photoUri
                    )
                )
                if (previousPhotoUri != photoUri) {
                    repository.deleteUnreferencedInternalPhoto(getApplication(), previousPhotoUri)
                }
                _snackbarMessage.value = "Objeto actualizado: $name"
            } else {
                repository.createItem(
                    name = name,
                    description = description,
                    boxId = resolvedBoxId,
                    categoryId = categoryId,
                    primaryPhotoUri = photoUri,
                    quantity = quantity,
                    tags = normalizedTags,
                    zone = resolvedZone
                )
                _snackbarMessage.value = "Objeto guardado: $name"
            }
            dismissItemDialog()
            refreshStats()
        }
    }

    fun confirmDelete() {
        val target = _deleteTarget.value ?: return
        when (target) {
            is DeleteTarget.Box -> resolveBoxDeletion(BoxDeletionAction.DeleteWithContents)
            is DeleteTarget.Item -> {
                viewModelScope.launch {
                    val photoToCleanup = target.item.primaryPhotoUri
                    repository.deleteItem(target.item.id)
                    repository.deleteUnreferencedInternalPhoto(getApplication(), photoToCleanup)
                    _snackbarMessage.value = "Objeto eliminado: ${target.item.name}"
                    dismissDeleteDialog()
                    refreshStats()
                }
            }
        }
    }

    fun resolveBoxDeletion(action: BoxDeletionAction) {
        val target = _deleteTarget.value as? DeleteTarget.Box ?: return
        viewModelScope.launch {
            val app = getApplication<Application>()
            val deletedBoxId = target.box.id
            val affectedBoxIds = target.descendantBoxIds + deletedBoxId
            val shouldNavigateBack = _currentBoxId.value in affectedBoxIds

            when (action) {
                is BoxDeletionAction.DeleteWithContents -> {
                    repository.deleteBoxAndContents(app, deletedBoxId)
                    _snackbarMessage.value = "Caja eliminada: ${target.box.name}"
                }
                is BoxDeletionAction.MoveItemsToBox -> {
                    val res = repository.deleteBoxAndMoveItemsToBox(app, deletedBoxId, action.targetBoxId)
                    res.fold(
                        onSuccess = { movedCount ->
                            val targetName = allBoxes.value.find { it.id == action.targetBoxId }?.name ?: "otra caja"
                            _snackbarMessage.value = "Caja eliminada · $movedCount objeto(s) movidos a «$targetName»"
                        },
                        onFailure = { err ->
                            _snackbarMessage.value = err.localizedMessage ?: "No se pudieron mover los objetos"
                            return@launch
                        }
                    )
                }
                is BoxDeletionAction.LeaveItemsLooseInCurrentZone -> {
                    val res = repository.deleteBoxAndLeaveItemsLooseInZone(app, deletedBoxId)
                    res.fold(
                        onSuccess = { count ->
                            val zoneLabel = target.box.zone?.takeIf { it.isNotBlank() } ?: "su zona"
                            _snackbarMessage.value = "Caja eliminada · $count objeto(s) sueltos en $zoneLabel"
                        },
                        onFailure = { err ->
                            _snackbarMessage.value = err.localizedMessage ?: "No se pudieron dejar los objetos sueltos"
                            return@launch
                        }
                    )
                }
                is BoxDeletionAction.MoveItemsToZoneLoose -> {
                    val res = repository.deleteBoxAndMoveItemsToZoneLoose(app, deletedBoxId, action.targetZoneName)
                    res.fold(
                        onSuccess = { count ->
                            _snackbarMessage.value = "Caja eliminada · $count objeto(s) movidos a ${action.targetZoneName}"
                        },
                        onFailure = { err ->
                            _snackbarMessage.value = err.localizedMessage ?: "No se pudieron mover los objetos de zona"
                            return@launch
                        }
                    )
                }
            }

            if (shouldNavigateBack) {
                navigateBack()
            }
            dismissDeleteDialog()
            refreshStats()
        }
    }

    fun executeMoveBox(
        boxId: String,
        targetParentBoxId: String?,
        targetZone: String? = null
    ) {
        if (_isMovingBox.value) return
        _isMovingBox.value = true
        viewModelScope.launch {
            try {
                when (val result = repository.moveBox(boxId, targetParentBoxId, targetZone)) {
                    is MoveBoxResult.Success -> {
                        val cleanTargetZone = targetZone?.trim()?.takeIf {
                            it.isNotBlank() &&
                                !it.equals("null", ignoreCase = true) &&
                                !it.equals("sin zona asignada", ignoreCase = true)
                        }
                        _snackbarMessage.value = if (targetParentBoxId == null && cleanTargetZone != null) {
                            "Caja movida a $cleanTargetZone correctamente."
                        } else {
                            "Caja movida correctamente."
                        }
                        dismissMoveBoxDialog()
                        refreshStats()
                    }
                    is MoveBoxResult.Error -> {
                        _snackbarMessage.value = result.message
                    }
                }
            } catch (e: Exception) {
                _snackbarMessage.value = e.localizedMessage ?: "Error al mover la caja."
            } finally {
                _isMovingBox.value = false
            }
        }
    }

    fun canMoveBoxTo(boxId: String, targetParentBoxId: String?): Pair<Boolean, String?> {
        return repository.canMoveBox(boxId, targetParentBoxId, allBoxes.value)
    }

    fun executeMoveItem(itemId: String, targetBoxId: String?, targetZone: String? = null) {
        viewModelScope.launch {
            repository.moveItem(itemId, targetBoxId, targetZone)
            _snackbarMessage.value = if (targetBoxId == null && !targetZone.isNullOrBlank()) {
                "Objeto movido a $targetZone (Sin caja)."
            } else {
                "Objeto reubicado con éxito."
            }
            dismissMoveItemDialog()
        }
    }

    fun adjustItemQuantity(item: ItemEntity, delta: Int) {
        viewModelScope.launch {
            val newQty = item.quantity + delta
            repository.updateItemQuantity(item.id, newQty)
            refreshStats()
        }
    }

    // Loans
    fun confirmLoan(item: ItemEntity, loanedTo: String, notes: String?) {
        viewModelScope.launch {
            repository.loanItem(item.id, loanedTo, notes)
            _snackbarMessage.value = "«${item.name}» prestado a $loanedTo"
            dismissLoanDialog()
            refreshStats()
        }
    }

    fun returnItem(item: ItemEntity) {
        viewModelScope.launch {
            repository.returnLoanedItem(item.id)
            val destination = if (item.boxId != null) {
                "su caja"
            } else {
                item.zone?.takeIf { it.isNotBlank() } ?: "inventario"
            }
            _snackbarMessage.value = "«${item.name}» devuelto a $destination."
            refreshStats()
        }
    }

    // Backup
    suspend fun getExportJsonString(): String = repository.exportJson(getApplication())

    suspend fun getExportCsvString(): String = repository.exportCsv()

    fun exportJsonToUri(targetUri: Uri, context: Context) {
        viewModelScope.launch {
            _backupProgressState.value = BackupProgressState.Loading("Iniciando exportación...")
            try {
                val outputStream = context.contentResolver.openOutputStream(targetUri)
                if (outputStream == null) {
                    _backupProgressState.value = BackupProgressState.Error("No se pudo abrir el archivo de destino para escritura.")
                    return@launch
                }
                repository.exportJsonToStream(context, outputStream) { step ->
                    _backupProgressState.value = BackupProgressState.Loading(step)
                }
                _backupProgressState.value = BackupProgressState.Success("Copia de seguridad guardada exitosamente en el archivo seleccionado.")
                _snackbarMessage.value = "Respaldo JSON con fotos guardado con éxito."
            } catch (e: Exception) {
                _backupProgressState.value = BackupProgressState.Error("Error al guardar archivo: ${e.localizedMessage ?: "Error desconocido"}")
            }
        }
    }

    fun exportCsvToUri(targetUri: Uri, context: Context) {
        viewModelScope.launch {
            _backupProgressState.value = BackupProgressState.Loading("Generando catálogo CSV...")
            try {
                val outputStream = context.contentResolver.openOutputStream(targetUri)
                if (outputStream == null) {
                    _backupProgressState.value = BackupProgressState.Error("No se pudo abrir el archivo de destino para escritura.")
                    return@launch
                }
                repository.exportCsvToStream(outputStream)
                _backupProgressState.value = BackupProgressState.Success("Catálogo CSV exportado exitosamente.")
                _snackbarMessage.value = "Catálogo CSV guardado con éxito."
            } catch (e: Exception) {
                _backupProgressState.value = BackupProgressState.Error("Error al exportar CSV: ${e.localizedMessage ?: "Error desconocido"}")
            }
        }
    }

    fun exportPdfToUri(targetUri: Uri, context: Context) {
        viewModelScope.launch {
            _backupProgressState.value = BackupProgressState.Loading("Generando catálogo PDF...")
            try {
                val outputStream = context.contentResolver.openOutputStream(targetUri)
                if (outputStream == null) {
                    _backupProgressState.value = BackupProgressState.Error("No se pudo abrir el archivo de destino para escritura.")
                    return@launch
                }
                repository.exportPdfToStream(outputStream)
                _backupProgressState.value = BackupProgressState.Success("Catálogo PDF exportado exitosamente.")
                _snackbarMessage.value = "Catálogo PDF guardado con éxito."
            } catch (e: Exception) {
                _backupProgressState.value = BackupProgressState.Error("Error al exportar PDF: ${e.localizedMessage ?: "Error desconocido"}")
            }
        }
    }

    fun importJsonFromUri(sourceUri: Uri, context: Context) {
        viewModelScope.launch {
            _backupDialogInitialTab.value = 1
            isBackupDialogOpen.value = true
            _backupProgressState.value = BackupProgressState.Loading("Abriendo archivo de respaldo...")
            try {
                val result = withContext(Dispatchers.IO) {
                    val inputStream = try {
                        context.contentResolver.openInputStream(sourceUri)
                    } catch (e: Exception) {
                        null
                    }
                    if (inputStream == null) {
                        return@withContext com.example.data.backup.ImportResult(
                            success = false,
                            message = "No se pudo abrir el archivo seleccionado. Permiso denegado o archivo inaccesible."
                        )
                    }
                    inputStream.use { stream ->
                        repository.importJsonFromStream(context, stream) { step ->
                            _backupProgressState.value = BackupProgressState.Loading(step)
                        }
                    }
                }

                if (result.success) {
                    _backupProgressState.value = BackupProgressState.Success(result.message)
                    _snackbarMessage.value = result.message
                    // Reset navigation to root to avoid stale selections
                    _currentBoxId.value = null
                    _activeZoneFilter.value = null
                    _searchQuery.value = ""
                    _selectedCategoryFilter.value = null
                    refreshStats()
                    refreshStorageStats()
                } else {
                    _backupProgressState.value = BackupProgressState.Error(result.message)
                    _snackbarMessage.value = result.message
                }
            } catch (e: Exception) {
                val errorMsg = "Error al restaurar: ${e.localizedMessage ?: "Archivo corrupto o no accesible"}"
                _backupProgressState.value = BackupProgressState.Error(errorMsg)
                _snackbarMessage.value = errorMsg
            }
        }
    }

    fun importBackup(content: String) {
        viewModelScope.launch {
            _backupDialogInitialTab.value = 1
            isBackupDialogOpen.value = true
            _backupProgressState.value = BackupProgressState.Loading("Restaurando datos...")
            try {
                val result = repository.importJson(content, getApplication())
                if (result.success) {
                    _backupProgressState.value = BackupProgressState.Success(result.message)
                    _snackbarMessage.value = result.message
                    _currentBoxId.value = null
                    _activeZoneFilter.value = null
                    _searchQuery.value = ""
                    _selectedCategoryFilter.value = null
                    refreshStats()
                    refreshStorageStats()
                } else {
                    _backupProgressState.value = BackupProgressState.Error(result.message)
                    _snackbarMessage.value = result.message
                }
            } catch (e: Exception) {
                val errorMsg = "Error al restaurar: ${e.localizedMessage ?: "Error desconocido"}"
                _backupProgressState.value = BackupProgressState.Error(errorMsg)
                _snackbarMessage.value = errorMsg
            }
        }
    }

    private suspend fun refreshStats() {
        _categoryStats.value = repository.getCategoryStats()
        refreshStorageStats()
    }

    fun refreshStorageStats() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val context = getApplication<Application>()
                var totalBytes = 0L

                val dbFile = context.getDatabasePath("cajas_inventory.db")
                if (dbFile.exists()) totalBytes += dbFile.length()
                val walFile = File(dbFile.path + "-wal")
                if (walFile.exists()) totalBytes += walFile.length()
                val shmFile = File(dbFile.path + "-shm")
                if (shmFile.exists()) totalBytes += shmFile.length()

                val photosDir = File(context.filesDir, "inventory_photos")
                if (photosDir.exists() && photosDir.isDirectory) {
                    photosDir.walkTopDown().filter { it.isFile }.forEach { totalBytes += it.length() }
                }

                val cacheDir = context.cacheDir
                if (cacheDir.exists() && cacheDir.isDirectory) {
                    cacheDir.walkTopDown().filter { it.isFile }.forEach { totalBytes += it.length() }
                }

                val mb = totalBytes.toDouble() / (1024.0 * 1024.0)
                _storageUsageMb.value = String.format(Locale.US, "%.1f MB", mb)
            } catch (_: Exception) {
                _storageUsageMb.value = "1.4 MB"
            }
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    suspend fun getBoxBreadcrumbPath(boxId: String): String {
        val crumbs = repository.getBreadcrumbs(boxId)
        return if (crumbs.isEmpty()) "Raíz" else crumbs.joinToString(" > ") { it.name }
    }
}
