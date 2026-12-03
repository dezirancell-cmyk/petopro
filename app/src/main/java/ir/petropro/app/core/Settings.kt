package ir.petropro.app.core

/**
 * تنظیمات عمومی مدیر — RENDERERS.settings وب (app_js.js:2308) + endpointهای /api/settings
 * در app_py.py:3442: متن‌های تأیید پاکسازی، وضعیت کلید AI، و اعتبارسنجی پسوند لوگو.
 */

/** متن دامنه‌ی پاکسازی در دیالوگ تأیید اول (app_js.js:2578). */
fun settingsScopeText(scope: String, athleteCount: Int): String = if (scope == "selected") {
    "برای $athleteCount ورزشکار انتخاب‌شده"
} else {
    "برای همه‌ی ورزشکاران"
}

/** متن کامل دیالوگ تأیید اول پاکسازی (app_js.js:2584). */
fun settingsResetConfirmText(labels: List<String>, scope: String, athleteCount: Int): String {
    return "با این کار، سوابق زیر ${settingsScopeText(scope, athleteCount)} برای همیشه پاک می‌شود:\n\n— ${labels.joinToString("\n— ")}\n\nاین عمل غیرقابل بازگشت است. ادامه می‌دهید؟"
}

/** متن دیالوگ تأیید دوم پاکسازی (app_js.js:2585). */
const val SETTINGS_RESET_SECOND_CONFIRM = "برای اطمینان کامل: همه‌ی موارد انتخاب‌شده همین الان و برای همیشه حذف شوند؟"

/** تعداد هر دسته‌ی پاکسازی مثل وب: «N مورد» با رقم لاتین (app_js.js:2415). */
fun settingsResetCountLabel(count: Int): String = "$count مورد"

/** برچسب منبع کلید AI در خط وضعیت (app_js.js:2363). */
fun aiKeySourceSuffix(source: String?): String = when (source) {
    "env" -> " — از متغیرِ محیطیِ DEEPSEEK_API_KEY"
    "file" -> " — از فایلِ deepseek_api_key.txt"
    else -> ""
}

/** خط وضعیت کلید AI (app_js.js:2361). */
fun aiKeyStatusText(configured: Boolean, masked: String?, source: String?): String {
    if (!configured) return "کلید هنوز تنظیم نشده"
    val maskedPart = if (!masked.isNullOrBlank()) " ($masked)" else ""
    return "کلید تنظیم شده$maskedPart${aiKeySourceSuffix(source)}"
}

/** پسوندهای مجاز لوگو (BRANDING_ALLOWED_EXT در app_py.py:83). */
fun isBrandingLogoExtensionAllowed(extension: String): Boolean =
    extension.lowercase() in setOf("png", "jpg", "jpeg", "webp", "svg")

/** آدرس گزینه‌های پاکسازی با فیلتر ورزشکاران (app_js.js:2540). */
fun settingsResetOptionsPath(athleteIds: List<Int>): String =
    "/api/settings/reset-options" + if (athleteIds.isNotEmpty()) "?athlete_ids=" + athleteIds.joinToString(",") else ""
