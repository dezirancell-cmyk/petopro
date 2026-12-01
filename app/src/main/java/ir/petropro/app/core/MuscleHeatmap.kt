package ir.petropro.app.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.compose.ui.graphics.Color
import ir.petropro.app.media.MediaCrypto
import ir.petropro.app.network.MuscleVolumeDto
import java.io.File
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * نمای عضلانی (هیت‌مپ) — پورتِ منطقِ وب ۵۱۳ (`app.js`: `renderMuscleViewCanvas`،
 * `extractMuscleMask`، `extractMuscleShade`، `muscleTierColor`، `mountMuscleChart`).
 *
 * وب برای هر نما (جلو/پشت/بغل) یک تصویرِ پایه و برای هر عضله یک تصویرِ رنگیِ جدا دارد
 * (`/static/muscle-heatmap/{male,female}/{base,front,back,side}/...webp`) که از قبل از
 * طریقِ `/api/mobile/sync/static-manifest` روی گوشی دانلود و رمز شده‌اند
 * (`MOBILE_STATIC_DIRS` وب شامل `muscle-heatmap` است).
 *
 * الگوریتمِ وب، موبه‌مو:
 *  - ماسک: پیکسل‌هایی که آلفا ≥ ۱۰ و اختلافِ max-min رنگ > ۱۸ دارند (آستانه‌ی اشباع)؛
 *    فامِ غالب با میانگینِ دایره‌ای و اشباعِ میانگین از همان پیکسل‌ها؛ برش با سیلوئتِ
 *    تصویرِ پایه (آلفا < ۱۲۸ حذف می‌شود)؛ نگه‌داشتنِ فقط اجزایِ بزرگ
 *    (حداقل ۱۵ پیکسل و حداقل ۸٪ بزرگ‌ترین جزء).
 *  - سایه: روشناییِ واقعیِ هر پیکسلِ تصویرِ عضله (0.299R + 0.587G + 0.114B).
 *  - رنگِ شدت: ترکیبِ `color` وب یعنی فام/اشباع از رنگِ سطحِ شدت و روشنایی از سایه؛
 *    سطح‌ها: ratio < 0.4 کم‌رنگ، < 0.75 نرمال، بقیه پررنگ (اشباعِ خروجی مثل وب).
 *  - چرخشِ شبه‌سه‌بعدی: سه نما + آینه‌ی بغل، با جمع‌شدنِ افقیِ تصویرِ خروجی و
 *    بازشدنِ تصویرِ ورودی حولِ محورِ عمودیِ میانی (همان `mountMuscleChart` وب).
 */
object MuscleHeatmap {

    /** کلیدهای هنریِ هر نما — دقیقاً `MUSCLE_ART_KEYS` وب (app.js). */
    val ART_KEYS: Map<String, List<String>> = mapOf(
        "front" to listOf(
            "abdominals", "abductors", "adductors", "biceps", "calves", "chest",
            "external-oblique", "forearms", "lats", "neck", "quadriceps", "shoulders", "traps",
        ),
        "back" to listOf(
            "calves", "glutes", "hamstrings", "lats", "lower back", "middle back", "traps", "triceps",
        ),
        "side" to listOf(
            "abdominals", "abductors", "adductors", "biceps", "calves", "chest",
            "external-oblique", "forearms", "glutes", "hamstrings", "lats", "lower back",
            "middle back", "neck", "quadriceps", "shoulders", "traps", "triceps",
        ),
    )

    /** نامِ فارسیِ عضله برای برچسبِ ضربه — دقیقاً `MUSCLE_FA_JS` وب. */
    val MUSCLE_FA: Map<String, String> = mapOf(
        "abdominals" to "شکم", "abductors" to "دورکننده ران", "adductors" to "نزدیک‌کننده ران",
        "biceps" to "جلوبازو", "calves" to "ساق پا", "chest" to "سینه",
        "external-oblique" to "مایل خارجی", "forearms" to "ساعد", "glutes" to "باسن",
        "hamstrings" to "همسترینگ", "lats" to "زیربغل", "lower back" to "کمر",
        "middle back" to "میان پشت", "neck" to "گردن", "quadriceps" to "جلوران",
        "shoulders" to "سرشانه", "traps" to "ذوزنقه‌ای", "triceps" to "پشت‌بازو",
    )

    val VIEWS = listOf("front", "back", "side")
    val VIEW_ANGLES = mapOf("front" to 0f, "side" to 90f, "back" to 180f)
    val VIEW_LABELS = mapOf("front" to "نمای جلو", "back" to "نمای پشت", "side" to "نمای بغل")

    /** آستانه‌ی اشباعِ ماسک در وب (`MUSCLE_MASK_SAT_THRESHOLD`). */
    private const val MASK_SAT_THRESHOLD = 18

