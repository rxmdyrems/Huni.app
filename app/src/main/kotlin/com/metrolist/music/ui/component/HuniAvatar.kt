package com.metrolist.music.ui.component

import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.util.LruCache
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import com.metrolist.music.utils.BackgroundStore
import com.metrolist.music.utils.CosmeticsSnapshot
import com.metrolist.music.utils.CosmeticCatalog
import com.metrolist.music.utils.CustomBackground
import com.metrolist.music.utils.UserAvatarImage
import com.metrolist.music.viewmodels.RewardsViewModel
import kotlin.math.roundToInt

/** Current equipped cosmetics, shared by Home, About, onboarding and the cosmetics shop. */
@Composable
fun rememberCosmeticsSnapshot(): CosmeticsSnapshot {
    val viewModel: RewardsViewModel = hiltViewModel()
    return viewModel.cosmetics.collectAsStateWithLifecycle().value
}

/**
 * The single avatar component used everywhere. The design canvas is 148 x 148 units:
 * the bird sits at (24, 24) with size 100, glasses share that box, hats use the
 * 112 x 122 hat canvas at (18, 6), and frames fill all 148 units so wings never clip.
 */
@Composable
fun HuniAvatar(
    avatarId: String,
    modifier: Modifier = Modifier,
    hatId: String? = null,
    glassesId: String? = null,
    frameId: String? = null,
    contentDescription: String? = "Profile avatar",
) {
    val hat = hatId?.let { CosmeticCatalog.hatById[it] }
    val glasses = glassesId?.let { CosmeticCatalog.glassesById[it] }
    val frame = frameId?.let { CosmeticCatalog.frameById[it] }
    BoxWithConstraints(modifier) {
        val side = minOf(maxWidth, maxHeight)
        val unit = side / 148f
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            // Bird: circular when a frame is worn, rounded square otherwise.
            val birdShape = if (frame != null) CircleShape else RoundedCornerShape(unit * 24f)
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(x = unit * 24f, y = unit * 24f)
                    .size(unit * 100f)
                    .clip(birdShape)
                    // The tuft pokes out at the top centre; hats hide it by clipping that notch.
                    .then(if (hat != null) Modifier.clip(NoTuftShape) else Modifier),
            ) {
                UserAvatarImage(
                    avatarId = avatarId,
                    modifier = Modifier.fillMaxSize(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                )
            }
            if (glasses?.drawableRes != null) {
                Image(
                    painter = painterResource(glasses.drawableRes),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .offset(x = unit * 24f, y = unit * 24f)
                        .size(unit * 100f),
                )
            }
            if (hat?.drawableRes != null) {
                Image(
                    painter = painterResource(hat.drawableRes),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .offset(x = unit * 18f, y = unit * 6f)
                        .size(width = unit * 112f, height = unit * 122f),
                )
            }
            if (frame?.drawableRes != null) {
                Image(
                    painter = painterResource(frame.drawableRes),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(side),
                )
            }
        }
    }
}

/** Draws the selected background: scene vector, cached pattern tile, or the custom device photo. */
@Composable
fun HuniBackground(
    backgroundId: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    if (backgroundId.isNullOrBlank()) return
    if (CustomBackground.isCustomId(backgroundId)) {
        val context = LocalContext.current
        val store = remember(context) { BackgroundStore(context.filesDir) }
        if (store.exists()) {
            val key = remember(store.file.length(), store.file.lastModified()) {
                "huni-bg-custom-${store.file.length()}-${store.file.lastModified()}"
            }
            val request = remember(key) {
                ImageRequest.Builder(context)
                    .data(store.file)
                    .memoryCacheKey(key)
                    .diskCacheKey(key)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .build()
            }
            AsyncImage(
                model = request,
                contentDescription = null,
                modifier = modifier,
                contentScale = contentScale,
            )
        }
        return
    }
    val item = CosmeticCatalog.backgroundById[backgroundId] ?: return
    val tileKind = item.tileKind
    if (tileKind != null) {
        PatternBackground(kind = tileKind, modifier = modifier)
    } else if (item.drawableRes != null) {
        Image(
            painter = painterResource(item.drawableRes),
            contentDescription = null,
            modifier = modifier,
            contentScale = contentScale,
        )
    }
}

