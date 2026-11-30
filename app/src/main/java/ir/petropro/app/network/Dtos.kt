package ir.petropro.app.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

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
    @SerialName("membership_days_remaining") val membershipDaysRemaining: Int? = null,
    @SerialName("membership_sessions") val membershipSessions: Int? = null,
    @SerialName("membership_sessions_total") val membershipSessionsTotal: Int? = null,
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

@Serializable
data class CheckinTodayResponse(val ok: Boolean = false, val checkin: CheckinValuesDto? = null)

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
)

@Serializable
data class MacroTotals(val calories: Double = 0.0, val protein: Double = 0.0, val carbs: Double = 0.0, val fat: Double = 0.0)

@Serializable
data class DietItemDto(
    val id: Int = 0,
    @SerialName("food_name") val foodName: String = "",
    @SerialName("food_category") val foodCategory: String? = null,
    @SerialName("amount_g") val amountG: Double = 0.0,
    val notes: String? = null,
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
    val reason: String? = null,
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
data class AiHistoryResponse(val ok: Boolean = false, val history: List<AiHistoryItem> = emptyList())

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
