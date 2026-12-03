package ir.petropro.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ir.petropro.app.core.AppContainer
import ir.petropro.app.core.Corrective
import ir.petropro.app.data.LibraryRepository
import ir.petropro.app.data.LibrarySyncOutcome
import ir.petropro.app.database.DoneMedia
import ir.petropro.app.network.LibraryDto
import ir.petropro.app.network.LibraryExerciseDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LibraryFilters(
    val query: String = "",
    val muscle: String? = null,
    val equipment: String? = null,
    val favoritesOnly: Boolean = false,
    /** فقط حرکات اصلاحی (همان فیلتر نامِ وب روی کتابخانه‌ی Exercises Dataset) */
    val correctiveOnly: Boolean = false,
    /** کتابخانه‌ی انتخاب‌شده از انتخاب‌گر وب (کلیدِ source؛ null = همه) */
    val source: String? = null,
)

data class LibraryUi(
    val all: List<LibraryExerciseDto> = emptyList(),
    val filtered: List<LibraryExerciseDto> = emptyList(),
    val doneMedia: Map<String, String> = emptyMap(),
    val filters: LibraryFilters = LibraryFilters(),
    val muscles: List<String> = emptyList(),
    val equipments: List<String> = emptyList(),
    val hasLocal: Boolean = false,
    val loaded: Boolean = false,
    val lastSyncMillis: Long = 0,
    val mediaDone: Int = 0,
    val mediaTotal: Int = 0,
    /** تعداد حرکات اصلاحی در کتابخانه‌ی ذخیره‌شده (برای برچسب چیپ) */
    val correctiveCount: Int = 0,
    val syncing: Boolean = false,
    val message: String? = null,
    /** کتابخانه‌ها از GET /api/exercises/libraries (انتخاب‌گر وب)؛ خالی = آفلاین */
    val libraries: List<LibraryDto> = emptyList(),
)

class LibraryViewModel(private val c: AppContainer) : ViewModel() {
    private val repo: LibraryRepository = c.libraryRepository
    private val scheduler = c.scheduler

    private val filters = MutableStateFlow(LibraryFilters())
    private val loaded = MutableStateFlow(false)
    private val syncing = MutableStateFlow(false)
    private val message = MutableStateFlow<String?>(null)
    /** کتابخانه‌های سرور برای انتخاب‌گر (renderLibrarySelector وب) */
    private val libraries = MutableStateFlow<List<LibraryDto>>(emptyList())

    // combine وب‌کار ۶+ فلو را در این نسخه‌ی کامپایلر نمی‌پذیرد (۲ تا ۵ فلو درست کار می‌کند)؛
    // پس ۹ فلو را در دو گروه ۵ و ۴ تایی ترکیب می‌کنیم.
    private data class LibraryMain(
        val exercises: List<LibraryExerciseDto>,
        val done: List<DoneMedia>,
        val filters: LibraryFilters,
        val mediaDone: Int,
        val mediaTotal: Int,
    )

    private data class LibraryMeta(
        val lastSync: Long,
        val loaded: Boolean,
        val syncing: Boolean,
        val message: String?,
    )

