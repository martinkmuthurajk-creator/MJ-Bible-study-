package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.InstalledModuleEntity
import com.example.data.local.ReadingHistoryEntity
import com.example.data.local.StudyNoteEntity
import com.example.model.AppLanguage
import com.example.model.BibleCatalog
import com.example.model.HighlightColor
import com.example.parser.ModuleDictionaryEntry
import com.example.parser.ModuleVerse
import com.example.ui.t

@Composable
fun StrongsLookupDialog(
    entry: ModuleDictionaryEntry,
    uiLanguage: AppLanguage,
    onCrossRefClick: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = entry.word,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                RichHtmlContent(
                    html = entry.htmlDefinition,
                    fontSizeSp = 15f,
                    onCrossRefClick = onCrossRefClick
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(uiLanguage.t("மூடு", "Close"))
            }
        }
    )
}

@Composable
fun ParallelBiblesDialog(
    bibleModules: List<InstalledModuleEntity>,
    activeIds: List<String>,
    uiLanguage: AppLanguage,
    onApply: (List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    val maxSlots = 4.coerceAtMost(bibleModules.size.coerceAtLeast(1))
    val selected = remember(activeIds, bibleModules) {
        mutableStateListOf<String>().apply {
            val valid = activeIds.filter { id -> bibleModules.any { it.id == id } }.take(4)
            if (valid.isNotEmpty()) addAll(valid)
            else bibleModules.firstOrNull()?.let { add(it.id) }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(uiLanguage.t("பக்கவாட்டு பிரிப்பு (1–4 வேதாகமங்கள்)", "Split View (Customize 1–4 Bibles)"))
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = uiLanguage.t(
                        "1 முதல் 4 வேதாகமங்களைப் பக்கவாட்டில் படிக்க தேர்வு செய்யுங்கள்.",
                        "Choose 1 to 4 columns to customize side-by-side scripture reading."
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Quick 1x - 4x Preset Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (count in 1..4) {
                        val isPresetActive = selected.size == count
                        val enabled = count <= bibleModules.size
                        Surface(
                            onClick = {
                                if (enabled) {
                                    while (selected.size > count) {
                                        selected.removeAt(selected.lastIndex)
                                    }
                                    while (selected.size < count) {
                                        val nextMod = bibleModules.firstOrNull { it.id !in selected } ?: break
                                        selected.add(nextMod.id)
                                    }
                                }
                            },
                            enabled = enabled,
                            shape = RoundedCornerShape(10.dp),
                            color = if (isPresetActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("split_preset_$count")
                        ) {
                            Text(
                                text = "${count}x",
                                color = if (isPresetActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(vertical = 8.dp).let { m ->
                                    m
                                },
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(bibleModules, key = { it.id }) { mod ->
                        val slotIndex = selected.indexOf(mod.id)
                        val checked = slotIndex >= 0
                        Surface(
                            onClick = {
                                if (checked && selected.size > 1) {
                                    selected.remove(mod.id)
                                } else if (!checked && selected.size < maxSlots) {
                                    selected.add(mod.id)
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (checked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("parallel_mod_${mod.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(checked = checked, onCheckedChange = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(mod.title, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${mod.abbreviation} • ${mod.language.uppercase()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (checked) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primary
                                    ) {
                                        Text(
                                            text = "#${slotIndex + 1}",
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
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
                    onApply(selected.toList())
                    onDismiss()
                },
                modifier = Modifier.testTag("apply_parallel_button")
            ) {
                Text(uiLanguage.t("பயன்படுத்து", "Apply"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(uiLanguage.t("ரத்து", "Cancel"))
            }
        }
    )
}

@Composable
fun BibleSearchDialog(
    results: List<ModuleVerse>,
    uiLanguage: AppLanguage,
    onSearch: (String) -> Unit,
    onSelectResult: (bookId: Int, chapter: Int, verse: Int) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(uiLanguage.t("வேதாகமத் தேடல்", "Bible Word & Verse Search")) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = {
                            query = it
                            if (it.trim().length >= 2) onSearch(it)
                        },
                        placeholder = {
                            Text(uiLanguage.t("வார்த்தை அல்லது சொல்...", "Search word or phrase..."))
                        },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dialog_bible_search_input")
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(results) { v ->
                        val book = BibleCatalog.getBook(v.bookId)
                        Surface(
                            onClick = {
                                onSelectResult(v.bookId, v.chapter, v.verse)
                                onDismiss()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "${uiLanguage.t(book.tamilName, book.englishName)} ${v.chapter}:${v.verse}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = v.parsed.plainText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 3
                                )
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

@Composable
fun ReadingHistoryDialog(
    history: List<ReadingHistoryEntity>,
    uiLanguage: AppLanguage,
    onSelect: (bookId: Int, chapter: Int, verse: Int) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.History, contentDescription = null)
                    Text(uiLanguage.t("வாசிப்பு வரலாறு", "Reading History"))
                }
                if (history.isNotEmpty()) {
                    IconButton(onClick = onClear) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear history")
                    }
                }
            }
        },
        text = {
            if (history.isEmpty()) {
                Text(uiLanguage.t("வரலாறு இல்லை.", "No reading history yet."))
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(history) { item ->
                        val book = BibleCatalog.getBook(item.bookId)
                        Surface(
                            onClick = {
                                onSelect(item.bookId, item.chapter, item.verse)
                                onDismiss()
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${uiLanguage.t(book.tamilName, book.englishName)} ${item.chapter}:${item.verse}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = item.moduleAbbr,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NoteEditorDialog(
    initialNote: StudyNoteEntity?,
    linkedBookId: Int? = null,
    linkedChapter: Int? = null,
    linkedVerse: Int? = null,
    uiLanguage: AppLanguage,
    onSave: (StudyNoteEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(initialNote?.title ?: "") }
    var body by remember { mutableStateOf(initialNote?.body ?: "") }
    var folder by remember { mutableStateOf(initialNote?.folderName ?: "General") }
    var tags by remember { mutableStateOf(initialNote?.tagsCsv ?: "") }
    var selectedColor by remember { mutableStateOf(initialNote?.colorHex ?: 0xFF6D4AFF) }

    val colorChoices = listOf(0xFF6D4AFF, 0xFF1D5BD6, 0xFF0F8B6D, 0xFFD97706, 0xFFD6456B)
    val bId = initialNote?.bookId ?: linkedBookId
    val ch = initialNote?.chapter ?: linkedChapter
    val vs = initialNote?.verse ?: linkedVerse

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initialNote == null) uiLanguage.t("புதிய குறிப்பு", "New Study Note")
                else uiLanguage.t("குறிப்பைத் திருத்து", "Edit Study Note")
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (bId != null && ch != null && vs != null) {
                    val b = BibleCatalog.getBook(bId)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "📖 ${uiLanguage.t(b.tamilName, b.englishName)} $ch:$vs",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(uiLanguage.t("தலைப்பு", "Title")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text(uiLanguage.t("குறிப்பு (HTML அல்லது உரை)", "Note Body")) },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = folder,
                        onValueChange = { folder = it },
                        label = { Text(uiLanguage.t("கோப்புறை", "Folder")) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = tags,
                        onValueChange = { tags = it },
                        label = { Text(uiLanguage.t("குறிச்சொற்கள்", "Tags")) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    colorChoices.forEach { hex ->
                        Surface(
                            onClick = { selectedColor = hex },
                            shape = CircleShape,
                            color = Color(hex),
                            border = if (selectedColor == hex) {
                                BorderStroke(3.dp, MaterialTheme.colorScheme.onSurface)
                            } else null,
                            modifier = Modifier.size(32.dp)
                        ) {}
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank() || body.isNotBlank()) {
                        onSave(
                            StudyNoteEntity(
                                id = initialNote?.id ?: 0L,
                                title = title.ifBlank { "Untitled Note" },
                                body = body,
                                folderName = folder.ifBlank { "General" },
                                tagsCsv = tags,
                                colorHex = selectedColor,
                                bookId = bId,
                                chapter = ch,
                                verse = vs,
                                createdAt = initialNote?.createdAt ?: System.currentTimeMillis()
                            )
                        )
                        onDismiss()
                    }
                }
            ) {
                Text(uiLanguage.t("சேமி", "Save"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(uiLanguage.t("ரத்து", "Cancel"))
            }
        }
    )
}
