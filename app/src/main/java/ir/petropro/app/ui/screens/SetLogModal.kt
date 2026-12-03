package ir.petropro.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import ir.petropro.app.core.Formatters
import ir.petropro.app.core.estimateSetCalories
import ir.petropro.app.core.formatCalories
import ir.petropro.app.core.setLogDefaults
import ir.petropro.app.core.stationFillFraction
import ir.petropro.app.core.stationLeftFraction
import ir.petropro.app.core.stationValueAt
import ir.petropro.app.database.ItemEntity
import ir.petropro.app.database.SetLogEntity
import ir.petropro.app.ui.components.TablerIcon
import ir.petropro.app.ui.theme.PetroColors
import kotlin.math.roundToInt

/**
 * مقادیر ثبت‌شده در مودال «ثبت ست»، با همان ترتیبِ onSave وب:
 * (weight, reps, note, rpe, setTime, calories, pain).
 */
data class SetLogValues(
    val weightKg: Double?,
    val repsDone: Int?,
    val note: String?,
    val rpe: Int,
    val setTimeSeconds: Int?,
    val calories: Double,
    val painLevel: Int?,
)

/**
 * مودال «ثبت ست» وب (openSetLogModal در app.js)، عین وب:
 * - شبکه‌ی ۲ ستونی: وزنه (فقط اگر برنامه وزنه دارد) / زمان ست (همیشه) /
 *   تکرار (فقط اگر برنامه تکرار دارد) / کالریِ تخمینی (فقط‌خواندنی، زنده محاسبه می‌شود).
 * - نوارِ ایستگاهیِ RPE (۱ تا ۱۰، پیش‌فرض ۵) با ایستگاه‌های ۱ تا مقدارِ فعلی پرشده.
 * - چک‌باکس «در این ست درد داشتم»؛ وقتی روشن شود، نوارِ شدت درد (۰ تا ۱۰) و توضیح می‌آید.
 * - دکمه‌ها: «انصراف» (راست) و «ثبت ست» (چپ، گرادیانِ برندِ وب .btn-primary).
 * - پیش‌فرض‌ها از آخرین ستِ ثبت‌شده‌ی همین حرکت می‌آیند (مثل getPrevSetValues وب)،
 *   وگرنه از برنامه، وگرنه پیش‌فرض‌های وب (وزنه ۵، زمان ۶۰، RPE ۵).
 * - کالری با همان فرمول estimateSetCalories وب حساب می‌شود؛ وزن بدن از کش خوانده
 *   می‌شود و تا رسیدنش ۷۰ در نظر گرفته می‌شود (مثل fetchBodyWeightForCalorieCalc).
 */
