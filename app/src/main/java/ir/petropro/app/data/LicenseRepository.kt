package ir.petropro.app.data

import ir.petropro.app.network.ApiErrors
import ir.petropro.app.network.ApiService
import ir.petropro.app.network.LicenseCodesResponse
import ir.petropro.app.network.LicenseCreateRequest
import ir.petropro.app.network.LicensePriceItem
import ir.petropro.app.network.LicensePricesResponse
import ir.petropro.app.network.LicensePricesUpdateRequest
import ir.petropro.app.network.LicenseRedeemRequest
import ir.petropro.app.network.LicenseRedeemResponse

/** لایسنس — مسیرهای api/license (قیمت‌ها، کدها، فعال‌سازی). همه‌ی خطاهای سرور (۴۰۰/۴۰۴/۴۲۹) با پیام فارسی خودش برمی‌گردد. */
class LicenseRepository(private val api: ApiService) {
    private val offline = "بدون اینترنت امکان انجام این کار نیست"

    suspend fun prices(): Result<LicensePricesResponse> = try {
        val r = api.licensePrices()
        val b = r.body()
        if (r.isSuccessful && b?.ok == true) Result.success(b) else Result.failure(IllegalStateException(b?.error ?: ApiErrors.message(r) ?: "دریافت قیمت‌ها انجام نشد"))
    } catch (e: Exception) { Result.failure(IllegalStateException(offline)) }

    suspend fun savePrices(items: List<LicensePriceItem>): Result<LicensePricesResponse> = try {
        val r = api.saveLicensePrices(LicensePricesUpdateRequest(items))
        val b = r.body()
        if (r.isSuccessful && b?.ok == true) Result.success(b) else Result.failure(IllegalStateException(b?.error ?: ApiErrors.message(r) ?: "ذخیره‌ی قیمت‌ها انجام نشد"))
    } catch (e: Exception) { Result.failure(IllegalStateException(offline)) }

    suspend fun codes(status: String): Result<LicenseCodesResponse> = try {
        val r = api.licenseCodes(status)
        val b = r.body()
        if (r.isSuccessful && b?.ok == true) Result.success(b) else Result.failure(IllegalStateException(b?.error ?: ApiErrors.message(r) ?: "دریافت کدها انجام نشد"))
    } catch (e: Exception) { Result.failure(IllegalStateException(offline)) }

    suspend fun create(role: String, months: Int, count: Int, note: String): Result<List<String>> = try {
        val r = api.createLicenseCodes(LicenseCreateRequest(role, months, count, note))
        val b = r.body()
        if (r.isSuccessful && b?.ok == true) Result.success(b.codes) else Result.failure(IllegalStateException(b?.error ?: ApiErrors.message(r) ?: "ساخت کد انجام نشد"))
    } catch (e: Exception) { Result.failure(IllegalStateException(offline)) }

    suspend fun delete(id: Int): Result<Unit> = try {
        val r = api.deleteLicenseCode(id)
        val b = r.body()
        if (r.isSuccessful && b?.ok == true) Result.success(Unit) else Result.failure(IllegalStateException(b?.error ?: ApiErrors.message(r) ?: "حذف کد انجام نشد"))
    } catch (e: Exception) { Result.failure(IllegalStateException(offline)) }

    suspend fun redeem(code: String): Result<LicenseRedeemResponse> = try {
        val r = api.redeemLicense(LicenseRedeemRequest(code))
        val b = r.body()
        if (r.isSuccessful && b?.ok == true) Result.success(b) else Result.failure(IllegalStateException(b?.error ?: ApiErrors.message(r) ?: "فعال‌سازی کد انجام نشد"))
    } catch (e: Exception) { Result.failure(IllegalStateException(offline)) }
}
