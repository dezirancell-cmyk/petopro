package ir.petropro.app.network

import kotlinx.serialization.json.JsonObject
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Url

interface ApiService {
    @POST("api/mobile/login")
    suspend fun login(@Body body: LoginRequest): Response<LoginResponse>

    /** ثبت‌نام ورزشکار جدید (POST /api/register وب)؛ پس از موفقیت باید با همان مشخصات login شود تا توکن موبایل گرفته شود. */
    @POST("api/register")
    suspend fun register(@Body body: RegisterRequest): Response<RegisterResponse>

    @POST("api/mobile/logout")
    suspend fun logout(): Response<ResponseBody>

    /** لغوِ توکنی که هنوز در SessionStore ذخیره نشده (مثلاً ورودِ ردشده) */
    @POST("api/mobile/logout")
    suspend fun logoutWith(@Header("Authorization") authorization: String): Response<ResponseBody>

    @GET("api/mobile/branding")
    suspend fun branding(): Response<BrandingResponse>

    @GET("api/mobile/sync/static-manifest")
    suspend fun staticManifest(): Response<StaticManifestResponse>

    @GET("api/mobile/config")
    suspend fun config(): Response<ConfigResponse>

    @GET("api/mobile/sync/manifest")
    suspend fun manifest(): Response<ManifestResponse>

    @GET("api/programs/{id}")
    suspend fun program(@Path("id") id: Int): Response<ProgramResponse>

    /** فهرست برنامه‌ها (بدون athlete_id = برنامه‌های خودم) + ساخت/ویرایش/حذف برنامه‌ی تمرینی */
    @GET("api/programs")
    suspend fun programs(@Query("athlete_id") athleteId: Int? = null): Response<ProgramsResponse>

    @POST("api/programs")
    suspend fun createProgram(@Body body: ProgramSaveRequest): Response<ProgramResponse>

    @PUT("api/programs/{id}")
    suspend fun updateProgram(@Path("id") id: Int, @Body body: ProgramSaveRequest): Response<ProgramResponse>

    @DELETE("api/programs/{id}")
    suspend fun deleteProgram(@Path("id") id: Int): Response<OkResponse>

    /** برنامه‌های غذایی: فهرست/تکی/ساخت/ویرایش/حذف/کپی */
    @GET("api/diet-plans")
    suspend fun dietPlans(@Query("athlete_id") athleteId: Int? = null): Response<DietPlansResponse>

    @GET("api/diet-plans/{id}")
    suspend fun dietPlan(@Path("id") id: Int): Response<DietPlanResponse>

    @POST("api/diet-plans")
    suspend fun createDietPlan(@Body body: DietPlanSaveRequest): Response<DietPlanResponse>

    @PUT("api/diet-plans/{id}")
    suspend fun updateDietPlan(@Path("id") id: Int, @Body body: DietPlanSaveRequest): Response<DietPlanResponse>

    @DELETE("api/diet-plans/{id}")
    suspend fun deleteDietPlan(@Path("id") id: Int): Response<OkResponse>

    @POST("api/diet-plans/{id}/duplicate")
    suspend fun duplicateDietPlan(@Path("id") id: Int, @Body body: DuplicateRequest): Response<DietPlanResponse>

    /** بانک مواد غذایی (سقف ۴۰۰ رکورد؛ جستجو سمت کاربر) و دسته‌ها */
    @GET("api/foods")
    suspend fun foods(
        @Query("search") search: String? = null,
        @Query("category") category: String? = null,
    ): Response<FoodsResponse>

    @GET("api/foods/categories")
    suspend fun foodCategories(): Response<FoodCategoriesResponse>

    /** ساخت ماده‌ی غذایی (مربی/مدیر) — مثل فرم «+ افزودن» در بانک مواد غذایی وب */
    @POST("api/foods")
    suspend fun createFood(@Body body: CreateFoodRequest): Response<FoodResponse>

    /** حذف ماده‌ی غذایی (مربی/مدیر) — در وب فقط برای غذاهای source=custom دکمه دارد */
    @DELETE("api/foods/{id}")
    suspend fun deleteFood(@Path("id") id: Int): Response<ResponseBody>

