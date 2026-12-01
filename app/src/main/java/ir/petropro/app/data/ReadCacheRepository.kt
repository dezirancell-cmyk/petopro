package ir.petropro.app.data

import ir.petropro.app.database.AppDatabase
import ir.petropro.app.database.ReadCacheEntity
import ir.petropro.app.network.ApiService
import kotlinx.coroutines.flow.Flow
import java.io.IOException

/** کلید و مسیر API هر صفحه‌ای که برای نمایش آفلاین کش می‌شود */
object CacheKeys {
    const val PROGRESS = "progress"
    const val WEEKS = "weeks"
    const val MUSCLES_7 = "muscles7"
    const val MUSCLES_28 = "muscles28"
    const val MUSCLES_90 = "muscles90"
    const val ANALYTICS = "analytics"
    const val DIET_PLANS = "diet_plans"
    const val ME = "me"
    const val DASHBOARD = "dashboard"
    const val BODY_LATEST = "body_latest"
    const val BODY_HISTORY = "body_history"
    const val REQUESTS = "requests"
    const val PLANNING = "planning"
    const val FOODS = "foods"
    const val RECOMMENDATIONS = "recommendations"
    const val AI_HISTORY = "ai_history"

    fun pathOf(key: String): String? = PATHS[key]

    private val PATHS: Map<String, String> = mapOf(
        PROGRESS to "api/progress",
        WEEKS to "api/weeks",
        MUSCLES_7 to "api/progress/muscles?days=7",
        MUSCLES_28 to "api/progress/muscles?days=28",
        MUSCLES_90 to "api/progress/muscles?days=90",
        ANALYTICS to "api/progress/analytics",
        DIET_PLANS to "api/diet-plans",
        ME to "api/me",
        DASHBOARD to "api/dashboard",
        BODY_LATEST to "api/body-analysis/latest",
        BODY_HISTORY to "api/body-analysis/history",
        REQUESTS to "api/program-requests",
        PLANNING to "api/myplanning",
        FOODS to "api/foods",
        RECOMMENDATIONS to "api/recommendations/pending",
        AI_HISTORY to "api/ai-coach/history",
    )

    /** هر نقش فقط کش‌هایی را می‌گیرد که سرور برایش مجاز می‌داند (بدون درخواست‌های بی‌فایده‌ی ۴۰۳) */
    fun forRole(role: String?): Map<String, String> {
        val keys = mutableListOf(
            PROGRESS, WEEKS, MUSCLES_7, MUSCLES_28, MUSCLES_90, ANALYTICS,
            DIET_PLANS, ME, DASHBOARD, BODY_LATEST, BODY_HISTORY, REQUESTS, FOODS, PLANNING,
        )
        if (role == "athlete" || role == "pro_athlete") keys += AI_HISTORY
        if (role == "pro_athlete" || role == "coach" || role == "admin") keys += RECOMMENDATIONS
        return keys.associateWith { PATHS.getValue(it) }
    }
}

class ReadCacheRepository(private val api: ApiService, private val db: AppDatabase) {
    fun observe(key: String): Flow<ReadCacheEntity?> = db.readCacheDao().observe(key)

    /** فقط یک کلید را تازه می‌کند (مثلاً تاریخچه‌ی AI بعد از دریافت پاسخ) */
    suspend fun refreshOne(key: String): Boolean {
        val path = CacheKeys.pathOf(key) ?: return false
        return try {
            val resp = api.getJson(path)
            if (!resp.isSuccessful) return false
            val text = resp.body()?.string().orEmpty()
            if (text.isNotBlank()) db.readCacheDao().upsert(ReadCacheEntity(key, text, System.currentTimeMillis()))
            true
        } catch (e: IOException) {
            false
        }
    }

    /** آخرین وزن بدنِ ثبت‌شده در هفته‌ها (برای پیش‌فرضِ پنجره‌ی وزن‌کشی) */
    suspend fun lastBodyWeight(): Double? {
        val json = db.readCacheDao().get(CacheKeys.WEEKS)?.json ?: return null
        return try {
            ir.petropro.app.network.ApiJson.instance
                .decodeFromString(ir.petropro.app.network.WeeksResponse.serializer(), json)
                .weeks.maxByOrNull { it.weekNumber }?.bodyWeightKg
        } catch (e: Exception) {
            null
        }
    }

    /**
     * همه‌ی کش‌ها را از سرور تازه می‌کند. هر خطا فقط همان کلید را رد می‌کند و کش قبلی دست‌نخورده می‌ماند
     * (کاربر بدون اینترنت آخرین اطلاعات دریافت‌شده را می‌بیند). IOException به بالا نمی‌رود.
     * خروجی: false اگر حتی یک درخواست به‌خاطر شبکه شکست خورده باشد.
     */
    suspend fun refreshAll(role: String?): Boolean {
        var networkOk = true
        for ((key, path) in CacheKeys.forRole(role)) {
            // تصمیمِ ارسال‌نشده روی پیشنهادها: تازه‌سازی نکن تا پیشنهادِ تصمیم‌گرفته‌شده دوباره ظاهر نشود
            if (key == CacheKeys.RECOMMENDATIONS && db.outboxDao().unsentCountOfType(ir.petropro.app.database.OutboxType.REC_DECIDE) > 0) continue
            try {
                val resp = api.getJson(path)
                if (!resp.isSuccessful) continue
                val text = resp.body()?.string().orEmpty()
                if (text.isNotBlank()) db.readCacheDao().upsert(ReadCacheEntity(key, text, System.currentTimeMillis()))
            } catch (e: IOException) {
                networkOk = false
                break
            }
        }
        return networkOk
    }
}
