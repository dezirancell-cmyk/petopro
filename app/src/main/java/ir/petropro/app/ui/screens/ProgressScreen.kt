package ir.petropro.app.ui.screens

import ir.petropro.app.ui.theme.PetroSpace
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.petropro.app.core.Formatters
import ir.petropro.app.core.MuscleHeatmap
import ir.petropro.app.domain.RoleTabs
import ir.petropro.app.network.MuscleVolumeDto
import ir.petropro.app.network.PersonalRecordDto
import ir.petropro.app.network.WeekDetailDto
import ir.petropro.app.network.WeekDto
import ir.petropro.app.ui.AthletesViewModel
import ir.petropro.app.ui.ProgressUi
import ir.petropro.app.ui.ProgressViewModel
import ir.petropro.app.ui.ViewModelFactory
import ir.petropro.app.ui.components.AthletePicker
import ir.petropro.app.ui.components.Bar
import ir.petropro.app.ui.components.BarChart
import ir.petropro.app.ui.components.EmptyState
import ir.petropro.app.ui.components.MuscleHeatmapCard
import ir.petropro.app.ui.components.PeriodToggleButton
import ir.petropro.app.ui.components.PetroCard
import ir.petropro.app.ui.components.PrimaryButton
import ir.petropro.app.ui.components.SecondaryButton
import ir.petropro.app.ui.components.TablerIcon
import ir.petropro.app.ui.theme.PetroColors
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** معیارهای نمودار هفتگی — دقیقاً WEEK_CHART_METRICS وب (برچسب، آیکون و واحد) */
internal enum class WeekMetric(val label: String, val unit: String, val icon: String) {
    PCT("حرکات", "٪", "chart-bar"), TONNAGE("تناژ", " کیلوگرم", "weight"),
    WEIGHT("وزن", " کیلوگرم", "scale"), MUSCLE("عضلانی", " ست", "flame"),
    RECORD("رکورد", "", "trophy"), CALORIES("کالری", " kcal", "bolt");

    /** دقیقاً weekMetricValue وب: تناژ/عضلانی/رکورد/کالریِ صفر هم «داده» حساب می‌شوند، نه «بدون داده» */
    fun value(w: WeekDto): Double? = when (this) {
        PCT -> w.pct?.toDouble()
        TONNAGE -> w.totalTonnage
        WEIGHT -> w.bodyWeightKg
        MUSCLE -> (w.doneSets ?: 0).toDouble()
        RECORD -> w.prCount.toDouble()
        CALORIES -> w.totalCalories
    }
}

/** برچسب‌های بازه‌ی وب برای حجم عضلانی */
private val RANGE_LABELS = mapOf(7 to "۷ روز اخیر", 28 to "۴ هفته اخیر", 90 to "۳ ماه اخیر")

/**
 * «پیشرفت من» — دقیقاً همان ترتیب و همان کارت‌های وب (`loadAthleteProgressInto`):
 * کارت حجم عضلانی (بازه + نما + راهنما + هیت‌مپ + جدول ۴ عضله‌ی برتر)، کارت رکوردها،
 * کارت روند هفتگی (۶ چیپ معیار + محور عمودی)، موزاییک هفته‌های ثبت‌شده.
 * سه کارت «پیشرفت کلی دوره / فعالیت ۲۸ روز اخیر / پیشرفت برنامه‌های فعال» در وب نیستند
 * (overallPct فقط در «برنامه من» استفاده می‌شود) و از اینجا حذف شده‌اند.
 */
