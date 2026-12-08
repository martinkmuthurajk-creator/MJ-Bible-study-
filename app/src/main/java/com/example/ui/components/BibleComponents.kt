package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatUnderlined
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.VerseHighlightEntity
import com.example.data.local.WordAnnotationEntity
import com.example.model.BibleBook
import com.example.model.BibleCatalog
import com.example.model.DailyVerse
import com.example.model.HighlightColor
import com.example.model.Testament
import com.example.model.TextColorChoice
import com.example.model.VerseItem
import com.example.ui.theme.LoraFont
import com.example.ui.theme.NotoSerifTamilFont

fun tokenizeVerseWords(text: String): List<String> =
    text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }

fun copyVerseToClipboard(
    context: Context,
    book: BibleBook,
    chapter: Int,
    verseItem: VerseItem
) {
    val text = buildString {
        append("${book.tamilName} (${book.englishName}) $chapter:${verseItem.verse}\n")
        if (verseItem.tamilText.isNotBlank()) append("${verseItem.tamilText}\n")
        if (verseItem.englishText.isNotBlank()) append(verseItem.englishText)
    }.trim()
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("Bible Verse", text))
}

fun shareVerseIntent(
    context: Context,
    referenceTamil: String,
    referenceEnglish: String,
    tamilText: String,
    englishText: String
) {
    val body = buildString {
        append("📖 $referenceTamil ($referenceEnglish)\n\n")
        if (tamilText.isNotBlank()) append("$tamilText\n\n")
        if (englishText.isNotBlank()) append("\"$englishText\"")
    }.trim()
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, body)
    }
    context.startActivity(Intent.createChooser(intent, "Share Verse"))
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VerseActionBottomSheet(
    book: BibleBook,
    chapter: Int,
    verseItem: VerseItem,
    verseStyle: VerseHighlightEntity? = null,
    wordAnnotations: List<WordAnnotationEntity> = emptyList(),
    onToggleBookmark: () -> Unit,
    onSelectHighlight: (HighlightColor) -> Unit,
    onToggleVerseUnderline: () -> Unit = {},
    onToggleVerseItalic: () -> Unit = {},
    onSetVerseTextColor: (Long) -> Unit = {},
    onToggleVerseTextBox: () -> Unit = {},
    onSetWordHighlight: (wordIndex: Int, wordText: String, HighlightColor) -> Unit = { _, _, _ -> },
    onToggleWordUnderline: (wordIndex: Int, wordText: String) -> Unit = { _, _ -> },
    onToggleWordItalic: (wordIndex: Int, wordText: String) -> Unit = { _, _ -> },
    onSetWordTextColor: (wordIndex: Int, wordText: String, colorHex: Long) -> Unit = { _, _, _ -> },
    onToggleWordTextBox: (wordIndex: Int, wordText: String) -> Unit = { _, _ -> },
    onSaveWordNote: (wordIndex: Int, wordText: String, note: String) -> Unit = { _, _, _ -> },
    onCopyWord: (wordText: String) -> Unit = {},
    onShareWord: (wordText: String) -> Unit = {},
    onCompare: (focusWord: String?) -> Unit = {},
    onAddNote: (() -> Unit)? = null,
    onOpenCommentary: (() -> Unit)? = null,
    onSpeakFromHere: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    // 0 = 1. Word, 1 = 2. Whole Verse
    var selectedScopeTab by remember { mutableIntStateOf(1) }
    val primaryText = verseItem.tamilText.ifBlank { verseItem.englishText }
    val wordTokens = remember(primaryText) { tokenizeVerseWords(primaryText) }
    var selectedWordIndex by remember(verseItem.verse, wordTokens) { mutableIntStateOf(0) }
    var editingWordNoteFor by remember { mutableStateOf<Pair<Int, String>?>(null) }

    val annMap = remember(wordAnnotations) { wordAnnotations.associateBy { it.wordIndex } }
    val currentWordText = wordTokens.getOrElse(selectedWordIndex) { "" }
    val currentWordAnn = annMap[selectedWordIndex]

    val activeHighlight = if (selectedScopeTab == 0) {
        currentWordAnn?.highlightColorName?.let {
            runCatching { HighlightColor.valueOf(it) }.getOrDefault(HighlightColor.NONE)
        } ?: HighlightColor.NONE
    } else {
        verseItem.highlightColor
    }
    val activeUnderline = if (selectedScopeTab == 0) {
        currentWordAnn?.isUnderlined ?: false
    } else {
        verseStyle?.isUnderlined ?: false
    }
    val activeItalic = if (selectedScopeTab == 0) {
        currentWordAnn?.isItalic ?: false
    } else {
        verseStyle?.isItalic ?: false
    }
    val activeTextColor = if (selectedScopeTab == 0) {
        currentWordAnn?.textColorHex ?: 0L
    } else {
        verseStyle?.textColorHex ?: 0L
    }
    val activeTextBox = if (selectedScopeTab == 0) {
        currentWordAnn?.hasTextBox ?: false
    } else {
        verseStyle?.hasTextBox ?: false
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${book.tamilName} $chapter:${verseItem.verse}",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${book.englishName} $chapter:${verseItem.verse}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            // 1. Word | 2. Whole Verse Switcher
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    selected = selectedScopeTab == 0,
                    onClick = { selectedScopeTab = 0 },
                    modifier = Modifier.testTag("scope_tab_word")
                ) {
                    Text("1. தனி வார்த்தை (Word)")
                }
                SegmentedButton(
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    selected = selectedScopeTab == 1,
                    onClick = { selectedScopeTab = 1 },
                    modifier = Modifier.testTag("scope_tab_whole_verse")
                ) {
                    Text("2. முழு வசனம் (Whole Verse)")
                }
            }

            if (selectedScopeTab == 0) {
                // Interactive word picker for "1. Word"
                Text(
                    text = "வார்த்தையைத் தொட்டுத் தேர்ந்தெடுக்கவும்:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    wordTokens.forEachIndexed { idx, w ->
                        val isSel = idx == selectedWordIndex
                        val wAnn = annMap[idx]
                        val wHl = wAnn?.highlightColorName?.let {
                            runCatching { HighlightColor.valueOf(it) }.getOrDefault(HighlightColor.NONE)
                        } ?: HighlightColor.NONE
                        Surface(
                            onClick = { selectedWordIndex = idx },
                            shape = RoundedCornerShape(10.dp),
                            color = when {
                                isSel -> MaterialTheme.colorScheme.primary
                                wHl != HighlightColor.NONE -> Color(wHl.hex).copy(alpha = 0.85f)
                                else -> MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            border = when {
                                isSel -> BorderStroke(2.dp, MaterialTheme.colorScheme.onSurface)
                                wAnn?.hasTextBox == true -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                                else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            },
                            modifier = Modifier.testTag("word_chip_$idx")
                        ) {
                            Text(
                                text = w + if (wAnn?.noteText?.isNotBlank() == true) " 📝" else "",
                                color = when {
                                    isSel -> MaterialTheme.colorScheme.onPrimary
                                    (wAnn?.textColorHex ?: 0L) != 0L -> Color(wAnn!!.textColorHex)
                                    else -> MaterialTheme.colorScheme.onSurface
                                },
                                fontStyle = if (wAnn?.isItalic == true) FontStyle.Italic else FontStyle.Normal,
                                textDecoration = if (wAnn?.isUnderlined == true) TextDecoration.Underline else TextDecoration.None,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = primaryText,
                    fontFamily = NotoSerifTamilFont,
                    fontSize = 15.sp,
                    lineHeight = 23.sp,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // a. Highlights
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "a. வண்ணக் குறிப்பு • Highlights",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HighlightColor.entries.forEach { colorOption ->
                        val isSelected = activeHighlight == colorOption
                        val swatchColor = if (colorOption == HighlightColor.NONE) {
                            MaterialTheme.colorScheme.surfaceVariant
                        } else {
                            Color(colorOption.hex).copy(alpha = 0.85f)
                        }
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    shape = CircleShape
                                )
                                .clickable {
                                    if (selectedScopeTab == 0 && currentWordText.isNotEmpty()) {
                                        onSetWordHighlight(selectedWordIndex, currentWordText, colorOption)
                                    } else {
                                        onSelectHighlight(colorOption)
                                    }
                                }
                                .testTag("highlight_${colorOption.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (colorOption == HighlightColor.NONE) {
                                Icon(Icons.Rounded.Close, contentDescription = colorOption.labelTa, modifier = Modifier.size(16.dp))
                            } else if (isSelected) {
                                Icon(Icons.Rounded.Check, contentDescription = colorOption.labelTa, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            // b. Underline | c. Italic | e. Text Box
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = activeUnderline,
                    onClick = {
                        if (selectedScopeTab == 0 && currentWordText.isNotEmpty()) {
                            onToggleWordUnderline(selectedWordIndex, currentWordText)
                        } else {
                            onToggleVerseUnderline()
                        }
                    },
                    leadingIcon = { Icon(Icons.Rounded.FormatUnderlined, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    label = { Text("b. Underline") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = Color.White,
                        selectedLeadingIconColor = Color.White
                    ),
                    modifier = Modifier.weight(1f).testTag("opt_underline")
                )
                FilterChip(
                    selected = activeItalic,
                    onClick = {
                        if (selectedScopeTab == 0 && currentWordText.isNotEmpty()) {
                            onToggleWordItalic(selectedWordIndex, currentWordText)
                        } else {
                            onToggleVerseItalic()
                        }
                    },
                    leadingIcon = { Icon(Icons.Rounded.FormatItalic, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    label = { Text("c. Italic") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = Color.White,
                        selectedLeadingIconColor = Color.White
                    ),
                    modifier = Modifier.weight(1f).testTag("opt_italic")
                )
                FilterChip(
                    selected = activeTextBox,
                    onClick = {
                        if (selectedScopeTab == 0 && currentWordText.isNotEmpty()) {
                            onToggleWordTextBox(selectedWordIndex, currentWordText)
                        } else {
                            onToggleVerseTextBox()
                        }
                    },
                    leadingIcon = { Icon(Icons.Rounded.CropSquare, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    label = { Text("e. Text Box") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = Color.White,
                        selectedLeadingIconColor = Color.White
                    ),
                    modifier = Modifier.weight(1f).testTag("opt_textbox")
                )
            }

            // d. Text Colour
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "d. எழுத்து நிறம் • Text Colour",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextColorChoice.entries.forEach { tc ->
                        val isSel = activeTextColor == tc.hex
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(
                                    if (tc == TextColorChoice.DEFAULT) MaterialTheme.colorScheme.surfaceVariant
                                    else Color(tc.hex)
                                )
                                .border(
                                    width = if (isSel) 2.5.dp else 1.dp,
                                    color = if (isSel) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
                                    shape = CircleShape
                                )
                                .clickable {
                                    if (selectedScopeTab == 0 && currentWordText.isNotEmpty()) {
                                        onSetWordTextColor(selectedWordIndex, currentWordText, tc.hex)
                                    } else {
                                        onSetVerseTextColor(tc.hex)
                                    }
                                }
                                .testTag("text_color_${tc.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (tc == TextColorChoice.DEFAULT) {
                                Text("A", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            } else if (isSel) {
                                Icon(Icons.Rounded.Check, contentDescription = tc.labelEn, tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // f. Notes | g. Copy | h. Share | i. Compare + Bookmark/Commentary/Listen
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (selectedScopeTab == 0 && currentWordText.isNotEmpty()) {
                            editingWordNoteFor = selectedWordIndex to currentWordText
                        } else {
                            onAddNote?.invoke()
                        }
                    },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("opt_notes")
                ) {
                    Icon(Icons.Rounded.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("f. Notes")
                }

                OutlinedButton(
                    onClick = {
                        if (selectedScopeTab == 0 && currentWordText.isNotEmpty()) {
                            onCopyWord(currentWordText)
                        } else {
                            onCopy()
                        }
                    },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("opt_copy")
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("g. Copy")
                }

                OutlinedButton(
                    onClick = {
                        if (selectedScopeTab == 0 && currentWordText.isNotEmpty()) {
                            onShareWord(currentWordText)
                        } else {
                            onShare()
                        }
                    },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("opt_share")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("h. Share")
                }

                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onCompare(if (selectedScopeTab == 0 && currentWordText.isNotEmpty()) currentWordText else null)
                    },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("opt_compare")
                ) {
                    Icon(Icons.Rounded.CompareArrows, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("i. Compare")
                }

                Button(
                    onClick = onToggleBookmark,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("verse_bookmark_button")
                ) {
                    Icon(
                        imageVector = if (verseItem.isBookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (verseItem.isBookmarked) "Bookmarked" else "Bookmark")
                }

                if (onOpenCommentary != null) {
                    OutlinedButton(
                        onClick = onOpenCommentary,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("verse_commentary_button")
                    ) {
                        Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("விளக்கவுரை • Cmt")
                    }
                }

                OutlinedButton(
                    onClick = onSpeakFromHere,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("verse_listen_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.listen_chapter))
                }
            }
        }
    }

    val wordToNote = editingWordNoteFor
    if (wordToNote != null) {
        val (wIdx, wText) = wordToNote
        var noteBody by remember(wIdx, wText) {
            mutableStateOf(annMap[wIdx]?.noteText.orEmpty())
        }
        AlertDialog(
            onDismissRequest = { editingWordNoteFor = null },
            title = { Text("வார்த்தை குறிப்பு • \"$wText\"") },
            text = {
                OutlinedTextField(
                    value = noteBody,
                    onValueChange = { noteBody = it },
                    label = { Text("குறிப்பு எழுதுக • Note for this word") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveWordNote(wIdx, wText, noteBody)
                        editingWordNoteFor = null
                    }
                ) {
                    Text("சேமி • Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingWordNoteFor = null }) {
                    Text("ரத்து • Cancel")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookPickerBottomSheet(
    currentBookId: Int,
    onSelectBook: (BibleBook) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    var testamentFilter by remember { mutableStateOf<Testament?>(null) }

    val books = remember(query, testamentFilter) {
        BibleCatalog.books.filter { book ->
            val matchesTestament = testamentFilter == null || book.testament == testamentFilter
            val q = query.trim()
            val matchesQuery = q.isEmpty() ||
                book.tamilName.contains(q, ignoreCase = true) ||
                book.englishName.contains(q, ignoreCase = true)
            matchesTestament && matchesQuery
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "புத்தகம் தேர்வு செய்க • Select Book",
                    style = MaterialTheme.typography.titleLarge
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(stringResource(R.string.search_books_hint)) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("picker_book_search")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = testamentFilter == null,
                    onClick = { testamentFilter = null },
                    label = { Text("அனைத்தும் (66)") }
                )
                FilterChip(
                    selected = testamentFilter == Testament.OLD,
                    onClick = { testamentFilter = Testament.OLD },
                    label = { Text("பழைய (39)") }
                )
                FilterChip(
                    selected = testamentFilter == Testament.NEW,
                    onClick = { testamentFilter = Testament.NEW },
                    label = { Text("புதிய (27)") }
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(books, key = { it.id }) { book ->
                    val isSelected = book.id == currentBookId
                    Surface(
                        onClick = {
                            onSelectBook(book)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("picker_book_${book.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = book.tamilName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                                Text(
                                    text = book.englishName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "${book.chaptersCount} அதி.",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChapterPickerBottomSheet(
    currentBook: BibleBook,
    currentChapter: Int,
    onSelectChapter: (Int) -> Unit,
    onOpenAllBooks: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = currentBook.tamilName,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "${currentBook.englishName} • ${currentBook.chaptersCount} அதிகாரங்கள்",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenAllBooks()
                    },
                    modifier = Modifier.testTag("change_book_button")
                ) {
                    Text("புத்தகம் மாற்று")
                }
            }

            val chapters = (1..currentBook.chaptersCount).toList()
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 54.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(chapters) { chap ->
                    val isCurrent = chap == currentChapter
                    Surface(
                        onClick = {
                            onSelectChapter(chap)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isCurrent) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("picker_chapter_$chap")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = chap.toString(),
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isCurrent) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VersePickerBottomSheet(
    book: BibleBook,
    chapter: Int,
    verseCount: Int,
    selectedVerse: Int,
    onSelectVerse: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${book.tamilName} $chapter — வசனம்",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "Jump to verse (1–$verseCount)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            val verseNums = (1..verseCount.coerceAtLeast(1)).toList()
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 54.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 300.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(verseNums) { v ->
                    val isCurrent = v == selectedVerse
                    Surface(
                        onClick = {
                            onSelectVerse(v)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isCurrent) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("picker_verse_$v")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = v.toString(),
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isCurrent) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyVerseBottomSheet(
    dailyVerse: DailyVerse,
    onReadChapter: () -> Unit,
    onShare: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.daily_verse_badge),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            Image(
                painter = painterResource(id = R.drawable.img_daily_verse_banner),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(16.dp))
            )

            Text(
                text = "${dailyVerse.referenceTa} • ${dailyVerse.referenceEn}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "“${dailyVerse.tamilText}”",
                fontFamily = NotoSerifTamilFont,
                fontSize = 17.sp,
                lineHeight = 27.sp
            )
            Text(
                text = dailyVerse.englishText,
                fontFamily = LoraFont,
                fontSize = 14.sp,
                lineHeight = 22.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        onDismiss()
                        onReadChapter()
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.read_chapter))
                }
                OutlinedButton(onClick = onShare) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.share_verse))
                }
            }
        }
    }
}
