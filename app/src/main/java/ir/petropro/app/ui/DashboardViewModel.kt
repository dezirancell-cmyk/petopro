package ir.petropro.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ir.petropro.app.core.AppContainer
import ir.petropro.app.core.TimeUtils
import ir.petropro.app.data.CacheKeys
import ir.petropro.app.network.DashboardResponse
import ir.petropro.app.network.DashboardStatsDto
import ir.petropro.app.network.MeResponse
import ir.petropro.app.network.ProgressResponse
import ir.petropro.app.network.ReadinessDto
import ir.petropro.app.network.UserDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * آمار داشبورد؛ منبع اصلی GET /api/dashboard وب است (کش آفلاین) و در نبود آن،
 * داده‌ی محلی/کش‌های دیگر جایگزین می‌شود تا بدون اینترنت هم داشبورد خالی نماند.
 * نمره‌ی آمادگی امروز با یک فراخوانی زنده‌ی /api/checkin/today گرفته می‌شود
 * (محاسبه‌ی نمره سمت سرور است و در کش ذخیره نمی‌شود).
 */
data class DashboardUi(
    val user: UserDto? = null,
    val stats: DashboardStatsDto? = null,
    val sessionsDone: Int? = null,
    val programsCount: Int = 0,
    val checkinToday: Boolean = false,
    val readiness: ReadinessDto? = null,
    val aiCoachEnabled: Boolean = true,
)

class DashboardViewModel(c: AppContainer) : ViewModel() {
    private val readinessFlow = MutableStateFlow<ReadinessDto?>(null)

    val ui: StateFlow<DashboardUi> = combine(
        combine(
            c.readCache.observe(CacheKeys.ME),
            c.readCache.observe(CacheKeys.PROGRESS),
            c.readCache.observe(CacheKeys.DASHBOARD),
        ) { me, progress, dash -> Triple(me, progress, dash) },
        combine(
            c.programRepository.observePrograms(),
            c.checkinRepository.observeToday(),
            readinessFlow.asStateFlow(),
        ) { programs, checkin, readiness -> Triple(programs, checkin, readiness) },
    ) { (me, progress, dash), (programs, checkin, readiness) ->
        val meResp = parseCached(me?.json, MeResponse.serializer())
        DashboardUi(
            user = meResp?.user,
            stats = parseCached(dash?.json, DashboardResponse.serializer())?.stats,
            sessionsDone = parseCached(progress?.json, ProgressResponse.serializer())?.totalDone,
            programsCount = programs.size,
            checkinToday = checkin != null && checkin.date == TimeUtils.todayTehran(),
            readiness = readiness,
            aiCoachEnabled = meResp?.aiCoachEnabled ?: true,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardUi())

    init {
        // نمره‌ی آمادگی امروز؛ آفلاین بودن فقط یعنی نمره نشان داده نمی‌شود (بولین محلی می‌ماند)
        viewModelScope.launch {
            try {
                val resp = c.network.api.checkinToday()
                if (resp.isSuccessful) readinessFlow.value = resp.body()?.readiness
            } catch (e: Exception) {
                // بدون اینترنت یا خطا: نمره خالی می‌ماند
            }
        }
    }
}
