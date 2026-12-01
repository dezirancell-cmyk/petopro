package ir.petropro.app

import ir.petropro.app.network.ApiErrors
import ir.petropro.app.network.ApiJson
import ir.petropro.app.network.BodyAnalysisHistoryResponse
import ir.petropro.app.network.BodyAnalysisLatestResponse
import ir.petropro.app.network.CheckinResponse
import ir.petropro.app.network.CorrectiveConfigResponse
import ir.petropro.app.network.DashboardResponse
import ir.petropro.app.network.DeloadResponse
import ir.petropro.app.network.ExerciseHistoryResponse
import ir.petropro.app.network.FoodsResponse
import ir.petropro.app.network.InjuryListResponse
import ir.petropro.app.network.InjuryMessagesResponse
import ir.petropro.app.network.NotificationsResponse
import ir.petropro.app.network.OkResponse
import ir.petropro.app.network.LoginResponse
import ir.petropro.app.network.ManifestResponse
import ir.petropro.app.network.MediaManifestResponse
import ir.petropro.app.network.ProgramRequestCreateRequest
import ir.petropro.app.network.ProgramRequestsResponse
import ir.petropro.app.network.ProgramResponse
import ir.petropro.app.network.ProgressAnalyticsResponse
import ir.petropro.app.network.RegisterRequest
import ir.petropro.app.network.RegisterResponse
import ir.petropro.app.network.SetLogRequest
import ir.petropro.app.network.SetLogResponse
import ir.petropro.app.network.SetsTodayResponse
import ir.petropro.app.network.SuggestPlanResponse
import ir.petropro.app.network.UsersResponse
import ir.petropro.app.network.WeekDetailResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import org.junit.Test

/** نمونه‌ها (fixtures) با اجرای واقعیِ کد سرور نسخه ۵۱۱ ساخته شده‌اند؛ این تست‌ها قرارداد DTOها را با سرور تضمین می‌کنند. */
class ContractParsingTest {
    private val json = ApiJson.instance
    private fun fixture(name: String): String =
        javaClass.classLoader!!.getResource("fixtures/$name.json")!!.readText(Charsets.UTF_8)

    @Test fun login() {
        val r = json.decodeFromString(LoginResponse.serializer(), fixture("login_ok"))
        assertTrue(r.ok)
        assertEquals("FIXTURE_TOKEN", r.token)
        assertEquals("athlete", r.user?.role)
        assertNotNull(r.user?.id)
        val bad = ApiErrors.parse(fixture("login_bad"))
        assertFalse(bad!!.ok)
        assertNotNull(bad.error)
    }

    @Test fun program() {
        val p = json.decodeFromString(ProgramResponse.serializer(), fixture("program_get")).program!!
        assertEquals(2, p.days.size)
        val first = p.days[0].items[0]
        assertEquals("اسکوات", first.nameFa)
        assertEquals(3, first.sets)
        assertEquals("8-12", first.reps)
        assertEquals(60.0, first.weightKg!!, 0.0)
        assertEquals(listOf("/static/library_cache_media/animated/0001.gif"), first.images)
        assertTrue(p.days[0].items[1].isWarmup)
        assertEquals(45, p.days[1].items[0].setTimeSeconds)
    }

    @Test fun manifest() {
        val m = json.decodeFromString(ManifestResponse.serializer(), fixture("manifest"))
        assertEquals(1, m.programs.size)
        assertTrue(m.programs[0].hash.isNotEmpty())
        assertTrue(m.programs[0].active)
    }

    @Test fun mediaManifest() {
        val m = json.decodeFromString(MediaManifestResponse.serializer(), fixture("media_manifest"))
        val gif = m.media.first { it.url.endsWith(".gif") && it.local }
        assertEquals("gif", gif.kind)
        assertEquals(64, gif.sha256!!.length)
        assertNotNull(gif.size)
        assertFalse(m.media.first { !it.local }.url.startsWith("/static/"))
    }

    @Test fun setLogResponses() {
        val ok = json.decodeFromString(SetLogResponse.serializer(), fixture("set_log_ok"))
        assertTrue(ok.ok); assertEquals(true, ok.done); assertNull(ok.remappedItemId)
        val unchanged = json.decodeFromString(SetLogResponse.serializer(), fixture("set_log_unchanged"))
        assertEquals(true, unchanged.unchanged)
        val conflict = ApiErrors.parse(fixture("set_log_conflict"))!!
        assertEquals("item_removed", conflict.conflict)
        assertEquals("409", fixture("set_log_conflict_status").trim())
    }

