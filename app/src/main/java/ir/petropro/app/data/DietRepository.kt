package ir.petropro.app.data

import ir.petropro.app.network.ApiErrors
import ir.petropro.app.network.ApiJson
import ir.petropro.app.network.DietPlanDto
import ir.petropro.app.network.DietPlanSaveRequest
import ir.petropro.app.network.DietPlansResponse
import ir.petropro.app.network.DuplicateRequest
import ir.petropro.app.network.FoodDto
import ir.petropro.app.network.FoodsResponse
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** برنامه‌های غذایی + بانک مواد غذایی */
class DietRepository(
    private val api: ir.petropro.app.network.ApiService,
    private val readCache: ReadCacheRepository,
) {
    /** بانک غذا از کش آفلاین (GET /api/foods در هر همگام‌سازی تازه می‌شود) */
    fun observeFoods(): Flow<List<FoodDto>> = readCache.observe(CacheKeys.FOODS).map { e ->
        if (e == null) emptyList()
        else try {
            ApiJson.instance.decodeFromString(FoodsResponse.serializer(), e.json).foods
        } catch (ex: Exception) {
            emptyList()
        }
    }

    suspend fun refreshFoods() = readCache.refreshOne(CacheKeys.FOODS)

    /** فهرست برنامه‌های غذایی یک ورزشکار (زنده؛ برای مربی/مدیر با athlete_id) */
    suspend fun listPlans(athleteId: Int?): Result<List<DietPlanDto>> {
        return try {
            val resp = api.dietPlans(athleteId)
            if (!resp.isSuccessful) return Result.failure(IllegalStateException(ApiErrors.message(resp) ?: "دریافت برنامه‌های غذایی انجام نشد"))
            Result.success(resp.body()?.plans.orEmpty())
        } catch (e: Exception) {
            Result.failure(IllegalStateException("بدون اینترنت نمی‌توان برنامه‌های غذایی را گرفت"))
        }
    }

    /** ساخت/ویرایش برنامه‌ی غذایی؛ موفقیت = برنامه‌ی کامل سرور */
    suspend fun save(planId: Int?, req: DietPlanSaveRequest): Result<DietPlanDto> {
        return try {
            val resp = if (planId == null) api.createDietPlan(req) else api.updateDietPlan(planId, req)
            if (!resp.isSuccessful) {
                return Result.failure(IllegalStateException(ApiErrors.message(resp) ?: "خطا در ذخیره‌سازی برنامه‌ی غذایی"))
            }
            val plan = resp.body()?.plan
                ?: return Result.failure(IllegalStateException("خطا در ذخیره‌سازی برنامه‌ی غذایی"))
            readCache.refreshOne(CacheKeys.DIET_PLANS)
            Result.success(plan)
        } catch (e: Exception) {
            Result.failure(IllegalStateException("بدون اینترنت نمی‌توان برنامه‌ی غذایی را ذخیره کرد"))
        }
    }

    /** کپی برنامه (copyMeals=false یعنی فقط اهداف و عنوان) */
    suspend fun duplicate(planId: Int, title: String?, copyMeals: Boolean): Result<DietPlanDto> {
        return try {
            val resp = api.duplicateDietPlan(planId, DuplicateRequest(title, copyMeals))
            if (!resp.isSuccessful) {
                return Result.failure(IllegalStateException(ApiErrors.message(resp) ?: "کپی برنامه انجام نشد"))
            }
            val plan = resp.body()?.plan
                ?: return Result.failure(IllegalStateException("کپی برنامه انجام نشد"))
            readCache.refreshOne(CacheKeys.DIET_PLANS)
            Result.success(plan)
        } catch (e: Exception) {
            Result.failure(IllegalStateException("بدون اینترنت نمی‌توان برنامه را کپی کرد"))
        }
    }

    /** حذف؛ null یعنی موفق، وگرنه پیام خطا */
    suspend fun delete(planId: Int): String? {
        return try {
            val resp = api.deleteDietPlan(planId)
            if (!resp.isSuccessful) return ApiErrors.message(resp) ?: "حذف برنامه‌ی غذایی انجام نشد"
            readCache.refreshOne(CacheKeys.DIET_PLANS)
            null
        } catch (e: Exception) {
            "بدون اینترنت نمی‌توان برنامه را حذف کرد"
        }
    }

    /** برنامه‌های غذایی خودِ کاربر از کش آفلاین (برای تب «برنامه من») */
    fun observeMyPlans(): Flow<List<DietPlanDto>> = readCache.observe(CacheKeys.DIET_PLANS).map { e ->
        if (e == null) emptyList()
        else try {
            ApiJson.instance.decodeFromString(DietPlansResponse.serializer(), e.json).plans
        } catch (ex: Exception) {
            emptyList()
        }
    }

    /** جستجوی زنده در بانک غذا (مثل openFoodBankModal وب: GET /api/foods?search= با debounce) */
    suspend fun searchFoods(query: String): Result<List<FoodDto>> {
        return try {
            val resp = api.foods(search = query.ifBlank { null })
            if (!resp.isSuccessful) return Result.failure(IllegalStateException(ApiErrors.message(resp) ?: "دریافت بانک مواد غذایی انجام نشد"))
            Result.success(resp.body()?.foods.orEmpty())
        } catch (e: Exception) {
            Result.failure(IllegalStateException("بدون اینترنت نمی‌توان بانک مواد غذایی را گرفت"))
        }
    }

    /** ساخت ماده‌ی غذایی جدید (مربی/مدیر)؛ بعد از موفقیت کش بانک تازه می‌شود */
    suspend fun createFood(req: ir.petropro.app.network.CreateFoodRequest): Result<FoodDto> {
        return try {
            val resp = api.createFood(req)
            if (!resp.isSuccessful) return Result.failure(IllegalStateException(ApiErrors.message(resp) ?: "افزودن ماده‌ی غذایی انجام نشد"))
            val food = resp.body()?.food
                ?: return Result.failure(IllegalStateException("افزودن ماده‌ی غذایی انجام نشد"))
            readCache.refreshOne(CacheKeys.FOODS)
            Result.success(food)
        } catch (e: Exception) {
            Result.failure(IllegalStateException("بدون اینترنت نمی‌توان ماده‌ی غذایی اضافه کرد"))
        }
    }

    /** حذف ماده‌ی غذایی (مربی/مدیر)؛ بعد از موفقیت کش بانک تازه می‌شود */
    suspend fun deleteFood(id: Int): Result<Unit> {
        return try {
            val resp = api.deleteFood(id)
            if (!resp.isSuccessful) return Result.failure(IllegalStateException(ApiErrors.message(resp) ?: "حذف ماده‌ی غذایی انجام نشد"))
            readCache.refreshOne(CacheKeys.FOODS)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(IllegalStateException("بدون اینترنت نمی‌توان ماده‌ی غذایی را حذف کرد"))
        }
    }
}
