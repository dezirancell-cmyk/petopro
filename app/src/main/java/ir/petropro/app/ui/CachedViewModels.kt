package ir.petropro.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ir.petropro.app.core.AppContainer
import ir.petropro.app.core.coachAssistantAppendAnswer
import ir.petropro.app.core.formatKg
import ir.petropro.app.data.CacheKeys
import ir.petropro.app.core.doneNumsForItem
import ir.petropro.app.core.weekDoneKey
import ir.petropro.app.database.ItemEntity
import ir.petropro.app.database.SetLogEntity
import ir.petropro.app.network.ApiErrors
import ir.petropro.app.network.ApiJson
import ir.petropro.app.network.DayDto
import ir.petropro.app.network.ItemDto
import ir.petropro.app.network.MuscleVolumeDto
import ir.petropro.app.network.SetDoneDto
import ir.petropro.app.network.WeekToggleRequest
import ir.petropro.app.network.AiAuditItemDto
import ir.petropro.app.network.AiHistoryItem
import ir.petropro.app.network.AiHistoryResponse
import ir.petropro.app.network.BodyAnalysisDto
import ir.petropro.app.network.BodyAnalysisHistoryResponse
import ir.petropro.app.network.BodyAnalysisLatestResponse
import ir.petropro.app.network.CheckinHistoryDayDto
import ir.petropro.app.network.CheckinTodayResponse
import ir.petropro.app.network.DeloadDto
import ir.petropro.app.network.CorrectivePicksRequest
import ir.petropro.app.network.DietItemSaveRequest
import ir.petropro.app.network.DietMealSaveRequest
import ir.petropro.app.network.DietPlanDto
import ir.petropro.app.network.DietPlanSaveRequest
import ir.petropro.app.network.DietPlansResponse
import ir.petropro.app.network.DietRequestDto
import ir.petropro.app.network.FoodDto
import ir.petropro.app.network.InviteLinkResponse
import ir.petropro.app.network.LearningHistoryRowDto
import ir.petropro.app.network.SettingsAiKeyResponse
import ir.petropro.app.network.SettingsAthleteDto
import ir.petropro.app.network.SettingsBrandingResponse
import ir.petropro.app.network.SettingsResetCategoryDto
import ir.petropro.app.network.LearningInsightsDto
import ir.petropro.app.network.MeResponse
import ir.petropro.app.network.MusclesResponse
import ir.petropro.app.network.ProgramDto
import ir.petropro.app.network.ProgramSaveDayRequest
import ir.petropro.app.network.ProgramSaveItemRequest
import ir.petropro.app.network.ProgramSaveRequest
import ir.petropro.app.network.ProgressAnalyticsResponse
import ir.petropro.app.network.ProgramRequestDto
import ir.petropro.app.network.ProgramRequestsResponse
import ir.petropro.app.network.RecItemDto
import ir.petropro.app.network.RecommendationsResponse
import ir.petropro.app.network.ProgressResponse
import ir.petropro.app.network.SuggestDietDto
import ir.petropro.app.network.SuggestTrainingDto
import ir.petropro.app.network.UserCheckinRowDto
import ir.petropro.app.network.CoachDto
import ir.petropro.app.network.UserDto
import ir.petropro.app.network.UserUpsertRequest
import ir.petropro.app.network.WeekDetailDto
import ir.petropro.app.network.WeekDto
import ir.petropro.app.network.WeeksResponse
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer

/** پاسخ کش‌شده را پارس می‌کند؛ JSON خراب/ناسازگار هرگز برنامه را خراب نمی‌کند (null) */
internal fun <T> parseCached(json: String?, serializer: KSerializer<T>): T? {
    if (json.isNullOrBlank()) return null
    return try {
        ApiJson.instance.decodeFromString(serializer, json)
    } catch (e: Exception) {
        null
    }
}