    @Test fun checkinResponses() {
        val ok = json.decodeFromString(CheckinResponse.serializer(), fixture("checkin_ok"))
        assertEquals(true, ok.applied); assertNull(ok.conflict); assertNotNull(ok.readiness)
        val newer = json.decodeFromString(CheckinResponse.serializer(), fixture("checkin_server_newer"))
        assertEquals("server_newer", newer.conflict); assertEquals(false, newer.applied)
    }

    @Test fun setsToday() {
        val s = json.decodeFromString(SetsTodayResponse.serializer(), fixture("sets_today"))
        assertEquals(1, s.done.size)
        assertEquals(1, s.done[0].setNumber)
        assertEquals(10, s.done[0].repsDone)
    }

    @Test fun setLogRequestSerializationMatchesServerContract() {
        val req = SetLogRequest(itemId = 5, setNumber = 2, date = "2026-11-21", done = true, weightKg = 60.0, repsDone = 10,
            clientTs = "2026-11-21T10:00:00", programId = 1, dayIndex = 0, exerciseId = 3, orderIndex = 0)
        val text = json.encodeToString(SetLogRequest.serializer(), req)
        assertTrue(text.contains("\"item_id\":5"))
        assertTrue(text.contains("\"set_number\":2"))
        assertTrue(text.contains("\"done\":true"))
        assertTrue(text.contains("\"client_ts\":\"2026-11-21T10:00:00\""))
        assertFalse("null فیلدها نباید ارسال شوند", text.contains("\"rpe\""))
        // بازگشت‌پذیری (Outbox بدنه را به‌صورت متن ذخیره و بعداً دوباره می‌خواند)
        assertEquals(req, json.decodeFromString(SetLogRequest.serializer(), text))
    }

    @Test fun notificationsAndDevices() {
        val n = json.decodeFromString(NotificationsResponse.serializer(), fixture("notifications_list"))
        val first = n.notifications[0]
        assertEquals("injury_reply", first.kind)
        // data شامل عدد (report_id) و متن (route) است
        assertEquals("injury/1", (first.data["route"] as JsonPrimitive).contentOrNull)
        assertEquals(1, n.unreadCount)
        assertFalse(first.read)
        assertTrue(json.decodeFromString(OkResponse.serializer(), fixture("device_register")).ok)
        assertEquals(0, json.decodeFromString(NotificationsResponse.serializer(), "{\"ok\":true,\"unread_count\":0}").unreadCount)
    }

    @Test fun register() {
        val r = json.decodeFromString(RegisterResponse.serializer(), fixture("register_ok"))
        assertTrue(r.ok)
        assertEquals(7, r.user?.id)
        assertEquals("09123456789", r.user?.username)
        assertEquals("athlete", r.user?.role)
        assertEquals("علی رضایی", r.user?.fullName)
        assertEquals("FIXTURE_CSRF", r.csrfToken)
        // بدنه‌ی ارسالی: honeypot وب همیشه خالی فرستاده می‌شود
        val body = json.encodeToString(
            RegisterRequest.serializer(),
            RegisterRequest(fullName = "علی رضایی", username = "09123456789", password = "secret12", referralCode = ""),
        )
        assertTrue(body.contains("\"website\":\"\""))
        assertTrue(body.contains("\"full_name\":\"علی رضایی\""))
    }

    @Test fun injury() {
        val list = json.decodeFromString(InjuryListResponse.serializer(), fixture("injury_list"))
        assertEquals(1, list.reports.size)
        assertEquals("اسکوات", list.reports[0].exerciseName)
        assertTrue(list.reports[0].unread)
        val conv = json.decodeFromString(InjuryMessagesResponse.serializer(), fixture("injury_messages"))
        assertEquals("coach", conv.messages.last().senderRole)
        assertNotNull(conv.report)
        assertEquals(1, json.decodeFromString(OkResponse.serializer(), fixture("injury_create")).id)
    }