@Composable
fun ProgressScreen(
    factory: ViewModelFactory,
    role: String? = null,
    showAthletePicker: Boolean = false,
    /** ضربه روی بدنه‌ی کاشی هفته → ویرایش هفته (مثل data-edit-week وب)؛ شعله‌ی ست‌ها مودال عضلانی را باز می‌کند */
    onEditWeek: (WeekDto, Int?) -> Unit = { _, _ -> },
) {
    val vm: ProgressViewModel = viewModel(factory = factory)
    val ownUi by vm.ui.collectAsStateWithLifecycle()
    val athletesVm: AthletesViewModel = viewModel(factory = factory)
    val athletes by athletesVm.users.collectAsStateWithLifecycle()
    val ownId = factory.appContainer.sessionStore.ownerUserId
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var metric by remember { mutableStateOf(WeekMetric.PCT) }
    var range by remember { mutableStateOf(7) }
    var showAllPrs by remember { mutableStateOf(false) }
    var selectedAthleteId by remember { mutableStateOf<Int?>(null) }
    val viewingOther = selectedAthleteId != null && selectedAthleteId != ownId
    val viewedName = athletes.firstOrNull { it.id == selectedAthleteId }?.let {
        it.fullName?.takeIf { n -> n.isNotBlank() } ?: it.username
    } ?: ""
    val athleteUi by vm.athleteUi.collectAsStateWithLifecycle()
    val ui = if (viewingOther) athleteUi ?: ProgressUi() else ownUi
    var weekDetail by remember { mutableStateOf<WeekDetailDto?>(null) }
    var weekDetailLoading by remember { mutableStateOf(false) }
    var weekDetailOpen by remember { mutableStateOf(false) }
    var weekToDelete by remember { mutableStateOf<WeekDto?>(null) }
    var deleting by remember { mutableStateOf(false) }
    var deleteError by remember { mutableStateOf<String?>(null) }
    var exporting by remember { mutableStateOf(false) }
    var exportError by remember { mutableStateOf<String?>(null) }
    val progress = ui.progress

    LaunchedEffect(selectedAthleteId) {
        vm.loadAthlete(if (viewingOther) selectedAthleteId else null)
    }

    LaunchedEffect(athletes) {
        // ورزشکارِ انتخاب‌شده از «مدیریت کاربران» (سوابق حضور وب: RENDERERS.athletes_progress(userId))
        val target = athletesVm.progressAthleteId
        if (target != null && athletes.any { it.id == target }) {
            selectedAthleteId = target
            athletesVm.progressAthleteId = null
        }
    }

    fun export(format: String) {
        if (exporting) return
        exporting = true
        exportError = null
        scope.launch {
            val r = factory.appContainer.exportRepository.download(
                context, format, if (viewingOther) selectedAthleteId else null,
            )
            exporting = false
            r.onSuccess { uri ->
                val mime = if (format == "pdf") "application/pdf"
                else "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, mime)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                try {
                    context.startActivity(Intent.createChooser(intent, "باز کردن خروجی"))
                } catch (e: Exception) {
                    exportError = "فایل در پوشه‌ی Downloads ذخیره شد؛ برنامه‌ای برای باز کردن آن یافت نشد."
                }
            }
            r.onFailure { exportError = it.message ?: "دریافت خروجی انجام نشد" }
        }
    }

    fun openWeekMuscles(w: WeekDto) {
        weekDetail = null
        weekDetailLoading = true
        weekDetailOpen = true
        scope.launch {
            weekDetail = vm.weekDetail(w.id)
            weekDetailLoading = false
        }
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(PetroSpace.PageSide, PetroSpace.PageTop, PetroSpace.PageSide, 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (showAthletePicker && (role == RoleTabs.COACH || role == RoleTabs.ADMIN)) {
            item {
                AthletePicker(
                    users = athletes,
                    selectedId = selectedAthleteId ?: ownId,
                    myId = ownId,
                    onSelect = { selectedAthleteId = if (it.id == ownId) null else it.id },
                )
            }
        }
        if (viewingOther && athleteUi == null) {
            item { EmptyState("در حال دریافت پیشرفت $viewedName…") }
            return@LazyColumn
        }
        if (progress == null) {
            item { EmptyState("هنوز اطلاعات پیشرفت دریافت نشده است. پس از اتصال به اینترنت همگام‌سازی کنید.") }
            return@LazyColumn
        }

        // خروجی پیشرفت — در وب دکمه‌ای برای آن نیست؛ قابلیت جدید اندروید (GET /api/export/progress)
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondaryButton(
                    if (exporting) "در حال آماده‌سازی…" else "خروجی Excel",
                    enabled = !exporting, modifier = Modifier.weight(1f), onClick = { export("xlsx") },
                )
                SecondaryButton(
                    if (exporting) "در حال آماده‌سازی…" else "خروجی PDF",
                    enabled = !exporting, modifier = Modifier.weight(1f), onClick = { export("pdf") },
                )
            }
            exportError?.let { Text(it, color = PetroColors.Red, fontSize = 13.sp) }
        }

        // کارت حجم عضلانی وب (muscleVolHtml): عنوان + بازه + نما + راهنما + هیت‌مپ + جدول ۴ عضله‌ی برتر
        val musclesResp = when (range) {
            28 -> ui.muscles28
            90 -> ui.muscles90
            else -> ui.muscles
        }
        val muscles = musclesResp?.muscles.orEmpty().filter { it.sets > 0 }
        val maxSets = (musclesResp?.maxSets ?: 0).coerceAtLeast(muscles.maxOfOrNull { it.sets } ?: 0).coerceAtLeast(1)
        item {
            MuscleHeatmapCard(
                muscles = muscles,
                maxSets = maxSets,
                gender = musclesResp?.gender,
                header = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TablerIcon("stretching", tint = PetroColors.Brand, size = 20.dp)
                        Text("توزیع حجم تمرین بر عضله", fontWeight = FontWeight.Bold, color = PetroColors.Text, fontSize = 17.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (r in listOf(7, 28, 90)) {
                            PeriodToggleButton(RANGE_LABELS[r] ?: "", active = r == range, modifier = Modifier.weight(1f)) { range = r }
                        }
                    }
                },
                footer = {
                    val top = musclesResp?.muscles.orEmpty().sortedByDescending { it.sets }.take(4)
                    if (top.isEmpty()) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TablerIcon("mood-empty", tint = PetroColors.TextDim, size = 16.dp)
                            Text("در این بازه هنوز ستی ثبت نشده", color = PetroColors.TextDim, fontSize = 13.sp)
                        }
                    } else {
                        MuscleTable(muscles = top, maxSets = maxSets)
                    }
                },
            )
        }

        // کارت رکوردهای شخصی وب — همیشه نمایش داده می‌شود (خالی = حالت خالی)
        val prs = ui.analytics?.personalRecords.orEmpty()
        item {
            PetroCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TablerIcon("trophy", tint = PetroColors.Brand, size = 20.dp)
                    Text("رکوردهای شخصی (PR)", fontWeight = FontWeight.Bold, color = PetroColors.Text, fontSize = 17.sp)
                }
                if (prs.isEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TablerIcon("trophy-off", tint = PetroColors.TextDim, size = 16.dp)
                        Text("هنوز رکوردی ثبت نشده", color = PetroColors.TextDim, fontSize = 13.sp)
                    }
                } else {
                    val preview = prs.take(2)
                    for ((i, pr) in preview.withIndex()) {
                        PrRow(pr)
                        if (i < preview.lastIndex) HorizontalDivider(color = PetroColors.Border, thickness = 1.dp)
                    }
                    if (prs.size > 2) {
                        SecondaryButton(
                            "مشاهده همه رکوردها (${Formatters.faGrouped(prs.size)})",
                            icon = "list", onClick = { showAllPrs = true }, modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }

        // کارت روند هفتگی وب — ۶ چیپ معیار در یک ردیف + محور عمودی + میله‌ها (اعداد هفته لاتین)
        item {
            PetroCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TablerIcon("chart-bar", tint = PetroColors.Brand, size = 20.dp)
                    Text("روند پیشرفت هفتگی", fontWeight = FontWeight.Bold, color = PetroColors.Text, fontSize = 17.sp)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (m in WeekMetric.values()) {
                        MetricChip(m, m == metric, { metric = m }, Modifier.weight(1f))
                    }
                }
                if (ui.weeks.isEmpty()) {
                    Text("هنوز هفته‌ای ثبت نشده است", color = PetroColors.TextDim, fontSize = 13.sp)
                } else {
                    val maxWeek = ui.weeks.maxOf { it.weekNumber }
                    val byNum = ui.weeks.associateBy { it.weekNumber }
                    // مثل وب: حداقل ۱۲ ستون تا عرض پر شود؛ شماره‌ی هفته لاتین است
                    val bars = (1..maxOf(12, maxWeek)).map { n ->
                        Bar(n.toString(), byNum[n]?.let { metric.value(it) })
                    }
                    val maxVal = if (metric == WeekMetric.PCT) 100.0
                    else (bars.mapNotNull { it.value }.maxOrNull() ?: 1.0).coerceAtLeast(1.0)
                    val yTop: String
                    val yMid: String
                    val yBottom: String
                    if (metric == WeekMetric.PCT) {
                        yTop = "۱۰۰٪"; yMid = "۵۰٪"; yBottom = "۰٪"
                    } else {
                        yTop = Formatters.faGrouped(maxVal) + metric.unit
                        yMid = Formatters.faGrouped((maxVal / 2).roundToInt().toDouble()) + metric.unit
                        yBottom = "۰" + metric.unit
                    }
                    Row(Modifier.fillMaxWidth()) {
                        // محور عمودی وب در سمت راست فیزیکی است (در RTL اولین فرزند = راست)
                        Column(
                            Modifier.height(110.dp + 44.dp).padding(top = 28.dp, bottom = 14.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                            horizontalAlignment = Alignment.End,
                        ) {
                            Text(yTop, fontSize = 9.5.sp, color = PetroColors.TextDim, maxLines = 1)
                            Text(yMid, fontSize = 9.5.sp, color = PetroColors.TextDim, maxLines = 1)
                            Text(yBottom, fontSize = 9.5.sp, color = PetroColors.TextDim, maxLines = 1)
                        }
                        // میله‌ها در وب LTR هستند (هفته‌ی ۱ در چپ)
                        Box(Modifier.weight(1f)) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                BarChart(
                                    bars, maxVal, valueText = { Formatters.faGrouped(it) },
                                    chartHeight = 110.dp, gradient = true, scrollToEnd = true,
                                )
                            }
                        }
                    }
                }
            }
        }

        // موزاییک هفته‌های ثبت‌شده‌ی وب — ۳ ستون، جدیدترین اول
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TablerIcon("calendar-stats", tint = PetroColors.Brand, size = 20.dp)
                Text("هفته‌های ثبت‌شده", fontWeight = FontWeight.Bold, color = PetroColors.Text, fontSize = 17.sp)
            }
        }
        if (ui.weeks.isEmpty()) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TablerIcon("chart-bar-off", tint = PetroColors.TextDim, size = 16.dp)
                    Text("هنوز هفته‌ای برای این ورزشکار ثبت نشده", color = PetroColors.TextDim, fontSize = 13.sp)
                }
            }
        } else {
            val sorted = ui.weeks.sortedByDescending { it.weekNumber }
            items(sorted.chunked(3)) { rowWeeks ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (w in rowWeeks) {
                        WeekTile(
                            w = w,
                            isAdmin = role == RoleTabs.ADMIN,
                            modifier = Modifier.weight(1f),
                            onOpenMuscles = { openWeekMuscles(w) },
                            onEditWeek = { onEditWeek(w, if (viewingOther) selectedAthleteId else null) },
                            onDelete = { weekToDelete = w },
                        )
                    }
                    repeat(3 - rowWeeks.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        deleteError?.let {
            item { Text(it, color = PetroColors.Red, fontSize = 13.sp) }
        }
    }

    if (showAllPrs) {
        val prs = ui.analytics?.personalRecords.orEmpty()
        AlertDialog(
            onDismissRequest = { showAllPrs = false },
            containerColor = PetroColors.Panel,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TablerIcon("trophy", tint = PetroColors.Brand, size = 20.dp)
                    Text("همه رکوردهای شخصی (PR)", color = PetroColors.Text)
                }
            },
            text = {
                Column(
                    Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                ) {
                    for ((i, pr) in prs.withIndex()) {
                        PrRow(pr)
                        if (i < prs.lastIndex) HorizontalDivider(color = PetroColors.Border, thickness = 1.dp)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showAllPrs = false }) { Text("بستن", color = PetroColors.Brand) } },
        )
    }

    // مودال عضلانی هفته (openWeekMuscleModal وب): هیت‌مپ لحظه‌ای هفته + جدول کامل عضلات
    if (weekDetailOpen) {
        val wd = weekDetail
        AlertDialog(
            onDismissRequest = { weekDetailOpen = false },
            containerColor = PetroColors.Panel,
            title = {
                Text(
                    if (wd != null) "جزییات عضلانی — هفته ${wd.weekNumber}" else "جزییات عضلانی",
                    color = PetroColors.Text,
                )
            },
            text = {
                Column(
                    Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (weekDetailLoading) {
                        Text("در حال دریافت…", color = PetroColors.TextDim)
                    } else if (wd == null) {
                        Text("دریافت جزئیات هفته انجام نشد.", color = PetroColors.Red)
                    } else {
                        Text(
                            "میزان کار روی هر گروه عضلانی، به‌صورت خودکار از روی حرکات و تعداد ست‌های انجام‌شده‌ی همین هفته محاسبه شده؛ عضلات انجام‌نشده صفر نشان داده می‌شوند",
                            color = PetroColors.TextDim, fontSize = 13.sp,
                        )
                        val wm = wd.muscles.filter { it.sets > 0 }
                        if (wm.isNotEmpty()) {
                            MuscleHeatmapCard(muscles = wm, maxSets = wd.maxSets.coerceAtLeast(1), gender = wd.gender)
                        }
                        if (wd.muscles.isEmpty()) {
                            Text("داده‌ای ثبت نشده", color = PetroColors.TextDim, fontSize = 13.sp)
                        } else {
                            MuscleTable(
                                muscles = wd.muscles.sortedByDescending { it.sets },
                                maxSets = wd.maxSets.coerceAtLeast(1),
                            )
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { weekDetailOpen = false }) { Text("بستن", color = PetroColors.Brand) } },
        )
    }

    // تایید حذف هفته (فقط ادمین) — دقیقاً متن confirm وب
    if (weekToDelete != null) {
        val w = weekToDelete!!
        AlertDialog(
            onDismissRequest = { if (!deleting) weekToDelete = null },
            containerColor = PetroColors.Panel,
            title = { Text("حذف هفته", color = PetroColors.Text) },
            text = {
                Text(
                    "این هفته برای همیشه حذف شود؟ این کار قابل بازگشت نیست و جزییات عضلانی سایر هفته‌ها دوباره محاسبه خواهد شد.",
                    color = PetroColors.TextDim, fontSize = 13.sp,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        deleting = true
                        scope.launch {
                            val ok = vm.deleteWeek(w.id)
                            deleting = false
                            if (ok) {
                                weekToDelete = null
                                deleteError = null
                                if (viewingOther) vm.refreshAthlete()
                                Toast.makeText(context, "هفته حذف شد", Toast.LENGTH_SHORT).show()
                            } else {
                                deleteError = "حذف هفته انجام نشد"
                            }
                        }
                    },
                    enabled = !deleting,
                ) { Text(if (deleting) "در حال حذف…" else "حذف", color = PetroColors.Red) }
            },
            dismissButton = {
                TextButton(onClick = { weekToDelete = null }, enabled = !deleting) {
                    Text("انصراف", color = PetroColors.Brand)
                }
            },
        )
    }
}

