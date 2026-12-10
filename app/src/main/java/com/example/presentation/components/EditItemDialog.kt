package com.example.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.TableRows
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.entity.BoxEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.ItemEntity
import com.example.data.local.entity.ZoneEntity
import com.example.domain.util.TagUtils
import com.example.presentation.TagMutationEvent

private val AmoledOuterBg = Color(0xFF000000)
private val AmoledSheetBg = Color(0xFF0B0A09)
private val AmoledCardBg = Color(0xFF121110)
private val AmoledCardBorder = Color(0xFF23201E)
private val AmoledInnerBg = Color(0xFF090808)
private val AmoledTextPrimary = Color(0xFFECE0DA)
private val AmoledTextMuted = Color(0xFFA89F95)
private val AmoledAmber = Color(0xFFFFB77C)
private val AmoledOnAmber = Color(0xFF2F1500)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditItemDialog(
    itemToEdit: ItemEntity?,
    currentBox: BoxEntity?,
    allBoxes: List<BoxEntity>,
    categories: List<CategoryEntity>,
    onSave: (
        name: String,
        description: String?,
        quantity: Int,
        categoryId: String?,
        tags: String,
        photoUri: String?,
        targetBoxId: String?,
        targetZone: String?
    ) -> Unit,
    onDismiss: () -> Unit,
    allZones: List<ZoneEntity> = emptyList(),
    initialZone: String? = null,
    initialBoxId: String? = null,
    boxItemCounts: Map<String, Int> = emptyMap(),
    onQuickCreateZone: ((name: String, iconKey: String, colorHex: String, onCreated: (ZoneEntity) -> Unit) -> Unit)? = null,
    onManageCategories: (() -> Unit)? = null,
    suggestedTags: List<String> = emptyList(),
    onManageTags: (() -> Unit)? = null,
    lastTagMutation: Pair<Long, TagMutationEvent>? = null
) {
    val isEditing = itemToEdit != null

    // Maintain a responsive merged list of zones so quick inline creation selects immediately
    var localExtraZones by remember { mutableStateOf<List<ZoneEntity>>(emptyList()) }
    val mergedZones = remember(allZones, localExtraZones, allBoxes, itemToEdit?.zone, initialZone) {
        val list = mutableListOf<ZoneEntity>()
        val seenLower = mutableSetOf<String>()
        fun addZoneIfMissing(entity: ZoneEntity) {
            val clean = entity.name.trim()
            if (clean.isNotBlank() && !clean.equals("null", ignoreCase = true) && seenLower.add(clean.lowercase())) {
                list.add(entity.copy(name = clean))
            }
        }
        allZones.forEach { addZoneIfMissing(it) }
        localExtraZones.forEach { addZoneIfMissing(it) }
        listOfNotNull(itemToEdit?.zone, currentBox?.zone, initialZone).forEach { fallbackName ->
            val clean = fallbackName.trim()
            if (clean.isNotBlank() && !clean.equals("null", ignoreCase = true) && seenLower.add(clean.lowercase())) {
                list.add(ZoneEntity(name = clean, iconKey = "shelves", colorHex = "#F59E0B"))
            }
        }
        allBoxes.mapNotNull { it.zone }.forEach { bZone ->
            val clean = bZone.trim()
            if (clean.isNotBlank() && !clean.equals("null", ignoreCase = true) && seenLower.add(clean.lowercase())) {
                list.add(ZoneEntity(name = clean, iconKey = "shelves", colorHex = "#F59E0B"))
            }
        }
        list
    }

    val boxById = remember(allBoxes) { allBoxes.associateBy { it.id } }

    // Form states
    var name by remember(itemToEdit?.id) { mutableStateOf(itemToEdit?.name ?: "") }
    var description by remember(itemToEdit?.id) { mutableStateOf(itemToEdit?.description ?: "") }
    var quantity by remember(itemToEdit?.id) { mutableIntStateOf((itemToEdit?.quantity ?: 1).coerceAtLeast(1)) }
    var selectedCategoryId by remember(itemToEdit?.id) { mutableStateOf(itemToEdit?.categoryId) }
    var activeTags by remember(itemToEdit?.id) {
        mutableStateOf(TagUtils.parseTags(itemToEdit?.tags ?: ""))
    }
    var tagInput by remember(itemToEdit?.id) { mutableStateOf("") }
    var photoUri by remember(itemToEdit?.id) { mutableStateOf(itemToEdit?.primaryPhotoUri) }

    // Keep in-dialog active tags synced if user renames/deletes tags globally while dialog is open
    LaunchedEffect(lastTagMutation) {
        val event = lastTagMutation?.second ?: return@LaunchedEffect
        when (event) {
            is TagMutationEvent.Renamed -> {
                activeTags = TagUtils.parseTags(
                    TagUtils.formatTags(
                        activeTags.map {
                            if (it.equals(event.oldTag, ignoreCase = true)) event.newTag else it
                        }
                    )
                )
            }
            is TagMutationEvent.Deleted -> {
                activeTags = TagUtils.removeTag(activeTags, event.tag)
            }
        }
    }

    // Initial Location Resolution (Zona obligatoria + Caja opcional)
    val initialContextBox = remember(itemToEdit?.id, currentBox?.id, initialBoxId, boxById) {
        itemToEdit?.boxId?.let { boxById[it] }
            ?: currentBox
            ?: initialBoxId?.let { boxById[it] }
    }

    val computedInitialZone = remember(itemToEdit?.id, initialContextBox?.id, initialZone, mergedZones) {
        val raw = itemToEdit?.zone?.trim()?.takeIf { it.isNotBlank() }
            ?: initialContextBox?.zone?.trim()?.takeIf { it.isNotBlank() }
            ?: initialZone?.trim()?.takeIf { it.isNotBlank() }
            ?: mergedZones.firstOrNull()?.name
        raw?.let { z -> mergedZones.find { it.name.equals(z, ignoreCase = true) }?.name ?: z }
    }

    var selectedZoneName by remember(itemToEdit?.id, currentBox?.id, initialZone, initialBoxId) {
        mutableStateOf(computedInitialZone)
    }

    // If zones were loaded asynchronously or newly created while empty, auto-select first when still null
    LaunchedEffect(mergedZones) {
        if (selectedZoneName == null && mergedZones.isNotEmpty()) {
            selectedZoneName = mergedZones.first().name
        }
    }

    var noBox by remember(itemToEdit?.id, currentBox?.id, initialZone, initialBoxId) {
        mutableStateOf(
            if (itemToEdit != null) itemToEdit.boxId == null else false
        )
    }

    // Resolve primary box & sub-box within a zone
    fun resolveZoneBoxes(zone: String?): List<BoxEntity> {
        if (zone.isNullOrBlank()) return emptyList()
        return allBoxes.filter { it.zone?.equals(zone, ignoreCase = true) == true }
    }

    fun resolvePrimaryBoxesInZone(zone: String?): List<BoxEntity> {
        val zoneBoxes = resolveZoneBoxes(zone)
        val zoneBoxIds = zoneBoxes.map { it.id }.toSet()
        return zoneBoxes.filter { box ->
            val pId = box.parentBoxId
            pId == null || pId !in zoneBoxIds
        }
    }

    fun resolvePrimaryAndSubForBox(box: BoxEntity?, zone: String?): Pair<String?, String?> {
        if (box == null) return Pair(null, null)
        val zoneBoxes = resolveZoneBoxes(zone)
        val zoneBoxIds = zoneBoxes.map { it.id }.toSet()
        var curr: BoxEntity = box
        val visited = mutableSetOf(curr.id)
        while (curr.parentBoxId != null && curr.parentBoxId in zoneBoxIds && curr.parentBoxId !in visited) {
            val parent = boxById[curr.parentBoxId!!] ?: break
            visited.add(parent.id)
            curr = parent
        }
        return if (curr.id == box.id) {
            Pair(box.id, null)
        } else {
            Pair(curr.id, box.id)
        }
    }

    val initialPair = remember(itemToEdit?.id, initialContextBox?.id, computedInitialZone) {
        if (itemToEdit != null && itemToEdit.boxId == null) {
            Pair(null, null)
        } else if (initialContextBox != null) {
            resolvePrimaryAndSubForBox(initialContextBox, computedInitialZone)
        } else {
            Pair(resolvePrimaryBoxesInZone(computedInitialZone).firstOrNull()?.id, null)
        }
    }

    var selectedPrimaryBoxId by remember(itemToEdit?.id, currentBox?.id, initialZone, initialBoxId) {
        mutableStateOf(initialPair.first)
    }
    var selectedSubBoxId by remember(itemToEdit?.id, currentBox?.id, initialZone, initialBoxId) {
        mutableStateOf(initialPair.second)
    }

    val primaryBoxesInSelectedZone = remember(allBoxes, selectedZoneName) {
        resolvePrimaryBoxesInZone(selectedZoneName)
    }

    // Keep selectedPrimaryBoxId synced with selectedZoneName when !noBox
    LaunchedEffect(selectedZoneName, primaryBoxesInSelectedZone, noBox) {
        if (!noBox && primaryBoxesInSelectedZone.isNotEmpty()) {
            val currentStillValid = selectedPrimaryBoxId != null &&
                primaryBoxesInSelectedZone.any { it.id == selectedPrimaryBoxId }
            if (!currentStillValid) {
                selectedPrimaryBoxId = primaryBoxesInSelectedZone.first().id
                selectedSubBoxId = null
            }
        } else if (primaryBoxesInSelectedZone.isEmpty()) {
            selectedPrimaryBoxId = null
            selectedSubBoxId = null
        }
    }

    val selectedPrimaryBox = remember(selectedPrimaryBoxId, boxById) {
        selectedPrimaryBoxId?.let { boxById[it] }
    }

    val subBoxesOfPrimary = remember(selectedPrimaryBoxId, allBoxes) {
        if (selectedPrimaryBoxId == null) {
            emptyList()
        } else {
            allBoxes.filter { it.parentBoxId == selectedPrimaryBoxId }
        }
    }

    val selectedSubBox = remember(selectedSubBoxId, boxById, subBoxesOfPrimary) {
        selectedSubBoxId?.let { sId ->
            boxById[sId]
        }
    }

    val effectiveTargetBoxId = remember(noBox, selectedSubBoxId, selectedPrimaryBoxId) {
        if (noBox) null else (selectedSubBoxId ?: selectedPrimaryBoxId)
    }

    // Inline Quick Zone Creator state
    var showQuickZoneCreator by remember { mutableStateOf(false) }
    var quickZoneName by remember { mutableStateOf("") }
    var quickZoneColorHex by remember { mutableStateOf("#F59E0B") }
    var quickZoneError by remember { mutableStateOf<String?>(null) }

    val activeZoneLabel = selectedZoneName?.takeIf { it.isNotBlank() }
    val liveLocationPath = remember(activeZoneLabel, noBox, selectedPrimaryBox, selectedSubBox) {
        when {
            activeZoneLabel == null -> "Crea o selecciona una zona"
            noBox -> "$activeZoneLabel · Sin caja"
            selectedPrimaryBox != null -> {
                val base = "$activeZoneLabel › ${selectedPrimaryBox.name} (${formatBoxCode(selectedPrimaryBox.id)})"
                if (selectedSubBox != null && selectedSubBox.id != selectedPrimaryBox.id) {
                    "$base › ${selectedSubBox.name}"
                } else {
                    base
                }
            }
            else -> "$activeZoneLabel · Elige caja o activa «Sin caja»"
        }
    }

    val isSaveEnabled = name.isNotBlank() &&
        !activeZoneLabel.isNullOrBlank() &&
        (noBox || effectiveTargetBoxId != null)

    val availableSuggestions = remember(suggestedTags, activeTags) {
        val source = suggestedTags.ifEmpty { TagUtils.DEFAULT_FALLBACK_TAGS }
        source.filter { candidate ->
            val norm = TagUtils.normalizeTag(candidate)
            norm.isNotBlank() && activeTags.none { it.equals(norm, ignoreCase = true) }
        }.take(10)
    }

    val activeCategory = remember(selectedCategoryId, categories) {
        selectedCategoryId?.let { id -> categories.find { it.id == id } }
    }

    val childCountByBox = remember(allBoxes) {
        allBoxes.mapNotNull { it.parentBoxId }.groupingBy { it }.eachCount()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            val modalMaxHeight = (maxHeight * 0.94f).coerceAtLeast(360.dp)
            Surface(
                color = AmoledSheetBg,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, AmoledCardBorder),
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .heightIn(max = modalMaxHeight)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // --- Sticky Header ---
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(AmoledSheetBg)
                            .padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .padding(bottom = 10.dp)
                                .width(36.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(Color(0xFF332D28))
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(AmoledAmber.copy(alpha = 0.14f))
                                    .border(
                                        1.dp,
                                        AmoledAmber.copy(alpha = 0.30f),
                                        RoundedCornerShape(13.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isEditing) Icons.Default.Edit else Icons.Default.AddCircle,
                                    contentDescription = null,
                                    tint = AmoledAmber,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isEditing) "Editar Objeto" else "Nuevo Objeto",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = AmoledTextPrimary
                                )
                                Text(
                                    text = "Guardar en: $liveLocationPath",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium,
                                    color = AmoledAmber,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("item_modal_header_path")
                                )
                            }

                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("close_item_modal_button")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(AmoledCardBg)
                                        .border(1.dp, AmoledCardBorder, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Cerrar modal",
                                        tint = AmoledTextMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = AmoledCardBorder, thickness = 1.dp)

                    // --- Scrollable 4-Block Body ---
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .fillMaxWidth()
                            .background(AmoledOuterBg)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // BLOCK 1: FOTO E IDENTIDAD
                        AmoledSectionCard {
                            PhotoPickerSection(
                                photoUri = photoUri,
                                onPhotoSelected = { photoUri = it },
                                title = "FOTO E IDENTIDAD",
                                activeBadgeLabel = if (isEditing) "Foto actual" else "Vista previa local",
                                prefixTag = "item_photo"
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "NOMBRE DEL OBJETO *",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp,
                                    color = AmoledTextMuted
                                )
                                Text(
                                    text = "Obligatorio",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AmoledTextMuted,
                                    fontSize = 11.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it },
                                placeholder = {
                                    Text(
                                        text = "Ej. Micrófono Rode NT1-A",
                                        color = AmoledTextMuted.copy(alpha = 0.6f)
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = amoledTextFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("item_name_input")
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "DETALLES, MODELO O CARACTERÍSTICAS",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp,
                                    color = AmoledTextMuted
                                )
                                Text(
                                    text = "(opcional)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AmoledTextMuted.copy(alpha = 0.7f),
                                    fontSize = 11.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedTextField(
                                value = description,
                                onValueChange = { description = it },
                                placeholder = {
                                    Text(
                                        text = "Color, talla, accesorios o notas...",
                                        color = AmoledTextMuted.copy(alpha = 0.6f)
                                    )
                                },
                                minLines = 2,
                                maxLines = 3,
                                shape = RoundedCornerShape(12.dp),
                                colors = amoledTextFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("item_desc_input")
                            )
                        }

                        // BLOCK 2: CANTIDAD
                        AmoledSectionCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "CANTIDAD",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.6.sp,
                                        color = AmoledTextPrimary
                                    )
                                    Text(
                                        text = "Unidades registradas",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = AmoledTextMuted,
                                        fontSize = 12.sp
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(AmoledInnerBg)
                                        .border(1.dp, AmoledCardBorder, RoundedCornerShape(14.dp))
                                        .padding(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(AmoledCardBg)
                                            .border(1.dp, AmoledCardBorder, RoundedCornerShape(10.dp))
                                            .clickable(
                                                enabled = quantity > 1,
                                                role = Role.Button
                                            ) {
                                                if (quantity > 1) quantity--
                                            }
                                            .semantics { contentDescription = "Disminuir cantidad" }
                                            .testTag("item_qty_minus_button"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Remove,
                                            contentDescription = null,
                                            tint = if (quantity > 1) AmoledTextPrimary else AmoledTextMuted.copy(alpha = 0.45f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    Text(
                                        text = "$quantity",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFeatureSettings = "tnum"
                                        ),
                                        fontWeight = FontWeight.Bold,
                                        color = AmoledTextPrimary,
                                        modifier = Modifier
                                            .padding(horizontal = 16.dp)
                                            .testTag("item_qty_value")
                                    )

                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(AmoledAmber)
                                            .clickable(role = Role.Button) { quantity++ }
                                            .semantics { contentDescription = "Aumentar cantidad" }
                                            .testTag("item_qty_plus_button"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = null,
                                            tint = AmoledOnAmber,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // BLOCK 3: UBICACIÓN (Zona obligatoria + Caja opcional)
                        AmoledSectionCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Place,
                                        contentDescription = null,
                                        tint = AmoledAmber,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "UBICACIÓN",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.7.sp,
                                        color = AmoledAmber
                                    )
                                }

                                Surface(
                                    color = AmoledAmber.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(999.dp),
                                    border = BorderStroke(1.dp, AmoledAmber.copy(alpha = 0.30f))
                                ) {
                                    Text(
                                        text = "Zona obligatoria",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = AmoledAmber,
                                        fontSize = 10.sp,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = "Zona (obligatoria) *",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = AmoledTextMuted
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            // Zone horizontal selector + "+ Nueva zona"
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                mergedZones.forEach { z ->
                                    val isSelected = selectedZoneName?.equals(z.name, ignoreCase = true) == true
                                    val zoneTint = parseColorSafe(z.colorHex, AmoledAmber)
                                    Surface(
                                        color = if (isSelected) AmoledAmber else AmoledInnerBg,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            if (isSelected) AmoledAmber else AmoledCardBorder
                                        ),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable(role = Role.Button) {
                                                selectedZoneName = z.name
                                            }
                                            .testTag("zone_pill_${z.name}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                                        ) {
                                            Icon(
                                                imageVector = IconMapper.getZoneIcon(z.iconKey),
                                                contentDescription = null,
                                                tint = if (isSelected) AmoledOnAmber else zoneTint,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = z.name,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isSelected) AmoledOnAmber else AmoledTextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                Surface(
                                    color = AmoledInnerBg,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, AmoledAmber.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable(role = Role.Button) {
                                            showQuickZoneCreator = !showQuickZoneCreator
                                            quickZoneError = null
                                        }
                                        .testTag("btn_quick_create_zone")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = null,
                                            tint = AmoledAmber,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Nueva zona",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = AmoledAmber
                                        )
                                    }
                                }
                            }

                            // Inline Quick Zone Creator (auto-shown if 0 zones exist or toggled)
                            AnimatedVisibility(visible = mergedZones.isEmpty() || showQuickZoneCreator) {
                                Surface(
                                    color = AmoledInnerBg,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, AmoledAmber.copy(alpha = 0.55f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 10.dp)
                                        .testTag("quick_zone_creator_card")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = if (mergedZones.isEmpty()) {
                                                "No hay zonas creadas aún. Crea una zona rápida para guardar este objeto:"
                                            } else {
                                                "Crear zona rápida:"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = AmoledAmber
                                        )

                                        OutlinedTextField(
                                            value = quickZoneName,
                                            onValueChange = {
                                                quickZoneName = it
                                                quickZoneError = null
                                            },
                                            placeholder = {
                                                Text(
                                                    "Ej. Armario Pasillo, Garaje...",
                                                    color = AmoledTextMuted.copy(alpha = 0.6f)
                                                )
                                            },
                                            singleLine = true,
                                            shape = RoundedCornerShape(10.dp),
                                            colors = amoledTextFieldColors(),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("quick_zone_name_input")
                                        )

                                        if (quickZoneError != null) {
                                            Text(
                                                text = quickZoneError!!,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFFFB7185)
                                            )
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                ZONE_COLOR_OPTIONS.take(5).forEach { colorOpt ->
                                                    val dotColor = parseColorSafe(colorOpt.hex, AmoledAmber)
                                                    val selectedColor = quickZoneColorHex.equals(colorOpt.hex, ignoreCase = true)
                                                    Box(
                                                        modifier = Modifier
                                                            .size(26.dp)
                                                            .clip(CircleShape)
                                                            .background(dotColor)
                                                            .border(
                                                                width = if (selectedColor) 2.5.dp else 1.dp,
                                                                color = if (selectedColor) Color.White else AmoledCardBorder,
                                                                shape = CircleShape
                                                            )
                                                            .clickable { quickZoneColorHex = colorOpt.hex }
                                                    )
                                                }
                                            }

                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                if (mergedZones.isNotEmpty()) {
                                                    TextButton(
                                                        onClick = {
                                                            showQuickZoneCreator = false
                                                            quickZoneName = ""
                                                            quickZoneError = null
                                                        }
                                                    ) {
                                                        Text("Cerrar", color = AmoledTextMuted)
                                                    }
                                                }
                                                Button(
                                                    onClick = {
                                                        val candidate = quickZoneName.trim()
                                                        if (candidate.isBlank()) {
                                                            quickZoneError = "Escribe un nombre para la zona"
                                                            return@Button
                                                        }
                                                        val duplicate = mergedZones.find { it.name.equals(candidate, ignoreCase = true) }
                                                        if (duplicate != null) {
                                                            selectedZoneName = duplicate.name
                                                            showQuickZoneCreator = false
                                                            quickZoneName = ""
                                                            quickZoneError = null
                                                            return@Button
                                                        }
                                                        if (onQuickCreateZone != null) {
                                                            onQuickCreateZone(candidate, "shelves", quickZoneColorHex) { created ->
                                                                localExtraZones = localExtraZones + created
                                                                selectedZoneName = created.name
                                                                showQuickZoneCreator = false
                                                                quickZoneName = ""
                                                                quickZoneError = null
                                                            }
                                                        } else {
                                                            val created = ZoneEntity(
                                                                name = candidate,
                                                                iconKey = "shelves",
                                                                colorHex = quickZoneColorHex
                                                            )
                                                            localExtraZones = localExtraZones + created
                                                            selectedZoneName = created.name
                                                            showQuickZoneCreator = false
                                                            quickZoneName = ""
                                                            quickZoneError = null
                                                        }
                                                    },
                                                    shape = RoundedCornerShape(10.dp),
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = AmoledAmber,
                                                        contentColor = AmoledOnAmber
                                                    ),
                                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                                    modifier = Modifier
                                                        .defaultMinSize(minHeight = 40.dp)
                                                        .testTag("quick_zone_create_button")
                                                ) {
                                                    Text("Crear zona", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // "Sin caja (directo en la zona)" switch card
                            Surface(
                                color = AmoledInnerBg,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (noBox) AmoledAmber.copy(alpha = 0.55f) else AmoledCardBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { noBox = !noBox }
                                    .testTag("item_no_box_switch_card")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(AmoledCardBg)
                                            .border(1.dp, AmoledCardBorder, RoundedCornerShape(10.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.TableRows,
                                            contentDescription = null,
                                            tint = if (noBox) AmoledAmber else AmoledTextMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Sin caja (directo en la zona)",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = AmoledTextPrimary,
                                            fontSize = 13.sp
                                        )
                                        Text(
                                            text = "Actívalo si el objeto se guarda suelto en la zona.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AmoledTextMuted,
                                            fontSize = 11.sp
                                        )
                                    }

                                    Switch(
                                        checked = noBox,
                                        onCheckedChange = { noBox = it },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = AmoledOnAmber,
                                            checkedTrackColor = AmoledAmber,
                                            uncheckedThumbColor = AmoledTextPrimary,
                                            uncheckedTrackColor = AmoledCardBorder,
                                            uncheckedBorderColor = AmoledCardBorder
                                        ),
                                        modifier = Modifier.testTag("item_no_box_switch")
                                    )
                                }
                            }

                            // Conditional Box + Subbox selector (hidden when noBox is true)
                            AnimatedVisibility(visible = !noBox && activeZoneLabel != null) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Cajas en $activeZoneLabel (${primaryBoxesInSelectedZone.size})",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = AmoledTextMuted
                                        )
                                        Text(
                                            text = "Opcional",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AmoledTextMuted.copy(alpha = 0.75f),
                                            fontSize = 11.sp
                                        )
                                    }

                                    if (primaryBoxesInSelectedZone.isEmpty()) {
                                        Surface(
                                            color = AmoledInnerBg,
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, AmoledCardBorder),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = "Esta zona aún no tiene cajas.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = AmoledTextMuted,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Surface(
                                                    color = AmoledAmber.copy(alpha = 0.16f),
                                                    shape = RoundedCornerShape(9.dp),
                                                    border = BorderStroke(1.dp, AmoledAmber.copy(alpha = 0.4f)),
                                                    modifier = Modifier
                                                        .defaultMinSize(minHeight = 36.dp)
                                                        .clip(RoundedCornerShape(9.dp))
                                                        .clickable { noBox = true }
                                                        .testTag("btn_activate_no_box_empty_zone")
                                                ) {
                                                    Text(
                                                        text = "Usar Sin caja",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = AmoledAmber,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        primaryBoxesInSelectedZone.forEach { box ->
                                            val isSelected = selectedPrimaryBoxId == box.id
                                            val countObjects = boxItemCounts[box.id] ?: 0
                                            val subCount = childCountByBox[box.id] ?: 0
                                            val boxMetaText = buildString {
                                                append(activeZoneLabel)
                                                append(" · ")
                                                append(if (countObjects == 1) "1 objeto" else "$countObjects objetos")
                                                if (subCount > 0) {
                                                    append(" · ")
                                                    append(if (subCount == 1) "1 subcaja" else "$subCount subcajas")
                                                }
                                            }

                                            Surface(
                                                color = if (isSelected) Color(0xFF1A140E) else AmoledInnerBg,
                                                shape = RoundedCornerShape(14.dp),
                                                border = BorderStroke(
                                                    width = 1.dp,
                                                    color = if (isSelected) AmoledAmber else AmoledCardBorder
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .defaultMinSize(minHeight = 56.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .clickable(role = Role.RadioButton) {
                                                        selectedPrimaryBoxId = box.id
                                                        selectedSubBoxId = null
                                                    }
                                                    .testTag("item_box_option_${box.id}")
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(36.dp)
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .background(
                                                                if (isSelected) AmoledAmber.copy(alpha = 0.20f)
                                                                else AmoledCardBg
                                                            )
                                                            .border(
                                                                1.dp,
                                                                if (isSelected) AmoledAmber.copy(alpha = 0.4f) else AmoledCardBorder,
                                                                RoundedCornerShape(10.dp)
                                                            ),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = IconMapper.getBoxIcon(box.iconName),
                                                            contentDescription = null,
                                                            tint = if (isSelected) AmoledAmber else AmoledTextMuted,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }

                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                        ) {
                                                            Surface(
                                                                color = AmoledAmber.copy(alpha = 0.14f),
                                                                shape = RoundedCornerShape(6.dp)
                                                            ) {
                                                                Text(
                                                                    text = formatBoxCode(box.id),
                                                                    fontFamily = FontFamily.Monospace,
                                                                    fontWeight = FontWeight.Bold,
                                                                    fontSize = 10.sp,
                                                                    color = AmoledAmber,
                                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                                )
                                                            }
                                                            Text(
                                                                text = box.name,
                                                                style = MaterialTheme.typography.bodyMedium,
                                                                fontWeight = FontWeight.Bold,
                                                                color = AmoledTextPrimary,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                        Spacer(modifier = Modifier.height(2.dp))
                                                        Text(
                                                            text = boxMetaText,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = AmoledTextMuted,
                                                            fontSize = 11.sp
                                                        )
                                                    }

                                                    Box(
                                                        modifier = Modifier
                                                            .size(22.dp)
                                                            .clip(CircleShape)
                                                            .background(if (isSelected) AmoledAmber else Color.Transparent)
                                                            .border(
                                                                1.5.dp,
                                                                if (isSelected) AmoledAmber else AmoledTextMuted.copy(alpha = 0.5f),
                                                                CircleShape
                                                            ),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        if (isSelected) {
                                                            Icon(
                                                                imageVector = Icons.Default.Check,
                                                                contentDescription = null,
                                                                tint = AmoledOnAmber,
                                                                modifier = Modifier.size(14.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        // Subbox selector strip if selected primary box has child boxes
                                        if (subBoxesOfPrimary.isNotEmpty()) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(top = 4.dp)
                                                    .horizontalScroll(rememberScrollState()),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = "Subcaja:",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = AmoledTextMuted,
                                                    fontSize = 11.sp
                                                )

                                                subBoxesOfPrimary.forEach { sub ->
                                                    val subSelected = selectedSubBoxId == sub.id
                                                    Surface(
                                                        color = if (subSelected) AmoledAmber else AmoledInnerBg,
                                                        shape = RoundedCornerShape(10.dp),
                                                        border = BorderStroke(
                                                            1.dp,
                                                            if (subSelected) AmoledAmber else AmoledCardBorder
                                                        ),
                                                        modifier = Modifier
                                                            .defaultMinSize(minHeight = 38.dp)
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .clickable { selectedSubBoxId = sub.id }
                                                            .testTag("item_subbox_option_${sub.id}")
                                                    ) {
                                                        Text(
                                                            text = sub.name,
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = if (subSelected) AmoledOnAmber else AmoledTextPrimary,
                                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                                        )
                                                    }
                                                }

                                                val rootSelected = selectedSubBoxId == null
                                                Surface(
                                                    color = if (rootSelected) AmoledAmber else AmoledInnerBg,
                                                    shape = RoundedCornerShape(10.dp),
                                                    border = BorderStroke(
                                                        1.dp,
                                                        if (rootSelected) AmoledAmber else AmoledCardBorder
                                                    ),
                                                    modifier = Modifier
                                                        .defaultMinSize(minHeight = 38.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .clickable { selectedSubBoxId = null }
                                                        .testTag("item_subbox_root_option")
                                                ) {
                                                    Text(
                                                        text = "Raíz de caja",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = if (rootSelected) AmoledOnAmber else AmoledTextPrimary,
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Live location summary path bar
                            Surface(
                                color = AmoledInnerBg,
                                shape = RoundedCornerShape(11.dp),
                                border = BorderStroke(1.dp, AmoledCardBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("item_location_path_preview")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AccountTree,
                                        contentDescription = null,
                                        tint = AmoledAmber,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = liveLocationPath,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = AmoledTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // BLOCK 4: CATEGORÍA Y ETIQUETAS
                        AmoledSectionCard {
                            // Category Header
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = "CATEGORÍA",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.6.sp,
                                        color = AmoledTextMuted
                                    )
                                    Text(
                                        text = activeCategory?.name ?: "Sin categoría",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = AmoledAmber,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                if (onManageCategories != null) {
                                    AmoledManageButton(
                                        contentDesc = "Gestionar categorías",
                                        onClick = onManageCategories,
                                        testTag = "btn_manage_categories_from_dialog"
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Category horizontal toggle pills
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                categories.forEach { cat ->
                                    val isSelected = selectedCategoryId == cat.id
                                    val catColor = parseColorSafe(cat.colorHex, AmoledAmber)
                                    Surface(
                                        color = if (isSelected) Color(0xFF1A140E) else AmoledInnerBg,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            if (isSelected) AmoledAmber else AmoledCardBorder
                                        ),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable(role = Role.Button) {
                                                selectedCategoryId = if (isSelected) null else cat.id
                                            }
                                            .testTag("category_chip_${cat.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = IconMapper.getCategoryIcon(cat.iconName, cat.name),
                                                contentDescription = null,
                                                tint = if (isSelected) AmoledAmber else catColor,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = cat.name,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) AmoledTextPrimary else AmoledTextMuted
                                            )
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(
                                color = AmoledCardBorder,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )

                            // Tags Header
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "ETIQUETAS",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp,
                                    color = AmoledTextMuted
                                )
                                if (onManageTags != null) {
                                    AmoledManageButton(
                                        contentDesc = "Gestionar etiquetas",
                                        onClick = onManageTags,
                                        testTag = "btn_manage_tags_from_dialog"
                                    )
                                }
                            }

                            if (activeTags.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("active_tags_flow")
                                ) {
                                    activeTags.forEach { tag ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = Color(0xFF231B15),
                                            border = BorderStroke(1.dp, AmoledAmber.copy(alpha = 0.65f)),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    activeTags = TagUtils.removeTag(activeTags, tag)
                                                }
                                                .testTag("active_tag_chip_$tag")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(
                                                    start = 10.dp,
                                                    end = 7.dp,
                                                    top = 6.dp,
                                                    bottom = 6.dp
                                                ),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = "#$tag",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = AmoledAmber
                                                )
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Quitar etiqueta $tag",
                                                    tint = AmoledAmber,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Comma-separated tag input + "Añadir" button
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = tagInput,
                                    onValueChange = { incoming ->
                                        if (incoming.contains(",")) {
                                            val parts = incoming.split(",")
                                            val completed = parts.dropLast(1)
                                            completed.forEach { part ->
                                                activeTags = TagUtils.addTag(activeTags, part)
                                            }
                                            tagInput = parts.last()
                                        } else {
                                            tagInput = incoming
                                        }
                                    },
                                    placeholder = {
                                        Text(
                                            text = "Añadir etiquetas (separadas por coma)...",
                                            color = AmoledTextMuted.copy(alpha = 0.6f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            if (tagInput.isNotBlank()) {
                                                activeTags = TagUtils.addTagsFromInput(activeTags, tagInput)
                                                tagInput = ""
                                            }
                                        }
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = amoledTextFieldColors(),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("tag_input_field")
                                )

                                Surface(
                                    color = if (tagInput.isNotBlank()) AmoledAmber else AmoledInnerBg,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (tagInput.isNotBlank()) AmoledAmber else AmoledCardBorder
                                    ),
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 64.dp, minHeight = 52.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable(enabled = tagInput.isNotBlank(), role = Role.Button) {
                                            if (tagInput.isNotBlank()) {
                                                activeTags = TagUtils.addTagsFromInput(activeTags, tagInput)
                                                tagInput = ""
                                            }
                                        }
                                        .testTag("btn_add_tag_input")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 14.dp)
                                    ) {
                                        Text(
                                            text = "Añadir",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (tagInput.isNotBlank()) AmoledOnAmber else AmoledTextPrimary
                                        )
                                    }
                                }
                            }

                            if (availableSuggestions.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Sugerencias rápidas:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AmoledTextMuted,
                                    fontSize = 11.sp
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.testTag("suggested_tags_flow")
                                ) {
                                    availableSuggestions.forEach { qTag ->
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = AmoledInnerBg,
                                            border = BorderStroke(1.dp, AmoledCardBorder),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .clickable {
                                                    activeTags = TagUtils.addTag(activeTags, qTag)
                                                }
                                                .testTag("suggested_tag_chip_$qTag")
                                        ) {
                                            Text(
                                                text = "+ $qTag",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = AmoledTextPrimary,
                                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = AmoledCardBorder, thickness = 1.dp)

                    // --- Sticky Footer ---
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(AmoledSheetBg)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = AmoledCardBg,
                                contentColor = AmoledTextPrimary
                            ),
                            border = BorderStroke(1.dp, AmoledCardBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("cancel_item_button")
                        ) {
                            Text(
                                text = "Cancelar",
                                fontWeight = FontWeight.SemiBold,
                                color = AmoledTextPrimary
                            )
                        }

                        Button(
                            onClick = {
                                val finalTags = TagUtils.formatTags(
                                    TagUtils.addTagsFromInput(activeTags, tagInput)
                                )
                                onSave(
                                    name,
                                    description,
                                    quantity,
                                    selectedCategoryId,
                                    finalTags,
                                    photoUri,
                                    effectiveTargetBoxId,
                                    activeZoneLabel
                                )
                            },
                            enabled = isSaveEnabled,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AmoledAmber,
                                contentColor = AmoledOnAmber,
                                disabledContainerColor = Color(0xFF241E19),
                                disabledContentColor = Color(0xFF7B7066)
                            ),
                            modifier = Modifier
                                .weight(1.5f)
                                .height(50.dp)
                                .testTag("save_item_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isEditing) "Guardar Cambios" else "Guardar Objeto",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AmoledSectionCard(
    content: @Composable () -> Unit
) {
    Surface(
        color = AmoledCardBg,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, AmoledCardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun AmoledManageButton(
    contentDesc: String,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = AmoledInnerBg,
        border = BorderStroke(1.dp, AmoledCardBorder),
        modifier = Modifier
            .defaultMinSize(minHeight = 36.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = contentDesc }
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Tune,
                contentDescription = null,
                tint = AmoledAmber,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "Gestionar",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = AmoledAmber,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun amoledTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = AmoledInnerBg,
    unfocusedContainerColor = AmoledInnerBg,
    disabledContainerColor = AmoledInnerBg,
    focusedTextColor = AmoledTextPrimary,
    unfocusedTextColor = AmoledTextPrimary,
    cursorColor = AmoledAmber,
    focusedBorderColor = AmoledAmber,
    unfocusedBorderColor = AmoledCardBorder,
    focusedLabelColor = AmoledAmber,
    unfocusedLabelColor = AmoledTextMuted,
    focusedPlaceholderColor = AmoledTextMuted.copy(alpha = 0.6f),
    unfocusedPlaceholderColor = AmoledTextMuted.copy(alpha = 0.6f)
)