@Composable
fun SetLogModal(
    item: ItemEntity,
    prev: SetLogEntity?,
    getBodyWeight: suspend () -> Double?,
    onDismiss: () -> Unit,
    onSubmit: (SetLogValues) -> Unit,
) {
    val defaults = remember(prev, item) {
        setLogDefaults(
            prevWeightKg = prev?.weightKg, prevRepsDone = prev?.repsDone,
            prevSetTimeSeconds = prev?.setTimeSeconds, prevRpe = prev?.rpe,
            programWeightKg = item.weightKg, programReps = item.reps,
            programSetTimeSeconds = item.setTimeSeconds,
        )
    }
    val showWeight = item.weightKg != null
    val showReps = !item.reps.isNullOrBlank()
    var weightText by remember { mutableStateOf(Formatters.weight(defaults.weightKg)) }
    var setTimeText by remember { mutableStateOf(defaults.setTimeSeconds.toString()) }
    var repsText by remember { mutableStateOf(defaults.repsDone?.toString() ?: "") }
    var rpe by remember { mutableStateOf(defaults.rpe) }
    var hasPain by remember { mutableStateOf(false) }
    var painLevel by remember { mutableStateOf(0) }
    var note by remember { mutableStateOf("") }
    var bodyWeight by remember { mutableStateOf<Double?>(null) }
    LaunchedEffect(Unit) { bodyWeight = getBodyWeight() }

    val calories = estimateSetCalories(
        weightKg = if (showWeight) weightText.toDoubleOrNull() else null,
        repsDone = if (showReps) repsText.toIntOrNull() else null,
        setTimeSec = setTimeText.toIntOrNull(),
        rpe = rpe,
        restSeconds = item.restSeconds,
        bodyWeightKg = bodyWeight,
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(PetroColors.Panel, RoundedCornerShape(16.dp))
                .border(1.dp, PetroColors.Border, RoundedCornerShape(16.dp)),
        ) {
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TablerIcon("barbell", tint = PetroColors.Text, size = 20.dp)
                    Text("ثبت ست", color = PetroColors.Text, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                }

                // شبکه‌ی ۲ ستونیِ وب (.setlog-grid): ترتیبِ DOM وب —
                // وزنه، زمان ست، تکرار، کالری؛ فیلدِ پنهان اصلاً رندر نمی‌شود.
                val fields = buildList<@Composable (Modifier) -> Unit> {
                    if (showWeight) {
                        add { mod ->
                            SetLogField("وزنه (کیلوگرم)", "weight", mod) {
                                SetLogNumberField(
                                    valueText = weightText,
                                    onValueChange = { weightText = sanitizeDecimal(it) },
                                    onMinus = { weightText = Formatters.weight(maxOf(0.0, (weightText.toDoubleOrNull() ?: 0.0) - 0.5)) },
                                    onPlus = { weightText = Formatters.weight((weightText.toDoubleOrNull() ?: 0.0) + 0.5) },
                                    keyboardType = KeyboardType.Decimal,
                                )
                            }
                        }
                    }
                    add { mod ->
                        SetLogField("زمان ست (ثانیه)", "clock", mod) {
                            SetLogNumberField(
                                valueText = setTimeText,
                                onValueChange = { setTimeText = sanitizeInt(it) },
                                onMinus = { setTimeText = maxOf(0, (setTimeText.toIntOrNull() ?: 0) - 5).toString() },
                                onPlus = { setTimeText = ((setTimeText.toIntOrNull() ?: 0) + 5).toString() },
                                keyboardType = KeyboardType.Number,
                            )
                        }
                    }
                    if (showReps) {
                        add { mod ->
                            SetLogField("تعداد تکرار انجام‌شده", "repeat", mod) {
                                SetLogNumberField(
                                    valueText = repsText,
                                    onValueChange = { repsText = sanitizeInt(it) },
                                    onMinus = { repsText = maxOf(0, (repsText.toIntOrNull() ?: 0) - 1).toString() },
                                    onPlus = { repsText = ((repsText.toIntOrNull() ?: 0) + 1).toString() },
                                    keyboardType = KeyboardType.Number,
                                )
                            }
                        }
                    }
                    add { mod ->
                        SetLogField("کالری (تخمینی)", "flame", mod) {
                            SetLogNumberField(
                                valueText = formatCalories(calories),
                                onValueChange = {},
                                onMinus = {},
                                onPlus = {},
                                keyboardType = KeyboardType.Number,
                                readOnly = true,
                            )
                        }
                    }
                }
                fields.chunked(2).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { field -> field(Modifier.weight(1f)) }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }

                // RPE وب: برچسب + نشانِ مقدار + نوارِ ایستگاهی.
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TablerIcon("gauge", tint = PetroColors.TextDim, size = 16.dp)
                        Text(
                            "فشار درک‌شده (RPE از ۱ تا ۱۰) — اختیاری",
                            color = PetroColors.TextDim, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        RpeValueBadge(rpe)
                    }
                    StationSlider(
                        value = rpe, min = 1, max = 10,
                        onValueChange = { rpe = it },
                        fillColors = listOf(PetroColors.Yellow, PetroColors.Green),
                        filledBorder = PetroColors.Green,
                        activeSize = 34.dp,
                        activeNumberSize = 13.sp,
                    )
                }

                // درد وب (.pain-toggle-row): چک‌باکس + آیکون + متن؛ جزئیات فقط وقتی روشن است.
                Row(
                    Modifier.fillMaxWidth().clickable { hasPain = !hasPain },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PainCheckBox(checked = hasPain)
                    TablerIcon("alert-triangle", tint = PetroColors.TextDim, size = 16.dp)
                    Text(
                        "در این ست درد داشتم",
                        color = PetroColors.TextDim, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (hasPain) {
                    Row(Modifier.height(IntrinsicSize.Min)) {
                        Box(Modifier.width(3.dp).fillMaxHeight().background(PetroColors.Red, RoundedCornerShape(2.dp)))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    TablerIcon("alert-triangle", tint = PetroColors.TextDim, size = 16.dp)
                                    Text(
                                        "شدت درد (۰ = خفیف، ۱۰ = شدید)",
                                        color = PetroColors.TextDim, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f),
                                    )
                                    RpeValueBadge(painLevel)
                                }
                                StationSlider(
                                    value = painLevel, min = 0, max = 10,
                                    onValueChange = { painLevel = it },
                                    fillColors = listOf(PetroColors.Green, PetroColors.Red),
                                    filledBorder = PetroColors.Red,
                                    activeSize = 30.dp,
                                    activeNumberSize = 12.sp,
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    TablerIcon("notes", tint = PetroColors.TextDim, size = 16.dp)
                                    Text("توضیح (اختیاری)", color = PetroColors.TextDim, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                                Box(
                                    Modifier.fillMaxWidth()
                                        .border(1.dp, PetroColors.Border, RoundedCornerShape(8.dp))
                                        .background(PetroColors.Bg2, RoundedCornerShape(8.dp))
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                ) {
                                    BasicTextField(
                                        value = note,
                                        onValueChange = { note = it.take(300) },
                                        modifier = Modifier.fillMaxWidth(),
                                        textStyle = TextStyle(color = PetroColors.Text, fontSize = 13.sp),
                                        minLines = 2,
                                        maxLines = 3,
                                        decorationBox = { inner ->
                                            Box {
                                                if (note.isEmpty()) {
                                                    Text(
                                                        "مثلاً درد در زانوی راست، حین بلند کردن",
                                                        color = PetroColors.TextMute, fontSize = 13.sp,
                                                    )
                                                }
                                                inner()
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                // دکمه‌های وب (.modal-actions): انصراف راست، ثبت ست چپ (گرادیانِ برند).
                Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        Modifier.weight(1f).height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, PetroColors.Border, RoundedCornerShape(12.dp))
                            .background(PetroColors.Panel2, RoundedCornerShape(12.dp))
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TablerIcon("x", tint = PetroColors.Text, size = 16.dp)
                            Text("انصراف", color = PetroColors.Text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Box(
                        Modifier.weight(1.35f).height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Brush.horizontalGradient(listOf(PetroColors.Brand, PetroColors.Brand2)), RoundedCornerShape(12.dp))
                            .clickable {
                                onSubmit(
                                    SetLogValues(
                                        weightKg = if (showWeight) weightText.toDoubleOrNull() else null,
                                        repsDone = if (showReps) repsText.toIntOrNull() else null,
                                        note = if (hasPain) note.trim().takeIf { it.isNotEmpty() } else null,
                                        rpe = rpe,
                                        setTimeSeconds = setTimeText.toIntOrNull(),
                                        calories = calories,
                                        painLevel = if (hasPain) painLevel else null,
                                    ),
                                )
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TablerIcon("check", tint = Color.White, size = 16.dp)
                            Text("ثبت ست", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

/** فقط رقم و حداکثر یک ممیز اعشاری (ورودیِ وزنه‌ی وب: inputmode=decimal). */
private fun sanitizeDecimal(text: String): String {
    val filtered = text.filter { it.isDigit() || it == '.' }
    val dot = filtered.indexOf('.')
    return if (dot < 0) filtered.take(6) else (filtered.substring(0, dot + 1) + filtered.substring(dot + 1).replace(".", "")).take(7)
}

/** فقط رقم (ورودی‌های زمان ست و تکرار وب: inputmode=numeric). */
private fun sanitizeInt(text: String): String = text.filter { it.isDigit() }.take(4)

/** برچسب + فیلدِ عددیِ یک ستون از شبکه‌ی مودال (.setlog-grid در وب). */
@Composable
private fun SetLogField(label: String, icon: String, modifier: Modifier, content: @Composable () -> Unit) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TablerIcon(icon, tint = PetroColors.TextDim, size = 14.dp)
            Text(label, color = PetroColors.TextDim, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
        content()
    }
}

/** استپرِ وب (.req-number): «− مقدار +» با ورودیِ قابل‌تایپ؛ کالری فقط‌خواندنی است. */
@Composable
private fun SetLogNumberField(
    valueText: String,
    onValueChange: (String) -> Unit,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    keyboardType: KeyboardType,
    readOnly: Boolean = false,
) {
    Row(
        Modifier.fillMaxWidth().height(44.dp)
            .border(1.dp, PetroColors.Border, RoundedCornerShape(8.dp))
            .background(PetroColors.Bg2, RoundedCornerShape(8.dp)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!readOnly) {
            Box(
                Modifier.clickable(onClick = onMinus).padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center,
            ) { TablerIcon("minus", tint = PetroColors.Text, size = 16.dp) }
        }
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            if (readOnly) {
                Text(valueText, color = PetroColors.Text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            } else {
                BasicTextField(
                    value = valueText,
                    onValueChange = onValueChange,
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = TextStyle(
                        color = PetroColors.Text, fontSize = 14.sp,
                        fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                    ),
                    keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                    singleLine = true,
                )
            }
        }
        if (!readOnly) {
            Box(
                Modifier.clickable(onClick = onPlus).padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center,
            ) { TablerIcon("plus", tint = PetroColors.Text, size = 16.dp) }
        }
    }
}

/** نشانِ آبیِ مقدارِ RPE/درد وب (.rpe-value-badge): برند، گرد، عدد لاتین. */
@Composable
private fun RpeValueBadge(value: Int) {
    Box(
        Modifier.height(20.dp).widthIn(min = 22.dp).padding(horizontal = 6.dp)
            .background(PetroColors.Brand, RoundedCornerShape(99.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text(value.toString(), color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
    }
}

/** چک‌باکسِ مربعیِ وب (.pain-toggle-row input): خالی = حاشیه‌ی سفید، پر = قرمز + تیک سفید. */
@Composable
private fun PainCheckBox(checked: Boolean) {
    Box(
        Modifier.size(20.dp)
            .border(1.5.dp, if (checked) PetroColors.Red else Color.White.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
            .background(if (checked) PetroColors.Red else Color.Transparent, RoundedCornerShape(4.dp)),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) TablerIcon("check", tint = Color.White, size = 14.dp)
    }
}

/**
 * نوارِ ایستگاهیِ وب (.rpe-stations / .stslider): ۱۰ (یا ۱۱) ایستگاه روی یک نوار؛
 * مقدار از راست (min) به چپ (max) زیاد می‌شود (ورودیِ range وب dir=rtl است)؛
 * ایستگاه‌های ۱ تا مقدارِ فعلی پر (گرادیان) و ایستگاهِ فعلی بزرگ و آبی با عدد است.
 * لمس یا کشیدن روی نوار مقدار را به نزدیک‌ترین ایستگاه می‌برد.
 */
@Composable
private fun StationSlider(
    value: Int,
    min: Int,
    max: Int,
    onValueChange: (Int) -> Unit,
    fillColors: List<Color>,
    filledBorder: Color,
    activeSize: Dp,
    activeNumberSize: TextUnit,
    modifier: Modifier = Modifier,
) {
    // وب دورِ نوار direction:ltr دارد؛ پس اینجا هم چیدمان را LTR می‌کنیم تا
    // «راست» واقعاً راستِ فیزیکی باشد (پرشدن از راست، ایستگاهِ ۱ راست‌ترین).
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(
            modifier.fillMaxWidth().height(40.dp)
                .pointerInput(min, max) {
                    detectTapGestures { offset ->
                        onValueChange(stationValueAt(offset.x / size.width.toFloat(), min, max))
                    }
                }
                .pointerInput(min, max) {
                    detectHorizontalDragGestures { change, _ ->
                        onValueChange(stationValueAt(change.position.x / size.width.toFloat(), min, max))
                    }
                },
        ) {
            val density = LocalDensity.current
            val fillFraction = stationFillFraction(value, min, max)
            Box(
                Modifier.align(Alignment.Center).fillMaxWidth().height(6.dp)
                    .background(PetroColors.Border, RoundedCornerShape(50)),
            )
            if (fillFraction > 0f) {
                Box(
                    Modifier.align(Alignment.CenterEnd).fillMaxWidth(fillFraction).height(6.dp)
                        .background(Brush.horizontalGradient(fillColors), RoundedCornerShape(50)),
                )
            }
            for (n in min..max) {
                val fraction = stationLeftFraction(n, min, max)
                val isActive = n == value
                val isFilled = n <= value
                val size = if (isActive) activeSize else 16.dp
                val xPx = with(density) { (maxWidth * fraction).toPx() } - with(density) { size.toPx() } / 2
                Box(
                    Modifier.align(Alignment.CenterStart)
                        .offset { IntOffset(xPx.roundToInt(), 0) }
                        .size(size)
                        .then(
                            if (isFilled && !isActive) {
                                Modifier.background(Brush.horizontalGradient(fillColors), CircleShape)
                            } else {
                                Modifier.background(
                                    if (isActive) PetroColors.Brand else PetroColors.Bg2,
                                    CircleShape,
                                )
                            },
                        )
                        .border(
                            width = if (isActive) 3.dp else 2.dp,
                            color = if (isActive) Color.White else if (isFilled) filledBorder else PetroColors.Border,
                            shape = CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isActive) {
                        Text(
                            n.toString(), color = Color.White,
                            fontSize = activeNumberSize, fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}