    /** استثنای نامِ فایل — دقیقاً `MUSCLE_ART_FILENAME_OVERRIDES` وب. */
    private fun artFileKey(key: String): String =
        if (key == "external-oblique") "External oblique" else key.replace("\\s+".toRegex(), "-")

    fun artUrl(view: String, key: String, gender: String): String =
        "/static/muscle-heatmap/$gender/$view/${artFileKey(key)}.webp"

    fun baseUrl(view: String, gender: String): String =
        "/static/muscle-heatmap/$gender/base/$view.webp"

    fun genderKey(gender: String?): String = if (gender == "female") "female" else "male"

    // ------------------------------------------------------------------
    // رنگ (HSL) — پورتِ `_rgbToHsl` / `_hslToRgb` وب
    // ------------------------------------------------------------------

    /** خروجی: فام ۰ تا ۳۶۰، اشباع ۰ تا ۱۰۰، روشنایی ۰ تا ۱۰۰. */
    fun rgbToHsl(r: Int, g: Int, b: Int): Triple<Float, Float, Float> {
        val rf = r / 255f; val gf = g / 255f; val bf = b / 255f
        val max = maxOf(rf, gf, bf); val min = minOf(rf, gf, bf)
        val l = (max + min) / 2f
        if (max == min) return Triple(0f, 0f, l * 100f)
        val d = max - min
        val s = if (l > 0.5f) d / (2f - max - min) else d / (max + min)
        var h = when (max) {
            rf -> (gf - bf) / d + (if (gf < bf) 6f else 0f)
            gf -> (bf - rf) / d + 2f
            else -> (rf - gf) / d + 4f
        } / 6f
        return Triple(h * 360f, s * 100f, l * 100f)
    }

    fun hslToRgb(h: Float, s: Float, l: Float): IntArray {
        val hf = h / 360f; val sf = s / 100f; val lf = l / 100f
        if (sf == 0f) {
            val v = (lf * 255f).roundToInt()
            return intArrayOf(v, v, v)
        }
        val q = if (lf < 0.5f) lf * (1f + sf) else lf + sf - lf * sf
        val p = 2f * lf - q
        fun hue2rgb(p: Float, q: Float, t0: Float): Float {
            var t = t0
            if (t < 0f) t += 1f
            if (t > 1f) t -= 1f
            if (t < 1f / 6f) return p + (q - p) * 6f * t
            if (t < 1f / 2f) return q
            if (t < 2f / 3f) return p + (q - p) * (2f / 3f - t) * 6f
            return p
        }
        return intArrayOf(
            (hue2rgb(p, q, hf + 1f / 3f) * 255f).roundToInt(),
            (hue2rgb(p, q, hf) * 255f).roundToInt(),
            (hue2rgb(p, q, hf - 1f / 3f) * 255f).roundToInt(),
        )
    }

    /** اشباعِ خروجیِ سطحِ شدت — دقیقاً `muscleTierColor` وب (روشناییِ آن در ترکیبِ `color` استفاده نمی‌شود). */
    fun tierSaturation(sat: Float, ratio: Float): Float = when {
        ratio < 0.4f -> max(35f, sat * 0.7f)
        ratio < 0.75f -> max(45f, sat * 0.95f)
        else -> min(100f, sat * 1.1f)
    }

    /** رنگِ خنثیِ سطحِ شدت برای نقطه‌ی جدول عضلات و راهنمای کم‌رنگ/پررنگ — دقیقاً `muscleTierNeutralColor` وب (app.js:6364). */
    fun tierNeutralColor(ratio: Float): Color = when {
        ratio <= 0f -> Color(0xFF3A4256)
        ratio < 0.4f -> Color(0xFFE2E8F0)
        ratio < 0.75f -> Color(0xFF94A3B8)
        else -> Color(0xFF334155)
    }

    /** سه نقطه‌ی راهنمای کم‌رنگ/پررنگ وب (`MUSCLE_TIER_NEUTRAL`) */
    val TIER_NEUTRAL_DOTS: List<Color> = listOf(Color(0xFFE2E8F0), Color(0xFF94A3B8), Color(0xFF334155))

    // ------------------------------------------------------------------
    // ماسک
    // ------------------------------------------------------------------

    data class MaskInfo(val mask: BooleanArray, val hue: Float, val sat: Float)

