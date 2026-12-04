package ir.petropro.app.ui.components

import android.view.View
import android.view.ViewOutlineProvider
import android.widget.ImageView
import android.widget.VideoView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.bumptech.glide.Glide
import ir.petropro.app.media.MediaCrypto
import ir.petropro.app.ui.theme.PetroColors
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * کارت‌های حرکت، دقیقاً مطابق وب (varzesh513 — static/css/style.css و static/js/app.js).
 *
 * دو کارت در وب هست:
 *  ۱) کارتِ ورزشکار (.pex-card در صفحه‌ی «برنامه من»): بریدگیِ گوشه‌ی بالا-چپ، تصویر
 *     ۱۱۲×۱۳۴ در کنار، کاشی‌های آمار (وزنه/تکرار/ثانیه/ست/استراحت)، دکمه‌ی «+» و تیک‌های زرد.
 *  ۲) کارتِ کتابخانه (.ex-card): گرید حرکات با تصویر مربعی ۱:۱، نام فارسی/انگلیسی و متا.
 *
 * نکته‌ی مقیاس: روی کارتِ ورزشکار وب `zoom:.9` دارد (.pex-card-wrap)، پس همه‌ی اندازه‌های
 * پیکسلیِ آن کارت در ۰٫۹ ضرب شده‌اند. کارتِ کتابخانه زوم ندارد و با همان پیکسل‌ها آمده است.
 * ثابت‌های زیر همان اندازه‌های وب‌اند با زوم ۰٫۹ اعمال‌شده (نسخه‌ی ۰٫۱۳٫۴۳: پیش از آن چند
 * اندازه — عنوان ۱۶، تگ ۹٫۵، آیکون/عدد کاشی ۲۳/۱۸ — با پیکسل خام وب آمده بود و کارت در
 * اسکرین‌شات بلندتر و عنوانش زودتر بریده می‌شد).
 */

/** عنوان کارت ورزشکار وب (.pex-title: ‏16px‏ × ۰٫۹). */
val PEX_TITLE_FONT_SIZE = 14.4.sp
/** تگ عضله وب (.pex-muscle-tag: ‏9.5px‏ و padding ‏5px 14px‏ × ۰٫۹). */
val PEX_MUSCLE_TAG_FONT_SIZE = 8.55.sp
val PEX_MUSCLE_TAG_PADDING = PaddingValues(horizontal = 12.6.dp, vertical = 4.5.dp)
/** نشان «گرم‌کردن» وب (.pex-warmup-badge: ‏9px‏ × ۰٫۹). */
val PEX_WARMUP_FONT_SIZE = 8.1.sp
/** کاشی آمار وب (.pex-stat: آیکون ‏23px‏، برچسب ‏9.5px‏، عدد ‏18px‏ × ۰٫۹). */
val PEX_STAT_ICON_SIZE = 20.7.dp
val PEX_STAT_LABEL_FONT_SIZE = 8.55.sp
val PEX_STAT_NUM_FONT_SIZE = 16.2.sp
/** شمارنده‌ی ست‌های انجام‌شده وب (.pex-num: ‏13px‏ × ۰٫۹). */
val PEX_NUM_FONT_SIZE = 11.7.sp
/** فاصله‌ی کاشی‌های آمار وب (.pex-stats: ‏gap:5px‏ × ۰٫۹). */
val PEX_STATS_GAP = 4.5.dp
/** فاصله‌ی تیک‌های ست وب (.pex-setticks: ‏gap:5px‏ × ۰٫۹). */
val PEX_SETTICK_GAP = 4.5.dp
/** حاشیه‌ی ۱٫۵px وب (.pex-muscle-tag، .pex-hist-btn، .pex-addset-btn، .pex-settick) × ۰٫۹. */
val PEX_CARD_BORDER_WIDTH = 1.35.dp
/** فاصله‌ی اضافه‌ی دکمه‌ی تاریخچه از دکمه‌ی آسیب وب (.pex-notch-content button[data-history]{margin-left:3px} × ۰٫۹). */
val PEX_HIST_MARGIN_START = 2.7.dp
/**
 * ارتفاع خط طبیعی Vazirmatn (hhea ‏2100/-1100‏ روی ‏2048‏ = ۱٫۵۶۲۵×)؛ وب line-height:normal دارد.
 * ‏Text‏ اندروید اگر lineHeight نگیرد، ۲۴sp ثابت را از bodyLarge ماتریال۳ به ارث می‌برد و
 * جعبه‌ی متن را بلند می‌کند (تگ عضله ۷۰px به‌جای ۴۶px وب) و آیکون Tabler را از وسط می‌اندازد.
 */
