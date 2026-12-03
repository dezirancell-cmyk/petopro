package ir.petropro.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.petropro.app.core.BA_ACTIVITY_LEVELS
import ir.petropro.app.core.BA_GOAL_TYPES
import ir.petropro.app.core.BaRing
import ir.petropro.app.core.Formatters
import ir.petropro.app.core.POSTURE_PROBLEMS
import ir.petropro.app.core.baHistoryValue
import ir.petropro.app.core.baHistoryVisible
import ir.petropro.app.core.baPhotoSource
import ir.petropro.app.core.evalBmi
import ir.petropro.app.core.evalBodyFat
import ir.petropro.app.core.evalIdealWeight
import ir.petropro.app.core.evalRmr
import ir.petropro.app.core.evalTdee
import ir.petropro.app.core.injuryRowDate
import ir.petropro.app.core.pathLabel
import ir.petropro.app.domain.RoleTabs
import ir.petropro.app.network.BodyAnalysisCalculateRequest
import ir.petropro.app.network.BodyAnalysisDto
import ir.petropro.app.network.CorrectivePicksRequest
import ir.petropro.app.ui.AthletesViewModel
import ir.petropro.app.ui.BodyAnalysisViewModel
import ir.petropro.app.ui.Navigator
import ir.petropro.app.ui.SuggestViewModel
import ir.petropro.app.ui.ViewModelFactory
import ir.petropro.app.ui.components.AssetImage
import ir.petropro.app.ui.components.AthletePicker
import ir.petropro.app.ui.components.EmptyState
import ir.petropro.app.ui.components.LimeButton
import ir.petropro.app.ui.components.Pill
import ir.petropro.app.ui.components.PrimaryButton
import ir.petropro.app.ui.components.ReadinessTrendCard
import ir.petropro.app.ui.components.SecondaryButton
import ir.petropro.app.ui.components.SectionTitle
import ir.petropro.app.ui.components.TablerIcon
import ir.petropro.app.ui.components.petroFieldColors
import ir.petropro.app.ui.theme.PetroColors
import kotlinx.coroutines.launch

/** گزینه‌های تجهیزات و زمان جلسه — همان فهرست‌های ثابت وب (REQ_EQUIPMENT_FA / SESSION_TIME_FA) */
private val EQUIPMENT_OPTS = listOf(
    "full_gym" to "باشگاه کامل", "barbell_dumbbell" to "هالتر و دمبل", "dumbbell_band" to "دمبل و کش",
    "band_bodyweight" to "کش و وزنه بدن", "bodyweight_only" to "فقط وزنه بدن", "home_limited" to "خانه با فضای محدود",
)
private val SESSION_OPTS = listOf(
    "lt30" to "کمتر از ۳۰ دقیقه", "t30_45" to "۳۰ تا ۴۵ دقیقه", "t45_60" to "۴۵ تا ۶۰ دقیقه",
    "t60_90" to "۶۰ تا ۹۰ دقیقه", "gt90" to "بیش از ۹۰ دقیقه",
)
private val BODY_TYPES = listOf(
    "lean" to "لاغر", "fit" to "فرم", "average" to "متوسط",
    "slightly_high" to "کمی بالا", "high" to "بالا", "very_high" to "خیلی بالا",
)

/**
 * «آنالیز بدن» — زیرتب «برنامه من» در وب: آخرین آنالیز (۵ حلقه‌ی BMI/چربی/وزن ایده‌آل/TDEE/RMR،
 * عکس فرم بدن، مسیر پیشنهادی) + تاریخچه + ثبت/ویرایش آنالیز جدید (محاسبه سمت سرور).
 * همه‌ی داده از GET /api/body-analysis/latest|history می‌آید و آفلاین کش می‌شود.
 */
