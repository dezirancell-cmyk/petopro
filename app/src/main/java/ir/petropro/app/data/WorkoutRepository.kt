package ir.petropro.app.data

import androidx.room.withTransaction
import ir.petropro.app.core.TimeUtils
import ir.petropro.app.database.AppDatabase
import ir.petropro.app.database.ItemEntity
import ir.petropro.app.database.OutboxEntity
import ir.petropro.app.database.OutboxType
import ir.petropro.app.database.SetLogEntity
import ir.petropro.app.network.ApiService
import ir.petropro.app.network.SetLogRequest
import kotlinx.serialization.json.Json
import java.util.UUID

class WorkoutRepository(private val api: ApiService, private val db: AppDatabase, private val json: Json) {

    fun observeSetLogs(date: String) = db.setLogDao().observeForDate(date)

    /**
     * ثبت یا لغوِ یک ست: ابتدا در Room (فوری، آفلاین) و همان لحظه در Outbox با یک کلید یکتا.
     * هر دو در «یک تراکنش» نوشته می‌شوند؛ اگر برنامه وسط کار بسته شود یا هیچ‌کدام ثبت می‌شود یا هر دو.
     */
    suspend fun logSet(
        item: ItemEntity,
        programId: Int,
        dayIndex: Int,
        setNumber: Int,
        done: Boolean,
        weightKg: Double?,
        repsDone: Int?,
        rpe: Int? = null,
        setTimeSeconds: Int? = null,
        calories: Double? = null,
        painLevel: Int? = null,
        note: String? = null,
    ) {
        val date = TimeUtils.todayTehran()
        val ts = TimeUtils.nowTimestamp()
        val request = SetLogRequest(
            itemId = item.id, setNumber = setNumber, date = date, done = done,
            weightKg = if (done) weightKg else null, repsDone = if (done) repsDone else null,
            rpe = if (done) rpe else null, note = if (done) note else null,
            setTimeSeconds = if (done) setTimeSeconds else null,
            calories = if (done) calories else null, painLevel = if (done) painLevel else null,
            clientTs = ts, programId = programId, dayIndex = dayIndex,
            exerciseId = item.exerciseId, orderIndex = item.orderIndex,
        )
        val refKey = refKey(item.id, setNumber, date)
        db.withTransaction {
            db.setLogDao().upsert(
                SetLogEntity(
                    itemId = item.id, setNumber = setNumber, date = date, done = done,
                    weightKg = weightKg, repsDone = repsDone, dirty = true,
                    rpe = rpe, setTimeSeconds = setTimeSeconds, calories = calories,
                    painLevel = painLevel, note = note,
                    programId = programId, dayIndex = dayIndex, exerciseId = item.exerciseId, orderIndex = item.orderIndex,
                )
            )
            db.outboxDao().insert(
                OutboxEntity(
                    idemKey = UUID.randomUUID().toString(), type = OutboxType.SET_LOG, path = "api/mobile/sets/log",
                    bodyJson = json.encodeToString(SetLogRequest.serializer(), request),
                    createdAt = System.currentTimeMillis(), refKey = refKey, refDate = date,
                )
            )
        }
    }

    /**
     * پایان هفته: همان کاری که وب می‌کند (وزن بدن ← /api/weeks/save). سرور ست‌های هفته را جمع‌بندی و پاک می‌کند، پس
     * اینجا هم فوراً ست‌های محلی پاک می‌شوند (برنامه برای هفته‌ی بعد بازنشانی می‌شود). عملیات در Outbox بعد از همه‌ی
     * ست‌های ارسال‌نشده می‌ایستد، پس ثبت‌های آفلاین قبل از جمع‌بندی به سرور می‌رسند و چیزی گم نمی‌شود.
     */
    suspend fun saveWeek(weightKg: Double) {
        db.withTransaction {
            db.outboxDao().insert(
                OutboxEntity(
                    idemKey = UUID.randomUUID().toString(), type = OutboxType.WEEK_SAVE, path = "api/weeks/save",
                    bodyJson = json.encodeToString(ir.petropro.app.network.WeekSaveRequest.serializer(), ir.petropro.app.network.WeekSaveRequest(weightKg)),
                    createdAt = System.currentTimeMillis(), refKey = WEEK_SAVE_REF,
                )
            )
            db.setLogDao().deleteAll()
        }
    }

    /**
     * وضعیت سرور را برای چند تاریخ می‌گیرد و فقط ردیف‌های «تمیز» (بدون تغییر ارسال‌نشده) را با آن هم‌تراز می‌کند.
     * ردیف‌های dirty دست‌نخورده می‌مانند تا Outbox تکلیفشان را روشن کند (ثبت آفلاین هرگز گم نمی‌شود).
     */
    suspend fun pullServerState(dates: List<String>): Boolean {
        // اگر «پایان هفته» هنوز به سرور نرسیده، سرور ست‌های قدیمی را دارد؛ نباید دوباره روی صفحه برگردند
        if (db.outboxDao().unsentCountFor(WEEK_SAVE_REF) > 0) return true
        for (date in dates) {
            val resp = api.setsForDate(date)
            if (!resp.isSuccessful) return false
            val remote = resp.body()?.done ?: continue
            val local = db.setLogDao().getForDate(date)
            val remoteKeys = remote.map { it.itemId to it.setNumber }.toSet()
            db.withTransaction {
                for (l in local) {
                    if (!l.dirty && (l.itemId to l.setNumber) !in remoteKeys) {
                        db.setLogDao().delete(l.itemId, l.setNumber, l.date)
                    }
                }
                for (r in remote) {
                    val existing = db.setLogDao().get(r.itemId, r.setNumber, date)
                    if (existing != null && existing.dirty) continue
                    db.setLogDao().upsert(
                        SetLogEntity(
                            itemId = r.itemId, setNumber = r.setNumber, date = date, done = true,
                            weightKg = r.weightKg, repsDone = r.repsDone, dirty = false,
                            rpe = r.rpe, setTimeSeconds = r.setTimeSeconds, calories = r.calories,
                            painLevel = r.painLevel, note = r.note,
                            programId = existing?.programId ?: 0, dayIndex = existing?.dayIndex ?: 0,
                            exerciseId = existing?.exerciseId ?: 0, orderIndex = existing?.orderIndex ?: 0,
                        )
                    )
                }
            }
        }
        return true
    }

    companion object {
        const val WEEK_SAVE_REF = "week-save"
        fun refKey(itemId: Int, setNumber: Int, date: String) = "set:$itemId:$setNumber:$date"
    }
}
