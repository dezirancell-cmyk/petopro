package ir.petropro.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.petropro.app.core.DietGauges
import ir.petropro.app.core.Formatters
import ir.petropro.app.ui.theme.PetroColors

/**
 * اجزای مشترک صفحه‌های غذایی وب — از روی app.js / css.css نسخه‌ی ۵۱۳ و اسکرین‌شات‌های وب زنده:
 * نیم‌حلقه‌ی ماکرو (macroBarHtml)، ردیف قلم غذا (diet-item-row)، سربرگ وعده (.meal-head).
 * اعداد در چیپ‌ها و حلقه‌ها لاتین‌اند (مثل وب)؛ فقط ورودیِ مقدار گرم در اسکرین‌شات‌های زنده
 * ارقام فارسی نشان می‌دهد (اینپوت type=number مرورگر در لوکال فارسی) و همان‌جا فارسی است.
 */

/** نیم‌حلقه‌ی ماکرو عین macroBarHtml: قوس ۱۸۰ درجه، مقدار/هدف، واحد، پاصفحه با آیکون و درصد */
@Composable
fun MacroGaugeCard(
    label: String,
    value: Double,
    target: Double?,
    unit: String,
    color: Color,
    icon: String,
    big: Boolean,
    modifier: Modifier = Modifier,
) {
    val pct = DietGauges.macroPct(value, target)
    val sweep = DietGauges.gaugeSweepDeg(pct)
    val wrapMax = if (big) 220.dp else 92.dp
    val valueSize = if (big) 20.sp else 12.sp
    val targetSize = if (big) 14.sp else 9.sp
    val unitSize = if (big) 12.sp else 8.5.sp
    val iconSize = if (big) 26.dp else 16.dp
    val iconFont = if (big) 13.sp else 8.sp
    val footerSize = if (big) 13.sp else 9.sp
    val labelSize = if (big) 12.5.sp else 8.5.sp
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(PetroColors.Bg2)
            .border(1.dp, PetroColors.Border, RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = if (big) 16.dp else 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.fillMaxWidth().widthIn(max = wrapMax).aspectRatio(200f / 112f),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Canvas(Modifier.fillMaxWidth().aspectRatio(200f / 112f)) {
                val w = size.width
                val h = size.height
                val cx = w / 2f
                val cy = h * 100f / 112f
                val r = w * 80f / 200f
                val sw = w * 16f / 200f
                val arcTopLeft = Offset(cx - r, cy - r)
                val arcSize = Size(2 * r, 2 * r)
                drawArc(
                    color = PetroColors.Panel2, startAngle = 180f, sweepAngle = 180f, useCenter = false,
                    topLeft = arcTopLeft, size = arcSize, style = Stroke(width = sw, cap = StrokeCap.Round),
                )
                if (sweep > 0f) {
                    // هاله‌ی نور وب (filter: drop-shadow) — یک قوسِ پهنِ کم‌رنگ زیر قوس اصلی
                    drawArc(
                        color = color.copy(alpha = 0.30f), startAngle = 180f, sweepAngle = sweep, useCenter = false,
                        topLeft = arcTopLeft, size = arcSize, style = Stroke(width = sw * 1.7f, cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = color, startAngle = 180f, sweepAngle = sweep, useCenter = false,
                        topLeft = arcTopLeft, size = arcSize, style = Stroke(width = sw, cap = StrokeCap.Round),
                    )
                }
            }
            Column(
                Modifier.fillMaxWidth().padding(bottom = if (big) 6.dp else 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        Math.round(value).toString(), color = PetroColors.Text,
                        fontSize = valueSize, fontWeight = FontWeight.ExtraBold,
                    )
                    if (target != null && target > 0) {
                        Text(
                            "/ ${Math.round(target)}", color = PetroColors.TextMute,
                            fontSize = targetSize, fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                Text(unit, color = PetroColors.TextDim, fontSize = unitSize)
            }
        }
        HorizontalDivider(color = PetroColors.Border, thickness = 1.dp, modifier = Modifier.padding(top = if (big) 10.dp else 8.dp, bottom = if (big) 8.dp else 5.dp))
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (big) Arrangement.SpaceBetween else Arrangement.Center,
        ) {
            Text(label, color = PetroColors.TextDim, fontSize = labelSize)
            if (!big) Spacer(Modifier.width(4.dp))
            Box(
                Modifier.size(iconSize).clip(RoundedCornerShape(50)).background(PetroColors.Panel2)
                    .border(1.dp, PetroColors.Border, RoundedCornerShape(50)),
                contentAlignment = Alignment.Center,
            ) { TablerIcon(icon, tint = color, size = iconSize * 0.55f) }
            if (!big) Spacer(Modifier.width(4.dp))
            Text("$pct%", color = color, fontSize = footerSize, fontWeight = FontWeight.ExtraBold)
        }
    }
}

/** شبکه‌ی ۴ حلقه‌ی ماکرو عین .macro-bars وب: کالری بزرگ در ردیف اول، سه ماکرو در یک ردیف */
@Composable
fun MacroBars(totals: DoubleArray, targets: List<Double?>, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        MacroGaugeCard("کالری", totals.getOrElse(0) { 0.0 }, targets.getOrNull(0), "kcal", PetroColors.Brand2, "flame", big = true, modifier = Modifier.fillMaxWidth())
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MacroGaugeCard("پروتئین", totals.getOrElse(1) { 0.0 }, targets.getOrNull(1), "گرم", PetroColors.Brand, "atom-2", big = false, modifier = Modifier.weight(1f))
            MacroGaugeCard("کربوهیدرات", totals.getOrElse(2) { 0.0 }, targets.getOrNull(2), "گرم", PetroColors.Green, "leaf", big = false, modifier = Modifier.weight(1f))
            MacroGaugeCard("چربی", totals.getOrElse(3) { 0.0 }, targets.getOrNull(3), "گرم", PetroColors.Red, "droplet", big = false, modifier = Modifier.weight(1f))
        }
    }
}

