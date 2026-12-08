package com.example.data

import com.example.model.BibleCatalog
import java.util.Locale

enum class NatureCategory(val titleTa: String, val titleEn: String, val badgeHex: Long) {
    PLANT("தாவரங்கள்", "Plants", 0xFF16A34A),
    OBJECT("பொருட்கள்", "Objects", 0xFFD97706),
    ANIMAL("விலங்குகள்", "Animals", 0xFF9333EA)
}

data class VerseRef(
    val bookId: Int,
    val chapter: Int,
    val verse: Int
) {
    fun format(isTamil: Boolean): String {
        val b = BibleCatalog.getBook(bookId)
        return "${if (isTamil) b.tamilName else b.englishName} $chapter:$verse"
    }
}

data class NatureEntry(
    val id: String,
    val category: NatureCategory,
    val nameTa: String,
    val nameEn: String,
    val originalTerm: String,
    val descriptionTa: String,
    val descriptionEn: String,
    val keywords: List<String>,
    val references: List<VerseRef>
)

data class VerseNatureMatches(
    val plants: List<NatureEntry>,
    val objects: List<NatureEntry>,
    val animals: List<NatureEntry>
)

data class CrossRefItem(
    val targetBookId: Int,
    val targetChapter: Int,
    val targetVerse: Int,
    val previewTa: String,
    val previewEn: String,
    val note: String = ""
)

data class BiblePlace(
    val id: String,
    val nameTa: String,
    val nameEn: String,
    val regionTa: String,
    val regionEn: String,
    val coordinatesLabel: String,
    val mapX: Float, // normalized 0..1 West->East on Biblical Levant & Mediterranean map
    val mapY: Float, // normalized 0..1 North->South
    val descriptionTa: String,
    val descriptionEn: String,
    val keywords: List<String>,
    val keyRefs: List<VerseRef>
)

object BibleEnrichmentCatalog {