/** ردیف رکورد وب (prRowHtml): آیکون جام + نام «فارسی - انگلیسی» + جزئیات + تاریخ در سمت چپ */
@Composable
private fun PrRow(pr: PersonalRecordDto) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier.size(34.dp).clip(RoundedCornerShape(10.dp))
                .background(Color(0xFFE6A81F).copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center,
        ) {
            TablerIcon("trophy", tint = PetroColors.Yellow, size = 16.dp)
        }
        Column(Modifier.weight(1f)) {
            val title = when {
                !pr.nameFa.isNullOrBlank() && pr.name.isNotBlank() && pr.nameFa != pr.name -> "${pr.nameFa} - ${pr.name}"
                !pr.nameFa.isNullOrBlank() -> pr.nameFa
                else -> pr.name
            }
            Text(title, color = PetroColors.Text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text(
                "${pr.weightKg?.let { Formatters.weight(it) } ?: "—"}kg × ${pr.repsDone?.toString() ?: "—"}" +
                    (pr.est1rm?.let { " — ۱RM تخمینی: ${Formatters.weight(it)}kg" } ?: ""),
                color = PetroColors.TextDim, fontSize = 11.5.sp,
            )
        }
        pr.achievedDate?.let {
            Text(Formatters.isoToJalaliNumeric(it), color = PetroColors.TextDim, fontSize = 11.sp)
        }
    }
}

