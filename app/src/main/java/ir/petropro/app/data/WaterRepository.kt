package ir.petropro.app.data

import android.content.Context
import ir.petropro.app.core.TimeUtils

/**
 * شمارنده‌ی لیوان آب — دقیقاً مثل وب: فقط سمت کاربر، بدون سرور و دیتابیس.
 * وب در localStorage با کلید pp_water_<userId>_<today> نگه می‌دارد؛ اینجا SharedPreferences با همان کلید.
 * شمارش روزانه است و هر روز از صفر شروع می‌شود؛ بین وب و اندروید همگام نمی‌شود (وب هم endpoint ندارد).
 */
class WaterRepository(context: Context) {
    private val prefs = context.getSharedPreferences("petropro_water", Context.MODE_PRIVATE)

    fun count(userId: Int): Int {
        val key = "pp_water_${userId}_${TimeUtils.todayTehran()}"
        return prefs.getInt(key, 0)
    }

    /** +۱ لیوان؛ مقدار جدید را برمی‌گرداند */
    fun increment(userId: Int): Int {
        val key = "pp_water_${userId}_${TimeUtils.todayTehran()}"
        val next = count(userId) + 1
        prefs.edit().putInt(key, next).apply()
        return next
    }
}
