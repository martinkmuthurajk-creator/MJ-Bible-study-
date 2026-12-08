package com.example.model

enum class AppLanguage(val label: String) {
    TAMIL("தமிழ்"),
    ENGLISH("English")
}

enum class AppThemeMode(val labelTa: String, val labelEn: String) {
    LIGHT("பகல் (Light)", "Light"),
    DARK("இரவு (Dark)", "Dark"),
    SEPIA("பழைய ஏடு (Sepia)", "Sepia")
}

enum class AccentPalette(val labelTa: String, val labelEn: String, val primaryHex: Long) {
    ROYAL("நீலம்", "Royal Blue", 0xFF1D5BD6),
    EMERALD("மரகதம்", "Emerald", 0xFF0F8B6D),
    SUNSET("பொன்னிறம்", "Sunset Gold", 0xFFD97706),
    AMETHYST("ஊதா", "Amethyst", 0xFF6D4AFF)
}

enum class ScriptureFont(val labelTa: String, val labelEn: String) {
    NOTO_SERIF_TAMIL("நோட்டோ செரிஃப் தமிழ்", "Noto Serif Tamil"),
    NOTO_SANS_TAMIL("நோட்டோ சான்ஸ் தமிழ்", "Noto Sans Tamil"),
    LORA("லோரா செரிஃப்", "Lora Serif"),
    PLAYFAIR("பிளேஃபேர்", "Playfair Display")
}

enum class HighlightColor(val hex: Long, val solidHex: Long, val labelTa: String, val labelEn: String) {
    NONE(0x00000000, 0xFFCBD5E1, "நீக்கு", "None"),
    GOLD(0x45FBBF24, 0xFFF59E0B, "பொன்", "Gold"),
    OLIVE(0x4534D399, 0xFF10B981, "பச்சை", "Green"),
    ROSE(0x45FB7185, 0xFFF43F5E, "ரோஸ்", "Rose"),
    SKY(0x4560A5FA, 0xFF3B82F6, "நீலம்", "Blue"),
    VIOLET(0x45A78BFA, 0xFF8B5CF6, "ஊதா", "Violet")
}

enum class TextColorChoice(val hex: Long, val labelTa: String, val labelEn: String) {
    DEFAULT(0L, "இயல்பு", "Default"),
    ROYAL_BLUE(0xFF1D5BD6, "நீலம்", "Blue"),
    CRIMSON(0xFFC23B2B, "சிவப்பு", "Red"),
    EMERALD(0xFF0F8B6D, "பச்சை", "Green"),
    AMBER(0xFFB45309, "பழுப்பு", "Amber"),
    VIOLET(0xFF6D4AFF, "ஊதா", "Purple"),
    TEAL(0xFF0E7490, "டீல்", "Teal")
}

data class CustomFontItem(
    val id: String,
    val name: String,
    val filePath: String
)

enum class SidebarSection(
    val accentHex: Long,
    val titleTa: String,
    val titleEn: String
) {
    BIBLE(0xFF1D5BD6, "வேதாகமம்", "Bible"),
    COMMENTARY(0xFF0F8B6D, "விளக்கவுரை", "Commentary"),
    DICTIONARY(0xFFD48806, "அகராதி", "Dictionary"),
    DEVOTIONALS(0xFFD6456B, "தியானம்", "Devotionals"),
    NOTES(0xFF6D4AFF, "என் குறிப்புகள்", "My Notes"),
    MODULES(0xFF00838F, "தொகுதிகள்", "Modules"),
    SETTINGS(0xFF455A64, "அமைப்புகள்", "Settings")
}

data class AppSettings(
    val uiLanguage: AppLanguage = AppLanguage.TAMIL,
    val themeMode: AppThemeMode = AppThemeMode.LIGHT,
    val accentPalette: AccentPalette = AccentPalette.ROYAL,
    val scriptureFont: ScriptureFont = ScriptureFont.NOTO_SERIF_TAMIL,
    val customFontPath: String? = null,
    val customFonts: List<CustomFontItem> = emptyList(),
    val fontSizeSp: Float = 18f,
    val lineSpacing: Float = 1.6f,
    val showVerseNumbers: Boolean = true,
    val redLetterWords: Boolean = true,
    val keepScreenOn: Boolean = false,
    val lastBookId: Int = 1,
    val lastChapter: Int = 1,
    val lastVerse: Int = 1,
    val parallelModuleIds: List<String> = emptyList()
)

data class DailyVerse(
    val bookId: Int,
    val chapter: Int,
    val verse: Int,
    val tamilText: String,
    val englishText: String
) {
    val book: BibleBook get() = BibleCatalog.getBook(bookId)
    val referenceTa: String get() = "${book.tamilName} $chapter:$verse"
    val referenceEn: String get() = "${book.englishName} $chapter:$verse"
}

data class VerseItem(
    val bookId: Int,
    val chapter: Int,
    val verse: Int,
    val tamilText: String,
    val englishText: String,
    val isBookmarked: Boolean = false,
    val highlightColor: HighlightColor = HighlightColor.NONE
)