    /** فهرست کاربران برای انتخاب ورزشکار (مربی/مدیر) */
    /** فهرست کاربران — GET /api/users وب؛ role خالی = همه نقش‌ها (فیلتر «همه نقش‌ها») */
    @GET("api/users")
    suspend fun users(@Query("role") role: String? = null): Response<UsersResponse>

    /** فهرست مربیان فعال — GET /api/coaches وب */
    @GET("api/coaches")
    suspend fun coaches(): Response<CoachesResponse>

    /** یادگیریِ داده‌محور — GET /api/learning/insights وب (فقط مدیر) */
    @GET("api/learning/insights")
    suspend fun learningInsights(): Response<LearningInsightsResponse>

    /** اعمال مقدار یادگیری — POST /api/learning/apply وب (فقط مدیر) */
    @POST("api/learning/apply")
    suspend fun learningApply(@Body body: LearningApplyRequest): Response<LearningApplyResponse>

    /** بازگشت مقدار یادگیری به پیش‌فرض — POST /api/learning/reset وب (فقط مدیر) */
    @POST("api/learning/reset")
    suspend fun learningReset(@Body body: LearningResetRequest): Response<LearningApplyResponse>

    /** تاریخچه‌ی تغییرات Configuration — GET /api/learning/config-history وب (فقط مدیر) */
    @GET("api/learning/config-history")
    suspend fun learningConfigHistory(@Query("config_key") configKey: String): Response<LearningHistoryResponse>

    /** بازرسیِ AI Coach — GET /api/ai-coach/audit وب (فقط مدیر؛ حداکثر ۵۰ ردیفِ اخیر) */
    @GET("api/ai-coach/audit")
    suspend fun aiCoachAudit(): Response<AiAuditResponse>

    /** دستیارِ هوشمندِ مربی — POST /api/ai-coach/coach-chat وب (مربی/مدیر؛ سوال درباره‌ی وضعیت کلی ورزشکاران) */
    @POST("api/ai-coach/coach-chat")
    suspend fun coachChat(@Body body: AiChatRequest): Response<AiChatResponse>

    /** تاریخچه‌ی دستیارِ هوشمندِ مربی — GET /api/ai-coach/coach-history وب (مربی/مدیر؛ ۲۰ ردیفِ اخیر) */
    @GET("api/ai-coach/coach-history")
    suspend fun coachChatHistory(): Response<AiHistoryResponse>

    /** تنظیمات عمومی مدیر — GET /api/settings/branding وب (فقط مدیر) */
    @GET("api/settings/branding")
    suspend fun settingsBranding(): Response<SettingsBrandingResponse>

    /** ذخیره‌ی نام/لوگوی باشگاه — POST /api/settings/branding وب (multipart؛ remove_logo=1 برای حذف لوگو) */
    @Multipart
    @POST("api/settings/branding")
    suspend fun saveSettingsBranding(
        @Part("gym_name_fa") nameFa: RequestBody,
        @Part("gym_name_en") nameEn: RequestBody,
        @Part file: MultipartBody.Part?,
        @Part("remove_logo") removeLogo: RequestBody?,
    ): Response<SettingsBrandingResponse>

    /** وضعیت کلید DeepSeek — GET /api/settings/ai-key وب (فقط مدیر) */
    @GET("api/settings/ai-key")
    suspend fun settingsAiKey(): Response<SettingsAiKeyResponse>

    /** روشن/خاموش‌کردنِ سراسری AI Coach — POST /api/settings/ai-toggle وب */
    @POST("api/settings/ai-toggle")
    suspend fun settingsAiToggle(@Body body: SettingsAiToggleRequest): Response<SettingsAiToggleResponse>

    /** ذخیره/حذف کلید DeepSeek — POST /api/settings/ai-key وب (حذف = api_key خالی) */
    @POST("api/settings/ai-key")
    suspend fun saveSettingsAiKey(@Body body: SettingsAiKeyRequest): Response<OkResponse>

