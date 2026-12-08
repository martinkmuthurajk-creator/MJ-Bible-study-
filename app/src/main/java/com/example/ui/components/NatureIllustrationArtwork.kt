package com.example.ui.components

import android.content.Context
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.BibleEnrichmentCatalog
import com.example.data.NatureCategory
import com.example.data.NatureEntry
import com.example.model.AppLanguage
import com.example.parser.SqliteModuleReader
import com.example.ui.t
import java.io.File
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

@DrawableRes
fun categoryDrawableRes(category: NatureCategory): Int = when (category) {
    NatureCategory.PLANT -> R.drawable.img_nature_plants_1796665517480
    NatureCategory.OBJECT -> R.drawable.img_nature_objects_1796665520317
    NatureCategory.ANIMAL -> R.drawable.img_nature_animals_1796665519638
}

fun matchCatalogNatureEntryForTopic(topic: String): NatureEntry? {
    val clean = topic.trim().lowercase(Locale.ROOT)
    if (clean.isEmpty()) return null
    return BibleEnrichmentCatalog.natureEntries.firstOrNull { entry ->
        clean.contains(entry.nameEn.lowercase(Locale.ROOT)) ||
            clean.contains(entry.nameTa.lowercase(Locale.ROOT)) ||
            entry.nameEn.lowercase(Locale.ROOT) == clean ||
            entry.nameTa.lowercase(Locale.ROOT) == clean
    }
}

private val imgTagDataRegex = Regex(
    """<img[^>]*src\s*=\s*["']data:image/[^;]+;base64,([^"']+)["'][^>]*>""",
    RegexOption.IGNORE_CASE
)

private val anyImgTagRegex = Regex(
    """<img[^>]*src\s*=\s*["']([^"']+)["'][^>]*>""",
    RegexOption.IGNORE_CASE
)

fun extractBase64PayloadsFromHtml(html: String): List<String> =
    imgTagDataRegex.findAll(html).map { it.groupValues[1].trim() }.filter { it.isNotEmpty() }.toList()

fun extractRelativeImgSrcsFromHtml(html: String): List<String> =
    anyImgTagRegex.findAll(html)
        .map { it.groupValues[1].trim() }
        .filter { it.isNotEmpty() && !it.startsWith("data:", ignoreCase = true) && !it.startsWith("http", ignoreCase = true) }
        .toList()

fun stripDataImgTags(html: String): String =
    imgTagDataRegex.replace(html, "")

fun stripAllImgTags(html: String): String =
    anyImgTagRegex.replace(html, "")

fun decodeHtmlEmbeddedBitmaps(
    html: String,
    context: Context? = null,
    moduleFilePath: String? = null
): List<ImageBitmap> {
    val bitmaps = mutableListOf<ImageBitmap>()

    // 1. Inline data:image/...;base64 payloads
    extractBase64PayloadsFromHtml(html).forEach { payload ->
        runCatching {
            val cleaned = payload.replace("\n", "").replace("\r", "")
            val bytes = Base64.decode(cleaned, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()?.let { bitmaps.add(it) }
        }
    }

    // 2. Relative <img src="imagename.jpg"> from ZIP extracted media/ OR SQLite BLOB table
    if (context != null || !moduleFilePath.isNullOrBlank()) {
        val mediaRoot = context?.let { File(it.filesDir, "modules/media") }
        val modFile = moduleFilePath?.takeIf { it.isNotBlank() }?.let { File(it) }
        extractRelativeImgSrcsFromHtml(html).forEach { relSrc ->
            val cleanRel = relSrc.replace('\\', '/').trimStart('/').substringBefore('?')
            val fileNameOnly = cleanRel.substringAfterLast('/')
            val diskCandidate = mediaRoot?.let { root ->
                listOf(File(root, cleanRel), File(root, fileNameOnly)).firstOrNull { it.exists() && it.isFile }
            }
            val bytes = when {
                diskCandidate != null -> runCatching { diskCandidate.readBytes() }.getOrNull()
                modFile != null -> SqliteModuleReader.readEmbeddedImageBlob(modFile, cleanRel)
                else -> null
            }
            if (bytes != null && bytes.isNotEmpty()) {
                runCatching {
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()?.let { bitmaps.add(it) }
                }
            }
        }
    }

    return bitmaps
}

@Composable
fun NatureCategoryBannerCard(
    category: NatureCategory,
    uiLanguage: AppLanguage,
    onClickZoom: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = Color(category.badgeHex)
    Surface(
        onClick = onClickZoom,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.5f)),
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("nature_category_banner_${category.name.lowercase()}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
        ) {
            Image(
                painter = painterResource(id = categoryDrawableRes(category)),
                contentDescription = uiLanguage.t(category.titleTa, category.titleEn),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                        )
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = uiLanguage.t(
                            "${category.titleTa} — வேதாகம ஓவியத் தொகுப்பு",
                            "${category.titleEn} — Illustrated Plate"
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Rounded.ZoomIn,
                            contentDescription = "Zoom",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = uiLanguage.t("பெரிதாக்கு", "Zoom"),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NatureItemArtworkThumbnail(
    entryId: String,
    category: NatureCategory,
    contentDescription: String,
    size: Dp = 84.dp,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val accent = Color(category.badgeHex)
    val warmBg = when (category) {
        NatureCategory.PLANT -> listOf(Color(0xFFF6FBE9), Color(0xFFE1F3C9))
        NatureCategory.OBJECT -> listOf(Color(0xFFFFF8E6), Color(0xFFFCE6B8))
        NatureCategory.ANIMAL -> listOf(Color(0xFFF7F0FF), Color(0xFFE7D6FB))
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.45f)),
        shadowElevation = 1.dp,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .testTag("nature_art_$entryId")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Subtle parchment category texture behind the crisp botanical/artifact/wildlife illustration
            Image(
                painter = painterResource(id = categoryDrawableRes(category)),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                alpha = 0.22f,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.radialGradient(warmBg.map { it.copy(alpha = 0.78f) }))
            )
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp)
            ) {
                drawNatureVectorArtwork(entryId = entryId, category = category, accent = accent)
            }
        }
    }
}

