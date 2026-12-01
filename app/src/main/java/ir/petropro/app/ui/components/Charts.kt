package ir.petropro.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.petropro.app.ui.theme.PetroColors
import kotlinx.coroutines.delay

/** مقدار هر ستون؛ null یعنی «بدون داده» (ستون باریک خاکستری، مثل وب) */
data class Bar(val label: String, val value: Double?)

/** نمودار میله‌ای ساده با Compose (بدون کتابخانه). بیش از ۱۲ ستون → اسکرول افقی، مثل وب. */
@Composable
fun BarChart(
    bars: List<Bar>, maxValue: Double, valueText: (Double) -> String,
    modifier: Modifier = Modifier, chartHeight: Dp = 130.dp, barColor: Color = PetroColors.Brand,
    gradient: Boolean = false, scrollToEnd: Boolean = false,
) {
    val scrollState = rememberScrollState()
    val scroll = bars.size > 12
    // وب وقتی بیش از ۱۲ هفته هست، تا آخرین هفته‌ی پُر اسکرول می‌کند (scrollIntoView).
    LaunchedEffect(scroll, bars.size) {
        if (scroll && scrollToEnd) {
            delay(100)
            scrollState.scrollTo(scrollState.maxValue)
        }
    }
    val rowModifier = (if (scroll) modifier.horizontalScroll(scrollState) else modifier).fillMaxWidth()
    Row(rowModifier.height(chartHeight + 44.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for (b in bars) {
            val colModifier = (if (scroll) Modifier.width(30.dp) else Modifier.weight(1f)).fillMaxHeight()
            Column(colModifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                val v = b.value
                if (v != null) Text(valueText(v), fontSize = 9.sp, color = PetroColors.TextDim, maxLines = 1)
                val frac = if (v == null || maxValue <= 0) 0f else (v / maxValue).coerceIn(0.0, 1.0).toFloat()
                Box(
                    Modifier.fillMaxWidth().height(maxOf(2.dp, chartHeight * frac)).clip(RoundedCornerShape(4.dp))
                        .then(
                            if (v == null) Modifier.background(PetroColors.Border)
                            else if (gradient) Modifier.background(Brush.verticalGradient(listOf(PetroColors.Brand, PetroColors.Brand2)))
                            else Modifier.background(barColor)
                        )
                )
                Text(b.label, fontSize = 10.sp, color = PetroColors.TextMute, maxLines = 1)
            }
        }
    }
}

/** نوار افقیِ درصد/مقدار (برای پیشرفت برنامه‌ها و حجم عضلات) */
@Composable
fun HBar(fraction: Float, modifier: Modifier = Modifier, color: Color = PetroColors.Brand) {
    Box(modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(PetroColors.Border)) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).height(8.dp).clip(RoundedCornerShape(4.dp)).background(color))
    }
}