    /** باطل‌کردن نشست همه‌ی کاربران — POST /api/settings/force-logout-all وب */
    @POST("api/settings/force-logout-all")
    suspend fun settingsForceLogoutAll(): Response<OkResponse>

    /** ورزشکاران برای دامنه‌ی پاکسازی — GET /api/settings/athletes وب */
    @GET("api/settings/athletes")
    suspend fun settingsAthletes(): Response<SettingsAthletesResponse>

    /** دسته‌های پاکسازی با تعداد — GET /api/settings/reset-options وب */
    @GET("api/settings/reset-options")
    suspend fun settingsResetOptions(@Query("athlete_ids") athleteIds: String?): Response<SettingsResetOptionsResponse>

    /** پاکسازی سوابق — POST /api/settings/reset-data وب */
    @POST("api/settings/reset-data")
    suspend fun settingsResetData(@Body body: SettingsResetDataRequest): Response<SettingsResetDataResponse>

    /** لینک دعوت شخصی مربی/مدیر (GET /api/my-invite-link وب) */
    @GET("api/my-invite-link")
    suspend fun inviteLink(): Response<InviteLinkResponse>

    /** ساخت کاربر جدید (مربی/مدیر) — POST /api/users وب (بدنه JsonObject تا null صریح حفظ شود) */
    @POST("api/users")
    suspend fun createUser(@Body body: JsonObject): Response<OkResponse>

    /** ویرایش کاربر — PUT /api/users/{id} وب (بدنه JsonObject تا null صریح حفظ شود) */
    @PUT("api/users/{id}")
    suspend fun updateUser(@Path("id") id: Int, @Body body: JsonObject): Response<OkResponse>

    /** حذف کاربر (مربی/مدیر) — DELETE /api/users/{id} وب */
    @DELETE("api/users/{id}")
    suspend fun deleteUser(@Path("id") id: Int): Response<ResponseBody>

    /** ثبت حضور سریع ورزشکار (مربی/مدیر) — POST /api/users/{id}/checkin وب؛ کاربر تازه برمی‌گردد */
    @POST("api/users/{id}/checkin")
    suspend fun quickCheckin(@Path("id") id: Int): Response<QuickCheckinResponse>

    /** تاریخچه‌ی جلسات یک ورزشکار — GET /api/users/{id}/checkins وب */
    @GET("api/users/{id}/checkins")
    suspend fun userCheckins(@Path("id") id: Int): Response<UserCheckinsResponse>

    /** ویرایش تاریخ/ساعت یک جلسه (مدیر) — PUT /api/users/{uid}/checkins/{cid} وب */
    @PUT("api/users/{uid}/checkins/{cid}")
    suspend fun updateUserCheckin(
        @Path("uid") uid: Int,
        @Path("cid") cid: Int,
        @Body body: CheckinUpdateRequest,
    ): Response<CheckinUpdateResponse>

    /** حذف یک جلسه (مدیر) — DELETE /api/users/{uid}/checkins/{cid} وب */
    @DELETE("api/users/{uid}/checkins/{cid}")
    suspend fun deleteUserCheckin(
        @Path("uid") uid: Int,
        @Path("cid") cid: Int,
    ): Response<CheckinDeleteResponse>

    /** فهرست طرح‌های اشتراک پنل — GET /api/panel-plans وب */
    @GET("api/panel-plans")
    suspend fun panelPlans(): Response<PanelPlansResponse>

    /** ساخت طرح اشتراک (مدیر) — POST /api/panel-plans وب */
    @POST("api/panel-plans")
    suspend fun createPanelPlan(@Body body: PanelPlanUpsertRequest): Response<OkResponse>

    /** ویرایش طرح اشتراک (مدیر) — PUT /api/panel-plans/{id} وب */
    @PUT("api/panel-plans/{id}")
    suspend fun updatePanelPlan(@Path("id") id: Int, @Body body: PanelPlanUpsertRequest): Response<OkResponse>

    /** حذف طرح اشتراک (مدیر) — DELETE /api/panel-plans/{id} وب */
    @DELETE("api/panel-plans/{id}")
    suspend fun deletePanelPlan(@Path("id") id: Int): Response<OkResponse>

