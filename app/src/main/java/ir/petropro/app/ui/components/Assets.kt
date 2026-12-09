package ir.petropro.app.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxSize
import android.widget.ImageView
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bumptech.glide.Glide
import ir.petropro.app.core.AppContainer
import ir.petropro.app.media.MediaCrypto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File

/** نگاشت «آدرس سرور ← مسیر فایل دانلودشده» برای تصاویر ثابت (لوگو، فرم بدن، نقشه‌ی عضلات، ...) */
val LocalAssetPaths = compositionLocalOf<Map<String, String>> { emptyMap() }

@Composable
fun ProvideAssets(container: AppContainer, content: @Composable () -> Unit) {
    val flow = remember { container.mediaCache.observeDone().map { list -> list.filter { it.localPath != null }.associate { it.url to it.localPath!! } } }
    val map by flow.collectAsStateWithLifecycle(initialValue = emptyMap())
    CompositionLocalProvider(LocalAssetPaths provides map) { content() }
}

/**
 * تصویر ثابت از فایل محلی؛ اگر هنوز دانلود نشده (یا SVG)، fallback نشان داده می‌شود. آفلاین هم کار می‌کند.
 * از ۰٫۱۰ فایلِ روی دیسک رمز شده (.enc) است و در حافظه رمزگشایی می‌شود (SVGها رمز نمی‌شوند و همان fallback را می‌گیرند).
 * گوشه‌های گرد با clipToOutline روی خودِ ImageView اعمال می‌شود، چون clip در Compose نمای AndroidView را نمی‌بُرد.
 */
@Composable
fun AssetImage(
    url: String?,
    modifier: Modifier = Modifier,
    fallback: @Composable () -> Unit = {},
    cornerRadiusDp: androidx.compose.ui.unit.Dp = 0.dp,
) {
    val context = LocalContext.current
    val path = url?.let { LocalAssetPaths.current[it] }
    val isSvg = url?.substringBefore('?')?.endsWith(".svg", ignoreCase = true) == true
    val file = remember(path) { if (isSvg) null else path?.let { File(it) }?.takeIf { it.isFile } }
    val bytes by produceState<ByteArray?>(initialValue = null, file) {
        value = if (file == null) null else withContext(Dispatchers.IO) { MediaCrypto.openBytes(context, file) }
    }
    if (file == null || bytes == null) {
        // جای‌نما مثل وب وسطِ قاب است (.item-thumb با align/justify center در css.css:1424) —
        // در ۰٫۱۳٫۴۸ جای‌نما گوشه‌ی بالا-راست (شروعِ RTL) می‌نشست و شبیه باگ دیده می‌شد.
        Box(modifier, contentAlignment = Alignment.Center) { fallback() }
    } else {
        val data = bytes!!
        AndroidView(
            modifier = modifier,
            factory = { ctx ->
                ImageView(ctx).apply {
                    scaleType = ImageView.ScaleType.FIT_CENTER
                    if (cornerRadiusDp > 0.dp) {
                        clipToOutline = true
                        outlineProvider = object : android.view.ViewOutlineProvider() {
                            override fun getOutline(v: android.view.View, outline: android.graphics.Outline) {
                                outline.setRoundRect(0, 0, v.width, v.height, cornerRadiusDp.value * v.resources.displayMetrics.density)
                            }
                        }
                    }
                }
            },
            update = { iv ->
                // برچسب باید بایت‌هایِ در حال نمایش باشد، نه مسیر فایل: وقتی جنسیت عوض
                // می‌شود، مسیر زودتر از بایت‌ها عوض می‌شود؛ اگر برچسب را با مسیرِ تازه
                // به‌روز کنیم در حالی که data هنوز بایت‌های قبلی است، وقتی بایت‌های تازه
                // می‌رسند برچسب با مسیر برابر است و Glide دوباره بار نمی‌کند — تصویر یک
                // قدم عقب می‌ماند (تصاویر فرم بدن جنسِ مخالف را نشان می‌داد).
                if (iv.tag !== data) {
                    iv.tag = data
                    Glide.with(iv).load(data).into(iv)
                }
            },
        )
    }
}

/**
 * لوگوی برند بدون کادر و پس‌زمینه (مثل وب): لوگوی سفارشی باشگاه اگر هست، وگرنه لوگوی پیش‌فرض پترو پرو
 * که داخل برنامه است (آفلاین هم کار می‌کند).
 */
@Composable
fun BrandLogo(url: String?, size: androidx.compose.ui.unit.Dp, modifier: Modifier = Modifier) {
    AssetImage(
        url, modifier.size(size),
        fallback = {
            androidx.compose.foundation.Image(
                painter = androidx.compose.ui.res.painterResource(ir.petropro.app.R.drawable.logo_petropro),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
            )
        },
    )
}
