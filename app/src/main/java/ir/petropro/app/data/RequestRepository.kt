package ir.petropro.app.data

import ir.petropro.app.network.ApiErrors
import ir.petropro.app.network.ApiService
import ir.petropro.app.network.DietRequestCreateRequest
import ir.petropro.app.network.DietRequestDto
import ir.petropro.app.network.ProgramRequestCreateRequest
import ir.petropro.app.network.RequestStatusRequest
import java.io.IOException

/**
 * درخواست برنامه: ورزشکار با POST /api/program-requests (تمرینی) و/یا
 * POST /api/diet-requests (غذایی) درخواست می‌دهد — مثل وب که هر دو را موازی می‌فرستد.
 * لیست از کش آفلاین خوانده می‌شود (GET /api/program-requests در SyncManager تازه می‌شود).
 * مربی/مدیر می‌توانند وضعیت را «بررسی‌شده» کنند؛ حذف فقط مدیر.
 */
class RequestRepository(
    private val api: ApiService,
    private val readCache: ReadCacheRepository,
) {
    fun observe() = readCache.observe(CacheKeys.REQUESTS)

    suspend fun refresh(): Boolean = readCache.refreshOne(CacheKeys.REQUESTS)

    /** null یعنی موفقیت؛ وگرنه پیام خطای فارسی سرور */
    suspend fun submitProgram(req: ProgramRequestCreateRequest): String? {
        return try {
            val resp = api.createProgramRequest(req)
            if (resp.isSuccessful && resp.body()?.ok == true) {
                readCache.refreshOne(CacheKeys.REQUESTS)
                null
            } else {
                ApiErrors.message(resp) ?: "ارسال درخواست تمرینی انجام نشد"
            }
        } catch (e: IOException) {
            "بدون اینترنت نمی‌توان درخواست فرستاد"
        }
    }

    suspend fun submitDiet(req: DietRequestCreateRequest): String? {
        return try {
            val resp = api.createDietRequest(req)
            if (resp.isSuccessful && resp.body()?.ok == true) {
                null
            } else {
                ApiErrors.message(resp) ?: "ارسال درخواست غذایی انجام نشد"
            }
        } catch (e: IOException) {
            "بدون اینترنت نمی‌توان درخواست فرستاد"
        }
    }

    /** فهرست درخواست‌های غذایی (مربی/مدیر) — زنده مثل وب، بدون کش (loadDietRequestsPanel) */
    suspend fun dietRequests(): Result<List<DietRequestDto>> {
        return try {
            val resp = api.dietRequests()
            if (resp.isSuccessful) Result.success(resp.body()?.requests.orEmpty())
            else Result.failure(IllegalStateException(ApiErrors.message(resp) ?: "دریافت درخواست‌های غذایی انجام نشد"))
        } catch (e: IOException) {
            Result.failure(IllegalStateException("بدون اینترنت نمی‌توان درخواست‌های غذایی را گرفت"))
        }
    }

    /** علامت‌گذاری درخواست غذایی به‌عنوان بررسی‌شده (مربی/مدیر) */
    suspend fun markDietReviewed(id: Int): Boolean {
        return try {
            val resp = api.dietRequestStatus(id, RequestStatusRequest("reviewed"))
            resp.isSuccessful && resp.body()?.ok == true
        } catch (e: IOException) {
            false
        }
    }

    /** علامت‌گذاری به‌عنوان بررسی‌شده (مربی/مدیر) */
    suspend fun markReviewed(id: Int): Boolean {
        return try {
            val resp = api.programRequestStatus(id, RequestStatusRequest("reviewed"))
            if (resp.isSuccessful && resp.body()?.ok == true) {
                readCache.refreshOne(CacheKeys.REQUESTS)
                true
            } else {
                false
            }
        } catch (e: IOException) {
            false
        }
    }

    /** حذف درخواست (فقط مدیر) */
    suspend fun delete(id: Int): Boolean {
        return try {
            val resp = api.deleteProgramRequest(id)
            if (resp.isSuccessful && resp.body()?.ok == true) {
                readCache.refreshOne(CacheKeys.REQUESTS)
                true
            } else {
                false
            }
        } catch (e: IOException) {
            false
        }
    }
}
