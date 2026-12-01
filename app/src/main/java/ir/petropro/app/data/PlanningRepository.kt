package ir.petropro.app.data

import ir.petropro.app.network.ApiErrors
import ir.petropro.app.network.ApiService
import ir.petropro.app.network.PlanningCreateRequest
import ir.petropro.app.network.PlanningNameRequest
import ir.petropro.app.network.PlanningProgramDto
import ir.petropro.app.network.PlanningSaveRequest
import kotlinx.serialization.json.JsonObject
import java.io.IOException

/**
 * برنامه‌ی روزانه (برنامه‌ریزی من): فهرست برنامه‌ها از کش آفلاین خوانده می‌شود و با
 * GET /api/myplanning تازه می‌شود (سرور در اولین GET برنامه‌ی «برنامه اصلی» را می‌سازد)؛
 * تغییرها (state صفحه، نام، کپی، حذف) آنلاین‌اند و بعد از موفقیت کش تازه می‌شود.
 * مثل RequestRepository: خطا به‌صورت پیام فارسی برمی‌گردد، نه Exception.
 */
class PlanningRepository(
    private val api: ApiService,
    private val readCache: ReadCacheRepository,
) {
    fun observe() = readCache.observe(CacheKeys.PLANNING)

    /** تازه‌سازی از سرور؛ false یعنی آفلاین یا خطای سرور (کش قبلی دست‌نخورده می‌ماند) */
    suspend fun refresh(): Boolean = readCache.refreshOne(CacheKeys.PLANNING)

    /** ذخیره‌ی state صفحه (nightStart/nightEnd/activities)؛ null یعنی موفق، وگرنه پیام خطای فارسی */
    suspend fun saveData(id: Int, data: JsonObject): String? {
        return try {
            val resp = api.updatePlanningProgram(id, PlanningSaveRequest(data = data))
            if (resp.isSuccessful && resp.body()?.ok == true) {
                readCache.refreshOne(CacheKeys.PLANNING)
                null
            } else {
                ApiErrors.message(resp) ?: "ذخیره‌ی برنامه‌ی روزانه انجام نشد"
            }
        } catch (e: IOException) {
            "بدون اینترنت نمی‌توان برنامه را ذخیره کرد"
        } catch (e: Exception) {
            "ذخیره‌ی برنامه‌ی روزانه انجام نشد"
        }
    }

    /** ساخت برنامه‌ی جدید؛ موفقیت = برنامه‌ی کامل سرور، خطا = پیام فارسی */
    suspend fun create(name: String): Result<PlanningProgramDto> {
        return try {
            val resp = api.createPlanningProgram(PlanningCreateRequest(name))
            if (!resp.isSuccessful) {
                return Result.failure(IllegalStateException(ApiErrors.message(resp) ?: "ایجاد برنامه انجام نشد"))
            }
            val program = resp.body()?.program
                ?: return Result.failure(IllegalStateException("ایجاد برنامه انجام نشد"))
            readCache.refreshOne(CacheKeys.PLANNING)
            Result.success(program)
        } catch (e: IOException) {
            Result.failure(IllegalStateException("بدون اینترنت نمی‌توان برنامه ساخت"))
        } catch (e: Exception) {
            Result.failure(IllegalStateException("ایجاد برنامه انجام نشد"))
        }
    }

    /** تغییر نام برنامه */
    suspend fun rename(id: Int, name: String): Result<PlanningProgramDto> {
        return try {
            val resp = api.updatePlanningProgram(id, PlanningSaveRequest(name = name))
            if (!resp.isSuccessful) {
                return Result.failure(IllegalStateException(ApiErrors.message(resp) ?: "ذخیره‌ی نام انجام نشد"))
            }
            val program = resp.body()?.program
                ?: return Result.failure(IllegalStateException("ذخیره‌ی نام انجام نشد"))
            readCache.refreshOne(CacheKeys.PLANNING)
            Result.success(program)
        } catch (e: IOException) {
            Result.failure(IllegalStateException("بدون اینترنت نمی‌توان نام را تغییر داد"))
        } catch (e: Exception) {
            Result.failure(IllegalStateException("ذخیره‌ی نام انجام نشد"))
        }
    }

    /** کپی برنامه (نام پیش‌فرض سرور: «نام (کپی)»)؛ موفقیت = کپیِ کامل سرور */
    suspend fun duplicate(id: Int, name: String): Result<PlanningProgramDto> {
        return try {
            val resp = api.duplicatePlanningProgram(id, PlanningNameRequest(name))
            if (!resp.isSuccessful) {
                return Result.failure(IllegalStateException(ApiErrors.message(resp) ?: "کپی برنامه انجام نشد"))
            }
            val program = resp.body()?.program
                ?: return Result.failure(IllegalStateException("کپی برنامه انجام نشد"))
            readCache.refreshOne(CacheKeys.PLANNING)
            Result.success(program)
        } catch (e: IOException) {
            Result.failure(IllegalStateException("بدون اینترنت نمی‌توان برنامه را کپی کرد"))
        } catch (e: Exception) {
            Result.failure(IllegalStateException("کپی برنامه انجام نشد"))
        }
    }

    /** حذف برنامه؛ null یعنی موفق، وگرنه پیام خطا (سرور آخرین برنامه را حذف نمی‌کند) */
    suspend fun delete(id: Int): String? {
        return try {
            val resp = api.deletePlanningProgram(id)
            if (!resp.isSuccessful || resp.body()?.ok != true) {
                return ApiErrors.message(resp) ?: "حذف برنامه انجام نشد"
            }
            readCache.refreshOne(CacheKeys.PLANNING)
            null
        } catch (e: IOException) {
            "بدون اینترنت نمی‌توان برنامه را حذف کرد"
        } catch (e: Exception) {
            "حذف برنامه انجام نشد"
        }
    }
}
