package ir.petropro.app.data

import ir.petropro.app.core.SessionStore
import ir.petropro.app.media.MediaCacheManager
import ir.petropro.app.network.ApiService
import java.io.IOException

/** نام و لوگوی باشگاه از /api/mobile/branding (عمومی؛ سرور ۵۱۲ به بالا). لوگو در کش رسانه ذخیره می‌شود. */
class BrandingRepository(private val api: ApiService, private val store: SessionStore, private val media: MediaCacheManager) {
    suspend fun refresh() {
        if (store.serverUrl.isNullOrBlank()) return
        try {
            val resp = api.branding()
            val b = resp.body()
            if (!resp.isSuccessful || b == null || !b.ok) return
            store.gymNameFa = b.gymNameFa.takeIf { it.isNotBlank() }
            store.logoUrl = b.logoUrl?.takeIf { it.isNotBlank() }
            b.logoUrl?.takeIf { it.isNotBlank() }?.let {
                // لوگو فوراً و جدا از صفِ دانلودِ کتابخانه گرفته می‌شود تا هدر سریع درست شود.
                media.downloadAssetNow(it)
            }
        } catch (e: IOException) {
            // آفلاین: آخرین نام و لوگوی ذخیره‌شده نمایش داده می‌شود
        }
    }
}
