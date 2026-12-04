package com.example.domain.model

enum class BoxGroupingMode(val label: String) {
    POR_ZONAS("Por Zonas"),
    TODAS_LAS_CAJAS("Todas las Cajas");

    companion object {
        fun fromStored(value: String?): BoxGroupingMode {
            return entries.find { it.name.equals(value?.trim(), ignoreCase = true) } ?: POR_ZONAS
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
