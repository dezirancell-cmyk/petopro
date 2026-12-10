package ir.petropro.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ir.petropro.app.core.AppContainer
import ir.petropro.app.data.CacheKeys
import ir.petropro.app.network.LicenseCodeDto
import ir.petropro.app.network.LicensePriceDto
import ir.petropro.app.network.LicensePriceItem
import ir.petropro.app.network.MeResponse
import ir.petropro.app.network.UserDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** لایسنس: بخش کاربر (فعال‌سازی با کد) و بخش مدیرکل (قیمت‌ها، تولید و مدیریت کدها). */
class LicenseViewModel(private val c: AppContainer) : ViewModel() {
    val prices = MutableStateFlow<List<LicensePriceDto>>(emptyList())
    val busy = MutableStateFlow(false)
    val notice = MutableStateFlow<String?>(null)
    val error = MutableStateFlow<String?>(null)
    /** با ارتقای نوع کاربری (ورزشکار ← پرو) باید منوها از نو ساخته شوند */
    val roleChanged = MutableStateFlow(false)

    /** کاربر فعلی از کش /api/me — برای نمایش روز باقی‌مانده اشتراک */
    val meUser: StateFlow<UserDto?> = c.readCache.observe(CacheKeys.ME).map { e ->
        parseCached(e?.json, MeResponse.serializer())?.user
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    // ----- مدیرکل -----
    val codes = MutableStateFlow<List<LicenseCodeDto>>(emptyList())
    val unused = MutableStateFlow(0)
    val used = MutableStateFlow(0)
    val filter = MutableStateFlow("all")
    val lastCodes = MutableStateFlow<List<String>>(emptyList())

    fun consumeNotice() { notice.value = null }
    fun consumeError() { error.value = null }
    fun refreshMe() { viewModelScope.launch { c.readCache.refreshOne(CacheKeys.ME) } }

    fun loadPrices() {
        viewModelScope.launch {
            c.licenseRepository.prices().onSuccess { prices.value = it.prices }.onFailure { error.value = it.message }
        }
    }

    fun redeem(code: String, onDone: () -> Unit) {
        viewModelScope.launch {
            busy.value = true
            c.licenseRepository.redeem(code.trim())
                .onSuccess { r ->
                    notice.value = "اشتراک تمدید شد؛ ${ir.petropro.app.core.Formatters.fa(r.addedDays.toString())} روز به اشتراک شما اضافه شد"
                    onDone()
                    c.readCache.refreshOne(CacheKeys.ME)
                    if (r.roleChanged && !r.role.isNullOrBlank()) {
                        c.sessionStore.updateRole(r.role)
                        roleChanged.value = true
                    }
                }
                .onFailure { error.value = it.message }
            busy.value = false
        }
    }

    fun loadCodes() {
        viewModelScope.launch {
            c.licenseRepository.codes(filter.value)
                .onSuccess { codes.value = it.codes; unused.value = it.unused; used.value = it.used }
                .onFailure { error.value = it.message }
        }
    }

    fun setFilter(f: String) { filter.value = f; loadCodes() }

    fun savePrices(items: List<LicensePriceItem>) {
        viewModelScope.launch {
            busy.value = true
            c.licenseRepository.savePrices(items)
                .onSuccess { prices.value = it.prices; notice.value = "قیمت‌ها ذخیره شد" }
                .onFailure { error.value = it.message }
            busy.value = false
        }
    }

    fun create(role: String, months: Int, count: Int, note: String) {
        viewModelScope.launch {
            busy.value = true
            c.licenseRepository.create(role, months, count, note)
                .onSuccess {
                    lastCodes.value = it
                    notice.value = "${ir.petropro.app.core.Formatters.fa(it.size.toString())} کد ساخته شد"
                    loadCodes()
                }
                .onFailure { error.value = it.message }
            busy.value = false
        }
    }

    fun delete(id: Int) {
        viewModelScope.launch {
            c.licenseRepository.delete(id)
                .onSuccess { notice.value = "حذف شد"; loadCodes() }
                .onFailure { error.value = it.message }
        }
    }
}
