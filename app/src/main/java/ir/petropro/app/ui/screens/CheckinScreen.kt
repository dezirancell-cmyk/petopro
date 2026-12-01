package ir.petropro.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.petropro.app.core.DELOAD_SIGNAL_LABELS
import ir.petropro.app.core.Formatters
import ir.petropro.app.core.READINESS_FIELDS
import ir.petropro.app.core.TimeUtils
import ir.petropro.app.core.faWeekdayShort
import ir.petropro.app.database.CheckinEntity
import ir.petropro.app.ui.CheckinViewModel
import ir.petropro.app.ui.ReadinessViewModel
import ir.petropro.app.ui.ViewModelFactory
import ir.petropro.app.ui.components.PetroCard
import ir.petropro.app.ui.components.TablerIcon
import ir.petropro.app.ui.theme.PetroColors

/**
 * صفحه‌ی آمادگی وب (renderReadinessPage در app_js.js:876):
 * هدر + بنر Deload (فقط وقتی recommended) + کارت نتیجه (همیشه؛ حالت خالی «— / هنوز ثبت نشده»)
 * + روند ۱۴ روزه با حروف روز هفته + فرم با دکمه‌های ۱ تا ۵ و استپر خواب و چیپ درد
 * + دکمه‌ی ثبت با گرادیان سبز→آبی + کارت اطلاعاتی. فیلد «یادداشت» در این صفحه‌ی وب نیست.
 */