    val natureEntries: List<NatureEntry> = listOf(
        // PLANTS (தாவரங்கள்)
        NatureEntry(
            id = "plant_olive",
            category = NatureCategory.PLANT,
            nameTa = "ஒலிவ மரம்",
            nameEn = "Olive Tree",
            originalTerm = "Zayit (זַיִת) / Elaia (ἐλαία)",
            descriptionTa = "சமாதானம், அபிஷேகம் மற்றும் ஆவிக்குரிய செழிப்பின் அடையாளம். இதன் பழத்திலிருந்து பரிசுத்த எண்ணெய் எடுக்கப்பட்டது.",
            descriptionEn = "Symbol of peace, anointing, and covenant blessing in Israel; pressed for lampstand and anointing oil.",
            keywords = listOf("olive", "olivet", "gethsemane", "ஒலிவ", "கெத்செமனே"),
            references = listOf(VerseRef(1, 8, 11), VerseRef(19, 52, 8), VerseRef(45, 11, 17))
        ),
        NatureEntry(
            id = "plant_fig",
            category = NatureCategory.PLANT,
            nameTa = "அத்திமரம்",
            nameEn = "Fig Tree",
            originalTerm = "Te'enah (תְּאֵנָה) / Syke (συκῆ)",
            descriptionTa = "இஸ்ரவேலின் சமாதானத்தையும் ஆவிக்குரிய கனியையும் குறிக்கும் முக்கிய பழமரம்.",
            descriptionEn = "A staple fruit tree in Judea and Galilee symbolizing Israel's fruitfulness, peace, and prosperity.",
            keywords = listOf("fig", "sycamore", "sycomore", "அத்தி", "காட்டத்தி"),
            references = listOf(VerseRef(1, 3, 7), VerseRef(40, 24, 32), VerseRef(43, 1, 48))
        ),
        NatureEntry(
            id = "plant_grass_herb",
            category = NatureCategory.PLANT,
            nameTa = "பசும்புல், பூண்டு & விருட்சம்",
            nameEn = "Green Pasture, Herbs & Trees",
            originalTerm = "Deshe (דֶּשֶׁא) / Etz (עֵץ)",
            descriptionTa = "சிருஷ்டிப்பின் மூன்றாம் நாளில் தேவன் பூமியிலே முளைப்பித்த புல், பூண்டு, கனி தரும் விருட்சங்கள்.",
            descriptionEn = "Lush vegetation, seed-bearing herbs, and fruit trees created by God on Day 3 and recalled in Psalm 23 pastures.",
            keywords = listOf("grass", "herb", "tree", "fruit", "seed", "pasture", "green", "புல்", "பூண்டு", "விருட்ச", "மரம்", "கனி", "விதை", "புல்லுள்ள"),
            references = listOf(VerseRef(1, 1, 11), VerseRef(1, 1, 12), VerseRef(19, 23, 2))
        ),
        NatureEntry(
            id = "plant_vine",
            category = NatureCategory.PLANT,
            nameTa = "திராட்சச்செடி",
            nameEn = "Grapevine & Vineyard",
            originalTerm = "Gefen (גֶּפֶן) / Ampelos (ἄμπελος)",
            descriptionTa = "கிறிஸ்துவோடுள்ள ஐக்கியத்தைக் காட்டும் மெய் திராட்சச்செடி (யோவான் 15:1).",
            descriptionEn = "Richly cultivated across Judea; Jesus declared 'I am the true vine' to picture abiding fellowship.",
            keywords = listOf("vine", "grape", "vineyard", "cluster", "wine", "திராட்ச"),
            references = listOf(VerseRef(43, 15, 1), VerseRef(19, 80, 8), VerseRef(23, 5, 1))
        ),
        NatureEntry(
            id = "plant_mustard",
            category = NatureCategory.PLANT,
            nameTa = "கடுகு விதை",
            nameEn = "Mustard Seed",
            originalTerm = "Sinapi (σίναπι)",
            descriptionTa = "மிகச் சிறிய விதையிலிருந்து பெரிய செடியாக வளரும் விசுவாசத்தின் உவமை.",
            descriptionEn = "Tiny black mustard seed (Brassica nigra) growing into a large shrub where birds nest; symbol of living faith.",
            keywords = listOf("mustard", "கடுகு"),
            references = listOf(VerseRef(40, 13, 31), VerseRef(40, 17, 20))
        ),
        NatureEntry(
            id = "plant_lily",
            category = NatureCategory.PLANT,
            nameTa = "லீலி புஷ்பம்",
            nameEn = "Lily of the Field",
            originalTerm = "Shushan (שׁוּשַׁן) / Krinon (κρίνον)",
            descriptionTa = "கலிலேயா வயல்களில் மலரும் அழகிய மலர்; தேவ பராமரிப்பின் சாட்சி.",
            descriptionEn = "Wildflowers carpeting Galilee in spring; cited by Jesus in Matthew 6 to teach trust in the Father's care.",
            keywords = listOf("lily", "lilies", "flower", "rose", "sharon", "லீலி", "புஷ்ப", "மலர்", "ரோஜா"),
            references = listOf(VerseRef(40, 6, 28), VerseRef(22, 2, 1))
        ),
        NatureEntry(
            id = "plant_wheat",
            category = NatureCategory.PLANT,
            nameTa = "கோதுமை, வாற்கோதுமை & தானியம்",
            nameEn = "Wheat, Barley & Grain",
            originalTerm = "Chittah (חִטָּה) / Se'orah / Sitos",
            descriptionTa = "இஸ்ரவேலின் முக்கிய உணவு தானியம்; விசுவாசிகளின் விளைச்சலையும் உயிர்த்தெழுதலையும் குறிக்கிறது.",
            descriptionEn = "Primary harvest crops of Israel symbolizing daily bread, spiritual harvest, and resurrection (John 12:24).",
            keywords = listOf("wheat", "grain", "corn", "barley", "harvest", "tares", "கோதுமை", "வாற்கோதுமை", "தானிய", "களை", "அறுவடை"),
            references = listOf(VerseRef(43, 12, 24), VerseRef(40, 13, 25), VerseRef(8, 2, 2))
        ),
        NatureEntry(
            id = "plant_cedar",
            category = NatureCategory.PLANT,
            nameTa = "கேதுரு மரம்",
            nameEn = "Cedar of Lebanon",
            originalTerm = "Erez (אֶרֶז)",
            descriptionTa = "சாலொமோனின் ஆலயம் கட்டப் பயன்பட்ட உயர்ந்த, நறுமணமிக்க வலிமையான மரம் (சங். 92:12).",
            descriptionEn = "Majestic evergreen conifer of Lebanon used to build Solomon's Temple; emblem of strength and righteous growth.",
            keywords = listOf("cedar", "lebanon", "fir", "cypress", "கேதுரு", "லீபனோன்"),
            references = listOf(VerseRef(11, 5, 6), VerseRef(19, 92, 12), VerseRef(19, 104, 16))
        ),
        NatureEntry(
            id = "plant_hyssop",
            category = NatureCategory.PLANT,
            nameTa = "ஈசோப்பு",
            nameEn = "Hyssop",
            originalTerm = "Ezov (אֵזוֹב) / Hyssopos",
            descriptionTa = "பஸ்கா இரத்தத்தைத் தெளிக்கவும், ஆவிக்குரிய சுத்திகரிப்பைக் குறிக்கவும் பயன்பட்ட சிறு செடி (சங். 51:7).",
            descriptionEn = "Aromatic shrub used for sprinkling blood at Passover and symbolizing spiritual cleansing (Psalm 51:7).",
            keywords = listOf("hyssop", "ஈசோப்பு"),
            references = listOf(VerseRef(2, 12, 22), VerseRef(19, 51, 7), VerseRef(43, 19, 29))
        ),
        NatureEntry(
            id = "plant_pomegranate",
            category = NatureCategory.PLANT,
            nameTa = "மாதளம்பழம்",
            nameEn = "Pomegranate",
            originalTerm = "Rimmon (רִמּוֹן)",
            descriptionTa = "வாக்குத்தத்த தேசத்தின் ஏழு கனிகளில் ஒன்று; பிரதான ஆசாரியரின் அங்கி ஓரத்தில் அலங்கரிக்கப்பட்டது.",
            descriptionEn = "Prized fruit of Canaan; embroidered pomegranates adorned the High Priest's robe and Temple pillars.",
            keywords = listOf("pomegranate", "மாதள", "மாதளை"),
            references = listOf(VerseRef(2, 28, 33), VerseRef(4, 13, 23), VerseRef(5, 8, 8))
        ),
        NatureEntry(
            id = "plant_almond",
            category = NatureCategory.PLANT,
            nameTa = "வாதுமை மரம் (பாதாம்)",
            nameEn = "Almond Tree & Blossoms",
            originalTerm = "Shaqed (שָׁקֵד)",
            descriptionTa = "வசந்த காலத்தில் முதலில் பூக்கும் மரம்; ஆரோனின் கோல் துளிர்த்த அற்புதத்திலும் எரேமியா தரிசனத்திலும் வருகிறது.",
            descriptionEn = "Earliest tree to blossom in Israel ('watcher'); Aaron's rod budded almonds and stood in Jeremiah's vision.",
            keywords = listOf("almond", "வாதுமை"),
            references = listOf(VerseRef(4, 17, 8), VerseRef(24, 1, 11), VerseRef(2, 25, 33))
        ),
        NatureEntry(
            id = "plant_palm",
            category = NatureCategory.PLANT,
            nameTa = "பேரீச்ச மரம் (குருத்தோலை)",
            nameEn = "Date Palm",
            originalTerm = "Tamar (תָּמָר) / Phoinix",
            descriptionTa = "வெற்றி, மகிழ்ச்சி மற்றும் நீதியுள்ளவர்களின் செழிப்பைக் குறிக்கும் பாலைவனச் சோலை மரம் (யோவான் 12:13).",
            descriptionEn = "Desert oasis tree whose branches celebrated Christ's triumphal entry and victory before God's throne.",
            keywords = listOf("palm", "date", "branch", "elim", "பேரீச்ச", "குருத்தோலை"),
            references = listOf(VerseRef(19, 92, 12), VerseRef(43, 12, 13), VerseRef(66, 7, 9))
        ),
        NatureEntry(
            id = "plant_myrrh_frankincense",
            category = NatureCategory.PLANT,
            nameTa = "வெள்ளைப்போளம் & தூபவர்க்கம்",
            nameEn = "Myrrh & Frankincense",
            originalTerm = "Mor / Levonah / Smyrna",
            descriptionTa = "பரிசுத்த அபிஷேக தைலத்திற்கும் சாஸ்திரிகள் இயேசுவுக்குப் படைத்த காணிக்கைக்கும் உரிய நறுமணப் பிசின்கள்.",
            descriptionEn = "Fragrant resinous gums used in Temple incense, holy anointing oil, and the Magi's gifts to infant Jesus.",
            keywords = listOf("myrrh", "frankincense", "incense", "spices", "spikenard", "நறுமண", "வெள்ளைப்போள", "தூப"),
            references = listOf(VerseRef(40, 2, 11), VerseRef(2, 30, 23), VerseRef(43, 19, 39))
        ),
        NatureEntry(
            id = "plant_thorns",
            category = NatureCategory.PLANT,
            nameTa = "முள்ளும் குருக்கும்",
            nameEn = "Thorns, Briars & Thistles",
            originalTerm = "Qotz / Akantha",
            descriptionTa = "பாவத்தின் சாபத்தையும், நல்விதையை நெருக்கும் உலகக் கவலைகளையும், இயேசுவின் முள்முடியையும் குறிக்கிறது.",
            descriptionEn = "Prickly desert shrubs symbolizing the Fall's toil, worldly cares choking the Word, and Christ's crown of thorns.",
            keywords = listOf("thorn", "thistle", "briar", "brier", "bush", "bramble", "முள்", "முட்புதர்", "குருக்கு"),
            references = listOf(VerseRef(1, 3, 18), VerseRef(2, 3, 2), VerseRef(40, 13, 7), VerseRef(40, 27, 29))
        ),
        NatureEntry(
            id = "plant_reed_papyrus",
            category = NatureCategory.PLANT,
            nameTa = "நாணல் & கோரைப்புல்",
            nameEn = "Reed & Papyrus Rush",
            originalTerm = "Qaneh / Gome / Kalamos",
            descriptionTa = "நைல் நதியோரங்களில் வளரும் செடி; மோசேயின் பேழை நெய்யவும் வேதாகமச் சுருள்கள் செய்யவும் பயன்பட்டது.",
            descriptionEn = "Marsh plants woven into Moses' basket and pressed into ancient papyrus scrolls; bruised reed shows Christ's gentleness.",
            keywords = listOf("reed", "bulrush", "papyrus", "rush", "flag", "நாணல்", "கோரை", "பாய்மர"),
            references = listOf(VerseRef(2, 2, 3), VerseRef(23, 42, 3), VerseRef(40, 12, 20))
        ),
        NatureEntry(
            id = "plant_acacia",
            category = NatureCategory.PLANT,
            nameTa = "சீத்திம் மரம் (கருவேலம்)",
            nameEn = "Acacia (Shittim) Wood",
            originalTerm = "Shittah (שִׁטָּה)",
            descriptionTa = "உடன்படிக்கைப் பெட்டி மற்றும் ஆசரிப்புக் கூடாரத் தளபாடங்கள் செய்யப் பயன்பட்ட கறையான் அரிக்காத வலிமையான மரம்.",
            descriptionEn = "Dense, rot-resistant desert timber used to craft the Ark of the Covenant, table, and Tabernacle altar.",
            keywords = listOf("acacia", "shittim", "timber", "wood", "சீத்திம்", "மரத்தால்"),
            references = listOf(VerseRef(2, 25, 10), VerseRef(2, 27, 1), VerseRef(23, 41, 19))
        ),

        // OBJECTS & ARTIFACTS (பொருட்கள்)
        NatureEntry(
            id = "obj_earth_heavens",
            category = NatureCategory.OBJECT,
            nameTa = "வானம், பூமி & ஆகாயவிரிவு",
            nameEn = "Heavens, Firmament & Cosmic Lights",
            originalTerm = "Shamayim (שָׁמַיִם) / Raqia (רָקִיעַ)",
            descriptionTa = "தேவன் படைத்த பிரபஞ்ச அமைப்பு, ஆகாயவிரிவு, சுடர்கள் மற்றும் ஜலங்கள்.",
            descriptionEn = "The created cosmos: expanse of heaven, greater & lesser lights marking seasons, and gathered waters.",
            keywords = listOf("heaven", "earth", "firmament", "light", "darkness", "sun", "moon", "star", "வான", "பூமி", "ஆகாய", "வெளிச்ச", "இருள்", "சுடர்", "நட்சத்திர"),
            references = listOf(VerseRef(1, 1, 1), VerseRef(1, 1, 14), VerseRef(19, 19, 1))
        ),
        NatureEntry(
            id = "obj_rod_staff",
            category = NatureCategory.OBJECT,
            nameTa = "மேய்ப்பனின் கோலும் தடியும்",
            nameEn = "Shepherd's Rod & Staff",
            originalTerm = "Shevet (שֵׁבֶט) & Mish'enet (מִשְׁעֶנֶת)",
            descriptionTa = "தடி (Rod) ஓநாய்களிடமிருந்து காக்கவும், கோல் (Staff) ஆடுகளை மென்மையாக வழிநடத்தவும் பயன்பட்டது.",
            descriptionEn = "The rod defended the flock from predators while the crooked staff gently guided straying sheep.",
            keywords = listOf("rod", "staff", "scepter", "கோல", "கோல்", "தடி", "செங்கோல்"),
            references = listOf(VerseRef(19, 23, 4), VerseRef(2, 4, 2))
        ),
        NatureEntry(
            id = "obj_oil_cup_table",
            category = NatureCategory.OBJECT,
            nameTa = "பந்தி, எண்ணெய் & பாத்திரம்",
            nameEn = "Banquet Table, Anointing Oil & Cup",
            originalTerm = "Shulchan / Shemen / Kos (כּוֹס)",
            descriptionTa = "விருந்தினரைக் கௌரவிக்கத் தலையில் ஒலிவ எண்ணெய் பூசி, நிரம்பி வழியும் பாத்திரம் வழங்கும் கலாச்சாரம்.",
            descriptionEn = "Ancient Near Eastern hospitality: anointing a guest's head with fragrant oil and filling their cup to overflowing.",
            keywords = listOf("table", "oil", "anoint", "cup", "bread", "பந்தி", "எண்ணெய்", "பாத்திர", "அப்ப"),
            references = listOf(VerseRef(19, 23, 5), VerseRef(40, 26, 27))
        ),
        NatureEntry(
            id = "obj_salt_light",
            category = NatureCategory.OBJECT,
            nameTa = "உப்பு & குத்துவிளக்கு",
            nameEn = "Salt & Lampstand (Menorah)",
            originalTerm = "Halas (ἅλας) / Menorah / Lychnia",
            descriptionTa = "உணவைப் பாதுகாக்கும் சவக்கடல் உப்பும், பரிசுத்த ஸ்தலத்தில் ஏழு கிளைகளுடன் ஒளிவீசும் குத்துவிளக்கும்.",
            descriptionEn = "Dead Sea salt preserving food and covenant loyalty, plus golden oil lampstands lighting homes and the Temple.",
            keywords = listOf("salt", "lamp", "candle", "candlestick", "menorah", "city", "உப்பு", "விளக்கு", "குத்துவிளக்கு", "பட்டண"),
            references = listOf(VerseRef(40, 5, 13), VerseRef(40, 5, 14), VerseRef(2, 25, 31))
        ),
        NatureEntry(
            id = "obj_brass_cymbal",
            category = NatureCategory.OBJECT,
            nameTa = "வெண்கலம், எக்காளம் & கைத்தாளம்",
            nameEn = "Brass, Trumpet (Shofar) & Cymbal",
            originalTerm = "Chalkos / Shofar / Kymbalon",
            descriptionTa = "ஆலய ஆராதனையிலும் எச்சரிப்பிலும் முழங்கிய எக்காளம், கொம்பு மற்றும் வெண்கலக் கைத்தாளம்.",
            descriptionEn = "Bronze gong, cymbals, and ram's horn shofar sounded in Temple worship, festivals, and battle.",
            keywords = listOf("brass", "cymbal", "gong", "trumpet", "harp", "lyre", "flute", "வெண்கல", "கைத்தாள", "எக்காள", "சுரமண்டல"),
            references = listOf(VerseRef(46, 13, 1), VerseRef(19, 150, 3), VerseRef(19, 150, 5))
        ),
        NatureEntry(
            id = "obj_ark_altar_sword",
            category = NatureCategory.OBJECT,
            nameTa = "உடன்படிக்கைப் பெட்டி, பலிபீடம் & பட்டயம்",
            nameEn = "Ark, Altar, Shield & Sword",
            originalTerm = "Aron / Mizbeach / Machaira",
            descriptionTa = "ஆலயப் பரிசுத்தப் பொருட்கள் மற்றும் விசுவாசத்தின் சர்வாயுதவர்க்கம் (எபே. 6).",
            descriptionEn = "Sacred tabernacle vessels and spiritual armor imagery representing God's presence and Word.",
            keywords = listOf("ark", "altar", "sword", "shield", "crown", "armor", "helmet", "breastplate", "பேழை", "பெட்டி", "பலிபீட", "பட்டய", "கேடய", "கிரீட", "கவச"),
            references = listOf(VerseRef(2, 25, 10), VerseRef(49, 6, 16), VerseRef(49, 6, 17))
        ),
        NatureEntry(
            id = "obj_scroll_book",
            category = NatureCategory.OBJECT,
            nameTa = "புஸ்தகச் சுருள் & முத்திரை",
            nameEn = "Parchment Scroll & Seal",
            originalTerm = "Megillah / Biblion (βιβλίον)",
            descriptionTa = "தோல் அல்லது நாணல் தாளில் எழுதிச் சுருட்டி, மெழுகு முத்திரையிடப்பட்ட வேதச் சுருள்.",
            descriptionEn = "Leather or papyrus strips rolled around wooden spindles and fastened with wax signet seals.",
            keywords = listOf("scroll", "book", "roll", "seal", "pen", "ink", "write", "written", "புஸ்தக", "சுருள்", "முத்திரை", "எழுத"),
            references = listOf(VerseRef(23, 29, 11), VerseRef(42, 4, 17), VerseRef(66, 5, 1))
        ),
        NatureEntry(
            id = "obj_net_boat",
            category = NatureCategory.OBJECT,
            nameTa = "படகு, வலை & நங்கூரம்",
            nameEn = "Fishing Boat, Net & Anchor",
            originalTerm = "Ploion / Diktyon / Agkyra",
            descriptionTa = "கலிலேயாக் கடலில் மீன்பிடிக்கப் பயன்பட்ட மரப்படகுகள், வீசும் வலைகள் மற்றும் நம்பிக்கையின் நங்கூரம்.",
            descriptionEn = "Galilean wooden fishing boats and cast nets tied to Jesus' call to become fishers of men; anchor of hope (Heb 6:19).",
            keywords = listOf("boat", "ship", "net", "anchor", "sail", "oar", "படகு", "கப்பல்", "வலை", "நங்கூரம்"),
            references = listOf(VerseRef(40, 4, 18), VerseRef(42, 5, 4), VerseRef(58, 6, 19))
        ),
        NatureEntry(
            id = "obj_manger_cross",
            category = NatureCategory.OBJECT,
            nameTa = "முன்னணை & சிலுவை",
            nameEn = "Manger & Wooden Cross",
            originalTerm = "Phatne (φάτνη) / Stauros (σταυρός)",
            descriptionTa = "பெத்லகேமில் குழந்தை இயேசு கிடத்தப்பட்ட மாட்டுத் தீவனத் தொட்டியும், கல்வாரியில் இரட்சிப்பை ஈந்த சிலுவையும்.",
            descriptionEn = "Limestone feeding trough of Bethlehem's humble birth and the Roman cross transformed into God's saving grace.",
            keywords = listOf("manger", "cross", "crucify", "tomb", "sepulchre", "முன்னணை", "சிலுவை", "கல்லறை"),
            references = listOf(VerseRef(42, 2, 7), VerseRef(46, 1, 18), VerseRef(48, 6, 14))
        ),
        NatureEntry(
            id = "obj_coin_pearl",
            category = NatureCategory.OBJECT,
            nameTa = "தெநாரியோன் காசு, தாலந்து & முத்து",
            nameEn = "Coins (Denarius, Talent) & Pearl",
            originalTerm = "Denarion / Talanton / Margarites",
            descriptionTa = "ரோம வெள்ளிக்காசு (தெநாரியோன்), எடை அளவான தாலந்து மற்றும் விலையேறப்பெற்ற பரலோக முத்து.",
            descriptionEn = "Silver Roman denarius (a day's wage), widow's lepton, weight of silver talents, and the pearl of great price.",
            keywords = listOf("penny", "denarius", "coin", "silver", "gold", "talent", "pearl", "treasure", "பணம்", "வெள்ளி", "பொன்", "தாலந்து", "முத்து", "பொக்கிஷ", "காசு"),
            references = listOf(VerseRef(40, 13, 45), VerseRef(40, 22, 19), VerseRef(40, 25, 15))
        ),
        NatureEntry(
            id = "obj_millstone_well",
            category = NatureCategory.OBJECT,
            nameTa = "ஏந்திரக்கல், மண் பாண்டம் & கிணறு",
            nameEn = "Millstone, Potter's Vessel & Well",
            originalTerm = "Mylos / Cheres / Be'er",
            descriptionTa = "வீடுகளில் தானியம் அரைக்கும் இரு எந்திரக் கற்கள், குயவனின் களிமண் பாண்டம் மற்றும் யாக்கோபின் கிணறு.",
            descriptionEn = "Household basalt grinding stones, potter's wheel vessels shaped by hand, and stone-lined cisterns/wells.",
            keywords = listOf("mill", "millstone", "potter", "clay", "vessel", "well", "stone", "rock", "ஏந்திர", "குயவன்", "களிமண்", "பாண்டம்", "கிணறு", "கன்மலை", "கல்"),
            references = listOf(VerseRef(24, 18, 2), VerseRef(43, 4, 6), VerseRef(40, 24, 41))
        ),

        // ANIMALS (விலங்குகள்)
        NatureEntry(
            id = "animal_sheep_shepherd",
            category = NatureCategory.ANIMAL,
            nameTa = "ஆடு / ஆட்டுக்குட்டி",
            nameEn = "Sheep & Lamb",
            originalTerm = "Seh / Keves / Arion (ἀρνίον)",
            descriptionTa = "மேய்ப்பனின் குரலை அறிந்து பின்பற்றும் ஆடு; கிறிஸ்துவின் பலியையும் விசுவாசிகளையும் குறிக்கிறது.",
            descriptionEn = "Gentle flock animals utterly dependent on their shepherd's guidance, symbolizing both God's people and Christ the Lamb.",
            keywords = listOf("sheep", "lamb", "shepherd", "flock", "ewe", "ram", "ஆடு", "ஆட்டுக்குட்டி", "மேய்ப்ப", "மந்தை", "ஆட்டு"),
            references = listOf(VerseRef(19, 23, 1), VerseRef(43, 1, 29), VerseRef(43, 10, 11))
        ),
        NatureEntry(
            id = "animal_fish_sea",
            category = NatureCategory.ANIMAL,
            nameTa = "கடல் மச்சங்கள் & பெருமீன்",
            nameEn = "Fish & Great Sea Creatures",
            originalTerm = "Dagah (דָּגָה) / Ichthys (ἰχθύς)",
            descriptionTa = "சிருஷ்டிப்பின் ஐந்தாம் நாளில் தேவன் தண்ணீரில் உண்டாக்கிய மச்சங்களும் திமிங்கிலங்களும் (யோனா 1:17).",
            descriptionEn = "Abundant fish of the Mediterranean and Galilee, plus great sea creatures prepared by God in creation and Jonah.",
            keywords = listOf("fish", "whale", "sea creature", "leviathan", "மச்ச", "மீன்", "திமிங்கில", "ஜீவஜந்து", "பெருமீன்"),
            references = listOf(VerseRef(1, 1, 20), VerseRef(1, 1, 21), VerseRef(32, 1, 17), VerseRef(42, 5, 6))
        ),
        NatureEntry(
            id = "animal_bird_dove_eagle",
            category = NatureCategory.ANIMAL,
            nameTa = "பறவைகள், புறா, காகம் & கழுகு",
            nameEn = "Birds, Dove, Raven & Eagle",
            originalTerm = "Oph / Yonah / Nesher",
            descriptionTa = "புறா பரிசுத்த ஆவியானவரின் சாந்தத்தையும், கழுகு புது பெலத்தையும், சிட்டுக்குருவி பிதாவின் பராமரிப்பையும் காட்டுகின்றன.",
            descriptionEn = "Dove symbolizing the Holy Spirit and peace, eagles symbolizing renewed strength, ravens & sparrows cared for by God.",
            keywords = listOf("fowl", "bird", "dove", "pigeon", "turtledove", "eagle", "sparrow", "raven", "பறவை", "புறா", "கழுகு", "குருவி", "காகம்"),
            references = listOf(VerseRef(1, 1, 20), VerseRef(40, 3, 16), VerseRef(23, 40, 31), VerseRef(40, 10, 29))
        ),
        NatureEntry(
            id = "animal_lion_bear",
            category = NatureCategory.ANIMAL,
            nameTa = "சிங்கம் & கரடி",
            nameEn = "Lion & Bear",
            originalTerm = "Aryeh / Ari / Leon",
            descriptionTa = "யூதா கோத்திரத்தின் ராஜரீக சின்னமான சிங்கமும், தாவீது எதிர்கொண்ட காட்டு விலங்குகளும்.",
            descriptionEn = "Asiatic lions of Judah's wilderness symbolizing royal majesty ('Lion of the tribe of Judah') and vigilance.",
            keywords = listOf("lion", "lioness", "whelp", "bear", "சிங்க", "கரடி"),
            references = listOf(VerseRef(1, 49, 9), VerseRef(27, 6, 22), VerseRef(66, 5, 5))
        ),
        NatureEntry(
            id = "animal_serpent",
            category = NatureCategory.ANIMAL,
            nameTa = "சர்ப்பம் & விரியன் பாம்பு",
            nameEn = "Serpent & Viper",
            originalTerm = "Nachash (נָחָשׁ) / Ophis (ὄφις)",
            descriptionTa = "ஏதேனின் தந்திர சர்ப்பமும், வனாந்தர வெண்கலச் சர்ப்பம் சிலுவை மீட்பின் முன்னடையாளமாகவும் வருகிறது (யோவான் 3:14).",
            descriptionEn = "Crafty serpent of Genesis 3, fiery serpents in Numbers 21, and Jesus citing the lifted bronze serpent in John 3:14.",
            keywords = listOf("serpent", "snake", "viper", "adder", "asp", "dragon", "சர்ப்ப", "பாம்பு", "விரியன்"),
            references = listOf(VerseRef(1, 3, 1), VerseRef(4, 21, 9), VerseRef(43, 3, 14))
        ),
        NatureEntry(
            id = "animal_camel_donkey",
            category = NatureCategory.ANIMAL,
            nameTa = "ஒட்டகம் & கழுதை",
            nameEn = "Camel & Donkey",
            originalTerm = "Gamal / Chamor / Onos",
            descriptionTa = "பாலைவனப் பயணத்திற்கான ஒட்டகமும், சமாதானத்தின் அரசன் இயேசு எருசலேமுக்குப் பவனி வந்த கழுதைக்குட்டியும்.",
            descriptionEn = "Caravan camels carrying spices across Arabia, and the humble donkey colt carrying King Jesus into Jerusalem.",
            keywords = listOf("camel", "ass", "donkey", "colt", "mule", "ஒட்டக", "கழுதை"),
            references = listOf(VerseRef(1, 24, 10), VerseRef(40, 19, 24), VerseRef(40, 21, 5))
        ),
        NatureEntry(
            id = "animal_cattle_ox_goat",
            category = NatureCategory.ANIMAL,
            nameTa = "எருது, மாடு, ஆட்டுக்கடா & வெள்ளாடு",
            nameEn = "Ox, Cattle, Bull & Goat",
            originalTerm = "Shor / Baqar / Ez",
            descriptionTa = "வேளாண்மைக்கும் பாவ நிவாரணப் பலிகளுக்கும் பயன்பட்ட நாட்டு மிருகங்கள் (ஏசா. 1:3; லேவி. 16).",
            descriptionEn = "Working oxen treading grain, sacrificial bulls, and the Yom Kippur goat bearing Israel's sins.",
            keywords = listOf("ox", "oxen", "cattle", "bull", "bullock", "calf", "cow", "goat", "kid", "beast", "creep", "எருது", "மாடு", "காளை", "கன்று", "வெள்ளாடு", "மிருக", "நாட்டுமிருக", "ஊரும்"),
            references = listOf(VerseRef(1, 1, 24), VerseRef(1, 1, 25), VerseRef(3, 16, 10), VerseRef(42, 15, 23))
        ),
        NatureEntry(
            id = "animal_horse_deer",
            category = NatureCategory.ANIMAL,
            nameTa = "குதிரை & மான்",
            nameEn = "Warhorse & Deer (Hart)",
            originalTerm = "Sus / Ayal / Hippos",
            descriptionTa = "யுத்த ரதக் குதிரைகளும், நீரோடைகளை வாஞ்சிக்கும் மானைப் போன்ற ஆத்தும தாகமும் (சங். 42:1).",
            descriptionEn = "Chariot horses of kings and the thirsty hart panting after brooks (Psalm 42:1) symbolizing longing for God.",
            keywords = listOf("horse", "chariot", "stallion", "deer", "hart", "hind", "roe", "gazelle", "குதிரை", "மான்", "மரை"),
            references = listOf(VerseRef(19, 20, 7), VerseRef(19, 42, 1), VerseRef(66, 19, 11))
        ),
        NatureEntry(
            id = "animal_wolf_fox_dog",
            category = NatureCategory.ANIMAL,
            nameTa = "ஓநாய் & நரி",
            nameEn = "Wolf & Fox",
            originalTerm = "Ze'ev / Shu'al / Lykos",
            descriptionTa = "மந்தையைத் தாக்கும் ஓநாய்கள் (அபாய எச்சரிக்கை) மற்றும் திராட்சத்தோட்டத்தைக் கெடுக்கும் சிறு நரிகள்.",
            descriptionEn = "Wolves threatening unguarded flocks and little foxes spoiling vineyards (Song 2:15), contrasted with Isaiah's peaceable kingdom.",
            keywords = listOf("wolf", "wolves", "fox", "foxes", "jackal", "dog", "ஓநாய்", "நரி", "நாய்"),
            references = listOf(VerseRef(23, 11, 6), VerseRef(22, 2, 15), VerseRef(40, 7, 15))
        ),
        NatureEntry(
            id = "animal_locust_ant",
            category = NatureCategory.ANIMAL,
            nameTa = "வெட்டுக்கிளி, எறும்பு & தேனீ",
            nameEn = "Locust, Ant & Bee",
            originalTerm = "Arbeh / Nemalah / Devorah",
            descriptionTa = "எகிப்தின் வாதை வெட்டுக்கிளி, சோம்பேறிக்குப் பாடம் கற்பிக்கும் ஞானமுள்ள எறும்பு (நீதி. 6:6), காட்டுத் தேன் தரும் தேனீ.",
            descriptionEn = "Desert locusts of Exodus & Joel, wise ants storing summer food in Proverbs 6:6, and wild honeybees of Judea.",
            keywords = listOf("locust", "ant", "bee", "honey", "moth", "worm", "scorpion", "frog", "வெட்டுக்கிளி", "எறும்பு", "தேனீ", "தேன்", "தவளை", "புழு", "தேள்"),
            references = listOf(VerseRef(20, 6, 6), VerseRef(29, 2, 25), VerseRef(40, 3, 4))
        )
    )

