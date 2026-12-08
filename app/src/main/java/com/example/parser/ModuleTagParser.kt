package com.example.parser

import java.util.Locale

/**
 * Pure Kotlin parser for MyBible and MySword inline markup tags.
 * Supports:
 * - MyBible: <t>heading</t>, <i>italic</i>, <J>Jesus words</J>, <S>H430</S>,
 *            <e>emphasis</e>, <f>footnote</f>, <n>note</n>, <pb/>
 * - MySword: <TS>heading</TS>/<Ts>, <FI>italic</Fi>, <FR>Jesus words</Fr>,
 *            <WH430>, <WG26>, <WT...>, <RF>footnote</Rf>, <CM> paragraph break
 * - HTML entities & stray HTML tags in commentary/dictionary previews.
 */
object ModuleTagParser {

    private val tagOrTextRegex = Regex(
        """(<pb\s*/?>|<CM>|<t>.*?</t>|<TS\d*>.*?</?TS\d*>|<f>.*?</f>|<RF>.*?</?RF>|</?[iJe]>|</?F[IRir]>|<n>.*?</n>|<S>.*?</S>|<W[HG]\d+[a-zA-Z]?>|<WT[^>]+>)""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )

    private val htmlTagRegex = Regex("<[^>]+>")
    private val multiSpaceRegex = Regex("[ \\t]+")

    fun parseVerse(raw: String): ParsedVerseContent {
        if (raw.isBlank()) {
            return ParsedVerseContent("", emptyList(), emptyList(), emptyList(), emptyList())
        }

        val normalized = decodeHtmlEntities(raw)
        val spans = mutableListOf<VerseSpan>()
        val strongsList = mutableListOf<String>()
        val footnotesList = mutableListOf<String>()
        val headingsList = mutableListOf<String>()
        val plainBuilder = StringBuilder()

        var isItalic = false
        var isRedLetter = false
        var isEmphasis = false
        var cursor = 0
        var footnoteIndex = 1

        val matches = tagOrTextRegex.findAll(normalized)
        for (match in matches) {
            if (match.range.first > cursor) {
                val chunk = stripRemainingTags(normalized.substring(cursor, match.range.first))
                if (chunk.isNotEmpty()) {
                    spans.add(
                        VerseSpan.Text(
                            content = chunk,
                            isItalic = isItalic,
                            isRedLetter = isRedLetter,
                            isEmphasis = isEmphasis
                        )
                    )
                    plainBuilder.append(chunk)
                }
            }

            val token = match.value
            val lower = token.lowercase(Locale.ROOT)
            when {
                lower.startsWith("<pb") || lower == "<cm>" -> {
                    spans.add(VerseSpan.ParagraphBreak)
                    plainBuilder.append('\n')
                }

                lower.startsWith("<t>") || lower.startsWith("<ts") -> {
                    val inner = stripRemainingTags(
                        token.replace(Regex("</?(?:t|ts\\d*)>", RegexOption.IGNORE_CASE), "")
                    ).trim()
                    if (inner.isNotEmpty()) {
                        headingsList.add(inner)
                        spans.add(VerseSpan.Text(content = inner, isHeading = true))
                    }
                }

                lower.startsWith("<f>") || lower.startsWith("<rf>") -> {
                    val inner = stripRemainingTags(
                        token.replace(Regex("</?(?:f|rf)>", RegexOption.IGNORE_CASE), "")
                    ).trim()
                    if (inner.isNotEmpty()) {
                        val marker = footnoteIndex.toString()
                        footnoteIndex++
                        footnotesList.add(inner)
                        spans.add(VerseSpan.Footnote(marker = marker, text = inner))
                    }
                }

                lower.startsWith("<n>") -> {
                    val inner = stripRemainingTags(
                        token.replace(Regex("</?n>", RegexOption.IGNORE_CASE), "")
                    ).trim()
                    if (inner.isNotEmpty()) {
                        footnotesList.add(inner)
                        spans.add(VerseSpan.Note(text = inner))
                    }
                }

                lower.startsWith("<s>") -> {
                    val rawCode = token.replace(Regex("</?s>", RegexOption.IGNORE_CASE), "").trim()
                    val code = normalizeStrongs(rawCode)
                    if (code.isNotEmpty()) {
                        strongsList.add(code)
                        spans.add(VerseSpan.StrongsTag(code))
                    }
                }

                lower.startsWith("<wh") || lower.startsWith("<wg") -> {
                    val prefix = if (lower.startsWith("<wh")) "H" else "G"
                    val digits = token.substring(3, token.length - 1).trim()
                    if (digits.isNotEmpty()) {
                        val code = "$prefix$digits"
                        strongsList.add(code)
                        spans.add(VerseSpan.StrongsTag(code))
                    }
                }

                lower.startsWith("<wt") -> {
                    // MySword morphology tag: omit from visible scripture text
                }

                lower == "<i>" || token == "<FI>" -> isItalic = true
                lower == "</i>" || token == "<Fi>" || lower == "</fi>" -> isItalic = false
                lower == "<j>" || token == "<FR>" -> isRedLetter = true
                lower == "</j>" || token == "<Fr>" || lower == "</fr>" -> isRedLetter = false
                lower == "<e>" -> isEmphasis = true
                lower == "</e>" -> isEmphasis = false
            }

            cursor = match.range.last + 1
        }

        if (cursor < normalized.length) {
            val tail = stripRemainingTags(normalized.substring(cursor))
            if (tail.isNotEmpty()) {
                spans.add(
                    VerseSpan.Text(
                        content = tail,
                        isItalic = isItalic,
                        isRedLetter = isRedLetter,
                        isEmphasis = isEmphasis
                    )
                )
                plainBuilder.append(tail)
            }
        }

        val plain = plainBuilder.toString()
            .replace(multiSpaceRegex, " ")
            .trim()

        return ParsedVerseContent(
            plainText = plain,
            spans = spans,
            strongsCodes = strongsList.distinct(),
            footnotes = footnotesList,
            headings = headingsList
        )
    }

    fun htmlToPlainPreview(html: String, maxChars: Int = 220): String {
        val withBreaks = html
            .replace(Regex("<br\\s*/?>|</p>|</div>|</li>", RegexOption.IGNORE_CASE), " ")
        val clean = stripRemainingTags(decodeHtmlEntities(withBreaks))
            .replace(Regex("\\s+"), " ")
            .trim()
        return if (clean.length > maxChars) clean.take(maxChars).trimEnd() + "…" else clean
    }

    fun normalizeStrongs(raw: String): String {
        val trimmed = raw.trim().uppercase(Locale.ROOT)
        if (trimmed.isEmpty()) return ""
        return when {
            trimmed.startsWith("H") || trimmed.startsWith("G") -> trimmed
            trimmed.all { it.isDigit() } -> "S$trimmed"
            else -> trimmed
        }
    }

    fun extractCrossReferences(text: String): List<String> {
        val refs = mutableListOf<String>()
        // Strong's codes e.g. H430, G26
        Regex("\\b[HG]\\d{1,4}\\b").findAll(text).forEach { refs.add(it.value.uppercase(Locale.ROOT)) }
        // Scripture refs e.g. John 3:16, Gen 1:1, 1 Cor 13:4
        Regex("\\b(?:[1-3]\\s)?[A-Z][a-z]{2,14}\\s\\d{1,3}:\\d{1,3}(?:-\\d{1,3})?\\b")
            .findAll(text)
            .forEach { refs.add(it.value) }
        return refs.distinct()
    }

    private fun stripRemainingTags(input: String): String =
        input.replace(htmlTagRegex, "")

    private fun decodeHtmlEntities(input: String): String =
        input.replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&nbsp;", " ")
            .replace("&mdash;", "—")
            .replace("&ndash;", "–")
}
