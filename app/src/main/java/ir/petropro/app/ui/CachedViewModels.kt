package ir.petropro.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ir.petropro.app.core.AppContainer
import ir.petropro.app.data.CacheKeys
import ir.petropro.app.network.ApiJson
import ir.petropro.app.network.AiHistoryItem
import ir.petropro.app.network.AiHistoryResponse
import ir.petropro.app.network.DietPlanDto
import ir.petropro.app.network.DietPlansResponse
import ir.petropro.app.network.MeResponse
import ir.petropro.app.network.MusclesResponse
import ir.petropro.app.network.RecItemDto
import ir.petropro.app.network.RecommendationsResponse
import ir.petropro.app.network.ProgressResponse
import ir.petropro.app.network.WeekDto
import ir.petropro.app.network.WeeksResponse
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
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
    /** زمان آخرین دریافت موفق (میلی‌ثانیه)؛ null یعنی هنوز هیچ‌چیز دریافت نشده */
    val fetchedAt: Long? = null,
)

class ProgressViewModel(c: AppContainer) : ViewModel() {
    val ui: StateFlow<ProgressUi> = combine(
        c.readCache.observe(CacheKeys.PROGRESS),
        c.readCache.observe(CacheKeys.WEEKS),
        c.readCache.observe(CacheKeys.MUSCLES_7),
    ) { p, w, m ->
        ProgressUi(
            progress = parseCached(p?.json, ProgressResponse.serializer()),
            weeks = parseCached(w?.json, WeeksResponse.serializer())?.weeks.orEmpty().sortedBy { it.weekNumber },
            muscles = parseCached(m?.json, MusclesResponse.serializer()),
            fetchedAt = p?.fetchedAt,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProgressUi())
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
