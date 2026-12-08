package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.FavoriteEntryEntity
import com.example.data.local.InstalledModuleEntity
import com.example.model.AppSettings
import com.example.model.SidebarSection
import com.example.parser.ModuleDictionaryEntry
import com.example.ui.DictionaryUiState
import com.example.ui.components.NatureCategoryBannerCard
import com.example.ui.components.NatureImageLightboxDialog
import com.example.ui.components.NatureItemArtworkThumbnail
import com.example.ui.components.RichHtmlContent
import com.example.ui.components.matchCatalogNatureEntryForTopic
import com.example.ui.t

@Composable
fun DictionaryPane(
    state: DictionaryUiState,
    dictionaryModules: List<InstalledModuleEntity>,
    favorites: List<FavoriteEntryEntity>,
    settings: AppSettings,
    onSelectModule: (InstalledModuleEntity) -> Unit,
    onQueryChange: (String) -> Unit,
    onSelectLetter: (String?) -> Unit,
    onSelectEntry: (ModuleDictionaryEntry) -> Unit,
    onToggleFavorite: (ModuleDictionaryEntry, Boolean) -> Unit,
    onCrossRefClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = settings.uiLanguage
    val accent = Color(SidebarSection.DICTIONARY.accentHex)
    val alphabet = remember { listOf("All", "H", "G") + ('A'..'Z').map { it.toString() } }
    var leftTab by remember { mutableIntStateOf(0) } // 0=All/Index, 1=History, 2=Favorites

    val favoriteKeys = remember(favorites) { favorites.map { it.keyId }.toSet() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = lang.t("வேதாகம அகராதி & ஸ்ட்ராங்ஸ்", "Bible Dictionary & Strong's"),
                style = MaterialTheme.typography.headlineMedium,
                color = accent
            )
        }

        // Module Selector
        if (dictionaryModules.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(dictionaryModules, key = { it.id }) { mod ->
                    val selected = mod.id == state.activeModule?.id
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectModule(mod) },
                        label = { Text("${mod.title} (${mod.abbreviation})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accent,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }

        // Instant Search + A-Z Strip
        OutlinedTextField(
            value = state.query,
            onValueChange = onQueryChange,
            placeholder = {
                Text(lang.t("வார்த்தை அல்லது H430 / G26 தேடுக...", "Type word or Strong's (H430, G26)..."))
            },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (state.query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("dictionary_search_input")
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(alphabet) { letter ->
                val isSelected = (letter == "All" && state.selectedLetter == null) ||
                    state.selectedLetter == letter
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectLetter(if (letter == "All") null else letter) },
                    label = { Text(letter) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = accent,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }

        // Multi-pane List + Detail on Tablet
        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val isWide = maxWidth >= 640.dp
            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    DictionaryListColumn(
                        leftTab = leftTab,
                        onTabChange = { leftTab = it },
                        state = state,
                        favorites = favorites,
                        lang = lang,
                        accent = accent,
                        onSelectEntry = onSelectEntry,
                        onSelectHistoryWord = { word -> onQueryChange(word) },
                        modifier = Modifier.weight(0.95f).fillMaxHeight()
                    )

                    DictionaryDetailCard(
                        entry = state.selectedEntry,
                        moduleFilePath = state.activeModule?.localPath,
                        isFavorite = state.selectedEntry?.let { "DICT:${it.word}" in favoriteKeys } ?: false,
                        settings = settings,
                        accent = accent,
                        onToggleFavorite = onToggleFavorite,
                        onCrossRefClick = onCrossRefClick,
                        modifier = Modifier.weight(1.3f).fillMaxHeight()
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DictionaryDetailCard(
                        entry = state.selectedEntry,
                        moduleFilePath = state.activeModule?.localPath,
                        isFavorite = state.selectedEntry?.let { "DICT:${it.word}" in favoriteKeys } ?: false,
                        settings = settings,
                        accent = accent,
                        onToggleFavorite = onToggleFavorite,
                        onCrossRefClick = onCrossRefClick,
                        modifier = Modifier.weight(1f)
                    )
                    DictionaryListColumn(
                        leftTab = leftTab,
                        onTabChange = { leftTab = it },
                        state = state,
                        favorites = favorites,
                        lang = lang,
                        accent = accent,
                        onSelectEntry = onSelectEntry,
                        onSelectHistoryWord = { word -> onQueryChange(word) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun DictionaryListColumn(
    leftTab: Int,
    onTabChange: (Int) -> Unit,
    state: DictionaryUiState,
    favorites: List<FavoriteEntryEntity>,
    lang: com.example.model.AppLanguage,
    accent: Color,
    onSelectEntry: (ModuleDictionaryEntry) -> Unit,
    onSelectHistoryWord: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            TabRow(selectedTabIndex = leftTab) {
                Tab(
                    selected = leftTab == 0,
                    onClick = { onTabChange(0) },
                    text = { Text(lang.t("சொற்கள்", "Topics")) }
                )
                Tab(
                    selected = leftTab == 1,
                    onClick = { onTabChange(1) },
                    text = { Text(lang.t("வரலாறு", "History")) }
                )
                Tab(
                    selected = leftTab == 2,
                    onClick = { onTabChange(2) },
                    text = { Text(lang.t("பிடித்தவை", "Favs")) }
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                when (leftTab) {
                    0 -> items(state.entries, key = { it.word }) { item ->
                        val selected = state.selectedEntry?.word == item.word
                        Surface(
                            onClick = { onSelectEntry(item) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = item.word,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) accent else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = item.plainPreview,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    1 -> items(state.historyWords) { word ->
                        Surface(
                            onClick = { onSelectHistoryWord(word) },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = word,
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    2 -> items(favorites, key = { it.keyId }) { fav ->
                        Surface(
                            onClick = {
                                onSelectEntry(
                                    ModuleDictionaryEntry(
                                        word = fav.title,
                                        htmlDefinition = fav.htmlBody,
                                        plainPreview = fav.subtitle
                                    )
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = fav.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DictionaryDetailCard(
    entry: ModuleDictionaryEntry?,
    moduleFilePath: String?,
    isFavorite: Boolean,
    settings: AppSettings,
    accent: Color,
    onToggleFavorite: (ModuleDictionaryEntry, Boolean) -> Unit,
    onCrossRefClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = settings.uiLanguage
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        if (entry == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = lang.t("ஒரு சொல்லைத் தேர்வு செய்க.", "Select a dictionary topic or Strong's number."),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            val matchedNature = remember(entry.word) { matchCatalogNatureEntryForTopic(entry.word) }
            var showZoomModal by remember(entry.word) { mutableStateOf(false) }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (matchedNature != null) {
                        NatureItemArtworkThumbnail(
                            entryId = matchedNature.id,
                            category = matchedNature.category,
                            contentDescription = entry.word,
                            size = 86.dp,
                            onClick = { showZoomModal = true }
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                    }
                    Text(
                        text = entry.word,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { onToggleFavorite(entry, isFavorite) }) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = "Favorite",
                            tint = accent
                        )
                    }
                }
                if (matchedNature != null) {
                    NatureCategoryBannerCard(
                        category = matchedNature.category,
                        uiLanguage = lang,
                        onClickZoom = { showZoomModal = true }
                    )
                }
                RichHtmlContent(
                    html = entry.htmlDefinition,
                    fontSizeSp = settings.fontSizeSp,
                    moduleFilePath = moduleFilePath,
                    onCrossRefClick = onCrossRefClick
                )
            }

            if (showZoomModal && matchedNature != null) {
                NatureImageLightboxDialog(
                    title = "${matchedNature.nameTa} • ${matchedNature.nameEn}",
                    subtitle = matchedNature.originalTerm,
                    description = lang.t(matchedNature.descriptionTa, matchedNature.descriptionEn),
                    category = matchedNature.category,
                    entryId = matchedNature.id,
                    uiLanguage = lang,
                    onDismiss = { showZoomModal = false }
                )
            }
        }
    }
}
