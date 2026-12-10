package ir.petropro.app.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/** ساختارها دقیقاً از پاسخ‌های واقعی سرور نسخه ۵۱۱ گرفته شده‌اند (نمونه‌ها در app/src/test/resources/fixtures). */

@Serializable
data class LoginRequest(
    val username: String,
    val password: String,
    @SerialName("device_id") val deviceId: String,
    @SerialName("device_name") val deviceName: String? = null,
)

@Serializable
data class UserDto(
    val id: Int,
    val username: String = "",
    val role: String = "",
    @SerialName("full_name") val fullName: String? = null,
    @SerialName("coach_id") val coachId: Int? = null,
    @SerialName("coach_name") val coachName: String? = null,
    @SerialName("role_fa") val roleFa: String? = null,
    @SerialName("panel_sub_days_remaining") val panelSubDaysRemaining: Int? = null,
    @SerialName("panel_sub_days") val panelSubDays: Int? = null,
    @SerialName("panel_sub_days_start") val panelSubDaysStart: String? = null,
    @SerialName("membership_days_remaining") val membershipDaysRemaining: Int? = null,
    @SerialName("membership_days") val membershipDays: Int? = null,
    @SerialName("membership_sessions") val membershipSessions: Int? = null,
    @SerialName("membership_sessions_total") val membershipSessionsTotal: Int? = null,
    @SerialName("self_checkin_allowed") val selfCheckinAllowed: Boolean? = null,
    val active: Boolean = true,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("invited_by_name") val invitedByName: String? = null,
    @SerialName("invited_count") val invitedCount: Int? = null,
    // [نسخه‌ی ۰٫۱۳٫۴۸] مدیرِ این کاربر (invited_by وب) — مقدارِ اولیه‌ی فیلد «مدیرِ این مربی».
    @SerialName("invited_by") val invitedBy: Int? = null,
)

@Serializable
data class LoginResponse(
    val ok: Boolean = false,
    val token: String? = null,
    @SerialName("expires_at") val expiresAt: String? = null,
    val user: UserDto? = null,
    val error: String? = null,
)

@Serializable
data class ConfigResponse(
    val ok: Boolean = false,
    @SerialName("api_version") val apiVersion: Int = 0,
    @SerialName("push_enabled") val pushEnabled: Boolean = false,
    @SerialName("online_only_features") val onlineOnlyFeatures: List<String> = emptyList(),
)

@Serializable
data class ManifestProgramDto(
    val id: Int,
    val title: String = "",
    val active: Boolean = false,
    val hash: String = "",
)

@Serializable
data class MediaSummaryDto(val count: Int = 0, val signature: String = "")

@Serializable
data class ManifestResponse(
    val ok: Boolean = false,
    val programs: List<ManifestProgramDto> = emptyList(),
    val media: MediaSummaryDto = MediaSummaryDto(),
    @SerialName("unread_notifications") val unreadNotifications: Int = 0,
)

@Serializable
data class ItemDto(
    val id: Int,
    @SerialName("exercise_id") val exerciseId: Int? = null,
    val name: String = "",
    @SerialName("name_fa") val nameFa: String? = null,
    @SerialName("equipment_fa") val equipmentFa: String? = null,
    @SerialName("primary_muscles_fa") val primaryMusclesFa: List<String> = emptyList(),
    val images: List<String> = emptyList(),
    val instructions: List<String> = emptyList(),
    @SerialName("instructions_fa") val instructionsFa: List<String> = emptyList(),
    val sets: Int? = null,
    val reps: String? = null,
    @SerialName("rest_seconds") val restSeconds: Int? = null,
    @SerialName("weight_kg") val weightKg: Double? = null,
    @SerialName("set_time_seconds") val setTimeSeconds: Int? = null,
    val notes: String? = null,
    @SerialName("order_index") val orderIndex: Int = 0,
    @SerialName("is_warmup") val isWarmup: Boolean = false,
)

@Serializable
data class DayDto(
    val id: Int,
    @SerialName("day_index") val dayIndex: Int = 0,
    @SerialName("day_name") val dayName: String = "",
    val items: List<ItemDto> = emptyList(),
)

@Serializable
data class ProgramDto(
    val id: Int,
    val title: String = "",
    val notes: String? = null,
    val active: Boolean = false,
    @SerialName("athlete_id") val athleteId: Int = 0,
    @SerialName("athlete_name") val athleteName: String? = null,
    @SerialName("coach_id") val coachId: Int? = null,
    @SerialName("created_at") val createdAt: String? = null,
    val days: List<DayDto> = emptyList(),
)

@Serializable
data class ProgramResponse(val ok: Boolean = false, val program: ProgramDto? = null)

@Serializable
data class MediaDto(
    val url: String,
    val kind: String = "image",
    @SerialName("exercise_ids") val exerciseIds: List<Int> = emptyList(),
    val local: Boolean = false,
    val exists: Boolean = true,
    val size: Long? = null,
    val sha256: String? = null,
)

@Serializable
data class MediaManifestResponse(
    val ok: Boolean = false,
    val count: Int = 0,
    @SerialName("total_bytes") val totalBytes: Long = 0,
    val media: List<MediaDto> = emptyList(),
)

@Serializable
data class SetDoneDto(
    @SerialName("item_id") val itemId: Int,
    @SerialName("set_number") val setNumber: Int,
    @SerialName("weight_kg") val weightKg: Double? = null,
    @SerialName("reps_done") val repsDone: Int? = null,
    val rpe: Int? = null,
    val note: String? = null,
    @SerialName("set_time_seconds") val setTimeSeconds: Int? = null,
    val calories: Double? = null,
    @SerialName("pain_level") val painLevel: Int? = null,
)

@Serializable
data class SetsTodayResponse(val ok: Boolean = false, val done: List<SetDoneDto> = emptyList())

/** بدنه‌ی ثبت ست که در Outbox به‌صورت JSON ذخیره و ارسال می‌شود */
@Serializable
data class SetLogRequest(
    @SerialName("item_id") val itemId: Int,
    @SerialName("set_number") val setNumber: Int,
    val date: String,
    val done: Boolean,
    @SerialName("weight_kg") val weightKg: Double? = null,
    @SerialName("reps_done") val repsDone: Int? = null,
    val rpe: Int? = null,
    val note: String? = null,
    @SerialName("set_time_seconds") val setTimeSeconds: Int? = null,
    val calories: Double? = null,
    @SerialName("pain_level") val painLevel: Int? = null,
    @SerialName("client_ts") val clientTs: String,
    @SerialName("program_id") val programId: Int? = null,
    @SerialName("day_index") val dayIndex: Int? = null,
    @SerialName("exercise_id") val exerciseId: Int? = null,
    @SerialName("order_index") val orderIndex: Int? = null,
)

@Serializable
data class SetLogResponse(
    val ok: Boolean = false,
    val done: Boolean? = null,
    val unchanged: Boolean? = null,
    @SerialName("remapped_item_id") val remappedItemId: Int? = null,
    val conflict: String? = null,
    val error: String? = null,
)

@Serializable
data class CheckinRequest(
    val date: String,
    @SerialName("sleep_hours") val sleepHours: Double? = null,
    @SerialName("sleep_quality") val sleepQuality: Int? = null,
    val energy: Int? = null,
    val fatigue: Int? = null,
    val stress: Int? = null,
    val soreness: Int? = null,
    @SerialName("pain_level") val painLevel: Int? = null,
    val note: String? = null,
    @SerialName("client_ts") val clientTs: String,
)

@Serializable
data class CheckinResponse(
    val ok: Boolean = false,
    val applied: Boolean? = null,
    val conflict: String? = null,
    val readiness: JsonElement? = null,
    val error: String? = null,
)

/** بدنه‌ی خطای عمومی سرور: {ok:false,error:"..",conflict?,code?,panel_sub_expired?} */
@Serializable
data class ErrorBody(
    val ok: Boolean = false,
    val error: String? = null,
    val conflict: String? = null,
    val code: String? = null,
    @SerialName("panel_sub_expired") val panelSubExpired: Boolean = false,
)

