package ir.petropro.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.petropro.app.core.Formatters
import ir.petropro.app.core.MuscleHeatmap
import ir.petropro.app.network.MuscleVolumeDto
import ir.petropro.app.ui.theme.PetroColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * نمای عضلانی (هیت‌مپ) در صفحه‌ی «پیشرفت من» — مثل وب (`mountMuscleChart` / `renderMuscleBody`):
 * سه نمای جلو/پشت/بغل که با کشیدنِ تصویر می‌چرخند (با محوشدگی و جمع‌شدنِ افقی مثل وب)،
 * دکمه‌های نمای جلو/پشت/بغل، و ضربه روی هر عضله نامِ فارسی و تعدادِ ست‌هایش را نشان می‌دهد.
 * تصاویر از کشِ رمز شده‌ی دارایی‌های ثابت (`/static/muscle-heatmap/…`) می‌آیند و رندر
 * در پس‌زمینه انجام می‌شود؛ بدون اینترنت هم با آخرین داده‌ی کش‌شده کار می‌کند.
 * `header` بالای کارت است (در صفحه‌ی پیشرفت: عنوان + دکمه‌های بازه؛ در مودال هفته: هیچ)
 * و `footer` پایین آن (در صفحه‌ی پیشرفت: جدول ۴ عضله‌ی برتر؛ در مودال هفته: هیچ).
 */
