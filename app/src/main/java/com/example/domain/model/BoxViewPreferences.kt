package com.example.domain.model

enum class BoxGroupingMode(
    val label: String,
    val activeStatusLabel: String,
    val formatScopeBadge: String,
    val segmentShortLabel: String
) {
    POR_ZONAS(
        label = "Por Zonas",
        activeStatusLabel = "Activa: Zonas",
        formatScopeBadge = "Vista por Zonas",
        segmentShortLabel = "Zonas"
    ),
    TODAS_LAS_CAJAS(
        label = "Todas las Cajas",
        activeStatusLabel = "Activa: Cajas",
        formatScopeBadge = "Vista de Cajas",
        segmentShortLabel = "Cajas"
    ),
    OBJETOS(
        label = "Objetos",
        activeStatusLabel = "Activa: Catálogo",
        formatScopeBadge = "Vista de Objetos",
        segmentShortLabel = "Objetos"
    );

    val isCatalogMode: Boolean
        get() = this == OBJETOS

    companion object {
        fun fromStored(value: String?): BoxGroupingMode {
            val clean = value?.trim().orEmpty()
            return when {
                clean.equals("OBJETOS", ignoreCase = true) ||
                    clean.equals("POR_OBJETOS", ignoreCase = true) ||
                    clean.equals("CATALOGO", ignoreCase = true) -> OBJETOS
                clean.equals("TODAS_LAS_CAJAS", ignoreCase = true) ||
                    clean.equals("CAJAS", ignoreCase = true) -> TODAS_LAS_CAJAS
                else -> POR_ZONAS
            }
        }
    }
}

enum class BoxDisplayFormat(
    val title: String,
    val shortLabel: String,
    val description: String,
    val legacySettingsKey: String
) {
    DOSSIER(
        title = "Dossier Visual",
        shortLabel = "Dossier",
        description = "Tarjetas expandidas con contenido",
        legacySettingsKey = "Dossier"
    ),
    CUADRICULA(
        title = "Cuadrícula Fotos",
        shortLabel = "Cuadrícula",
        description = "Columnas con foto y etiquetas",
        legacySettingsKey = "Cuadrícula"
    ),
    LISTA_DENSA(
        title = "Lista Densa",
        shortLabel = "Lista Densa",
        description = "Escaneo rápido y compacto",
        legacySettingsKey = "Lista Densa"
    );

    companion object {
        fun fromStored(value: String?): BoxDisplayFormat {
            val clean = value?.trim()?.lowercase().orEmpty()
            return when (clean) {
                "dossier", "dossier visual" -> DOSSIER
                "cuadricula", "cuadrícula", "cuadrícula fotos", "portadas", "mosaico" -> CUADRICULA
                "lista_densa", "lista densa", "densa" -> LISTA_DENSA
                else -> CUADRICULA
            }
        }
    }
}
