package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.GoogleDriveModuleFetcher
import com.example.data.local.InstalledModuleEntity
import com.example.model.AppSettings
import com.example.model.SidebarSection
import com.example.parser.ModuleFormat
import com.example.parser.ModuleType
import com.example.ui.DriveSyncUiState
import com.example.ui.FullTamilOvUiState
import com.example.ui.t

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ModulesPane(
    modules: List<InstalledModuleEntity>,
    settings: AppSettings,
    driveSyncState: DriveSyncUiState,
    fullTamilOvState: FullTamilOvUiState,
    onInstallFullTamilOv: () -> Unit,
    onImportUri: (android.net.Uri) -> Unit,
    onScanFolderTree: (android.net.Uri) -> Unit,
    onSyncDriveUrl: (String) -> Unit,
    onResetDriveSync: () -> Unit,
    onSetDefault: (InstalledModuleEntity) -> Unit,
    onDeleteModule: (InstalledModuleEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lang = settings.uiLanguage
    val accent = Color(SidebarSection.MODULES.accentHex)

    var pendingDelete by remember { mutableStateOf<InstalledModuleEntity?>(null) }
    var driveUrlInput by remember { mutableStateOf(GoogleDriveModuleFetcher.DEFAULT_DRIVE_FOLDER_URL) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        uris.forEach { uri -> onImportUri(uri) }
    }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            onScanFolderTree(treeUri)
        }
    }

    val grouped = remember(modules) {
        ModuleType.entries.associateWith { type ->
            modules.filter { it.typeName == type.name }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = lang.t("தொகுதி மேலாளர் (Modules)", "Modules Manager"),
                    style = MaterialTheme.typography.headlineMedium,
                    color = accent
                )
                Text(
                    text = lang.t(
                        "MyBible (.SQLite3) & MySword (.bbl/.cmt/.dct.mybible) + Inbuilt Plants/Objects/Animals",
                        "Auto-detects SQLite schema + Inbuilt Plants, Objects & Animals Dictionaries"
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { filePickerLauncher.launch(arrayOf("*/*")) },
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    modifier = Modifier.testTag("modules_import_files_btn")
                ) {
                    Icon(Icons.Rounded.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(lang.t("கோப்பு சேர்", "Import File(s)"))
                }
                OutlinedButton(
                    onClick = { folderPickerLauncher.launch(null) },
                    modifier = Modifier.testTag("modules_scan_folder_btn")
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(lang.t("கோப்புறை ஸ்கேன்", "Scan Folder"))
                }
            }
        }

        // Complete 66-Book Tamil OV Offline Bible Builder Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF0F8B6D).copy(alpha = 0.09f),
            border = BorderStroke(1.dp, Color(0xFF0F8B6D).copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = Color(0xFF0F8B6D))
                        Column {
                            Text(
                                text = lang.t(
                                    "முழு தமிழ் OV வேதாகமம் (66 புத்தகங்கள் / 1,189 அதிகாரங்கள்)",
                                    "Complete Tamil OV Bible (66 Books / 1,189 Chapters)"
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F8B6D)
                            )
                            Text(
                                text = when (fullTamilOvState) {
                                    FullTamilOvUiState.Checking -> lang.t(
                                        "தொகுதி நிலை சரிபார்க்கப்படுகிறது...",
                                        "Checking offline Tamil OV database..."
                                    )
                                    FullTamilOvUiState.Installed -> lang.t(
                                        "நிறுவப்பட்டது • 66 புத்தகங்களும் முழுமையாக ஆஃப்லைனில் தயார்",
                                        "Installed • Full 66-book offline Tamil OV .SQLite3 ready"
                                    )
                                    FullTamilOvUiState.NotInstalled -> lang.t(
                                        "இப்போது மாதிரி (6 அதிகாரங்கள்) மட்டுமே உள்ளது. முழு 66 புத்தகங்களை நிறுவவும்.",
                                        "Currently on 6-chapter sample. Tap to build full 66-book Tamil OV .SQLite3."
                                    )
                                    is FullTamilOvUiState.Downloading -> lang.t(
                                        "இறக்கம்: ${fullTamilOvState.bookName} (${fullTamilOvState.completedBooks}/${fullTamilOvState.totalBooks})",
                                        "Building offline DB: ${fullTamilOvState.bookName} (${fullTamilOvState.completedBooks}/${fullTamilOvState.totalBooks})"
                                    )
                                    is FullTamilOvUiState.Error -> fullTamilOvState.message
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (fullTamilOvState is FullTamilOvUiState.Error) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }

                    if (fullTamilOvState is FullTamilOvUiState.NotInstalled || fullTamilOvState is FullTamilOvUiState.Error) {
                        Button(
                            onClick = onInstallFullTamilOv,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F8B6D)),
                            modifier = Modifier.testTag("modules_install_full_tamil_ov_btn")
                        ) {
                            Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(lang.t("66 புத்தகங்கள் நிறுவு", "Install 66 Books"))
                        }
                    } else if (fullTamilOvState is FullTamilOvUiState.Installed) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFF0F8B6D)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                Text(
                                    text = lang.t("தயார்", "Ready"),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                if (fullTamilOvState is FullTamilOvUiState.Downloading) {
                    val progress = (fullTamilOvState.completedBooks.toFloat() / fullTamilOvState.totalBooks.coerceAtLeast(1)).coerceIn(0f, 1f)
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth(),
                        color = Color(0xFF0F8B6D)
                    )
                }
            }
        }

        // Google Drive Folder Import & Download Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, Color(0xFF1A73E8).copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.CloudDownload, contentDescription = null, tint = Color(0xFF1A73E8))
                    Text(
                        text = lang.t(
                            "Google Drive தொகுதிகள் இறக்கம் (.SQLite3 / .mybible / .zip / Fonts)",
                            "Google Drive Folder Import (.SQLite3 / .mybible / .zip / Fonts)"
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1A73E8)
                    )
                }

                OutlinedTextField(
                    value = driveUrlInput,
                    onValueChange = { driveUrlInput = it },
                    singleLine = true,
                    label = { Text(lang.t("Drive கோப்புறை / கோப்பு இணைப்பு", "Drive Folder / File Link")) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("drive_folder_url_input")
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AssistChip(
                        onClick = { driveUrlInput = GoogleDriveModuleFetcher.DEFAULT_DRIVE_FOLDER_URL },
                        label = { Text(lang.t("Drive கோப்புறை (Tamil OV / Dicts)", "Drive Folder (1mfpWbc...)")) }
                    )
                    AssistChip(
                        onClick = {
                            driveUrlInput = "https://drive.google.com/file/d/1TwKA6J2wUTnJFbdsNnQ88K1YDX0W3rWb/view?usp=drivesdk"
                        },
                        label = { Text(lang.t("MySword தொகுதி இணைப்பு (1TwKA6...)", "MySword File Link (1TwKA6...)")) }
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onSyncDriveUrl(driveUrlInput) },
                        enabled = driveUrlInput.isNotBlank() && driveSyncState !is DriveSyncUiState.Fetching,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1A73E8)),
                        modifier = Modifier.testTag("drive_sync_fetch_btn")
                    ) {
                        Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(lang.t("Drive-இல் இருந்து சேர்", "Fetch & Import"))
                    }

                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(driveUrlInput.trim())))
                            }
                        },
                        modifier = Modifier.testTag("drive_open_browser_btn")
                    ) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(lang.t("Drive திற", "Open Drive Folder"))
                    }
                }

                when (driveSyncState) {
                    DriveSyncUiState.Idle -> Unit
                    is DriveSyncUiState.Fetching -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Text(driveSyncState.statusText, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    is DriveSyncUiState.Success -> {
                        Text(
                            text = lang.t(
                                "வெற்றி! ${driveSyncState.importedNames.size} கோப்பு(கள்) சேர்க்கப்பட்டன: ${driveSyncState.importedNames.joinToString(", ")}",
                                "Imported ${driveSyncState.importedNames.size} module(s): ${driveSyncState.importedNames.joinToString(", ")}"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF16A34A),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    is DriveSyncUiState.AuthOrBrowserRequired -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = lang.t(
                                    "இந்த Drive கோப்புறைக்கு Google அனுமதி தேவைப்படலாம். 'Drive திற' அழுத்தி கோப்புகளைப் பதிவிறக்கி 'கோப்பு சேர்' மூலம் தேர்ந்தெடுக்கவும்.",
                                    "Folder may require sign-in or manual download. Tap 'Open Drive Folder' to download files, then use 'Import File(s)'."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onResetDriveSync) {
                                Text(lang.t("சரி", "OK"))
                            }
                        }
                    }
                    is DriveSyncUiState.Error -> {
                        Text(
                            text = driveSyncState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }

        // Format Compatibility Hint Banner
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = accent.copy(alpha = 0.10f),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Rounded.Info, contentDescription = null, tint = accent)
                Text(
                    text = lang.t(
                        "MyBible (.SQLite3): Bible, Commentary, Dictionary, Devotionals • MySword (.mybible): Bible, Commentary, Dictionary மட்டும்.",
                        "MyBible (.SQLite3): Bible, Commentary, Dictionary & Devotionals • MySword (.mybible): Bible, Commentary & Dictionary only."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ModuleType.entries.forEach { type ->
                val list = grouped[type].orEmpty()
                item(key = "header_${type.name}") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        val badgeColor = when (type) {
                            ModuleType.BIBLE -> Color(SidebarSection.BIBLE.accentHex)
                            ModuleType.COMMENTARY -> Color(SidebarSection.COMMENTARY.accentHex)
                            ModuleType.DICTIONARY -> Color(SidebarSection.DICTIONARY.accentHex)
                            ModuleType.DEVOTIONAL -> Color(SidebarSection.DEVOTIONALS.accentHex)
                            ModuleType.CROSS_REFERENCE -> Color(0xFF0284C7)
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = badgeColor
                        ) {
                            Text(
                                text = lang.t(type.labelTa, type.labelEn),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = "(${list.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (list.isEmpty()) {
                    item(key = "empty_${type.name}") {
                        Text(
                            text = lang.t("இந்த வகையில் தொகுதிகள் இல்லை.", "No modules installed in this category."),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 6.dp)
                        )
                    }
                } else {
                    items(list, key = { it.id }) { mod ->
                        val fmtLabel = runCatching { ModuleFormat.valueOf(mod.formatName).label }
                            .getOrDefault(mod.formatName)
                        val formattedSize = Formatter.formatShortFileSize(context, mod.fileSizeBytes)

                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(
                                1.dp,
                                if (mod.isDefault) accent.copy(alpha = 0.6f)
                                else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = mod.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = accent.copy(alpha = 0.14f)
                                        ) {
                                            Text(
                                                text = mod.abbreviation,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = accent,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        if (mod.isDefault) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = Color(0xFF0F8B6D).copy(alpha = 0.16f)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.CheckCircle,
                                                        contentDescription = null,
                                                        tint = Color(0xFF0F8B6D),
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                    Text(
                                                        text = lang.t("இயல்புநிலை", "Default"),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = Color(0xFF0F8B6D),
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Text(
                                        text = "$fmtLabel  •  ${mod.language.uppercase()}  •  $formattedSize" +
                                            if (mod.hasStrongs) "  •  Strong's" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (mod.description.isNotBlank()) {
                                        Text(
                                            text = mod.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (!mod.isDefault) {
                                        OutlinedButton(onClick = { onSetDefault(mod) }) {
                                            Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(lang.t("முதன்மை", "Set Default"))
                                        }
                                    }
                                    IconButton(onClick = { pendingDelete = mod }) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete Module",
                                            tint = MaterialTheme.colorScheme.error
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

    val modToDelete = pendingDelete
    if (modToDelete != null) {
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(lang.t("தொகுதியை நீக்கவா?", "Remove Module?")) },
            text = {
                Text(
                    lang.t(
                        "‘${modToDelete.title}’ தொகுதியை நீக்க விரும்புகிறீர்களா?",
                        "Delete '${modToDelete.title}' (${modToDelete.fileName}) from installed modules?"
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteModule(modToDelete)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(lang.t("நீக்கு", "Delete"))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(lang.t("ரத்து", "Cancel"))
                }
            }
        )
    }
}
