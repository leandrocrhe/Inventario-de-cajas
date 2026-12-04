package com.example.presentation.components

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * SettingsView adapter delegating to SettingsScreen.
 */
@Composable
fun SettingsView(
    onOpenBackup: () -> Unit,
    onOpenStats: () -> Unit = {},
    totalBoxesCount: Int = 0,
    totalItemsCount: Int = 0,
    totalItemUnitsCount: Int = 0,
    storageUsageMb: String = "1.4 MB",
    boxViewMode: String = "Cuadrícula",
    displayFormat: com.example.domain.model.BoxDisplayFormat = com.example.domain.model.BoxDisplayFormat.fromStored(boxViewMode),
    gridColumns: Int = 2,
    onViewModeChange: (String) -> Unit = {},
    onDisplayFormatChange: ((com.example.domain.model.BoxDisplayFormat) -> Unit)? = null,
    onGridColumnsChange: (Int) -> Unit = {},
    onExportCsvToFile: ((Uri) -> Unit)? = null,
    onExportPdfToFile: ((Uri) -> Unit)? = null,
    onImportJsonFromFile: ((Uri) -> Unit)? = null,
    categoryStats: List<com.example.data.repository.CategoryStat> = emptyList(),
    allBoxes: List<com.example.data.local.entity.BoxEntity> = emptyList(),
    modifier: Modifier = Modifier
) {
    SettingsScreen(
        totalBoxesCount = totalBoxesCount,
        totalItemsCount = totalItemsCount,
        totalItemUnitsCount = totalItemUnitsCount,
        storageUsageMb = storageUsageMb,
        boxViewMode = boxViewMode,
        displayFormat = displayFormat,
        gridColumns = gridColumns,
        onViewModeChange = onViewModeChange,
        onDisplayFormatChange = onDisplayFormatChange,
        onGridColumnsChange = onGridColumnsChange,
        onOpenBackup = onOpenBackup,
        onExportCsvToFile = onExportCsvToFile,
        onExportPdfToFile = onExportPdfToFile,
        onImportJsonFromFile = onImportJsonFromFile,
        categoryStats = categoryStats,
        allBoxes = allBoxes,
        modifier = modifier
    )
}
