package ir.petropro.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ir.petropro.app.core.AppContainer
import ir.petropro.app.data.CacheKeys
import ir.petropro.app.network.ApiErrors
import ir.petropro.app.network.ApiJson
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
import ir.petropro.app.network.FoodDto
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
import ir.petropro.app.network.UserDto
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

/** فهرست برنامه‌های تمرینی یک ورزشکار (مربی/مدیر) + حذف */
class ProgramsViewModel(private val c: AppContainer) : ViewModel() {
    val programs = MutableStateFlow<List<ProgramDto>>(emptyList())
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
