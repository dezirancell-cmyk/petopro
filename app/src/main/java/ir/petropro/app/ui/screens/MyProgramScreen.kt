package ir.petropro.app.ui.screens

import ir.petropro.app.ui.theme.PetroSpace
import android.widget.Toast
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import ir.petropro.app.R
import ir.petropro.app.core.Formatters
import ir.petropro.app.core.WEEK_PROGRESS_SEGMENTS
import ir.petropro.app.core.weekProgress
import ir.petropro.app.ui.components.petroFieldColors
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import ir.petropro.app.core.TimeUtils
import ir.petropro.app.core.dayCaloriesSum
import ir.petropro.app.core.trainingDayHeader
import ir.petropro.app.database.DayEntity
import ir.petropro.app.database.ProgramEntity
import ir.petropro.app.network.ApiErrors
import ir.petropro.app.network.DayCompleteRequest
import ir.petropro.app.ui.WorkoutViewModel
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.petropro.app.ui.Navigator
import ir.petropro.app.ui.ProgramViewModel
import ir.petropro.app.ui.ViewModelFactory
import ir.petropro.app.ui.WaterViewModel
import ir.petropro.app.ui.components.EmptyState
import ir.petropro.app.ui.components.PetroCard
import ir.petropro.app.ui.components.LimeButton
import ir.petropro.app.ui.components.TablerIcon
import ir.petropro.app.ui.components.YellowGradientButton
import ir.petropro.app.ui.theme.PetroColors

/** «برنامه من» با زیرتب‌ها مثل وب (MYPROGRAM_SUBTABS): آنالیز بدن، تمرین، تغذیه، روزانه */
@Composable
fun MyProgramScreen(factory: ViewModelFactory, navigator: Navigator, role: String? = null) {
    var sub by rememberSaveable { mutableStateOf("training") }
    // زیرتبِ درخواستی از بیرون (مثلاً کاشی «آنالیز بدن» داشبورد)
    LaunchedEffect(navigator.pendingMyProgramSub) {
        navigator.consumeMyProgramSub()?.let { sub = it }
    }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(PetroSpace.PageSide, PetroSpace.PageTop, PetroSpace.PageSide, 0.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SubTabTile("آنالیز بدن", "scan", sub == "bodyanalysis", Modifier.weight(1f)) { sub = "bodyanalysis" }
            SubTabTile("برنامه تمرینی", "barbell", sub == "training", Modifier.weight(1f)) { sub = "training" }
            SubTabTile("برنامه تغذیه", "apple", sub == "diet", Modifier.weight(1f)) { sub = "diet" }
            SubTabTile("برنامه روزانه", "calendar-time", sub == "planning", Modifier.weight(1f)) { sub = "planning" }
        }
        when (sub) {
            "diet" -> DietScreen(factory, role)
            "bodyanalysis" -> BodyAnalysisScreen(factory, navigator, role)
            "planning" -> PlanningScreen(factory)
            else -> TrainingContent(factory, navigator)
        }
    }
}

/** کاشی زیرتب مثل وب: فعال = گرادیان آبی→بنفش */
/**
 * تایل زیرتب «برنامه من» وب (.myprogram-subtab-btn در css.css:568): برچسب 11.5px،
 * آیکون 19px، padding ‏10px 4px‏، فاصله‌ی 4px؛ فاصله‌ی تایل‌ها 6px.
 */
