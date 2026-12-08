package com.example.model

enum class Testament {
    OLD,
    NEW
}

data class BibleBook(
    val id: Int,             // Canonical 1..66 (also MySword book number)
    val myBibleNumber: Int,  // MyBible standardized number (10..730)
    val tamilName: String,
    val englishName: String,
    val tamilAbbr: String,
    val englishAbbr: String,
    val testament: Testament,
    val chaptersCount: Int
)

object BibleCatalog {
    val books: List<BibleBook> = listOf(
        // Old Testament (39 books)
        BibleBook(1, 10, "ஆதியாகமம்", "Genesis", "ஆதி", "Gen", Testament.OLD, 50),
        BibleBook(2, 20, "யாத்திராகமம்", "Exodus", "யாத்", "Exo", Testament.OLD, 40),
        BibleBook(3, 30, "லேவியராகமம்", "Leviticus", "லேவி", "Lev", Testament.OLD, 27),
        BibleBook(4, 40, "எண்ணாகமம்", "Numbers", "எண்", "Num", Testament.OLD, 36),
        BibleBook(5, 50, "உபாகமம்", "Deuteronomy", "உபா", "Deu", Testament.OLD, 34),
        BibleBook(6, 60, "யோசுவா", "Joshua", "யோசு", "Jos", Testament.OLD, 24),
        BibleBook(7, 70, "நியாயாதிபதிகள்", "Judges", "நியா", "Jdg", Testament.OLD, 21),
        BibleBook(8, 80, "ரூத்", "Ruth", "ரூத்", "Rut", Testament.OLD, 4),
        BibleBook(9, 90, "1 சாமுவேல்", "1 Samuel", "1 சாமு", "1Sa", Testament.OLD, 31),
        BibleBook(10, 100, "2 சாமுவேல்", "2 Samuel", "2 சாமு", "2Sa", Testament.OLD, 24),
        BibleBook(11, 110, "1 இராஜாக்கள்", "1 Kings", "1 இரா", "1Ki", Testament.OLD, 22),
        BibleBook(12, 120, "2 இராஜாக்கள்", "2 Kings", "2 இரா", "2Ki", Testament.OLD, 25),
        BibleBook(13, 130, "1 நாளாகமம்", "1 Chronicles", "1 நாளா", "1Ch", Testament.OLD, 29),
        BibleBook(14, 140, "2 நாளாகமம்", "2 Chronicles", "2 நாளா", "2Ch", Testament.OLD, 36),
        BibleBook(15, 150, "எஸ்றா", "Ezra", "எஸ்", "Ezr", Testament.OLD, 10),
        BibleBook(16, 160, "நெகேமியா", "Nehemiah", "நெகே", "Neh", Testament.OLD, 13),
        BibleBook(17, 190, "எஸ்தர்", "Esther", "எஸ்த", "Est", Testament.OLD, 10),
        BibleBook(18, 220, "யோபு", "Job", "யோபு", "Job", Testament.OLD, 42),
        BibleBook(19, 230, "சங்கீதம்", "Psalms", "சங்", "Psa", Testament.OLD, 150),
        BibleBook(20, 240, "நீதிமொழிகள்", "Proverbs", "நீதி", "Pro", Testament.OLD, 31),
        BibleBook(21, 250, "பிரசங்கி", "Ecclesiastes", "பிர", "Ecc", Testament.OLD, 12),
        BibleBook(22, 260, "உன்னதப்பாட்டு", "Song of Solomon", "உன்", "Sng", Testament.OLD, 8),
        BibleBook(23, 290, "ஏசாயா", "Isaiah", "ஏசா", "Isa", Testament.OLD, 66),
        BibleBook(24, 300, "எரேமியா", "Jeremiah", "எரே", "Jer", Testament.OLD, 52),
        BibleBook(25, 310, "புலம்பல்", "Lamentations", "புல", "Lam", Testament.OLD, 5),
        BibleBook(26, 330, "எசேக்கியேல்", "Ezekiel", "எசே", "Eze", Testament.OLD, 48),
        BibleBook(27, 340, "தானியேல்", "Daniel", "தானி", "Dan", Testament.OLD, 12),
        BibleBook(28, 350, "ஓசியா", "Hosea", "ஓசி", "Hos", Testament.OLD, 14),
        BibleBook(29, 360, "யோவேல்", "Joel", "யோவே", "Joe", Testament.OLD, 3),
        BibleBook(30, 370, "ஆமோஸ்", "Amos", "ஆமோ", "Amo", Testament.OLD, 9),
        BibleBook(31, 380, "ஒபதியா", "Obadiah", "ஒப", "Oba", Testament.OLD, 1),
        BibleBook(32, 390, "யோனா", "Jonah", "யோனா", "Jon", Testament.OLD, 4),
        BibleBook(33, 400, "மீகா", "Micah", "மீகா", "Mic", Testament.OLD, 7),
        BibleBook(34, 410, "நாகூம்", "Nahum", "நாகூ", "Nah", Testament.OLD, 3),
        BibleBook(35, 420, "ஆபகூக்", "Habakkuk", "ஆப", "Hab", Testament.OLD, 3),
        BibleBook(36, 430, "செப்பனியா", "Zephaniah", "செப்", "Zep", Testament.OLD, 3),
        BibleBook(37, 440, "ஆகாய்", "Haggai", "ஆகா", "Hag", Testament.OLD, 2),
        BibleBook(38, 450, "சகரியா", "Zechariah", "சக", "Zec", Testament.OLD, 14),
        BibleBook(39, 460, "மல்கியா", "Malachi", "மல்", "Mal", Testament.OLD, 4),

        // New Testament (27 books)
        BibleBook(40, 470, "மத்தேயு", "Matthew", "மத்", "Mat", Testament.NEW, 28),
        BibleBook(41, 480, "மாற்கு", "Mark", "மாற்", "Mrk", Testament.NEW, 16),
        BibleBook(42, 490, "லூக்கா", "Luke", "லூக்", "Luk", Testament.NEW, 24),
        BibleBook(43, 500, "யோவான்", "John", "யோவா", "Joh", Testament.NEW, 21),
        BibleBook(44, 510, "அப்போஸ்தலர்", "Acts", "அப்", "Act", Testament.NEW, 28),
        BibleBook(45, 520, "ரோமர்", "Romans", "ரோ", "Rom", Testament.NEW, 16),
        BibleBook(46, 530, "1 கொரிந்தியர்", "1 Corinthians", "1 கொரி", "1Co", Testament.NEW, 16),
        BibleBook(47, 540, "2 கொரிந்தியர்", "2 Corinthians", "2 கொரி", "2Co", Testament.NEW, 13),
        BibleBook(48, 550, "கலாத்தியர்", "Galatians", "கலா", "Gal", Testament.NEW, 6),
        BibleBook(49, 560, "எபேசியர்", "Ephesians", "எபே", "Eph", Testament.NEW, 6),
        BibleBook(50, 570, "பிலிப்பியர்", "Philippians", "பிலி", "Php", Testament.NEW, 4),
        BibleBook(51, 580, "கொலோசெயர்", "Colossians", "கொலோ", "Col", Testament.NEW, 4),
        BibleBook(52, 590, "1 தெசலோனிக்கேயர்", "1 Thessalonians", "1 தெச", "1Th", Testament.NEW, 5),
        BibleBook(53, 600, "2 தெசலோனிக்கேயர்", "2 Thessalonians", "2 தெச", "2Th", Testament.NEW, 3),
        BibleBook(54, 610, "1 தீமோத்தேயு", "1 Timothy", "1 தீமோ", "1Ti", Testament.NEW, 6),
        BibleBook(55, 620, "2 தீமோத்தேயு", "2 Timothy", "2 தீமோ", "2Ti", Testament.NEW, 4),
        BibleBook(56, 630, "தீத்து", "Titus", "தீத்", "Tit", Testament.NEW, 3),
        BibleBook(57, 640, "பிலேமோன்", "Philemon", "பிலே", "Phm", Testament.NEW, 1),
        BibleBook(58, 650, "எபிரெயர்", "Hebrews", "எபி", "Heb", Testament.NEW, 13),
        BibleBook(59, 660, "யாக்கோபு", "James", "யாக்", "Jas", Testament.NEW, 5),
        BibleBook(60, 670, "1 பேதுரு", "1 Peter", "1 பேது", "1Pe", Testament.NEW, 5),
        BibleBook(61, 680, "2 பேதுரு", "2 Peter", "2 பேது", "2Pe", Testament.NEW, 3),
        BibleBook(62, 690, "1 யோவான்", "1 John", "1 யோவா", "1Jn", Testament.NEW, 5),
        BibleBook(63, 700, "2 யோவான்", "2 John", "2 யோவா", "2Jn", Testament.NEW, 1),
        BibleBook(64, 710, "3 யோவான்", "3 John", "3 யோவா", "3Jn", Testament.NEW, 1),
        BibleBook(65, 720, "யூதா", "Jude", "யூதா", "Jud", Testament.NEW, 1),
        BibleBook(66, 730, "வெளிப்படுத்தின விசேஷம்", "Revelation", "வெளி", "Rev", Testament.NEW, 22)
    )

    private val byId = books.associateBy { it.id }
    private val byMyBible = books.associateBy { it.myBibleNumber }

    fun getBook(id: Int): BibleBook = byId[id] ?: books.first()

    fun fromMyBibleNumber(number: Int): BibleBook? =
        byMyBible[number] ?: byId[number]

    fun toMyBibleNumber(canonicalBookId: Int): Int =
        byId[canonicalBookId]?.myBibleNumber ?: (canonicalBookId * 10)
}