    fun extractMask(artPixels: IntArray, w: Int, h: Int, baseAlpha: IntArray): MaskInfo {
        val n = w * h
        val mask = BooleanArray(n)
        var hueSumX = 0.0; var hueSumY = 0.0; var satSum = 0.0; var count = 0
        for (i in 0 until n) {
            val px = artPixels[i]
            val a = px ushr 24
            if (a < 10) continue
            val r = (px shr 16) and 0xFF; val g = (px shr 8) and 0xFF; val b = px and 0xFF
            val maxc = maxOf(r, g, b); val minc = minOf(r, g, b)
            if (maxc - minc > MASK_SAT_THRESHOLD) {
                mask[i] = true
                val (hue, sat, _) = rgbToHsl(r, g, b)
                val rad = hue * PI / 180.0
                hueSumX += cos(rad); hueSumY += sin(rad)
                satSum += sat
                count++
            }
        }
        // برش با سیلوئتِ تصویرِ پایه (مثل وب؛ بعد از جمع‌آوریِ فام).
        for (i in 0 until n) {
            if (mask[i] && baseAlpha[i] < 128) mask[i] = false
        }
        keepLargeComponents(mask, w, h, minAbs = 15, minFrac = 0.08f)
        val hue = if (count > 0) ((atan2(hueSumY, hueSumX) * 180.0 / PI + 360.0) % 360.0).toFloat() else 340f
        val sat = if (count > 0) (satSum / count).toFloat() else 70f
        return MaskInfo(mask, hue, sat)
    }

    /** فقط اجزایِ بزرگِ ماسک می‌مانند — پورتِ `_keepLargeComponents` وب (همسایگیِ ۸تایی). */
    private fun keepLargeComponents(mask: BooleanArray, w: Int, h: Int, minAbs: Int, minFrac: Float) {
        val n = w * h
        val labels = IntArray(n)
        val sizes = mutableListOf(0)
        var curLabel = 0
        val stack = ArrayDeque<Int>()
        for (i in 0 until n) {
            if (mask[i] && labels[i] == 0) {
                curLabel++
                var size = 0
                stack.addLast(i); labels[i] = curLabel
                while (stack.isNotEmpty()) {
                    val idx = stack.removeLast()
                    size++
                    val y = idx / w; val x = idx % w
                    for (dy in -1..1) for (dx in -1..1) {
                        if (dx == 0 && dy == 0) continue
                        val nx = x + dx; val ny = y + dy
                        if (nx < 0 || ny < 0 || nx >= w || ny >= h) continue
                        val nidx = ny * w + nx
                        if (mask[nidx] && labels[nidx] == 0) {
                            labels[nidx] = curLabel; stack.addLast(nidx)
                        }
                    }
                }
                sizes.add(size)
            }
        }
        if (curLabel == 0) return
        val largest = sizes.maxOrNull() ?: 0
        val floor = max(minAbs, (largest * minFrac).roundToInt())
        for (i in 0 until n) {
            if (mask[i] && sizes[labels[i]] < floor) mask[i] = false
        }
    }

    // ------------------------------------------------------------------
    // رندرِ یک نما
    // ------------------------------------------------------------------

    data class RenderedView(
        val bitmap: Bitmap,
        /** ماسکِ هر عضله (برای ضربه/لمس) — کلید همان `MUSCLE_ART_KEYS` است. */
        val masks: Map<String, BooleanArray>,
    )

    fun renderView(
        base: Bitmap,
        arts: Map<String, Bitmap>,
        muscles: Map<String, MuscleVolumeDto>,
        maxSets: Int,
    ): RenderedView {
        val w = base.width; val h = base.height
        val out = base.copy(Bitmap.Config.ARGB_8888, true)
        val basePixels = IntArray(w * h)
        base.getPixels(basePixels, 0, w, 0, 0, w, h)
        val baseAlpha = IntArray(w * h) { basePixels[it] ushr 24 }
        val outPixels = basePixels.copyOf()
        val masks = mutableMapOf<String, BooleanArray>()
        for ((key, art0) in arts) {
            val m = muscles[key] ?: continue
            if (m.sets <= 0) continue
            val art = if (art0.width == w && art0.height == h) art0
                else Bitmap.createScaledBitmap(art0, w, h, true)
            val artPixels = IntArray(w * h)
            art.getPixels(artPixels, 0, w, 0, 0, w, h)
            val info = extractMask(artPixels, w, h, baseAlpha)
            if (!info.mask.any { it }) continue
            masks[key] = info.mask
            val ratio = if (maxSets > 0) m.sets.toFloat() / maxSets else 0f
            val satOut = tierSaturation(info.sat, ratio)
            for (i in 0 until w * h) {
                if (!info.mask[i]) continue
                val px = artPixels[i]
                val r = (px shr 16) and 0xFF; val g = (px shr 8) and 0xFF; val b = px and 0xFF
                // سایه: روشناییِ تصویرِ عضله؛ ترکیبِ `color` وب: فام/اشباع از رنگِ شدت، روشنایی از سایه.
                val lum = (0.299f * r + 0.587f * g + 0.114f * b) / 255f * 100f
                val rgb = hslToRgb(info.hue, satOut, lum)
                val basePx = outPixels[i]
                val br = (basePx shr 16) and 0xFF; val bg = (basePx shr 8) and 0xFF; val bb = basePx and 0xFF
                // آلفای ۰٫۹ وب برای پرکردنِ رنگ (مثل `globalAlpha = 0.9` در `renderMuscleViewCanvas`).
                val nr = (rgb[0] * 0.9f + br * 0.1f).roundToInt().coerceIn(0, 255)
                val ng = (rgb[1] * 0.9f + bg * 0.1f).roundToInt().coerceIn(0, 255)
                val nb = (rgb[2] * 0.9f + bb * 0.1f).roundToInt().coerceIn(0, 255)
                outPixels[i] = (0xFF shl 24) or (nr shl 16) or (ng shl 8) or nb
            }
        }
        out.setPixels(outPixels, 0, w, 0, 0, w, h)
        return RenderedView(out, masks)
    }

