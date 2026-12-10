package ir.petropro.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import ir.petropro.app.core.AppContainer

class ViewModelFactory(
    private val container: AppContainer,
    private val dayId: Int = 0,
    private val weekId: Int = 0,
    private val editAthleteId: Int? = null,
) : ViewModelProvider.Factory {
    /** دسترسی صفحه‌ها به مخزن‌ها (مثلاً خروجی پیشرفت و شمارنده‌ی آب) */
    val appContainer: AppContainer get() = container

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val vm: ViewModel = when {
            modelClass.isAssignableFrom(LoginViewModel::class.java) -> LoginViewModel(container)
            modelClass.isAssignableFrom(ProgramViewModel::class.java) -> ProgramViewModel(container)
            modelClass.isAssignableFrom(WeekEditorViewModel::class.java) -> WeekEditorViewModel(container, weekId, editAthleteId)
            modelClass.isAssignableFrom(WorkoutViewModel::class.java) -> WorkoutViewModel(container, dayId)
            modelClass.isAssignableFrom(CheckinViewModel::class.java) -> CheckinViewModel(container)
            modelClass.isAssignableFrom(NotificationsViewModel::class.java) -> NotificationsViewModel(container)
            modelClass.isAssignableFrom(ProgressViewModel::class.java) -> ProgressViewModel(container)
            modelClass.isAssignableFrom(DietViewModel::class.java) -> DietViewModel(container)
            modelClass.isAssignableFrom(RecommendationsViewModel::class.java) -> RecommendationsViewModel(container)
            modelClass.isAssignableFrom(AiCoachViewModel::class.java) -> AiCoachViewModel(container)
            modelClass.isAssignableFrom(DashboardViewModel::class.java) -> DashboardViewModel(container)
            modelClass.isAssignableFrom(SettingsViewModel::class.java) -> SettingsViewModel(container)
            modelClass.isAssignableFrom(LibraryViewModel::class.java) -> LibraryViewModel(container)
            modelClass.isAssignableFrom(BodyAnalysisViewModel::class.java) -> BodyAnalysisViewModel(container)
            modelClass.isAssignableFrom(RequestsViewModel::class.java) -> RequestsViewModel(container)
            modelClass.isAssignableFrom(AthletesViewModel::class.java) -> AthletesViewModel(container)
            modelClass.isAssignableFrom(AthletesScreenViewModel::class.java) -> AthletesScreenViewModel(container)
            modelClass.isAssignableFrom(UsersScreenViewModel::class.java) -> UsersScreenViewModel(container)
            modelClass.isAssignableFrom(LearningScreenViewModel::class.java) -> LearningScreenViewModel(container)
            modelClass.isAssignableFrom(AiAuditScreenViewModel::class.java) -> AiAuditScreenViewModel(container)
            modelClass.isAssignableFrom(SubscriptionViewModel::class.java) -> SubscriptionViewModel(container)
            modelClass.isAssignableFrom(LicenseViewModel::class.java) -> LicenseViewModel(container)
            modelClass.isAssignableFrom(CoachAssistantViewModel::class.java) -> CoachAssistantViewModel(container)
            modelClass.isAssignableFrom(AdminSettingsViewModel::class.java) -> AdminSettingsViewModel(container)
            modelClass.isAssignableFrom(CoachCheckinViewModel::class.java) -> CoachCheckinViewModel(container)
            modelClass.isAssignableFrom(ProgramsViewModel::class.java) -> ProgramsViewModel(container)
            modelClass.isAssignableFrom(ProgramBuilderViewModel::class.java) -> ProgramBuilderViewModel(container)
            modelClass.isAssignableFrom(DietBuilderViewModel::class.java) -> DietBuilderViewModel(container)
            modelClass.isAssignableFrom(SuggestViewModel::class.java) -> SuggestViewModel(container)
            modelClass.isAssignableFrom(ReadinessViewModel::class.java) -> ReadinessViewModel(container)
            modelClass.isAssignableFrom(WaterViewModel::class.java) -> WaterViewModel(container)
            modelClass.isAssignableFrom(PlanningViewModel::class.java) -> PlanningViewModel(container)
            modelClass.isAssignableFrom(DietRequestsViewModel::class.java) -> DietRequestsViewModel(container)
            else -> throw IllegalArgumentException("ViewModel ناشناخته: ${modelClass.name}")
        }
        return vm as T
    }
}
