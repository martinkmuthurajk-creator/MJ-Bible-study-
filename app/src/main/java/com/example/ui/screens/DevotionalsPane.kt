package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.FavoriteEntryEntity
import com.example.data.local.InstalledModuleEntity
import com.example.model.AppSettings
import com.example.model.SidebarSection
import com.example.parser.ModuleDevotionalEntry
import com.example.ui.DevotionalUiState
import com.example.ui.components.RichHtmlContent
import com.example.ui.t
import java.text.DateFormatSymbols
import java.util.Calendar
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DevotionalsPane(
    state: DevotionalUiState,
    devotionalModules: List<InstalledModuleEntity>,
    favorites: List<FavoriteEntryEntity>,
    settings: AppSettings,
    onSelectModule: (InstalledModuleEntity) -> Unit,
    onSetDate: (month: Int, day: Int) -> Unit,
    onShiftDay: (deltaDays: Int) -> Unit,
    onToggleFavorite: (ModuleDevotionalEntry, Boolean) -> Unit,
    onCrossRefClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lang = settings.uiLanguage
    val accent = Color(SidebarSection.DEVOTIONALS.accentHex)

    var showCalendarDialog by remember { mutableStateOf(false) }
    var textSizeDelta by remember { mutableFloatStateOf(0f) }
    var mobileTab by remember { mutableIntStateOf(0) } // 0=Reading, 1=Favorites

    val monthName = remember(state.month) {
        DateFormatSymbols().months.getOrNull(state.month - 1).orEmpty()
    }
    val entryKey = state.entry?.let { "DEV:${it.month}-${it.day}:${it.title}" }
    val isFavorite = remember(entryKey, favorites) {
        entryKey != null && favorites.any { it.keyId == entryKey }
    }

    val effectiveFontSize = (settings.fontSizeSp + textSizeDelta).coerceIn(13f, 30f)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Gradient Devotional Header
        Surface(
            shape = RoundedCornerShape(20.dp),
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFF9C2248), accent, Color(0xFFE07A5F))
                        )
                    )
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = lang.t("தினசரி தியானம் (MyBible)", "Daily Devotionals (MyBible)"),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "$monthName ${state.day} • ${state.activeModule?.title ?: lang.t("தியானத் தொகுதி", "Devotional Module")}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = {
                            val now = Calendar.getInstance()
                            onSetDate(now.get(Calendar.MONTH) + 1, now.get(Calendar.DAY_OF_MONTH))
                        },
                        modifier = Modifier.testTag("devotional_today_btn")
                    ) {
                        Icon(Icons.Rounded.Today, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(lang.t("இன்று", "Today"))
                    }
                    FilledTonalButton(
                        onClick = { showCalendarDialog = true },
                        modifier = Modifier.testTag("devotional_calendar_btn")
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(lang.t("நாட்காட்டி", "Date"))
                    }
                }
            }
        }

        // MyBible Devotional Module Switcher + Controls Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(devotionalModules, key = { it.id }) { mod ->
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

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = { textSizeDelta = (textSizeDelta - 2f).coerceAtLeast(-4f) },
                    modifier = Modifier.testTag("devotional_text_smaller")
                ) {
                    Icon(Icons.Rounded.Remove, contentDescription = "Decrease text size")
                }
                Text(
                    text = "${effectiveFontSize.toInt()}sp",
                    style = MaterialTheme.typography.labelLarge
                )
                IconButton(
                    onClick = { textSizeDelta = (textSizeDelta + 2f).coerceAtMost(10f) },
                    modifier = Modifier.testTag("devotional_text_larger")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Increase text size")
                }
            }
        }

        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val isWide = maxWidth >= 680.dp

            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    DevotionalReaderCard(
                        state = state,
                        monthName = monthName,
                        isFavorite = isFavorite,
                        fontSizeSp = effectiveFontSize,
                        accent = accent,
                        lang = lang,
                        onPrevDay = { onShiftDay(-1) },
                        onNextDay = { onShiftDay(1) },
                        onToggleFavorite = { entry -> onToggleFavorite(entry, isFavorite) },
                        onShare = { entry ->
                            val shareText = "${entry.title} ($monthName ${state.day})\n\n${entry.plainPreview}"
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            context.startActivity(Intent.createChooser(intent, "Share Devotion"))
                        },
                        onCrossRefClick = onCrossRefClick,
                        modifier = Modifier.weight(1.45f).fillMaxHeight()
                    )

                    DevotionalFavoritesColumn(
                        favorites = favorites,
                        accent = accent,
                        lang = lang,
                        onSelectFavoriteDate = { sub ->
                            val parts = sub.split("/")
                            val m = parts.getOrNull(0)?.toIntOrNull()
                            val d = parts.getOrNull(1)?.toIntOrNull()
                            if (m != null && d != null) onSetDate(m, d)
                        },
                        modifier = Modifier.weight(0.85f).fillMaxHeight()
                    )
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    TabRow(selectedTabIndex = mobileTab) {
                        Tab(
                            selected = mobileTab == 0,
                            onClick = { mobileTab = 0 },
                            text = { Text(lang.t("இன்றைய தியானம்", "Devotion")) }
                        )
                        Tab(
                            selected = mobileTab == 1,
                            onClick = { mobileTab = 1 },
                            text = { Text("${lang.t("பிடித்தவை", "Favorites")} (${favorites.size})") }
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    if (mobileTab == 0) {
                        DevotionalReaderCard(
                            state = state,
                            monthName = monthName,
                            isFavorite = isFavorite,
                            fontSizeSp = effectiveFontSize,
                            accent = accent,
                            lang = lang,
                            onPrevDay = { onShiftDay(-1) },
                            onNextDay = { onShiftDay(1) },
                            onToggleFavorite = { entry -> onToggleFavorite(entry, isFavorite) },
                            onShare = { entry ->
                                val shareText = "${entry.title} ($monthName ${state.day})\n\n${entry.plainPreview}"
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                }
                                context.startActivity(Intent.createChooser(intent, "Share Devotion"))
                            },
                            onCrossRefClick = onCrossRefClick,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        DevotionalFavoritesColumn(
                            favorites = favorites,
                            accent = accent,
                            lang = lang,
                            onSelectFavoriteDate = { sub ->
                                val parts = sub.split("/")
                                val m = parts.getOrNull(0)?.toIntOrNull()
                                val d = parts.getOrNull(1)?.toIntOrNull()
                                if (m != null && d != null) {
                                    onSetDate(m, d)
                                    mobileTab = 0
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }

    if (showCalendarDialog) {
        val initialMillis = remember(state.month, state.day) {
            Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                set(Calendar.MONTH, state.month - 1)
                set(Calendar.DAY_OF_MONTH, state.day)
            }.timeInMillis
        }
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showCalendarDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                                timeInMillis = millis
                            }
                            onSetDate(cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))
                        }
                        showCalendarDialog = false
                    }
                ) {
                    Text(lang.t("சரி", "Select"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCalendarDialog = false }) {
                    Text(lang.t("ரத்து", "Cancel"))
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun DevotionalReaderCard(
    state: DevotionalUiState,
    monthName: String,
    isFavorite: Boolean,
    fontSizeSp: Float,
    accent: Color,
    lang: com.example.model.AppLanguage,
    onPrevDay: () -> Unit,
    onNextDay: () -> Unit,
    onToggleFavorite: (ModuleDevotionalEntry) -> Unit,
    onShare: (ModuleDevotionalEntry) -> Unit,
    onCrossRefClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onPrevDay,
                    modifier = Modifier.testTag("devotional_prev_day")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null)
                    Text(lang.t("நேற்று", "Prev Day"))
                }

                Text(
                    text = "$monthName ${state.day}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )

                OutlinedButton(
                    onClick = onNextDay,
                    modifier = Modifier.testTag("devotional_next_day")
                ) {
                    Text(lang.t("நாளை", "Next Day"))
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
                }
            }

            if (state.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = accent)
                }
            } else if (state.entry == null) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = lang.t(
                            "MyBible தியானத் தொகுதி (.SQLite3) நிறுவப்படவில்லை அல்லது இந்த நாளுக்கான குறிப்பு இல்லை.",
                            "No MyBible devotional module (.SQLite3) loaded or no entry for this date."
                        ),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                val entry = state.entry
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = entry.title.ifBlank { "$monthName ${state.day}" },
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { onToggleFavorite(entry) },
                            modifier = Modifier.testTag("devotional_favorite_btn")
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "Favorite Devotion",
                                tint = accent
                            )
                        }
                        IconButton(
                            onClick = { onShare(entry) },
                            modifier = Modifier.testTag("devotional_share_btn")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = "Share Devotion")
                        }
                    }

                    RichHtmlContent(
                        html = entry.htmlContent,
                        fontSizeSp = fontSizeSp,
                        onCrossRefClick = onCrossRefClick
                    )
                }
            }
        }
    }
}

@Composable
private fun DevotionalFavoritesColumn(
    favorites: List<FavoriteEntryEntity>,
    accent: Color,
    lang: com.example.model.AppLanguage,
    onSelectFavoriteDate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Favorite, contentDescription = null, tint = accent)
                Text(
                    text = lang.t("பிடித்த தியானங்கள்", "Favorite Devotions"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            if (favorites.isEmpty()) {
                Text(
                    text = lang.t(
                        "பிடித்த தியானங்களை ♥ அழுத்தி சேமிக்கலாம்.",
                        "Tap the heart icon to save devotionals here."
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    items(favorites, key = { it.keyId }) { fav ->
                        Surface(
                            onClick = { onSelectFavoriteDate(fav.subtitle) },
                            shape = RoundedCornerShape(14.dp),
                            color = accent.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = fav.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = accent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = fav.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
