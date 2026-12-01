package ir.petropro.app.core

/**
 * ریاضیِ خالصِ صفحه‌های غذایی وب (macroBarHtml، drawMealItems، recalcDietItem در app.js) —
 * بدون وابستگی به Compose تا در تست واحد قابل‌بررسی باشد.
 */
object DietGauges {
    /** گرد کردن به ۱ رقم اعشار مثل Math.round(x*10)/10 وب */
    fun round1(v: Double): Double = Math.round(v * 10) / 10.0

    /** درصدِ macroBarHtml: گردِ (مقدار/هدف×۱۰۰)؛ بدون هدف = ۰ */
    fun macroPct(value: Double, target: Double?): Int =
        if (target != null && target > 0) Math.round(value / target * 100).toInt() else 0

    /** زاویه‌ی پر شدنِ نیم‌حلقه (۱۸۰ درجه کامل) با سقف ۱۰۰٪ مثل macroBarHtml */
    fun gaugeSweepDeg(pct: Int): Float = 180f * pct.coerceIn(0, 100) / 100f

    /**
     * ماکروی یک قلم غذا از مقادیر per-100g و مقدار گرم — مثل drawMealItems (سازنده)
     * و recalcDietItem (پیشنهاد): هر چهار مقدار با ۱ رقم اعشار؛ کالری در چیپ به عدد صحیح
     * گرد می‌شود (Math.round) که با round1 برابر است.
     */
    fun itemMacros(calPer100: Double, proPer100: Double, carbPer100: Double, fatPer100: Double, amountG: Double): DoubleArray {
        val k = amountG / 100.0
        return doubleArrayOf(round1(calPer100 * k), round1(proPer100 * k), round1(carbPer100 * k), round1(fatPer100 * k))
    }

    /** مجموع کالری یک وعده از ماکروهای قلم‌ها (مثل mealKcal در baSuggest) — عدد صحیح */
    fun mealKcal(itemCalories: List<Double>): Int = Math.round(itemCalories.sum()).toInt()

    /** واحد پیش‌فرض یک غذا (dietItemUnitG): default_amount_g یا ۱۰۰ */
    fun unitG(defaultAmountG: Double?): Double = if (defaultAmountG != null && defaultAmountG > 0) defaultAmountG else 100.0

    /** تعداد واحد از روی مقدار گرم (مثل init شدن it.qty در drawMealItems) */
    fun qtyFor(amountG: Double, unit: Double): Double =
        if (unit > 0) Math.round(amountG / unit * 100) / 100.0 else 1.0

    /** مقدار گرم از روی تعداد واحد (مثل دکمه‌های ± تعداد در سازنده) */
    fun amountForQty(qty: Double, unit: Double): Double = Math.round(unit * qty).toDouble()
}
