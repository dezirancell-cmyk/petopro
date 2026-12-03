package ir.petropro.app.data

import ir.petropro.app.network.ApiErrors
import ir.petropro.app.network.ApiService
import ir.petropro.app.network.PanelPlanUpsertRequest
import ir.petropro.app.network.PanelPlansResponse
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** «تمدید اشتراک پنل» — GET/POST/PUT/DELETE /api/panel-plans و PUT …/price وب (openPanelPlansModal در app_js.js:336). */
class PanelPlansRepository(private val api: ApiService) {

    /** فهرست طرح‌ها با حالت نقش (admin / coach / athlete) */
    suspend fun list(): Result<PanelPlansResponse> {
        return try {
            val resp = api.panelPlans()
            if (!resp.isSuccessful) return Result.failure(IllegalStateException(ApiErrors.message(resp) ?: "دریافت اشتراک‌های پنل انجام نشد"))
            val body = resp.body()
            if (body?.ok != true) return Result.failure(IllegalStateException(body?.error ?: "دریافت اشتراک‌های پنل انجام نشد"))
            Result.success(body)
        } catch (e: Exception) {
            Result.failure(IllegalStateException("بدون اینترنت نمی‌توان اشتراک‌های پنل را گرفت"))
        }
    }

    /** ساخت طرح (مدیر) — POST /api/panel-plans وب */
    suspend fun create(req: PanelPlanUpsertRequest): Result<Unit> = save(null, req)

    /** ویرایش طرح (مدیر) — PUT /api/panel-plans/{id} وب */
    suspend fun update(id: Int, req: PanelPlanUpsertRequest): Result<Unit> = save(id, req)

    private suspend fun save(id: Int?, req: PanelPlanUpsertRequest): Result<Unit> {
        return try {
            val resp = if (id == null) api.createPanelPlan(req) else api.updatePanelPlan(id, req)
            if (!resp.isSuccessful) return Result.failure(IllegalStateException(ApiErrors.message(resp) ?: "ذخیره‌ی اشتراک انجام نشد"))
            if (resp.body()?.ok != true) return Result.failure(IllegalStateException(resp.body()?.error ?: "ذخیره‌ی اشتراک انجام نشد"))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(IllegalStateException("بدون اینترنت نمی‌توان اشتراک را ذخیره کرد"))
        }
    }

    /** حذف طرح (مدیر) — DELETE /api/panel-plans/{id} وب */
    suspend fun delete(id: Int): Result<Unit> {
        return try {
            val resp = api.deletePanelPlan(id)
            if (!resp.isSuccessful) return Result.failure(IllegalStateException(ApiErrors.message(resp) ?: "حذف اشتراک انجام نشد"))
            if (resp.body()?.ok != true) return Result.failure(IllegalStateException(resp.body()?.error ?: "حذف اشتراک انجام نشد"))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(IllegalStateException("بدون اینترنت نمی‌توان اشتراک را حذف کرد"))
        }
    }

    /**
     * مبلغ مربی برای یک طرح — PUT /api/panel-plans/{id}/price وب.
     * percent: رشته‌ی خام ورودی درصد (مثل وب)؛ price: مبلغ دستی؛ هر دو null یعنی
     * «بازگشت به مبلغِ پایه» که وب با {price: null} صریح می‌فرستد (سرور هر دو را
     * خالی هم بازگشت می‌داند، ولی null صریح عین وب است).
     */
    suspend fun setPrice(id: Int, percent: String?, price: Long?): Result<Unit> {
        return try {
            val body: JsonObject = buildJsonObject {
                if (percent != null) put("percent", percent)
                else if (price != null) put("price", price)
                else put("price", JsonNull)
            }
            val resp = api.setPanelPlanPrice(id, body)
            if (!resp.isSuccessful) return Result.failure(IllegalStateException(ApiErrors.message(resp) ?: "ذخیره‌ی مبلغ انجام نشد"))
            if (resp.body()?.ok != true) return Result.failure(IllegalStateException(resp.body()?.error ?: "ذخیره‌ی مبلغ انجام نشد"))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(IllegalStateException("بدون اینترنت نمی‌توان مبلغ را ذخیره کرد"))
        }
    }
}
