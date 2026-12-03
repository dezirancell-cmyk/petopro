package ir.petropro.app.data

import ir.petropro.app.network.AiChatRequest
import ir.petropro.app.network.AiHistoryItem
import ir.petropro.app.network.ApiErrors
import ir.petropro.app.network.ApiService

/**
 * «دستیارِ هوشمندِ مربی» (مربی/مدیر) — POST /api/ai-coach/coach-chat و
 * GET /api/ai-coach/coach-history وب (app_py.py:7165/7209؛ فقط مربی و مدیر).
 * Endpoint جدا از چتِ ورزشکار (POST /api/ai-coach/chat) با Contextِ چندورزشکاری؛
 * شکلِ درخواست/پاسخ با چتِ ورزشکار یکی است، پس همان DTOها (AiChatRequest /
 * AiChatResponse / AiHistoryItem) دوباره استفاده می‌شوند. مثل AiCoachRepository
 * آنلاین‌محور است و آفلاین وانمود نمی‌شود؛ تاریخچه فقط ۲۰ ردیفِ اخیر است.
 */
class CoachAssistantRepository(private val api: ApiService) {

    suspend fun ask(question: String): Loaded<String> = try {
        val r = api.coachChat(AiChatRequest(question))
        val body = r.body()
        when {
            r.isSuccessful && body != null && body.ok && body.answer != null -> Loaded.Data(body.answer)
            // سرور خطاها (سوال خالی/طولانی، سقف روزانه، غیرفعال‌بودن، ...) را با ok=false و پیام فارسی برمی‌گرداند
            body != null && !body.error.isNullOrBlank() -> Loaded.Failure(body.error)
            else -> Loaded.Failure(ApiErrors.message(r) ?: "پاسخی دریافت نشد (${r.code()})")
        }
    } catch (e: java.io.IOException) {
        Loaded.Offline
    }

    /** تاریخچه‌ی چتِ خودِ مربی — ۲۰ ردیفِ اخیر، قدیمی به جدید (مثل وب reversed). */
    suspend fun history(): Result<List<AiHistoryItem>> {
        return try {
            val resp = api.coachChatHistory()
            if (!resp.isSuccessful) return Result.failure(IllegalStateException(ApiErrors.message(resp) ?: "دریافت تاریخچه‌ی دستیارِ مربی انجام نشد"))
            val body = resp.body()
            if (body?.ok != true) return Result.failure(IllegalStateException(body?.error ?: "دریافت تاریخچه‌ی دستیارِ مربی انجام نشد"))
            Result.success(body.history)
        } catch (e: Exception) {
            Result.failure(IllegalStateException("بدون اینترنت نمی‌توان تاریخچه‌ی دستیارِ مربی را گرفت"))
        }
    }
}
