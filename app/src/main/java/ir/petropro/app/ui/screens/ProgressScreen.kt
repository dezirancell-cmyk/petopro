package ir.petropro.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.petropro.app.core.Formatters
import ir.petropro.app.network.WeekDto
import ir.petropro.app.ui.ProgressViewModel
import ir.petropro.app.ui.ViewModelFactory
import ir.petropro.app.ui.components.Bar
import ir.petropro.app.ui.components.BarChart
import ir.petropro.app.ui.components.EmptyState
import ir.petropro.app.ui.components.HBar
import ir.petropro.app.ui.components.PetroCard
import ir.petropro.app.ui.components.PrimaryButton
import ir.petropro.app.ui.components.SecondaryButton
import ir.petropro.app.ui.theme.PetroColors
import java.time.LocalDate
import ir.petropro.app.core.TimeUtils

private enum class WeekMetric(val label: String, val unit: String) {
    PCT("درصد انجام", "٪"), SETS("تعداد ست", ""), TONNAGE("تناژ", " kg"), WEIGHT("وزن بدن", " kg");

    fun value(w: WeekDto): Double? = when (this) {
        PCT -> w.pct?.toDouble()
        SETS -> w.totalSets?.toDouble()
        TONNAGE -> w.totalTonnage.takeIf { it > 0 }
        WEIGHT -> w.bodyWeightKg
    }
}

/** «پیشرفت من» — همان اطلاعات وب (/api/progress, /api/weeks, /api/progress/muscles) از کشِ آفلاین */
@Composable
fun ProgressScreen(factory: ViewModelFactory) {
    val vm: ProgressViewModel = viewModel(factory = factory)
    val ui by vm.ui.collectAsStateWithLifecycle()
    var metric by remember { mutableStateOf(WeekMetric.PCT) }
    val progress = ui.progress

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (progress == null) {
            item { EmptyState("هنوز اطلاعات پیشرفت دریافت نشده است. پس از اتصال به اینترنت همگام‌سازی کنید.") }
            return@LazyColumn
        }
        ui.fetchedAt?.let { item { Text("آخرین به‌روزرسانی: ${Formatters.jalaliDateTime(it)}", color = PetroColors.TextMute, fontSize = 12.sp) } }

        item {
            PetroCard {
                Text("پیشرفت کلی دوره", color = PetroColors.TextDim, fontSize = 13.sp)
                Text(Formatters.fa("${progress.overallPct}٪"), fontSize = 34.sp, fontWeight = FontWeight.Bold, color = PetroColors.Brand)
                HBar(progress.overallPct / 100f)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Stat("جلسه‌ی انجام‌شده", Formatters.fa(progress.totalDone.toString()))
                    Stat("هفته‌ی ثبت‌شده", Formatters.fa(ui.weeks.size.toString()))
                    Stat("رکوردهای جدید", Formatters.fa(ui.weeks.sumOf { it.prCount }.toString()))
                }
            }
        }

        item {
            PetroCard {
                Text("فعالیت ۲۸ روز اخیر", fontWeight = FontWeight.Bold, color = PetroColors.Text)
                val counts = progress.byDate.associate { it.date to it.count }
                val today = LocalDate.parse(TimeUtils.todayTehran())
                val bars = (27 downTo 0).map { back ->
                    val d = today.minusDays(back.toLong())
                    val c = counts[d.toString()] ?: 0
                    Bar(if (back % 7 == 0) Formatters.fa(d.dayOfMonth.toString()) else "", if (c > 0) c.toDouble() else null)
                }
                BarChart(bars, maxValue = (counts.values.maxOrNull() ?: 1).coerceAtLeast(1).toDouble(), valueText = { Formatters.fa(it.toInt().toString()) })
            }
        }

        if (progress.programsProgress.isNotEmpty()) {
            item {
                PetroCard {
                    Text("پیشرفت برنامه‌های فعال", fontWeight = FontWeight.Bold, color = PetroColors.Text)
                    for (p in progress.programsProgress) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(p.title, color = PetroColors.Text, fontSize = 14.sp, modifier = Modifier.weight(1f))
                            Text(Formatters.fa("${p.pct}٪"), color = PetroColors.Brand, fontWeight = FontWeight.Bold)
                        }
                        HBar(p.pct / 100f)
                    }
                }
            }
        }

        item {
            PetroCard {
                Text("روند هفتگی", fontWeight = FontWeight.Bold, color = PetroColors.Text)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (m in WeekMetric.values()) {
                        if (m == metric) PrimaryButton(m.label, onClick = { metric = m }, modifier = Modifier.weight(1f))
                        else SecondaryButton(m.label, onClick = { metric = m }, modifier = Modifier.weight(1f))
                    }
                }
                if (ui.weeks.isEmpty()) {
                    Text("هنوز هفته‌ای ثبت نشده است", color = PetroColors.TextDim, fontSize = 13.sp)
                } else {
                    val maxWeek = ui.weeks.maxOf { it.weekNumber }
                    val byNum = ui.weeks.associateBy { it.weekNumber }
                    // مثل وب: حداقل ۱۲ ستون تا عرض پر شود
                    val bars = (1..maxOf(12, maxWeek)).map { n ->
                        Bar(Formatters.fa(n.toString()), byNum[n]?.let { metric.value(it) })
                    }
                    val maxVal = if (metric == WeekMetric.PCT) 100.0 else (bars.mapNotNull { it.value }.maxOrNull() ?: 1.0)
                    BarChart(bars, maxVal, valueText = { Formatters.faNum(it) })
                }
            }
        }

        val muscles = ui.muscles?.muscles.orEmpty().filter { it.sets > 0 }
        if (muscles.isNotEmpty()) {
            item {
                PetroCard {
                    Text("حجم تمرین هر عضله (۷ روز اخیر)", fontWeight = FontWeight.Bold, color = PetroColors.Text)
                    val maxSets = (ui.muscles?.maxSets ?: 0).coerceAtLeast(muscles.maxOf { it.sets }).coerceAtLeast(1)
                    for (m in muscles) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(m.labelFa.ifBlank { m.key }, color = PetroColors.Text, fontSize = 14.sp)
                            Text("${Formatters.fa(m.sets.toString())} ست", color = PetroColors.TextDim, fontSize = 13.sp)
                        }
                        HBar(m.sets / maxSets.toFloat(), color = PetroColors.Green)
                    }
                }
            }
        }
    }
}

@Composable
private fun Stat(label: String, value: String) {
    androidx.compose.foundation.layout.Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = PetroColors.Text)
        Text(label, fontSize = 11.sp, color = PetroColors.TextDim)
    }
}
