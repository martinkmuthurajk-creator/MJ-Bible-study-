package com.example

import com.example.data.BibleEnrichmentCatalog
import com.example.data.BundledNatureDictionaryBuilder
import com.example.data.FullTamilOvInstaller
import com.example.data.GoogleDriveModuleFetcher
import com.example.data.NatureCategory
import com.example.model.BibleCatalog
import com.example.model.Testament
import com.example.parser.ModuleTagParser
import com.example.parser.VerseSpan
import com.example.ui.components.extractBase64PayloadsFromHtml
import com.example.ui.components.extractRelativeImgSrcsFromHtml
import com.example.ui.components.matchCatalogNatureEntryForTopic
import com.example.ui.components.stripAllImgTags
import com.example.ui.components.stripDataImgTags
import com.example.ui.components.tokenizeVerseWords
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun bibleCatalog_has66BooksAndValidMyBibleNumbers() {
        assertEquals(66, BibleCatalog.books.size)
        assertEquals(39, BibleCatalog.books.count { it.testament == Testament.OLD })
        assertEquals(27, BibleCatalog.books.count { it.testament == Testament.NEW })
        assertEquals(1189, BibleCatalog.books.sumOf { it.chaptersCount })

        assertEquals(10, BibleCatalog.toMyBibleNumber(1))    // Genesis
        assertEquals(190, BibleCatalog.toMyBibleNumber(17))  // Esther
        assertEquals(230, BibleCatalog.toMyBibleNumber(19))  // Psalms
        assertEquals(470, BibleCatalog.toMyBibleNumber(40))  // Matthew
        assertEquals(730, BibleCatalog.toMyBibleNumber(66))  // Revelation

        assertEquals(19, BibleCatalog.fromMyBibleNumber(230)?.id)
        assertEquals(43, BibleCatalog.fromMyBibleNumber(500)?.id)
        assertEquals(66, BibleCatalog.fromMyBibleNumber(730)?.id)
    }

    @Test
    fun moduleTagParser_parsesMyBibleTagsAndTamilUnicode() {
        val raw = "<t>சிருஷ்டிப்பு</t>ஆதியிலே <S>H430</S>தேவன் <i>வானத்தையும்</i> " +
            "<J>பூமியையும்</J> <e>சிருஷ்டித்தார்</e>.<f>எபிரெய அடிக்குறிப்பு</f><n>ஆய்வுக் குறிப்பு</n><pb/>"

        val parsed = ModuleTagParser.parseVerse(raw)

        assertEquals(listOf("சிருஷ்டிப்பு"), parsed.headings)
        assertEquals(listOf("H430"), parsed.strongsCodes)
        assertEquals(listOf("எபிரெய அடிக்குறிப்பு", "ஆய்வுக் குறிப்பு"), parsed.footnotes)
        assertTrue(parsed.plainText.contains("ஆதியிலே தேவன் வானத்தையும் பூமியையும் சிருஷ்டித்தார்."))
        assertTrue(parsed.spans.any { it is VerseSpan.Text && it.isItalic })
        assertTrue(parsed.spans.any { it is VerseSpan.Text && it.isRedLetter })
        assertTrue(parsed.spans.any { it is VerseSpan.Text && it.isEmphasis })
        assertTrue(parsed.spans.contains(VerseSpan.ParagraphBreak))
    }

    @Test
    fun moduleTagParser_parsesMySwordTagsStrongsAndMorphology() {
        val raw = "<TS>Sermon on the Mount</TS>For <FI>God<Fi> <WH430> <WTN-NSM> " +
            "<FR>loved the world<Fr> <WG26> <RF>Or: so loved<Rf><CM>"

        val parsed = ModuleTagParser.parseVerse(raw)

        assertEquals(listOf("Sermon on the Mount"), parsed.headings)
        assertEquals(listOf("H430", "G26"), parsed.strongsCodes)
        assertEquals(listOf("Or: so loved"), parsed.footnotes)
        assertTrue(parsed.plainText.contains("For God loved the world"))
        assertTrue(parsed.spans.any { it is VerseSpan.Text && it.isRedLetter && it.content.contains("loved") })
        assertTrue(parsed.spans.contains(VerseSpan.ParagraphBreak))
    }

    @Test
    fun moduleTagParser_stripsHtmlAndExtractsCrossReferences() {
        val html = "<p>See <b>John 3:16</b>, Gen 1:1, and Strong's <i>H430</i> &amp; <b>G26</b>.</p>"
        val preview = ModuleTagParser.htmlToPlainPreview(html)
        assertEquals("See John 3:16, Gen 1:1, and Strong's H430 & G26.", preview)

        val refs = ModuleTagParser.extractCrossReferences(preview)
        assertTrue("H430" in refs)
        assertTrue("G26" in refs)
        assertTrue("John 3:16" in refs)
        assertTrue("Gen 1:1" in refs)
    }

    @Test
    fun enrichmentCatalog_matchesPlantsObjectsAnimalsCrossRefsAndAtlas() {
        val gen1_1 = BibleEnrichmentCatalog.findNatureForVerse(
            "ஆதியிலே தேவன் வானத்தையும் பூமியையும் சிருஷ்டித்தார்.",
            "In the beginning God created the heaven and the earth.",
            1, 1, 1
        )
        assertTrue(gen1_1.objects.isNotEmpty())

        val ps23_1 = BibleEnrichmentCatalog.findNatureForVerse(
            "கர்த்தர் என் மேய்ப்பராயிருக்கிறார்; நான் தாழ்ச்சியடையேன்.",
            "The LORD is my shepherd; I shall not want.",
            19, 23, 1
        )
        assertTrue(ps23_1.animals.isNotEmpty())

        val ps23_2 = BibleEnrichmentCatalog.findNatureForVerse(
            "அவர் என்னைப் புல்லுள்ள இடங்களில் மேய்த்து...",
            "He maketh me to lie down in green pastures...",
            19, 23, 2
        )
        assertTrue(ps23_2.plants.isNotEmpty())

        assertEquals(3, BundledNatureDictionaryBuilder.inbuiltSpecs.size)
        assertTrue(BibleEnrichmentCatalog.searchNatureEntries(NatureCategory.PLANT, "cedar").isNotEmpty())
        assertTrue(BibleEnrichmentCatalog.searchNatureEntries(NatureCategory.OBJECT, "manger").isNotEmpty())
        assertTrue(BibleEnrichmentCatalog.searchNatureEntries(NatureCategory.ANIMAL, "ஒட்டகம்").isNotEmpty())

        val xrefs = BibleEnrichmentCatalog.getCrossReferencesForVerse(43, 3, 16)
        assertTrue(xrefs.size >= 2)

        val places = BibleEnrichmentCatalog.findPlacesForVerse(
            "எருசலேமிலே...",
            "In Jerusalem...",
            43, 3, 1
        )
        assertTrue(places.any { it.id == "jerusalem" })

        val words = tokenizeVerseWords("ஆதியிலே தேவன் வானத்தையும் பூமியையும் சிருஷ்டித்தார்.")
        assertEquals(5, words.size)
        assertEquals("தேவன்", words[1])
    }

    @Test
    fun googleDriveFetcher_extractsFolderAndFilesFromHtml() {
        val folderId = GoogleDriveModuleFetcher.extractDriveFolderId(
            GoogleDriveModuleFetcher.DEFAULT_DRIVE_FOLDER_URL
        )
        assertEquals("1mfpWbctVY-b2OUkx_QaZpBMDNwxrvV8F", folderId)

        val fileId = GoogleDriveModuleFetcher.extractDriveFileId(
            "https://drive.google.com/file/d/1AbCdEfGhIjKlMnOpQrStUvWxYz/view?usp=sharing"
        )
        assertEquals("1AbCdEfGhIjKlMnOpQrStUvWxYz", fileId)

        val sampleHtml = """
            <div class="flip-entry" id="entry-1AbCdEfGhIjKlMnOp123">
              <div class="flip-entry-title">Plants_TA.SQLite3</div>
            </div>
            <div class="flip-entry" id="entry-2XyZaBcDeFgHiJkLm456">
              <div class="flip-entry-title">Animals.dct.mybible</div>
            </div>
        """.trimIndent()
        val parsed = GoogleDriveModuleFetcher.parseEmbeddedFolderHtml(sampleHtml)
        assertEquals(2, parsed.size)
        assertEquals("Plants_TA.SQLite3", parsed[0].name)
        assertEquals("Animals.dct.mybible", parsed[1].name)
    }

    @Test
    fun fullTamilOvInstaller_parsesManifestAndBookJson() {
        val stringManifest = """["Genesis", "Exodus", "1 Samuel", "Revelation"]"""
        assertEquals(
            listOf("Genesis", "Exodus", "1 Samuel", "Revelation"),
            FullTamilOvInstaller.parseBooksManifestJson(stringManifest)
        )

        val objectManifest = """[
            {"book": {"english": "Genesis", "tamil": "ஆதியாகமம்"}},
            {"book": {"english": "Song of Songs", "tamil": "உன்னதப்பாட்டு"}}
        ]"""
        assertEquals(
            listOf("Genesis", "Song of Songs"),
            FullTamilOvInstaller.parseBooksManifestJson(objectManifest)
        )

        val bookJson = """
            {
              "book": {"english": "Genesis"},
              "chapters": [
                {
                  "chapter": "1",
                  "verses": [
                    {"verse": "1", "text": "ஆதியிலே தேவன் வானத்தையும் பூமியையும் சிருஷ்டித்தார்."}
                  ]
                },
                {
                  "chapter": 2,
                  "verses": [
                    {"verse": 7, "text": "தேவனாகிய கர்த்தர் மனுஷனை பூமியின் மண்ணினாலே உருவாக்கி"}
                  ]
                }
              ]
            }
        """.trimIndent()
        val verses = FullTamilOvInstaller.parseBookJsonToVerses(bookJson)
        assertEquals(2, verses.size)
        assertEquals(1, verses[0].chapter)
        assertEquals(1, verses[0].verse)
        assertTrue(verses[0].text.contains("சிருஷ்டித்தார்"))
        assertEquals(2, verses[1].chapter)
        assertEquals(7, verses[1].verse)
    }

    @Test
    fun natureArtwork_matchesDictionaryTopicsAndExtractsHtmlImages() {
        assertEquals("plant_olive", matchCatalogNatureEntryForTopic("Olive Tree • ஒலிவ மரம்")?.id)
        assertEquals("obj_salt_light", matchCatalogNatureEntryForTopic("Salt & Lampstand (Menorah) • உப்பு & குத்துவிளக்கு")?.id)
        assertEquals("animal_sheep_shepherd", matchCatalogNatureEntryForTopic("Sheep & Lamb • ஆடு / ஆட்டுக்குட்டி")?.id)

        val htmlWithImage = """<p>Olive branch</p><img src="data:image/png;base64,iVBORw0KGgoAAAANS==" /><p>Peace</p>"""
        val payloads = extractBase64PayloadsFromHtml(htmlWithImage)
        assertEquals(listOf("iVBORw0KGgoAAAANS=="), payloads)
        assertEquals("<p>Olive branch</p><p>Peace</p>", stripDataImgTags(htmlWithImage))
    }

    @Test
    fun myswordImagesAndDriveFileLink_parseCorrectly() {
        val myswordFileId = GoogleDriveModuleFetcher.extractDriveFileId(
            "https://drive.google.com/file/d/1TwKA6J2wUTnJFbdsNnQ88K1YDX0W3rWb/view?usp=drivesdk"
        )
        assertEquals("1TwKA6J2wUTnJFbdsNnQ88K1YDX0W3rWb", myswordFileId)

        val htmlWithMixedImages =
            """<p>See</p><img src="images/olive.jpg" /><img src="data:image/png;base64,ABC==" />"""
        val relativeSrcs = extractRelativeImgSrcsFromHtml(htmlWithMixedImages)
        assertEquals(listOf("images/olive.jpg"), relativeSrcs)
        assertEquals("<p>See</p>", stripAllImgTags(htmlWithMixedImages))
    }
}
