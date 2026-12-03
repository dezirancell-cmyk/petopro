package ir.petropro.app.data

import ir.petropro.app.network.ApiErrors
import ir.petropro.app.network.ApiService
import ir.petropro.app.network.LearningApplyRequest
import ir.petropro.app.network.LearningHistoryRowDto
import ir.petropro.app.network.LearningInsightsDto
import ir.petropro.app.network.LearningResetRequest

/** یادگیریِ داده‌محور (مدیر) — endpointهای /api/learning وب (RENDERERS.learning در app_js.js:1803). */
class LearningRepository(private val api: ApiService) {
    /** آمار یادگیری — GET /api/learning/insights وب */
    suspend fun insights(): Result<LearningInsightsDto> {
        return try {
            val resp = api.learningInsights()
            if (!resp.isSuccessful) return Result.failure(IllegalStateException(ApiErrors.message(resp) ?: "دریافت آمار یادگیری انجام نشد"))
            val body = resp.body()
            if (body?.insights == null) return Result.failure(IllegalStateException(body?.error ?: "دریافت آمار یادگیری انجام نشد"))
            Result.success(body.insights)
        } catch (e: Exception) {
            Result.failure(IllegalStateException("بدون اینترنت نمی‌توان آمار یادگیری را گرفت"))
        }
    }

    /** اعمال مقدار — POST /api/learning/apply وب؛ مقدارِ جدید (گردشده به گام) را برمی‌گرداند */
    suspend fun apply(value: Double, reason: String, sampleSize: Int?): Result<Double> {
        return try {
            val resp = api.learningApply(LearningApplyRequest(value = value, reason = reason, sampleSize = sampleSize))
            if (!resp.isSuccessful) return Result.failure(IllegalStateException(ApiErrors.message(resp) ?: "اعمال مقدار انجام نشد"))
            Result.success(resp.body()?.value ?: value)
        } catch (e: Exception) {
            Result.failure(IllegalStateException("بدون اینترنت نمی‌توان مقدار را اعمال کرد"))
        }
    }

    /** بازگشت به پیش‌فرض — POST /api/learning/reset وب؛ مقدار پیش‌فرض را برمی‌گرداند */
    suspend fun reset(): Result<Double> {
        return try {
            val resp = api.learningReset(LearningResetRequest())
            if (!resp.isSuccessful) return Result.failure(IllegalStateException(ApiErrors.message(resp) ?: "بازگشت به پیش‌فرض انجام نشد"))
            Result.success(resp.body()?.value ?: 2.5)
        } catch (e: Exception) {
            Result.failure(IllegalStateException("بدون اینترنت نمی‌توان به پیش‌فرض برگشت"))
        }
    }

    /** تاریخچه‌ی تغییرات Configuration — GET /api/learning/config-history وب */
    suspend fun configHistory(): Result<List<LearningHistoryRowDto>> {
        return try {
            val resp = api.learningConfigHistory("weight_increment_kg")
            if (!resp.isSuccessful) return Result.failure(IllegalStateException(ApiErrors.message(resp) ?: "دریافت تاریخچه انجام نشد"))
            Result.success(resp.body()?.history.orEmpty())
        } catch (e: Exception) {
            Result.failure(IllegalStateException("بدون اینترنت نمی‌توان تاریخچه را گرفت"))
        }
    }
}