@Composable
fun CheckinScreen(factory: ViewModelFactory) {
    val vm: CheckinViewModel = viewModel(factory = factory)
    val savedCheckin by vm.today.collectAsStateWithLifecycle()
    val readinessVm: ReadinessViewModel = viewModel(factory = factory)
    val readinessToday by readinessVm.today.collectAsStateWithLifecycle()
    val trend by readinessVm.history.collectAsStateWithLifecycle()
    val deload by readinessVm.deload.collectAsStateWithLifecycle()

    var sleep by remember { mutableStateOf("7") }
    var fieldValues by remember { mutableStateOf(List(READINESS_FIELDS.size) { 3 }) }
    var painOn by remember { mutableStateOf(false) }
    var pain by remember { mutableIntStateOf(0) }
    var error by remember { mutableStateOf<String?>(null) }
    var prefilled by remember { mutableStateOf(false) }

    LaunchedEffect(savedCheckin) {
        val c = savedCheckin
        if (c != null && !prefilled) {
            prefilled = true
            sleep = c.sleepHours?.let { Formatters.weight(it) } ?: "7"
            fieldValues = listOf(c.sleepQuality, c.energy, c.fatigue, c.stress, c.soreness)
                .map { if (it in 1..5) it else 3 }
            painOn = c.painLevel > 0
            pain = c.painLevel.coerceIn(0, 10)
        }
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TablerIcon("heartbeat", tint = PetroColors.Brand, size = 22.dp)
                    Text("آمادگی تمرین امروز", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = PetroColors.Text)
                }
                Text("وضعیت امروزت را ثبت کن تا بهترین پیشنهاد را دریافت کنی.", color = PetroColors.TextDim, fontSize = 13.sp)
            }
        }

        // بنر Deload وب — فقط وقتی سرور recommended=true برگرداند
        if (deload?.recommended == true) {
            item {
                DeloadBanner(deload!!.message, deload!!.signals)
            }
        }

        // کارت نتیجه‌ی وب (readinessResultHtml) — همیشه نشان داده می‌شود
        item {
            ReadinessResultCard(
                readiness = readinessToday?.readiness,
                serverCheckin = readinessToday?.checkin,
                localCheckin = savedCheckin,
            )
        }

        // روند ۱۴ روزه‌ی وب (readinessTrendHtml): میله با رنگ سرور + حرف روز هفته
        if (trend.isNotEmpty()) {
            item {
                PetroCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TablerIcon("chart-bar", tint = PetroColors.TextDim, size = 20.dp)
                        Text("روندِ آمادگی", fontWeight = FontWeight.Bold, color = PetroColors.Text, fontSize = 15.sp)
                    }
                    Row(
                        Modifier.fillMaxWidth().height(54.dp + 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        for ((i, d) in trend.withIndex()) {
                            val isToday = i == trend.size - 1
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
        }

        item {
            PetroCard {
                // مدت خواب — استپر وب (req-number، گام ۰٫۵، پیش‌فرض ۷)
                ReadinessRowLabel("clock", "مدتِ خواب (ساعت)", "#8b7cf6")
                SleepStepper(
                    value = sleep,
                    onValueChange = { sleep = it },
                    onMinus = {
                        val v = Formatters.normalizeDigits(sleep).toDoubleOrNull()
                        sleep = Formatters.weight(((v ?: 7.0) - 0.5).coerceAtLeast(0.0))
                    },
                    onPlus = {
                        val v = Formatters.normalizeDigits(sleep).toDoubleOrNull()
                        sleep = Formatters.weight(((v ?: 7.0) + 0.5).coerceAtMost(24.0))
                    },
                )
                // ۵ فیلد با دکمه‌های ۱ تا ۵ وب (tap-scale، پیش‌فرض ۳)
                for ((index, field) in READINESS_FIELDS.withIndex()) {
                    Row(
                        Modifier.fillMaxWidth().padding(top = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ReadinessRowLabel(field.icon, field.label, field.colorHex)
                        TapScale(
                            value = fieldValues.getOrNull(index) ?: 3,
                            color = hexColor(field.colorHex),
                            onSelect = { v ->
                                fieldValues = fieldValues.toMutableList().also { it[index] = v }
                            },
                        )
                    }
                }
                // چیپ درد وب (pain-toggle-chip) + اسلایدر شدت درد فقط وقتی «دارم»
                Row(
                    Modifier.fillMaxWidth().padding(top = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ReadinessRowLabel("alert-triangle", "درد یا آسیب دارم", "#ff5c72")
                    PainToggleChip(on = painOn, onToggle = { painOn = !painOn })
                }
                if (painOn) {
                    Row(
                        Modifier.fillMaxWidth().padding(top = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("شدتِ درد (۰ تا ۱۰)", color = PetroColors.Text, fontSize = 14.sp)
                        Text(
                            pain.toString(),
                            color = PetroColors.Red, fontWeight = FontWeight.Bold, fontSize = 14.sp,
                        )
                    }
                    Slider(
                        value = pain.toFloat(), onValueChange = { pain = it.toInt() },
                        valueRange = 0f..10f, steps = 9,
                        colors = SliderDefaults.colors(
                            thumbColor = PetroColors.Red, activeTrackColor = PetroColors.Red,
                            inactiveTrackColor = PetroColors.Border,
                        ),
                    )
                }
                error?.let { Text(it, color = PetroColors.Red, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp)) }
                savedCheckin?.let {
                    Text(
                        if (it.dirty) "ذخیره شد و پس از اتصال ارسال می‌شود" else "ذخیره و ارسال شد",
                        color = PetroColors.Green, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp),
                    )
                }
                // دکمه‌ی ثبت وب (.readiness-submit-btn): گرادیان سبز→آبی، تمام‌عرض
                Box(
                    Modifier.fillMaxWidth().padding(top = 14.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(Brush.linearGradient(listOf(PetroColors.Green, PetroColors.Brand)))
                        .clickable {
                            val raw = Formatters.normalizeDigits(sleep)
                            val hours = raw.toDoubleOrNull()
                            if (raw.isNotEmpty() && (hours == null || hours < 0.0 || hours > 24.0)) {
                                error = "ساعات خواب باید عددی بین ۰ تا ۲۴ باشد"
                            } else {
                                error = null
                                vm.save(
                                    CheckinEntity(
                                        date = TimeUtils.todayTehran(), sleepHours = hours,
                                        sleepQuality = fieldValues.getOrNull(0) ?: 3,
                                        energy = fieldValues.getOrNull(1) ?: 3,
                                        fatigue = fieldValues.getOrNull(2) ?: 3,
                                        stress = fieldValues.getOrNull(3) ?: 3,
                                        soreness = fieldValues.getOrNull(4) ?: 3,
                                        painLevel = if (painOn) pain else 0,
                                        note = null, dirty = true,
                                    ),
                                )
                                readinessVm.refresh()
                            }
                        }
                        .padding(vertical = 13.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TablerIcon("check", tint = Color.White, size = 18.dp)
                        Text("ثبتِ آمادگیِ امروز", color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }

        item {
            PetroCard {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TablerIcon("shield-check", tint = PetroColors.Brand, size = 22.dp)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("چرا ثبتِ آمادگی مهم است؟", color = PetroColors.Text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(
                            "با ثبتِ روزانه‌ی وضعیتِ بدن، برنامه‌ی تمرینیِ دقیق‌تری دریافت می‌کنی و از ریسکِ بیش‌فشاری جلوگیری می‌شود.",
                            color = PetroColors.TextDim, fontSize = 13.sp,
                        )
                    }
                }
            }
        }
    }
}

/** کارت نتیجه‌ی وب (readinessResultHtml): حلقه سمت راست + ستون وضعیت سمت چپ */
@Composable
private fun ReadinessResultCard(
    readiness: ir.petropro.app.network.ReadinessDto?,
    serverCheckin: ir.petropro.app.network.CheckinValuesDto?,
    localCheckin: CheckinEntity?,
) {
    var detailsOpen by remember { mutableStateOf(false) }
    PetroCard {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            ReadinessRing(readiness?.score, readiness?.color)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (readiness == null) {
                    Text(
                        "برای دریافتِ پیشنهادِ امروز، پایین را کامل کن و ثبت بزن.",
                        color = PetroColors.TextDim, fontSize = 13.sp,
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.size(8.dp).clip(RoundedCornerShape(99.dp)).background(hexColor(readiness.color)))
                        Text(
                            "وضعیت: ${readiness.bandLabel ?: ""}",
                            color = PetroColors.Text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                        )
                        if (readiness.painFlag) {
                            Row(
                                Modifier.clip(RoundedCornerShape(99.dp)).background(PetroColors.Red.copy(alpha = 0.18f)).padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                TablerIcon("alert-triangle", tint = PetroColors.Red, size = 13.dp)
                                Text("با احتسابِ درد", color = PetroColors.Red, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    readiness.advice?.let { Text(it, color = PetroColors.TextDim, fontSize = 13.sp) }
                    val details = readinessDetails(serverCheckin, localCheckin)
                    if (details.isNotEmpty()) {
                        Row(
                            Modifier.clickable { detailsOpen = !detailsOpen },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            TablerIcon(if (detailsOpen) "chevron-up" else "chevron-down", tint = PetroColors.Brand, size = 16.dp)
                            Text("جزئیات بیشتر", color = PetroColors.Brand, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                        if (detailsOpen) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                for ((label, value) in details) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(label, color = PetroColors.TextDim, fontSize = 13.sp)
                                        Text(value, color = PetroColors.Text, fontSize = 13.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** ردیف‌های «جزئیات بیشتر» وب: هر فیلد «X از ۵»، خواب، درد و توضیح */
private fun readinessDetails(
    server: ir.petropro.app.network.CheckinValuesDto?,
    local: CheckinEntity?,
): List<Pair<String, String>> {
    val out = mutableListOf<Pair<String, String>>()
    val fields = listOf(
        server?.sleepQuality ?: local?.sleepQuality,
        server?.energy ?: local?.energy,
        server?.fatigue ?: local?.fatigue,
        server?.stress ?: local?.stress,
        server?.soreness ?: local?.soreness,
    )
    for ((i, f) in READINESS_FIELDS.withIndex()) {
        val v = fields.getOrNull(i)
        if (v != null && v in 1..5) out += f.label to "${v} از ۵"
    }
    val sleep = server?.sleepHours ?: local?.sleepHours
    if (sleep != null) out += "مدتِ خواب" to "${Formatters.weight(sleep)} ساعت"
    val pain = server?.painLevel ?: local?.painLevel
    if (pain != null && pain > 0) out += "شدتِ درد" to "${pain} از ۱۰"
    val note = server?.note ?: local?.note
    if (!note.isNullOrBlank()) out += "توضیح" to note
    return out
}

/** حلقه‌ی نمره‌ی آمادگی — همان حلقه‌ی SVG وب با رنگ باند سرور؛ null یعنی هنوز ثبت نشده */
@Composable
private fun ReadinessRing(score: Int?, colorHex: String?) {
    val color = hexColor(colorHex)
    Box(Modifier.size(140.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 12.dp.toPx()
            drawArc(Color(0xFF2A3550), -90f, 360f, false, style = Stroke(stroke))
            if ((score ?: 0) > 0) drawArc(color, -90f, 3.6f * score!!, false, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (score == null) {
                Text("—", fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, color = PetroColors.Text)
                Text("هنوز ثبت نشده", fontSize = 12.sp, color = PetroColors.TextDim)
            } else {
                Text(score.toString(), fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, color = PetroColors.Text)
                Text("از ۱۰۰", fontSize = 12.sp, color = PetroColors.TextDim)
            }
        }
    }
}

/** بنر Deload وب — فقط وقتی recommended=true */
@Composable
private fun DeloadBanner(message: String?, signals: Map<String, Boolean>) {
    var showWhy by remember { mutableStateOf(false) }
    PetroCard {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TablerIcon("battery-automotive", tint = PetroColors.Yellow, size = 24.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Deload توصیه می‌شود", color = PetroColors.Text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                message?.let { Text(it, color = PetroColors.TextDim, fontSize = 13.sp) }
                Row(
                    Modifier.clickable { showWhy = !showWhy },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    TablerIcon("help-circle", tint = PetroColors.Brand, size = 16.dp)
                    Text("کدام نشانه‌ها؟", color = PetroColors.Brand, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
                if (showWhy) {
                    val active = signals.filter { it.value }.mapNotNull { DELOAD_SIGNAL_LABELS[it.key] }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        for (label in active) {
                            Text("• $label", color = PetroColors.TextDim, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

private fun hexColor(hex: String?): Color {
    return try {
        val clean = hex?.removePrefix("#") ?: return PetroColors.Brand
        if (clean.length == 6) Color(("FF$clean").toLong(16).toInt()) else PetroColors.Brand
    } catch (e: Exception) {
        PetroColors.Brand
    }
}

/** برچسب ردیف فرم آمادگی وب: آیکون رنگی + متن */
@Composable
private fun ReadinessRowLabel(icon: String, label: String, colorHex: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TablerIcon(icon, tint = hexColor(colorHex), size = 20.dp)
        Text(label, color = PetroColors.Text, fontSize = 14.sp)
    }
}

/** دکمه‌های ۱ تا ۵ وب (.tap-scale-btn): ۳۲dp، انتخاب‌شده با رنگ ردیف */
@Composable
private fun TapScale(value: Int, color: Color, onSelect: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (n in 1..5) {
            val selected = n == value
            Box(
                Modifier.size(32.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (selected) color else PetroColors.Panel2)
                    .border(1.5.dp, if (selected) color else PetroColors.Border, RoundedCornerShape(9.dp))
                    .clickable { onSelect(n) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    n.toString(),
                    color = if (selected) Color.White else PetroColors.TextDim,
                    fontSize = 13.sp, fontWeight = FontWeight.ExtraBold,
                )
            }
        }
    }
}

/** استپر خواب وب (.req-number): دکمه‌ی − | مقدار قابل‌تایپ | دکمه‌ی + */
@Composable
private fun SleepStepper(value: String, onValueChange: (String) -> Unit, onMinus: () -> Unit, onPlus: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(8.dp)).background(PetroColors.Panel2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.clickable(onClick = onMinus).padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) { Text("−", color = PetroColors.Text, fontSize = 18.sp, fontWeight = FontWeight.Bold) }
        BasicTextField(
            value = value,
            onValueChange = { onValueChange(it.filter { c -> c.isDigit() || c == '.' || c == '٫' || c == '،' }) },
            singleLine = true,
            textStyle = androidx.compose.ui.text.TextStyle(
                color = PetroColors.Text, fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
            ),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            cursorBrush = SolidColor(PetroColors.Brand),
            modifier = Modifier.width(64.dp),
        )
        Box(
            Modifier.clickable(onClick = onPlus).padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) { Text("+", color = PetroColors.Text, fontSize = 18.sp, fontWeight = FontWeight.Bold) }
    }
}

/** چیپ درد وب (.pain-toggle-chip): «ندارم» / «دارم» — فعال قرمز */
@Composable
private fun PainToggleChip(on: Boolean, onToggle: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(9.dp))
            .background(if (on) PetroColors.Red else PetroColors.Panel2)
            .border(1.5.dp, if (on) PetroColors.Red else PetroColors.Border, RoundedCornerShape(9.dp))
            .clickable(onClick = onToggle)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            if (on) "دارم" else "ندارم",
            color = if (on) Color.White else PetroColors.TextDim,
            fontSize = 13.sp, fontWeight = FontWeight.ExtraBold,
        )
    }
}
