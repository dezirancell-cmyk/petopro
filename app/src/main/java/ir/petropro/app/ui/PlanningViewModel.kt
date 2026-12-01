package ir.petropro.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ir.petropro.app.core.AppContainer
import ir.petropro.app.network.ApiJson
import ir.petropro.app.network.PlanningListResponse
import ir.petropro.app.network.PlanningProgramDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

/** JSON رشته‌ای state پل WebView را به JsonObject تبدیل می‌کند؛ نامعتبر = null */
fun parseBridgeState(jsonString: String): JsonObject? {
    return try {
        ApiJson.instance.parseToJsonElement(jsonString).jsonObject
    } catch (e: Exception) {
        null
    }
}

data class PlanningUi(
    val programs: List<PlanningProgramDto> = emptyList(),
    val activeId: Int? = null,
    val loaded: Boolean = false,
    val loadError: String? = null,
)

/**
 * برنامه‌ی روزانه: فهرست برنامه‌ها از کش آفلاین می‌آید و در شروع تازه می‌شود؛
 * state صفحه (nightStart/nightEnd/activities) از پل WebView می‌رسد و با PUT ذخیره می‌شود.
 * صفحه در اولین بارگذاریِ خودش هم یک state می‌فرستد (تایمر ۵۰۰ میلی‌ثانیه‌ای)؛ تا وقتی
 * planningInit برای برنامه‌ی فعال فرستاده نشده، آن state نادیده گرفته می‌شود تا داده‌ی
 * ذخیره‌شده با پیش‌فرض‌های صفحه بازنویسی نشود. بازپخشِ همان state هم ذخیره نمی‌شود.
 */
class PlanningViewModel(private val c: AppContainer) : ViewModel() {
    private val repo = c.planningRepository

    private val activeId = MutableStateFlow<Int?>(null)
    private val loadError = MutableStateFlow<String?>(null)

    /** اولین تلاشِ تازه‌سازی تمام شده (موفق یا نه)؛ تا آن موقع کشِ خالی یعنی «در حال بارگذاری» */
    private val refreshDone = MutableStateFlow(false)

    val ui: StateFlow<PlanningUi> = combine(repo.observe(), activeId, loadError, refreshDone) { e, active, err, done ->
        val programs = parseCached(e?.json, PlanningListResponse.serializer())?.programs.orEmpty()
        val resolved = if (programs.any { it.id == active }) active else programs.firstOrNull()?.id
        PlanningUi(programs = programs, activeId = resolved, loaded = e != null || done, loadError = err)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlanningUi())

    /** آخرین stateای که برای برنامه‌ی فعال به سرور فرستاده شده (برای ردِ بازپخشِ همان state) */
    private var lastSavedData: JsonObject? = null

    /** برنامه‌ای که planningInit برایش فرستاده شده؛ stateای که قبل از آن برسد نادیده گرفته می‌شود */
    private var initSentForId: Int? = null

    init {
        refresh()
    }

    /** تازه‌سازی فهرست از سرور؛ خطا فقط وقتی نشان داده می‌شود که هیچ برنامه‌ای (حتی کش) نباشد */
    fun refresh() {
        viewModelScope.launch {
            loadError.value = null
            val ok = repo.refresh()
            refreshDone.value = true
            if (!ok && ui.value.programs.isEmpty()) {
                loadError.value = "بارگذاری برنامه‌ی روزانه انجام نشد؛ اتصال به اینترنت را بررسی کنید"
            }
        }
    }

    fun retry() = refresh()

    /** جابه‌جایی بین برنامه‌ها؛ صفحه با داده‌ی برنامه‌ی جدید از نو بارگذاری می‌شود */
    fun switchProgram(id: Int) {
        if (id == activeId.value) return
        activeId.value = id
        initSentForId = null
        lastSavedData = null
    }

    /** صفحه planningInit را دریافت کرد؛ stateای که بعد از آن با همین داده برگردد ذخیره نمی‌شود */
    fun markInitSent(programId: Int, data: JsonObject) {
        initSentForId = programId
        lastSavedData = data
    }

    /** state صفحه از پل WebView رسید (JSON رشته‌ای)؛ از نخِ پس‌زمینه‌ی WebView هم امن است */
    fun onState(jsonString: String) {
        val id = ui.value.activeId ?: return
        if (initSentForId != id) return
        val data = parseBridgeState(jsonString) ?: return
        if (data == lastSavedData) return
        viewModelScope.launch {
            val err = repo.saveData(id, data)
            if (err == null) lastSavedData = data
        }
    }

    /** ساخت برنامه‌ی جدید و فعال‌کردنش؛ null یعنی موفق، وگرنه پیام خطا برای توست */
    suspend fun create(name: String): String? {
        val result = repo.create(name.trim())
        result.onSuccess { activeId.value = it.id }
        return result.exceptionOrNull()?.message
    }

    /** تغییر نام برنامه؛ null یعنی موفق */
    suspend fun rename(id: Int, name: String): String? =
        repo.rename(id, name.trim()).exceptionOrNull()?.message

    /** کپی برنامه و فعال‌کردن کپی؛ null یعنی موفق */
    suspend fun duplicate(id: Int, name: String): String? {
        val result = repo.duplicate(id, name.trim())
        result.onSuccess { activeId.value = it.id }
        return result.exceptionOrNull()?.message
    }

    /** حذف برنامه؛ null یعنی موفق (سرور آخرین برنامه را حذف نمی‌کند) */
    suspend fun delete(id: Int): String? {
        val err = repo.delete(id)
        if (err == null && activeId.value == id) activeId.value = null
        return err
    }
}