@Composable
private fun PatternBackground(kind: String, modifier: Modifier) {
    val spec = PatternSpecs[kind] ?: return
    Canvas(modifier) {
        drawRect(spec.baseColor)
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        val scale = size.width / 360f
        val tileWidth = (spec.width * scale).roundToInt().coerceAtLeast(2)
        val tileHeight = (spec.height * scale).roundToInt().coerceAtLeast(2)
        val tile = PatternTiles.tile(kind, spec, tileWidth, tileHeight)
        drawRect(
            brush = ShaderBrush(ImageShader(tile.asImageBitmap(), TileMode.Repeated, TileMode.Repeated)),
        )
    }
}

private data class PatternSpec(
    val width: Int,
    val height: Int,
    val baseColor: Color,
    val draw: (AndroidCanvas, Float) -> Unit,
)

private val PatternSpecs: Map<String, PatternSpec> = mapOf(
    "soft_dots" to PatternSpec(24, 24, Color(0xFFFFF4E6)) { canvas, _ ->
        val paint = fillPaint(0xFFF27A22.toInt(), 0.25f)
        canvas.drawCircle(12f, 12f, 2.5f, paint)
    },
    "polka" to PatternSpec(48, 48, Color(0xFFFFF9F1)) { canvas, _ ->
        val paint = fillPaint(0xFFFFB52E.toInt(), 0.25f)
        canvas.drawCircle(12f, 12f, 6f, paint)
        canvas.drawCircle(36f, 36f, 6f, paint)
    },
    "night_dots" to PatternSpec(24, 24, Color(0xFF241B2F)) { canvas, _ ->
        val paint = fillPaint(0xFFFFF4E6.toInt(), 0.25f)
        canvas.drawCircle(12f, 12f, 2f, paint)
    },
    "grid_paper" to PatternSpec(28, 28, Color(0xFFFFF9F1)) { canvas, _ ->
        val path = Path().apply {
            moveTo(28f, 0f)
            lineTo(0f, 0f)
            lineTo(0f, 28f)
        }
        canvas.drawPath(path, strokePaint(0xFF9B7BEA.toInt(), 0.35f, 1f, cap = Paint.Cap.ROUND))
    },
    "pinstripes" to PatternSpec(16, 16, Color(0xFFFFF4E6)) { canvas, _ ->
        val paint = strokePaint(0xFFF27A22.toInt(), 0.2f, 2f, cap = Paint.Cap.ROUND)
        val path = Path().apply {
            moveTo(-4f, 4f); lineTo(4f, -4f)
            moveTo(0f, 16f); lineTo(16f, 0f)
            moveTo(12f, 20f); lineTo(20f, 12f)
        }
        canvas.drawPath(path, paint)
    },
    "ripples" to PatternSpec(60, 24, Color(0xFFE6F4FC)) { canvas, _ ->
        val path = Path().apply {
            moveTo(0f, 12f)
            quadTo(15f, 2f, 30f, 12f)
            quadTo(45f, 22f, 60f, 12f)
        }
        canvas.drawPath(path, strokePaint(0xFF4FA8F0.toInt(), 0.35f, 2f, cap = Paint.Cap.ROUND))
    },
    "scallops" to PatternSpec(40, 20, Color(0xFFFDEBE3)) { canvas, _ ->
        val paint = strokePaint(0xFFE5576B.toInt(), 0.35f, 1.5f, cap = Paint.Cap.ROUND)
        val path = Path().apply {
            addArc(RectF(0f, 0f, 40f, 40f), 180f, 180f)
            addArc(RectF(-20f, -10f, 20f, 30f), 180f, 180f)
            addArc(RectF(20f, -10f, 60f, 30f), 180f, 180f)
        }
        canvas.drawPath(path, paint)
    },
    "checker" to PatternSpec(48, 48, Color(0xFFFFF4E6)) { canvas, _ ->
        val paint = fillPaint(0xFFFFB52E.toInt(), 0.15f)
        canvas.drawRect(0f, 0f, 24f, 24f, paint)
        canvas.drawRect(24f, 24f, 48f, 48f, paint)
    },
    "confetti" to PatternSpec(70, 70, Color(0xFFFFF9F1)) { canvas, _ ->
        val layerAlpha = 0.25f
        canvas.drawCircle(10f, 12f, 3f, fillPaint(0xFFF27A22.toInt(), layerAlpha))
        canvas.drawCircle(52f, 30f, 3f, fillPaint(0xFF4FA8F0.toInt(), layerAlpha))
        val green = Path().apply { moveTo(28f, 48f); lineTo(37f, 53f) }
        canvas.drawPath(green, strokePaint(0xFF4FB87A.toInt(), layerAlpha, 3f, cap = Paint.Cap.ROUND))
        val violet = Path().apply {
            moveTo(58f, 62f); lineTo(64f, 54f)
            moveTo(14f, 58f); lineTo(22f, 56f)
        }
        canvas.drawPath(violet, strokePaint(0xFF9B7BEA.toInt(), layerAlpha, 3f, cap = Paint.Cap.ROUND))
    },
    "music" to PatternSpec(72, 72, Color(0xFFFFF4E6)) { canvas, _ ->
        val paint = fillPaint(0xFF9B7BEA.toInt(), 0.25f)
        val stroke = strokePaint(0xFF9B7BEA.toInt(), 0.25f, 1.8f, cap = Paint.Cap.ROUND)
        // Single eighth note.
        drawNoteHead(canvas, 11.5f, 23.5f, paint)
        canvas.drawLine(15.5f, 23f, 15.5f, 8f, stroke)
        val singleFlag = Path().apply {
            moveTo(15.5f, 8f)
            cubicTo(20f, 9.5f, 22.5f, 12f, 22f, 16.5f)
            cubicTo(21.5f, 13f, 19f, 11.5f, 15.5f, 11.5f)
            close()
        }
        canvas.drawPath(singleFlag, paint)
        // Beamed pair.
        drawNoteHead(canvas, 47.5f, 59.5f, paint)
        drawNoteHead(canvas, 60f, 56.5f, paint)
        canvas.drawLine(51.5f, 59f, 51.5f, 44f, stroke)
        canvas.drawLine(64f, 56f, 64f, 41f, stroke)
        val beam = Path().apply {
            moveTo(51.5f, 44f); lineTo(64f, 41f); lineTo(64f, 46f); lineTo(51.5f, 49f); close()
        }
        canvas.drawPath(beam, paint)
    },
    "tiny_plus" to PatternSpec(32, 32, Color(0xFFEEF7F0)) { canvas, _ ->
        val paint = strokePaint(0xFF4FB87A.toInt(), 0.4f, 2f, cap = Paint.Cap.ROUND)
        val path = Path().apply {
            moveTo(16f, 11f); lineTo(16f, 21f)
            moveTo(11f, 16f); lineTo(21f, 16f)
        }
        canvas.drawPath(path, paint)
    },
    "carbon" to PatternSpec(12, 12, Color(0xFF1A1622)) { canvas, _ ->
        val paint = fillPaint(0xFFFFFFFF.toInt(), 0.05f)
        canvas.drawRect(0f, 0f, 6f, 6f, paint)
        canvas.drawRect(6f, 6f, 12f, 12f, paint)
    },
)