    /**
     * مبلغ مربی برای یک طرح — PUT /api/panel-plans/{id}/price وب؛ بدنه JsonObject تا
     * «بازگشت به مبلغ پایه» با null صریح فرستاده شود (مثل وب: {price: null}).
     */
    @PUT("api/panel-plans/{id}/price")
    suspend fun setPanelPlanPrice(@Path("id") id: Int, @Body body: JsonObject): Response<OkResponse>

    /** لایسنس (مدیرکل: قیمت‌ها و تولید کد؛ بقیه: فعال‌سازی با کد) — مسیرهای api/license وب (نسخه ۵۲۵) */
    @GET("api/license/prices")
    suspend fun licensePrices(): Response<LicensePricesResponse>

    @PUT("api/license/prices")
    suspend fun saveLicensePrices(@Body body: LicensePricesUpdateRequest): Response<LicensePricesResponse>

    @GET("api/license/codes")
    suspend fun licenseCodes(@Query("status") status: String): Response<LicenseCodesResponse>

    @POST("api/license/codes")
    suspend fun createLicenseCodes(@Body body: LicenseCreateRequest): Response<LicenseCreateResponse>

    @DELETE("api/license/codes/{id}")
    suspend fun deleteLicenseCode(@Path("id") id: Int): Response<OkResponse>

    @POST("api/license/redeem")
    suspend fun redeemLicense(@Body body: LicenseRedeemRequest): Response<LicenseRedeemResponse>

    /** جزئیات یک هفته با عکس لحظه‌ای عضلات (برای مودال عضلانی) */
    @GET("api/weeks/{id}")
    suspend fun weekDetail(@Path("id") id: Int): Response<WeekDetailResponse>

    /** حذف کامل یک هفته‌ی ثبت‌شده — فقط ادمین (DELETE /api/admin/weeks/{id} وب) */
    @DELETE("api/admin/weeks/{id}")
    suspend fun deleteWeek(@Path("id") id: Int): Response<ResponseBody>

    /** تیک‌زدن/برداشتن یک ست در حالت ویرایش هفته (POST /api/weeks/{id}/toggle وب) */
    @POST("api/weeks/{id}/toggle")
    suspend fun toggleWeekSet(@Path("id") id: Int, @Body body: WeekToggleRequest): Response<WeekToggleResponse>

    /** «امروز انجام شد» سرِ روز در «برنامه من» وب (POST /api/days/{id}/complete در app_py.py:6791) */
    @POST("api/days/{id}/complete")
    suspend fun completeDay(@Path("id") id: Int, @Body body: DayCompleteRequest): Response<OkResponse>

    /** تاریخچه‌ی یک حرکت (openExerciseHistoryModal وب) — ۵ جلسه‌ی اخیر + رکورد شخصی */
    @GET("api/exercise-history/{id}")
    suspend fun exerciseHistory(@Path("id") id: Int): Response<ExerciseHistoryResponse>

    /** پیشنهاد برنامه از آنالیز بدن و از حرکات اصلاحی */
    @POST("api/body-analysis/suggest-plan")
    suspend fun suggestPlan(@Body body: SuggestPlanRequest): Response<SuggestPlanResponse>

    @POST("api/corrective/suggest-plan")
    suspend fun correctiveSuggestPlan(@Body body: SuggestPlanRequest): Response<SuggestPlanResponse>

    /** جریان حرکات اصلاحی: پیکربندی مشکلات قامتی، آخرین انتخاب‌ها، ثبت انتخاب */
    @GET("api/corrective/config")
    suspend fun correctiveConfig(): Response<CorrectiveConfigResponse>

    @GET("api/corrective/picks/latest")
    suspend fun correctivePicksLatest(@Query("athlete_id") athleteId: Int? = null): Response<CorrectivePicksLatestResponse>

    @POST("api/corrective/picks")
    suspend fun saveCorrectivePicks(@Body body: CorrectivePicksRequest): Response<OkResponse>

    /** روند نمره‌ی آمادگی چند روز اخیر */
    @GET("api/checkin/history")
    suspend fun checkinHistory(
        @Query("days") days: Int = 14,
        @Query("athlete_id") athleteId: Int? = null,
    ): Response<CheckinHistoryResponse>