const val PEX_LINE_HEIGHT_FACTOR = 1.5625f

/** شکل کارت ورزشکار وب: بریدگیِ منحنیِ گوشه‌ی بالا-چپ + گوشه‌های ۱۸px بقیه‌ی اضلاع. */
object PexNotchShape : Shape {
    // نقاط دقیق منحنی بریدگی وب (PEX_NOTCH_PTS در app.js)، به پیکسل CSS.
    // internal است تا تست V01313ParityTest دقیق‌بودن‌شان را با وب بسنجد.
    internal val notchPts: List<Pair<Float, Float>> = listOf(66.7f to 0f, 62.4f to 0.6f, 60.4f to 1.2f, 58.8f to 1.8f, 57.7f to 2.4f, 56.7f to 3.0f, 55.7f to 3.6f, 54.9f to 4.1f, 54.3f to 4.7f, 53.5f to 5.3f, 52.9f to 5.9f, 52.3f to 6.5f, 51.9f to 7.1f, 51.3f to 7.7f, 50.9f to 8.3f, 50.5f to 8.9f, 50.2f to 9.5f, 49.8f to 10.1f, 49.4f to 10.7f, 49.2f to 11.3f, 49.0f to 11.8f, 48.6f to 12.4f, 48.4f to 13.0f, 48.2f to 13.6f, 48.0f to 14.2f, 47.8f to 14.8f, 47.8f to 15.4f, 47.6f to 16.0f, 47.4f to 16.6f, 47.4f to 17.2f, 47.4f to 17.8f, 47.2f to 18.4f, 47.2f to 19.0f, 47.2f to 19.5f, 47.2f to 20.1f, 47.2f to 20.7f, 47.2f to 21.3f, 47.2f to 21.9f, 47.2f to 22.5f, 47.2f to 23.1f, 47.2f to 23.7f, 47.2f to 24.3f, 47.2f to 24.9f, 47.2f to 25.5f, 47.2f to 26.1f, 47.2f to 26.7f, 47.2f to 27.2f, 47.2f to 27.8f, 47.2f to 28.4f, 47.2f to 29.0f, 47.2f to 29.6f, 47.0f to 30.2f, 47.0f to 30.8f, 46.8f to 31.4f, 46.8f to 32.0f, 46.6f to 32.6f, 46.4f to 33.2f, 46.2f to 33.8f, 46.0f to 34.4f, 45.8f to 34.9f, 45.6f to 35.5f, 45.4f to 36.1f, 45.2f to 36.7f, 44.8f to 37.3f, 44.4f to 37.9f, 44.2f to 38.5f, 43.8f to 39.1f, 43.4f to 39.7f, 42.8f to 40.3f, 42.5f to 40.9f, 42.1f to 41.5f, 41.5f to 42.1f, 40.9f to 42.6f, 40.1f to 43.2f, 39.5f to 43.8f, 38.7f to 44.4f, 37.9f to 45.0f, 36.9f to 45.6f, 35.7f to 46.2f, 34.6f to 46.8f, 33.0f to 47.4f, 30.8f to 48.0f, 17.8f to 48.6f, 14.6f to 49.2f, 12.6f to 49.8f, 11.3f to 50.3f, 10.1f to 50.9f, 9.1f to 51.5f, 8.3f to 52.1f, 7.5f to 52.7f, 6.7f to 53.3f, 6.1f to 53.9f, 5.5f to 54.5f, 4.9f to 55.1f, 4.5f to 55.7f, 3.9f to 56.3f, 3.6f to 56.9f, 3.2f to 57.5f, 2.8f to 58.0f, 2.4f to 58.6f, 2.2f to 59.2f, 1.8f to 59.8f, 1.6f to 60.4f, 1.4f to 61.0f, 1.2f to 61.6f, 1.0f to 62.2f, 0.8f to 62.8f, 0.6f to 63.4f, 0.4f to 64.0f, 0.4f to 64.6f, 0.2f to 65.2f, 0.2f to 65.7f, 0.0f to 66.3f)

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val scale = density.density * 0.9f // zoom .9 وب
        val r = 18f * scale // شعاع گوشه‌های دیگر (pexNotchClipPath: R=18)
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(notchPts[0].first * scale, notchPts[0].second * scale)
            for (i in 1 until notchPts.size) lineTo(notchPts[i].first * scale, notchPts[i].second * scale)
            lineTo(0f, h - r)
            arcTo(Rect(0f, h - 2f * r, 2f * r, h), 180f, -90f, false)
            lineTo(w - r, h)
            arcTo(Rect(w - 2f * r, h - 2f * r, w, h), 90f, -90f, false)
            lineTo(w, r)
            arcTo(Rect(w - 2f * r, 0f, w, 2f * r), 0f, -90f, false)
            lineTo(notchPts[0].first * scale, 0f)
            close()
        }
        return Outline.Generic(path)
    }
}