    val ui: StateFlow<LibraryUi> = combine(
        combine(
            combine(
                repo.exercises,
                c.mediaCache.observeDone(),
                filters,
                c.mediaCache.observeLibraryDoneCount(),
                c.mediaCache.observeLibraryTotalCount(),
            ) { exercises, done, f, mediaDone, mediaTotal ->
                LibraryMain(exercises, done, f, mediaDone, mediaTotal)
            },
            libraries,
        ) { main, libs -> main to libs },
        combine(
            repo.lastSyncMillis,
            loaded,
            syncing,
            message,
        ) { lastSync, isLoaded, isSyncing, msg ->
            LibraryMeta(lastSync, isLoaded, isSyncing, msg)
        },
    ) { mainAndLibs, meta ->
        val main = mainAndLibs.first
        val libs = mainAndLibs.second
        val doneMap = main.done.filter { it.localPath != null }.associate { it.url to it.localPath!! }
        LibraryUi(
            all = main.exercises,
            filtered = filterExercises(main.exercises, main.filters),
            doneMedia = doneMap,
            filters = main.filters,
            muscles = main.exercises.flatMap { it.primaryMusclesFa }.distinct().sorted(),
            equipments = main.exercises.mapNotNull { it.equipmentFa }.distinct().sorted(),
            hasLocal = repo.hasLocalLibrary(),
            loaded = meta.loaded,
            lastSyncMillis = meta.lastSync,
            mediaDone = main.mediaDone,
            mediaTotal = main.mediaTotal,
            correctiveCount = main.exercises.count { Corrective.isCorrectiveName(it.name) },
            syncing = meta.syncing,
            message = meta.message,
            libraries = libs,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LibraryUi())

    init {
        viewModelScope.launch {
            repo.load()
            loaded.value = true
        }
        refreshLibraries()
    }

    /** فهرست کتابخانه‌ها از سرور؛ آفلاین بی‌صدا خالی می‌ماند و انتخاب‌گر پنهان می‌شود */
    fun refreshLibraries() {
        viewModelScope.launch {
            try {
                val r = c.network.api.exerciseLibraries()
                if (r.isSuccessful) libraries.value = r.body()?.libraries.orEmpty()
            } catch (e: Exception) {
                // آفلاین: انتخاب‌گر نشان داده نمی‌شود
            }
        }
    }

    fun setQuery(query: String) {
        filters.value = filters.value.copy(query = query)
    }

    fun setMuscle(muscle: String?) {
        filters.value = filters.value.copy(muscle = muscle)
    }

    fun setEquipment(equipment: String?) {
        filters.value = filters.value.copy(equipment = equipment)
    }

    fun toggleFavoritesOnly() {
        filters.value = filters.value.copy(favoritesOnly = !filters.value.favoritesOnly)
    }

    fun toggleCorrectiveOnly() {
        filters.value = filters.value.copy(correctiveOnly = !filters.value.correctiveOnly)
    }

    /** انتخاب کتابخانه از انتخاب‌گر وب (ضربه‌ی دوباره = برگشت به همه) */
    fun setSource(source: String?) {
        filters.value = filters.value.copy(source = source)
    }

    fun clearFilters() {
        filters.value = LibraryFilters()
    }

    fun clearMessage() {
        message.value = null
    }

    fun toggleFavorite(id: Int) {
        viewModelScope.launch { repo.toggleFavorite(id) }
    }

    fun refresh() {
        if (syncing.value) return
        viewModelScope.launch {
            syncing.value = true
            message.value = null
            message.value = when (repo.syncLibrary()) {
                LibrarySyncOutcome.OK -> "کتابخانه به‌روز شد."
                LibrarySyncOutcome.OFFLINE -> "آفلاین هستید؛ کتابخانه‌ی ذخیره‌شده در دسترس است."
                LibrarySyncOutcome.AUTH_REQUIRED -> "برای دریافت کتابخانه دوباره وارد شوید."
                LibrarySyncOutcome.SERVER_ERROR -> "دریافت کتابخانه ناقص بود؛ بخشی از حرکات ذخیره شد."
            }
            scheduler.enqueueMediaDownload()
            syncing.value = false
        }
    }

    companion object {
        internal fun filterExercises(all: List<LibraryExerciseDto>, f: LibraryFilters): List<LibraryExerciseDto> {
            val q = f.query.trim()
            return all.filter { ex ->
                (f.source == null || ex.source == f.source) &&
                    (f.muscle == null || ex.primaryMusclesFa.contains(f.muscle) || ex.primaryMuscles.contains(f.muscle)) &&
                    (f.equipment == null || ex.equipmentFa == f.equipment || ex.equipment == f.equipment) &&
                    (!f.favoritesOnly || ex.isFavorite) &&
                    (!f.correctiveOnly || Corrective.isCorrectiveName(ex.name)) &&
                    (q.isEmpty() || ex.name.contains(q, ignoreCase = true) ||
                        (ex.nameFa?.contains(q, ignoreCase = true) == true))
            }
        }
    }
}
