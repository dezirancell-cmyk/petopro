package ir.petropro.app.data

import ir.petropro.app.network.ApiErrors
import ir.petropro.app.network.ApiService
import ir.petropro.app.network.SettingsAiKeyRequest
import ir.petropro.app.network.SettingsAiKeyResponse
import ir.petropro.app.network.SettingsAiToggleRequest
import ir.petropro.app.network.SettingsAthleteDto
import ir.petropro.app.network.SettingsBrandingResponse
import ir.petropro.app.network.SettingsResetCategoryDto
import ir.petropro.app.network.SettingsResetDataRequest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody

/** تنظیمات عمومی مدیر — endpointهای /api/settings وب (RENDERERS.settings در app_js.js:2308). */
class SettingsRepository(private val api: ApiService) {
    data class SettingsBundle(
        val branding: SettingsBrandingResponse,
        val aiKey: SettingsAiKeyResponse,
        val athletes: List<SettingsAthleteDto>,
        val categories: List<SettingsResetCategoryDto>,
    )

    /** هر چهار GET اولیه‌ی صفحه‌ی تنظیمات وب (app_js.js:2312). */
    suspend fun loadAll(): Result<SettingsBundle> {
        return try {
            val brandingResp = api.settingsBranding()
            val branding = (if (brandingResp.isSuccessful) brandingResp.body() else null)
                ?: return Result.failure(IllegalStateException(ApiErrors.message(brandingResp) ?: "دریافت تنظیمات انجام نشد"))
            val aiResp = api.settingsAiKey()
            val aiKey = (if (aiResp.isSuccessful) aiResp.body() else null)
                ?: return Result.failure(IllegalStateException(ApiErrors.message(aiResp) ?: "دریافت وضعیت AI انجام نشد"))
            val athResp = api.settingsAthletes()
            val athletes = (if (athResp.isSuccessful) athResp.body()?.athletes else null)
                ?: return Result.failure(IllegalStateException(ApiErrors.message(athResp) ?: "دریافت ورزشکاران انجام نشد"))
            val optResp = api.settingsResetOptions(null)
            val categories = (if (optResp.isSuccessful) optResp.body()?.categories else null)
                ?: return Result.failure(IllegalStateException(ApiErrors.message(optResp) ?: "دریافت دسته‌های پاکسازی انجام نشد"))
            Result.success(SettingsBundle(branding, aiKey, athletes, categories))
        } catch (e: Exception) {
            Result.failure(IllegalStateException("بدون اینترنت نمی‌توان تنظیمات را گرفت"))
        }
    }

    /**
     * ذخیره‌ی نام/لوگوی باشگاه — POST multipart /api/settings/branding وب؛ وب FormData
     * می‌فرستد (gym_name_fa، gym_name_en، file، یا remove_logo=1 — app_js.js:2501).
     */
    suspend fun saveBranding(
        nameFa: String,
        nameEn: String,
        fileBytes: ByteArray?,
        fileName: String?,
        mimeType: String?,
        removeLogo: Boolean,
    ): Result<SettingsBrandingResponse> {
        return try {
            val nameFaPart = nameFa.toRequestBody("text/plain".toMediaType())
            val nameEnPart = nameEn.toRequestBody("text/plain".toMediaType())
            val filePart = if (!removeLogo && fileBytes != null && fileName != null) {
                MultipartBody.Part.createFormData(
                    "file", fileName,
                    fileBytes.toRequestBody((mimeType ?: "image/png").toMediaType()),
                )
            } else {
                null
            }
            val removePart = if (removeLogo) "1".toRequestBody("text/plain".toMediaType()) else null
            val resp = api.saveSettingsBranding(nameFaPart, nameEnPart, filePart, removePart)
            if (!resp.isSuccessful) return Result.failure(IllegalStateException(ApiErrors.message(resp) ?: "ذخیره تنظیمات انجام نشد"))
            val body = resp.body()
            if (body?.ok != true) return Result.failure(IllegalStateException(body?.error ?: "ذخیره تنظیمات انجام نشد"))
            Result.success(body)
        } catch (e: Exception) {
            Result.failure(IllegalStateException("بدون اینترنت نمی‌توان تنظیمات را ذخیره کرد"))
        }
    }

