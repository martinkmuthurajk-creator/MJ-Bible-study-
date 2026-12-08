package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.InstalledModuleEntity
import com.example.model.AppSettings
import com.example.model.BibleCatalog
import com.example.model.SidebarSection
import com.example.parser.ModuleCommentaryEntry
import com.example.ui.components.RichHtmlContent
import com.example.ui.t

@Composable
fun CommentaryPane(
    commentaryModules: List<InstalledModuleEntity>,
    selectedModuleId: String?,
    entries: List<ModuleCommentaryEntry>,
    currentBookId: Int,
    currentChapter: Int,
    searchQuery: String,
    settings: AppSettings,
    onSelectModule: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onPrevChapter: () -> Unit,
    onNextChapter: () -> Unit,
    onLookupRef: (String) -> Unit,
    onOpenInBible: (bookId: Int, chapter: Int, verse: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = settings.uiLanguage
    val book = BibleCatalog.getBook(currentBookId)
    val accent = Color(SidebarSection.COMMENTARY.accentHex)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header + Chapter Navigation
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = lang.t("வேதாகம விளக்கவுரை", "Bible Commentary"),
                    style = MaterialTheme.typography.headlineMedium,
                    color = accent
                )
                Text(
                    text = "${lang.t(book.tamilName, book.englishName)} $currentChapter",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onPrevChapter,
                    enabled = !(currentBookId == 1 && currentChapter == 1)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null)
                    Text(lang.t("முந்தைய", "Prev"))
                }
                OutlinedButton(
                    onClick = onNextChapter,
                    enabled = !(currentBookId == 66 && currentChapter == book.chaptersCount)
                ) {
                    Text(lang.t("அடுத்து", "Next"))
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
                }
            }
        }

        // Commentary Module Switcher
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(commentaryModules, key = { it.id }) { mod ->
                val selected = mod.id == selectedModuleId
                FilterChip(
                    selected = selected,
                    onClick = { onSelectModule(mod.id) },
                    label = { Text("${mod.title} (${mod.abbreviation})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = accent,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }

        // In-text Commentary Search
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = {
                Text(lang.t("விளக்கவுரைக்குள் தேடுக...", "Search inside commentary..."))
            },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("commentary_search_input")
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (entries.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = lang.t(
                                "இந்தப் பகுதிக்கு விளக்கவுரை இல்லை.",
                                "No commentary entries found for this passage or search."
                            ),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(24.dp)
                        )
                    }
                }
            } else {
                items(entries, key = { it.id }) { entry ->
                    val b = BibleCatalog.getBook(entry.bookId)
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${lang.t(b.tamilName, b.englishName)} ${entry.chapterFrom}:${entry.verseFrom}" +
                                        if (entry.verseTo > entry.verseFrom) "–${entry.verseTo}" else "",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = accent
                                )
                                OutlinedButton(
                                    onClick = { onOpenInBible(entry.bookId, entry.chapterFrom, entry.verseFrom) }
                                ) {
                                    Text(lang.t("வேதாகமத்தில் காண்", "Open in Bible"))
                                }
                            }
                            RichHtmlContent(
                                html = entry.htmlText,
                                fontSizeSp = settings.fontSizeSp,
                                onCrossRefClick = onLookupRef
                            )
                        }
                    }
                }
            }
        }
    }
}