    fun mirrorBitmap(src: Bitmap): Bitmap {
        val matrix = Matrix().apply { preScale(-1f, 1f) }
        return Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
    }

    // ------------------------------------------------------------------
    // بارگذاری و رندرِ هر سه نما (با بازگشت به نسخه‌ی مرد اگر زن ناقص بود — مثل وب)
    // ------------------------------------------------------------------

    data class HeatmapFrames(
        val front: RenderedView,
        val back: RenderedView,
        val side: RenderedView,
        val sideMirrored: RenderedView,
        val genderUsed: String,
    ) {
        fun view(name: String): RenderedView = when (name) {
            "back" -> back
            "side" -> side
            "sideMirrored" -> sideMirrored
            else -> front
        }
    }

    /** تصویرِ رمز شده‌ی یک داراییِ ثابت را از مسیرِ محلی می‌خواند و Bitmap می‌دهد. */
    fun loadAssetBitmap(context: Context, assetPaths: Map<String, String>, url: String): Bitmap? {
        val path = assetPaths[url] ?: return null
        val file = File(path)
        if (!file.isFile) return null
        val bytes = MediaCrypto.openBytes(context, file) ?: return null
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }

    /** اگر تصویر خیلی بزرگ بود، همه‌ی نماها را با هم کوچک می‌کنیم تا ماسک و پایه هم‌اندازه بمانند. */
    private fun scaledDown(src: Bitmap, maxDim: Int = 1024): Bitmap {
        val m = max(src.width, src.height)
        if (m <= maxDim) return src
        val scale = maxDim.toFloat() / m
        return Bitmap.createScaledBitmap(src, (src.width * scale).roundToInt(), (src.height * scale).roundToInt(), true)
    }

    fun renderFrames(
        context: Context,
        assetPaths: Map<String, String>,
        muscles: List<MuscleVolumeDto>,
        maxSets: Int,
        gender: String?,
    ): HeatmapFrames? {
        val wanted = genderKey(gender)
        return renderFramesForGender(context, assetPaths, muscles, maxSets, wanted)
            ?: if (wanted == "female") renderFramesForGender(context, assetPaths, muscles, maxSets, "male") else null
    }

    private fun renderFramesForGender(
        context: Context,
        assetPaths: Map<String, String>,
        muscles: List<MuscleVolumeDto>,
        maxSets: Int,
        gender: String,
    ): HeatmapFrames? {
        val byKey = muscles.associateBy { it.key }
        val rendered = mutableMapOf<String, RenderedView>()
        for (view in VIEWS) {
            val base0 = loadAssetBitmap(context, assetPaths, baseUrl(view, gender)) ?: return null
            val base = scaledDown(base0)
            val arts = mutableMapOf<String, Bitmap>()
            for (key in ART_KEYS[view].orEmpty()) {
                if ((byKey[key]?.sets ?: 0) <= 0) continue
                loadAssetBitmap(context, assetPaths, artUrl(view, key, gender))?.let { arts[key] = it }
            }
            rendered[view] = renderView(base, arts, byKey, maxSets)
        }
        val front = rendered["front"] ?: return null
        val back = rendered["back"] ?: return null
        val side = rendered["side"] ?: return null
        val sideMirroredBitmap = mirrorBitmap(side.bitmap)
        val mirroredMasks = side.masks.mapValues { (_, mask) ->
            val w = side.bitmap.width; val h = side.bitmap.height
            BooleanArray(w * h) { i -> mask[(i / w) * w + (w - 1 - (i % w))] }
        }
        return HeatmapFrames(
            front = front,
            back = back,
            side = side,
            sideMirrored = RenderedView(sideMirroredBitmap, mirroredMasks),
            genderUsed = gender,
        )
    }
}
