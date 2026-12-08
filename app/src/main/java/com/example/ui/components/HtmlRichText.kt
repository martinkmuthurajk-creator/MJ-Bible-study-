package com.example.ui.components

import android.text.method.LinkMovementMethod
import android.widget.TextView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.text.HtmlCompat
import com.example.parser.ModuleTagParser

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RichHtmlContent(
    html: String,
    fontSizeSp: Float = 16f,
    onCrossRefClick: ((String) -> Unit)? = null,
    moduleFilePath: String? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val textColorArgb = MaterialTheme.colorScheme.onSurface.toArgb()
    val linkColorArgb = MaterialTheme.colorScheme.primary.toArgb()
    val embeddedBitmaps = remember(html, moduleFilePath) {
        decodeHtmlEmbeddedBitmaps(html = html, context = context, moduleFilePath = moduleFilePath)
    }
    val cleanedHtml = remember(html) { stripAllImgTags(html) }
    val refs = remember(cleanedHtml) {
        ModuleTagParser.extractCrossReferences(ModuleTagParser.htmlToPlainPreview(cleanedHtml, 5000))
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (embeddedBitmaps.isNotEmpty()) {
            embeddedBitmaps.forEachIndexed { idx, bmp ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Image(
                        bitmap = bmp,
                        contentDescription = "Dictionary Illustration ${idx + 1}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }
            }
        }

        AndroidView(
            modifier = Modifier.fillMaxWidth(),
            factory = { ctx ->
                TextView(ctx).apply {
                    movementMethod = LinkMovementMethod.getInstance()
                    setLineSpacing(4f, 1.32f)
                }
            },
            update = { tv ->
                tv.textSize = fontSizeSp
                tv.setTextColor(textColorArgb)
                tv.setLinkTextColor(linkColorArgb)
                tv.text = HtmlCompat.fromHtml(cleanedHtml, HtmlCompat.FROM_HTML_MODE_COMPACT)
            }
        )

        if (refs.isNotEmpty() && onCrossRefClick != null) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(top = 4.dp)
            ) {
                refs.take(12).forEach { ref ->
                    AssistChip(
                        onClick = { onCrossRefClick(ref) },
                        label = { Text(ref, style = MaterialTheme.typography.labelMedium) }
                    )
                }
            }
        }
    }
}