/** جدول عضلات وب (renderMuscleTable): نام عضله / ست / تناژ + «واحد تناژ: کیلوگرم» */
@Composable
internal fun MuscleTable(muscles: List<MuscleVolumeDto>, maxSets: Int) {
    Column {
        Row(Modifier.fillMaxWidth()) {
            Text("نام عضله", color = PetroColors.TextDim, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text("ست", color = PetroColors.TextDim, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(52.dp), textAlign = TextAlign.Center)
            Text("تناژ", color = PetroColors.TextDim, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(64.dp), textAlign = TextAlign.Center)
        }
        for ((i, m) in muscles.withIndex()) {
            val ratio = if (maxSets > 0) m.sets.toFloat() / maxSets else 0f
            Row(
                Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(MuscleHeatmap.tierNeutralColor(ratio)))
                    Text(m.labelFa.ifBlank { m.key }, color = PetroColors.Text, fontSize = 13.sp)
                }
                Text(
                    Formatters.faGrouped(m.sets), color = PetroColors.TextDim, fontSize = 13.sp,
                    modifier = Modifier.width(52.dp), textAlign = TextAlign.Center,
                )
                Text(
                    if (m.tonnage > 0) Formatters.faGrouped(m.tonnage) else "—",
                    color = PetroColors.TextDim, fontSize = 13.sp,
                    modifier = Modifier.width(64.dp), textAlign = TextAlign.Center,
                )
            }
            if (i < muscles.lastIndex) HorizontalDivider(color = PetroColors.Border, thickness = 1.dp)
        }
        Text(
            "واحد تناژ: کیلوگرم", color = PetroColors.TextMute, fontSize = 10.5.sp,
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp), textAlign = TextAlign.Left,
        )
    }
}