/** چیپ ماکرو عین .diet-item-macro-chip وب: پس‌زمینه‌ی panel-2، حاشیه، گردِ کامل */
@Composable
fun DietMacroChip(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier.clip(RoundedCornerShape(99.dp)).background(PetroColors.Panel2)
            .border(1.dp, PetroColors.Border, RoundedCornerShape(99.dp)).padding(horizontal = 9.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = PetroColors.TextDim, fontSize = 11.sp) }
}

/** چهار چیپ ماکروی یک قلم غذا — اعداد لاتین عین وب (کالری صحیح، بقیه ۱ رقم اعشار) */
@Composable
fun DietMacroChips(macros: DoubleArray, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        DietMacroChip("${Math.round(macros.getOrElse(0) { 0.0 })} kcal")
        DietMacroChip("پ ${Formatters.weight(macros.getOrElse(1) { 0.0 })}")
        DietMacroChip("ک ${Formatters.weight(macros.getOrElse(2) { 0.0 })}")
        DietMacroChip("چ ${Formatters.weight(macros.getOrElse(3) { 0.0 })}")
    }
}

@Composable
private fun DietQtyButton(text: String, onClick: () -> Unit) {
    Box(
        Modifier.size(22.dp).clip(RoundedCornerShape(6.dp)).background(PetroColors.Bg2)
            .border(1.dp, PetroColors.Border, RoundedCornerShape(6.dp)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = PetroColors.Text, fontSize = 14.sp) }
}

/**
 * ورودیِ مقدار گرم عین .diet-item-amount وب: جعبه‌ی سفید ۷۲dp با متن تیره وسط‌چین.
 * وب اینپوت type=number بدون استایل است و مرورگر در لوکال فارسی آن را سفید با ارقام فارسی
 * نشان می‌دهد؛ پس نمایش فارسی است و تایپ (لاتین یا فارسی) با normalizeDigits خوانده می‌شود.
 */