@Composable
private fun SubTabTile(label: String, icon: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val bg = if (selected) Brush.horizontalGradient(listOf(PetroColors.Brand, PetroColors.Brand2)) else SolidColor(PetroColors.Panel2)
    Column(
        modifier.clip(RoundedCornerShape(14.dp)).background(bg).clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        TablerIcon(icon, tint = if (selected) Color.White else PetroColors.TextDim, size = 19.dp)
        // برچسبِ زیرتب وب تک‌خطی است؛ بدون maxLines در تایلِ باریک به دو خط می‌رفت
        // (اسکرین‌شات «برنامه تمرینی» در دو خط).
        Text(
            label, color = if (selected) Color.White else PetroColors.TextDim,
            fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun TrainingContent(factory: ViewModelFactory, navigator: Navigator) {
    val vm: ProgramViewModel = viewModel(factory = factory)
    val ui by vm.ui.collectAsStateWithLifecycle()
    val program = ui.program
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showWeek by remember { mutableStateOf(false) }
    var weightText by remember { mutableStateOf("") }
    var weightError by remember { mutableStateOf<String?>(null) }
    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(PetroSpace.PageSide, PetroSpace.PageTop, PetroSpace.PageSide, 110.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // دکمه‌ی سبز «+ برنامه جدید» بالای صفحه وب (.myprogram-action-row در
            // app_js.js:7381؛ justify-content:flex-end یعنی در RTL سمت چپ): فرم
            // درخواست برنامه‌ی تمرینی را باز می‌کند — در اندروید همان تب درخواست‌هاست.
            // وب این دکمه را .btn-sm می‌زند (12.5px با padding ‏6px 11px‏).
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    LimeButton(
                        "برنامه جدید", icon = "plus",
                        fontSize = 12.5.sp,
                        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp),
                        onClick = { navigator.selectTab("requests") },
                    )
                }
            }
            if (program == null) {
                item { EmptyState("هنوز برنامه‌ای برای شما ثبت نشده است. پس از اتصال به اینترنت، همگام‌سازی کنید.") }
            } else {
                if (ui.programs.isNotEmpty()) {
                    item {
                        ProgramTabs(
                            programs = ui.programs,
                            selectedId = ui.selectedProgramId,
                            onSelect = { vm.selectProgram(it) },
                        )
                    }
                }
                item {
                    // عنوان برنامه وب (section-title با آیکون، مثل ویرایش هفته)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TablerIcon("clipboard-list", tint = PetroColors.Brand, size = 20.dp)
                            Text(program.title, fontWeight = FontWeight.Bold, color = PetroColors.Text, fontSize = 17.sp)
                        }
                        if (!program.notes.isNullOrBlank()) {
                            Text(program.notes, color = PetroColors.TextDim, fontSize = 13.sp)
                        }
                    }
                }
                // روزهای برنامه با کارت‌های حرکت، مثل وب (.athlete-day در app_js.js:7456) —
                // دیگر ردیفِ جداگانه‌ی «رفتن به صفحه‌ی تمرین» نیست؛ تمرین همان‌جا انجام می‌شود.
                items(ui.days, key = { it.day.id }) { row ->
                    DayWorkoutSection(factory = factory, navigator = navigator, day = row.day)
                }
                // کارت «پیشرفت دوره» وب (.week-progress-card): درصد کلی ست‌ها +
                // روزهای تکمیل‌شده + نوار ۱۲ قسمتی؛ دقیقاً بعد از روزها و قبل از
                // دکمه‌ی ثبت هفته، مثل وب.
                item {
                    WeekProgressCard(
                        overallPct = ui.progress?.overallPct ?: 0,
                        totalDone = ui.progress?.totalDone ?: 0,
                        totalDays = ui.days.size,
                    )
                }
                item {
                    YellowGradientButton(
                        "ثبت پیشرفت هفته", modifier = Modifier.fillMaxWidth(), icon = "device-floppy",
                        onClick = {
                            scope.launch {
                                weightText = vm.suggestedWeight()?.let { Formatters.weight(it) }.orEmpty()
                                weightError = null
                                showWeek = true
                            }
                        },
                    )
                }
                item {
                    PetroCard {
                        Text("پایان هفته", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = PetroColors.Text)
                        Text(
                            "وقتی چرخه‌ی تمرین این هفته تمام شد، وزن بدن را ثبت کنید تا پیشرفت هفته ذخیره و برنامه برای هفته‌ی بعد بازنشانی شود (مثل وب). بدون اینترنت هم ثبت می‌شود و پس از اتصال ارسال می‌شود.",
                            color = PetroColors.TextDim, fontSize = 13.sp,
                        )
                    }
                }
            }
        }
        // دکمه‌ی آب‌خوری وب — فقط سمت گوشی، بدون سرور (مثل localStorage وب)؛
        // پایین-چپ فیزیکی (در RTL یعنی BottomEnd)، ۹۶dp از پایین تا روی نوار تب‌ها نیاید.
        WaterFab(factory, Modifier.align(Alignment.BottomEnd).padding(end = 14.dp, bottom = 96.dp))
    }

    if (showWeek) {
        AlertDialog(
            onDismissRequest = { showWeek = false },
            containerColor = PetroColors.Panel,
            title = { Text("وزن‌کشی پایان هفته", color = PetroColors.Text) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "با ثبت هفته، ست‌های ثبت‌شده‌ی این هفته از صفحه‌ی برنامه پاک می‌شود و در «پیشرفت» ذخیره می‌ماند.",
                        color = PetroColors.TextDim, fontSize = 13.sp,
                    )
                    OutlinedTextField(
                        value = weightText, onValueChange = { weightText = it }, singleLine = true,
                        label = { Text("وزن فعلی بدن (kg)") }, colors = petroFieldColors(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    )
                    weightError?.let { Text(it, color = PetroColors.Red, fontSize = 12.sp) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val w = Formatters.normalizeDigits(weightText).toDoubleOrNull()
                    if (w == null || w < 20.0 || w > 400.0) {
                        weightError = "وزن باید عددی بین ۲۰ تا ۴۰۰ کیلوگرم باشد"
                    } else {
                        showWeek = false
                        vm.saveWeek(w)
                        Toast.makeText(context, "پیشرفت هفته ثبت شد؛ پس از اتصال به سرور ارسال می‌شود", Toast.LENGTH_LONG).show()
                    }
                }) { Text("ثبت هفته", color = PetroColors.Brand) }
            },
            dismissButton = { TextButton(onClick = { showWeek = false }) { Text("انصراف", color = PetroColors.TextDim) } },
        )
    }
}

