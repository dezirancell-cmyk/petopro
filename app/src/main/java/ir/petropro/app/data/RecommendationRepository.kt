package ir.petropro.app.data

import androidx.room.withTransaction
import ir.petropro.app.database.AppDatabase
import ir.petropro.app.database.OutboxEntity
import ir.petropro.app.database.OutboxType
import ir.petropro.app.network.RecCounts
import ir.petropro.app.network.RecDecideRequest
import ir.petropro.app.network.RecItemDto
import ir.petropro.app.network.RecommendationsResponse
import kotlinx.serialization.json.Json
import java.util.UUID

/**
 * تصمیم روی پیشنهاد هوشمند (تأیید / ویرایش مقدار / رد). تصمیم همان لحظه از فهرستِ محلی حذف و در Outbox
 * ذخیره می‌شود؛ پس آفلاین هم کار می‌کند و با کلید یکتا فقط یک‌بار به سرور می‌رسد.
 */
class RecommendationRepository(private val db: AppDatabase, private val json: Json) {

    suspend fun decide(item: RecItemDto, decision: String, modifiedValue: Double?) {
        require(decision == "accepted" || decision == "modified" || decision == "rejected")
        require(decision != "modified" || modifiedValue != null)
        db.withTransaction {
            val entry = db.readCacheDao().get(CacheKeys.RECOMMENDATIONS)
            if (entry != null) {
                val parsed = try {
                    json.decodeFromString(RecommendationsResponse.serializer(), entry.json)
                } catch (e: Exception) {
                    null
                }
                if (parsed != null) {
                    val rest = parsed.items.filter { it.id != item.id }
                    val updated = parsed.copy(items = rest, counts = countsOf(rest))
                    db.readCacheDao().upsert(entry.copy(json = json.encodeToString(RecommendationsResponse.serializer(), updated)))
                }
            }
            db.outboxDao().insert(
                OutboxEntity(
                    idemKey = UUID.randomUUID().toString(), type = OutboxType.REC_DECIDE,
                    path = "api/recommendations/${item.id}/decide",
                    bodyJson = json.encodeToString(RecDecideRequest.serializer(), RecDecideRequest(decision, modifiedValue)),
                    createdAt = System.currentTimeMillis(), refKey = "rec:${item.id}",
                )
            )
        }
    }

    companion object {
        fun countsOf(items: List<RecItemDto>) = RecCounts(
            ready = items.count { it.bucket == "ready" },
            maintain = items.count { it.bucket == "maintain" },
            recoveryLow = items.count { it.bucket == "recovery_low" },
            needReview = items.count { it.bucket == "need_review" },
        )
    }
}

/** گفتگو با AI Coach؛ آنلاین‌محور است و آفلاین وانمود نمی‌شود. */
class AiCoachRepository(private val api: ir.petropro.app.network.ApiService) {
    suspend fun ask(question: String): Loaded<String> = try {
        val r = api.aiChat(ir.petropro.app.network.AiChatRequest(question))
        val body = r.body()
        when {
            r.isSuccessful && body != null && body.ok && body.answer != null -> Loaded.Data(body.answer)
            // سرور خطاها (سقف روزانه، غیرفعال‌بودن، ...) را با ok=false و پیام فارسی برمی‌گرداند
            body != null && !body.error.isNullOrBlank() -> Loaded.Failure(body.error)
            else -> Loaded.Failure(ir.petropro.app.network.ApiErrors.message(r) ?: "پاسخی دریافت نشد (${r.code()})")
        }
    } catch (e: java.io.IOException) {
        Loaded.Offline
    }
}
