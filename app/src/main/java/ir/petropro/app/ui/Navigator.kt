package ir.petropro.app.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import ir.petropro.app.domain.Route
import ir.petropro.app.domain.RoleTabs
import ir.petropro.app.domain.Routes

sealed class Screen {
    data class Tab(val key: String) : Screen()
    data class Workout(val dayId: Int) : Screen()
    /** ویرایش هفته از «پیشرفت من»؛ athleteId فقط وقتی مربی/مدیر هفته‌ی ورزشکار دیگری را می‌بیند */
    data class WeekEditor(val weekId: Int, val athleteId: Int?) : Screen()
    data object InjuryList : Screen()
    data class InjuryDetail(val reportId: Int) : Screen()
    data object AiCoach : Screen()
    data object Notifications : Screen()
    data object Settings : Screen()
}

/** پشته‌ی ساده‌ی صفحات؛ تب‌ها هم‌سطح‌اند (انتخاب تب، پشته را به همان تب بازنشانی می‌کند). */
class Navigator(start: String) {
    val stack = mutableStateListOf<Screen>(Screen.Tab(start))
    val current: Screen get() = stack.last()
    val canPop: Boolean get() = stack.size > 1

    /** زیرتبِ درخواستیِ «برنامه من» (مثلاً آنالیز بدن از روی کاشی داشبورد)؛ MyProgramScreen آن را مصرف می‌کند */
    var pendingMyProgramSub by mutableStateOf<String?>(null)
        private set

    /** نوع و پیش‌پرِ فرم «درخواست برنامه» (مثل RENDERERS.request(presetType, prefill) وب)؛ AthleteRequestForm یک‌بار مصرفش می‌کند */
    private var requestPreset: String? = null
    private var requestPrefill: ir.petropro.app.network.BodyAnalysisDto? = null

    fun openRequest(preset: String?, prefill: ir.petropro.app.network.BodyAnalysisDto? = null) {
        requestPreset = preset
        requestPrefill = prefill
        stack.clear()
        stack.add(Screen.Tab("requests"))
    }

    fun consumeRequestPreset(): Pair<String?, ir.petropro.app.network.BodyAnalysisDto?> {
        val r = requestPreset to requestPrefill
        requestPreset = null
        requestPrefill = null
        return r
    }

    fun push(screen: Screen) {
        if (stack.last() != screen) stack.add(screen)
    }

    fun pop() {
        if (stack.size > 1) stack.removeAt(stack.lastIndex)
    }

    fun selectTab(key: String, sub: String? = null) {
        if (key == "myprogram") pendingMyProgramSub = sub
        stack.clear()
        stack.add(Screen.Tab(key))
    }

    fun consumeMyProgramSub(): String? {
        val s = pendingMyProgramSub
        pendingMyProgramSub = null
        return s
    }

    /** مقصد اعلان (route سرور) → صفحه‌ی مربوط */
    fun openRoute(raw: String?, role: String?) {
        when (val r = Routes.parse(raw)) {
            is Route.Home -> selectTab("dashboard")
            is Route.Program -> selectTab("myprogram")
            is Route.ProgramRequests -> selectTab("requests")
            is Route.Checkin -> selectTab(if (RoleTabs.isAthleteRole(role)) "readiness" else "dashboard")
            is Route.Announcements -> push(Screen.Notifications)
            is Route.Profile -> push(Screen.Settings)
            is Route.Injury -> push(Screen.InjuryDetail(r.reportId))
        }
    }
}
