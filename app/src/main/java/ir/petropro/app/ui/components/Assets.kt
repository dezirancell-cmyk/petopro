package ir.petropro.app.ui.components

import android.widget.ImageView
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bumptech.glide.Glide
import ir.petropro.app.core.AppContainer
import kotlinx.coroutines.flow.map
import java.io.File

/** نگاشت «آدرس سرور ← مسیر فایل دانلودشده» برای تصاویر ثابت (لوگو، فرم بدن، نقشه‌ی عضلات، ...) */
val LocalAssetPaths = compositionLocalOf<Map<String, String>> { emptyMap() }

@Composable
fun ProvideAssets(container: AppContainer, content: @Composable () -> Unit) {
    val flow = remember { container.mediaCache.observeDone().map { list -> list.filter { it.localPath != null }.associate { it.url to it.localPath!! } } }
    val map by flow.collectAsStateWithLifecycle(initialValue = emptyMap())
    CompositionLocalProvider(LocalAssetPaths provides map) { content() }
}

/** تصویر ثابت از فایل محلی؛ اگر هنوز دانلود نشده (یا SVG)، fallback نشان داده می‌شود. آفلاین هم کار می‌کند. */
@Composable
fun AssetImage(url: String?, modifier: Modifier = Modifier, fallback: @Composable () -> Unit = {}) {
    val path = url?.let { LocalAssetPaths.current[it] }
    val file = path?.let { File(it) }?.takeIf { it.isFile && !it.name.endsWith(".svg", ignoreCase = true) }
    if (file == null) {
        Box(modifier) { fallback() }
    } else {
        AndroidView(
            modifier = modifier,
            factory = { ctx -> ImageView(ctx).apply { scaleType = ImageView.ScaleType.FIT_CENTER } },
            update = { iv ->
                if (iv.tag != file.absolutePath) {
                    iv.tag = file.absolutePath
                    Glide.with(iv).load(file).into(iv)
                }
            },
        )
    }
}
