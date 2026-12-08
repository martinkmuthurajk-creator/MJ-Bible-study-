package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.Image
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.VerticalDivider
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.data.BibleEnrichmentCatalog
import com.example.data.BiblePlace
import com.example.data.BibleStudyRepository
import com.example.data.NatureCategory
import com.example.data.NatureEntry
import com.example.model.AppLanguage
import com.example.model.BibleCatalog
import com.example.ui.CompareVersesDialogState
import com.example.ui.CrossRefDialogState
import com.example.ui.NaturePopupUiState
import com.example.ui.t
import kotlin.math.roundToInt

/**
 * MySword-Style Verse-End Graphical Dictionary Viewer: Plants, Objects, Animals.
 * Opens directly on the specific item(s) matched in the verse with a large Picture-First view,
 * full Tamil + English meaning, clickable Scripture cross-references, and Browse-All search.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NatureDictionaryDialog(
    state: NaturePopupUiState,
    uiLanguage: AppLanguage,
    onSelectCategory: (NatureCategory) -> Unit,
    onQueryChange: (String) -> Unit,
    onJumpToRef: (bookId: Int, chapter: Int, verse: Int) -> Unit,
    onOpenModulesManager: () -> Unit,
    onDismiss: () -> Unit
) {
    val selectedCategory = state.category
    val accent = Color(selectedCategory.badgeHex)
    val book = BibleCatalog.getBook(state.bookId)

    val verseMatches = remember(state.bookId, state.chapter, state.verse, state.textTa, state.textEn) {
        BibleEnrichmentCatalog.findNatureForVerse(
            state.textTa, state.textEn, state.bookId, state.chapter, state.verse
        )
    }
    val matchedInVerse = remember(selectedCategory, verseMatches) {
        when (selectedCategory) {
            NatureCategory.PLANT -> verseMatches.plants
            NatureCategory.OBJECT -> verseMatches.objects
            NatureCategory.ANIMAL -> verseMatches.animals
        }
    }
    val allCategoryEntries = remember(selectedCategory, state.query) {
        BibleEnrichmentCatalog.searchNatureEntries(selectedCategory, state.query)
    }

    // Mode 0 = In This Verse (MySword direct verse-specific view), Mode 1 = Browse All
    var viewMode by remember(selectedCategory, state.bookId, state.chapter, state.verse) {
        mutableStateOf(if (matchedInVerse.isNotEmpty()) 0 else 1)
    }
    val displayedEntries = remember(viewMode, matchedInVerse, allCategoryEntries, state.query) {
        if (viewMode == 0 && state.query.isBlank() && matchedInVerse.isNotEmpty()) {
            matchedInVerse
        } else {
            allCategoryEntries
        }
    }

    var selectedEntryId by remember(selectedCategory, state.bookId, state.chapter, state.verse, viewMode) {
        mutableStateOf(displayedEntries.firstOrNull()?.id)
    }
    val activeEntry = remember(selectedEntryId, displayedEntries) {
        displayedEntries.firstOrNull { it.id == selectedEntryId } ?: displayedEntries.firstOrNull()
    }

    var zoomState by remember { mutableStateOf<Triple<String, String, String?>?>(null) }
    var zoomCategory by remember { mutableStateOf(selectedCategory) }
    var zoomDescription by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .heightIn(max = 720.dp)
                .padding(8.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = uiLanguage.t(
                                "தாவரங்கள் / பொருட்கள் / விலங்குகள்",
                                "Bible Plants / Objects / Animals"
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${uiLanguage.t(book.tamilName, book.englishName)} ${state.chapter}:${state.verse}",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            onClick = {
                                onDismiss()
                                onOpenModulesManager()
                            }
                        ) {
                            Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(uiLanguage.t("Drive / .dct", "Drive / .dct"), fontSize = 12.sp)
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close")
                        }
                    }
                }

                // Category Segmented Selector
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    NatureCategory.entries.forEachIndexed { idx, cat ->
                        val emoji = when (cat) {
                            NatureCategory.PLANT -> "🌿"
                            NatureCategory.OBJECT -> "🏺"
                            NatureCategory.ANIMAL -> "🐑"
                        }
                        val count = when (cat) {
                            NatureCategory.PLANT -> verseMatches.plants.size
                            NatureCategory.OBJECT -> verseMatches.objects.size
                            NatureCategory.ANIMAL -> verseMatches.animals.size
                        }
                        val countSuffix = if (count > 0) " ($count)" else ""
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(idx, NatureCategory.entries.size),
                            selected = selectedCategory == cat,
                            onClick = { onSelectCategory(cat) },
                            modifier = Modifier.testTag("nature_tab_${cat.name.lowercase()}")
                        ) {
                            Text("$emoji ${uiLanguage.t(cat.titleTa, cat.titleEn)}$countSuffix", maxLines = 1, fontSize = 11.sp)
                        }
                    }
                }

                // MySword Verse-Specific vs Browse-All Mode Bar + Search
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (matchedInVerse.isNotEmpty()) {
                        FilterChip(
                            selected = viewMode == 0,
                            onClick = {
                                viewMode = 0
                                onQueryChange("")
                            },
                            label = {
                                Text(
                                    uiLanguage.t(
                                        "இந்த வசனத்தில் (${matchedInVerse.size})",
                                        "In This Verse (${matchedInVerse.size})"
                                    )
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accent,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("nature_mode_verse")
                        )
                    }
                    FilterChip(
                        selected = viewMode == 1,
                        onClick = { viewMode = 1 },
                        label = {
                            Text(
                                uiLanguage.t(
                                    "அனைத்தும் (${allCategoryEntries.size})",
                                    "Browse All (${allCategoryEntries.size})"
                                )
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accent,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.testTag("nature_mode_all")
                    )
                }

                if (viewMode == 1) {
                    OutlinedTextField(
                        value = state.query,
                        onValueChange = onQueryChange,
                        placeholder = {
                            Text(
                                uiLanguage.t("பெயர் தேடு (எ.கா. ஒலிவ, உப்பு, சிங்கம்)...", "Search name (e.g. olive, salt, lion)..."),
                                fontSize = 12.sp
                            )
                        },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        trailingIcon = {
                            if (state.query.isNotEmpty()) {
                                IconButton(onClick = { onQueryChange("") }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear", modifier = Modifier.size(18.dp))
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("nature_search_input")
                    )
                }

                // Tablet Master-Detail or Stacked MySword Graphical View
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    val isWidePane = maxWidth >= 600.dp

                    if (isWidePane) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Left: Selectable Item List
                            LazyColumn(
                                modifier = Modifier
                                    .weight(0.42f)
                                    .fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(displayedEntries, key = { it.id }) { entry ->
                                    val isSelected = activeEntry?.id == entry.id
                                    Surface(
                                        onClick = { selectedEntryId = entry.id },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isSelected) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = if (isSelected) BorderStroke(1.5.dp, accent) else null,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("nature_list_item_${entry.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            NatureItemArtworkThumbnail(
                                                entryId = entry.id,
                                                category = entry.category,
                                                contentDescription = entry.nameEn,
                                                size = 52.dp
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = entry.nameTa,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isSelected) accent else MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = entry.nameEn,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            // Right: MySword Large Picture-First Detail View
                            Box(
                                modifier = Modifier
                                    .weight(0.58f)
                                    .fillMaxSize()
                            ) {
                                MySwordNatureItemDetailPane(
                                    entry = activeEntry,
                                    category = selectedCategory,
                                    dbMatches = state.dbMatches,
                                    isLoadingDb = state.isLoadingDb,
                                    uiLanguage = uiLanguage,
                                    onZoomEntry = { e ->
                                        zoomCategory = e.category
                                        zoomDescription = uiLanguage.t(e.descriptionTa, e.descriptionEn)
                                        zoomState = Triple("${e.nameTa} • ${e.nameEn}", e.originalTerm, e.id)
                                    },
                                    onJumpToRef = { b, c, v ->
                                        onDismiss()
                                        onJumpToRef(b, c, v)
                                    }
                                )
                            }
                        }
                    } else {
                        // Portrait / Narrow View: Horizontal Switcher Strip + Full Picture-First Card
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (displayedEntries.size > 1) {
                                androidx.compose.foundation.lazy.LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(displayedEntries, key = { it.id }) { entry ->
                                        val isSelected = activeEntry?.id == entry.id
                                        Surface(
                                            onClick = { selectedEntryId = entry.id },
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isSelected) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                                            border = if (isSelected) BorderStroke(1.5.dp, accent) else null,
                                            modifier = Modifier.testTag("nature_list_item_${entry.id}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                NatureItemArtworkThumbnail(
                                                    entryId = entry.id,
                                                    category = entry.category,
                                                    contentDescription = entry.nameEn,
                                                    size = 34.dp
                                                )
                                                Text(
                                                    text = uiLanguage.t(entry.nameTa, entry.nameEn),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isSelected) accent else MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            ) {
                                MySwordNatureItemDetailPane(
                                    entry = activeEntry,
                                    category = selectedCategory,
                                    dbMatches = state.dbMatches,
                                    isLoadingDb = state.isLoadingDb,
                                    uiLanguage = uiLanguage,
                                    onZoomEntry = { e ->
                                        zoomCategory = e.category
                                        zoomDescription = uiLanguage.t(e.descriptionTa, e.descriptionEn)
                                        zoomState = Triple("${e.nameTa} • ${e.nameEn}", e.originalTerm, e.id)
                                    },
                                    onJumpToRef = { b, c, v ->
                                        onDismiss()
                                        onJumpToRef(b, c, v)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val zoom = zoomState
    if (zoom != null) {
        NatureImageLightboxDialog(
            title = zoom.first,
            subtitle = zoom.second,
            description = zoomDescription,
            category = zoomCategory,
            entryId = zoom.third,
            uiLanguage = uiLanguage,
            onDismiss = { zoomState = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MySwordNatureItemDetailPane(
    entry: NatureEntry?,
    category: NatureCategory,
    dbMatches: List<BibleStudyRepository.NatureDictDbMatch>,
    isLoadingDb: Boolean,
    uiLanguage: AppLanguage,
    onZoomEntry: (NatureEntry) -> Unit,
    onJumpToRef: (Int, Int, Int) -> Unit
) {
    val accent = Color(category.badgeHex)

    if (entry == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = uiLanguage.t("பொருந்தும் உருப்படிகள் இல்லை.", "No matching entries found."),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val matchingDbEntries = remember(entry.id, dbMatches) {
        val enKey = entry.nameEn.substringBefore(" ").substringBefore("&").trim().lowercase()
        val taKey = entry.nameTa.substringBefore(" ").substringBefore(",").trim().lowercase()
        val filtered = dbMatches.filter { m ->
            val w = m.entry.word.lowercase()
            w.contains(enKey) || w.contains(taKey)
        }
        filtered.ifEmpty { dbMatches.take(4) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Picture-First Stage (Just like MySword's Picture Card at top of item view!)
        Surface(
            onClick = { onZoomEntry(entry) },
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.5.dp, accent.copy(alpha = 0.45f)),
            color = Color(0xFFFAF4E6),
            modifier = Modifier
                .fillMaxWidth()
                .height(196.dp)
                .testTag("nature_detail_picture_stage")
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    painter = painterResource(id = categoryDrawableRes(category)),
                    contentDescription = entry.nameEn,
                    contentScale = ContentScale.Crop,
                    alpha = 0.25f,
                    modifier = Modifier.fillMaxSize()
                )
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NatureItemArtworkThumbnail(
                        entryId = entry.id,
                        category = category,
                        contentDescription = entry.nameEn,
                        size = 156.dp
                    )
                    Image(
                        painter = painterResource(id = categoryDrawableRes(category)),
                        contentDescription = "${entry.nameEn} Plate",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .weight(1f)
                            .height(156.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.Black.copy(alpha = 0.65f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom", tint = Color.White, modifier = Modifier.size(14.dp))
                        Text(
                            text = uiLanguage.t("பெரிதாக்கு", "Zoom"),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }
            }
        }

        // Title & Original Hebrew/Greek
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "${entry.nameTa}  •  ${entry.nameEn}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Text(
                text = entry.originalTerm,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Full Bilingual Description
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = entry.descriptionTa,
                    style = MaterialTheme.typography.bodyLarge
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Text(
                    text = entry.descriptionEn,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Clickable Scripture References ("Where else in the Bible")
        Text(
            text = uiLanguage.t("வேதாகமக் குறிப்புகள் (தொட்டவுடன் திறக்கும்):", "Scripture References (Tap to open):"),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            entry.references.forEach { ref ->
                Surface(
                    onClick = { onJumpToRef(ref.bookId, ref.chapter, ref.verse) },
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = ref.format(uiLanguage == AppLanguage.TAMIL),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // SQLite / MySword Installed Dictionary Articles (+ Any Embedded Images!)
        if (isLoadingDb) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                Text(
                    text = uiLanguage.t("அகராதித் தரவுத்தளம் தேடப்படுகிறது...", "Checking SQLite dictionary modules..."),
                    style = MaterialTheme.typography.labelSmall
                )
            }
        } else if (matchingDbEntries.isNotEmpty()) {
            Text(
                text = uiLanguage.t("அகராதித் தொகுதி குறிப்புகள்:", "Installed Dictionary Module Details:"),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            matchingDbEntries.forEach { dbItem ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = dbItem.entry.word,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = dbItem.moduleTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        RichHtmlContent(
                            html = dbItem.entry.htmlDefinition,
                            fontSizeSp = 13f,
                            moduleFilePath = dbItem.moduleFilePath,
                            onCrossRefClick = { }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Verse-End Inbuilt & Imported Cross-References Dialog
 */