/** چیپ معیار نمودار هفتگی وب (.week-chart-metric-toggle): آیکون بالا، برچسب پایین؛ فعال = گرادیان */
@Composable
private fun MetricChip(metric: WeekMetric, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(9.dp))
            .then(
                if (selected) Modifier.background(Brush.horizontalGradient(listOf(PetroColors.Brand, PetroColors.Brand2)))
                else Modifier.background(PetroColors.Panel2)
            )
            .then(
                if (selected) Modifier
                else Modifier.border(BorderStroke(1.dp, PetroColors.Border), RoundedCornerShape(9.dp))
            )
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp, horizontal = 3.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            TablerIcon(metric.icon, tint = if (selected) Color.White else PetroColors.TextDim, size = 15.dp)
            Text(
                metric.label, color = if (selected) Color.White else PetroColors.TextDim,
                fontSize = 9.5.sp, fontWeight = FontWeight.Bold, maxLines = 1,
            )
        }
    }
}

/** نیم‌رینگ ۱۸۰ درجه‌ی وب (halfRingSvg): مسیر از چپ به راست از بالا، ضخامت ۱۰، رنگ زرد */
@Composable
private fun HalfRingGauge(pct: Int) {
    val frac = pct.coerceIn(0, 100) / 100f
    Box(Modifier.fillMaxWidth().height(56.dp), contentAlignment = Alignment.BottomCenter) {
        Canvas(Modifier.fillMaxWidth().height(56.dp)) {
            val stroke = 9.dp.toPx()
            val cx = size.width / 2f
            val cy = size.height * 48f / 56f
            val r = size.width * 38f / 100f
            val topLeft = Offset(cx - r, cy - r)
            val arcSize = Size(r * 2f, r * 2f)
            drawArc(PetroColors.Panel2, 180f, 180f, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            if (frac > 0f) {
                drawArc(PetroColors.Yellow, 180f, 180f * frac, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            }
        }
        Text(
            "$pct٪", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = PetroColors.Text,
            modifier = Modifier.padding(bottom = 2.dp),
        )
    }
}

/** کاشی موزاییک وب (.week-tile): پس‌زمینه bg-2، نیم‌رینگ، ۶ آمار، حذف فقط برای ادمین؛
 * ضربه روی بدنه → ویرایش هفته (data-edit-week وب)، فقط آمار شعله → مودال عضلانی */
@Composable
private fun WeekTile(
    w: WeekDto,
    isAdmin: Boolean,
    onOpenMuscles: () -> Unit,
    onEditWeek: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(PetroColors.Bg2)
            .border(BorderStroke(1.dp, PetroColors.Border), RoundedCornerShape(14.dp))
            .clickable(onClick = onEditWeek)
            .padding(top = 10.dp, bottom = 8.dp, start = 6.dp, end = 6.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            HalfRingGauge(pct = w.pct ?: 0)
            // ترتیب وب: تاریخ، شماره هفته، وزن / تناژ، رکورد، ست (شعله = دکمه‌ی مودال عضلانی)
            val stats = listOf(
                Triple("calendar", Formatters.isoToJalaliShort(w.createdAt), false),
                Triple("list-numbers", Formatters.faGrouped(w.weekNumber), false),
                Triple("scale", w.bodyWeightKg?.let { Formatters.faGrouped(it) } ?: "—", false),
                Triple("weight", Formatters.faGrouped(w.totalTonnage), false),
                Triple("trophy", Formatters.faGrouped(w.prCount), false),
                Triple("flame", Formatters.faGrouped(w.doneSets ?: 0), true),
            )
            for (row in stats.chunked(3)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    for ((icon, num, isFlame) in row) {
                        Column(
                            Modifier.weight(1f)
                                .then(if (isFlame) Modifier.clickable(onClick = onOpenMuscles) else Modifier),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            TablerIcon(icon, tint = PetroColors.Yellow, size = 14.dp)
                            Text(num, color = PetroColors.Text, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }
        if (isAdmin) {
            Box(
                Modifier.align(Alignment.TopEnd).padding(5.dp).size(22.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(PetroColors.Red.copy(alpha = 0.12f))
                    .border(BorderStroke(1.dp, PetroColors.Red.copy(alpha = 0.35f)), RoundedCornerShape(7.dp))
                    .clickable(onClick = onDelete),
                contentAlignment = Alignment.Center,
            ) {
                TablerIcon("trash", tint = PetroColors.Red, size = 12.dp)
            }
        }
    }
}
