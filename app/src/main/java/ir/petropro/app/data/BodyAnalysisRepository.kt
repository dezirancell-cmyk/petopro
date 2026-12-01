package ir.petropro.app.data

import ir.petropro.app.network.ApiErrors
import ir.petropro.app.network.ApiService
import ir.petropro.app.network.BodyAnalysisCalculateRequest
import ir.petropro.app.network.BodyAnalysisDto
import java.io.IOException

/**
 * آنالیز بدن: خواندن از کش آفلاین (latest/history در SyncManager تازه می‌شوند)،
 * ثبت جدید با POST /api/body-analysis/calculate (موتور محاسبه سمت سرور است)
 * و حذف (فقط مدیر) با DELETE. بدون اینترنت، آخرین آنالیزِ دریافت‌شده نمایش داده می‌شود.
 */
class BodyAnalysisRepository(
    private val api: ApiService,
    private val readCache: ReadCacheRepository,
) {
    fun observeLatest() = readCache.observe(CacheKeys.BODY_LATEST)
    fun observeHistory() = readCache.observe(CacheKeys.BODY_HISTORY)

    suspend fun refresh(): Boolean {
        val a = readCache.refreshOne(CacheKeys.BODY_LATEST)
        val b = readCache.refreshOne(CacheKeys.BODY_HISTORY)
        return a && b
    }

    /** ثبت آنالیز جدید؛ موفقیت = آنالیزِ محاسبه‌شده‌ی سرور. خطا = پیام فارسی سرور. */
    suspend fun calculate(req: BodyAnalysisCalculateRequest): Result<BodyAnalysisDto> {
        return try {
            val resp = api.bodyAnalysisCalculate(req)
            if (resp.isSuccessful) {
                val body = resp.body()
                if (body?.ok == true && body.analysis != null) {
                    readCache.refreshOne(CacheKeys.BODY_LATEST)
                    readCache.refreshOne(CacheKeys.BODY_HISTORY)
                    Result.success(body.analysis)
                } else {
                    Result.failure(IllegalStateException(body?.error ?: "محاسبه‌ی آنالیز انجام نشد"))
                }
            } else {
                Result.failure(IllegalStateException(ApiErrors.message(resp) ?: "محاسبه‌ی آنالیز انجام نشد"))
            }
        } catch (e: IOException) {
            Result.failure(IllegalStateException("بدون اینترنت نمی‌توان آنالیز جدید ثبت کرد"))
        }
    }

    /** حذف از تاریخچه (فقط مدیر) */
    suspend fun delete(id: Int): Boolean {
        return try {
            val resp = api.deleteBodyAnalysis(id)
            if (resp.isSuccessful && resp.body()?.ok == true) {
                readCache.refreshOne(CacheKeys.BODY_LATEST)
                readCache.refreshOne(CacheKeys.BODY_HISTORY)
                true
            } else {
                false
            }
        } catch (e: IOException) {
            false
        }
    }
}