private fun fillPaint(color: Int, alpha: Float): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    style = Paint.Style.FILL
    this.color = color
    this.alpha = (alpha.coerceIn(0f, 1f) * 255f).roundToInt()
}

private fun strokePaint(color: Int, alpha: Float, width: Float, cap: Paint.Cap = Paint.Cap.BUTT): Paint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        this.color = color
        this.alpha = (alpha.coerceIn(0f, 1f) * 255f).roundToInt()
        strokeWidth = width
        strokeCap = cap
        strokeJoin = Paint.Join.ROUND
    }

private fun drawNoteHead(canvas: AndroidCanvas, cx: Float, cy: Float, paint: Paint) {
    canvas.save()
    canvas.rotate(-20f, cx, cy)
    canvas.drawOval(RectF(cx - 4.2f, cy - 3.1f, cx + 4.2f, cy + 3.1f), paint)
    canvas.restore()
}

/** Cached pattern tiles, keyed by pattern and pixel tile size. */
private object PatternTiles {
    private val cache = LruCache<String, Bitmap>(24)

    fun tile(kind: String, spec: PatternSpec, widthPx: Int, heightPx: Int): Bitmap {
        val key = "$kind|${widthPx}x$heightPx"
        cache.get(key)?.let { return it }
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(bitmap)
        canvas.scale(widthPx / spec.width.toFloat(), heightPx / spec.height.toFloat())
        spec.draw(canvas, widthPx / spec.width.toFloat())
        cache.put(key, bitmap)
        return bitmap
    }
}

/** Full square minus the small top-centre tuft area of the bird preset, used when a hat is worn. */
private val NoTuftShape = object : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val path = androidx.compose.ui.graphics.Path().apply {
            fillType = PathFillType.EvenOdd
            addRect(Rect(0f, 0f, size.width, size.height))
            addRect(Rect(size.width * 0.34f, 0f, size.width * 0.68f, size.height * 0.27f))
        }
        return Outline.Generic(path)
    }
}
