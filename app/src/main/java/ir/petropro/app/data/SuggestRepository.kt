package ir.petropro.app.data

import ir.petropro.app.network.ApiErrors
import ir.petropro.app.network.ApiService
import ir.petropro.app.network.CorrectiveConfigResponse
import ir.petropro.app.network.CorrectivePicksDto
import ir.petropro.app.network.CorrectivePicksRequest
import ir.petropro.app.network.SuggestPlanRequest
import ir.petropro.app.network.SuggestPlanResponse
import ir.petropro.app.network.UserDto

/** فهرست کاربران برای انتخاب ورزشکار (مربی/مدیر) */
class AthletesRepository(private val api: ApiService) {
    suspend fun users(): Result<List<UserDto>> {
        return try {
            val resp = api.users("athlete,coach")
            if (!resp.isSuccessful) return Result.failure(IllegalStateException(ApiErrors.message(resp) ?: "دریافت فهرست ورزشکاران انجام نشد"))
            Result.success(resp.body()?.users.orEmpty())
        } catch (e: Exception) {
            Result.failure(IllegalStateException("بدون اینترنت نمی‌توان فهرست ورزشکاران را گرفت"))
        }
    }
}

/** پیشنهاد برنامه از آنالیز بدن + جریان حرکات اصلاحی */
class SuggestRepository(private val api: ApiService) {
    /** kind: training | diet | both — در حالت اصلاحی نادیده گرفته می‌شود */
    suspend fun suggest(athleteId: Int?, kind: String, corrective: Boolean): Result<SuggestPlanResponse> {
        return try {
            val resp = if (corrective) api.correctiveSuggestPlan(SuggestPlanRequest(athleteId))
            else api.suggestPlan(SuggestPlanRequest(athleteId, kind))
            if (!resp.isSuccessful) {
                return Result.failure(IllegalStateException(ApiErrors.message(resp) ?: "دریافت پیشنهاد انجام نشد"))
            }
            Result.success(resp.body() ?: SuggestPlanResponse())
        } catch (e: Exception) {
            Result.failure(IllegalStateException("بدون اینترنت نمی‌توان پیشنهاد گرفت"))
        }
    }

    suspend fun correctiveConfig(): Result<CorrectiveConfigResponse> {
        return try {
            val resp = api.correctiveConfig()
            if (!resp.isSuccessful) return Result.failure(IllegalStateException(ApiErrors.message(resp) ?: "دریافت مشکلات قامتی انجام نشد"))
            Result.success(resp.body() ?: CorrectiveConfigResponse())
        } catch (e: Exception) {
            Result.failure(IllegalStateException("بدون اینترنت نمی‌توان مشکلات قامتی را گرفت"))
        }
    }

    suspend fun picksLatest(athleteId: Int?): Result<CorrectivePicksDto?> {
        return try {
            val resp = api.correctivePicksLatest(athleteId)
            if (!resp.isSuccessful) return Result.failure(IllegalStateException(ApiErrors.message(resp) ?: "دریافت انتخاب‌های قبلی انجام نشد"))
            Result.success(resp.body()?.picks)
        } catch (e: Exception) {
            Result.failure(IllegalStateException("بدون اینترنت نمی‌توان انتخاب‌های قبلی را گرفت"))
        }
    }

    /** ثبت انتخاب‌های قامتی؛ null یعنی موفق، وگرنه پیام خطا */
    suspend fun savePicks(req: CorrectivePicksRequest): String? {
        return try {
            val resp = api.saveCorrectivePicks(req)
            if (!resp.isSuccessful) return ApiErrors.message(resp) ?: "ثبت انتخاب‌ها انجام نشد"
            null
        } catch (e: Exception) {
            "بدون اینترنت نمی‌توان انتخاب‌ها را ثبت کرد"
        }
    }
}
