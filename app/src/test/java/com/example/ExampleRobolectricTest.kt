package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.model.BibleCatalog
import com.example.model.Testament
import com.example.parser.ModuleFormat
import com.example.parser.ModuleType
import com.example.parser.SqliteModuleReader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    @Test
    fun appNameMatchesMjBibleStudyTitle() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("MJ Bible Study", context.getString(R.string.app_name))
    }

    @Test
    fun bibleCatalogContainsAll66CanonicalBooks() {
        assertEquals(66, BibleCatalog.books.size)
        assertEquals(39, BibleCatalog.books.count { it.testament == Testament.OLD })
        assertEquals(27, BibleCatalog.books.count { it.testament == Testament.NEW })
    }

    @Test
    fun bundledMyBibleAndMySwordSamplesInspectAndReadCleanly() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val cacheDir = context.cacheDir

        val tamilFile = File(cacheDir, "test_tamil.SQLite3")
        context.assets.open("modules/TamilOV.SQLite3").use { inp ->
            tamilFile.outputStream().use { out -> inp.copyTo(out) }
        }
        val tamilInfo = SqliteModuleReader.inspectModule(tamilFile)
        assertEquals(ModuleFormat.MYBIBLE, tamilInfo.format)
        assertEquals(ModuleType.BIBLE, tamilInfo.type)

        val gen1 = SqliteModuleReader.readBibleChapter(tamilFile, ModuleFormat.MYBIBLE, 1, 1)
        assertTrue(gen1.isNotEmpty())

        val kjvFile = File(cacheDir, "test_kjv.bbl.mybible")
        context.assets.open("modules/KJV_Strongs.bbl.mybible").use { inp ->
            kjvFile.outputStream().use { out -> inp.copyTo(out) }
        }
        val kjvInfo = SqliteModuleReader.inspectModule(kjvFile)
        assertEquals(ModuleFormat.MYSWORD, kjvInfo.format)
        assertEquals(ModuleType.BIBLE, kjvInfo.type)
    }
}
