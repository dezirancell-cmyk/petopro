package ir.petropro.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.petropro.app.core.faWeekdayShort
import ir.petropro.app.network.CheckinHistoryDayDto
import ir.petropro.app.ui.theme.PetroColors

/** رنگِ HEX سرور (مثل ‎#22c55e) به Color؛ نامعتبر = برند. */
fun hexColor(hex: String?): Color {
    return try {
        val clean = hex?.removePrefix("#") ?: return PetroColors.Brand
        if (clean.length == 6) Color(("FF$clean").toLong(16).toInt()) else PetroColors.Brand
    } catch (e: Exception) {
        PetroColors.Brand
    }
}

/**
 * نوار روندِ ۱۴ روزه‌ی آمادگی وب (readinessTrendHtml در app_js.js:810):
 * میله با رنگِ سرور + حرفِ روزِ هفته؛ آخرین ستون «امروز» است.
 * در صفحه‌ی آمادگی (خودِ کاربر) و در «آنالیز ورزشکاران» (مربی/مدیر، برای ورزشکارِ
 * انتخاب‌شده) یکی است.
 */
@Composable
fun ReadinessTrendCard(days: List<CheckinHistoryDayDto>, modifier: Modifier = Modifier) {
    PetroCard(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TablerIcon("chart-bar", tint = PetroColors.TextDim, size = 20.dp)
            Text("روندِ آمادگی", fontWeight = FontWeight.Bold, color = PetroColors.Text, fontSize = 15.sp)
        }
        Row(
            Modifier.fillMaxWidth().height(54.dp + 20.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            for ((i, d) in days.withIndex()) {
                val isToday = i == days.size - 1
                Column(
                    Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        Modifier.height(54.dp).fillMaxWidth(),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        val h = if (d.score != null) (d.score * 54 / 100).coerceAtLeast(6) else 4
                        Box(
                            Modifier.width(14.dp).height(h.dp)
                                .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp, bottomStart = 2.dp, bottomEnd = 2.dp))
                                .background(if (d.score != null) hexColor(d.color) else PetroColors.Border),
                        )
                    }
                    Text(
                        faWeekdayShort(d.date),
                        fontSize = 10.sp,
                        color = if (isToday) PetroColors.Brand else PetroColors.TextMute,
                        fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.Normal,
                    )
                }
            }
        }
    }
}