/**
 * تب‌های برنامه وب (.planning-tabs/.planning-tab در css.css:1506): عنوان هر برنامه‌ی
 * فعال؛ فعال = پس‌زمینه و حاشیه‌ی برند. ضربه روی تب برنامه را عوض می‌کند.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProgramTabs(programs: List<ProgramEntity>, selectedId: Int?, onSelect: (Int) -> Unit) {
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        programs.forEach { p ->
            val selected = p.id == selectedId
            Box(
                Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) PetroColors.Brand.copy(alpha = 0.14f) else PetroColors.Bg2)
                    .border(1.dp, if (selected) PetroColors.Brand else PetroColors.Border, RoundedCornerShape(12.dp))
                    .clickable { onSelect(p.id) }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    p.title,
                    color = if (selected) PetroColors.Brand else PetroColors.Text,
                    fontSize = 13.sp, fontWeight = FontWeight.Bold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 160.dp),
                )
            }
        }
    }
}

/**
 * یک روزِ برنامه با کارت‌های حرکت، مثل وب (.athlete-day در app_js.js:7456): سرِ روز
 * (نام + نشان کالری + «N٪ انجام‌شده» یا دکمه‌ی «امروز انجام شد») و کارت‌های حرکتِ
 * همان روز — همان ExerciseCard صفحه‌ی تمرین، با همان ثبت ست (آفلاین + Outbox).
 */