@Serializable
data class CheckinValuesDto(
    @SerialName("sleep_hours") val sleepHours: Double? = null,
    @SerialName("sleep_quality") val sleepQuality: Int? = null,
    val energy: Int? = null,
    val fatigue: Int? = null,
    val stress: Int? = null,
    val soreness: Int? = null,
    @SerialName("pain_level") val painLevel: Int? = null,
    val note: String? = null,
)

/** نمره‌ی آمادگیِ محاسبه‌شده‌ی سرور در GET /api/checkin/today (compute_readiness وب) */
@Serializable
data class ReadinessDto(
    val score: Int = 0,
    val band: String? = null,
    @SerialName("band_label") val bandLabel: String? = null,
    val color: String? = null,
    val advice: String? = null,
    @SerialName("pain_flag") val painFlag: Boolean = false,
)

@Serializable
data class CheckinTodayResponse(
    val ok: Boolean = false,
    val checkin: CheckinValuesDto? = null,
    val readiness: ReadinessDto? = null,
)

// ---------------- فاز ۳: اعلان‌ها، دستگاه، گزارش آسیب‌دیدگی ----------------

@Serializable
data class DeviceRegisterRequest(
    @SerialName("device_id") val deviceId: String,
    @SerialName("fcm_token") val fcmToken: String? = null,
    val platform: String = "android",
    @SerialName("app_version") val appVersion: String? = null,
    @SerialName("notifications_enabled") val notificationsEnabled: Boolean = true,
)

@Serializable
data class OkResponse(val ok: Boolean = false, val error: String? = null, val id: Int? = null)

/** بدنه‌ی POST /api/days/{id}/complete وب (app_py.py:6791): تاریخ امروز (تهران). */
@Serializable
data class DayCompleteRequest(val date: String)

@Serializable
data class NotificationDto(
    val id: Int,
    val kind: String = "general",
    val title: String = "",
    val body: String? = null,
    /** مقادیر ممکن است عدد یا متن باشند (مثل report_id و route) */
    val data: Map<String, JsonElement> = emptyMap(),
    @SerialName("created_at") val createdAt: String = "",
    val read: Boolean = false,
)

@Serializable
data class NotificationsResponse(
    val ok: Boolean = false,
    val notifications: List<NotificationDto> = emptyList(),
    @SerialName("unread_count") val unreadCount: Int = 0,
    @SerialName("has_more") val hasMore: Boolean = false,
)

@Serializable
data class NotificationsReadRequest(val ids: List<Int>? = null, val all: Boolean? = null)

@Serializable
data class InjuryReportDto(
    val id: Int,
    @SerialName("athlete_id") val athleteId: Int = 0,
    @SerialName("athlete_name") val athleteName: String? = null,
    @SerialName("exercise_name") val exerciseName: String? = null,
    val description: String = "",
    val status: String = "",
    @SerialName("status_fa") val statusFa: String = "",
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("last_message_role") val lastMessageRole: String? = null,
    val unread: Boolean = false,
)

@Serializable
data class InjuryListResponse(val ok: Boolean = false, val reports: List<InjuryReportDto> = emptyList())

@Serializable
data class InjuryMessageDto(
    val id: Int,
    @SerialName("sender_id") val senderId: Int = 0,
    @SerialName("sender_role") val senderRole: String = "",
    @SerialName("sender_name") val senderName: String? = null,
    val message: String = "",
    @SerialName("created_at") val createdAt: String = "",
)

@Serializable
data class InjuryMessagesResponse(
    val ok: Boolean = false,
    val messages: List<InjuryMessageDto> = emptyList(),
    val report: InjuryReportDto? = null,
)

@Serializable
data class InjuryCreateRequest(
    val description: String,
    @SerialName("exercise_name") val exerciseName: String? = null,
)

@Serializable
data class InjuryMessageRequest(val message: String)

// ---------------- مرحله‌ی ۲: پیشرفت و برنامه‌ی غذایی ----------------

@Serializable
data class ProgressDayDto(val date: String = "", val count: Int = 0)

@Serializable
data class ProgramProgressDto(val id: Int = 0, val title: String = "", val pct: Int = 0)

@Serializable
data class ProgressResponse(
    val ok: Boolean = false,
    @SerialName("total_done") val totalDone: Int = 0,
    @SerialName("by_date") val byDate: List<ProgressDayDto> = emptyList(),
    @SerialName("overall_pct") val overallPct: Int = 0,
    @SerialName("programs_progress") val programsProgress: List<ProgramProgressDto> = emptyList(),
)

@Serializable
data class WeekDto(
    val id: Int = 0,
    @SerialName("week_number") val weekNumber: Int = 0,
    val pct: Int? = null,
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("body_weight_kg") val bodyWeightKg: Double? = null,
    @SerialName("total_sets") val totalSets: Int? = null,
    @SerialName("done_sets") val doneSets: Int? = null,
    @SerialName("total_tonnage") val totalTonnage: Double = 0.0,
    @SerialName("pr_count") val prCount: Int = 0,
    @SerialName("total_calories") val totalCalories: Double = 0.0,
)

@Serializable
data class WeeksResponse(val ok: Boolean = false, val weeks: List<WeekDto> = emptyList())

@Serializable
data class MuscleVolumeDto(
    val key: String = "",
    @SerialName("label_fa") val labelFa: String = "",
    val sets: Int = 0,
    val tonnage: Double = 0.0,
)

@Serializable
data class MusclesResponse(
    val ok: Boolean = false,
    val days: Int = 7,
    val muscles: List<MuscleVolumeDto> = emptyList(),
    @SerialName("max_sets") val maxSets: Int = 0,
    /** جنسیت از آخرین آنالیز بدن؛ برای تصویر نمای عضلانی (زن/مرد) لازم است */
    val gender: String? = null,
)

@Serializable
data class MacroTotals(val calories: Double = 0.0, val protein: Double = 0.0, val carbs: Double = 0.0, val fat: Double = 0.0)

@Serializable
data class DietItemDto(
    val id: Int = 0,
    @SerialName("food_id") val foodId: Int? = null,
    @SerialName("food_name") val foodName: String = "",
    @SerialName("food_category") val foodCategory: String? = null,
    @SerialName("amount_g") val amountG: Double = 0.0,
    val notes: String? = null,
    @SerialName("order_index") val orderIndex: Int = 0,
    val calories: Double = 0.0,
    val protein: Double = 0.0,
    val carbs: Double = 0.0,
    val fat: Double = 0.0,
)

@Serializable
data class DietMealDto(
    val id: Int = 0,
    @SerialName("meal_index") val mealIndex: Int = 0,
    @SerialName("meal_name") val mealName: String = "",
    val items: List<DietItemDto> = emptyList(),
    val totals: MacroTotals = MacroTotals(),
)

@Serializable
data class DietPlanDto(
    val id: Int = 0,
    val title: String = "",
    val goal: String? = null,
    val notes: String? = null,
    val active: Boolean = false,
    @SerialName("athlete_id") val athleteId: Int = 0,
    @SerialName("athlete_name") val athleteName: String? = null,
    @SerialName("coach_id") val coachId: Int? = null,
    /** نقش سازنده‌ی برنامه (coach/athlete) — برای منطق ویرایش وعده و حذف حیاتی است */
    @SerialName("created_by_role") val createdByRole: String? = null,
    @SerialName("request_id") val requestId: Int? = null,
    @SerialName("source_plan_id") val sourcePlanId: Int? = null,
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("target_calories") val targetCalories: Double? = null,
    @SerialName("target_protein") val targetProtein: Double? = null,
    @SerialName("target_carbs") val targetCarbs: Double? = null,
    @SerialName("target_fat") val targetFat: Double? = null,
    val meals: List<DietMealDto> = emptyList(),
    val totals: MacroTotals = MacroTotals(),
)

@Serializable
data class DietPlansResponse(val ok: Boolean = false, val plans: List<DietPlanDto> = emptyList())

@Serializable
data class WeekSaveRequest(@SerialName("body_weight_kg") val bodyWeightKg: Double)

// ---------------- مرحله‌ی ۲ج: پیشنهادهای هوشمند و AI Coach ----------------
// توجه: ساختار پیشنهادها از روی کد سرور (api_recommendations_pending) نوشته شده، نه از خروجیِ اجراشده