@Composable
fun MuscleHeatmapCard(
    muscles: List<MuscleVolumeDto>,
    maxSets: Int,
    gender: String?,
    header: (@Composable () -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
) {
    val context = LocalContext.current
    val assetPaths = LocalAssetPaths.current
    val scope = rememberCoroutineScope()

    var frames by remember { mutableStateOf<MuscleHeatmap.HeatmapFrames?>(null) }
    var loading by remember { mutableStateOf(true) }
    var missingAssets by remember { mutableStateOf(false) }
    var view by remember { mutableStateOf("front") }
    var tapped by remember { mutableStateOf<Pair<String, MuscleVolumeDto>?>(null) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    val angleAnim = remember { Animatable(0f) }

    val contentKey = muscles.joinToString(",") { "${it.key}:${it.sets}" } + "|$maxSets|${MuscleHeatmap.genderKey(gender)}"
    LaunchedEffect(contentKey, assetPaths) {
        loading = true
        missingAssets = false
        frames = null
        val rendered = withContext(Dispatchers.Default) {
            MuscleHeatmap.renderFrames(context, assetPaths, muscles, maxSets, gender)
        }
        frames = rendered
        missingAssets = rendered == null
        loading = false
    }
    LaunchedEffect(tapped) {
        if (tapped != null) {
            delay(1800)
            tapped = null
        }
    }

    fun animateToView(targetView: String) {
        view = targetView
        val target = MuscleHeatmap.VIEW_ANGLES[targetView] ?: 0f
        val diff = ((target - angleAnim.value + 540f) % 360f) - 180f
        scope.launch { angleAnim.animateTo(angleAnim.value + diff, tween(260)) }
    }

    fun nearestKeyframe(angle: Float): Pair<Float, String> {
        val options = listOf(0f to "front", 90f to "side", 180f to "back", 270f to "side")
        var best = options[0]; var bestDiff = Float.MAX_VALUE
        for ((a, v) in options) {
            val diff = min(abs(angle - a), 360f - abs(angle - a))
            if (diff < bestDiff) { bestDiff = diff; best = a to v }
        }
        return best
    }

    fun handleTap(pos: Offset) {
        val f = frames ?: return
        if (canvasSize.width == 0 || canvasSize.height == 0) return
        // در حالتِ سکون زاویه دقیقاً روی یک نمای کلیدی است؛ اگر وسطِ انیمیشن بود، ضربه نادیده گرفته می‌شود.
        val (kfAngle, kfView) = nearestKeyframe(angleAnim.value)
        val normalized = ((angleAnim.value % 360f) + 360f) % 360f
        if (min(abs(normalized - kfAngle), 360f - abs(normalized - kfAngle)) > 2f) return
        val rendered = f.view(if (kfAngle == 270f) "sideMirrored" else kfView)
        val bitmap = rendered.bitmap
        val scaleX = bitmap.width.toFloat() / canvasSize.width
        val scaleY = bitmap.height.toFloat() / canvasSize.height
        // ماسکِ نمای آینه‌ای از قبل آینه‌ای شده است (mirroredMasks)، پس x را دوباره برعکس نمی‌کنیم.
        val x = (pos.x * scaleX).roundToInt()
        val y = (pos.y * scaleY).roundToInt()
        if (x < 0 || y < 0 || x >= bitmap.width || y >= bitmap.height) return
        val byKey = muscles.associateBy { it.key }
        for ((key, mask) in rendered.masks) {
            if (mask.getOrNull(y * bitmap.width + x) == true) {
                val m = byKey[key]
                if (m != null) tapped = key to m
                return
            }
        }
        tapped = null
    }

    PetroCard {
        header?.invoke()
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for ((key, label) in MuscleHeatmap.VIEW_LABELS) {
                if (key == view) PrimaryButton(label, onClick = { animateToView(key) }, modifier = Modifier.weight(1f))
                else SecondaryButton(label, onClick = { animateToView(key) }, modifier = Modifier.weight(1f))
            }
        }
        // راهنمای کم‌رنگ/پررنگ وب (.body-legend) + راهنمای چرخش (.muscle-rotate-hint)
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("کم‌رنگ", color = PetroColors.TextDim, fontSize = 11.sp)
            Row(
                Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (c in MuscleHeatmap.TIER_NEUTRAL_DOTS) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(c))
                }
            }
            Text("پررنگ", color = PetroColors.TextDim, fontSize = 11.sp)
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TablerIcon("rotate-3d", tint = PetroColors.TextDim, size = 12.dp)
            Text("برای چرخش، تصویر را بکشید", color = PetroColors.TextDim, fontSize = 11.sp)
        }

        val current = frames
        when {
            loading -> Text("در حال آماده‌سازی نمای عضلانی…", color = PetroColors.TextDim, fontSize = 13.sp)
            missingAssets || current == null -> Text(
                "تصاویر نمای عضلانی هنوز دانلود نشده‌اند. پس از اتصال به اینترنت و همگام‌سازی، اینجا نمایش داده می‌شوند.",
                color = PetroColors.TextDim, fontSize = 13.sp,
            )
            else -> {
                val ratio = current.front.bitmap.width.toFloat() / current.front.bitmap.height.toFloat()
                val images: Map<String, ImageBitmap> = remember(current) {
                    mapOf(
                        "front" to current.front.bitmap.asImageBitmap(),
                        "back" to current.back.bitmap.asImageBitmap(),
                        "side" to current.side.bitmap.asImageBitmap(),
                        "sideMirrored" to current.sideMirrored.bitmap.asImageBitmap(),
                    )
                }
                Box(
                    Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(
                        Modifier
                            .fillMaxWidth(0.72f)
                            .aspectRatio(ratio)
                            .onSizeChanged { canvasSize = it }
                            .pointerInput(current) {
                                // Animatable را نمی‌توان مستقیم در awaitPointerEventScope صدا زد
                                // (اسکوپِ محدود و PointerInputScope هم coroutineScope ندارد)؛ پس
                                // snapTo/animateTo را در scope کامپوزابل (rememberCoroutineScope) اجرا می‌کنیم.
                                awaitPointerEventScope {
                                    while (true) {
                                        val down = awaitPointerEvent()
                                        val first = down.changes.firstOrNull { it.pressed } ?: continue
                                        val id = first.id
                                        val startPos = first.position
                                        var totalDx = 0f
                                        var dragging = false
                                        val startAngle = angleAnim.value
                                        while (true) {
                                            val ev = awaitPointerEvent()
                                            val c = ev.changes.firstOrNull { it.id == id } ?: break
                                            if (!c.pressed) break
                                            val dx = c.position.x - c.previousPosition.x
                                            totalDx += dx
                                            if (abs(totalDx) > 8f) dragging = true
                                            if (dragging) scope.launch { angleAnim.snapTo(startAngle + totalDx * 0.6f) }
                                            c.consume()
                                        }
                                        if (!dragging) {
                                            handleTap(startPos)
                                        } else {
                                            val (targetAngle, targetView) = nearestKeyframe(angleAnim.value)
                                            view = targetView
                                            val diff = ((targetAngle - angleAnim.value + 540f) % 360f) - 180f
                                            scope.launch { angleAnim.animateTo(angleAnim.value + diff, tween(260)) }
                                        }
                                    }
                                }
                            },
                    ) {
                        val angle = ((angleAnim.value % 360f) + 360f) % 360f
                        val (fromName, toName, t) = when {
                            angle <= 90f -> Triple("front", "side", angle / 90f)
                            angle <= 180f -> Triple("side", "back", (angle - 90f) / 90f)
                            angle <= 270f -> Triple("back", "sideMirrored", (angle - 180f) / 90f)
                            else -> Triple("sideMirrored", "front", (angle - 270f) / 90f)
                        }
                        val fromImg = images[fromName] ?: return@Canvas
                        val toImg = images[toName] ?: return@Canvas
                        // مثل وب: در حالتِ سکون فقط یک نما رسم می‌شود؛ در حینِ چرخش، تصویرِ
                        // خروجی باریک و محو و تصویرِ ورودی از حالتِ باریک باز می‌شود.
                        if (t < 0.999f) {
                            val scale = max(0.06f, 1f - t)
                            val w = (size.width * scale).roundToInt()
                            drawImage(
                                fromImg,
                                srcOffset = IntOffset.Zero,
                                srcSize = IntSize(fromImg.width, fromImg.height),
                                dstOffset = IntOffset(((size.width - w) / 2f).roundToInt(), 0),
                                dstSize = IntSize(w, size.height.roundToInt()),
                                alpha = 1f - t * 0.85f,
                            )
                        }
                        if (t > 0.001f) {
                            val scale = max(0.06f, t)
                            val w = (size.width * scale).roundToInt()
                            drawImage(
                                toImg,
                                srcOffset = IntOffset.Zero,
                                srcSize = IntSize(toImg.width, toImg.height),
                                dstOffset = IntOffset(((size.width - w) / 2f).roundToInt(), 0),
                                dstSize = IntSize(w, size.height.roundToInt()),
                                alpha = min(1f, t * 1.15f),
                            )
                        }
                    }
                }
                tapped?.let { (key, m) ->
                    Text(
                        "${MuscleHeatmap.MUSCLE_FA[key] ?: m.labelFa.ifBlank { key }} — ${Formatters.fa(m.sets.toString())} ست" +
                            (if (m.tonnage > 0) " — تناژ ${Formatters.faNum(m.tonnage, 1)} kg" else ""),
                        color = PetroColors.Brand, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                footer?.invoke()
            }
        }
    }
}