/** تگ عضله وب (.pex-muscle-tag): متن لیمویی ۹٫۵px روی پس‌زمینه‌ی لیمویی ۱۰٪. */
@Composable
fun MuscleTag(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier
            .background(PetroColors.Yellow.copy(alpha = 0.10f), RoundedCornerShape(99.dp))
            .border(1.35.dp, PetroColors.Yellow.copy(alpha = 0.5f), RoundedCornerShape(99.dp))
            .padding(PEX_MUSCLE_TAG_PADDING),
        contentAlignment = Alignment.Center,
    ) {
        // تگ عضله وب (.pex-muscle-tag): ‏9.5px‏ × ۰٫۹؛ lineHeight طبیعی Vazirmatn وگرنه
        // پیل با lineHeight ارثی ۲۴sp ماتریال۳ بلند می‌شود (۷۰px به‌جای ۴۶px وب).
        Text(text, color = PetroColors.Yellow, fontSize = PEX_MUSCLE_TAG_FONT_SIZE, lineHeight = PEX_MUSCLE_TAG_FONT_SIZE * PEX_LINE_HEIGHT_FACTOR, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

/** نشان «گرم‌کردن» وب (.pex-warmup-badge). */
@Composable
fun WarmupBadge(modifier: Modifier = Modifier) {
    Box(
        modifier
            .background(PetroColors.Panel2, RoundedCornerShape(99.dp))
            .border(0.9.dp, PetroColors.Border, RoundedCornerShape(99.dp))
            .padding(horizontal = 9.dp, vertical = 2.7.dp),
        contentAlignment = Alignment.Center,
    ) {
        // نشان گرم‌کردن وب (.pex-warmup-badge): ‏9px‏ × ۰٫۹؛ lineHeight طبیعی Vazirmatn.
        Text("گرم‌کردن", color = PetroColors.TextDim, fontSize = PEX_WARMUP_FONT_SIZE, lineHeight = PEX_WARMUP_FONT_SIZE * PEX_LINE_HEIGHT_FACTOR, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

/**
 * کاشی آمار وب (.pex-stat): آیکون لیمویی ۲۳px، برچسب ۹٫۵px، عدد ۱۸px با وزن ۸۰۰.
 * مثل وب فقط وقتی مقدار هست نمایش داده می‌شود.
 */
@Composable
fun PexStatTile(
    icon: String,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val base = if (onClick != null) modifier.clickable(onClick = onClick) else modifier
    Column(
        base
            .background(PetroColors.Panel2, RoundedCornerShape(11.dp))
            .border(1.dp, PetroColors.Border, RoundedCornerShape(11.dp))
            .padding(horizontal = 2.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        TablerIcon(icon, size = PEX_STAT_ICON_SIZE, tint = PetroColors.Yellow)
        // برچسب و عدد کاشی آمار وب (.pex-stat-label ‏9.5px‏ و .pex-stat-num ‏18px‏، هر دو × ۰٫۹)؛
        // lineHeight طبیعی Vazirmatn وگرنه کاشی‌ها با lineHeight ارثی ۲۴sp بلند می‌شوند.
        Text(label, color = PetroColors.TextDim, fontSize = PEX_STAT_LABEL_FONT_SIZE, lineHeight = PEX_STAT_LABEL_FONT_SIZE * PEX_LINE_HEIGHT_FACTOR, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(value, color = PetroColors.Text, fontSize = PEX_STAT_NUM_FONT_SIZE, lineHeight = PEX_STAT_NUM_FONT_SIZE * PEX_LINE_HEIGHT_FACTOR, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** دکمه‌ی «+» وب (.pex-addset-btn): ۳۲px، حاشیه‌ی لیمویی ۱٫۵px، آیکون ti-plus. */
@Composable
fun PexAddSetButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(29.dp)
            .border(PEX_CARD_BORDER_WIDTH, PetroColors.Yellow, RoundedCornerShape(9.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        TablerIcon("plus", size = 15.dp, tint = PetroColors.Yellow)
    }
}

/**
 * تیک ست انجام‌شده وب (.pex-settick): ۳۲px لیمویی با تیک؛
 * در انتظار همگام‌سازی (pending): حاشیه‌ی خط‌چین + ti-cloud-off.
 */
@Composable
fun PexSetTick(pending: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .size(29.dp)
            .background(PetroColors.Yellow.copy(alpha = if (pending) 0.75f else 1f), RoundedCornerShape(9.dp))
            .drawBehind {
                val sw = PEX_CARD_BORDER_WIDTH.toPx()
                val inset = sw / 2f
                drawRoundRect(
                    color = PetroColors.Yellow,
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - sw, size.height - sw),
                    cornerRadius = CornerRadius(9.dp.toPx(), 9.dp.toPx()),
                    style = Stroke(
                        width = sw,
                        pathEffect = if (pending) PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()), 0f) else null,
                    ),
                )
            }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (pending) TablerIcon("cloud-off", size = 14.dp, tint = PetroColors.Panel)
        else TablerIcon("check", size = 20.dp, tint = PetroColors.Panel)
    }
}

/**
 * رسانه‌ی دانلودشده‌ی حرکت (GIF/تصویر/ویدیو) با object-fit:cover وب.
 * - بدون رسانه: آیکون جایگزین (وب: ti-barbell در pex-image، و ti-photo-off در ex-card)
 * - رسانه هست ولی هنوز دانلود نشده: ti-photo-off (وب همین را جایگزینِ img خراب می‌کند)
 * GIF با Glide پخش می‌شود؛ ویدیو بی‌صدا و تکرارشونده.
 * نکته: clip در Compose نمای AndroidView را نمی‌بُرد، پس گوشه‌های گرد با clipToOutline
 * روی خودِ View اعمال می‌شود (cornerRadiusDp).
 * از ۰٫۱۰: فایلِ روی دیسک رمز شده (.enc) است؛ تصویر/GIF در حافظه رمزگشایی و با byte[] به Glide
 * داده می‌شود و ویدیو در یک فایلِ موقتِ خصوصی رمزگشایی و بعد از پخش پاک می‌شود.
 * crop=false یعنی object-fit:contain وب (برای نمای بزرگِ جزئیات حرکت).
 */
@Composable
fun ExerciseMedia(
    localMediaPath: String?,
    mediaKind: String?,
    modifier: Modifier = Modifier,
    fallbackIcon: String = "barbell",
    fallbackSize: Dp = 27.dp,
    fallbackColor: Color = PetroColors.TextDim,
    cornerRadiusDp: Dp = 0.dp,
    crop: Boolean = true,
) {
    val context = LocalContext.current
    val file = remember(localMediaPath) { localMediaPath?.let { File(it) }?.takeIf { it.isFile } }
    val roundOutline = { view: View ->
        if (cornerRadiusDp > 0.dp) {
            view.clipToOutline = true
            view.outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(v: View, outline: android.graphics.Outline) {
                    outline.setRoundRect(0, 0, v.width, v.height, cornerRadiusDp.value * v.resources.displayMetrics.density)
                }
            }
        }
    }
    Box(modifier, contentAlignment = Alignment.Center) {
        when {
            mediaKind == null -> TablerIcon(fallbackIcon, size = fallbackSize, tint = fallbackColor)
            file == null -> TablerIcon("photo-off", size = fallbackSize, tint = PetroColors.TextMute)
            mediaKind == "video" -> {
                val tempFile by produceState<File?>(initialValue = null, file) {
                    value = withContext(Dispatchers.IO) { MediaCrypto.decryptToTemp(context, file, "mp4") }
                }
                DisposableEffect(tempFile) { onDispose { tempFile?.delete() } }
                val tf = tempFile
                if (tf != null) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx -> VideoView(ctx).also(roundOutline) },
                        update = { vv ->
                            if (vv.tag != tf.absolutePath) {
                                vv.tag = tf.absolutePath
                                vv.setVideoPath(tf.absolutePath)
                                vv.setOnPreparedListener { mp ->
                                    mp.isLooping = true
                                    mp.setVolume(0f, 0f)
                                }
                                vv.start()
                            }
                        },
                    )
                } else {
                    TablerIcon("photo-off", size = fallbackSize, tint = PetroColors.TextMute)
                }
            }
            else -> {
                val bytes by produceState<ByteArray?>(initialValue = null, file) {
                    value = withContext(Dispatchers.IO) { MediaCrypto.openBytes(context, file) }
                }
                val data = bytes
                if (data != null) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            ImageView(ctx).apply {
                                scaleType = if (crop) ImageView.ScaleType.CENTER_CROP else ImageView.ScaleType.FIT_CENTER
                                roundOutline(this)
                            }
                        },
                        update = { iv ->
                            if (iv.tag != file.absolutePath) {
                                iv.tag = file.absolutePath
                                Glide.with(iv).load(data).into(iv)
                            }
                        },
                    )
                } else {
                    TablerIcon("photo-off", size = fallbackSize, tint = PetroColors.TextMute)
                }
            }
        }
    }
}