    @Test fun dashboard() {
        val d = json.decodeFromString(DashboardResponse.serializer(), fixture("dashboard"))
        assertTrue(d.ok)
        val s = d.stats!!
        assertEquals(12, s.athletes)
        assertEquals(8, s.programs)
        assertEquals(1240, s.exercises)
        assertEquals(3, s.coaches)
        assertEquals(2, s.pendingRequests)
        assertEquals(1, s.pendingInjuries)
        assertEquals(45, s.sessionsDone)
        assertEquals(3, s.bodyAnalysesCount)
        assertEquals(12, s.membershipDaysRemaining)
        assertEquals(30, s.membershipDays)
        assertEquals(5, s.membershipSessions)
        assertEquals(12, s.membershipSessionsTotal)
    }

    @Test fun progressAnalytics() {
        val a = json.decodeFromString(ProgressAnalyticsResponse.serializer(), fixture("analytics"))
        assertTrue(a.ok)
        assertEquals(5400.0, a.thisWeekTonnage, 0.0)
        assertEquals(4800.0, a.lastWeekTonnage, 0.0)
        assertEquals(320, a.totalSets)
        assertEquals(2, a.personalRecords.size)
        val pr = a.personalRecords[0]
        assertEquals("پرس سینه", pr.nameFa)
        assertEquals(80.0, pr.weightKg!!, 0.0)
        assertEquals(5, pr.repsDone)
        assertEquals(90.5, pr.est1rm!!, 0.0)
        assertEquals(1, a.daily.size)
        assertEquals(12, a.daily[0].setsCount)
    }

    @Test fun bodyAnalysis() {
        val latest = json.decodeFromString(BodyAnalysisLatestResponse.serializer(), fixture("body_analysis_latest"))
        assertTrue(latest.ok)
        val a = latest.analysis!!
        assertEquals(11, a.id)
        assertEquals("male", a.gender)
        assertEquals(26.0, a.bmi!!, 0.0)
        assertEquals(22.5, a.bodyFatPercent!!, 0.0)
        assertEquals("navy", a.bodyFatMethod)
        assertEquals("male_average", a.bodyTypeId)
        assertEquals("fat_loss", a.recommendedPath)
        assertEquals(2712.0, a.tdee!!, 0.0)
        assertEquals(63.0, a.idealWeightMinKg!!, 0.0)
        assertEquals(78.0, a.idealWeightMaxKg!!, 0.0)
        assertEquals(listOf("full_gym"), a.equipment)
        val hist = json.decodeFromString(BodyAnalysisHistoryResponse.serializer(), fixture("body_analysis_history"))
        assertEquals(2, hist.history.size)
        assertTrue(hist.history[0].createdAt!! > hist.history[1].createdAt!!)
        assertEquals(85.0, hist.history[1].weightKg!!, 0.0)
    }

    @Test fun programRequests() {
        val r = json.decodeFromString(ProgramRequestsResponse.serializer(), fixture("program_requests"))
        assertTrue(r.ok)
        assertEquals(1, r.requests.size)
        val req = r.requests[0]
        assertEquals("علی رضایی", req.athleteName)
        assertEquals("hypertrophy", req.goal)
        assertEquals("افزایش حجم عضلانی (هایپرتروفی)", req.goalFa)
        assertEquals("intermediate", req.experience)
        assertEquals(4, req.daysPerWeek)
        assertEquals(listOf("full_gym"), req.equipment)
        assertEquals("pending", req.status)
        assertEquals("در انتظار بررسی", req.statusFa)
        // بدنه‌ی ارسالی ثبت درخواست: همان فیلدهای POST /api/program-requests وب
        val body = json.encodeToString(
            ProgramRequestCreateRequest.serializer(),
            ProgramRequestCreateRequest(
                goal = "hypertrophy", experience = "intermediate", daysPerWeek = 4,
                equipment = listOf("full_gym"), limitations = listOf("none"),
                sessionTime = "t45_60", trainingPriority = "balanced",
                movementPreference = "mixed", healthStatus = "good",
                age = 28, height = 178.0, weight = 82.5,
            ),
        )
        assertTrue(body.contains("\"goal\":\"hypertrophy\""))
        assertTrue(body.contains("\"days_per_week\":4"))
        assertTrue(body.contains("\"training_priority\":\"balanced\""))
    }