    /** سیگنال Deload وب — فقط وقتی recommended=true بنر نشان داده می‌شود */
    @GET("api/deload-signal")
    suspend fun deloadSignal(
        @Query("athlete_id") athleteId: Int? = null,
    ): Response<DeloadResponse>

    /** خروجی گزارش پیشرفت (فایل باینری xlsx/pdf؛ بدون دکمه در وب) */
    @GET("api/export/progress")
    suspend fun exportProgress(
        @Query("format") format: String,
        @Query("athlete_id") athleteId: Int? = null,
    ): Response<ResponseBody>

    @GET("api/mobile/sync/media-manifest")
    suspend fun mediaManifest(): Response<MediaManifestResponse>

    /** فهرست حرکات کتابخانه؛ سرور حداکثر ۳۰۰ رکورد برمی‌گرداند (بدون صفحه‌بندی)، پس همگام‌سازی کامل با فیلتر عضله/تجهیزات تکمیل می‌شود. */
    @GET("api/exercises")
    suspend fun exercises(
        @Query("muscle") muscle: String? = null,
        @Query("equipment") equipment: String? = null,
        @Query("source") source: String? = null,
    ): Response<ExercisesListResponse>

    /** تعداد کل حرکات و فهرست عضلات/تجهیزات/دسته‌ها (برای همگام‌سازی کامل کتابخانه). */
    @GET("api/exercises/meta")
    suspend fun exercisesMeta(): Response<ExercisesMetaResponse>

    /** تغییر وضعیت علاقمندی یک حرکت (toggle)؛ پاسخ: {ok, favorited}. */
    @POST("api/exercises/{id}/favorite")
    suspend fun toggleFavorite(@Path("id") id: Int): Response<FavoriteToggleResponse>

    @GET("api/checkin/today")
    suspend fun checkinToday(): Response<CheckinTodayResponse>

    /** آمار نقش‌محور داشبورد وب (GET /api/dashboard) — همان منبعی که وب می‌خواند */
    @GET("api/dashboard")
    suspend fun dashboard(): Response<DashboardResponse>

    /** آنالیتیکس پیشرفت وب: رکوردهای شخصی و تناژ هفتگی (GET /api/progress/analytics) */
    @GET("api/progress/analytics")
    suspend fun progressAnalytics(): Response<ProgressAnalyticsResponse>

    /** آنالیز بدن: آخرین آنالیز و تاریخچه (GET /api/body-analysis/...) */
    @GET("api/body-analysis/latest")
    suspend fun bodyAnalysisLatest(): Response<BodyAnalysisLatestResponse>

    @GET("api/body-analysis/history")
    suspend fun bodyAnalysisHistory(): Response<BodyAnalysisHistoryResponse>

    /** محاسبه و ذخیره‌ی آنالیز بدن جدید (موتور محاسبه سمت سرور است) */
    @POST("api/body-analysis/calculate")
    suspend fun bodyAnalysisCalculate(@Body body: BodyAnalysisCalculateRequest): Response<BodyAnalysisCalculateResponse>

    @DELETE("api/body-analysis/{id}")
    suspend fun deleteBodyAnalysis(@Path("id") id: Int): Response<OkResponse>

    /** درخواست برنامه: لیست، ثبت تمرینی، ثبت غذایی، تغییر وضعیت، حذف */
    @GET("api/program-requests")
    suspend fun programRequests(): Response<ProgramRequestsResponse>

    @POST("api/program-requests")
    suspend fun createProgramRequest(@Body body: ProgramRequestCreateRequest): Response<OkResponse>

    @POST("api/diet-requests")
    suspend fun createDietRequest(@Body body: DietRequestCreateRequest): Response<OkResponse>

    /** فهرست درخواست‌های غذایی (مربی/مدیر) — GET /api/diet-requests وب */
    @GET("api/diet-requests")
    suspend fun dietRequests(): Response<DietRequestsResponse>