@Serializable
data class RecCounts(
    val ready: Int = 0,
    val maintain: Int = 0,
    @SerialName("recovery_low") val recoveryLow: Int = 0,
    @SerialName("need_review") val needReview: Int = 0,
)

@Serializable
data class RecItemDto(
    val id: Int,
    @SerialName("athlete_id") val athleteId: Int = 0,
    @SerialName("athlete_name") val athleteName: String? = null,
    @SerialName("exercise_id") val exerciseId: Int = 0,
    @SerialName("exercise_name") val exerciseName: String = "",
    val type: String = "",
    val bucket: String = "",
    @SerialName("old_value") val oldValue: JsonElement? = null,
    @SerialName("recommended_value") val recommendedValue: JsonElement? = null,
    val reason: JsonElement? = null,
    val confidence: JsonElement? = null,
    @SerialName("notify_coach") val notifyCoach: Boolean = false,
    @SerialName("session_date") val sessionDate: String? = null,
)

@Serializable
data class DeloadAlertDto(
    @SerialName("athlete_id") val athleteId: Int = 0,
    @SerialName("athlete_name") val athleteName: String? = null,
    val message: String? = null,
)

@Serializable
data class RecommendationsResponse(
    val ok: Boolean = false,
    val counts: RecCounts = RecCounts(),
    val items: List<RecItemDto> = emptyList(),
    @SerialName("deload_alerts") val deloadAlerts: List<DeloadAlertDto> = emptyList(),
)

@Serializable
data class RecDecideRequest(
    val decision: String,
    @SerialName("modified_value") val modifiedValue: Double? = null,
)

@Serializable
data class AiHistoryItem(val question: String = "", val response: String = "", @SerialName("created_at") val createdAt: String = "")

@Serializable
data class AiHistoryResponse(val ok: Boolean = false, val history: List<AiHistoryItem> = emptyList(), val error: String? = null)

@Serializable
data class AiChatRequest(val question: String)

@Serializable
data class AiChatResponse(val ok: Boolean = false, val answer: String? = null, val error: String? = null)

@Serializable
data class MeResponse(
    val ok: Boolean = false,
    val user: UserDto? = null,
    @SerialName("ai_coach_enabled") val aiCoachEnabled: Boolean = true,
)

// ---------------- سرور ۵۱۲: برندینگ و دارایی‌های ثابت ----------------

@Serializable
data class BrandingResponse(
    val ok: Boolean = false,
    @SerialName("gym_name_fa") val gymNameFa: String = "",
    @SerialName("gym_name_en") val gymNameEn: String = "",
    @SerialName("logo_url") val logoUrl: String? = null,
)

@Serializable
data class StaticAssetDto(
    val url: String,
    val dir: String = "",
    val size: Long = 0,
    val sha256: String? = null,
    val mtime: Long = 0,
)

@Serializable
data class StaticManifestResponse(
    val ok: Boolean = false,
    val count: Int = 0,
    @SerialName("total_bytes") val totalBytes: Long = 0,
    val assets: List<StaticAssetDto> = emptyList(),
)

/** یک حرکتِ کتابخانه؛ دقیقاً همان فیلدهای exercise_public در /api/exercises سرور ۵۱۳. */
@Serializable
data class LibraryExerciseDto(
    val id: Int,
    @SerialName("ext_id") val extId: String? = null,
    val name: String = "",
    @SerialName("name_fa") val nameFa: String? = null,
    val category: String? = null,
    @SerialName("category_fa") val categoryFa: String? = null,
    val equipment: String? = null,
    @SerialName("equipment_fa") val equipmentFa: String? = null,
    val level: String? = null,
    @SerialName("level_fa") val levelFa: String? = null,
    val force: String? = null,
    val mechanic: String? = null,
    @SerialName("primary_muscles") val primaryMuscles: List<String> = emptyList(),
    @SerialName("primary_muscles_fa") val primaryMusclesFa: List<String> = emptyList(),
    @SerialName("secondary_muscles") val secondaryMuscles: List<String> = emptyList(),
    val instructions: List<String> = emptyList(),
    @SerialName("instructions_fa") val instructionsFa: List<String> = emptyList(),
    val images: List<String> = emptyList(),
    val source: String = "",
    @SerialName("source_fa") val sourceFa: String? = null,
    val animated: Boolean = false,
    @SerialName("is_favorite") val isFavorite: Boolean = false,
) {
    /** تصویر اصلی (GIF/عکس)؛ وب هم images[0] را نشان می‌دهد. */
    val mainImage: String? get() = images.firstOrNull()
    /** عضلات برای نمایش (حداکثر ۲، مثل تگ کارت وب). */
    val muscleLabel: String get() = primaryMusclesFa.take(2).joinToString(" • ")
    /** دستورالعمل: فارسی اگر هست، وگرنه انگلیسی. */
    val instructionLines: List<String> get() = instructionsFa.ifEmpty { instructions }
}

@Serializable
data class ExercisesListResponse(
    val ok: Boolean = false,
    val exercises: List<LibraryExerciseDto> = emptyList(),
)

@Serializable
data class MetaCountDto(
    val key: String? = null,
    val label: String? = null,
    val count: Int = 0,
)

@Serializable
data class ExercisesMetaResponse(
    val ok: Boolean = false,
    val total: Int = 0,
    val equipment: List<MetaCountDto> = emptyList(),
    val categories: List<MetaCountDto> = emptyList(),
    val muscles: List<MetaCountDto> = emptyList(),
    /** تعداد حرکات اصلاحی (فقط وقتی meta با source=exercises_dataset خوانده شود) */
    @SerialName("corrective_count") val correctiveCount: Int = 0,
)

@Serializable
data class FavoriteToggleResponse(
    val ok: Boolean = false,
    val favorited: Boolean = false,
    val error: String? = null,
)

/** فایلِ رمز شده‌ی کتابخانه: همه‌چیز (حرکات + زمان همگام‌سازی) در یک فایلِ AES-256-GCM است. */
@Serializable
data class LibraryBlob(
    @SerialName("fetched_at") val fetchedAt: Long = 0,
    val total: Int = 0,
    val exercises: List<LibraryExerciseDto> = emptyList(),
)

/** ثبت‌نام ورزشکار جدید — همان بدنه‌ی POST /api/register در وب ۵۱۳ (website همان honeypot وب است؛ همیشه خالی). */
@Serializable
data class RegisterRequest(
    @SerialName("full_name") val fullName: String,
    val username: String,
    val password: String,
    @SerialName("referral_code") val referralCode: String = "",
    val website: String = "",
)

@Serializable
data class RegisterResponse(
    val ok: Boolean = false,
    val user: UserDto? = null,
    @SerialName("csrf_token") val csrfToken: String? = null,
    @SerialName("ai_coach_enabled") val aiCoachEnabled: Boolean = true,
    val error: String? = null,
)

// ---------------- نسخه ۰٫۱۲: داشبورد، آنالیز بدن، درخواست برنامه، آنالیتیکس پیشرفت ----------------

/** آمار نقش‌محورِ GET /api/dashboard وب (فیلدها بسته به نقش پر می‌شوند) */
@Serializable
data class DashboardStatsDto(
    val athletes: Int? = null,
    val programs: Int? = null,
    val exercises: Int? = null,
    val coaches: Int? = null,
    @SerialName("pending_requests") val pendingRequests: Int? = null,
    @SerialName("pending_injuries") val pendingInjuries: Int? = null,
    @SerialName("sessions_done") val sessionsDone: Int? = null,
    @SerialName("body_analyses_count") val bodyAnalysesCount: Int? = null,
    // [نسخه‌ی ۰٫۱۳٫۴۸] برنامه‌هایِ خودِ کاربرِ واردشده (وبِ ۵۲۱) — کاشی «برنامه من» در
    // موزاییکِ یکسانِ همه‌ی نقش‌ها از این می‌خواند؛ programs برای staff شمارِ مجموعه است.
    @SerialName("my_programs") val myPrograms: Int? = null,
    @SerialName("membership_days") val membershipDays: Int? = null,
    @SerialName("membership_days_remaining") val membershipDaysRemaining: Int? = null,
    @SerialName("membership_sessions") val membershipSessions: Int? = null,
    @SerialName("membership_sessions_total") val membershipSessionsTotal: Int? = null,
)