    /** روشن/خاموش‌کردنِ سراسری AI Coach — POST /api/settings/ai-toggle وب */
    suspend fun toggleAi(enabled: Boolean): Result<Boolean> {
        return try {
            val resp = api.settingsAiToggle(SettingsAiToggleRequest(enabled))
            if (!resp.isSuccessful) return Result.failure(IllegalStateException(ApiErrors.message(resp) ?: "خطا در ذخیره‌ی وضعیت"))
            val body = resp.body()
            if (body?.ok != true) return Result.failure(IllegalStateException(body?.error ?: "خطا در ذخیره‌ی وضعیت"))
            Result.success(body.enabled)
        } catch (e: Exception) {
            Result.failure(IllegalStateException("بدون اینترنت نمی‌توان وضعیت AI را تغییر داد"))
        }
    }

    /** ذخیره/حذف کلید DeepSeek — POST /api/settings/ai-key وب (حذف = api_key خالی) */
    suspend fun saveAiKey(key: String): Result<Unit> {
        return try {
            val resp = api.saveSettingsAiKey(SettingsAiKeyRequest(key))
            if (!resp.isSuccessful) return Result.failure(IllegalStateException(ApiErrors.message(resp) ?: "خطا در ذخیره کلید"))
            if (resp.body()?.ok != true) return Result.failure(IllegalStateException(resp.body()?.error ?: "خطا در ذخیره کلید"))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(IllegalStateException("بدون اینترنت نمی‌توان کلید را ذخیره کرد"))
        }
    }

    /** باطل‌کردن نشست همه‌ی کاربران — POST /api/settings/force-logout-all وب */
    suspend fun forceLogoutAll(): Result<Unit> {
        return try {
            val resp = api.settingsForceLogoutAll()
            if (!resp.isSuccessful) return Result.failure(IllegalStateException(ApiErrors.message(resp) ?: "خطا در اجرای عملیات"))
            if (resp.body()?.ok != true) return Result.failure(IllegalStateException(resp.body()?.error ?: "خطا در اجرای عملیات"))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(IllegalStateException("بدون اینترنت نمی‌توان نشست‌ها را باطل کرد"))
        }
    }

    /** تعداد هر دسته‌ی پاکسازی، با فیلتر ورزشکاران انتخاب‌شده — GET /api/settings/reset-options وب */
    suspend fun resetOptions(athleteIds: List<Int>): Result<List<SettingsResetCategoryDto>> {
        return try {
            val param = athleteIds.takeIf { it.isNotEmpty() }?.joinToString(",")
            val resp = api.settingsResetOptions(param)
            if (!resp.isSuccessful) return Result.failure(IllegalStateException(ApiErrors.message(resp) ?: "دریافت تعداد پاکسازی انجام نشد"))
            Result.success(resp.body()?.categories.orEmpty())
        } catch (e: Exception) {
            Result.failure(IllegalStateException("بدون اینترنت نمی‌توان تعداد پاکسازی را گرفت"))
        }
    }

    /** پاکسازی سوابق — POST /api/settings/reset-data وب */
    suspend fun resetData(categories: List<String>, scope: String, athleteIds: List<Int>): Result<Map<String, Int>> {
        return try {
            val resp = api.settingsResetData(SettingsResetDataRequest(categories, scope, athleteIds))
            if (!resp.isSuccessful) return Result.failure(IllegalStateException(ApiErrors.message(resp) ?: "خطا در پاکسازی"))
            val body = resp.body()
            if (body?.ok != true) return Result.failure(IllegalStateException(body?.error ?: "خطا در پاکسازی"))
            Result.success(body.cleared)
        } catch (e: Exception) {
            Result.failure(IllegalStateException("بدون اینترنت نمی‌توان پاکسازی کرد"))
        }
    }
}
