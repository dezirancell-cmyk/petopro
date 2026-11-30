package ir.petropro.app

import ir.petropro.app.data.RecommendationRepository
import ir.petropro.app.domain.RecLabels
import ir.petropro.app.domain.RoleTabs
import ir.petropro.app.network.ApiJson
import ir.petropro.app.network.RecDecideRequest
import ir.petropro.app.network.RecommendationsResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * توجه: این JSON از روی کد سرور (api_recommendations_pending در varzesh511.py) ساخته شده، نه خروجیِ اجراشده؛
 * چون پیشنهاد واقعی به موتورهای محاسباتی و داده‌ی تمرین نیاز دارد.
 */
class RecommendationsTest {
    private val sample = """
        {"ok": true,
         "counts": {"ready": 1, "maintain": 1, "recovery_low": 0, "need_review": 0},
         "items": [
           {"id": 11, "athlete_id": 5, "athlete_name": "علی", "exercise_id": 3, "exercise_name": "اسکوات",
            "type": "increase_weight", "bucket": "ready", "old_value": 60.0, "recommended_value": 62.5,
            "reason": "همه‌ی ست‌ها کامل شد", "confidence": 0.8, "notify_coach": false, "session_date": "2026-11-20"},
           {"id": 12, "athlete_id": 5, "athlete_name": "علی", "exercise_id": 4, "exercise_name": "پرس",
            "type": "maintain", "bucket": "maintain", "old_value": 40, "recommended_value": 40,
            "reason": null, "confidence": "medium", "notify_coach": true, "session_date": "2026-11-20"}],
         "deload_alerts": [{"athlete_id": 5, "athlete_name": "علی", "active_count": 2, "signals": ["a"], "avg_recovery": 41.5, "message": "ریکاوری پایین"}]}
    """.trimIndent()

    private val json = ApiJson.instance

    @Test fun parsesItemsWithMixedValueTypes() {
        val r = json.decodeFromString(RecommendationsResponse.serializer(), sample)
        assertEquals(2, r.items.size)
        assertEquals("increase_weight", r.items[0].type)
        assertEquals(1, r.deloadAlerts.size)
        assertEquals("ریکاوری پایین", r.deloadAlerts[0].message)
    }

    @Test fun countsAreRecomputedAfterADecision() {
        val r = json.decodeFromString(RecommendationsResponse.serializer(), sample)
        val rest = r.items.filter { it.id != 11 }
        val c = RecommendationRepository.countsOf(rest)
        assertEquals(0, c.ready); assertEquals(1, c.maintain)
    }

    @Test fun decisionBodyMatchesServerContract() {
        assertEquals("{\"decision\":\"accepted\"}", json.encodeToString(RecDecideRequest.serializer(), RecDecideRequest("accepted")))
        assertEquals("{\"decision\":\"modified\",\"modified_value\":65.0}", json.encodeToString(RecDecideRequest.serializer(), RecDecideRequest("modified", 65.0)))
    }

    @Test fun labelsCoverServerTypes() {
        for (t in listOf("increase_weight", "maintain", "maintain_or_reduce", "reduce_intensity_recovery", "review_required", "coach_review")) {
            assertTrue(t, RecLabels.type(t) != t)
        }
        for (b in listOf("ready", "maintain", "recovery_low", "need_review")) assertTrue(b, RecLabels.bucket(b) != b)
    }

    @Test fun recommendationsAndAiCoachAvailabilityPerRole() {
        assertTrue(RoleTabs.extras(RoleTabs.PRO_ATHLETE).any { it.key == "recommendations" })
        assertTrue(RoleTabs.extras(RoleTabs.PRO_ATHLETE).any { it.key == "ai_coach" })
        assertTrue(RoleTabs.extras(RoleTabs.ATHLETE).any { it.key == "ai_coach" })
        assertFalse(RoleTabs.extras(RoleTabs.ATHLETE).any { it.key == "recommendations" })
        assertTrue(RoleTabs.extras(RoleTabs.COACH).any { it.key == "recommendations" })
        assertTrue(RoleTabs.extras(RoleTabs.ADMIN).any { it.key == "recommendations" })
        // AI Coach برای مربی/مدیر در وب «دستیار هوشمند مربی» است و جداگانه پیاده می‌شود
        assertFalse(RoleTabs.extras(RoleTabs.COACH).any { it.key == "ai_coach" })
    }
}