@Serializable
data class DashboardResponse(
    val ok: Boolean = false,
    val stats: DashboardStatsDto? = null,
)

/** رکورد شخصی از GET /api/progress/analytics */
@Serializable
data class PersonalRecordDto(
    @SerialName("exercise_id") val exerciseId: Int = 0,
    val name: String = "",
    @SerialName("name_fa") val nameFa: String? = null,
    @SerialName("weight_kg") val weightKg: Double? = null,
    @SerialName("reps_done") val repsDone: Int? = null,
    @SerialName("est_1rm") val est1rm: Double? = null,
    @SerialName("achieved_date") val achievedDate: String? = null,
)

@Serializable
data class AnalyticsDayDto(
    val date: String = "",
    val tonnage: Double = 0.0,
    @SerialName("avg_rpe") val avgRpe: Double? = null,
    @SerialName("sets_count") val setsCount: Int = 0,
)

@Serializable
data class ProgressAnalyticsResponse(
    val ok: Boolean = false,
    val daily: List<AnalyticsDayDto> = emptyList(),
    @SerialName("this_week_tonnage") val thisWeekTonnage: Double = 0.0,
    @SerialName("last_week_tonnage") val lastWeekTonnage: Double = 0.0,
    @SerialName("personal_records") val personalRecords: List<PersonalRecordDto> = emptyList(),
    @SerialName("total_sets") val totalSets: Int = 0,
)

/** یک ردیف آنالیز بدن — دقیقاً فیلدهای ba_row_to_dict سرور (app_py.py:5789) */
@Serializable
data class BodyAnalysisDto(
    val id: Int = 0,
    @SerialName("athlete_id") val athleteId: Int = 0,
    val gender: String? = null,
    val age: Int? = null,
    @SerialName("height_cm") val heightCm: Double? = null,
    @SerialName("weight_kg") val weightKg: Double? = null,
    @SerialName("body_type_id") val bodyTypeId: String? = null,
    @SerialName("photo_path") val photoPath: String? = null,
    @SerialName("waist_cm") val waistCm: Double? = null,
    @SerialName("neck_cm") val neckCm: Double? = null,
    @SerialName("hip_cm") val hipCm: Double? = null,
    @SerialName("activity_level") val activityLevel: String? = null,
    @SerialName("goal_type") val goalType: String? = null,
    @SerialName("target_body_fat_percent") val targetBodyFatPercent: Double? = null,
    @SerialName("target_weight_kg") val targetWeightKg: Double? = null,
    val pace: String? = null,
    val bmi: Double? = null,
    @SerialName("body_fat_percent") val bodyFatPercent: Double? = null,
    @SerialName("body_fat_method") val bodyFatMethod: String? = null,
    @SerialName("fat_mass_kg") val fatMassKg: Double? = null,
    @SerialName("estimated_lean_mass_kg") val estimatedLeanMassKg: Double? = null,
    val bmr: Double? = null,
    val tdee: Double? = null,
    @SerialName("computed_target_weight_kg") val computedTargetWeightKg: Double? = null,
    @SerialName("ideal_weight_min_kg") val idealWeightMinKg: Double? = null,
    @SerialName("ideal_weight_max_kg") val idealWeightMaxKg: Double? = null,
    @SerialName("daily_water_liters") val dailyWaterLiters: Double? = null,
    @SerialName("recommended_path") val recommendedPath: String? = null,
    @SerialName("recommendation_reason") val recommendationReason: String? = null,
    @SerialName("algorithm_version") val algorithmVersion: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    val equipment: List<String> = emptyList(),
    @SerialName("session_time") val sessionTime: String? = null,
    /** فقط در پاسخ POST /api/body-analysis/calculate می‌آید (ok یا needs_review) */
    @SerialName("safety_status") val safetyStatus: String? = null,
)

@Serializable
data class BodyAnalysisLatestResponse(
    val ok: Boolean = false,
    val analysis: BodyAnalysisDto? = null,
)

@Serializable
data class BodyAnalysisHistoryResponse(
    val ok: Boolean = false,
    val history: List<BodyAnalysisDto> = emptyList(),
)

/** بدنه‌ی POST /api/body-analysis/calculate — همان فیلدهایی که ba_run_engine می‌خواند */
@Serializable
data class BodyAnalysisCalculateRequest(
    val gender: String,
    val age: Int,
    @SerialName("height_cm") val heightCm: Double,
    @SerialName("weight_kg") val weightKg: Double,
    @SerialName("body_type_id") val bodyTypeId: String? = null,
    @SerialName("photo_path") val photoPath: String? = null,
    @SerialName("waist_cm") val waistCm: Double? = null,
    @SerialName("neck_cm") val neckCm: Double? = null,
    @SerialName("hip_cm") val hipCm: Double? = null,
    @SerialName("activity_level") val activityLevel: String = "moderate",
    @SerialName("goal_type") val goalType: String = "maintain",
    val equipment: List<String> = emptyList(),
    @SerialName("session_time") val sessionTime: String? = null,
    @SerialName("athlete_id") val athleteId: Int? = null,
)

@Serializable
data class BodyAnalysisCalculateResponse(
    val ok: Boolean = false,
    val analysis: BodyAnalysisDto? = null,
    val error: String? = null,
)