@Composable
fun CrossReferencesDialog(
    state: CrossRefDialogState,
    uiLanguage: AppLanguage,
    onJumpToVerse: (bookId: Int, chapter: Int, verse: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val book = BibleCatalog.getBook(state.bookId)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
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
                    Icon(Icons.Rounded.Link, contentDescription = null, tint = Color(0xFF0284C7))
                    Column {
                        Text(
                            text = uiLanguage.t("குறுக்கு வசனங்கள்", "Cross References"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${uiLanguage.t(book.tamilName, book.englishName)} ${state.chapter}:${state.verse}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF0284C7)
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }
        },
        text = {
            if (state.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.items) { item ->
                        val targetBook = BibleCatalog.getBook(item.targetBookId)
                        Surface(
                            onClick = {
                                onDismiss()
                                onJumpToVerse(item.targetBookId, item.targetChapter, item.targetVerse)
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, Color(0xFF0284C7).copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${uiLanguage.t(targetBook.tamilName, targetBook.englishName)} ${item.targetChapter}:${item.targetVerse}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0284C7)
                                    )
                                    if (item.note.isNotBlank()) {
                                        Text(
                                            text = item.note,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(
                                    text = item.previewTa,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                if (item.previewEn.isNotBlank()) {
                                    Text(
                                        text = item.previewEn,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(uiLanguage.t("மூடு", "Close"))
            }
        }
    )
}

/**
 * Verse-End Interactive Offline Bible Atlas Map
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BibleAtlasMapDialog(
    bookId: Int,
    chapter: Int,
    verse: Int,
    textTa: String,
    textEn: String,
    uiLanguage: AppLanguage,
    onJumpToVerse: (bookId: Int, chapter: Int, verse: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val matchedPlaces = remember(bookId, chapter, verse, textTa, textEn) {
        BibleEnrichmentCatalog.findPlacesForVerse(textTa, textEn, bookId, chapter, verse)
    }
    var selectedPlace by remember(bookId, chapter, verse) {
        mutableStateOf(matchedPlaces.firstOrNull() ?: BibleEnrichmentCatalog.biblePlaces.first())
    }
    var zoom by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    val book = BibleCatalog.getBook(bookId)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 680.dp)
                .padding(8.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header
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
                        Icon(Icons.Rounded.Map, contentDescription = null, tint = Color(0xFF0F8B6D))
                        Column {
                            Text(
                                text = uiLanguage.t("வேதாகம நிலப்படம் (Bible Atlas)", "Interactive Bible Atlas Map"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${uiLanguage.t(book.tamilName, book.englishName)} $chapter:$verse",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF0F8B6D)
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { zoom = (zoom - 0.35f).coerceIn(1f, 3f) }) {
                            Icon(Icons.Rounded.ZoomOut, contentDescription = "Zoom out")
                        }
                        IconButton(onClick = { zoom = (zoom + 0.35f).coerceIn(1f, 3f) }) {
                            Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom in")
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close")
                        }
                    }
                }

                // Interactive Ancient Mediterranean & Levant Canvas Map
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(270.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFCEE6F3))
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoomChange, _ ->
                                zoom = (zoom * zoomChange).coerceIn(1f, 3.2f)
                                val maxOffset = 280f * (zoom - 1f)
                                panOffset = Offset(
                                    x = (panOffset.x + pan.x).coerceIn(-maxOffset, maxOffset),
                                    y = (panOffset.y + pan.y).coerceIn(-maxOffset, maxOffset)
                                )
                            }
                        }
                        .testTag("bible_atlas_canvas")
                ) {
                    val mapW = constraints.maxWidth.toFloat()
                    val mapH = constraints.maxHeight.toFloat()

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        fun pt(nx: Float, ny: Float): Offset {
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            return Offset(
                                x = cx + (nx * size.width - cx) * zoom + panOffset.x,
                                y = cy + (ny * size.height - cy) * zoom + panOffset.y
                            )
                        }

                        // Subtle latitude/longitude grid
                        for (g in 1..4) {
                            val t = g * 0.2f
                            drawLine(
                                color = Color(0xFF9AC5DC).copy(alpha = 0.5f),
                                start = pt(0f, t),
                                end = pt(1f, t),
                                strokeWidth = 1f
                            )
                            drawLine(
                                color = Color(0xFF9AC5DC).copy(alpha = 0.5f),
                                start = pt(t, 0f),
                                end = pt(t, 1f),
                                strokeWidth = 1f
                            )
                        }

                        // Simplified Ancient Mediterranean / Anatolia / Levant / Egypt / Mesopotamia Landmasses
                        val italyPath = Path().apply {
                            val p0 = pt(0.03f, 0.08f)
                            moveTo(p0.x, p0.y)
                            lineTo(pt(0.14f, 0.08f).x, pt(0.14f, 0.08f).y)
                            lineTo(pt(0.15f, 0.28f).x, pt(0.15f, 0.28f).y)
                            lineTo(pt(0.06f, 0.26f).x, pt(0.06f, 0.26f).y)
                            close()
                        }
                        drawPath(italyPath, color = Color(0xFFEBDAB4))

                        val greecePath = Path().apply {
                            val p0 = pt(0.19f, 0.14f)
                            moveTo(p0.x, p0.y)
                            lineTo(pt(0.32f, 0.14f).x, pt(0.32f, 0.14f).y)
                            lineTo(pt(0.30f, 0.40f).x, pt(0.30f, 0.40f).y)
                            lineTo(pt(0.20f, 0.37f).x, pt(0.20f, 0.37f).y)
                            close()
                        }
                        drawPath(greecePath, color = Color(0xFFEBDAB4))

                        // Asia Minor + Levant + Arabia + Mesopotamia + Egypt
                        val mainEastLand = Path().apply {
                            val p0 = pt(0.34f, 0.15f)
                            moveTo(p0.x, p0.y)
                            lineTo(pt(0.98f, 0.12f).x, pt(0.98f, 0.12f).y)
                            lineTo(pt(0.98f, 0.96f).x, pt(0.98f, 0.96f).y)
                            lineTo(pt(0.32f, 0.96f).x, pt(0.32f, 0.96f).y)
                            lineTo(pt(0.33f, 0.66f).x, pt(0.33f, 0.66f).y)
                            lineTo(pt(0.51f, 0.70f).x, pt(0.51f, 0.70f).y)
                            lineTo(pt(0.53f, 0.43f).x, pt(0.53f, 0.43f).y)
                            lineTo(pt(0.34f, 0.38f).x, pt(0.34f, 0.38f).y)
                            close()
                        }
                        drawPath(mainEastLand, color = Color(0xFFEDE0C0))
                        drawPath(mainEastLand, color = Color(0xFFC5AE7E), style = Stroke(width = 2f))

                        // Euphrates River
                        val euphrates = Path().apply {
                            val s = pt(0.65f, 0.25f)
                            moveTo(s.x, s.y)
                            lineTo(pt(0.79f, 0.50f).x, pt(0.79f, 0.50f).y)
                            lineTo(pt(0.88f, 0.63f).x, pt(0.88f, 0.63f).y)
                        }
                        drawPath(euphrates, color = Color(0xFF4CA4D8), style = Stroke(width = 3f, cap = StrokeCap.Round))

                        // Nile River
                        val nile = Path().apply {
                            val s = pt(0.42f, 0.69f)
                            moveTo(s.x, s.y)
                            lineTo(pt(0.41f, 0.94f).x, pt(0.41f, 0.94f).y)
                        }
                        drawPath(nile, color = Color(0xFF4CA4D8), style = Stroke(width = 3f, cap = StrokeCap.Round))

                        // Jordan River & Sea of Galilee / Dead Sea
                        drawLine(
                            color = Color(0xFF2B8CBE),
                            start = pt(0.57f, 0.49f),
                            end = pt(0.58f, 0.66f),
                            strokeWidth = 3.5f,
                            cap = StrokeCap.Round
                        )
                    }

                    // Interactive City Pins
                    BibleEnrichmentCatalog.biblePlaces.forEach { place ->
                        val isSelected = selectedPlace.id == place.id
                        val isMatched = matchedPlaces.any { it.id == place.id }
                        val cx = mapW / 2f
                        val cy = mapH / 2f
                        val px = cx + (place.mapX * mapW - cx) * zoom + panOffset.x
                        val py = cy + (place.mapY * mapH - cy) * zoom + panOffset.y

                        if (px in 0f..mapW && py in 0f..mapH) {
                            Surface(
                                onClick = { selectedPlace = place },
                                shape = RoundedCornerShape(14.dp),
                                color = when {
                                    isSelected -> Color(0xFFD6456B)
                                    isMatched -> Color(0xFF0F8B6D)
                                    else -> Color(0xFF1E293B).copy(alpha = 0.85f)
                                },
                                border = BorderStroke(1.5.dp, Color.White),
                                shadowElevation = if (isSelected) 6.dp else 2.dp,
                                modifier = Modifier
                                    .offset {
                                        IntOffset(
                                            x = (px - 36).roundToInt(),
                                            y = (py - 18).roundToInt()
                                        )
                                    }
                                    .testTag("atlas_pin_${place.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.LocationOn,
                                        contentDescription = place.nameEn,
                                        tint = Color.White,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = uiLanguage.t(
                                            place.nameTa.substringBefore(" "),
                                            place.nameEn.substringBefore(" ")
                                        ),
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // Selected Place Detail Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = uiLanguage.t(selectedPlace.nameTa, selectedPlace.nameEn),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F8B6D),
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = selectedPlace.coordinatesLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = uiLanguage.t(selectedPlace.regionTa, selectedPlace.regionEn),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = uiLanguage.t(selectedPlace.descriptionTa, selectedPlace.descriptionEn),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            selectedPlace.keyRefs.forEach { ref ->
                                Surface(
                                    onClick = {
                                        onDismiss()
                                        onJumpToVerse(ref.bookId, ref.chapter, ref.verse)
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = ref.format(uiLanguage == AppLanguage.TAMIL),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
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

/**
 * Option (i) Compare Across All Installed Bible Translations (Word or Whole Verse)
 */
@Composable
fun CompareVersesDialog(
    state: CompareVersesDialogState,
    uiLanguage: AppLanguage,
    onDismiss: () -> Unit
) {
    val book = BibleCatalog.getBook(state.bookId)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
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
                    Icon(Icons.Rounded.CompareArrows, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text(
                            text = uiLanguage.t("மொழிபெயர்ப்பு ஒப்பீடு (Compare)", "Compare Translations"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${uiLanguage.t(book.tamilName, book.englishName)} ${state.chapter}:${state.verse}" +
                                (state.focusWord?.let { " • \"$it\"" } ?: ""),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }
        },
        text = {
            if (state.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else if (state.items.isEmpty()) {
                Text(uiLanguage.t("ஒப்பீட்டு வசனம் இல்லை.", "No translations available for this verse."))
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 400.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.items, key = { it.module.id }) { item ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "${item.module.title} (${item.module.abbreviation})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                val focus = state.focusWord
                                if (!focus.isNullOrBlank()) {
                                    val annotated = buildAnnotatedString {
                                        val lower = item.text.lowercase()
                                        val target = focus.lowercase().trim(',', '.', ';', ':', '?', '!')
                                        val idx = if (target.isNotEmpty()) lower.indexOf(target) else -1
                                        if (idx >= 0) {
                                            append(item.text.substring(0, idx))
                                            withStyle(
                                                SpanStyle(
                                                    background = Color(0x55FBBF24),
                                                    fontWeight = FontWeight.Bold
                                                )
                                            ) {
                                                append(item.text.substring(idx, idx + target.length))
                                            }
                                            append(item.text.substring(idx + target.length))
                                        } else {
                                            append(item.text)
                                        }
                                    }
                                    Text(text = annotated, style = MaterialTheme.typography.bodyMedium)
                                } else {
                                    Text(text = item.text, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(uiLanguage.t("மூடு", "Close"))
            }
        }
    )
}
