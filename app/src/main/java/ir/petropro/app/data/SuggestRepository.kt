package ir.petropro.app.data

import ir.petropro.app.network.ApiErrors
import ir.petropro.app.network.ApiService
import ir.petropro.app.network.CoachDto
import ir.petropro.app.network.CorrectiveConfigResponse
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import ir.petropro.app.network.CorrectivePicksDto
import ir.petropro.app.network.CorrectivePicksRequest
import ir.petropro.app.network.InviteLinkResponse
import ir.petropro.app.network.SuggestPlanRequest
import ir.petropro.app.network.SuggestPlanResponse
import ir.petropro.app.network.UserCheckinRowDto
import ir.petropro.app.network.UserDto
import ir.petropro.app.network.UserUpsertRequest

/** فهرست کاربران برای انتخاب ورزشکار (مربی/مدیر) + مدیریت ورزشکاران مربی */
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

    /** همه‌ی کاربران (مدیر) — GET /api/users وب؛ role خالی = همه نقش‌ها */
    suspend fun allUsers(role: String?): Result<List<UserDto>> {
        return try {
            val resp = api.users(role)
            if (!resp.isSuccessful) return Result.failure(IllegalStateException(ApiErrors.message(resp) ?: "دریافت فهرست کاربران انجام نشد"))
            Result.success(resp.body()?.users.orEmpty())
        } catch (e: Exception) {
            Result.failure(IllegalStateException("بدون اینترنت نمی‌توان فهرست کاربران را گرفت"))
        }
    }

    /** مربیان فعال — GET /api/coaches وب (برای انتخاب مربی در مودال کاربر) */
    suspend fun coaches(): Result<List<CoachDto>> {
        return try {
            val resp = api.coaches()
            if (!resp.isSuccessful) return Result.failure(IllegalStateException(ApiErrors.message(resp) ?: "دریافت فهرست مربیان انجام نشد"))
            Result.success(resp.body()?.coaches.orEmpty())
        } catch (e: Exception) {
            Result.failure(IllegalStateException("بدون اینترنت نمی‌توان فهرست مربیان را گرفت"))
        }
    }

    /** مدیران (sub_admin) — GET /api/users?role=sub_admin وب (برای فیلد «مدیرِ این مربی») */
    suspend fun managers(): Result<List<CoachDto>> {
        return try {
            val resp = api.users("sub_admin")
            if (!resp.isSuccessful) return Result.failure(IllegalStateException(ApiErrors.message(resp) ?: "دریافت فهرست مدیران انجام نشد"))
            Result.success(resp.body()?.users.orEmpty().map { CoachDto(it.id, it.fullName ?: "") })
        } catch (e: Exception) {
            Result.failure(IllegalStateException("بدون اینترنت نمی‌توان فهرست مدیران را گرفت"))
        }
    }

    /** ورزشکاران مربی — GET /api/users?role=athlete وب */
    suspend fun athletes(): Result<List<UserDto>> {
        return try {
            val resp = api.users("athlete")
            if (!resp.isSuccessful) return Result.failure(IllegalStateException(ApiErrors.message(resp) ?: "دریافت فهرست ورزشکاران انجام نشد"))
            Result.success(resp.body()?.users.orEmpty())
        } catch (e: Exception) {
            Result.failure(IllegalStateException("بدون اینترنت نمی‌توان فهرست ورزشکاران را گرفت"))
        }
    }

    /** ورزشکاران برای صفحه‌ی «ثبت حضور» — ورزشکار و ورزشکار پرو */
    suspend fun checkinUsers(): Result<List<UserDto>> {
        return try {
            val resp = api.users("athlete,pro_athlete")
            if (!resp.isSuccessful) return Result.failure(IllegalStateException(ApiErrors.message(resp) ?: "دریافت فهرست ورزشکاران انجام نشد"))
            Result.success(resp.body()?.users.orEmpty())
        } catch (e: Exception) {
            Result.failure(IllegalStateException("بدون اینترنت نمی‌توان فهرست ورزشکاران را گرفت"))
        }
    }

    /** لینک دعوت شخصی — GET /api/my-invite-link وب */
    suspend fun inviteLink(): Result<InviteLinkResponse> {
        return try {
            val resp = api.inviteLink()
            if (!resp.isSuccessful) return Result.failure(IllegalStateException(ApiErrors.message(resp) ?: "دریافت لینک دعوت انجام نشد"))
            Result.success(resp.body() ?: InviteLinkResponse())
        } catch (e: Exception) {
            Result.failure(IllegalStateException("بدون اینترنت نمی‌توان لینک دعوت را گرفت"))
        }
    }

    /** حذف ورزشکار — DELETE /api/users/{id} وب */
    suspend fun deleteUser(id: Int): Result<Unit> {
        return try {
            val resp = api.deleteUser(id)
            if (!resp.isSuccessful) return Result.failure(IllegalStateException(ApiErrors.message(resp) ?: "حذف ورزشکار انجام نشد"))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(IllegalStateException("بدون اینترنت نمی‌توان ورزشکار را حذف کرد"))
        }
    }

    /** ساخت/ویرایش کاربر — POST /api/users و PUT /api/users/{id} وب */
    suspend fun saveUser(id: Int?, body: UserUpsertRequest): Result<Unit> {
        return try {
            val resp = if (id == null) api.createUser(toUpsertJson(body)) else api.updateUser(id, toUpsertJson(body))
            if (!resp.isSuccessful) return Result.failure(IllegalStateException(ApiErrors.message(resp) ?: "ذخیره‌ی کاربر انجام نشد"))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(IllegalStateException("بدون اینترنت نمی‌توان کاربر را ذخیره کرد"))
        }
    }

    /**
     * بدنه‌ی ساخت/ویرایش کاربر به‌صورت JsonObject: فیلدهای null معمولی حذف می‌شوند
     * (مثل explicitNulls=false وب)، ولی کلیدهای explicitNulls صراحتاً null فرستاده
     * می‌شوند — سرور بین «کلید نیست» و «null» فرق می‌گذارد (پاک‌کردنِ مربی/اشتراک
     * باشگاه/اشتراک پنل فقط با null صریح انجام می‌شود؛ app_py.py).
     */
    private fun toUpsertJson(body: UserUpsertRequest): JsonObject = buildJsonObject {
        body.username?.let { put("username", it) }
        body.role?.let { put("role", it) }
        body.fullName?.let { put("full_name", it) }
        body.password?.let { put("password", it) }
        body.active?.let { put("active", it) }
        putNullableInt("coach_id", body.coachId, body.explicitNulls)
        putNullableInt("manager_id", body.managerId, body.explicitNulls)
        putNullableInt("membership_days", body.membershipDays, body.explicitNulls)
        putNullableInt("membership_sessions", body.membershipSessions, body.explicitNulls)
        putNullableInt("panel_sub_days", body.panelSubDays, body.explicitNulls)
        body.selfCheckinAllowed?.let { put("self_checkin_allowed", it) }
    }

    private fun JsonObjectBuilder.putNullableInt(key: String, value: Int?, explicitNulls: Set<String>) {
        if (value != null) put(key, value) else if (key in explicitNulls) put(key, JsonNull)
    }

    /** ثبت حضور سریع — POST /api/users/{id}/checkin وب (یک جلسه کسر می‌شود) */
    suspend fun quickCheckin(id: Int): Result<Unit> {
        return try {
            val resp = api.quickCheckin(id)
            if (!resp.isSuccessful) return Result.failure(IllegalStateException(ApiErrors.message(resp) ?: "خطا در ثبت حضور"))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(IllegalStateException("بدون اینترنت نمی‌توان حضور را ثبت کرد"))
        }
    }

    /**
     * ثبت حضور سریع با برگرداندن کاربر تازه — POST /api/users/{id}/checkin وب؛
     * برای مودال تاریخچه که رینگ‌های اشتراک را با کاربر تازه به‌روز می‌کند.
     */
    suspend fun quickCheckinWithUser(id: Int): Result<UserDto?> {
        return try {
            val resp = api.quickCheckin(id)
            if (!resp.isSuccessful) return Result.failure(IllegalStateException(ApiErrors.message(resp) ?: "خطا در ثبت حضور"))
            if (resp.body()?.ok != true) return Result.failure(IllegalStateException(resp.body()?.error ?: "خطا در ثبت حضور"))
            Result.success(resp.body()?.user)
        } catch (e: Exception) {
            Result.failure(IllegalStateException("بدون اینترنت نمی‌توان حضور را ثبت کرد"))
        }
    }

    /** تاریخچه‌ی جلسات یک ورزشکار — GET /api/users/{id}/checkins وب */
    suspend fun userCheckins(id: Int): Result<List<UserCheckinRowDto>> {
        return try {
            val resp = api.userCheckins(id)
            if (!resp.isSuccessful) return Result.failure(IllegalStateException(ApiErrors.message(resp) ?: "دریافت تاریخچه جلسات انجام نشد"))
            Result.success(resp.body()?.checkins.orEmpty())
        } catch (e: Exception) {
            Result.failure(IllegalStateException("بدون اینترنت نمی‌توان تاریخچه جلسات را گرفت"))
        }
    }

    /** ویرایش تاریخ/ساعت یک جلسه (مدیر) — PUT /api/users/{uid}/checkins/{cid} وب */
    suspend fun updateCheckin(uid: Int, cid: Int, checkinAtUtc: String): Result<Unit> {
        return try {
            val resp = api.updateUserCheckin(uid, cid, ir.petropro.app.network.CheckinUpdateRequest(checkinAtUtc))
            if (!resp.isSuccessful) return Result.failure(IllegalStateException(ApiErrors.message(resp) ?: "ذخیره‌ی تاریخ/ساعت جلسه انجام نشد"))
            if (resp.body()?.ok != true) return Result.failure(IllegalStateException(resp.body()?.error ?: "ذخیره‌ی تاریخ/ساعت جلسه انجام نشد"))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(IllegalStateException("بدون اینترنت نمی‌توان جلسه را ویرایش کرد"))
        }
    }

    /**
     * حذف یک جلسه (مدیر) — DELETE /api/users/{uid}/checkins/{cid} وب؛
     * کاربر تازه برمی‌گردد (یک جلسه به اشتراک برگردانده می‌شود).
     */
    suspend fun deleteCheckin(uid: Int, cid: Int): Result<UserDto?> {
        return try {
            val resp = api.deleteUserCheckin(uid, cid)
            if (!resp.isSuccessful) return Result.failure(IllegalStateException(ApiErrors.message(resp) ?: "حذف جلسه انجام نشد"))
            if (resp.body()?.ok != true) return Result.failure(IllegalStateException(resp.body()?.error ?: "حذف جلسه انجام نشد"))
            Result.success(resp.body()?.user)
        } catch (e: Exception) {
            Result.failure(IllegalStateException("بدون اینترنت نمی‌توان جلسه را حذف کرد"))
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
