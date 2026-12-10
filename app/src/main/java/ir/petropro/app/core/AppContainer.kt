package ir.petropro.app.core

import android.content.Context
import ir.petropro.app.data.AuthRepository
import ir.petropro.app.data.AthletesRepository
import ir.petropro.app.data.BodyAnalysisRepository
import ir.petropro.app.data.CheckinRepository
import ir.petropro.app.data.DietRepository
import ir.petropro.app.data.ExportRepository
import ir.petropro.app.data.LibraryRepository
import ir.petropro.app.data.InjuryRepository
import ir.petropro.app.data.NotificationRepository
import ir.petropro.app.data.PlanningRepository
import ir.petropro.app.data.AiAuditRepository
import ir.petropro.app.data.AiCoachRepository
import ir.petropro.app.data.CoachAssistantRepository
import ir.petropro.app.data.LearningRepository
import ir.petropro.app.data.BrandingRepository
import ir.petropro.app.data.RequestRepository
import ir.petropro.app.data.SuggestRepository
import ir.petropro.app.data.WaterRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import ir.petropro.app.data.ReadCacheRepository
import ir.petropro.app.data.RecommendationRepository
import ir.petropro.app.data.PanelPlansRepository
import ir.petropro.app.data.LicenseRepository
import ir.petropro.app.data.SettingsRepository
import ir.petropro.app.notifications.PushManager
import ir.petropro.app.notifications.ReminderScheduler
import ir.petropro.app.data.ProgramRepository
import ir.petropro.app.data.WorkoutRepository
import ir.petropro.app.database.AppDatabase
import ir.petropro.app.media.MediaCacheManager
import ir.petropro.app.network.NetworkModule
import ir.petropro.app.sync.OutboxProcessor
import ir.petropro.app.sync.SyncManager
import ir.petropro.app.sync.SyncScheduler

/** تزریق وابستگی دستی (ساده و قابل‌فهم؛ بدون کتابخانه‌ی اضافه) */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val sessionStore = SessionStore(appContext)
    val database: AppDatabase = AppDatabase.build(appContext)
    val network = NetworkModule(sessionStore)
    val scheduler = SyncScheduler(appContext)
    val networkMonitor = NetworkMonitor(appContext)

    val mediaCache = MediaCacheManager(appContext, database, network.api, sessionStore, network.mediaClient)
    val libraryRepository = LibraryRepository(appContext, network.api, network.json, sessionStore, mediaCache)
    val programRepository = ProgramRepository(network.api, database)
    val workoutRepository = WorkoutRepository(network.api, database, network.json)
    val checkinRepository = CheckinRepository(database, network.json)
    val authRepository = AuthRepository(network.api, sessionStore, database, mediaCache)
    val outboxProcessor = OutboxProcessor(network.api, database, network.json)
    val notificationRepository = NotificationRepository(network.api, database, network.json)
    val injuryRepository = InjuryRepository(network.api)
    val readCache = ReadCacheRepository(network.api, database)
    val branding = BrandingRepository(network.api, sessionStore, mediaCache)
    val recommendations = RecommendationRepository(database, network.json)
    val aiCoach = AiCoachRepository(network.api)
    val coachAssistantRepository = CoachAssistantRepository(network.api)
    val bodyAnalysis = BodyAnalysisRepository(network.api, readCache)
    val requests = RequestRepository(network.api, readCache)
    val planningRepository = PlanningRepository(network.api, readCache)
    val dietRepository = DietRepository(network.api, readCache)
    val athletesRepository = AthletesRepository(network.api)
    val learningRepository = LearningRepository(network.api)
    val aiAuditRepository = AiAuditRepository(network.api)
    val panelPlansRepository = PanelPlansRepository(network.api)
    val licenseRepository = LicenseRepository(network.api)
    val settingsRepository = SettingsRepository(network.api)
    val suggestRepository = SuggestRepository(network.api)
    val waterRepository = WaterRepository(appContext)
    val exportRepository = ExportRepository(network.api)
    val pushManager = PushManager(appContext, sessionStore, network.api)
    val reminders = ReminderScheduler(appContext, sessionStore)
    val syncManager = SyncManager(sessionStore, outboxProcessor, programRepository, workoutRepository, mediaCache, scheduler, notificationRepository, readCache, libraryRepository)
}