    fun searchNatureEntries(category: NatureCategory, query: String): List<NatureEntry> {
        val clean = query.trim().lowercase(Locale.ROOT)
        val inCat = natureEntries.filter { it.category == category }
        if (clean.isEmpty()) return inCat
        return inCat.filter { entry ->
            entry.nameTa.lowercase(Locale.ROOT).contains(clean) ||
                entry.nameEn.lowercase(Locale.ROOT).contains(clean) ||
                entry.originalTerm.lowercase(Locale.ROOT).contains(clean) ||
                entry.descriptionTa.lowercase(Locale.ROOT).contains(clean) ||
                entry.descriptionEn.lowercase(Locale.ROOT).contains(clean) ||
                entry.keywords.any { it.lowercase(Locale.ROOT).contains(clean) }
        }
    }

    fun findNatureForVerse(
        textTa: String,
        textEn: String,
        bookId: Int,
        chapter: Int,
        verse: Int
    ): VerseNatureMatches {
        val combined = "$textTa $textEn".lowercase(Locale.ROOT)
        val matched = natureEntries.filter { entry ->
            entry.references.any { it.bookId == bookId && it.chapter == chapter && it.verse == verse } ||
                entry.keywords.any { kw -> combined.contains(kw.lowercase(Locale.ROOT)) }
        }
        return VerseNatureMatches(
            plants = matched.filter { it.category == NatureCategory.PLANT },
            objects = matched.filter { it.category == NatureCategory.OBJECT },
            animals = matched.filter { it.category == NatureCategory.ANIMAL }
        )
    }