data class ProgressUi(
    val progress: ProgressResponse? = null,
    val weeks: List<WeekDto> = emptyList(),
    val muscles: MusclesResponse? = null,
    /** حجم عضلات در بازه‌های ۲۸ و ۹۰ روز (مثل دکمه‌های ۷/۲۸/۹۰ روز وب) */
    val muscles28: MusclesResponse? = null,
    val muscles90: MusclesResponse? = null,
    /** آنالیتیکس: رکوردهای شخصی و تناژ هفتگی */
    val analytics: ProgressAnalyticsResponse? = null,
    /** زمان آخرین دریافت موفق (میلی‌ثانیه)؛ null یعنی هنوز هیچ‌چیز دریافت نشده */
    val fetchedAt: Long? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class ProgressViewModel(private val c: AppContainer) : ViewModel() {
    val ui: StateFlow<ProgressUi> = combine(
        combine(
            c.readCache.observe(CacheKeys.PROGRESS),
            c.readCache.observe(CacheKeys.WEEKS),
            c.readCache.observe(CacheKeys.MUSCLES_7),
        ) { p, w, m -> Triple(p, w, m) },
        combine(
            c.readCache.observe(CacheKeys.MUSCLES_28),
            c.readCache.observe(CacheKeys.MUSCLES_90),
            c.readCache.observe(CacheKeys.ANALYTICS),
        ) { m28, m90, a -> Triple(m28, m90, a) },
    ) { (p, w, m), (m28, m90, a) ->
        ProgressUi(
            progress = parseCached(p?.json, ProgressResponse.serializer()),
            weeks = parseCached(w?.json, WeeksResponse.serializer())?.weeks.orEmpty().sortedBy { it.weekNumber },
            muscles = parseCached(m?.json, MusclesResponse.serializer()),
            muscles28 = parseCached(m28?.json, MusclesResponse.serializer()),
            muscles90 = parseCached(m90?.json, MusclesResponse.serializer()),
            analytics = parseCached(a?.json, ProgressAnalyticsResponse.serializer()),
            fetchedAt = p?.fetchedAt,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProgressUi())

    /**
     * پیشرفت ورزشکارِ دیگر (مربی/مدیر) — زنده و بدون کش، دقیقاً مثل وب که برای ورزشکارِ
     * دیگر api() زنده می‌زند؛ هرگز در کلیدهای کشِ خودِ کاربر نوشته نمی‌شود.
     */
    private val athleteId = MutableStateFlow<Int?>(null)
    private val athleteRefresh = MutableStateFlow(0)
    val athleteUi: StateFlow<ProgressUi?> = combine(athleteId, athleteRefresh) { id, _ -> id }
        .flatMapLatest { id ->
            if (id == null) flowOf<ProgressUi?>(null)
            else flow { emit(loadAthleteProgress(id)) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun loadAthlete(id: Int?) {
        athleteId.value = id
    }

    /** بارگذاری دوباره‌ی پیشرفت ورزشکارِ دیگر (مثلاً بعد از حذف هفته) */
    fun refreshAthlete() {
        athleteRefresh.value += 1
    }

    private suspend fun loadAthleteProgress(id: Int): ProgressUi {
        suspend fun <T> get(path: String, serializer: KSerializer<T>): T? {
            return try {
                val resp = c.network.api.getJson(path)
                if (!resp.isSuccessful) null
                else ApiJson.instance.decodeFromString(serializer, resp.body()?.string().orEmpty())
            } catch (e: Exception) {
                null
            }
        }
        return ProgressUi(
            progress = get("api/progress?athlete_id=$id", ProgressResponse.serializer()),
            weeks = get("api/weeks?athlete_id=$id", WeeksResponse.serializer())?.weeks.orEmpty().sortedBy { it.weekNumber },
            muscles = get("api/progress/muscles?athlete_id=$id&days=7", MusclesResponse.serializer()),
            muscles28 = get("api/progress/muscles?athlete_id=$id&days=28", MusclesResponse.serializer()),
            muscles90 = get("api/progress/muscles?athlete_id=$id&days=90", MusclesResponse.serializer()),
            analytics = get("api/progress/analytics?athlete_id=$id", ProgressAnalyticsResponse.serializer()),
            fetchedAt = System.currentTimeMillis(),
        )
    }

    /** جزئیات یک هفته با عکس لحظه‌ای عضلات (برای مودال عضلانی هفته) */
    suspend fun weekDetail(id: Int): WeekDetailDto? {
        return try {
            val resp = c.network.api.weekDetail(id)
            if (resp.isSuccessful) resp.body()?.week else null
        } catch (e: Exception) {
            null
        }
    }

    /** حذف یک هفته (فقط ادمین، DELETE /api/admin/weeks/{id}) + تازه‌سازی کشِ خود */
    suspend fun deleteWeek(id: Int): Boolean {
        return try {
            val resp = c.network.api.deleteWeek(id)
            if (!resp.isSuccessful) return false
            try {
                c.readCache.refreshAll(c.sessionStore.role)
            } catch (e: Exception) {
                // کش در همگام‌سازی بعدی تازه می‌شود
            }
            true
        } catch (e: Exception) {
            false
        }
    }
}

/** یک روزِ برنامه در حالت ویرایش هفته، با کارت‌های تمرینِ آماده‌ی نمایش */
data class WeekEditorDay(
    val day: DayDto,
    val programId: Int,
    val exercises: List<ExerciseUi>,
)

/** وضعیت صفحه‌ی ویرایش هفته (همه‌ی برنامه‌های فعال + جزئیات هفته) */
data class WeekEditorUi(
    val loading: Boolean = true,
    val loadError: String? = null,
    val weekNumber: Int? = null,
    val pct: Int = 0,
    val muscles: List<MuscleVolumeDto> = emptyList(),
    val maxSets: Int = 0,
    val gender: String? = null,
    val programs: List<ProgramDto> = emptyList(),
    val days: List<WeekEditorDay> = emptyList(),
)

/**
 * ویرایش هفته (RENDERERS._myprogramTraining در حالت editWeekId وب، app_js.js:7264):
 * برنامه‌ها با GET /api/programs[?athlete_id=] و جزئیات هفته با GET /api/weeks/{id}
 * زنده گرفته می‌شوند (مثل وب؛ کشِ آفلاین ندارد) و ست‌های تیک‌خورده‌ی هفته از همان
 * جزئیات می‌آیند. تیک‌ها با POST /api/weeks/{id}/toggle تغییر می‌کنند و پاسخِ سرور
 * (done/pct/عضلات) وضعیت همین صفحه را تازه می‌کند.
 */
class WeekEditorViewModel(
    private val c: AppContainer,
    private val weekId: Int,
    private val athleteId: Int?,
) : ViewModel() {
    private val programsFlow = MutableStateFlow<List<ProgramDto>?>(null)
    private val weekFlow = MutableStateFlow<WeekDetailDto?>(null)
    private val loadErrorFlow = MutableStateFlow<String?>(null)

    val ui: StateFlow<WeekEditorUi> = combine(
        programsFlow, weekFlow, loadErrorFlow, c.mediaCache.observeDone(),
    ) { programs, week, loadError, doneMedia ->
        val mediaByUrl = doneMedia.filter { it.localPath != null }.associate { it.url to it.localPath!! }
        val doneByKey = week?.done.orEmpty().associateBy { weekDoneKey(it.itemId, it.setNumber) }
        val days = programs.orEmpty().flatMap { p ->
            p.days.map { day ->
                WeekEditorDay(day, p.id, day.items.map { item ->
                    weekEditorExerciseUi(item, day, p.id, doneByKey, mediaByUrl)
                })
            }
        }
        WeekEditorUi(
            loading = (programs == null || week == null) && loadError == null,
            loadError = loadError,
            weekNumber = week?.weekNumber,
            pct = week?.pct ?: 0,
            muscles = week?.muscles.orEmpty(),
            maxSets = week?.maxSets ?: 0,
            gender = week?.gender,
            programs = programs.orEmpty(),
            days = days,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WeekEditorUi())

    init {
        load()
    }

    /** بارگذاری دوباره (دکمه‌ی «تلاش دوباره» پس از خطا) */
    fun reload() {
        programsFlow.value = null
        weekFlow.value = null
        load()
    }

    private fun load() {
        viewModelScope.launch {
            loadErrorFlow.value = null
            try {
                val progsResp = c.network.api.programs(athleteId)
                if (!progsResp.isSuccessful) {
                    loadErrorFlow.value = ApiErrors.message(progsResp) ?: "دریافت برنامه‌ها انجام نشد"
                    programsFlow.value = emptyList()
                    return@launch
                }
                programsFlow.value = progsResp.body()?.programs.orEmpty().filter { it.active }
                val weekResp = c.network.api.weekDetail(weekId)
                if (!weekResp.isSuccessful) {
                    loadErrorFlow.value = ApiErrors.message(weekResp) ?: "بارگذاری هفته ناموفق بود"
                    return@launch
                }
                weekFlow.value = weekResp.body()?.week
                if (weekFlow.value == null) loadErrorFlow.value = "بارگذاری هفته ناموفق بود"
            } catch (e: Exception) {
                loadErrorFlow.value = "بدون اینترنت نمی‌توان هفته را ویرایش کرد"
            }
        }
    }

    /**
     * تیک‌زدن/برداشتن یک ستِ هفته (POST /api/weeks/{id}/toggle وب، app_py.py:8458):
     * وزنه/تکرار فقط وقتی فرستاده می‌شوند که مقدار داشته باشند (مثل وب).
     * برمی‌گرداند: Toast وب («ثبت شد 💪» / «ست حذف شد») یا پیام خطا.
     */
    suspend fun toggleSet(itemId: Int, setNumber: Int, weightKg: Double?, repsDone: Int?): String {
        val week = weekFlow.value ?: return "بارگذاری هفته ناموفق بود"
        return try {
            val resp = c.network.api.toggleWeekSet(weekId, WeekToggleRequest(itemId, setNumber, weightKg, repsDone))
            val body = resp.body()
            if (!resp.isSuccessful || body == null || !body.ok) {
                return ApiErrors.message(resp) ?: "ثبت ست انجام نشد"
            }
            val done = body.done == true
            val newDone = week.done.toMutableList()
            newDone.removeAll { it.itemId == itemId && it.setNumber == setNumber }
            if (done) newDone.add(SetDoneDto(itemId, setNumber, weightKg, repsDone))
            weekFlow.value = week.copy(
                done = newDone,
                pct = body.pct ?: week.pct,
                muscles = body.muscles,
                maxSets = body.maxSets ?: week.maxSets,
            )
            if (done) "ثبت شد 💪" else "ست حذف شد"
        } catch (e: Exception) {
            "بدون اینترنت نمی‌توان ست را ثبت کرد"
        }
    }

    /** وزن بدنِ کش‌شده (برای فرمول کالریِ مودال ثبت ست)؛ null یعنی هنوز در دسترس نیست. */
    suspend fun bodyWeightKg(): Double? = c.readCache.lastBodyWeight()
}

/** ساخت ExerciseUi از ItemDto شبکه (همان نگاشت ProgramRepository.store) + ست‌های هفته. */
private fun weekEditorExerciseUi(
    item: ItemDto,
    day: DayDto,
    programId: Int,
    doneByKey: Map<String, SetDoneDto>,
    mediaByUrl: Map<String, String>,
): ExerciseUi {
    val entity = ItemEntity(
        id = item.id, dayId = day.id, exerciseId = item.exerciseId ?: 0, name = item.name,
        nameFa = item.nameFa?.takeIf { it.isNotBlank() }, equipmentFa = item.equipmentFa,
        musclesFa = ApiJson.instance.encodeToString(ListSerializer(String.serializer()), item.primaryMusclesFa),
        imageUrlsJson = ApiJson.instance.encodeToString(ListSerializer(String.serializer()), item.images),
        instructionsFa = ApiJson.instance.encodeToString(ListSerializer(String.serializer()), item.instructionsFa),
        instructionsEn = ApiJson.instance.encodeToString(ListSerializer(String.serializer()), item.instructions),
        sets = item.sets ?: 0, reps = item.reps, restSeconds = item.restSeconds, weightKg = item.weightKg,
        setTimeSeconds = item.setTimeSeconds, notes = item.notes?.takeIf { it.isNotBlank() },
        orderIndex = item.orderIndex, isWarmup = item.isWarmup,
    )
    val logs = doneNumsForItem(doneByKey.keys, item.id).associate { setNumber ->
        val done = doneByKey[weekDoneKey(item.id, setNumber)]
        setNumber to SetLogEntity(
            itemId = item.id, setNumber = setNumber, date = "", done = true,
            weightKg = done?.weightKg, repsDone = done?.repsDone,
            dirty = false, programId = programId, dayIndex = day.dayIndex,
            exerciseId = item.exerciseId ?: 0, orderIndex = item.orderIndex,
        )
    }
    val url = item.images.firstOrNull()
    return ExerciseUi(
        item = entity,
        logs = logs,
        mediaKind = url?.let { weekEditorMediaKind(it) },
        localMediaPath = url?.let { mediaByUrl[it] },
        instructions = item.instructionsFa.ifEmpty { item.instructions }.joinToString("\n"),
    )
}

/** نوع رسانه از روی پسوند آدرس (مثل WorkoutViewModel.kindOf). */
private fun weekEditorMediaKind(url: String): String {
    val path = url.substringBefore('?').lowercase()
    return when {
        path.endsWith(".gif") -> "gif"
        path.endsWith(".mp4") || path.endsWith(".webm") || path.endsWith(".mov") -> "video"
        else -> "image"
    }
}

/** آنالیز بدن: آخرین آنالیز + تاریخچه، همه از کش آفلاین (مثل وب، زیرتب «آنالیز بدن») */
data class BodyAnalysisUi(
    val latest: BodyAnalysisDto? = null,
    val history: List<BodyAnalysisDto> = emptyList(),
    val fetchedAt: Long? = null,
    val loaded: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
class BodyAnalysisViewModel(private val c: AppContainer) : ViewModel() {
    val ui: StateFlow<BodyAnalysisUi> = combine(
        c.bodyAnalysis.observeLatest(),
        c.bodyAnalysis.observeHistory(),
    ) { l, h ->
        BodyAnalysisUi(
            latest = parseCached(l?.json, BodyAnalysisLatestResponse.serializer())?.analysis,
            history = parseCached(h?.json, BodyAnalysisHistoryResponse.serializer())?.history.orEmpty(),
            fetchedAt = l?.fetchedAt,
            loaded = l != null || h != null,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BodyAnalysisUi())

    /** آنالیز ورزشکارِ دیگر (مربی/مدیر) — زنده و بدون کش؛ وب latest را جداگانه نمی‌خواند (latest = history[0]) */
    private val athleteId = MutableStateFlow<Int?>(null)
    val athleteUi: StateFlow<BodyAnalysisUi?> = athleteId.flatMapLatest { id ->
        if (id == null) flowOf<BodyAnalysisUi?>(null)
        else flow {
            val history = try {
                val resp = c.network.api.getJson("api/body-analysis/history?athlete_id=$id")
                if (resp.isSuccessful) {
                    ApiJson.instance.decodeFromString(
                        BodyAnalysisHistoryResponse.serializer(), resp.body()?.string().orEmpty(),
                    ).history
                } else emptyList()
            } catch (e: Exception) {
                emptyList()
            }
            emit(BodyAnalysisUi(latest = history.firstOrNull(), history = history, loaded = true))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun loadAthlete(id: Int?) {
        athleteId.value = id
    }

    /** روندِ ۱۴ روزه‌ی آمادگیِ ورزشکارِ انتخاب‌شده (آنالیز ورزشکاران وب: #baReadinessTrend) */
    private val trendAthleteId = MutableStateFlow<Int?>(null)
    val athleteTrend: StateFlow<List<CheckinHistoryDayDto>> = trendAthleteId.flatMapLatest { id ->
        flow {
            emit(
                try {
                    val r = c.network.api.checkinHistory(14, id)
                    if (r.isSuccessful) r.body()?.days.orEmpty() else emptyList()
                } catch (e: Exception) {
                    emptyList()
                },
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun loadTrend(id: Int?) {
        trendAthleteId.value = id
    }

    /** ثبت آنالیز جدید؛ موفقیت = آنالیزِ محاسبه‌شده‌ی سرور */
    suspend fun calculate(req: ir.petropro.app.network.BodyAnalysisCalculateRequest) =
        c.bodyAnalysis.calculate(req)

    fun delete(id: Int) {
        viewModelScope.launch { c.bodyAnalysis.delete(id) }
    }

    fun refresh() {
        viewModelScope.launch { c.bodyAnalysis.refresh() }
    }
}

/** درخواست‌های برنامه: لیست از کش آفلاین؛ ارسال/بررسی/حذف آنلاین */
data class RequestsUi(
    val requests: List<ProgramRequestDto> = emptyList(),
    val fetchedAt: Long? = null,
    val loaded: Boolean = false,
)

class RequestsViewModel(private val c: AppContainer) : ViewModel() {
    val ui: StateFlow<RequestsUi> = c.readCache.observe(CacheKeys.REQUESTS).map { e ->
        RequestsUi(
            parseCached(e?.json, ProgramRequestsResponse.serializer())?.requests.orEmpty(),
            e?.fetchedAt,
            e != null,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RequestsUi())

    suspend fun submitProgram(req: ir.petropro.app.network.ProgramRequestCreateRequest): String? =
        c.requests.submitProgram(req)

    suspend fun submitDiet(req: ir.petropro.app.network.DietRequestCreateRequest): String? =
        c.requests.submitDiet(req)

    fun markReviewed(id: Int) {
        viewModelScope.launch { c.requests.markReviewed(id) }
    }

    fun delete(id: Int) {
        viewModelScope.launch { c.requests.delete(id) }
    }

    fun refresh() {
        viewModelScope.launch { c.requests.refresh() }
    }

    /** کاربر فعلی (از کش /api/me) — برای نمایش نام مربی و ارسال coach_id در درخواست. */
    val meUser: StateFlow<ir.petropro.app.network.UserDto?> =
        c.readCache.observe(CacheKeys.ME).map { e ->
            parseCached(e?.json, ir.petropro.app.network.MeResponse.serializer())?.user
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun refreshMe() {
        viewModelScope.launch { c.readCache.refreshOne(CacheKeys.ME) }
    }
}

/** درخواست‌های برنامه‌ی غذایی (مربی/مدیر): زنده از GET /api/diet-requests، بدون کش (مثل وب) */
class DietRequestsViewModel(private val c: AppContainer) : ViewModel() {
    val requests = MutableStateFlow<List<DietRequestDto>>(emptyList())
    val loading = MutableStateFlow(false)
    val error = MutableStateFlow<String?>(null)

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            loading.value = true
            c.requests.dietRequests()
                .onSuccess { requests.value = it }
                .onFailure { error.value = it.message }
            loading.value = false
        }
    }

    /** بستن درخواست بدون ساخت برنامه (وب: PUT reviewed + ‏«درخواست بسته شد») */
    fun markReviewed(id: Int, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val ok = c.requests.markDietReviewed(id)
            if (ok) refresh()
            onDone(ok)
        }
    }
}

data class DietUi(val plans: List<DietPlanDto> = emptyList(), val fetchedAt: Long? = null, val loaded: Boolean = false)

class DietViewModel(c: AppContainer) : ViewModel() {
    val ui: StateFlow<DietUi> = c.readCache.observe(CacheKeys.DIET_PLANS).map { e ->
        val plans = parseCached(e?.json, DietPlansResponse.serializer())?.plans.orEmpty()
        // برنامه‌ی فعال اول؛ بعد جدیدترها
        DietUi(plans.sortedWith(compareByDescending<DietPlanDto> { it.active }.thenByDescending { it.createdAt }), e?.fetchedAt, e != null)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DietUi())
}

data class RecommendationsUi(val data: RecommendationsResponse? = null, val fetchedAt: Long? = null)

class RecommendationsViewModel(private val c: AppContainer) : ViewModel() {
    val ui: StateFlow<RecommendationsUi> = c.readCache.observe(CacheKeys.RECOMMENDATIONS).map { e ->
        RecommendationsUi(parseCached(e?.json, RecommendationsResponse.serializer()), e?.fetchedAt)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RecommendationsUi())

    fun decide(item: RecItemDto, decision: String, modifiedValue: Double? = null) {
        viewModelScope.launch {
            c.recommendations.decide(item, decision, modifiedValue)
            c.scheduler.kickOutbox()
        }
    }
}

data class AiUi(val history: List<AiHistoryItem> = emptyList(), val enabled: Boolean = true)

class AiCoachViewModel(private val c: AppContainer) : ViewModel() {
    val ui: StateFlow<AiUi> = combine(c.readCache.observe(CacheKeys.AI_HISTORY), c.readCache.observe(CacheKeys.ME)) { h, me ->
        AiUi(
            history = parseCached(h?.json, AiHistoryResponse.serializer())?.history.orEmpty(),
            // تا وقتی وضعیت از سرور نیامده، فعال فرض می‌شود (سرور خودش در صورت غیرفعال‌بودن پیام می‌دهد)
            enabled = parseCached(me?.json, MeResponse.serializer())?.aiCoachEnabled ?: true,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AiUi())

    suspend fun ask(question: String) = c.aiCoach.ask(question).also {
        if (it is ir.petropro.app.data.Loaded.Data) c.readCache.refreshOne(CacheKeys.AI_HISTORY)
    }
}

// ---------------- نسخه‌ی ۰٫۱۳ ----------------

/** فهرست کاربران برای انتخاب ورزشکار (مربی/مدیر) */
class AthletesViewModel(private val c: AppContainer) : ViewModel() {
    val users: StateFlow<List<UserDto>> = MutableStateFlow<List<UserDto>>(emptyList())
    val loading = MutableStateFlow(false)
    val error = MutableStateFlow<String?>(null)

    /** ورزشکارِ انتخاب‌شده از «ورزشکاران من» برای باز شدن در «تمرین ورزشکاران» (مثل __setProgramsAthlete وب) */
    var programsAthleteId: Int? = null

    /** ورزشکارِ انتخاب‌شده از «مدیریت کاربران» برای باز شدن در «پیشرفت ورزشکاران» (سوابق حضور وب) */
    var progressAthleteId: Int? = null

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            loading.value = true
            c.athletesRepository.users()
                .onSuccess { (users as MutableStateFlow).value = it }
                .onFailure { error.value = it.message }
            loading.value = false
        }
    }
}

/** صفحه‌ی «ورزشکاران من» (مربی/مدیر): لینک دعوت + فهرست ورزشکاران + حذف/ساخت/ویرایش/ثبت حضور */
class AthletesScreenViewModel(private val c: AppContainer) : ViewModel() {
    val users = MutableStateFlow<List<UserDto>>(emptyList())
    val invite = MutableStateFlow<InviteLinkResponse?>(null)
    val loading = MutableStateFlow(false)
    val error = MutableStateFlow<String?>(null)
    /** پیام موفقیت برای Toast (یک‌بار مصرف) */
    val notice = MutableStateFlow<String?>(null)
    /** کاربر جاری (برای دیالوگ «اشتراک‌های پنل») — از کش /api/me */
    val meUser = MutableStateFlow<UserDto?>(null)

    init {
        viewModelScope.launch {
            c.readCache.observe(CacheKeys.ME).collect { cached ->
                meUser.value = parseCached(cached?.json, MeResponse.serializer())?.user
            }
        }
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            loading.value = true
            error.value = null
            c.athletesRepository.athletes()
                .onSuccess { users.value = it }
                .onFailure { error.value = it.message }
            // لینک دعوت اگر نرسید کارت پنهان می‌شود (مثل وب که باکس را حذف می‌کند).
            c.athletesRepository.inviteLink()
                .onSuccess { invite.value = it }
            loading.value = false
        }
    }

    fun deleteUser(id: Int) {
        viewModelScope.launch {
            c.athletesRepository.deleteUser(id)
                .onSuccess { notice.value = "حذف شد"; refresh() }
                .onFailure { error.value = it.message }
        }
    }

    fun saveUser(id: Int?, body: UserUpsertRequest) {
        viewModelScope.launch {
            c.athletesRepository.saveUser(id, body)
                .onSuccess { notice.value = if (id == null) "ایجاد شد" else "ذخیره شد"; refresh() }
                .onFailure { error.value = it.message }
        }
    }

    fun quickCheckin(id: Int) {
        viewModelScope.launch {
            c.athletesRepository.quickCheckin(id)
                .onSuccess { notice.value = "حضور ثبت شد"; refresh() }
                .onFailure { error.value = it.message }
        }
    }

    fun consumeNotice() {
        notice.value = null
    }

    fun consumeError() {
        error.value = null
    }
}

/** صفحه‌ی «مدیریت کاربران» (مدیر) — RENDERERS.users وب (app_js.js:3895): فیلتر نقش،
 *  فهرست همه‌ی کاربران، مربیان برای مودال، حذف/ساخت/ویرایش/ثبت حضور + تاریخچه جلسات. */
class UsersScreenViewModel(private val c: AppContainer) : ViewModel() {
    val users = MutableStateFlow<List<UserDto>>(emptyList())
    val coaches = MutableStateFlow<List<CoachDto>>(emptyList())
    /** مدیران (sub_admin) — برای فیلد «مدیرِ این مربی» در مودال کاربر (فقط مدیرکل می‌بیند). */
    val managers = MutableStateFlow<List<CoachDto>>(emptyList())
    val loading = MutableStateFlow(false)
    val error = MutableStateFlow<String?>(null)
    /** پیام موفقیت برای Toast (یک‌بار مصرف) */
    val notice = MutableStateFlow<String?>(null)
    /** کاربر جاری (برای دیالوگ «اشتراک‌های پنل») — از کش /api/me */
    val meUser = MutableStateFlow<UserDto?>(null)

    /** فیلتر نقش وب (select#roleFilter): null = همه نقش‌ها. */
    var roleFilter: String? = null
        private set

    init {
        viewModelScope.launch {
            c.readCache.observe(CacheKeys.ME).collect { cached ->
                meUser.value = parseCached(cached?.json, MeResponse.serializer())?.user
            }
        }
        refresh()
    }

    fun refresh(role: String? = roleFilter) {
        roleFilter = role
        viewModelScope.launch {
            loading.value = true
            error.value = null
            c.athletesRepository.allUsers(role)
                .onSuccess { users.value = it }
                .onFailure { error.value = it.message }
            c.athletesRepository.coaches()
                .onSuccess { coaches.value = it }
            c.athletesRepository.managers()
                .onSuccess { managers.value = it }
            loading.value = false
        }
    }

    fun deleteUser(id: Int) {
        viewModelScope.launch {
            c.athletesRepository.deleteUser(id)
                .onSuccess { notice.value = "حذف شد"; refresh() }
                .onFailure { error.value = it.message }
        }
    }

    fun saveUser(id: Int?, body: UserUpsertRequest) {
        viewModelScope.launch {
            c.athletesRepository.saveUser(id, body)
                .onSuccess { notice.value = if (id == null) "ایجاد شد" else "ذخیره شد"; refresh() }
                .onFailure { error.value = it.message }
        }
    }

    fun quickCheckin(id: Int) {
        viewModelScope.launch {
            c.athletesRepository.quickCheckin(id)
                .onSuccess { notice.value = "حضور ثبت شد"; refresh() }
                .onFailure { error.value = it.message }
        }
    }

    fun consumeNotice() { notice.value = null }
    fun consumeError() { error.value = null }
}

/** صفحه‌ی «یادگیریِ داده‌محور» (مدیر) — RENDERERS.learning وب (app_js.js:1803). */
class LearningScreenViewModel(private val c: AppContainer) : ViewModel() {
    val insights = MutableStateFlow<LearningInsightsDto?>(null)
    val loading = MutableStateFlow(false)
    val error = MutableStateFlow<String?>(null)
    /** پیام موفقیت برای Toast (یک‌بار مصرف) */
    val notice = MutableStateFlow<String?>(null)
    /** تاریخچه‌ی تغییرات Configuration (با اولین بازشدنِ بخش تاریخچه بارگذاری می‌شود) */
    val history = MutableStateFlow<List<LearningHistoryRowDto>>(emptyList())
    val historyLoading = MutableStateFlow(false)
    val historyLoaded = MutableStateFlow(false)

    init { refresh() }

    fun refresh() {
        viewModelScope.launch {
            loading.value = true
            error.value = null
            c.learningRepository.insights()
                .onSuccess { insights.value = it }
                .onFailure { error.value = it.message }
            loading.value = false
        }
    }

    /** اعمال مقدار (دستی یا پیشنهاد) — POST /api/learning/apply وب */
    fun apply(value: Double, reason: String) {
        viewModelScope.launch {
            val sampleSize = insights.value?.weightIncrement?.sampleSize
            c.learningRepository.apply(value, reason, sampleSize)
                .onSuccess { newValue ->
                    notice.value = "اعمال شد ✅ (مقدارِ جدید: ${formatKg(newValue)} kg)"
                    refresh()
                }
                .onFailure { error.value = it.message }
        }
    }

    /** بازگشت به پیش‌فرض — POST /api/learning/reset وب */
    fun reset() {
        viewModelScope.launch {
            c.learningRepository.reset()
                .onSuccess { defaultValue ->
                    notice.value = "به پیش‌فرض برگشت (${formatKg(defaultValue)} kg)"
                    refresh()
                }
                .onFailure { error.value = it.message }
        }
    }

    fun loadHistory() {
        if (historyLoaded.value) return
        historyLoaded.value = true
        viewModelScope.launch {
            historyLoading.value = true
            c.learningRepository.configHistory()
                .onSuccess { history.value = it }
                .onFailure { error.value = it.message }
            historyLoading.value = false
        }
    }

    fun consumeNotice() { notice.value = null }
    fun consumeError() { error.value = null }
}

/** صفحه‌ی «بازرسیِ AI Coach» (مدیر) — RENDERERS.ai_audit وب (app_js.js:1666). */
class AiAuditScreenViewModel(private val c: AppContainer) : ViewModel() {
    val items = MutableStateFlow<List<AiAuditItemDto>>(emptyList())
    val loading = MutableStateFlow(false)
    val error = MutableStateFlow<String?>(null)

    init { refresh() }

    fun refresh() {
        viewModelScope.launch {
            loading.value = true
            error.value = null
            c.aiAuditRepository.audit()
                .onSuccess { items.value = it }
                .onFailure { error.value = it.message }
            loading.value = false
        }
    }

    fun consumeError() { error.value = null }
}

/**
 * مودال‌های اشتراک — «تمدید اشتراک پنل» (openPanelPlansModal وب، app_js.js:336) و
 * «تاریخچه جلسات» (openCheckinHistoryModal وب، app_js.js:4202). هر دو مودال از
 * چند صفحه باز می‌شوند (داشبورد، ورزشکاران من، مدیریت کاربران، ثبت حضور)، پس
 * وضعیتشان اینجا مشترک است؛ تاریخچه‌ی جلسات کشِ آفلاین ندارد و هر بار زنده
 * گرفته می‌شود (مثل وب که GET /api/users/{id}/checkins را صدا می‌زند).
 */
class SubscriptionViewModel(private val c: AppContainer) : ViewModel() {
    /** طرح‌های اشتراک پنل + حالت نقش سرور (admin / coach / athlete) */
    val plans = MutableStateFlow<List<ir.petropro.app.network.PanelPlanDto>>(emptyList())
    val plansMode = MutableStateFlow("athlete")
    val plansLoading = MutableStateFlow(false)
    val error = MutableStateFlow<String?>(null)
    /** پیام موفقیت برای Toast (یک‌بار مصرف) */
    val notice = MutableStateFlow<String?>(null)
    /** تاریخچه‌ی جلسات کاربرِ در حال نمایش + کاربرِ صاحبِ رینگ‌های بالای مودال */
    val history = MutableStateFlow<List<UserCheckinRowDto>>(emptyList())
    val historyLoading = MutableStateFlow(false)
    val historyUser = MutableStateFlow<UserDto?>(null)
    /** وقتی مدیر جلسه‌ای را حذف/ویرایش می‌کند یا حضور ثبت می‌شود، صفحه‌ی صدازننده باید فهرستش را تازه کند (onChange وب) */
    val historyChanged = MutableStateFlow(false)
    private var historyUid: Int? = null

    /** گزارش خطای اعتبارسنجیِ سمت کاربر (مثل Toastهای saveRow وب) */
    fun reportError(message: String) { error.value = message }

    /** فهرست طرح‌ها؛ مثل وب، /api/me هم بی‌صدا تازه می‌شود تا بلوک وضعیت روزِ باقی‌مانده تازه باشد */
    fun loadPlans() {
        viewModelScope.launch {
            plansLoading.value = true
            error.value = null
            c.panelPlansRepository.list()
                .onSuccess { plans.value = it.plans; plansMode.value = it.mode }
                .onFailure { error.value = it.message }
            plansLoading.value = false
            c.readCache.refreshOne(CacheKeys.ME)
        }
    }

    /** ساخت/ویرایش طرح (مدیر) — POST/PUT /api/panel-plans وب؛ بعدش فهرست تازه می‌شود (reload وب) */
    fun savePlan(id: Int?, req: ir.petropro.app.network.PanelPlanUpsertRequest) {
        viewModelScope.launch {
            (if (id == null) c.panelPlansRepository.create(req) else c.panelPlansRepository.update(id, req))
                .onSuccess { notice.value = "ذخیره شد"; loadPlans() }
                .onFailure { error.value = it.message }
        }
    }

    /** حذف طرح (مدیر) — DELETE /api/panel-plans/{id} وب */
    fun deletePlan(id: Int) {
        viewModelScope.launch {
            c.panelPlansRepository.delete(id)
                .onSuccess { notice.value = "حذف شد"; loadPlans() }
                .onFailure { error.value = it.message }
        }
    }

    /** مبلغ مربی برای یک طرح — PUT /api/panel-plans/{id}/price وب (درصد یا مبلغ دستی) */
    fun saveCoachPrice(id: Int, percent: String?, price: Long?) {
        viewModelScope.launch {
            c.panelPlansRepository.setPrice(id, percent, price)
                .onSuccess { notice.value = "ذخیره شد"; loadPlans() }
                .onFailure { error.value = it.message }
        }
    }

    /** بازگشت مبلغ مربی به پایه — PUT …/price با {price: null} وب */
    fun resetCoachPrice(id: Int) {
        viewModelScope.launch {
            c.panelPlansRepository.setPrice(id, null, null)
                .onSuccess { notice.value = "به مبلغِ پایه برگشت"; loadPlans() }
                .onFailure { error.value = it.message }
        }
    }

    /** تاریخچه‌ی جلسات یک کاربر — GET /api/users/{id}/checkins وب */
    fun loadHistory(uid: Int, membershipUser: UserDto?) {
        historyUid = uid
        historyUser.value = membershipUser
        historyChanged.value = false
        viewModelScope.launch {
            historyLoading.value = true
            history.value = emptyList()
            c.athletesRepository.userCheckins(uid)
                .onSuccess { history.value = it }
                .onFailure { error.value = it.message }
            historyLoading.value = false
        }
    }

    /** ویرایش تاریخ/ساعت یک جلسه (مدیر) — PUT …/checkins/{cid} وب */
    fun updateCheckin(cid: Int, parts: ir.petropro.app.core.JalaliDateTimeParts) {
        val uid = historyUid ?: return
        viewModelScope.launch {
            c.athletesRepository.updateCheckin(uid, cid, ir.petropro.app.core.jalaliPartsToUtcString(parts))
                .onSuccess { notice.value = "تاریخ/ساعتِ جلسه ذخیره شد"; historyChanged.value = true; loadHistory(uid, historyUser.value) }
                .onFailure { error.value = it.message }
        }
    }

    /** حذف یک جلسه (مدیر) — DELETE …/checkins/{cid} وب؛ کاربر تازه رینگ‌ها را به‌روز می‌کند */
    fun deleteCheckin(cid: Int) {
        val uid = historyUid ?: return
        viewModelScope.launch {
            c.athletesRepository.deleteCheckin(uid, cid)
                .onSuccess { updatedUser ->
                    notice.value = "جلسه حذف شد"
                    historyChanged.value = true
                    if (updatedUser != null) historyUser.value = updatedUser
                    loadHistory(uid, historyUser.value)
                }
                .onFailure { error.value = it.message }
        }
    }

    /** ثبت حضور خودِ ورزشکار از داخل مودال تاریخچه — POST /api/users/{uid}/checkin وب */
    fun selfCheckin(uid: Int) {
        viewModelScope.launch {
            c.athletesRepository.quickCheckinWithUser(uid)
                .onSuccess { updatedUser ->
                    notice.value = "حضور ثبت شد"
                    historyChanged.value = true
                    if (updatedUser != null) historyUser.value = updatedUser
                    loadHistory(uid, historyUser.value)
                    c.readCache.refreshOne(CacheKeys.ME)
                }
                .onFailure { error.value = it.message }
        }
    }

    /** صفحه‌ی صدازننده بعد از بستن مودال تاریخچه، تغییر را مصرف می‌کند و فهرستش را تازه می‌کند */
    fun consumeHistoryChanged(): Boolean {
        val changed = historyChanged.value
        historyChanged.value = false
        return changed
    }

    fun consumeNotice() { notice.value = null }
    fun consumeError() { error.value = null }
}

/** صفحه‌ی «دستیارِ هوشمندِ مربی» (مربی/مدیر) — RENDERERS.ai_coach_assistant وب (app_js.js:1609). */
class CoachAssistantViewModel(private val c: AppContainer) : ViewModel() {
    val history = MutableStateFlow<List<AiHistoryItem>>(emptyList())
    val loading = MutableStateFlow(false)
    val error = MutableStateFlow<String?>(null)

    /** تا وقتی وضعیت از سرور نیامده، فعال فرض می‌شود (سرور خودش در صورت غیرفعال‌بودن پیام می‌دهد) */
    val enabled: StateFlow<Boolean> = c.readCache.observe(CacheKeys.ME).map { me ->
        parseCached(me?.json, MeResponse.serializer())?.aiCoachEnabled ?: true
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    init { refresh() }

    fun refresh() {
        viewModelScope.launch {
            loading.value = true
            error.value = null
            c.coachAssistantRepository.history()
                .onSuccess { history.value = it }
                .onFailure { error.value = it.message }
            loading.value = false
        }
    }

    /** پرسش تازه؛ پاسخِ موفق به انتهای تاریخچه اضافه می‌شود (مثل جایگزینی حبابِ در حالِ انتظار در وب). */
    suspend fun ask(question: String): ir.petropro.app.data.Loaded<String> {
        val result = c.coachAssistantRepository.ask(question)
        if (result is ir.petropro.app.data.Loaded.Data) {
            history.value = coachAssistantAppendAnswer(history.value, question.trim(), result.value)
        }
        return result
    }

    fun consumeError() { error.value = null }
}

/** صفحه‌ی «ثبت حضور» مربی/مدیر: فهرست ورزشکاران + جستجو + ثبت حضور سریع (تاریخچه در SubscriptionViewModel است) */
class CoachCheckinViewModel(private val c: AppContainer) : ViewModel() {
    val users = MutableStateFlow<List<UserDto>>(emptyList())
    val loading = MutableStateFlow(false)
    val error = MutableStateFlow<String?>(null)
    val notice = MutableStateFlow<String?>(null)

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            loading.value = true
            error.value = null
            c.athletesRepository.checkinUsers()
                .onSuccess { users.value = it }
                .onFailure { error.value = it.message }
            loading.value = false
        }
    }

    fun quickCheckin(id: Int) {
        viewModelScope.launch {
            c.athletesRepository.quickCheckin(id)
                .onSuccess { notice.value = "حضور ثبت شد"; refresh() }
                .onFailure { error.value = it.message }
        }
    }

    fun consumeNotice() {
        notice.value = null
    }

    fun consumeError() {
        error.value = null
    }
}

/** فهرست برنامه‌های تمرینی یک ورزشکار (مربی/مدیر) + حذف */
class ProgramsViewModel(private val c: AppContainer) : ViewModel() {
    val programs = MutableStateFlow<List<ProgramDto>>(emptyList())
    /** درصدِ تکمیلِ هر برنامه از GET /api/progress (programs_progress وب) */
    val pctByProgram = MutableStateFlow<Map<Int, Int>>(emptyMap())
    val loading = MutableStateFlow(false)
    val error = MutableStateFlow<String?>(null)
    private var athleteId: Int? = null

    fun loadAthlete(id: Int) {
        athleteId = id
        refresh()
    }

    fun refresh() {
        val id = athleteId ?: return
        viewModelScope.launch {
            loading.value = true
            try {
                val resp = c.network.api.programs(id)
                if (resp.isSuccessful) programs.value = resp.body()?.programs.orEmpty()
                else error.value = ApiErrors.message(resp) ?: "دریافت برنامه‌ها انجام نشد"
            } catch (e: Exception) {
                error.value = "بدون اینترنت نمی‌توان برنامه‌ها را گرفت"
            }
            loading.value = false
            // درصدِ تکمیلِ برنامه‌ها (مثل loadProgramsFor وب)؛ خطا بی‌صدا رد می‌شود
            try {
                val resp = c.network.api.getJson("api/progress?athlete_id=$id")
                if (resp.isSuccessful) {
                    val pr = ApiJson.instance.decodeFromString(
                        ProgressResponse.serializer(), resp.body()?.string().orEmpty(),
                    )
                    pctByProgram.value = ir.petropro.app.core.programPctMap(pr.programsProgress)
                }
            } catch (e: Exception) {
                // درصدها ۰ می‌مانند
            }
        }
    }

    fun delete(id: Int) {
        viewModelScope.launch {
            c.programRepository.delete(id)?.let { error.value = it } ?: refresh()
        }
    }
}

/** ذخیره‌سازی برنامه‌ی تمرینی از سازنده */
class ProgramBuilderViewModel(private val c: AppContainer) : ViewModel() {
    suspend fun save(req: ProgramSaveRequest, existingId: Int?) = c.programRepository.save(req, existingId)
}

/** سازنده‌ی برنامه‌ی غذایی: بانک غذا + ذخیره/کپی/حذف */
class DietBuilderViewModel(private val c: AppContainer) : ViewModel() {
    val foods: StateFlow<List<FoodDto>> = c.dietRepository.observeFoods()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch { c.dietRepository.refreshFoods() }
    }

    suspend fun save(planId: Int?, req: DietPlanSaveRequest) = c.dietRepository.save(planId, req)
    suspend fun duplicate(planId: Int, title: String?, copyMeals: Boolean) =
        c.dietRepository.duplicate(planId, title, copyMeals)
    suspend fun delete(planId: Int) = c.dietRepository.delete(planId)
    suspend fun searchFoods(query: String) = c.dietRepository.searchFoods(query)
    suspend fun createFood(req: ir.petropro.app.network.CreateFoodRequest) = c.dietRepository.createFood(req)
    suspend fun deleteFood(id: Int) = c.dietRepository.deleteFood(id)
}

/** پیشنهاد برنامه از آنالیز بدن / حرکات اصلاحی + اعمال پیش‌نویس */
class SuggestViewModel(private val c: AppContainer) : ViewModel() {
    suspend fun suggest(athleteId: Int?, kind: String, corrective: Boolean) =
        c.suggestRepository.suggest(athleteId, kind, corrective)

    /** اعمال پیش‌نویس تمرینی با همان POST /api/programs معمول (rest روز فرستاده نمی‌شود) */
    suspend fun applyTraining(athleteId: Int, draft: SuggestTrainingDto): Result<ProgramDto> {
        val req = ProgramSaveRequest(
            athleteId = athleteId,
            title = draft.title,
            notes = draft.notes,
            days = draft.days.map { day ->
                ProgramSaveDayRequest(
                    dayName = day.dayName,
                    items = day.items.map { item ->
                        ProgramSaveItemRequest(
                            exerciseId = item.exerciseId,
                            sets = item.sets,
                            reps = item.reps,
                            restSeconds = item.restSeconds,
                            weightKg = item.weightKg,
                            setTimeSeconds = item.setTimeSeconds,
                            isWarmup = item.isWarmup,
                        )
                    },
                )
            },
        )
        return c.programRepository.save(req, null)
    }

    /** اعمال پیش‌نویس غذایی با همان POST /api/diet-plans معمول (فقط food_id + مقدار) */
    suspend fun applyDiet(athleteId: Int, draft: SuggestDietDto): Result<ir.petropro.app.network.DietPlanDto> {
        val req = DietPlanSaveRequest(
            athleteId = athleteId,
            title = draft.title,
            goal = draft.goal,
            notes = draft.notes,
            targetCalories = draft.targetCalories,
            targetProtein = draft.targetProtein,
            targetCarbs = draft.targetCarbs,
            targetFat = draft.targetFat,
            meals = draft.meals.map { meal ->
                DietMealSaveRequest(
                    mealName = meal.mealName,
                    items = meal.items.map { DietItemSaveRequest(it.foodId, it.amountG) },
                )
            },
        )
        return c.dietRepository.save(null, req)
    }

    suspend fun correctiveConfig() = c.suggestRepository.correctiveConfig()
    suspend fun picksLatest(athleteId: Int?) = c.suggestRepository.picksLatest(athleteId)
    suspend fun savePicks(req: CorrectivePicksRequest) = c.suggestRepository.savePicks(req)
}

/** نمره‌ی آمادگی امروز + روند ۱۴ روزه (برای صفحه‌ی آمادگی) */
class ReadinessViewModel(private val c: AppContainer) : ViewModel() {
    val today = MutableStateFlow<CheckinTodayResponse?>(null)
    val history = MutableStateFlow<List<CheckinHistoryDayDto>>(emptyList())
    val deload = MutableStateFlow<DeloadDto?>(null)

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            try {
                val r = c.network.api.checkinToday()
                if (r.isSuccessful) today.value = r.body()
            } catch (e: Exception) {
                // آفلاین: حلقه خالی می‌ماند
            }
            try {
                val h = c.network.api.checkinHistory(14)
                if (h.isSuccessful) history.value = h.body()?.days.orEmpty()
            } catch (e: Exception) {
                // آفلاین: روند خالی می‌ماند
            }
            try {
                val d = c.network.api.deloadSignal()
                if (d.isSuccessful) deload.value = d.body()?.deload
            } catch (e: Exception) {
                // آفلاین: بنر Deload نشان داده نمی‌شود
            }
        }
    }
}

/** شمارنده‌ی لیوان آب امروز (فقط محلی؛ مثل وب) */
class WaterViewModel(private val c: AppContainer) : ViewModel() {
    val count = MutableStateFlow(c.waterRepository.count(c.sessionStore.ownerUserId))

    fun increment() {
        count.value = c.waterRepository.increment(c.sessionStore.ownerUserId)
    }
}

/** صفحه‌ی «تنظیمات» مدیر — RENDERERS.settings وب (app_js.js:2308). */
class AdminSettingsViewModel(private val c: AppContainer) : ViewModel() {
    val branding = MutableStateFlow<SettingsBrandingResponse?>(null)
    val aiKey = MutableStateFlow<SettingsAiKeyResponse?>(null)
    val athletes = MutableStateFlow<List<SettingsAthleteDto>>(emptyList())
    val categories = MutableStateFlow<List<SettingsResetCategoryDto>>(emptyList())
    val loading = MutableStateFlow(false)
    val error = MutableStateFlow<String?>(null)
    /** پیام موفقیت برای Toast (یک‌بار مصرف) */
    val notice = MutableStateFlow<String?>(null)
    /** فایل لوگوی انتخاب‌شده (هنوز ذخیره نشده) برای پیش‌نمایش و آپلود */
    val logoFileBytes = MutableStateFlow<ByteArray?>(null)
    val logoFileName = MutableStateFlow<String?>(null)
    val logoFileMime = MutableStateFlow<String?>(null)
    /** دامنه‌ی پاکسازی وب: همه یا کاربران مشخص + دسته‌های انتخاب‌شده */
    val resetScope = MutableStateFlow("all")
    val selectedAthleteIds = MutableStateFlow<Set<Int>>(emptySet())
    val checkedCategories = MutableStateFlow<Set<String>>(emptySet())
    val countsLoading = MutableStateFlow(false)
    /** پس از «خروج آنیِ همه‌ی کاربران»: نشست خودِ مدیر هم باطل شده و باید دوباره وارد شود */
    val loggedOut = MutableStateFlow(false)

    init { refresh() }

    fun refresh() {
        viewModelScope.launch {
            loading.value = true
            error.value = null
            c.settingsRepository.loadAll()
                .onSuccess { bundle ->
                    branding.value = bundle.branding
                    aiKey.value = bundle.aiKey
                    athletes.value = bundle.athletes
                    categories.value = bundle.categories
                    // لوگوی فعلی را برای پیش‌نمایش دانلود کن (مثل هدر؛ AssetImage از کش می‌خواند).
                    bundle.branding.logoUrl?.takeIf { it.isNotBlank() }?.let { c.mediaCache.downloadAssetNow(it) }
                }
                .onFailure { error.value = it.message }
            loading.value = false
        }
    }

    fun setLogoFile(bytes: ByteArray, name: String, mime: String?) {
        logoFileBytes.value = bytes
        logoFileName.value = name
        logoFileMime.value = mime
    }

    /** ذخیره‌ی نام/لوگو — POST multipart /api/settings/branding وب */
    fun saveBranding(nameFa: String, nameEn: String, removeLogo: Boolean = false) {
        viewModelScope.launch {
            c.settingsRepository.saveBranding(
                nameFa, nameEn,
                if (removeLogo) null else logoFileBytes.value,
                if (removeLogo) null else logoFileName.value,
                if (removeLogo) null else logoFileMime.value,
                removeLogo,
            )
                .onSuccess {
                    branding.value = it
                    logoFileBytes.value = null
                    logoFileName.value = null
                    logoFileMime.value = null
                    notice.value = "تنظیمات ذخیره شد — برای اعمال کامل روی آیکن/میان‌بر، صفحه را رفرش کنید"
                    // نام/لوگوی تازه را در هدر هم اعمال کن.
                    c.branding.refresh()
                }
                .onFailure { error.value = it.message }
        }
    }

    /** روشن/خاموش‌کردن AI Coach — POST /api/settings/ai-toggle وب */
    fun toggleAi(enabled: Boolean) {
        // وب تا پاسخ سرور تاگل را غیرفعال می‌کند؛ اینجا خوش‌بینانه به‌روز می‌شود و در خطا برمی‌گردد.
        val previous = aiKey.value
        aiKey.value = previous?.copy(enabled = enabled)
        viewModelScope.launch {
            c.settingsRepository.toggleAi(enabled)
                .onSuccess {
                    notice.value = if (enabled) "AI Coach فعال شد" else "AI Coach غیرفعال و مخفی شد"
                    refresh()
                }
                .onFailure {
                    aiKey.value = previous
                    error.value = it.message
                }
        }
    }

    /** ذخیره‌ی کلید DeepSeek — POST /api/settings/ai-key وب */
    fun saveAiKey(key: String) {
        if (key.isBlank()) {
            error.value = "کلید را وارد کن"
            return
        }
        viewModelScope.launch {
            c.settingsRepository.saveAiKey(key)
                .onSuccess {
                    notice.value = "کلید ذخیره شد"
                    refresh()
                }
                .onFailure { error.value = it.message }
        }
    }

    /** حذف کلید ذخیره‌شده — POST /api/settings/ai-key با api_key خالی (وب) */
    fun clearAiKey() {
        viewModelScope.launch {
            c.settingsRepository.saveAiKey("")
                .onSuccess {
                    notice.value = "کلید حذف شد"
                    refresh()
                }
                .onFailure { error.value = it.message }
        }
    }

    /**
     * خروج آنیِ همه‌ی کاربران — POST /api/settings/force-logout-all وب؛ وب بعدش صفحه را
     * رفرش می‌کند (location.reload) و همه باید دوباره وارد شوند. در موبایل توکنِ خودِ
     * مدیر هم باطل شده، پس داده‌ی محلی پاک و به صفحه‌ی ورود برمی‌گردیم (loggedOut).
     */
    fun forceLogoutAll() {
        viewModelScope.launch {
            c.settingsRepository.forceLogoutAll()
                .onSuccess {
                    c.authRepository.logoutAndWipe()
                    loggedOut.value = true
                }
                .onFailure { error.value = it.message }
        }
    }

    /** تعداد دسته‌های پاکسازی با فیلتر ورزشکاران انتخاب‌شده — GET /api/settings/reset-options وب */
    fun refreshCounts() {
        viewModelScope.launch {
            countsLoading.value = true
            val ids = if (resetScope.value == "selected") selectedAthleteIds.value.toList() else emptyList()
            c.settingsRepository.resetOptions(ids)
                .onSuccess { categories.value = it }
                .onFailure { error.value = it.message }
            countsLoading.value = false
        }
    }

    fun setResetScope(scope: String) {
        resetScope.value = scope
        refreshCounts()
    }

    fun toggleAthlete(id: Int, checked: Boolean) {
        selectedAthleteIds.value = if (checked) {
            selectedAthleteIds.value + id
        } else {
            selectedAthleteIds.value - id
        }
        if (resetScope.value == "selected") refreshCounts()
    }

    fun selectAllAthletes(select: Boolean) {
        selectedAthleteIds.value = if (select) athletes.value.map { it.id }.toSet() else emptySet()
        if (resetScope.value == "selected") refreshCounts()
    }

    fun toggleCategory(key: String, checked: Boolean) {
        checkedCategories.value = if (checked) {
            checkedCategories.value + key
        } else {
            checkedCategories.value - key
        }
    }

    /** پاکسازی سوابق — POST /api/settings/reset-data وب (اعتبارسنجی‌ها عین وب) */
    fun resetData() {
        if (checkedCategories.value.isEmpty()) {
            error.value = "حداقل یک مورد را برای پاکسازی انتخاب کنید"
            return
        }
        if (resetScope.value == "selected" && selectedAthleteIds.value.isEmpty()) {
            error.value = "حداقل یک ورزشکار را انتخاب کنید"
            return
        }
        viewModelScope.launch {
            c.settingsRepository.resetData(
                checkedCategories.value.toList(),
                resetScope.value,
                if (resetScope.value == "selected") selectedAthleteIds.value.toList() else emptyList(),
            )
                .onSuccess {
                    notice.value = "پاکسازی با موفقیت انجام شد"
                    checkedCategories.value = emptySet()
                    refresh()
                }
                .onFailure { error.value = it.message }
        }
    }

    fun consumeNotice() { notice.value = null }
    fun consumeError() { error.value = null }
}