@Composable
fun BodyAnalysisScreen(factory: ViewModelFactory, navigator: Navigator, role: String?, showAthletePicker: Boolean = false) {
    val vm: BodyAnalysisViewModel = viewModel(factory = factory)
    val ui by vm.ui.collectAsStateWithLifecycle()
    val athletesVm: AthletesViewModel = viewModel(factory = factory)
    val athletes by athletesVm.users.collectAsStateWithLifecycle()
    val ownId = factory.appContainer.sessionStore.ownerUserId
    var showForm by remember { mutableStateOf(false) }
    var editSource by remember { mutableStateOf<BodyAnalysisDto?>(null) }
    var deleteTarget by remember { mutableStateOf<BodyAnalysisDto?>(null) }
    var justSaved by remember { mutableStateOf(false) }
    var selectedAthleteId by remember { mutableStateOf<Int?>(null) }
    var showSuggest by remember { mutableStateOf(false) }
    var showCorrectiveForm by remember { mutableStateOf(false) }
    var showCorrectiveSuggest by remember { mutableStateOf(false) }
    val viewingOther = selectedAthleteId != null && selectedAthleteId != ownId
    val viewedAthleteId = if (viewingOther) selectedAthleteId!! else ownId
    val viewedName = athletes.firstOrNull { it.id == viewedAthleteId }?.let {
        it.fullName?.takeIf { n -> n.isNotBlank() } ?: it.username
    } ?: "شما"
    val athleteUi by vm.athleteUi.collectAsStateWithLifecycle()
    val displayUi = if (viewingOther) (athleteUi ?: ir.petropro.app.ui.BodyAnalysisUi(loaded = false)) else ui
    val trend by vm.athleteTrend.collectAsStateWithLifecycle()

    LaunchedEffect(selectedAthleteId) {
        vm.loadAthlete(if (viewingOther) selectedAthleteId else null)
    }

    // روندِ آمادگیِ ورزشکارِ انتخاب‌شده (آنالیز ورزشکاران وب: #baReadinessTrend)
    LaunchedEffect(viewedAthleteId, showAthletePicker) {
        if (showAthletePicker) vm.loadTrend(viewedAthleteId)
    }

    if (showSuggest) {
        SuggestPlanScreen(factory, viewedAthleteId, viewedName, corrective = false, onBack = { showSuggest = false })
        return
    }
    if (showCorrectiveSuggest) {
        SuggestPlanScreen(factory, viewedAthleteId, viewedName, corrective = true, onBack = { showCorrectiveSuggest = false })
        return
    }
    if (showCorrectiveForm) {
        CorrectiveFormScreen(
            factory, viewedAthleteId, viewedName,
            gender = displayUi.latest?.gender ?: "male",
            onSuggest = { showCorrectiveForm = false; showCorrectiveSuggest = true },
            onBack = { showCorrectiveForm = false },
        )
        return
    }
    if (showForm) {
        BodyAnalysisForm(
            factory = factory,
            athleteId = viewedAthleteId,
            initial = editSource,
            onCancel = { showForm = false; editSource = null },
            onSubmit = { req -> vm.calculate(req) },
            onSuccess = { justSaved = true; showForm = false; editSource = null },
        )
        return
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 110.dp),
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
        if (showAthletePicker && trend.isNotEmpty()) {
            item { ReadinessTrendCard(days = trend) }
        }
        if (justSaved) {
            item { Text("آنالیز جدید ثبت و ذخیره شد.", color = PetroColors.Green, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
        }
        // دکمه‌ی «+ برنامه جدید» بالای صفحه وب (.myprogram-action-row.ba-top-action-row):
        // همیشه بالای صفحه است و فرم آنالیز بدن (جدید) را باز می‌کند.
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                LimeButton(
                    "برنامه جدید", icon = "plus",
                    fontSize = 12.5.sp,
                    contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp),
                    onClick = { editSource = null; showForm = true },
                )
            }
        }
        if (!displayUi.loaded) {
            item { EmptyState("در حال دریافت آنالیز بدن…") }
            return@LazyColumn
        }
        val latest = displayUi.latest
        if (latest == null) {
            // حالت خالی وب: «هنوز آنالیز بدنی ثبت نشده است.»
            item { EmptyState("هنوز آنالیز بدنی ثبت نشده است.") }
        } else {
            item { BodyAnalysisResult(latest) }
            // ردیف دکمه‌های وب (myprogram-action-row): ویرایش + [پیشنهاد برنامه، فقط
            // غیرورزشکار] + حرکات اصلاحی؛ همه .btn-sm و در سمت چپ (flex-end در RTL).
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                    LimeButton(
                        "ویرایش آنالیز بدن", icon = "edit",
                        fontSize = 12.5.sp,
                        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp),
                        onClick = { editSource = latest; showForm = true },
                    )
                    if (role != RoleTabs.ATHLETE) {
                        SecondaryButton(
                            "پیشنهاد برنامه تمرینی و غذایی",
                            fontSize = 12.5.sp,
                            contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp),
                            onClick = { showSuggest = true },
                        )
                    }
                    SecondaryButton(
                        "پیشنهاد حرکات اصلاحی",
                        fontSize = 12.5.sp,
                        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp),
                        onClick = { showCorrectiveForm = true },
                    )
                }
            }
        }
        if (displayUi.history.isNotEmpty() && baHistoryVisible(displayUi.history.size)) {
            item { BaSectionTitle("history", "تاریخچه‌ی آنالیزها") }
            item {
                // کارت تاریخچه‌ی وب (.ba-card): یک کارت با همه‌ی ردیف‌ها و جداکننده.
                Box(
                    Modifier.fillMaxWidth()
                        .background(PetroColors.Panel2, RoundedCornerShape(9.dp))
                        .border(1.dp, PetroColors.Border, RoundedCornerShape(9.dp))
                        .padding(16.dp),
                ) {
                    Column {
                        displayUi.history.forEachIndexed { index, h ->
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                // ردیف تاریخچه‌ی وب: تاریخِ خامِ میلادی + «N kg · N٪ چربی» در یک ردیف
                                Text(
                                    "${injuryRowDate(h.createdAt ?: "")} — ${baHistoryValue(h.weightKg, h.bodyFatPercent)}",
                                    color = PetroColors.Text, fontSize = 14.sp,
                                )
                                if (role == RoleTabs.ADMIN) {
                                    TextButton(onClick = { deleteTarget = h }) { Text("حذف", color = PetroColors.Red) }
                                }
                            }
                            if (index < displayUi.history.size - 1) {
                                Box(Modifier.fillMaxWidth().padding(vertical = 8.dp).height(1.dp).background(PetroColors.Border))
                            }
                        }
                    }
                }
            }
        }
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = PetroColors.Panel,
            title = { Text("حذف آنالیز", color = PetroColors.Text) },
            text = { Text("این آنالیز از تاریخچه حذف شود؟", color = PetroColors.TextDim) },
            confirmButton = {
                TextButton(onClick = {
                    vm.delete(target.id)
                    deleteTarget = null
                }) { Text("حذف", color = PetroColors.Red) }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("انصراف", color = PetroColors.TextDim) } },
        )
    }
}