@Composable
private fun DayWorkoutSection(factory: ViewModelFactory, navigator: Navigator, day: DayEntity) {
    val container = factory.appContainer
    val vm: WorkoutViewModel = viewModel(key = "workout-${day.id}", factory = ViewModelFactory(container, day.id))
    val ui by vm.ui.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // سرِ روز وب (dayTotals/dayCalories در app_js.js:7320): ست‌ها بدون گرم‌کردن،
    // فقط ست‌های ثبت‌شده شمرده می‌شوند.
    val total = ui.exercises.sumOf { if (it.item.isWarmup) 0 else it.item.sets }
    val done = ui.exercises.sumOf { ex -> if (ex.item.isWarmup) 0 else ex.logs.values.count { it.done } }
    val calories = dayCaloriesSum(ui.exercises.flatMap { ex -> ex.logs.values.filter { it.done }.map { it.calories } })
    val header = trainingDayHeader(total, done, calories)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                // نام روز وب (.athlete-day-head b): ‏15px‏.
                day.dayName, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                color = PetroColors.Text, modifier = Modifier.weight(1f),
            )
            if (header.calories > 0) {
                Row(
                    Modifier.clip(RoundedCornerShape(99.dp)).background(PetroColors.Panel2)
                        .border(1.dp, PetroColors.Border, RoundedCornerShape(99.dp))
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    TablerIcon("flame", tint = PetroColors.Yellow, size = 14.dp)
                    Text(
                        "${Formatters.weight(header.calories)} kcal",
                        color = PetroColors.Yellow, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                    )
                }
            }
            if (header.showCompleteButton) {
                // دکمه‌ی «امروز انجام شد» وب (app_js.js:7461): POST /api/days/{id}/complete
                // با تاریخ امروز؛ توست وب «آفرین! ثبت شد 💪».
                Box(
                    Modifier.clip(RoundedCornerShape(99.dp))
                        .background(Brush.horizontalGradient(listOf(PetroColors.Yellow, Color(0xFFD99A1F))))
                        .clickable {
                            scope.launch {
                                try {
                                    val resp = container.network.api.completeDay(
                                        day.id, DayCompleteRequest(TimeUtils.todayTehran()),
                                    )
                                    val body = resp.body()
                                    if (resp.isSuccessful && body?.ok == true) {
                                        Toast.makeText(context, "آفرین! ثبت شد 💪", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(context, ApiErrors.message(resp) ?: "ثبت انجام نشد", Toast.LENGTH_SHORT).show()
                                    }
                                } catch (e: Exception) {
                                    Toast.makeText(context, "بدون اینترنت نمی‌توان ثبت کرد", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TablerIcon("check", tint = Color(0xFF1B2436), size = 14.dp)
                        Text("امروز انجام شد", color = Color(0xFF1B2436), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                Text(
                    "${header.pct}٪ انجام‌شده",
                    color = PetroColors.TextDim, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clip(RoundedCornerShape(99.dp)).background(PetroColors.Panel2)
                        .border(1.dp, PetroColors.Border, RoundedCornerShape(99.dp))
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                )
            }
        }
        ui.exercises.forEach { ex ->
            ExerciseCard(
                ex = ex,
                api = container.network.api,
                navigator = navigator,
                getBodyWeight = vm::bodyWeightKg,
                onToggle = { setNumber, doneFlag, values ->
                    vm.logSet(
                        ex, setNumber, doneFlag, values?.weightKg, values?.repsDone,
                        values?.rpe, values?.setTimeSeconds, values?.calories, values?.painLevel, values?.note,
                    )
                },
            )
        }
    }
}

/**
 * کارت «پیشرفت دوره» وب (.week-progress-card در صفحه‌ی «برنامه من»):
 * سمت راست (در RTL) عنوان + نوار قسمت‌ها، سمت چپ درصد و «N از M روز تکمیل‌شده»
 * با تراز چپ (text-align:left وب). درصد و قسمت‌های پر وقتی چرخه کامل شود سبز می‌شوند.
 */
@Composable
internal fun WeekProgressCard(
    overallPct: Int,
    totalDone: Int,
    totalDays: Int,
    /** عنوان وب: «پیشرفت دوره» در حالت عادی، «پیشرفت هفته N» در ویرایش هفته */
    title: String = "پیشرفت دوره",
    /** در ویرایش هفته وب زیرخط «N از M روز تکمیل‌شده» نیست */
    showDaysSub: Boolean = true,
) {
    val w = weekProgress(overallPct, totalDone, totalDays)
    val accent = if (w.cycleDone) PetroColors.Green else PetroColors.Yellow
    PetroCard(padding = 16) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(title, color = PetroColors.TextDim, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    repeat(WEEK_PROGRESS_SEGMENTS) { i ->
                        val filled = i < w.filledSegments
                        Box(
                            Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(if (filled) accent else PetroColors.Panel2)
                                .border(1.dp, if (filled) accent else PetroColors.Border, RoundedCornerShape(3.dp)),
                        )
                    }
                }
            }
            // در RTL، End یعنی چپِ فیزیکی — مثل text-align:left وب.
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("${w.pct}٪", color = accent, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                if (showDaysSub) {
                    Text(
                        "${w.daysDoneShown} از ${w.totalDaysShown} روز تکمیل‌شده",
                        color = PetroColors.TextDim, fontSize = 11.5.sp,
                    )
                }
            }
        }
    }
}

/**
 * دکمه‌ی آب‌خوری وب (فقط سمت کاربر، بدون سرور — مثل localStorage وب):
 * هر ضربه یک لیوان اضافه می‌کند؛ شمارنده‌ی روز در SharedPreferences گوشی می‌ماند
 * و با وب همگام نمی‌شود (وب هم شمارش را فقط در مرورگر خودش نگه می‌دارد).
 */
@Composable
private fun WaterFab(factory: ViewModelFactory, modifier: Modifier = Modifier) {
    val vm: WaterViewModel = viewModel(factory = factory)
    val count by vm.count.collectAsStateWithLifecycle()
    Box(
        modifier.size(48.dp).clickable { vm.increment() },
        contentAlignment = Alignment.Center,
    ) {
        // لیوان آبی وب (.water-fab-img ‏46px‏؛ همان PNG وب، WATER_GLASS_ICON):
        // وب مربع تیره ندارد — فقط خودِ لیوان شناور است.
        Image(
            painterResource(R.drawable.water_glass),
            contentDescription = "آب",
            modifier = Modifier.size(46.dp),
        )
        // شمارنده‌ی وب (.water-fab-count): همیشه دیده می‌شود (حتی «0»)، گوشه‌ی بالا-راست،
        // عدد لاتین، ۱۱٫۵px با وزن ۹۰۰ و حاشیه‌ی ۲px به رنگ پس‌زمینه.
        Box(
            Modifier.align(Alignment.TopStart).offset(4.dp, (-4).dp)
                .defaultMinSize(minWidth = 20.dp, minHeight = 20.dp)
                .clip(RoundedCornerShape(10.dp)).background(PetroColors.Yellow)
                .border(2.dp, PetroColors.Bg, RoundedCornerShape(10.dp))
                .padding(horizontal = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                count.toString(), color = Color(0xFF0F1420),
                fontSize = 11.5.sp, fontWeight = FontWeight.Black,
            )
        }
    }
}
