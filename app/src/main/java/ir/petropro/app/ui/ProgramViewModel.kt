package ir.petropro.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ir.petropro.app.core.AppContainer
import ir.petropro.app.core.ProgramTab
import ir.petropro.app.core.resolveSelectedProgramId
import ir.petropro.app.data.CacheKeys
import ir.petropro.app.database.DayEntity
import ir.petropro.app.database.ProgramEntity
import ir.petropro.app.network.ProgressResponse
import ir.petropro.app.sync.SyncOutcome
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DayRow(val day: DayEntity, val itemCount: Int)
data class ProgramUi(
    val program: ProgramEntity?,
    val days: List<DayRow>,
    /** پیشرفت کلی از کشِ GET /api/progress (برای کارت «پیشرفت دوره») */
    val progress: ProgressResponse? = null,
    /** همه‌ی برنامه‌های فعال (تب‌های وب) — به ترتیب سرور (جدیدترین اول). */
    val programs: List<ProgramEntity> = emptyList(),
    /** شناسه‌ی برنامه‌ی انتخاب‌شده در تب‌ها (پیش‌فرض وب: جدیدترین فعال). */
    val selectedProgramId: Int? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class ProgramViewModel(private val c: AppContainer) : ViewModel() {
    /** برنامه‌ی انتخاب‌شده در تب‌ها؛ null یعنی هنوز انتخابی نشده (پیش‌فرض وب). */
    private val selectedProgramIdFlow = MutableStateFlow<Int?>(null)

    /** انتخاب تب برنامه وب (planning-tab در app_js.js:7401): ضربه روی تب برنامه را عوض می‌کند. */
    fun selectProgram(id: Int) {
        selectedProgramIdFlow.value = id
    }

    val ui: StateFlow<ProgramUi> = combine(
        combine(
            c.programRepository.observePrograms(),
            selectedProgramIdFlow,
        ) { programs, selectedId ->
            val active = programs.filter { it.active }
            val selected = active.firstOrNull {
                it.id == resolveSelectedProgramId(active.map { p -> ProgramTab(p.id, p.title, p.active) }, selectedId)
            }
            selected to active
        }.flatMapLatest { (selected, active) ->
            if (selected == null) {
                flowOf(Triple(null, emptyList<DayRow>(), active))
            } else {
                combine(
                    c.programRepository.observeDays(selected.id),
                    c.programRepository.observeDayCounts(selected.id),
                ) { days, counts ->
                    val byDay = counts.associate { it.dayId to it.itemCount }
                    Triple(selected, days.map { DayRow(it, byDay[it.id] ?: 0) }, active)
                }
            }
        },
        c.readCache.observe(CacheKeys.PROGRESS),
    ) { (program, days, active), progressEntity ->
        ProgramUi(
            program = program,
            days = days,
            progress = parseCached(progressEntity?.json, ProgressResponse.serializer()),
            programs = active,
            selectedProgramId = program?.id,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProgramUi(null, emptyList()))

    suspend fun suggestedWeight(): Double? = c.readCache.lastBodyWeight()

    fun saveWeek(weightKg: Double) {
        viewModelScope.launch {
            c.workoutRepository.saveWeek(weightKg)
            c.scheduler.kickOutbox()
        }
    }

    fun refresh(onDone: (SyncOutcome) -> Unit) {
        viewModelScope.launch { onDone(c.syncManager.syncAll()) }
    }
}