    @PUT("api/diet-requests/{id}/status")
    suspend fun dietRequestStatus(@Path("id") id: Int, @Body body: RequestStatusRequest): Response<OkResponse>

    /** فهرست کتابخانه‌های حرکات — GET /api/exercises/libraries وب */
    @GET("api/exercises/libraries")
    suspend fun exerciseLibraries(): Response<LibrariesResponse>

    @PUT("api/program-requests/{id}/status")
    suspend fun programRequestStatus(@Path("id") id: Int, @Body body: RequestStatusRequest): Response<OkResponse>

    @DELETE("api/program-requests/{id}")
    suspend fun deleteProgramRequest(@Path("id") id: Int): Response<OkResponse>

    /** برنامه‌ی روزانه: فهرست (اولین GET برنامه‌ی «برنامه اصلی» را می‌سازد)، ساخت/ویرایش/حذف/کپی */
    @GET("api/myplanning")
    suspend fun planningPrograms(): Response<PlanningListResponse>

    @POST("api/myplanning")
    suspend fun createPlanningProgram(@Body body: PlanningCreateRequest): Response<PlanningProgramResponse>

    @PUT("api/myplanning/{id}")
    suspend fun updatePlanningProgram(@Path("id") id: Int, @Body body: PlanningSaveRequest): Response<PlanningProgramResponse>

    @DELETE("api/myplanning/{id}")
    suspend fun deletePlanningProgram(@Path("id") id: Int): Response<OkResponse>

    @POST("api/myplanning/{id}/duplicate")
    suspend fun duplicatePlanningProgram(@Path("id") id: Int, @Body body: PlanningNameRequest): Response<PlanningProgramResponse>

    @GET("api/sets/today")
    suspend fun setsForDate(@Query("date") date: String): Response<SetsTodayResponse>

    /** خواندن عمومی JSON برای کشِ آفلاین صفحه‌ها (پیشرفت، تغذیه، ...) */
    @GET
    suspend fun getJson(@Url path: String): Response<ResponseBody>

    @POST("api/mobile/devices")
    suspend fun registerDevice(@Body body: DeviceRegisterRequest): Response<OkResponse>

    @GET("api/mobile/notifications")
    suspend fun notifications(
        @Query("after_id") afterId: Int? = null,
        @Query("limit") limit: Int = 100,
    ): Response<NotificationsResponse>

    @POST("api/ai-coach/chat")
    suspend fun aiChat(@Body body: AiChatRequest): Response<AiChatResponse>

    @GET("api/injury-reports")
    suspend fun injuryReports(): Response<InjuryListResponse>

    @GET("api/injury-reports/{id}/messages")
    suspend fun injuryMessages(@Path("id") id: Int): Response<InjuryMessagesResponse>

    @POST("api/injury-reports")
    suspend fun createInjury(
        @Header("X-Idempotency-Key") key: String,
        @Body body: InjuryCreateRequest,
    ): Response<OkResponse>

    @POST("api/injury-reports/{id}/messages")
    suspend fun sendInjuryMessage(
        @Path("id") id: Int,
        @Header("X-Idempotency-Key") key: String,
        @Body body: InjuryMessageRequest,
    ): Response<OkResponse>

    /** علامت‌گذاری گزارش آسیب به‌عنوان بررسی‌شده (مربی/مدیر) — PUT /api/injury-reports/{id}/status وب */
    @PUT("api/injury-reports/{id}/status")
    suspend fun injuryReportStatus(@Path("id") id: Int, @Body body: RequestStatusRequest): Response<OkResponse>

    /** حذف گزارش آسیب‌دیدگی — DELETE /api/injury-reports/{id} وب */
    @DELETE("api/injury-reports/{id}")
    suspend fun deleteInjuryReport(@Path("id") id: Int): Response<OkResponse>

    /** ارسال عملیاتِ Outbox: مسیر و بدنه‌ی JSON از دیتابیس می‌آید؛ کلید یکتا = X-Idempotency-Key */
    @POST
    suspend fun postJson(
        @Url path: String,
        @Header("X-Idempotency-Key") idempotencyKey: String,
        @Body body: RequestBody,
    ): Response<ResponseBody>
}
