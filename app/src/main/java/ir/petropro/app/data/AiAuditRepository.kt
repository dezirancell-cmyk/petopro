package ir.petropro.app.data

import ir.petropro.app.network.ApiErrors
import ir.petropro.app.network.ApiService
import ir.petropro.app.network.AiAuditItemDto

/** «بازرسیِ AI Coach» (مدیر) — GET /api/ai-coach/audit وب (RENDERERS.ai_audit در app_js.js:1666). */
class AiAuditRepository(private val api: ApiService) {
    /** فهرستِ اخیرِ همه‌ی تعامل‌های AI Coach (حداکثر ۵۰ ردیف، مرتب‌شده نزولی) */
    suspend fun audit(): Result<List<AiAuditItemDto>> {
        return try {
            val resp = api.aiCoachAudit()
            if (!resp.isSuccessful) return Result.failure(IllegalStateException(ApiErrors.message(resp) ?: "دریافت بازرسیِ AI Coach انجام نشد"))
            val body = resp.body()
            if (body?.ok != true) return Result.failure(IllegalStateException(body?.error ?: "دریافت بازرسیِ AI Coach انجام نشد"))
            Result.success(body.audit)
        } catch (e: Exception) {
            Result.failure(IllegalStateException("بدون اینترنت نمی‌توان بازرسیِ AI Coach را گرفت"))
        }
    }
}
