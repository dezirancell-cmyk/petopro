package ir.petropro.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ir.petropro.app.core.AppContainer
import ir.petropro.app.core.TimeUtils
import ir.petropro.app.data.CacheKeys
import ir.petropro.app.network.MeResponse
import ir.petropro.app.network.ProgressResponse
import ir.petropro.app.network.UserDto
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** آمار داشبورد؛ همه از داده‌ی محلی/کش‌شده است، پس بدون اینترنت هم نمایش داده می‌شود */
data class DashboardUi(
    val user: UserDto? = null,
    val sessionsDone: Int? = null,
    val programsCount: Int = 0,
    val checkinToday: Boolean = false,
)

class DashboardViewModel(c: AppContainer) : ViewModel() {
    val ui: StateFlow<DashboardUi> = combine(
        c.readCache.observe(CacheKeys.ME),
        c.readCache.observe(CacheKeys.PROGRESS),
        c.programRepository.observePrograms(),
        c.checkinRepository.observeToday(),
    ) { me, progress, programs, checkin ->
        DashboardUi(
            user = parseCached(me?.json, MeResponse.serializer())?.user,
            sessionsDone = parseCached(progress?.json, ProgressResponse.serializer())?.totalDone,
            programsCount = programs.size,
            checkinToday = checkin != null && checkin.date == TimeUtils.todayTehran(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardUi())
}