    val crossReferences: Map<Triple<Int, Int, Int>, List<CrossRefItem>> = mapOf(
        Triple(1, 1, 1) to listOf(
            CrossRefItem(43, 1, 1, "ஆதியிலே வார்த்தை இருந்தது, அந்த வார்த்தை தேவனிடத்திலிருந்தது...", "In the beginning was the Word, and the Word was with God...", "New Creation Parallel"),
            CrossRefItem(58, 11, 3, "விசுவாசத்தினாலே நாம் உலகங்கள் தேவனுடைய வார்த்தையினால் உண்டாக்கப்பட்டதென்று...", "Through faith we understand that the worlds were framed by the word of God.", "Creation by Faith"),
            CrossRefItem(19, 121, 2, "வானத்தையும் பூமியையும் உண்டாக்கின கர்த்தரிடத்திலிருந்து எனக்கு ஒத்தாசை வரும்.", "My help cometh from the LORD, which made heaven and earth.", "Creator as Helper"),
            CrossRefItem(23, 45, 18, "வானங்களைச் சிருஷ்டித்த கர்த்தர் பூமியையும் வெறுமையாயிருக்க சிருஷ்டியாமல்...", "The LORD that created the heavens; God himself that formed the earth.", "Purpose of Creation")
        ),
        Triple(1, 1, 2) to listOf(
            CrossRefItem(19, 104, 30, "நீர் உம்முடைய ஆவியை அனுப்பும்போது அவைகள் சிருஷ்டிக்கப்படும்.", "Thou sendest forth thy spirit, they are created.", "Spirit in Creation"),
            CrossRefItem(18, 26, 13, "அவர் தம்முடைய ஆவியினால் வானங்களை அலங்கரித்தார்.", "By his spirit he hath garnished the heavens.", "Job Witness")
        ),
        Triple(1, 1, 3) to listOf(
            CrossRefItem(47, 4, 6, "இருளிலிருந்து வெளிச்சத்தைப் பிரகாசிக்கச்சொன்ன தேவன்...", "For God, who commanded the light to shine out of darkness...", "Spiritual Illumination"),
            CrossRefItem(43, 1, 4, "அவருக்குள் ஜீவன் இருந்தது, அந்த ஜீவன் மனுஷருக்கு ஒளியாயிருந்தது.", "In him was life; and the life was the light of men.", "Christ the Light")
        ),
        Triple(19, 23, 1) to listOf(
            CrossRefItem(43, 10, 11, "நானே நல்ல மேய்ப்பன்: நல்ல மேய்ப்பன் ஆடுகளுக்காகத் தன் ஜீவனைக் கொடுக்கிறான்.", "I am the good shepherd: the good shepherd giveth his life for the sheep.", "Good Shepherd Fulfilled"),
            CrossRefItem(23, 40, 11, "மேய்ப்பனைப்போலத் தமது மந்தையை மேய்ப்பார்; ஆட்டுக்குட்டிகளைத் தமது புயத்தினால் சேர்ப்பார்.", "He shall feed his flock like a shepherd.", "Isaiah Prophecy"),
            CrossRefItem(60, 5, 4, "பிரதான மேய்ப்பர் வெளிப்படும்போது மகிமையுள்ள கிரீடத்தைப் பெறுவீர்கள்.", "When the chief Shepherd shall appear, ye shall receive a crown of glory.", "Chief Shepherd")
        ),
        Triple(19, 23, 4) to listOf(
            CrossRefItem(23, 43, 2, "நீ தண்ணீர்களைக் கடக்கும்போது நான் உன்னோடு இருப்பேன்.", "When thou passest through the waters, I will be with thee.", "Presence in Trials"),
            CrossRefItem(45, 8, 38, "மரணமானாலும் ஜீவனானாலும் தேவனுடைய அன்பைவிட்டு நம்மைப் பிரிக்கமாட்டாது.", "Neither death, nor life... shall be able to separate us from the love of God.", "Unbreakable Comfort")
        ),
        Triple(19, 121, 1) to listOf(
            CrossRefItem(19, 123, 1, "பரலோகத்தில் வாசமாயிருக்கிறவரே, உம்மிடத்திற்கு என் கண்களை ஏறெடுக்கிறேன்.", "Unto thee lift I up mine eyes, O thou that dwellest in the heavens.", "Lifting Eyes to Heaven"),
            CrossRefItem(19, 124, 8, "வானத்தையும் பூமியையும் உண்டாக்கின கர்த்தருடைய நாமத்தில் நமது சகாயம் இருக்கிறது.", "Our help is in the name of the LORD, who made heaven and earth.", "Pilgrim Song")
        ),
        Triple(40, 5, 3) to listOf(
            CrossRefItem(42, 6, 20, "தரித்திரராகிய நீங்கள் பாக்கியவான்கள்; தேவனுடைய ராஜ்யம் உங்களுடையது.", "Blessed be ye poor: for yours is the kingdom of God.", "Sermon on the Plain"),
            CrossRefItem(23, 57, 15, "நொறுங்குண்டு பணிந்த ஆவியுள்ளவர்களிடத்திலேயும் வாசம்பண்ணுகிறேன்.", "I dwell with him also that is of a contrite and humble spirit.", "Humble Spirit")
        ),
        Triple(40, 5, 9) to listOf(
            CrossRefItem(59, 3, 18, "சமாதானத்தை நடப்பிக்கிறவர்களாலே நீதியின் கனி சமாதானத்திலே விதைக்கப்படுகிறது.", "The fruit of righteousness is sown in peace of them that make peace.", "Peacemakers"),
            CrossRefItem(45, 12, 18, "கூடுமானால் உங்களால் இயன்றமட்டும் எல்லா மனுஷரோடும் சமாதானமாயிருங்கள்.", "Live peaceably with all men.", "Gospel Peace")
        ),
        Triple(43, 3, 16) to listOf(
            CrossRefItem(45, 5, 8, "நாம் பாவிகளாயிருக்கையில் கிறிஸ்து நமக்காக மரித்ததினாலே தேவன் தமது அன்பை விளங்கப்பண்ணுகிறார்.", "God commendeth his love toward us, in that, while we were yet sinners, Christ died for us.", "Father's Love"),
            CrossRefItem(62, 4, 9, "தம்முடைய ஒரேபேறான குமாரனாலே நாம் பிழைக்கும்படிக்கு அவரை உலகத்திலே அனுப்பினார்.", "God sent his only begotten Son into the world, that we might live through him.", "First John Witness"),
            CrossRefItem(43, 1, 14, "அந்த வார்த்தை மாம்சமாகி கிருபையினாலும் சத்தியத்தினாலும் நிறைந்தவராய் நமக்குள்ளே வாசம்பண்ணினார்.", "The Word was made flesh, and dwelt among us.", "Incarnation")
        ),
        Triple(46, 13, 13) to listOf(
            CrossRefItem(52, 1, 3, "உங்கள் விசுவாசத்தின் கிரியையையும், அன்பின் பிரயாசத்தையும், நம்பிக்கையின் பொறுமையையும் நினைவுகூருகிறோம்.", "Remembering your work of faith, and labour of love, and patience of hope.", "Triad of Graces"),
            CrossRefItem(62, 4, 8, "தேவன் அன்பாகவே இருக்கிறார்.", "God is love.", "Nature of God")
        )
    )