    @Test fun suggestPlan() {
        val r = json.decodeFromString(SuggestPlanResponse.serializer(), fixture("suggest_plan"))
        assertTrue(r.ok)
        assertEquals(7, r.athleteId)
        val training = r.training!!
        assertEquals(3, training.days.size)
        assertEquals("روز ۱ — فشاری و پایین‌تنه", training.days[0].dayName)
        assertEquals(45, training.days[0].restSeconds)
        val warmup = training.days[0].items.first { it.isWarmup }
        assertEquals(360, warmup.setTimeSeconds)
        assertEquals(1, warmup.sets)
        assertEquals("گرم‌کردن", warmup.muscleFa)
        val main = training.days[0].items.first { !it.isWarmup }
        assertEquals("10-12", main.reps)
        assertEquals(20.0, main.weightKg!!, 0.0)
        val diet = r.diet!!
        assertEquals("کاهش وزن", diet.goal)
        assertEquals(1800.0, diet.targetCalories!!, 0.0)
        assertEquals(4, diet.meals.size)
        assertEquals(150.0, diet.meals[0].items[0].amountG, 0.0)
        assertEquals(247.5, diet.meals[0].items[0].calories, 0.001)
    }

    @Test fun correctiveConfig() {
        val r = json.decodeFromString(CorrectiveConfigResponse.serializer(), fixture("corrective_config"))
        assertTrue(r.ok)
        assertEquals(3, r.problems.size)
        assertEquals("forward_head", r.problems[0].id)
        assertEquals("forward-head", r.problems[0].file)
        assertEquals("سر به جلو", r.problems[0].fa)
        assertNotNull(r.disclaimer)
    }

    @Test fun users() {
        val r = json.decodeFromString(UsersResponse.serializer(), fixture("users"))
        assertTrue(r.ok)
        assertEquals(2, r.users.size)
        assertEquals("علی رضایی", r.users[0].fullName)
        assertEquals("athlete", r.users[0].role)
        assertEquals("مربی", r.users[1].roleFa)
    }

    @Test fun weekDetail() {
        val r = json.decodeFromString(WeekDetailResponse.serializer(), fixture("week_detail"))
        assertTrue(r.ok)
        val w = r.week!!
        assertEquals(3, w.weekNumber)
        assertEquals(80, w.pct)
        assertEquals(42, w.totalSets)
        assertEquals(12, w.maxSets)
        assertEquals("male", w.gender)
        assertEquals(3, w.muscles.size)
        assertEquals("سینه", w.muscles[0].labelFa)
        assertEquals(2400.0, w.muscles[0].tonnage, 0.0)
    }

    @Test fun foods() {
        val r = json.decodeFromString(FoodsResponse.serializer(), fixture("foods"))
        assertTrue(r.ok)
        assertEquals(2, r.foods.size)
        val chicken = r.foods[0]
        assertEquals("سینه مرغ", chicken.nameFa)
        assertEquals(165.0, chicken.calories, 0.0)
        assertEquals(31.0, chicken.protein, 0.0)
        assertEquals(100.0, chicken.defaultAmountG, 0.0)
        assertEquals(150.0, r.foods[1].defaultAmountG, 0.0)
    }

    @Test fun exerciseHistory() {
        val r = json.decodeFromString(ExerciseHistoryResponse.serializer(), fixture("exercise_history"))
        assertTrue(r.ok)
        assertEquals(2, r.sessions.size)
        assertEquals(2, r.sessions[0].sets.size)
        assertEquals(20.0, r.sessions[0].sets[0].weightKg!!, 0.0)
        assertEquals(12, r.sessions[0].sets[0].repsDone)
        assertEquals(22.0, r.pr!!.weightKg!!, 0.0)
        assertEquals(29.3, r.pr!!.est1rm!!, 0.001)
        assertNotNull(r.performance)
        assertNotNull(r.recommendation)
    }

    @Test fun deloadSignal() {
        val r = json.decodeFromString(DeloadResponse.serializer(), fixture("deload_signal"))
        assertTrue(r.ok)
        val d = r.deload!!
        assertTrue(d.recommended)
        assertEquals(3, d.activeCount)
        assertTrue(d.enoughData)
        assertEquals(62, d.avgRecovery)
        assertEquals(true, d.signals["declining_performance"])
        assertEquals(false, d.signals["rising_rpe"])
        assertEquals(true, d.signals["low_recovery"])
        assertTrue(d.message!!.contains("Deload"))
    }
}