@Composable
fun NatureImageLightboxDialog(
    title: String,
    subtitle: String,
    description: String,
    category: NatureCategory,
    entryId: String?,
    uiLanguage: AppLanguage,
    onDismiss: () -> Unit
) {
    var zoom by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    val accent = Color(category.badgeHex)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .padding(10.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                        if (subtitle.isNotBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFF6EFE2))
                        .pointerInput(Unit) {
                            detectTransformGestures { _, panChange, zoomChange, _ ->
                                zoom = (zoom * zoomChange).coerceIn(1f, 3.5f)
                                val maxOffset = 260f * (zoom - 1f)
                                pan = Offset(
                                    (pan.x + panChange.x).coerceIn(-maxOffset, maxOffset),
                                    (pan.y + panChange.y).coerceIn(-maxOffset, maxOffset)
                                )
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (entryId != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            NatureItemArtworkThumbnail(
                                entryId = entryId,
                                category = category,
                                contentDescription = title,
                                size = 156.dp
                            )
                            Image(
                                painter = painterResource(id = categoryDrawableRes(category)),
                                contentDescription = title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(220.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                        }
                    } else {
                        Image(
                            painter = painterResource(id = categoryDrawableRes(category)),
                            contentDescription = title,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                if (description.isNotBlank()) {
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Text(
                    text = uiLanguage.t(
                        "குறிப்பு: வேதாகம ஓவியப் பலகை + பொருளின் சித்திரம்",
                        "Biblical Illustrated Reference Plate"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun DrawScope.drawNatureVectorArtwork(
    entryId: String,
    category: NatureCategory,
    accent: Color
) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h / 2f

    when (entryId) {
        "plant_olive" -> {
            // Olive twig + silvery green leaves + purple/green olives + golden oil drop
            drawLine(Color(0xFF6B4F2A), Offset(w * 0.16f, h * 0.78f), Offset(w * 0.84f, h * 0.22f), strokeWidth = w * 0.055f, cap = StrokeCap.Round)
            val leafCoords = listOf(0.28f to 0.56f, 0.44f to 0.40f, 0.62f to 0.25f, 0.50f to 0.64f, 0.72f to 0.46f)
            leafCoords.forEach { (lx, ly) ->
                drawOval(Color(0xFF4D7C3F), topLeft = Offset(w * lx - w * 0.11f, h * ly - h * 0.06f), size = Size(w * 0.22f, h * 0.11f))
            }
            drawOval(Color(0xFF3F234B), topLeft = Offset(w * 0.27f, h * 0.60f), size = Size(w * 0.16f, h * 0.21f))
            drawOval(Color(0xFF556B2F), topLeft = Offset(w * 0.54f, h * 0.46f), size = Size(w * 0.16f, h * 0.21f))
            drawCircle(Color(0xFFEAB308), radius = w * 0.06f, center = Offset(w * 0.78f, h * 0.76f))
        }
        "plant_fig" -> {
            // Fig leaf + 2 plump purple figs
            drawCircle(Color(0xFF4D8B31), radius = w * 0.22f, center = Offset(w * 0.42f, h * 0.36f))
            drawOval(Color(0xFF5E2A6E), topLeft = Offset(w * 0.22f, h * 0.46f), size = Size(w * 0.28f, h * 0.36f))
            drawOval(Color(0xFF7B338C), topLeft = Offset(w * 0.48f, h * 0.42f), size = Size(w * 0.30f, h * 0.38f))
            drawCircle(Color(0xFFDB2777), radius = w * 0.045f, center = Offset(w * 0.36f, h * 0.66f))
        }
        "plant_grass_herb" -> {
            // Rolling green meadow + blades of grass + fruit tree
            drawOval(Color(0xFF86EFAC), topLeft = Offset(w * 0.08f, h * 0.68f), size = Size(w * 0.84f, h * 0.24f))
            drawLine(Color(0xFF78350F), Offset(w * 0.64f, h * 0.76f), Offset(w * 0.64f, h * 0.44f), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
            drawCircle(Color(0xFF15803D), radius = w * 0.22f, center = Offset(w * 0.64f, h * 0.34f))
            drawCircle(Color(0xFFEF4444), radius = w * 0.045f, center = Offset(w * 0.56f, h * 0.32f))
            drawCircle(Color(0xFFEF4444), radius = w * 0.045f, center = Offset(w * 0.72f, h * 0.38f))
            for (i in 0..4) {
                val gx = w * (0.14f + i * 0.07f)
                drawLine(Color(0xFF16A34A), Offset(gx, h * 0.78f), Offset(gx - w * 0.03f, h * 0.52f), strokeWidth = w * 0.03f, cap = StrokeCap.Round)
            }
        }
        "plant_vine" -> {
            // Clustered purple grapes + vine leaf + tendril
            drawLine(Color(0xFF6B4F2A), Offset(w * 0.20f, h * 0.16f), Offset(w * 0.80f, h * 0.24f), strokeWidth = w * 0.06f, cap = StrokeCap.Round)
            drawCircle(Color(0xFF3F8F29), radius = w * 0.14f, center = Offset(w * 0.70f, h * 0.34f))
            val grapePts = listOf(
                0.38f to 0.36f, 0.50f to 0.36f, 0.62f to 0.36f,
                0.42f to 0.49f, 0.54f to 0.49f,
                0.46f to 0.62f, 0.56f to 0.62f,
                0.50f to 0.75f
            )
            grapePts.forEach { (gx, gy) ->
                drawCircle(Color(0xFF6D28D9), radius = w * 0.085f, center = Offset(w * gx, h * gy))
                drawCircle(Color(0xFFA78BFA), radius = w * 0.025f, center = Offset(w * gx - w * 0.025f, h * gy - h * 0.025f))
            }
        }
        "plant_mustard" -> {
            // Spreading shrub + yellow blossoms + dark seeds below
            drawLine(Color(0xFF3F6212), Offset(cx, h * 0.84f), Offset(cx, h * 0.30f), strokeWidth = w * 0.05f, cap = StrokeCap.Round)
            drawLine(Color(0xFF3F6212), Offset(cx, h * 0.56f), Offset(w * 0.26f, h * 0.36f), strokeWidth = w * 0.035f, cap = StrokeCap.Round)
            drawLine(Color(0xFF3F6212), Offset(cx, h * 0.52f), Offset(w * 0.76f, h * 0.34f), strokeWidth = w * 0.035f, cap = StrokeCap.Round)
            listOf(0.50f to 0.24f, 0.26f to 0.34f, 0.76f to 0.32f, 0.36f to 0.28f, 0.65f to 0.28f).forEach { (fx, fy) ->
                drawCircle(Color(0xFFFACC15), radius = w * 0.075f, center = Offset(w * fx, h * fy))
            }
            drawCircle(Color(0xFF1F2937), radius = w * 0.035f, center = Offset(w * 0.32f, h * 0.82f))
            drawCircle(Color(0xFF1F2937), radius = w * 0.03f, center = Offset(w * 0.68f, h * 0.82f))
        }
        "plant_lily" -> {
            // Stem + green leaves + white-and-pink chalice lily petals
            drawLine(Color(0xFF15803D), Offset(cx, h * 0.88f), Offset(cx, h * 0.42f), strokeWidth = w * 0.05f, cap = StrokeCap.Round)
            drawOval(Color(0xFF22C55E), topLeft = Offset(w * 0.20f, h * 0.60f), size = Size(w * 0.26f, h * 0.12f))
            drawOval(Color(0xFF22C55E), topLeft = Offset(w * 0.54f, h * 0.56f), size = Size(w * 0.26f, h * 0.12f))
            for (angle in -2..2) {
                val rad = Math.toRadians((angle * 28 - 90).toDouble())
                val px = cx + (cos(rad) * w * 0.22f).toFloat()
                val py = h * 0.40f + (sin(rad) * h * 0.22f).toFloat()
                drawCircle(Color.White, radius = w * 0.11f, center = Offset(px, py))
                drawCircle(Color(0xFFF472B6), radius = w * 0.11f, center = Offset(px, py), style = Stroke(width = 2f))
            }
            drawCircle(Color(0xFFFBBF24), radius = w * 0.075f, center = Offset(cx, h * 0.38f))
        }
        "plant_wheat" -> {
            // 3 golden wheat stalks
            listOf(0.32f, 0.50f, 0.68f).forEachIndexed { idx, xRatio ->
                val topY = if (idx == 1) h * 0.16f else h * 0.24f
                drawLine(Color(0xFFB45309), Offset(w * xRatio, h * 0.86f), Offset(w * xRatio, topY), strokeWidth = w * 0.038f, cap = StrokeCap.Round)
                for (step in 0..4) {
                    val gy = topY + step * h * 0.085f
                    drawOval(Color(0xFFF59E0B), topLeft = Offset(w * xRatio - w * 0.10f, gy), size = Size(w * 0.09f, h * 0.07f))
                    drawOval(Color(0xFFD97706), topLeft = Offset(w * xRatio + w * 0.01f, gy), size = Size(w * 0.09f, h * 0.07f))
                }
            }
        }
        "plant_cedar" -> {
            // Towering Cedar of Lebanon
            drawRect(Color(0xFF78350F), topLeft = Offset(cx - w * 0.07f, h * 0.54f), size = Size(w * 0.14f, h * 0.34f))
            listOf(0.18f to 0.46f, 0.32f to 0.62f, 0.46f to 0.78f).forEachIndexed { idx, (ty, by) ->
                val half = w * (0.18f + idx * 0.09f)
                val p = Path().apply {
                    moveTo(cx, h * ty)
                    lineTo(cx + half, h * by)
                    lineTo(cx - half, h * by)
                    close()
                }
                drawPath(p, color = if (idx % 2 == 0) Color(0xFF166534) else Color(0xFF15803D))
            }
        }
        "plant_hyssop" -> {
            // Aromatic cluster stems + purple-blue tiny blossoms
            for (angle in listOf(-20f, 0f, 20f)) {
                drawLine(Color(0xFF166534), Offset(cx, h * 0.86f), Offset(cx + w * angle / 100f, h * 0.22f), strokeWidth = w * 0.035f, cap = StrokeCap.Round)
                for (s in 0..3) {
                    drawCircle(
                        Color(0xFF8B5CF6),
                        radius = w * 0.055f,
                        center = Offset(cx + w * angle / 100f, h * (0.24f + s * 0.09f))
                    )
                }
            }
        }
        "plant_pomegranate" -> {
            // Crowned crimson pomegranate
            drawCircle(Color(0xFFBE123C), radius = w * 0.28f, center = Offset(cx, h * 0.56f))
            val crown = Path().apply {
                moveTo(cx - w * 0.10f, h * 0.30f)
                lineTo(cx - w * 0.14f, h * 0.16f)
                lineTo(cx, h * 0.24f)
                lineTo(cx + w * 0.14f, h * 0.16f)
                lineTo(cx + w * 0.10f, h * 0.30f)
                close()
            }
            drawPath(crown, Color(0xFF9F1239))
            drawCircle(Color(0xFFFDA4AF), radius = w * 0.05f, center = Offset(cx - w * 0.09f, h * 0.50f))
            drawCircle(Color(0xFFFDA4AF), radius = w * 0.04f, center = Offset(cx + w * 0.06f, h * 0.60f))
        }
        "plant_almond" -> {
            // Blossoming branch with pink-white blossoms + almond nut
            drawLine(Color(0xFF78350F), Offset(w * 0.14f, h * 0.72f), Offset(w * 0.86f, h * 0.30f), strokeWidth = w * 0.05f, cap = StrokeCap.Round)
            listOf(0.32f to 0.44f, 0.54f to 0.34f, 0.74f to 0.24f).forEach { (fx, fy) ->
                drawCircle(Color(0xFFFBCFE8), radius = w * 0.10f, center = Offset(w * fx, h * fy))
                drawCircle(Color(0xFFF43F5E), radius = w * 0.03f, center = Offset(w * fx, h * fy))
            }
            drawOval(Color(0xFFD97706), topLeft = Offset(w * 0.52f, h * 0.58f), size = Size(w * 0.24f, h * 0.18f))
        }
        "plant_palm" -> {
            // Curved trunk + arching palm fronds
            drawLine(Color(0xFF78350F), Offset(cx, h * 0.88f), Offset(cx, h * 0.38f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
            listOf(-0.34f to 0.26f, -0.28f to 0.44f, 0.34f to 0.26f, 0.28f to 0.44f, 0f to 0.14f).forEach { (dx, yTarget) ->
                drawLine(Color(0xFF15803D), Offset(cx, h * 0.38f), Offset(cx + w * dx, h * yTarget), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
            }
        }
        "plant_myrrh_frankincense" -> {
            // Alabaster gold-topped spice jar + golden resin drops
            drawOval(Color(0xFFFDE68A), topLeft = Offset(w * 0.28f, h * 0.38f), size = Size(w * 0.44f, h * 0.46f))
            drawOval(Color(0xFFB45309), topLeft = Offset(w * 0.28f, h * 0.38f), size = Size(w * 0.44f, h * 0.46f), style = Stroke(width = 3f))
            drawRect(Color(0xFFF59E0B), topLeft = Offset(cx - w * 0.10f, h * 0.22f), size = Size(w * 0.20f, h * 0.16f))
            drawCircle(Color(0xFF92400E), radius = w * 0.06f, center = Offset(w * 0.22f, h * 0.78f))
            drawCircle(Color(0xFFD97706), radius = w * 0.055f, center = Offset(w * 0.78f, h * 0.78f))
        }
        "plant_thorns" -> {
            // Woven circle crown of thorns
            drawCircle(Color(0xFF78350F), radius = w * 0.28f, center = Offset(cx, cy), style = Stroke(width = w * 0.07f))
            for (deg in 0 until 360 step 45) {
                val r = Math.toRadians(deg.toDouble())
                val x1 = cx + (cos(r) * w * 0.28f).toFloat()
                val y1 = cy + (sin(r) * w * 0.28f).toFloat()
                val x2 = cx + (cos(r) * w * 0.40f).toFloat()
                val y2 = cy + (sin(r) * w * 0.40f).toFloat()
                drawLine(Color(0xFF451A03), Offset(x1, y1), Offset(x2, y2), strokeWidth = 3.5f, cap = StrokeCap.Round)
            }
        }
        "plant_reed_papyrus" -> {
            // Water ripples + cattail papyrus reeds
            drawOval(Color(0xFF60A5FA), topLeft = Offset(w * 0.12f, h * 0.74f), size = Size(w * 0.76f, h * 0.14f))
            listOf(0.32f, 0.50f, 0.68f).forEach { rx ->
                drawLine(Color(0xFF15803D), Offset(w * rx, h * 0.78f), Offset(w * rx, h * 0.20f), strokeWidth = w * 0.04f, cap = StrokeCap.Round)
                drawRoundRect(Color(0xFF78350F), topLeft = Offset(w * rx - w * 0.045f, h * 0.24f), size = Size(w * 0.09f, h * 0.18f), cornerRadius = CornerRadius(12f, 12f))
            }
        }
        "plant_acacia" -> {
            // Acacia timber planks + spreading flat canopy tree
            drawLine(Color(0xFF78350F), Offset(cx, h * 0.76f), Offset(cx, h * 0.42f), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
            drawOval(Color(0xFF15803D), topLeft = Offset(w * 0.14f, h * 0.18f), size = Size(w * 0.72f, h * 0.28f))
            drawRoundRect(Color(0xFFB45309), topLeft = Offset(w * 0.18f, h * 0.74f), size = Size(w * 0.64f, h * 0.12f), cornerRadius = CornerRadius(8f, 8f))
        }
        // OBJECTS
        "obj_earth_heavens" -> {
            // Deep blue night sky, sun, crescent moon, stars & earth globe
            drawCircle(Color(0xFF1E3A8A), radius = w * 0.40f, center = Offset(cx, cy))
            drawCircle(Color(0xFFFBBF24), radius = w * 0.12f, center = Offset(w * 0.34f, h * 0.34f))
            drawCircle(Color(0xFFE2E8F0), radius = w * 0.08f, center = Offset(w * 0.70f, h * 0.30f))
            drawCircle(Color(0xFF1E3A8A), radius = w * 0.065f, center = Offset(w * 0.73f, h * 0.28f))
            drawCircle(Color(0xFF16A34A), radius = w * 0.15f, center = Offset(cx, h * 0.66f))
            drawCircle(Color.White, radius = w * 0.025f, center = Offset(w * 0.54f, h * 0.24f))
        }
        "obj_rod_staff" -> {
            // Shepherd crooked staff + wooden rod
            drawLine(Color(0xFF78350F), Offset(w * 0.36f, h * 0.86f), Offset(w * 0.36f, h * 0.32f), strokeWidth = w * 0.07f, cap = StrokeCap.Round)
            drawArc(Color(0xFF78350F), startAngle = 180f, sweepAngle = 210f, useCenter = false, topLeft = Offset(w * 0.36f, h * 0.16f), size = Size(w * 0.24f, h * 0.26f), style = Stroke(width = w * 0.07f, cap = StrokeCap.Round))
            drawLine(Color(0xFFB45309), Offset(w * 0.72f, h * 0.84f), Offset(w * 0.62f, h * 0.26f), strokeWidth = w * 0.085f, cap = StrokeCap.Round)
        }
        "obj_oil_cup_table" -> {
            // Golden chalice cup + anointing oil horn
            val cup = Path().apply {
                moveTo(cx - w * 0.22f, h * 0.24f)
                lineTo(cx + w * 0.22f, h * 0.24f)
                lineTo(cx + w * 0.12f, h * 0.54f)
                lineTo(cx - w * 0.12f, h * 0.54f)
                close()
            }
            drawPath(cup, Color(0xFFF59E0B))
            drawLine(Color(0xFFD97706), Offset(cx, h * 0.54f), Offset(cx, h * 0.80f), strokeWidth = w * 0.07f)
            drawRoundRect(Color(0xFFB45309), topLeft = Offset(cx - w * 0.18f, h * 0.78f), size = Size(w * 0.36f, h * 0.09f), cornerRadius = CornerRadius(6f, 6f))
        }
        "obj_salt_light" -> {
            // Seven-branched golden Menorah lampstand
            val gold = Color(0xFFD97706)
            drawLine(gold, Offset(cx, h * 0.84f), Offset(cx, h * 0.26f), strokeWidth = w * 0.06f, cap = StrokeCap.Round)
            drawRoundRect(gold, topLeft = Offset(cx - w * 0.20f, h * 0.80f), size = Size(w * 0.40f, h * 0.08f), cornerRadius = CornerRadius(6f, 6f))
            listOf(0.14f, 0.26f).forEach { r ->
                drawArc(gold, startAngle = 0f, sweepAngle = 180f, useCenter = false, topLeft = Offset(cx - w * r, h * 0.34f), size = Size(w * r * 2, h * 0.30f), style = Stroke(width = w * 0.045f))
            }
            listOf(cx - w * 0.26f, cx - w * 0.14f, cx, cx + w * 0.14f, cx + w * 0.26f).forEach { fx ->
                drawCircle(Color(0xFFFACC15), radius = w * 0.045f, center = Offset(fx, h * 0.22f))
            }
        }
        "obj_brass_cymbal" -> {
            // Brass Shofar + shining cymbal disc
            drawCircle(Color(0xFFFBBF24), radius = w * 0.24f, center = Offset(w * 0.38f, h * 0.58f))
            drawCircle(Color(0xFF92400E), radius = w * 0.06f, center = Offset(w * 0.38f, h * 0.58f))
            val horn = Path().apply {
                moveTo(w * 0.48f, h * 0.56f)
                quadraticTo(w * 0.74f, h * 0.46f, w * 0.80f, h * 0.20f)
                lineTo(w * 0.88f, h * 0.28f)
                quadraticTo(w * 0.78f, h * 0.56f, w * 0.50f, h * 0.62f)
                close()
            }
            drawPath(horn, Color(0xFFB45309))
        }
        "obj_ark_altar_sword" -> {
            // Golden Ark of Covenant + Shield & Sword
            drawRoundRect(Color(0xFFF59E0B), topLeft = Offset(w * 0.18f, h * 0.48f), size = Size(w * 0.64f, h * 0.30f), cornerRadius = CornerRadius(6f, 6f))
            drawRoundRect(Color(0xFFB45309), topLeft = Offset(w * 0.18f, h * 0.48f), size = Size(w * 0.64f, h * 0.30f), cornerRadius = CornerRadius(6f, 6f), style = Stroke(width = 3f))
            drawLine(Color(0xFF92400E), Offset(w * 0.08f, h * 0.72f), Offset(w * 0.92f, h * 0.72f), strokeWidth = w * 0.04f, cap = StrokeCap.Round)
            drawLine(Color(0xFF64748B), Offset(cx, h * 0.16f), Offset(cx, h * 0.46f), strokeWidth = w * 0.055f, cap = StrokeCap.Round)
            drawLine(Color(0xFFD97706), Offset(cx - w * 0.12f, h * 0.36f), Offset(cx + w * 0.12f, h * 0.36f), strokeWidth = w * 0.045f, cap = StrokeCap.Round)
        }
        "obj_scroll_book" -> {
            // Ancient Scroll + red wax seal
            drawRoundRect(Color(0xFFF5E6C8), topLeft = Offset(w * 0.18f, h * 0.24f), size = Size(w * 0.64f, h * 0.52f), cornerRadius = CornerRadius(14f, 14f))
            drawRoundRect(Color(0xFFB45309), topLeft = Offset(w * 0.18f, h * 0.24f), size = Size(w * 0.64f, h * 0.52f), cornerRadius = CornerRadius(14f, 14f), style = Stroke(width = 3f))
            drawLine(Color(0xFF78350F), Offset(w * 0.28f, h * 0.38f), Offset(w * 0.72f, h * 0.38f), strokeWidth = 3f)
            drawLine(Color(0xFF78350F), Offset(w * 0.28f, h * 0.50f), Offset(w * 0.68f, h * 0.50f), strokeWidth = 3f)
            drawCircle(Color(0xFFDC2626), radius = w * 0.10f, center = Offset(w * 0.68f, h * 0.66f))
        }
        "obj_net_boat" -> {
            // Galilean wooden boat on blue waves + sail
            drawOval(Color(0xFF38BDF8), topLeft = Offset(w * 0.10f, h * 0.70f), size = Size(w * 0.80f, h * 0.16f))
            val hull = Path().apply {
                moveTo(w * 0.18f, h * 0.58f)
                lineTo(w * 0.82f, h * 0.58f)
                lineTo(w * 0.70f, h * 0.76f)
                lineTo(w * 0.30f, h * 0.76f)
                close()
            }
            drawPath(hull, Color(0xFF92400E))
            val sail = Path().apply {
                moveTo(cx, h * 0.16f)
                lineTo(w * 0.74f, h * 0.54f)
                lineTo(cx, h * 0.54f)
                close()
            }
            drawPath(sail, Color.White)
            drawLine(Color(0xFF78350F), Offset(cx, h * 0.16f), Offset(cx, h * 0.58f), strokeWidth = 4f)
        }
        "obj_manger_cross" -> {
            // Wooden Cross against warm sunrise + straw manger
            drawLine(Color(0xFF78350F), Offset(cx, h * 0.16f), Offset(cx, h * 0.80f), strokeWidth = w * 0.085f, cap = StrokeCap.Round)
            drawLine(Color(0xFF78350F), Offset(w * 0.26f, h * 0.36f), Offset(w * 0.74f, h * 0.36f), strokeWidth = w * 0.085f, cap = StrokeCap.Round)
            drawOval(Color(0xFFFACC15), topLeft = Offset(w * 0.24f, h * 0.70f), size = Size(w * 0.52f, h * 0.16f))
        }
        "obj_coin_pearl" -> {
            // Silver Denarius Coin + Pearl of Great Price
            drawCircle(Color(0xFFCBD5E1), radius = w * 0.24f, center = Offset(w * 0.38f, h * 0.54f))
            drawCircle(Color(0xFF64748B), radius = w * 0.24f, center = Offset(w * 0.38f, h * 0.54f), style = Stroke(width = 3f))
            drawCircle(Color(0xFFFDF2F8), radius = w * 0.16f, center = Offset(w * 0.68f, h * 0.44f))
            drawCircle(Color(0xFFEC4899), radius = w * 0.16f, center = Offset(w * 0.68f, h * 0.44f), style = Stroke(width = 2.5f))
        }
        "obj_millstone_well" -> {
            // Clay potter vessel + stone well
            drawOval(Color(0xFFC2410C), topLeft = Offset(w * 0.28f, h * 0.34f), size = Size(w * 0.44f, h * 0.48f))
            drawRect(Color(0xFF9A3412), topLeft = Offset(cx - w * 0.11f, h * 0.20f), size = Size(w * 0.22f, h * 0.16f))
            drawOval(Color(0xFF38BDF8), topLeft = Offset(cx - w * 0.11f, h * 0.18f), size = Size(w * 0.22f, h * 0.06f))
        }
        // ANIMALS
        "animal_sheep_shepherd" -> {
            // Fluffy white Lamb
            drawCircle(Color(0xFFF8FAFC), radius = w * 0.22f, center = Offset(w * 0.46f, h * 0.52f))
            drawCircle(Color(0xFFF8FAFC), radius = w * 0.16f, center = Offset(w * 0.60f, h * 0.50f))
            drawCircle(Color(0xFFE2E8F0), radius = w * 0.12f, center = Offset(w * 0.28f, h * 0.42f))
            drawCircle(Color(0xFF1E293B), radius = w * 0.025f, center = Offset(w * 0.25f, h * 0.40f))
            drawLine(Color(0xFF334155), Offset(w * 0.38f, h * 0.68f), Offset(w * 0.38f, h * 0.84f), strokeWidth = 5f, cap = StrokeCap.Round)
            drawLine(Color(0xFF334155), Offset(w * 0.62f, h * 0.68f), Offset(w * 0.62f, h * 0.84f), strokeWidth = 5f, cap = StrokeCap.Round)
        }
        "animal_fish_sea" -> {
            // Teal-blue Fish in water
            val body = Path().apply {
                moveTo(w * 0.16f, cy)
                quadraticTo(w * 0.46f, h * 0.22f, w * 0.72f, cy)
                quadraticTo(w * 0.46f, h * 0.78f, w * 0.16f, cy)
                close()
            }
            drawPath(body, Color(0xFF0284C7))
            val tail = Path().apply {
                moveTo(w * 0.70f, cy)
                lineTo(w * 0.88f, h * 0.32f)
                lineTo(w * 0.88f, h * 0.68f)
                close()
            }
            drawPath(tail, Color(0xFF0369A1))
            drawCircle(Color.White, radius = w * 0.04f, center = Offset(w * 0.30f, h * 0.46f))
            drawCircle(Color.Black, radius = w * 0.018f, center = Offset(w * 0.29f, h * 0.46f))
        }
        "animal_bird_dove_eagle" -> {
            // Soaring White Dove carrying green olive twig
            val wingL = Path().apply {
                moveTo(cx, cy)
                quadraticTo(w * 0.16f, h * 0.16f, w * 0.22f, h * 0.50f)
                close()
            }
            val wingR = Path().apply {
                moveTo(cx, cy)
                quadraticTo(w * 0.84f, h * 0.16f, w * 0.78f, h * 0.50f)
                close()
            }
            drawPath(wingL, Color.White)
            drawPath(wingR, Color.White)
            drawOval(Color.White, topLeft = Offset(w * 0.36f, h * 0.46f), size = Size(w * 0.28f, h * 0.20f))
            drawCircle(Color(0xFF16A34A), radius = w * 0.04f, center = Offset(w * 0.28f, h * 0.56f))
        }
        "animal_lion_bear" -> {
            // Majestic Golden Lion
            drawCircle(Color(0xFFB45309), radius = w * 0.30f, center = Offset(cx, cy))
            drawCircle(Color(0xFFFBBF24), radius = w * 0.20f, center = Offset(cx, cy))
            drawCircle(Color(0xFF451A03), radius = w * 0.03f, center = Offset(cx - w * 0.07f, cy - h * 0.03f))
            drawCircle(Color(0xFF451A03), radius = w * 0.03f, center = Offset(cx + w * 0.07f, cy - h * 0.03f))
            drawCircle(Color(0xFF92400E), radius = w * 0.04f, center = Offset(cx, cy + h * 0.05f))
        }
        "animal_serpent" -> {
            // Brass serpent coiled on pole (Numbers 21 / John 3:14)
            drawLine(Color(0xFF78350F), Offset(cx, h * 0.86f), Offset(cx, h * 0.18f), strokeWidth = w * 0.06f, cap = StrokeCap.Round)
            val snake = Path().apply {
                moveTo(w * 0.32f, h * 0.76f)
                quadraticTo(w * 0.72f, h * 0.62f, w * 0.34f, h * 0.48f)
                quadraticTo(w * 0.72f, h * 0.34f, w * 0.44f, h * 0.22f)
            }
            drawPath(snake, Color(0xFF16A34A), style = Stroke(width = w * 0.07f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        "animal_camel_donkey" -> {
            // Desert Camel silhouette in golden ochre
            drawOval(Color(0xFFD97706), topLeft = Offset(w * 0.26f, h * 0.44f), size = Size(w * 0.44f, h * 0.24f))
            drawCircle(Color(0xFFB45309), radius = w * 0.14f, center = Offset(w * 0.46f, h * 0.42f))
            drawLine(Color(0xFFD97706), Offset(w * 0.68f, h * 0.52f), Offset(w * 0.78f, h * 0.32f), strokeWidth = w * 0.07f, cap = StrokeCap.Round)
            drawCircle(Color(0xFFD97706), radius = w * 0.07f, center = Offset(w * 0.80f, h * 0.30f))
            drawLine(Color(0xFF92400E), Offset(w * 0.34f, h * 0.64f), Offset(w * 0.34f, h * 0.86f), strokeWidth = 5f, cap = StrokeCap.Round)
            drawLine(Color(0xFF92400E), Offset(w * 0.62f, h * 0.64f), Offset(w * 0.62f, h * 0.86f), strokeWidth = 5f, cap = StrokeCap.Round)
        }
        "animal_cattle_ox_goat" -> {
            // Ox face with curved horns
            drawOval(Color(0xFF92400E), topLeft = Offset(w * 0.28f, h * 0.36f), size = Size(w * 0.44f, h * 0.42f))
            drawArc(Color(0xFFFDE68A), startAngle = 160f, sweepAngle = 110f, useCenter = false, topLeft = Offset(w * 0.16f, h * 0.18f), size = Size(w * 0.24f, h * 0.24f), style = Stroke(width = 6f, cap = StrokeCap.Round))
            drawArc(Color(0xFFFDE68A), startAngle = -90f, sweepAngle = 110f, useCenter = false, topLeft = Offset(w * 0.60f, h * 0.18f), size = Size(w * 0.24f, h * 0.24f), style = Stroke(width = 6f, cap = StrokeCap.Round))
            drawOval(Color(0xFFFDA4AF), topLeft = Offset(w * 0.36f, h * 0.60f), size = Size(w * 0.28f, h * 0.16f))
        }
        "animal_horse_deer" -> {
            // Swift Deer with branching antlers
            drawCircle(Color(0xFFB45309), radius = w * 0.18f, center = Offset(cx, h * 0.62f))
            drawLine(Color(0xFF78350F), Offset(cx - w * 0.08f, h * 0.46f), Offset(w * 0.26f, h * 0.20f), strokeWidth = 4.5f, cap = StrokeCap.Round)
            drawLine(Color(0xFF78350F), Offset(cx + w * 0.08f, h * 0.46f), Offset(w * 0.74f, h * 0.20f), strokeWidth = 4.5f, cap = StrokeCap.Round)
            drawLine(Color(0xFF78350F), Offset(w * 0.32f, h * 0.30f), Offset(w * 0.38f, h * 0.22f), strokeWidth = 3.5f, cap = StrokeCap.Round)
            drawLine(Color(0xFF78350F), Offset(w * 0.68f, h * 0.30f), Offset(w * 0.62f, h * 0.22f), strokeWidth = 3.5f, cap = StrokeCap.Round)
        }
        "animal_wolf_fox_dog" -> {
            // Pointed-ear Fox / Wolf head
            val head = Path().apply {
                moveTo(w * 0.22f, h * 0.24f)
                lineTo(w * 0.38f, h * 0.40f)
                lineTo(w * 0.62f, h * 0.40f)
                lineTo(w * 0.78f, h * 0.24f)
                lineTo(w * 0.74f, h * 0.64f)
                lineTo(cx, h * 0.82f)
                lineTo(w * 0.26f, h * 0.64f)
                close()
            }
            drawPath(head, Color(0xFFEA580C))
            drawCircle(Color.Black, radius = w * 0.04f, center = Offset(cx, h * 0.76f))
        }
        "animal_locust_ant" -> {
            // Honeycomb + Golden Bee
            drawOval(Color(0xFFF59E0B), topLeft = Offset(w * 0.30f, h * 0.42f), size = Size(w * 0.40f, h * 0.28f))
            drawLine(Color(0xFF451A03), Offset(w * 0.44f, h * 0.43f), Offset(w * 0.44f, h * 0.69f), strokeWidth = w * 0.055f)
            drawLine(Color(0xFF451A03), Offset(w * 0.56f, h * 0.43f), Offset(w * 0.56f, h * 0.69f), strokeWidth = w * 0.055f)
            drawCircle(Color(0xFFE0F2FE), radius = w * 0.14f, center = Offset(w * 0.44f, h * 0.30f))
            drawCircle(Color(0xFFE0F2FE), radius = w * 0.14f, center = Offset(w * 0.58f, h * 0.30f))
        }
        else -> {
            // Fallback clean category emblem
            drawCircle(accent.copy(alpha = 0.25f), radius = w * 0.36f, center = Offset(cx, cy))
            drawCircle(accent, radius = w * 0.18f, center = Offset(cx, cy))
        }
    }
}