    fun getCrossReferencesForVerse(
        bookId: Int,
        chapter: Int,
        verse: Int
    ): List<CrossRefItem> {
        val exact = crossReferences[Triple(bookId, chapter, verse)]
        if (!exact.isNullOrEmpty()) return exact

        // Book/chapter level thematic cross-references so every verse still provides rich linked study
        return when (bookId) {
            1 -> listOf(
                CrossRefItem(43, 1, 1, "ஆதியிலே வார்த்தை இருந்தது...", "In the beginning was the Word...", "Creation Theme"),
                CrossRefItem(19, 121, 2, "வானத்தையும் பூமியையும் உண்டாக்கின கர்த்தர்...", "The LORD which made heaven and earth", "Creator Praise")
            )
            19 -> listOf(
                CrossRefItem(43, 10, 11, "நானே நல்ல மேய்ப்பன்...", "I am the good shepherd", "Messianic Fulfillment"),
                CrossRefItem(40, 5, 3, "ஆவியில் எளிமையுள்ளவர்கள் பாக்கியவான்கள்...", "Blessed are the poor in spirit", "Kingdom Comfort")
            )
            40, 41, 42, 43 -> listOf(
                CrossRefItem(23, 53, 5, "நம்முடைய மீறுதல்களினிமித்தம் அவர் காயப்பட்டார்...", "He was wounded for our transgressions", "OT Prophecy"),
                CrossRefItem(43, 3, 16, "தேவன் இவ்வளவாய் உலகத்தில் அன்புகூர்ந்தார்...", "For God so loved the world", "Core Gospel")
            )
            else -> listOf(
                CrossRefItem(43, 3, 16, "தேவன் இவ்வளவாய் உலகத்தில் அன்புகூர்ந்தார்...", "For God so loved the world", "Gospel Foundation"),
                CrossRefItem(46, 13, 13, "விசுவாசம், நம்பிக்கை, அன்பு இம்மூன்றும் நிலைத்திருக்கிறது...", "Faith, hope, charity, these three", "Christian Ethics")
            )
        }
    }

