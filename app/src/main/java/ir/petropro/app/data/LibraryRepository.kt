package ir.petropro.app.data

import android.content.Context
import ir.petropro.app.core.SessionStore
import ir.petropro.app.media.MediaCacheManager
import ir.petropro.app.media.MediaCrypto
import ir.petropro.app.network.ApiService
import ir.petropro.app.network.LibraryBlob
import ir.petropro.app.network.LibraryExerciseDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException

enum class LibrarySyncOutcome { OK, OFFLINE, AUTH_REQUIRED, SERVER_ERROR }

/**
 * کتابخانه‌ی حرکات، آفلاین و رمز شده.
 *
 * چرا فایلِ رمز شده به‌جای جدول Room: محتوای کتابخانه (نام، دستورالعمل، GIF) داراییِ باشگاه است و
 * نباید با کپیِ دیتابیس قابل سرقت باشد. کل کتابخانه در یک فایلِ AES-256-GCM (کلید در Keystore)
 * در filesDir/library/library.enc ذخیره می‌شود؛ خواندنِ آن بدون کلیدِ همین دستگاه ممکن نیست.
 * رسانه‌ها هم جداگانه با همان کلید رمز می‌شوند (MediaCacheManager) و در پس‌زمینه دانلود می‌شوند.
 *
 * همگام‌سازی کامل با API وب ۵۱۳: سرور در هر پاسخِ /api/exercises حداکثر ۳۰۰ رکورد می‌دهد، پس
 * اول بدون فیلتر می‌گیریم و اگر total از meta بیشتر بود، به‌ازای هر عضله (و اگر باز هم کم بود،
 * به‌ازای هر تجهیزات) دوباره می‌گیریم و با id یکتاسازی می‌کنیم.
 *
 * علاقمندی: API وب فقط toggle دارد، پس دو مجموعه نگه می‌داریم — وضعیتِ دلخواهِ کاربر و آخرین
 * وضعیتِ تأییدشده‌ی سرور؛ اختلافِ آن‌ها همان تغییرهایِ در انتظار ارسال است.
 */