@Composable
/** عنوان بخشِ h3 وب در صفحه‌ی آنالیز بدن (با آیکون مربوطه؛ h3 وب قانون خاصی ندارد و اندازه‌ی پیش‌فرض مرورگر ≈ 18px است). */
@Composable
private fun BaSectionTitle(icon: String, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TablerIcon(icon, tint = PetroColors.Text, size = 18.dp)
        Text(text, color = PetroColors.Text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
}

/**
 * نتیجه‌ی آنالیز وب (baAnalysisResultCore در app_js.js:8348) — در صفحه‌ی «آنالیز بدن»
 * و در بخش آنالیزِ فرم «درخواست برنامه» (نتیجه‌ی «محاسبه و نمایش آنالیز بدن») استفاده می‌شود.
 */
@Composable
fun BodyAnalysisResult(a: BodyAnalysisDto) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (a.safetyStatus == "needs_review") {
            Row(
                Modifier.fillMaxWidth()
                    .background(Color(0xFFFFB400).copy(alpha = 0.12f), RoundedCornerShape(9.dp))
                    .border(1.dp, Color(0xFFFFB400).copy(alpha = 0.4f), RoundedCornerShape(9.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TablerIcon("alert-triangle", tint = PetroColors.Text, size = 18.dp)
                Text(
                    "برخی مقادیر خارج از محدوده‌ی معمول است؛ پیشنهاد می‌شود قبل از شروع برنامه‌ی تهاجمی، با مربی/پزشک مشورت شود.",
                    color = PetroColors.Text, fontSize = 12.5.sp,
                )
            }
        }
        BaSectionTitle("scan", "آنالیز بدن شما")
        val rings = listOfNotNull(
            evalBmi(a.bmi), evalBodyFat(a.bodyFatPercent, a.gender),
            evalIdealWeight(a.weightKg, a.idealWeightMinKg, a.idealWeightMaxKg),
            evalTdee(a.tdee), evalRmr(a.bmr),
        )
        // ردیف وب (.ba-photo-ring-row): عکس ۵۵٪ + ستون حلقه‌ها؛ ارتفاع عکس برابر ستون حلقه‌هاست.
        Row(
            Modifier.fillMaxWidth().height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            val img = baPhotoSource(a.photoPath, a.gender, a.bodyTypeId)
            Box(
                Modifier.weight(1.22f).fillMaxHeight().clip(RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center,
            ) {
                AssetImage(
                    img,
                    Modifier.fillMaxSize(),
                    fallback = { TablerIcon("user", tint = PetroColors.TextMute, size = 48.dp) },
                )
            }
            if (rings.isNotEmpty()) {
                Column(
                    Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for (ring in rings) BaRingTile(ring)
                }
            }
        }
        // راهنمای رنگ حلقه‌ها وب (.ba-ring-legend): نرمال / اضافه / کسری.
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LegendDot(Color(0xFF3B82F6), "نرمال")
            LegendDot(Color(0xFFEF4444), "اضافه")
            LegendDot(Color(0xFFF5B301), "کسری")
        }
        BaSectionTitle("route", "مسیر پیشنهادی")
        Box(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(9.dp))
                .background(Brush.horizontalGradient(listOf(PetroColors.Brand, PetroColors.Brand2)))
                .padding(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(pathLabel(a.recommendedPath), color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                a.recommendationReason?.takeIf { it.isNotBlank() }?.let {
                    Text(it, color = Color.White.copy(alpha = 0.9f), fontSize = 12.sp)
                }
            }
        }
    }
}

/** کارت حلقه‌ای وب (.ba-ring-tile): رینگ سمت راست + اطلاعات سمت چپ. */
@Composable
private fun BaRingTile(ring: BaRing) {
    Row(
        Modifier.fillMaxWidth()
            .background(PetroColors.Panel, RoundedCornerShape(12.dp))
            .border(1.dp, PetroColors.Border, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        BaRingCircle(ring)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(ring.label, color = PetroColors.TextDim, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(ring.statusLabel, color = ring.status.color, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            ring.subText?.let { Text(it, color = PetroColors.TextMute, fontSize = 9.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
    }
}

/** حلقه‌ی وب (baRingSvg: ‏۹۶ واحد با ضخامت ۱۰)؛ در کارتِ موبایل ‏54.72dp‏ نشان داده می‌شود. */
@Composable
private fun BaRingCircle(ring: BaRing, size: Dp = 54.72.dp) {
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = size.toPx() * 10f / 96f
            drawArc(Color(0xFF2A3550), -90f, 360f, false, style = Stroke(stroke))
            if (ring.pct > 0f) drawArc(ring.status.color, -90f, 3.6f * ring.pct, false, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(ring.valueText, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = PetroColors.Text, maxLines = 1)
            if (ring.unit.isNotBlank()) Text(ring.unit, fontSize = 8.5.sp, color = PetroColors.TextMute, maxLines = 1)
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(10.dp).clip(RoundedCornerShape(2.dp)).background(color))
        Text(label, color = PetroColors.TextMute, fontSize = 11.5.sp)
    }
}

/** فرم ثبت/ویرایش آنالیز — همان فیلدهایی که ba_run_engine سرور می‌خواند */
@Composable
private fun BodyAnalysisForm(
    factory: ViewModelFactory,
    athleteId: Int,
    initial: BodyAnalysisDto?,
    onCancel: () -> Unit,
    onSubmit: suspend (BodyAnalysisCalculateRequest) -> Result<BodyAnalysisDto>,
    onSuccess: () -> Unit,
) {
    var gender by remember { mutableStateOf(initial?.gender ?: "male") }
    var age by remember { mutableStateOf(initial?.age?.toString() ?: "") }
    var height by remember { mutableStateOf(initial?.heightCm?.let { Formatters.weight(it) } ?: "") }
    var weight by remember { mutableStateOf(initial?.weightKg?.let { Formatters.weight(it) } ?: "") }
    var bodyType by remember { mutableStateOf(initial?.bodyTypeId ?: "") }
    var activity by remember { mutableStateOf(initial?.activityLevel ?: "moderate") }
    var goal by remember { mutableStateOf(initial?.goalType ?: "maintain") }
    var waist by remember { mutableStateOf(initial?.waistCm?.let { Formatters.weight(it) } ?: "") }
    var neck by remember { mutableStateOf(initial?.neckCm?.let { Formatters.weight(it) } ?: "") }
    var hip by remember { mutableStateOf(initial?.hipCm?.let { Formatters.weight(it) } ?: "") }
    var equipment by remember { mutableStateOf(initial?.equipment?.toSet() ?: emptySet()) }
    var sessionTime by remember { mutableStateOf(initial?.sessionTime ?: "") }
    var needsCorrective by remember { mutableStateOf(false) }
    var problems by remember { mutableStateOf(emptySet<String>()) }
    var pain by remember { mutableStateOf("none") }
    var picksSaving by remember { mutableStateOf(false) }
    var picksSaved by remember { mutableStateOf(false) }
    var picksError by remember { mutableStateOf<String?>(null) }
    val suggestVm: SuggestViewModel = viewModel(factory = factory)
    var error by remember { mutableStateOf<String?>(null) }
    var submitting by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun num(text: String): Double? = Formatters.normalizeDigits(text).toDoubleOrNull()

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                SectionTitle(if (initial == null) "ثبت آنالیز بدن" else "ویرایش آنالیز بدن")
                TextButton(onClick = onCancel) { Text("بازگشت", color = PetroColors.TextDim) }
            }
            Text(
                "محاسبه (BMI، درصد چربی، کالری و مسیر پیشنهادی) سمت سرور انجام می‌شود؛ نتیجه بلافاصله ذخیره و نمایش داده می‌شود.",
                color = PetroColors.TextDim, fontSize = 13.sp,
            )
        }
        item {
            Text("جنسیت", color = PetroColors.Text, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChipOption("مرد", gender == "male") { gender = "male" }
                ChipOption("زن", gender == "female") { gender = "female" }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("سن (سال)", age, Modifier.weight(1f)) { age = it }
                NumField("قد (cm)", height, Modifier.weight(1f)) { height = it }
                NumField("وزن (kg)", weight, Modifier.weight(1f)) { weight = it }
            }
        }
        item {
            Text("فرم بدن", color = PetroColors.Text, fontWeight = FontWeight.Bold)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((key, label) in BODY_TYPES) {
                    val id = "${gender}_$key"
                    val selected = bodyType == id
                    Column(
                        Modifier.width(86.dp).clip(RoundedCornerShape(12.dp))
                            .background(if (selected) PetroColors.Brand.copy(alpha = 0.2f) else PetroColors.Panel2)
                            .border(1.dp, if (selected) PetroColors.Lime else PetroColors.Border, RoundedCornerShape(12.dp))
                            .clickable { bodyType = if (selected) "" else id }
                            .padding(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        AssetImage(
                            "/static/body-types/$gender/$key.webp",
                            Modifier.size(74.dp, 92.dp),
                            fallback = { Box(Modifier.size(74.dp, 92.dp), contentAlignment = Alignment.Center) { TablerIcon("user", tint = PetroColors.TextMute, size = 32.dp) } },
                        )
                        Text(label, fontSize = 12.sp, color = PetroColors.Text, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }
        }
        item {
            Text("سطح فعالیت", color = PetroColors.Text, fontWeight = FontWeight.Bold)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((key, label) in BA_ACTIVITY_LEVELS) ChipOption(label, activity == key) { activity = key }
            }
        }
        item {
            Text("هدف", color = PetroColors.Text, fontWeight = FontWeight.Bold)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((key, label) in BA_GOAL_TYPES) ChipOption(label, goal == key) { goal = key }
            }
        }
        item {
            Text("اندازه‌گیری‌ها (برای روش Navy؛ اختیاری)", color = PetroColors.Text, fontWeight = FontWeight.Bold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField("دور کمر (cm)", waist, Modifier.weight(1f)) { waist = it }
                NumField("دور گردن (cm)", neck, Modifier.weight(1f)) { neck = it }
                if (gender == "female") NumField("دور باسن (cm)", hip, Modifier.weight(1f)) { hip = it }
            }
        }
        item {
            Text("تجهیزات در دسترس", color = PetroColors.Text, fontWeight = FontWeight.Bold)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((key, label) in EQUIPMENT_OPTS) {
                    ChipOption(label, equipment.contains(key)) {
                        equipment = if (equipment.contains(key)) equipment - key else equipment + key
                    }
                }
            }
        }
        item {
            Text("زمان هر جلسه", color = PetroColors.Text, fontWeight = FontWeight.Bold)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((key, label) in SESSION_OPTS) ChipOption(label, sessionTime == key) { sessionTime = key }
            }
        }
        // بخش حرکات اصلاحی وب (rq_want_corrective): اسلایدر ۱۵ مشکل قامتی + درد + ثبت انتخاب‌ها
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = needsCorrective, onCheckedChange = { needsCorrective = it })
                Text("نیاز به حرکات اصلاحی", color = PetroColors.Text, fontWeight = FontWeight.Bold)
            }
        }
        if (needsCorrective) {
            item {
                Text("مشکلات قامتی (یک یا چند مورد را انتخاب کنید)", color = PetroColors.Text, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for ((id, file, label) in POSTURE_PROBLEMS) {
                        val selected = problems.contains(id)
                        Column(
                            Modifier.width(86.dp).clip(RoundedCornerShape(12.dp))
                                .background(if (selected) PetroColors.Brand.copy(alpha = 0.2f) else PetroColors.Panel2)
                                .border(1.dp, if (selected) PetroColors.Lime else PetroColors.Border, RoundedCornerShape(12.dp))
                                .clickable { problems = if (selected) problems - id else problems + id }
                                .padding(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            AssetImage(
                                "/static/posture-issues/$gender/$file.webp",
                                Modifier.size(74.dp, 92.dp),
                                fallback = { Box(Modifier.size(74.dp, 92.dp), contentAlignment = Alignment.Center) { TablerIcon("user", tint = PetroColors.TextMute, size = 32.dp) } },
                            )
                            Text(label, fontSize = 12.sp, color = PetroColors.Text, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
            }
            item {
                Text("درد یا آسیب فعلی", color = PetroColors.Text, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChipOption("ندارم", pain == "none") { pain = "none" }
                    ChipOption("دارم", pain == "yes") { pain = "yes" }
                }
                if (pain == "yes") {
                    Text(
                        "به‌علت درد یا آسیبِ فعلی، برنامه‌ی اصلاحیِ خودکار ساخته نمی‌شود؛ ابتدا با پزشک یا فیزیوتراپیست مشورت کنید.",
                        color = PetroColors.Red, fontSize = 13.sp,
                    )
                }
            }
            item {
                SecondaryButton(
                    if (picksSaving) "در حال ثبت…" else "ثبت حرکات اصلاحی",
                    enabled = !picksSaving,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        if (problems.isEmpty()) { picksError = "حداقل یک مشکل قامتی را انتخاب کنید"; return@SecondaryButton }
                        if (equipment.isEmpty()) { picksError = "تجهیزات در دسترس را انتخاب کنید"; return@SecondaryButton }
                        picksSaving = true
                        picksError = null
                        scope.launch {
                            val err = suggestVm.savePicks(
                                CorrectivePicksRequest(
                                    issues = problems.toList(), gender = gender, pain = pain,
                                    equipment = equipment.toList(),
                                    sessionTime = sessionTime.ifBlank { null },
                                    athleteId = if (athleteId != factory.appContainer.sessionStore.ownerUserId) athleteId else null,
                                ),
                            )
                            picksSaving = false
                            if (err == null) picksSaved = true else picksError = err
                        }
                    },
                )
                if (picksSaved) {
                    Text(
                        "انتخاب‌های قامتی ثبت شد؛ پس از ثبت آنالیز، از دکمه‌ی «پیشنهاد حرکات اصلاحی» برنامه‌ی اصلاحی بگیرید.",
                        color = PetroColors.Green, fontSize = 13.sp,
                    )
                }
                picksError?.let { Text(it, color = PetroColors.Red, fontSize = 13.sp) }
            }
        }
        error?.let { item { Text(it, color = PetroColors.Red, fontSize = 13.sp) } }
        item {
            PrimaryButton(
                if (submitting) "در حال محاسبه…" else "محاسبه و نمایش آنالیز بدن",
                enabled = !submitting,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val ageInt = Formatters.normalizeDigits(age).toIntOrNull()
                    val heightD = num(height)
                    val weightD = num(weight)
                    if (ageInt == null || ageInt <= 0 || heightD == null || heightD <= 0 || weightD == null || weightD <= 0) {
                        error = "سن، قد و وزن باید مقداری مثبت باشند"
                        return@PrimaryButton
                    }
                    submitting = true
                    error = null
                    scope.launch {
                        val r = onSubmit(
                            BodyAnalysisCalculateRequest(
                                gender = gender, age = ageInt, heightCm = heightD, weightKg = weightD,
                                bodyTypeId = bodyType.ifBlank { null },
                                waistCm = num(waist), neckCm = num(neck),
                                hipCm = if (gender == "female") num(hip) else null,
                                activityLevel = activity, goalType = goal,
                                equipment = equipment.toList(),
                                sessionTime = sessionTime.ifBlank { null },
                                athleteId = if (athleteId != factory.appContainer.sessionStore.ownerUserId) athleteId else null,
                            ),
                        )
                        submitting = false
                        r.onSuccess { onSuccess() }
                        r.onFailure { error = it.message ?: "محاسبه‌ی آنالیز انجام نشد" }
                    }
                },
            )
        }
    }
}

@Composable
private fun ChipOption(label: String, selected: Boolean, onClick: () -> Unit) {
    Pill(label, if (selected) PetroColors.Lime else PetroColors.TextMute, Modifier.clickable(onClick = onClick))
}

@Composable
private fun NumField(label: String, value: String, modifier: Modifier, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(Formatters.normalizeDigits(it).filter { c -> c.isDigit() || c == '.' }) },
        label = { Text(label) },
        singleLine = true,
        colors = petroFieldColors(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier,
    )
}