    val biblePlaces: List<BiblePlace> = listOf(
        BiblePlace(
            id = "eden",
            nameTa = "ஏதேன் & ஐபிராத்து பள்ளத்தாக்கு",
            nameEn = "Eden & Mesopotamia",
            regionTa = "பண்டைய மெசபத்தோமியா",
            regionEn = "Ancient Mesopotamia",
            coordinatesLabel = "31.0° N, 46.2° E",
            mapX = 0.84f,
            mapY = 0.56f,
            descriptionTa = "ஆதியாகமம் 1–2 அதிகாரங்களில் தேவன் மனிதனை வைத்து, நான்கு நதிகளால் நீர்ப்பாய்ச்சிய ஆரம்பப் பூங்கா.",
            descriptionEn = "The primeval garden watered by the Tigris and Euphrates where humanity was placed in Genesis 1–2.",
            keywords = listOf("eden", "euphrates", "earth", "waters", "ஏதேன்", "பூமி", "ஜல", "சிருஷ்டி"),
            keyRefs = listOf(VerseRef(1, 1, 1), VerseRef(1, 2, 8))
        ),
        BiblePlace(
            id = "jerusalem",
            nameTa = "எருசலேம் (சீயோன்)",
            nameEn = "Jerusalem (Zion)",
            regionTa = "யூதேயா மலைநாடு",
            regionEn = "Judean Highlands",
            coordinatesLabel = "31.77° N, 35.23° E",
            mapX = 0.56f,
            mapY = 0.62f,
            descriptionTa = "தாவீதின் நகரம், சாலொமோனின் ஆலயம் கட்டப்பட்ட பரிசுத்த நகரம்; இயேசு போதித்து மரித்து உயிர்த்தெழுந்த இடம்.",
            descriptionEn = "City of David, site of Solomon's Temple, Jesus' ministry with Nicodemus (John 3), crucifixion, and resurrection.",
            keywords = listOf("jerusalem", "zion", "temple", "city", "எருசலேம்", "சீயோன்", "ஆலய", "பட்டண"),
            keyRefs = listOf(VerseRef(43, 3, 1), VerseRef(19, 121, 1), VerseRef(19, 122, 6))
        ),
        BiblePlace(
            id = "bethlehem",
            nameTa = "பெத்லகேம்",
            nameEn = "Bethlehem",
            regionTa = "யூதேயா",
            regionEn = "Judea",
            coordinatesLabel = "31.70° N, 35.20° E",
            mapX = 0.55f,
            mapY = 0.65f,
            descriptionTa = "தாவீது ராஜா மேய்ப்பனாயிருந்த குன்றுகளும், மேசியா இயேசு பிறந்த ஊரும்.",
            descriptionEn = "Hills where young David herded his flock (Psalm 23) and where Christ the Savior was born.",
            keywords = listOf("bethlehem", "shepherd", "pasture", "david", "பெத்லகேம்", "மேய்ப்ப", "தாவீது"),
            keyRefs = listOf(VerseRef(19, 23, 1), VerseRef(40, 2, 1))
        ),
        BiblePlace(
            id = "galilee",
            nameTa = "கலிலேயா & மலைப்பிரசங்கம்",
            nameEn = "Galilee & Mount of Beatitudes",
            regionTa = "வட இஸ்ரவேல்",
            regionEn = "Northern Israel",
            coordinatesLabel = "32.88° N, 35.55° E",
            mapX = 0.57f,
            mapY = 0.50f,
            descriptionTa = "கலிலேயாக் கடலோரத்தில் இயேசு மலைப்பிரசங்கம் (மத்தேயு 5–7) அருளி, அப்போஸ்தலர்களை அழைத்த பகுதி.",
            descriptionEn = "Region around the Sea of Galilee where Jesus delivered the Sermon on the Mount (Matt 5) and called His disciples.",
            keywords = listOf("galilee", "mount", "mountain", "capernaum", "nazareth", "கலிலேயா", "மலை", "நாசரேத்"),
            keyRefs = listOf(VerseRef(40, 5, 1), VerseRef(40, 4, 13))
        ),
        BiblePlace(
            id = "jordan",
            nameTa = "யோர்தான் நதி",
            nameEn = "Jordan River",
            regionTa = "யோர்தான் பள்ளத்தாக்கு",
            regionEn = "Jordan Rift Valley",
            coordinatesLabel = "32.10° N, 35.55° E",
            mapX = 0.58f,
            mapY = 0.56f,
            descriptionTa = "கலிலேயாக் கடலிலிருந்து சவக்கடல் வரை ஓடும் நதி; இயேசு ஞானஸ்நானம் பெற்ற புனித நதி.",
            descriptionEn = "Flowing from Galilee to the Dead Sea; crossed by Joshua and site of Jesus' baptism.",
            keywords = listOf("jordan", "baptiz", "யோர்தான்", "ஞானஸ்நான"),
            keyRefs = listOf(VerseRef(40, 3, 13), VerseRef(6, 3, 17))
        ),
        BiblePlace(
            id = "egypt",
            nameTa = "எகிப்து & நைல் நதி",
            nameEn = "Egypt & Nile Delta",
            regionTa = "வட ஆப்பிரிக்கா",
            regionEn = "North Africa",
            coordinatesLabel = "30.04° N, 31.23° E",
            mapX = 0.42f,
            mapY = 0.72f,
            descriptionTa = "யோசேப்பும் இஸ்ரவேலரும் வாழ்ந்த தேசம்; பஸ்கா விடுதலையின் வரலாற்று இடம்.",
            descriptionEn = "Land of Joseph's stewardship, Israel's Exodus liberation, and the Holy Family's refuge.",
            keywords = listOf("egypt", "pharaoh", "nile", "எகிப்து", "பார்வோன்"),
            keyRefs = listOf(VerseRef(2, 12, 41), VerseRef(40, 2, 13))
        ),
        BiblePlace(
            id = "sinai",
            nameTa = "சீனாய் மலை",
            nameEn = "Mount Sinai",
            regionTa = "சீனாய் தீபகற்பம்",
            regionEn = "Sinai Peninsula",
            coordinatesLabel = "28.53° N, 33.97° E",
            mapX = 0.52f,
            mapY = 0.78f,
            descriptionTa = "மோசேக்குப் பத்துக் கற்பனைகளும் உடன்படிக்கையும் அருளப்பட்ட மலை.",
            descriptionEn = "Sacred peak where God gave Moses the Ten Commandments and the Tabernacle pattern.",
            keywords = listOf("sinai", "horeb", "wilderness", "சீனாய்", "ஓரேப்", "வனாந்தர"),
            keyRefs = listOf(VerseRef(2, 19, 20), VerseRef(2, 20, 1))
        ),
        BiblePlace(
            id = "corinth",
            nameTa = "கொரிந்து",
            nameEn = "Corinth",
            regionTa = "கிரேக்கம் (அகாயா)",
            regionEn = "Achaia, Greece",
            coordinatesLabel = "37.90° N, 22.88° E",
            mapX = 0.25f,
            mapY = 0.34f,
            descriptionTa = "அப்போஸ்தலர் பவுல் 18 மாதங்கள் ஊழியம் செய்து 1 கொரிந்தியர் நிருபம் (அன்பின் அதிகாரம் 13) எழுதிய துறைமுக நகரம்.",
            descriptionEn = "Bustling Greek port where Paul ministered and later wrote the great Love chapter (1 Corinthians 13).",
            keywords = listOf("corinth", "greece", "achaia", "கொரிந்து", "அன்பு", "charity"),
            keyRefs = listOf(VerseRef(44, 18, 1), VerseRef(46, 13, 13))
        ),
        BiblePlace(
            id = "rome",
            nameTa = "ரோமாபுரி",
            nameEn = "Rome",
            regionTa = "இத்தாலி",
            regionEn = "Italy",
            coordinatesLabel = "41.90° N, 12.49° E",
            mapX = 0.08f,
            mapY = 0.20f,
            descriptionTa = "பவுல் சுவிசேஷம் பிரசங்கித்த உலகப் பேரரசின் தலைநகரம் (ரோமர் நிருபம்).",
            descriptionEn = "Capital of the Roman Empire where Paul proclaimed the Gospel and wrote prison epistles.",
            keywords = listOf("rome", "roman", "caesar", "ரோம்", "ரோமர்", "இராயன்"),
            keyRefs = listOf(VerseRef(45, 1, 7), VerseRef(44, 28, 16))
        ),
        BiblePlace(
            id = "babylon",
            nameTa = "பாபிலோன்",
            nameEn = "Babylon",
            regionTa = "கல்தேயா",
            regionEn = "Chaldea",
            coordinatesLabel = "32.54° N, 44.42° E",
            mapX = 0.79f,
            mapY = 0.50f,
            descriptionTa = "தானியேலும் யூதர்களும் சிறையிருப்பிலிருந்த மாபெரும் நதி நகரம்.",
            descriptionEn = "Great Euphrates metropolis of the Babylonian exile and Daniel's faithful witness.",
            keywords = listOf("babylon", "chaldea", "பாபிலோன்", "கல்தேய"),
            keyRefs = listOf(VerseRef(27, 1, 1), VerseRef(19, 137, 1))
        )
    )

    fun findPlacesForVerse(
        textTa: String,
        textEn: String,
        bookId: Int,
        chapter: Int,
        verse: Int
    ): List<BiblePlace> {
        val combined = "$textTa $textEn".lowercase(Locale.ROOT)
        val matched = biblePlaces.filter { p ->
            p.keyRefs.any { it.bookId == bookId && it.chapter == chapter && it.verse == verse } ||
                p.keywords.any { kw -> combined.contains(kw.lowercase(Locale.ROOT)) }
        }
        if (matched.isNotEmpty()) return matched

        // Contextual default place for the book/chapter so tapping the map always opens relevant geography
        val fallbackId = when (bookId) {
            1 -> "eden"
            2, 3, 4 -> "sinai"
            19 -> if (chapter == 23) "bethlehem" else "jerusalem"
            27 -> "babylon"
            40, 41 -> "galilee"
            43 -> "jerusalem"
            45 -> "rome"
            46, 47 -> "corinth"
            else -> "jerusalem"
        }
        return listOfNotNull(biblePlaces.firstOrNull { it.id == fallbackId })
    }
}