/**
 * تصویر حرکت در کارت ورزشکار وب (.pex-image): ۱۱۲×۱۳۴، گوشه‌ی ۱۴، پس‌زمینه‌ی روشن #eef1f6،
 * تصویر/ویدیو با object-fit:cover، و نشان شمارنده‌ی ست‌های انجام‌شده (.pex-num) گوشه‌ی بالا-راست.
 */
@Composable
fun PexImage(
    localMediaPath: String?,
    mediaKind: String?,
    doneCount: Int,
    showCount: Boolean,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val base = if (onClick != null) modifier.clickable(onClick = onClick) else modifier
    Box(
        base
            .width(101.dp)
            .height(121.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(Color(0xFFEEF1F6)),
        contentAlignment = Alignment.Center,
    ) {
        ExerciseMedia(localMediaPath, mediaKind, Modifier.fillMaxSize(), cornerRadiusDp = 13.dp)
        if (showCount) {
            Box(
                Modifier
                    .align(Alignment.TopStart)
                    .defaultMinSize(minWidth = 22.dp, minHeight = 20.dp)
                    .background(
                        PetroColors.Bg,
                        RoundedCornerShape(topStart = 13.dp, topEnd = 0.dp, bottomStart = 0.dp, bottomEnd = 10.dp),
                    )
                    .padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                // شمارنده‌ی ست‌های انجام‌شده وب (.pex-num): ‏13px‏ × ۰٫۹؛ lineHeight طبیعی Vazirmatn
                // تا نشان با minHeight ‏20dp‏ وب (‏22px‏ × ۰٫۹) هم‌ارتفاع شود، نه ۲۴dp ارثی.
                Text(doneCount.toString(), color = PetroColors.Yellow, fontSize = PEX_NUM_FONT_SIZE, lineHeight = PEX_NUM_FONT_SIZE * PEX_LINE_HEIGHT_FACTOR, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

/** دکمه‌ی ستاره‌ی علاقمندی وب (.fav-tag-btn): دایره‌ی ۲۲px. */
@Composable
private fun FavoriteStarButton(active: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(22.dp)
            .background(if (active) PetroColors.Yellow.copy(alpha = 0.15f) else PetroColors.Panel2, CircleShape)
            .border(1.5.dp, if (active) PetroColors.Yellow else PetroColors.Border, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        TablerIcon(if (active) "star-filled" else "star", size = 13.dp, tint = if (active) PetroColors.Yellow else PetroColors.TextDim)
    }
}

/**
 * کارت کتابخانه‌ی حرکات وب (.ex-card در exCardHtml):
 * تصویر مربعی ۱:۱ با object-fit:cover روی #0c1120، بدنه‌ی ۱۰×۱۲،
 * نام فارسی ۱۳px بولد، نام انگلیسی ۱۱px، متا (تجهیزات · عضلات) ۱۱px،
 * دکمه‌ی ستاره‌ی علاقمندی ۲۲px و نشان GIF.
 */
@Composable
fun ExerciseLibraryCard(
    nameFa: String?,
    nameEn: String,
    equipmentFa: String?,
    musclesFa: List<String>,
    localMediaPath: String?,
    mediaKind: String?,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onFavoriteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = PetroColors.Panel,
        border = BorderStroke(1.dp, PetroColors.Border),
    ) {
        Column {
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .background(Color(0xFF0C1120)),
                contentAlignment = Alignment.Center,
            ) {
                ExerciseMedia(
                    localMediaPath, mediaKind, Modifier.fillMaxSize(),
                    fallbackIcon = "photo-off", fallbackSize = 30.dp, fallbackColor = PetroColors.TextMute,
                    cornerRadiusDp = 14.dp,
                )
                if (mediaKind == "gif") {
                    Box(Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 6.dp)) {
                        Box(
                            Modifier
                                .background(
                                    Brush.horizontalGradient(listOf(PetroColors.Brand, PetroColors.Green)),
                                    RoundedCornerShape(99.dp),
                                )
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("GIF", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FavoriteStarButton(isFavorite, onFavoriteClick)
                    Text(
                        nameFa ?: nameEn, color = PetroColors.Text, fontSize = 13.sp,
                        fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (!nameFa.isNullOrBlank()) {
                    Text(nameEn, color = PetroColors.TextDim, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                val meta = listOfNotNull(
                    equipmentFa?.takeIf { it.isNotBlank() },
                    musclesFa.joinToString("، ").takeIf { it.isNotBlank() },
                ).joinToString(" · ")
                if (meta.isNotBlank()) {
                    Text(meta, color = PetroColors.TextDim, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