class LibraryRepository(
    context: Context,
    private val api: ApiService,
    private val json: Json,
    private val store: SessionStore,
    private val media: MediaCacheManager,
) {
    private val appContext = context.applicationContext
    private val blobFile: File
        get() = File(File(appContext.filesDir, "library"), "library.enc").also { it.parentFile?.mkdirs() }

    private val mutex = Mutex()
    private var cached: List<LibraryExerciseDto>? = null

    private val _exercises = MutableStateFlow<List<LibraryExerciseDto>>(emptyList())
    val exercises: StateFlow<List<LibraryExerciseDto>> = _exercises.asStateFlow()

    private val _lastSyncMillis = MutableStateFlow(0L)
    val lastSyncMillis: StateFlow<Long> = _lastSyncMillis.asStateFlow()

    fun hasLocalLibrary(): Boolean = blobFile.isFile

    /** خواندنِ کتابخانه‌ی ذخیره‌شده (رمزگشایی + پارس)؛ اگر هنوز همگام نشده یا کلید عوض شده، خالی است. */
    suspend fun load(): List<LibraryExerciseDto> = withContext(Dispatchers.IO) {
        mutex.withLock {
            cached?.let { return@withLock it }
            val bytes = MediaCrypto.openBytes(appContext, blobFile)
            if (bytes == null) {
                if (blobFile.isFile) blobFile.delete() // کلید عوض شده؛ همگام‌سازی بعدی دوباره می‌سازد
                _exercises.value = emptyList()
                return@withLock emptyList()
            }
            val blob = try {
                json.decodeFromString(LibraryBlob.serializer(), String(bytes, Charsets.UTF_8))
            } catch (e: Exception) {
                null
            }
            if (blob == null) {
                blobFile.delete()
                _exercises.value = emptyList()
                return@withLock emptyList()
            }
            val list = applyFavorites(blob.exercises)
            cached = list
            _exercises.value = list
            _lastSyncMillis.value = blob.fetchedAt
            list
        }
    }

    /** همگام‌سازی کامل کتابخانه؛ فایلِ محلی فقط وقتی بازنویسی می‌شود که چیزی گرفته باشیم. */
    suspend fun syncLibrary(): LibrarySyncOutcome = withContext(Dispatchers.IO) {
        mutex.withLock {
            try {
                flushPendingFavorites()
                val metaResp = api.exercisesMeta()
                if (!metaResp.isSuccessful) {
                    return@withLock if (metaResp.code() == 401) LibrarySyncOutcome.AUTH_REQUIRED else LibrarySyncOutcome.SERVER_ERROR
                }
                val meta = metaResp.body()
                val total = meta?.total ?: 0
                var incomplete = false
                var merged = fetchPage(null, null).also { if (it == null) incomplete = true }.orEmpty()
                if (merged.size < total) {
                    for (m in meta?.muscles.orEmpty()) {
                        val key = m.key ?: continue
                        val page = fetchPage(muscle = key)
                        if (page == null) {
                            incomplete = true
                            continue
                        }
                        merged = mergeExercises(merged, page)
                        if (merged.size >= total) break
                    }
                }
                if (merged.size < total) {
                    for (e in meta?.equipment.orEmpty()) {
                        val key = e.key ?: continue
                        val page = fetchPage(equipment = key)
                        if (page == null) {
                            incomplete = true
                            continue
                        }
                        merged = mergeExercises(merged, page)
                        if (merged.size >= total) break
                    }
                }
                if (merged.isEmpty()) return@withLock LibrarySyncOutcome.SERVER_ERROR // فایلِ خوبِ قبلی را با خالی خراب نمی‌کنیم
                // تطبیق علاقمندی با سرورِ تازه (اگر هم‌زمان در وب تغییر کرده باشد، یک toggle جبران می‌کند)
                val freshServerFav = merged.filter { it.isFavorite }.map { it.id.toString() }.toSet()
                store.libraryServerFavoriteIds = freshServerFav
                reconcileFavorites()
                val finalList = applyFavorites(merged).sortedBy { it.name }
                val blob = LibraryBlob(fetchedAt = System.currentTimeMillis(), total = total, exercises = finalList)
                val bytes = json.encodeToString(LibraryBlob.serializer(), blob).toByteArray(Charsets.UTF_8)
                if (!MediaCrypto.encryptBytes(appContext, bytes, blobFile)) {
                    return@withLock LibrarySyncOutcome.SERVER_ERROR
                }
                cached = finalList
                _exercises.value = finalList
                _lastSyncMillis.value = blob.fetchedAt
                // رسانه‌های کتابخانه در پس‌زمینه دانلود می‌شوند (همان صفِ دانلودِ برنامه، با Range و SHA-256)
                media.registerLibraryMedia(finalList.mapNotNull { it.mainImage }.distinct())
                if (incomplete) LibrarySyncOutcome.SERVER_ERROR else LibrarySyncOutcome.OK
            } catch (e: IOException) {
                LibrarySyncOutcome.OFFLINE
            } catch (e: Exception) {
                LibrarySyncOutcome.SERVER_ERROR
            }
        }
    }

    /** تغییرِ ستاره (آفلاین هم فوری اعمال می‌شود؛ ارسال به سرور در همگام‌سازی بعدی انجام می‌شود). */
    suspend fun toggleFavorite(id: Int): Boolean = withContext(Dispatchers.IO) {
        mutex.withLock {
            val desired = store.libraryFavoriteIds.toMutableSet()
            val idStr = id.toString()
            val nowFav = if (idStr in desired) {
                desired.remove(idStr); false
            } else {
                desired.add(idStr); true
            }
            store.libraryFavoriteIds = desired
            applyLocalFavorites()
            try {
                val resp = api.toggleFavorite(id)
                if (resp.isSuccessful && resp.body()?.ok == true) {
                    val confirmed = store.libraryServerFavoriteIds.toMutableSet()
                    if (resp.body()!!.favorited) confirmed.add(idStr) else confirmed.remove(idStr)
                    store.libraryServerFavoriteIds = confirmed
                }
            } catch (e: Exception) {
                // آفلاین: اختلافِ دو مجموعه در همگام‌سازی بعدی فرستاده می‌شود
            }
            nowFav
        }
    }

    private fun applyFavorites(list: List<LibraryExerciseDto>): List<LibraryExerciseDto> {
        val desired = store.libraryFavoriteIds
        return list.map { ex -> ex.copy(isFavorite = ex.id.toString() in desired) }
    }

    private fun applyLocalFavorites() {
        cached?.let {
            val updated = applyFavorites(it)
            cached = updated
            _exercises.value = updated
        }
    }

    /** برای هر id که وضعیتِ دلخواه با سرور فرق دارد، یک بار toggle می‌فرستیم. */
    private suspend fun flushPendingFavorites() {
        val pending = symmetricDifference(store.libraryFavoriteIds, store.libraryServerFavoriteIds)
        for (idStr in pending) postToggle(idStr)
    }

    private suspend fun reconcileFavorites() {
        val pending = symmetricDifference(store.libraryFavoriteIds, store.libraryServerFavoriteIds)
        for (idStr in pending) postToggle(idStr)
    }

    private suspend fun postToggle(idStr: String) {
        try {
            val id = idStr.toInt()
            val resp = api.toggleFavorite(id)
            if (resp.isSuccessful && resp.body()?.ok == true) {
                val confirmed = store.libraryServerFavoriteIds.toMutableSet()
                if (resp.body()!!.favorited) confirmed.add(idStr) else confirmed.remove(idStr)
                store.libraryServerFavoriteIds = confirmed
            }
        } catch (e: Exception) {
            // می‌ماند برای همگام‌سازی بعدی
        }
    }

    /** یک صفحه‌ی /api/exercises؛ null یعنی این صفحه دریافت نشد (خطای شبکه/سرور). */
    private suspend fun fetchPage(muscle: String? = null, equipment: String? = null): List<LibraryExerciseDto>? {
        return try {
            val resp = api.exercises(muscle = muscle, equipment = equipment)
            if (!resp.isSuccessful) null else resp.body()?.exercises.orEmpty()
        } catch (e: IOException) {
            null
        }
    }

    companion object {
        /** ادغام چند صفحه‌ی /api/exercises با حذف تکراری‌ها (بر اساس id)؛ ترتیبِ اولین دیده‌شدن حفظ می‌شود. */
        fun mergeExercises(vararg lists: List<LibraryExerciseDto>): List<LibraryExerciseDto> {
            val seen = LinkedHashMap<Int, LibraryExerciseDto>()
            for (list in lists) for (ex in list) seen.putIfAbsent(ex.id, ex)
            return seen.values.toList()
        }

        internal fun symmetricDifference(a: Set<String>, b: Set<String>): Set<String> =
            (a union b) - (a intersect b)
    }
}
