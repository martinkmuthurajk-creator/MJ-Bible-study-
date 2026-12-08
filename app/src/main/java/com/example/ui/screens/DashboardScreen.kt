package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.StudyNoteEntity
import com.example.model.AppSettings
import com.example.model.BibleCatalog
import com.example.model.DailyVerse
import com.example.model.SidebarSection
import com.example.parser.ModuleDevotionalEntry
import com.example.ui.components.shareVerseIntent
import com.example.ui.t
import com.example.ui.theme.LoraFont
import com.example.ui.theme.NotoSerifTamilFont
import com.example.ui.theme.PlayfairDisplayFont

@Composable
fun DashboardScreen(
    dailyVerse: DailyVerse,
    settings: AppSettings,
    todayDevotional: ModuleDevotionalEntry?,
    recentNotes: List<StudyNoteEntity>,
    installedModulesCount: Int,
    onQuickSearch: (String) -> Unit,
    onContinueReading: () -> Unit,
    onOpenDailyVerseChapter: () -> Unit,
    onNavigateSection: (SidebarSection) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lang = settings.uiLanguage
    var quickQuery by remember { mutableStateOf("") }
    val lastBook = BibleCatalog.getBook(settings.lastBookId)

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWideTablet = maxWidth >= 680.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Colorful Gradient Dashboard Banner + Quick Search Bar
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    shadowElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFF0B2358),
                                        Color(0xFF1D5BD6),
                                        Color(0xFF0F8B6D)
                                    )
                                )
                            )
                            .padding(22.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = lang.t("MJ வேதாகம ஆய்வு முகப்பு", "MJ Bible Study Dashboard"),
                                        fontFamily = PlayfairDisplayFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 24.sp,
                                        color = Color.White
                                    )
                                    Text(
                                        text = lang.t(
                                            "முழு ஆஃப்லைன் MyBible & MySword ஆய்வுச் செயலி • $installedModulesCount தொகுதிகள்",
                                            "100% Offline MyBible & MySword Study Suite • $installedModulesCount Modules"
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color(0xFFF3C64F)
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = quickQuery,
                                onValueChange = { quickQuery = it },
                                placeholder = {
                                    Text(
                                        lang.t(
                                            "விரைவு வேதாகமத் தேடல் (எ.கா. தேவன், அன்பு, shepherd)...",
                                            "Quick scripture search (e.g. God, love, shepherd)..."
                                        ),
                                        color = Color.White.copy(alpha = 0.78f)
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Search, contentDescription = null, tint = Color.White)
                                },
                                trailingIcon = {
                                    if (quickQuery.trim().length >= 2) {
                                        FilledTonalButton(
                                            onClick = { onQuickSearch(quickQuery) },
                                            modifier = Modifier.padding(end = 6.dp)
                                        ) {
                                            Text(lang.t("தேடு", "Go"))
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = Color(0xFFF3C64F),
                                    unfocusedBorderColor = Color.White.copy(alpha = 0.45f),
                                    focusedContainerColor = Color.White.copy(alpha = 0.14f),
                                    unfocusedContainerColor = Color.White.copy(alpha = 0.10f)
                                ),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = {
                                        if (quickQuery.trim().length >= 2) onQuickSearch(quickQuery)
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("dashboard_quick_search")
                            )
                        }
                    }
                }
            }

            // Row 1 on Tablet: Verse of the Day + Continue Reading / Devotion
            item {
                if (isWideTablet) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        VerseOfTheDayCard(
                            dailyVerse = dailyVerse,
                            lang = lang,
                            onRead = onOpenDailyVerseChapter,
                            onShare = {
                                shareVerseIntent(
                                    context,
                                    dailyVerse.referenceTa,
                                    dailyVerse.referenceEn,
                                    dailyVerse.tamilText,
                                    dailyVerse.englishText
                                )
                            },
                            modifier = Modifier.weight(1.2f)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            ContinueReadingCard(
                                bookName = lang.t(lastBook.tamilName, lastBook.englishName),
                                chapter = settings.lastChapter,
                                verse = settings.lastVerse,
                                lang = lang,
                                onClick = onContinueReading
                            )
                            TodayDevotionCard(
                                devotional = todayDevotional,
                                lang = lang,
                                onClick = { onNavigateSection(SidebarSection.DEVOTIONALS) }
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        VerseOfTheDayCard(
                            dailyVerse = dailyVerse,
                            lang = lang,
                            onRead = onOpenDailyVerseChapter,
                            onShare = {
                                shareVerseIntent(
                                    context,
                                    dailyVerse.referenceTa,
                                    dailyVerse.referenceEn,
                                    dailyVerse.tamilText,
                                    dailyVerse.englishText
                                )
                            }
                        )
                        ContinueReadingCard(
                            bookName = lang.t(lastBook.tamilName, lastBook.englishName),
                            chapter = settings.lastChapter,
                            verse = settings.lastVerse,
                            lang = lang,
                            onClick = onContinueReading
                        )
                        TodayDevotionCard(
                            devotional = todayDevotional,
                            lang = lang,
                            onClick = { onNavigateSection(SidebarSection.DEVOTIONALS) }
                        )
                    }
                }
            }

            // Recent Notes & Quick Section Launchers
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.EditNote,
                                    contentDescription = null,
                                    tint = Color(SidebarSection.NOTES.accentHex)
                                )
                                Text(
                                    text = lang.t("சமீபத்திய குறிப்புகள்", "Recent Study Notes"),
                                    style = MaterialTheme.typography.titleLarge
                                )
                            }
                            FilledTonalButton(onClick = { onNavigateSection(SidebarSection.NOTES) }) {
                                Text(lang.t("அனைத்தும்", "Open Notes"))
                            }
                        }

                        if (recentNotes.isEmpty()) {
                            Text(
                                text = lang.t(
                                    "இன்னும் குறிப்புகள் இல்லை. வேதாகம வசனத்தை நீண்ட நேரம் அழுத்தி குறிப்பு சேர்க்கலாம்.",
                                    "No notes yet. Long-press any Bible verse to attach a study note."
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                recentNotes.take(if (isWideTablet) 3 else 2).forEach { note ->
                                    Surface(
                                        onClick = { onNavigateSection(SidebarSection.NOTES) },
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = BorderStroke(1.dp, Color(note.colorHex).copy(alpha = 0.45f)),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = note.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = note.body,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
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
    }
}

@Composable
private fun VerseOfTheDayCard(
    dailyVerse: DailyVerse,
    lang: com.example.model.AppLanguage,
    onRead: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_daily_verse_banner),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.1f), Color.Black.copy(alpha = 0.68f))
                            )
                        )
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFFF3C64F),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = Color(0xFF1F1600)
                        )
                        Text(
                            text = lang.t("இன்றைய வசனம்", "Verse of the Day"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1F1600)
                        )
                    }
                }
                Text(
                    text = "${dailyVerse.referenceTa} • ${dailyVerse.referenceEn}",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(14.dp)
                )
            }
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "“${dailyVerse.tamilText}”",
                    fontFamily = NotoSerifTamilFont,
                    fontSize = 16.sp,
                    lineHeight = 25.sp
                )
                Text(
                    text = dailyVerse.englishText,
                    fontFamily = LoraFont,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onRead, modifier = Modifier.weight(1f)) {
                        Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(lang.t("வாசிக்க", "Read Chapter"))
                    }
                    FilledTonalButton(onClick = onShare) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ContinueReadingCard(
    bookName: String,
    chapter: Int,
    verse: Int,
    lang: com.example.model.AppLanguage,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(SidebarSection.BIBLE.accentHex).copy(alpha = 0.12f)
        ),
        border = BorderStroke(1.dp, Color(SidebarSection.BIBLE.accentHex).copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_continue_reading")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(SidebarSection.BIBLE.accentHex)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = Color.White)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = lang.t("தொடர்ந்து படிக்க", "Continue Reading"),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(SidebarSection.BIBLE.accentHex)
                )
                Text(
                    text = "$bookName $chapter:$verse",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null)
        }
    }
}

@Composable
private fun TodayDevotionCard(
    devotional: ModuleDevotionalEntry?,
    lang: com.example.model.AppLanguage,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(SidebarSection.DEVOTIONALS.accentHex).copy(alpha = 0.11f)
        ),
        border = BorderStroke(1.dp, Color(SidebarSection.DEVOTIONALS.accentHex).copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_today_devotion")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(SidebarSection.DEVOTIONALS.accentHex)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Favorite, contentDescription = null, tint = Color.White)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = lang.t("இன்றைய தியானம்", "Today's Devotion"),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(SidebarSection.DEVOTIONALS.accentHex)
                )
                Text(
                    text = devotional?.title?.ifBlank { lang.t("தியானத்தைத் திற", "Open Devotional") }
                        ?: lang.t("தியானப் பகுதியைத் திற", "Open Devotionals"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (devotional != null) {
                    Text(
                        text = devotional.plainPreview,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null)
        }
    }
}