@Composable
private fun DietAmountInput(amountG: Double, onAmountChange: (Double) -> Unit, modifier: Modifier = Modifier) {
    var text by remember { mutableStateOf(Formatters.fa(Formatters.weight(amountG))) }
    val parsed = remember(text) { Formatters.normalizeDigits(text).toDoubleOrNull() }
    LaunchedEffect(amountG) {
        if (text.isNotBlank() && parsed != amountG) text = Formatters.fa(Formatters.weight(amountG))
    }
    BasicTextField(
        value = text,
        onValueChange = { new ->
            val clean = new.filter { it.isDigit() || it == '.' || it == '٫' || it == '٬' || it in '۰'..'۹' || it in '٠'..'٩' }
            text = clean
            val v = Formatters.normalizeDigits(clean).toDoubleOrNull()
            if (v != null) onAmountChange(v.coerceIn(0.0, 9999.0))
            else if (clean.isEmpty()) onAmountChange(0.0)
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        textStyle = TextStyle(color = Color(0xFF0F1420), fontSize = 13.sp, textAlign = TextAlign.Center),
        modifier = modifier.width(72.dp).background(Color.White, RoundedCornerShape(6.dp)).padding(horizontal = 7.dp, vertical = 6.dp),
    )
}

/**
 * استپر مقدار عین .diet-item-amount-wrap وب: [−] [ورودی] گرم [+] با گام ۵ گرم؛
 * در سازنده، استپر تعداد (.diet-item-qty-wrap) هم هست: [−] [تعداد] [+] با گام ۱ واحد.
 */
@Composable
fun DietAmountStepper(
    amountG: Double,
    onAmountChange: (Double) -> Unit,
    modifier: Modifier = Modifier,
    showQty: Boolean = false,
    unitG: Double = 100.0,
    onQtyChange: ((Double) -> Unit)? = null,
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            DietQtyButton("−") { onAmountChange(Math.max(0.0, Math.round(amountG - 5).toDouble())) }
            DietAmountInput(amountG, onAmountChange)
            Text("گرم", color = PetroColors.TextDim, fontSize = 13.sp)
            DietQtyButton("+") { onAmountChange(Math.max(0.0, Math.round(amountG + 5).toDouble())) }
        }
        if (showQty) {
            val qty = DietGauges.qtyFor(amountG, unitG)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                DietQtyButton("−") { onQtyChange?.invoke(Math.max(1.0, DietGauges.round1(qty - 1))) }
                Text(
                    Formatters.weight(qty), color = PetroColors.Text, fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold, modifier = Modifier.widthIn(min = 16.dp), textAlign = TextAlign.Center,
                )
                DietQtyButton("+") { onQtyChange?.invoke(DietGauges.round1(qty + 1)) }
            }
        }
    }
}

/** دکمه‌ی حذف قلم غذا عین .diet-item-row-bottom .item-del وب: ۲۶dp، قرمزِ ۱۲٪ */
@Composable
fun DietItemDeleteButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.size(26.dp).clip(RoundedCornerShape(8.dp)).background(PetroColors.Red.copy(alpha = 0.12f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { TablerIcon("trash", tint = PetroColors.Red, size = 14.dp) }
}

/** سربرگ وعده عین .day-head.meal-head وب: پس‌زمینه‌ی برندِ ۱۲٪، گوشه‌ی ۹، فاصله‌ی ۸×۱۰ */
@Composable
fun MealHeadBar(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier.fillMaxWidth()
            .background(Color(0xFF5B8CFF).copy(alpha = 0.12f), RoundedCornerShape(9.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) { content() }
}

/** چیپ «N kcal» سربرگ وعده در پیشنهاد (مثل وب) */
@Composable
fun MealKcalChip(kcal: String, modifier: Modifier = Modifier) {
    DietMacroChip(kcal, modifier)
}

enum class DietItemRowMode { Builder, Suggest, View }

/**
 * یک ردیف قلم غذا عین .diet-item-row وب:
 * ردیف بالا = نام + استپر مقدار (در سازنده + استپر تعداد)؛ در حالت نمایش فقط «N گرم».
 * ردیف پایین = ۴ چیپ ماکرو (لاتین) + دکمه‌ی حذف قرمز (در حالت نمایش نیست).
 */
@Composable
fun DietItemRow(
    name: String,
    amountG: Double,
    macros: DoubleArray,
    mode: DietItemRowMode,
    modifier: Modifier = Modifier,
    unitG: Double = 100.0,
    onAmountChange: ((Double) -> Unit)? = null,
    onQtyChange: ((Double) -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
) {
    Column(modifier.fillMaxWidth().padding(vertical = 10.dp, horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                name, color = PetroColors.Text, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
            )
            when (mode) {
                DietItemRowMode.View -> Text("${Math.round(amountG)} گرم", color = PetroColors.TextDim, fontSize = 13.sp)
                DietItemRowMode.Suggest -> DietAmountStepper(amountG, onAmountChange ?: {}, showQty = false)
                DietItemRowMode.Builder -> DietAmountStepper(
                    amountG, onAmountChange ?: {}, showQty = true, unitG = unitG, onQtyChange = onQtyChange,
                )
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DietMacroChips(macros, modifier = Modifier.weight(1f))
            if (mode != DietItemRowMode.View && onDelete != null) DietItemDeleteButton(onDelete)
        }
    }
}