/** یک درخواست برنامه — دقیقاً فیلدهای program_request_public سرور (app_py.py:8604) */
@Serializable
data class ProgramRequestDto(
    val id: Int = 0,
    @SerialName("athlete_id") val athleteId: Int = 0,
    @SerialName("athlete_name") val athleteName: String? = null,
    @SerialName("athlete_phone") val athletePhone: String? = null,
    @SerialName("coach_id") val coachId: Int? = null,
    @SerialName("coach_name") val coachName: String? = null,
    val age: Int? = null,
    val height: Double? = null,
    val weight: Double? = null,
    val goal: String = "",
    @SerialName("goal_fa") val goalFa: String? = null,
    @SerialName("goal_other") val goalOther: String? = null,
    val experience: String = "",
    @SerialName("experience_fa") val experienceFa: String? = null,
    @SerialName("days_per_week") val daysPerWeek: Int? = null,
    val equipment: List<String> = emptyList(),
    @SerialName("equipment_fa") val equipmentFa: List<String> = emptyList(),
    @SerialName("equipment_other") val equipmentOther: String? = null,
    val limitations: List<String> = emptyList(),
    @SerialName("limitations_fa") val limitationsFa: List<String> = emptyList(),
    @SerialName("limitations_other") val limitationsOther: String? = null,
    @SerialName("session_time") val sessionTime: String? = null,
    @SerialName("session_time_fa") val sessionTimeFa: String? = null,
    @SerialName("training_priority") val trainingPriority: String? = null,
    @SerialName("training_priority_fa") val trainingPriorityFa: String? = null,
    @SerialName("movement_preference") val movementPreference: String? = null,
    @SerialName("movement_preference_fa") val movementPreferenceFa: String? = null,
    val gender: String? = null,
    @SerialName("gender_fa") val genderFa: String? = null,
    @SerialName("health_status") val healthStatus: String? = null,
    @SerialName("health_status_fa") val healthStatusFa: String? = null,
    @SerialName("health_status_other") val healthStatusOther: String? = null,
    val notes: String? = null,
    val status: String = "",
    @SerialName("status_fa") val statusFa: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class ProgramRequestsResponse(
    val ok: Boolean = false,
    val requests: List<ProgramRequestDto> = emptyList(),
)

/** بدنه‌ی POST /api/program-requests — همان اعتبارسنجی سرور (app_py.py:8695) */
@Serializable
data class ProgramRequestCreateRequest(
    val goal: String,
    @SerialName("goal_other") val goalOther: String? = null,
    val experience: String,
    @SerialName("days_per_week") val daysPerWeek: Int,
    val equipment: List<String> = emptyList(),
    @SerialName("equipment_other") val equipmentOther: String? = null,
    val limitations: List<String> = emptyList(),
    @SerialName("limitations_other") val limitationsOther: String? = null,
    @SerialName("session_time") val sessionTime: String,
    @SerialName("training_priority") val trainingPriority: String,
    @SerialName("movement_preference") val movementPreference: String,
    val gender: String? = null,
    @SerialName("health_status") val healthStatus: String,
    @SerialName("health_status_other") val healthStatusOther: String? = null,
    val age: Int? = null,
    val height: Double? = null,
    val weight: Double? = null,
    val notes: String? = null,
    @SerialName("coach_id") val coachId: Int? = null,
    /** عضلات هدف — وب می‌فرستد (app_js.js:9194) ولی سرور نادیده می‌گیرد؛ برای یکسانی رفتار */
    @SerialName("target_muscles") val targetMuscles: List<String> = emptyList(),
)

/** بدنه‌ی POST /api/diet-requests (app_py.py:6705) */
@Serializable
data class DietRequestCreateRequest(
    val weight: Double,
    val height: Double,
    val age: Int,
    val gender: String,
    val activity: String,
    val goal: String,
    @SerialName("is_athlete") val isAthlete: Boolean = false,
    val hypothyroid: Boolean = false,
    val notes: String? = null,
)

@Serializable
data class RequestStatusRequest(val status: String)

/** یک درخواست برنامه‌ی غذایی — دقیقاً فیلدهای diet_request_public سرور (app_py.py:6657) */
@Serializable
data class DietRequestDto(
    val id: Int = 0,
    @SerialName("athlete_id") val athleteId: Int = 0,
    @SerialName("athlete_name") val athleteName: String? = null,
    @SerialName("coach_id") val coachId: Int? = null,
    val weight: Double = 0.0,
    val height: Double = 0.0,
    val age: Int = 0,
    val gender: String = "",
    /** سطح فعالیت «1» تا «5» (سرور رشته ذخیره می‌کند، app_py.py:6721) */
    val activity: String = "",
    val goal: String = "",
    @SerialName("is_athlete") val isAthlete: Boolean = false,
    val hypothyroid: Boolean = false,
    val notes: String? = null,
    val status: String = "",
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class DietRequestsResponse(
    val ok: Boolean = false,
    val requests: List<DietRequestDto> = emptyList(),
)

/** یک کتابخانه‌ی حرکات — GET /api/exercises/libraries (app_py.py:4631) */
@Serializable
data class LibraryDto(
    val key: String = "",
    @SerialName("label_fa") val labelFa: String? = null,
    @SerialName("desc_fa") val descFa: String? = null,
    val license: String? = null,
    val animated: Boolean = false,
    val count: Int = 0,
    @SerialName("synced_at") val syncedAt: String? = null,
    val enabled: Boolean = true,
    val custom: Boolean = false,
    val manual: Boolean = false,
    @SerialName("pending_translation") val pendingTranslation: Int = 0,
)

@Serializable
data class LibrariesResponse(
    val ok: Boolean = false,
    val libraries: List<LibraryDto> = emptyList(),
)

// ---------------- نسخه‌ی ۰٫۱۳: سازنده‌ها، پیشنهاد برنامه، اصلاحی، انتخاب ورزشکار ----------------

/** بدنه‌ی ساخت/ویرایش برنامه‌ی تمرینی (POST/PUT /api/programs) — سرور روزها را کامل جایگزین می‌کند */
@Serializable
data class ProgramSaveItemRequest(
    @SerialName("exercise_id") val exerciseId: Int,
    val sets: Int,
    val reps: String? = null,
    @SerialName("rest_seconds") val restSeconds: Int? = null,
    @SerialName("weight_kg") val weightKg: Double? = null,
    @SerialName("set_time_seconds") val setTimeSeconds: Int? = null,
    val notes: String? = null,
    @SerialName("is_warmup") val isWarmup: Boolean = false,
)

@Serializable
data class ProgramSaveDayRequest(
    @SerialName("day_name") val dayName: String,
    val items: List<ProgramSaveItemRequest> = emptyList(),
)

@Serializable
data class ProgramSaveRequest(
    @SerialName("athlete_id") val athleteId: Int,
    val title: String,
    val notes: String? = null,
    /** null در PUT یعنی فقط فیلدهای متنی عوض شوند و روزها دست نخورند */
    val days: List<ProgramSaveDayRequest>? = null,
    val active: Boolean? = null,
)

@Serializable
data class ProgramsResponse(val ok: Boolean = false, val programs: List<ProgramDto> = emptyList())

/** ماده‌ی غذایی (food_public) — همه‌ی ماکروها به‌ازای ۱۰۰ گرم */
@Serializable
data class FoodDto(
    val id: Int = 0,
    @SerialName("name_fa") val nameFa: String = "",
    val category: String? = null,
    val calories: Double = 0.0,
    val protein: Double = 0.0,
    val carbs: Double = 0.0,
    val fat: Double = 0.0,
    val fiber: Double = 0.0,
    @SerialName("default_amount_g") val defaultAmountG: Double = 100.0,
    val source: String? = null,
)

@Serializable
data class FoodsResponse(val ok: Boolean = false, val foods: List<FoodDto> = emptyList())

/** ساخت ماده‌ی غذایی جدید (POST /api/foods — مربی/مدیر؛ category خالی = «سایر» سمت سرور) */
@Serializable
data class CreateFoodRequest(
    @SerialName("name_fa") val nameFa: String,
    val category: String? = null,
    val calories: Double? = null,
    val protein: Double? = null,
    val carbs: Double? = null,
    val fat: Double? = null,
    @SerialName("default_amount_g") val defaultAmountG: Double? = null,
)

@Serializable
data class FoodResponse(val ok: Boolean = false, val food: FoodDto? = null)

@Serializable
data class FoodCategoriesResponse(val ok: Boolean = false, val categories: List<String> = emptyList())

/** بدنه‌ی ساخت/ویرایش برنامه‌ی غذایی (POST/PUT /api/diet-plans) — فقط food_id و مقدار فرستاده می‌شود */
@Serializable
data class DietItemSaveRequest(
    @SerialName("food_id") val foodId: Int,
    @SerialName("amount_g") val amountG: Double,
    val notes: String? = null,
)

@Serializable
data class DietMealSaveRequest(
    @SerialName("meal_name") val mealName: String,
    val items: List<DietItemSaveRequest> = emptyList(),
)

@Serializable
data class DietPlanSaveRequest(
    @SerialName("athlete_id") val athleteId: Int? = null,
    val title: String,
    val goal: String? = null,
    val notes: String? = null,
    @SerialName("target_calories") val targetCalories: Double? = null,
    @SerialName("target_protein") val targetProtein: Double? = null,
    @SerialName("target_carbs") val targetCarbs: Double? = null,
    @SerialName("target_fat") val targetFat: Double? = null,
    val meals: List<DietMealSaveRequest>? = null,
    @SerialName("request_id") val requestId: Int? = null,
)

@Serializable
data class DietPlanResponse(val ok: Boolean = false, val plan: DietPlanDto? = null)

@Serializable
data class DuplicateRequest(
    val title: String? = null,
    @SerialName("copy_meals") val copyMeals: Boolean = true,
)

/** پیش‌نویس پیشنهاد برنامه از آنالیز بدن (POST /api/body-analysis/suggest-plan) */
@Serializable
data class SuggestPlanRequest(
    @SerialName("athlete_id") val athleteId: Int? = null,
    /** training | diet | both (فقط در suggest-plan آنالیز بدن؛ در اصلاحی نادیده گرفته می‌شود) */
    val kind: String? = null,
)

@Serializable
data class SuggestTrainingItemDto(
    @SerialName("exercise_id") val exerciseId: Int = 0,
    val name: String = "",
    @SerialName("name_fa") val nameFa: String? = null,
    val images: List<String> = emptyList(),
    val animated: Boolean = false,
    @SerialName("equipment_fa") val equipmentFa: String? = null,
    @SerialName("primary_muscles_fa") val primaryMusclesFa: List<String> = emptyList(),
    @SerialName("muscle_fa") val muscleFa: String? = null,
    val sets: Int = 3,
    val reps: String? = null,
    @SerialName("weight_kg") val weightKg: Double? = null,
    @SerialName("set_time_seconds") val setTimeSeconds: Int? = null,
    @SerialName("rest_seconds") val restSeconds: Int? = null,
    @SerialName("is_warmup") val isWarmup: Boolean = false,
)

@Serializable
data class SuggestTrainingDayDto(
    @SerialName("day_name") val dayName: String = "",
    @SerialName("rest_seconds") val restSeconds: Int = 45,
    val items: List<SuggestTrainingItemDto> = emptyList(),
)

@Serializable
data class SuggestTrainingDto(
    val title: String = "",
    val notes: String? = null,
    val days: List<SuggestTrainingDayDto> = emptyList(),
)

@Serializable
data class SuggestDietItemDto(
    @SerialName("food_id") val foodId: Int = 0,
    @SerialName("food_name") val foodName: String = "",
    @SerialName("amount_g") val amountG: Double = 0.0,
    val calories: Double = 0.0,
    val protein: Double = 0.0,
    val carbs: Double = 0.0,
    val fat: Double = 0.0,
    @SerialName("cal_per_100") val calPer100: Double = 0.0,
    @SerialName("protein_per_100") val proteinPer100: Double = 0.0,
    @SerialName("carbs_per_100") val carbsPer100: Double = 0.0,
    @SerialName("fat_per_100") val fatPer100: Double = 0.0,
)

@Serializable
data class SuggestDietMealDto(
    @SerialName("meal_name") val mealName: String = "",
    val items: List<SuggestDietItemDto> = emptyList(),
)

@Serializable
data class SuggestDietDto(
    val title: String = "",
    val goal: String? = null,
    val notes: String? = null,
    @SerialName("target_calories") val targetCalories: Double? = null,
    @SerialName("target_protein") val targetProtein: Double? = null,
    @SerialName("target_carbs") val targetCarbs: Double? = null,
    @SerialName("target_fat") val targetFat: Double? = null,
    val meals: List<SuggestDietMealDto> = emptyList(),
)

@Serializable
data class SuggestPlanResponse(
    val ok: Boolean = false,
    @SerialName("athlete_id") val athleteId: Int? = null,
    val training: SuggestTrainingDto? = null,
    @SerialName("training_error") val trainingError: String? = null,
    val diet: SuggestDietDto? = null,
    @SerialName("diet_error") val dietError: String? = null,
)

/** مشکلات قامتی (GET /api/corrective/config) — تصاویر: /static/posture-issues/{male|female}/{file}.webp */
@Serializable
data class PostureProblemDto(val id: String = "", val file: String = "", val fa: String = "")

@Serializable
data class CorrectiveConfigResponse(
    val ok: Boolean = false,
    val problems: List<PostureProblemDto> = emptyList(),
    val disclaimer: String? = null,
)

@Serializable
data class CorrectivePicksDto(
    val id: Int = 0,
    @SerialName("athlete_id") val athleteId: Int = 0,
    val gender: String = "male",
    val issues: List<String> = emptyList(),
    val pain: String = "none",
    val equipment: List<String> = emptyList(),
    @SerialName("session_time") val sessionTime: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class CorrectivePicksLatestResponse(val ok: Boolean = false, val picks: CorrectivePicksDto? = null)

@Serializable
data class CorrectivePicksRequest(
    val issues: List<String>,
    val gender: String,
    val pain: String,
    val equipment: List<String>,
    @SerialName("session_time") val sessionTime: String? = null,
    @SerialName("athlete_id") val athleteId: Int? = null,
)

/** فهرست کاربران برای انتخاب ورزشکار (GET /api/users?role=athlete,coach) */
@Serializable
data class UsersResponse(val ok: Boolean = false, val users: List<UserDto> = emptyList())

/** مربی فعال — GET /api/coaches وب (برای انتخاب مربی در مودال کاربر، فقط مدیر) */
@Serializable
data class CoachDto(
    val id: Int,
    @SerialName("full_name") val fullName: String = "",
)

@Serializable
data class CoachesResponse(val ok: Boolean = false, val coaches: List<CoachDto> = emptyList())

/** لینک دعوت شخصی مربی/مدیر — GET /api/my-invite-link وب */
@Serializable
data class InviteLinkResponse(
    val ok: Boolean = false,
    val token: String? = null,
    val path: String? = null,
    @SerialName("used_count") val usedCount: Int = 0,
    @SerialName("invited_count") val invitedCount: Int = 0,
)

/** یک ردیف تاریخچه‌ی جلسات — GET /api/users/{id}/checkins وب */
@Serializable
data class UserCheckinRowDto(
    val id: Int = 0,
    @SerialName("checkin_at") val checkinAt: String = "",
    @SerialName("recorded_by_name") val recordedByName: String? = null,
)

@Serializable
data class UserCheckinsResponse(val ok: Boolean = false, val checkins: List<UserCheckinRowDto> = emptyList())

/**
 * ساخت/ویرایش کاربر (POST /api/users و PUT /api/users/{id} وب).
 * فیلدهای null در JSON حذف می‌شوند (explicitNulls=false در ApiJson) — مثل وب که
 * فقط فیلدهای مجازِ هر نقش را می‌فرستد؛ برای مربی: username/full_name/panel_sub_days/
 * password/active، و role/coach_id/membership فقط برای مدیر.
 */
 /**
  * ساخت/ویرایش کاربر — POST /api/users و PUT /api/users/{id} وب.
 * نکته‌ی مهم (app_py.py): سرور بین «کلید نیست» و «کلید با مقدار null» فرق می‌گذارد؛
 * مثلاً panel_sub_days اگر اصلاً فرستاده نشود در ساخت پیش‌فرض ۷ روز می‌گیرد، ولی
 * اگر صراحتاً null فرستاده شود نامحدود می‌شود؛ در ویرایش هم null یعنی پاک‌کردنِ
 * مقدار (و شروع دوباره‌ی شمارش). explicitNulls کلیدهایی است که باید صراحتاً null
 * فرستاده شوند (مخزن آن‌ها را به‌صورت JsonNull می‌فرستد؛ بقیه‌ی nullها حذف می‌شوند).
 */
@Serializable
data class UserUpsertRequest(
    val username: String? = null,
    val role: String? = null,
    @SerialName("full_name") val fullName: String? = null,
    @SerialName("panel_sub_days") val panelSubDays: Int? = null,
    val password: String? = null,
    val active: Boolean? = null,
    @SerialName("coach_id") val coachId: Int? = null,
    @SerialName("membership_days") val membershipDays: Int? = null,
    @SerialName("membership_sessions") val membershipSessions: Int? = null,
    @SerialName("self_checkin_allowed") val selfCheckinAllowed: Boolean? = null,
    // [نسخه‌ی ۰٫۱۳٫۴۸] مدیرِ این مربی (manager_id وب) — فقط وقتی نقش «مربی» است فرستاده می‌شود.
    @SerialName("manager_id") val managerId: Int? = null,
    @Transient val explicitNulls: Set<String> = emptySet(),
)

/** جزئیات هفته برای مودال عضلانی (GET /api/weeks/{id}) — عکس لحظه‌ای muscle_data */
@Serializable
data class WeekDetailDto(
    val id: Int = 0,
    @SerialName("week_number") val weekNumber: Int = 0,
    val pct: Int? = null,
    @SerialName("total_sets") val totalSets: Int? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("body_weight_kg") val bodyWeightKg: Double? = null,
    /** ست‌های تیک‌خورده‌ی هفته (فقط در ویرایش هفته استفاده می‌شود؛ در مودال عضلانی نادیده گرفته می‌شود) */
    val done: List<SetDoneDto> = emptyList(),
    val muscles: List<MuscleVolumeDto> = emptyList(),
    @SerialName("max_sets") val maxSets: Int = 0,
    val gender: String? = null,
)

@Serializable
data class WeekDetailResponse(val ok: Boolean = false, val week: WeekDetailDto? = null)

/** تاریخچه‌ی یک حرکت (GET /api/exercise-history/{id} در app_py.py:7280) */
@Serializable
data class ExerciseHistorySetDto(
    @SerialName("set_number") val setNumber: Int = 0,
    @SerialName("weight_kg") val weightKg: Double? = null,
    @SerialName("reps_done") val repsDone: Int? = null,
    val note: String? = null,
    val rpe: Double? = null,
    @SerialName("set_time_seconds") val setTimeSeconds: Int? = null,
    val calories: Double? = null,
    @SerialName("completion_pct") val completionPct: Int? = null,
)

@Serializable
data class ExerciseHistorySessionDto(
    val date: String? = null,
    val sets: List<ExerciseHistorySetDto> = emptyList(),
)

@Serializable
data class ExerciseHistoryPrDto(
    @SerialName("weight_kg") val weightKg: Double? = null,
    @SerialName("reps_done") val repsDone: Int? = null,
    @SerialName("est_1rm") val est1rm: Double? = null,
    @SerialName("achieved_date") val achievedDate: String? = null,
)

@Serializable
data class ExerciseHistoryResponse(
    val ok: Boolean = false,
    val sessions: List<ExerciseHistorySessionDto> = emptyList(),
    val pr: ExerciseHistoryPrDto? = null,
    val performance: String? = null,
    val recommendation: String? = null,
)

/** روند نمره‌ی آمادگی (GET /api/checkin/history) */
@Serializable
data class CheckinHistoryDayDto(
    val date: String = "",
    val score: Int? = null,
    val band: String? = null,
    val color: String? = null,
    @SerialName("pain_flag") val painFlag: Boolean = false,
)

@Serializable
data class CheckinHistoryResponse(val ok: Boolean = false, val days: List<CheckinHistoryDayDto> = emptyList())

/** سیگنال Deload وب — GET /api/deload-signal (compute_deload_signal در app_py.py) */
@Serializable
data class DeloadDto(
    val recommended: Boolean = false,
    val signals: Map<String, Boolean> = emptyMap(),
    @SerialName("active_count") val activeCount: Int = 0,
    @SerialName("enough_data") val enoughData: Boolean = false,
    @SerialName("avg_recovery") val avgRecovery: Int? = null,
    val message: String? = null,
)

@Serializable
data class DeloadResponse(val ok: Boolean = false, val deload: DeloadDto? = null)

/** برنامه‌ی روزانه (GET /api/myplanning وب) — data همان state صفحه‌ی planning.html است */
@Serializable
data class PlanningProgramDto(
    val id: Int,
    val name: String = "",
    val data: JsonObject = JsonObject(emptyMap()),
    @SerialName("order_index") val orderIndex: Int? = null,
)

@Serializable
data class PlanningListResponse(val ok: Boolean = false, val programs: List<PlanningProgramDto> = emptyList())

@Serializable
data class PlanningProgramResponse(val ok: Boolean = false, val program: PlanningProgramDto? = null)

/** ساخت برنامه‌ی روزانه (POST /api/myplanning) — وب همیشه data را (حتی خالی) می‌فرستد */
@Serializable
data class PlanningCreateRequest(
    val name: String,
    val data: JsonObject = JsonObject(emptyMap()),
)

/**
 * ویرایش برنامه‌ی روزانه (PUT /api/myplanning/{id}) — وب name و data را جداگانه می‌فرستد؛
 * با explicitNulls=false فیلد null اصلاً ارسال نمی‌شود.
 */
@Serializable
data class PlanningSaveRequest(
    val name: String? = null,
    val data: JsonObject? = null,
)

/** کپی برنامه‌ی روزانه (POST /api/myplanning/{id}/duplicate) */
@Serializable
data class PlanningNameRequest(val name: String)

/** یادگیریِ داده‌محور (مدیر) — GET /api/learning/insights وب (compute_learning_insights). */
@Serializable
data class LearningLimitsDto(
    val min: Double = 0.5,
    val max: Double = 10.0,
    val step: Double = 0.5,
    val default: Double = 2.5,
)

@Serializable
data class LearningStatsDto(
    val mean: Double = 0.0,
    val median: Double = 0.0,
    val std: Double = 0.0,
    @SerialName("outliers_removed") val outliersRemoved: Int = 0,
    val n: Int = 0,
)

@Serializable
data class LearningSuggestionDto(
    @SerialName("config_key") val configKey: String = "",
    @SerialName("current_value") val currentValue: Double = 0.0,
    @SerialName("suggested_value") val suggestedValue: Double = 0.0,
    @SerialName("sample_size") val sampleSize: Int = 0,
    val note: String = "",
)

@Serializable
data class LearningWeightDto(
    @SerialName("current_value") val currentValue: Double = 2.5,
    val limits: LearningLimitsDto = LearningLimitsDto(),
    val stats: LearningStatsDto? = null,
    @SerialName("sample_tier") val sampleTier: String = "insufficient",
    @SerialName("sample_tier_label") val sampleTierLabel: String = "",
    @SerialName("sample_size") val sampleSize: Int = 0,
    @SerialName("reliable_threshold") val reliableThreshold: Int = 20,
    val suggestion: LearningSuggestionDto? = null,
)

@Serializable
data class LearningTypeStatDto(
    val type: String = "",
    val label: String = "",
    val total: Int = 0,
    val accepted: Int = 0,
    val modified: Int = 0,
    val rejected: Int = 0,
    @SerialName("accept_rate") val acceptRate: Int? = null,
)

@Serializable
data class LearningInsightsDto(
    @SerialName("type_stats") val typeStats: List<LearningTypeStatDto> = emptyList(),
    @SerialName("total_decisions") val totalDecisions: Int = 0,
    @SerialName("weight_increment") val weightIncrement: LearningWeightDto = LearningWeightDto(),
)

@Serializable
data class LearningInsightsResponse(
    val ok: Boolean = false,
    val insights: LearningInsightsDto? = null,
    val error: String? = null,
)

/** اعمال مقدار — POST /api/learning/apply وب (config_key ثابت: weight_increment_kg). */
@Serializable
data class LearningApplyRequest(
    @SerialName("config_key") val configKey: String = "weight_increment_kg",
    val value: Double,
    val reason: String? = null,
    @SerialName("sample_size") val sampleSize: Int? = null,
)

@Serializable
data class LearningApplyResponse(
    val ok: Boolean = false,
    val value: Double? = null,
    val error: String? = null,
)

/** بازگشت به پیش‌فرض — POST /api/learning/reset وب. */
@Serializable
data class LearningResetRequest(
    @SerialName("config_key") val configKey: String = "weight_increment_kg",
)

@Serializable
data class LearningHistoryRowDto(
    @SerialName("config_key") val configKey: String = "",
    @SerialName("old_value") val oldValue: Double? = null,
    @SerialName("new_value") val newValue: Double? = null,
    @SerialName("changed_by_name") val changedByName: String = "",
    @SerialName("changed_at") val changedAt: String = "",
    val reason: String? = null,
    @SerialName("sample_size") val sampleSize: Int? = null,
)

@Serializable
data class LearningHistoryResponse(
    val ok: Boolean = false,
    val history: List<LearningHistoryRowDto> = emptyList(),
)

/** تنظیمات عمومی مدیر — GET/POST /api/settings/branding وب (multipart؛ app_py.py:3448). */
@Serializable
data class SettingsBrandingResponse(
    val ok: Boolean = false,
    @SerialName("gym_name_fa") val gymNameFa: String = "",
    @SerialName("gym_name_en") val gymNameEn: String = "",
    @SerialName("logo_url") val logoUrl: String? = null,
    val error: String? = null,
)

/** وضعیت کلید DeepSeek — GET /api/settings/ai-key وب (app_py.py:3493؛ هرگز خودِ کلید را کامل برنمی‌گرداند). */
@Serializable
data class SettingsAiKeyResponse(
    val ok: Boolean = false,
    val configured: Boolean = false,
    val source: String? = null,
    val masked: String? = null,
    @SerialName("db_configured") val dbConfigured: Boolean = false,
    val enabled: Boolean = true,
    val error: String? = null,
)

/** روشن/خاموش‌کردنِ سراسری AI Coach — POST /api/settings/ai-toggle وب. */
@Serializable
data class SettingsAiToggleRequest(val enabled: Boolean)

@Serializable
data class SettingsAiToggleResponse(
    val ok: Boolean = false,
    val enabled: Boolean = false,
    val error: String? = null,
)

/** ذخیره/حذف کلید — POST /api/settings/ai-key وب (حذف = api_key خالی). */
@Serializable
data class SettingsAiKeyRequest(@SerialName("api_key") val apiKey: String)

/** ورزشکار برای انتخاب دامنه‌ی پاکسازی — GET /api/settings/athletes وب (app_py.py:3566). */
@Serializable
data class SettingsAthleteDto(
    val id: Int = 0,
    @SerialName("full_name") val fullName: String = "",
    @SerialName("role_fa") val roleFa: String = "",
    @SerialName("coach_name") val coachName: String? = null,
)

@Serializable
data class SettingsAthletesResponse(
    val ok: Boolean = false,
    val athletes: List<SettingsAthleteDto> = emptyList(),
    val error: String? = null,
)

/** دسته‌های پاکسازی — GET /api/settings/reset-options وب (RESET_CATEGORIES در app_py.py:450). */
@Serializable
data class SettingsResetCategoryDto(
    val key: String = "",
    val label: String = "",
    val count: Int = 0,
)

@Serializable
data class SettingsResetOptionsResponse(
    val ok: Boolean = false,
    val categories: List<SettingsResetCategoryDto> = emptyList(),
    val error: String? = null,
)

/** پاکسازی — POST /api/settings/reset-data وب (app_py.py:3603). */
@Serializable
data class SettingsResetDataRequest(
    val categories: List<String>,
    val scope: String = "all",
    @SerialName("athlete_ids") val athleteIds: List<Int> = emptyList(),
)

@Serializable
data class SettingsResetDataResponse(
    val ok: Boolean = false,
    val cleared: Map<String, Int> = emptyMap(),
    val error: String? = null,
)

/** یک ردیفِ بازرسیِ AI Coach — GET /api/ai-coach/audit وب (app_py.py:7222). */
@Serializable
data class AiAuditItemDto(
    val who: String = "—",
    val kind: String = "",
    val question: String = "",
    val response: String? = null,
    val model: String? = null,
    @SerialName("created_at") val createdAt: String = "",
)

/** پاسخ بازرسی — فهرستِ اخیرِ همه‌ی تعامل‌های AI Coach (حداکثر ۵۰ ردیف). */
@Serializable
data class AiAuditResponse(
    val ok: Boolean = false,
    val audit: List<AiAuditItemDto> = emptyList(),
    val error: String? = null,
)

/** یک طرح اشتراک پنل — GET /api/panel-plans وب (app_py.py:3931). */
@Serializable
data class PanelPlanDto(
    val id: Int = 0,
    val name: String = "",
    val days: Int = 0,
    val role: String = "",
    @SerialName("role_fa") val roleFa: String? = null,
    val price: Long = 0,
    /** مبلغ پایه (مدیر)؛ فقط در حالت مربی برمی‌گردد. */
    @SerialName("base_price") val basePrice: Long? = null,
    /** آیا مربی می‌تواند مبلغ این طرح را برای ورزشکارانش تغییر دهد (فقط نقش ورزشکار/پرو). */
    @SerialName("can_customize") val canCustomize: Boolean? = null,
    /** مبلغ مؤثر شخصی‌سازی‌شده‌ی مربی (null = بدون شخصی‌سازی)؛ فقط در حالت مربی. */
    @SerialName("custom_price") val customPrice: Long? = null,
    /** درصد افزایش نسبت به پایه (null = بدون شخصی‌سازی)؛ فقط در حالت مربی. */
    @SerialName("custom_percent") val customPercent: Double? = null,
)

/** پاسخ فهرست طرح‌های اشتراک پنل — mode یعنی admin / coach / athlete. */
@Serializable
data class PanelPlansResponse(
    val ok: Boolean = false,
    val mode: String = "athlete",
    val editable: Boolean = false,
    val plans: List<PanelPlanDto> = emptyList(),
    val error: String? = null,
)

/** ساخت/ویرایش طرح اشتراک (مدیر) — POST/PUT /api/panel-plans وب. */
@Serializable
data class PanelPlanUpsertRequest(
    val name: String,
    val days: Int,
    val role: String,
    val price: Long,
)

/** ویرایش تاریخ/ساعت یک جلسه (مدیر) — PUT /api/users/{uid}/checkins/{cid} وب. */
@Serializable
data class CheckinUpdateRequest(
    @SerialName("checkin_at") val checkinAt: String,
)

/** پاسخ ویرایش جلسه — ردیف تازه برمی‌گردد. */
@Serializable
data class CheckinUpdateResponse(
    val ok: Boolean = false,
    val checkin: UserCheckinRowDto? = null,
    val error: String? = null,
)

/** پاسخ حذف جلسه (مدیر) — DELETE /api/users/{uid}/checkins/{cid} وب؛ کاربر تازه برمی‌گردد. */
@Serializable
data class CheckinDeleteResponse(
    val ok: Boolean = false,
    val user: UserDto? = null,
    val error: String? = null,
)

/** پاسخ ثبت حضور سریع — POST /api/users/{uid}/checkin وب؛ کاربر تازه + ردیف تازه برمی‌گردد. */
@Serializable
data class QuickCheckinResponse(
    val ok: Boolean = false,
    val user: UserDto? = null,
    val checkin: UserCheckinRowDto? = null,
    val error: String? = null,
)

/**
 * تیک‌زدن/برداشتن یک ست در حالت ویرایش هفته — POST /api/weeks/{id}/toggle وب
 * (app_py.py:8458): وزنه/تکرار فقط وقتی فرستاده می‌شوند که مقدار داشته باشند
 * (submitSetChange در app_js.js:7673)؛ با explicitNulls=false مقدارهای null حذف می‌شوند.
 */
@Serializable
data class WeekToggleRequest(
    @SerialName("item_id") val itemId: Int,
    @SerialName("set_number") val setNumber: Int,
    @SerialName("weight_kg") val weightKg: Double? = null,
    @SerialName("reps_done") val repsDone: Int? = null,
)

/** پاسخ toggle هفته: وضعیت تازه‌ی ست + درصد هفته + جزییات عضلانیِ تازه. */
@Serializable
data class WeekToggleResponse(
    val ok: Boolean = false,
    val done: Boolean? = null,
    val pct: Int? = null,
    val muscles: List<MuscleVolumeDto> = emptyList(),
    @SerialName("max_sets") val maxSets: Int? = null,
    val error: String? = null,
)


// ---------------- لایسنس (سرور ۵۲۵) ----------------

/** قیمت یک اشتراک: نوع کاربری × مدت (۳/۶/۱۲ ماه) — GET /api/license/prices */
@Serializable
data class LicensePriceDto(
    val role: String = "",
    @SerialName("role_fa") val roleFa: String? = null,
    val months: Int = 0,
    val days: Int = 0,
    val price: Long = 0,
)

@Serializable
data class LicensePricesResponse(
    val ok: Boolean = false,
    val prices: List<LicensePriceDto> = emptyList(),
    val error: String? = null,
)

@Serializable
data class LicensePriceItem(val role: String, val months: Int, val price: Long)

@Serializable
data class LicensePricesUpdateRequest(val prices: List<LicensePriceItem>)

@Serializable
data class LicenseCodeDto(
    val id: Int = 0,
    val code: String = "",
    val role: String = "",
    @SerialName("role_fa") val roleFa: String? = null,
    val months: Int = 0,
    val days: Int = 0,
    val price: Long = 0,
    val note: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("redeemed_by") val redeemedBy: Int? = null,
    @SerialName("redeemed_by_name") val redeemedByName: String? = null,
    @SerialName("redeemed_at") val redeemedAt: String? = null,
)

@Serializable
data class LicenseCodesResponse(
    val ok: Boolean = false,
    val codes: List<LicenseCodeDto> = emptyList(),
    val unused: Int = 0,
    val used: Int = 0,
    val error: String? = null,
)

@Serializable
data class LicenseCreateRequest(val role: String, val months: Int, val count: Int, val note: String)

@Serializable
data class LicenseCreateResponse(val ok: Boolean = false, val codes: List<String> = emptyList(), val error: String? = null)

@Serializable
data class LicenseRedeemRequest(val code: String)

@Serializable
data class LicenseRedeemResponse(
    val ok: Boolean = false,
    val user: UserDto? = null,
    @SerialName("added_days") val addedDays: Int = 0,
    val months: Int = 0,
    @SerialName("role_changed") val roleChanged: Boolean = false,
    val role: String? = null,
    val error: String? = null,
)
