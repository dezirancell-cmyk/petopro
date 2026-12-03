package ir.petropro.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.petropro.app.core.Formatters
import ir.petropro.app.core.POSTURE_PROBLEMS
import ir.petropro.app.core.REQ_BODY_TYPES
import ir.petropro.app.core.REQ_DEFAULT_AGE
import ir.petropro.app.core.REQ_DEFAULT_DAYS
import ir.petropro.app.core.REQ_DEFAULT_EQUIPMENT
import ir.petropro.app.core.REQ_DEFAULT_GENDER
import ir.petropro.app.core.REQ_DEFAULT_HEIGHT
import ir.petropro.app.core.REQ_DEFAULT_HIP
import ir.petropro.app.core.REQ_DEFAULT_NECK
import ir.petropro.app.core.REQ_DEFAULT_WAIST
import ir.petropro.app.core.REQ_DEFAULT_WEIGHT
import ir.petropro.app.core.injuryRowDate
import ir.petropro.app.core.reqActivityLevel
import ir.petropro.app.core.reqGoalType
import ir.petropro.app.core.reqLimitationsToggle
import ir.petropro.app.core.reqStepperNext
import ir.petropro.app.core.programRequestSummaryText
import ir.petropro.app.domain.RoleTabs
import ir.petropro.app.network.CorrectivePicksRequest
import ir.petropro.app.network.BodyAnalysisCalculateRequest
import ir.petropro.app.network.BodyAnalysisDto
import ir.petropro.app.network.DietRequestCreateRequest
import ir.petropro.app.network.ProgramRequestCreateRequest
import ir.petropro.app.network.ProgramRequestDto
import ir.petropro.app.ui.RequestsViewModel
import ir.petropro.app.ui.BodyAnalysisViewModel
import ir.petropro.app.ui.Navigator
import ir.petropro.app.ui.SuggestViewModel
import ir.petropro.app.ui.ViewModelFactory
import ir.petropro.app.ui.components.AssetImage
import ir.petropro.app.ui.components.EmptyState
import ir.petropro.app.ui.components.PetroCard
import ir.petropro.app.ui.components.SelectField
import ir.petropro.app.ui.components.Pill
import ir.petropro.app.ui.components.PrimaryButton
import ir.petropro.app.ui.components.SecondaryButton
import ir.petropro.app.ui.components.SectionTitle
import ir.petropro.app.ui.components.TablerIcon
import ir.petropro.app.ui.components.petroFieldColors
import ir.petropro.app.ui.theme.PetroColors
import kotlinx.coroutines.launch

/** فهرست‌های ثابت فرم درخواست — دقیقاً GOAL_FA / EXPERIENCE_FA / ... وب (app_py.py:8511-8583) */
private val GOAL_OPTS = listOf(
    "weight_loss" to "کاهش وزن و چربی‌سوزی", "hypertrophy" to "افزایش حجم عضلانی (هایپرتروفی)",
    "strength" to "افزایش قدرت (پاورلیفتینگ/قدرتی)", "general_fitness" to "تناسب اندام عمومی",
    "cardio" to "آمادگی جسمانی (کاردیو و استقامت)", "competition" to "مسابقه یا رویداد خاص",
    "rehab" to "توان‌بخشی/بازتوانی", "other" to "سایر",
)
private val EXPERIENCE_OPTS = listOf(
    "newbie" to "کاملاً مبتدی (کمتر از ۳ ماه)", "beginner_exp" to "مبتدی با تجربه (۳ تا ۱۲ ماه)",
    "intermediate" to "متوسط (۱ تا ۳ سال)", "advanced" to "پیشرفته (بیش از ۳ سال)", "pro" to "ورزشکار حرفه‌ای",
)
private val EQUIPMENT_OPTS = listOf(
    "full_gym" to "باشگاه کامل (دستگاه، هالتر، دمبل، سیم‌کش)", "barbell_dumbbell" to "فقط هالتر و دمبل",
    "dumbbell_band" to "دمبل و کش", "band_bodyweight" to "کش و وزنه بدن",
    "bodyweight_only" to "فقط وزنه بدن", "home_limited" to "خانه با فضای محدود", "other" to "سایر",
)
private val LIMITATION_OPTS = listOf(
    "none" to "بدون محدودیت", "low_back" to "کمردرد / دیسک کمر", "knee" to "زانودرد / آسیب مینیسک",
    "shoulder" to "شانه‌درد / دررفتگی", "neck" to "گردن‌درد", "wrist_ankle" to "مچ دست / مچ پا",
    "bp_heart" to "فشار خون / قلبی", "other" to "سایر",
)
private val SESSION_OPTS = listOf(
    "lt30" to "کمتر از ۳۰ دقیقه", "t30_45" to "۳۰ تا ۴۵ دقیقه", "t45_60" to "۴۵ تا ۶۰ دقیقه",
    "t60_90" to "۶۰ تا ۹۰ دقیقه", "gt90" to "بیش از ۹۰ دقیقه",
)
private val PRIORITY_OPTS = listOf(
    "volume" to "حجم بالا (تعداد ست زیاد)", "intensity" to "شدت بالا (وزنه سنگین)",
    "balanced" to "ترکیبی (حجم و شدت متعادل)", "hiit" to "تمرینات تناوبی (HIIT)",
)
private val MOVEMENT_OPTS = listOf(
    "free_weights" to "حرکات با وزنه آزاد (هالتر، دمبل)", "machines" to "دستگاه‌های باشگاه",
    "bodyweight" to "حرکات با وزن بدن", "bands" to "کش و باند", "mixed" to "ترکیبی از همه",
)
private val HEALTH_OPTS = listOf(
    "excellent" to "عالی", "good" to "خوب", "moderate" to "متوسط", "condition" to "دارای بیماری زمینه‌ای",
)
private val ACTIVITY_OPTS = listOf(
    "1" to "۱ - کم‌تحرک", "2" to "۲ - سبک (۱ تا ۲ روز ورزش)", "3" to "۳ - متوسط (۳ تا ۵ روز)",
    "4" to "۴ - سنگین (۶ تا ۷ روز)", "5" to "۵ - فوق‌سنگین (حرفه‌ای)",
)
private val DIET_GOAL_OPTS = listOf(
    "cut" to "کاهش وزن", "bulk" to "افزایش وزن / حجم‌گیری", "maintain" to "حفظ وزن",
    "recomp" to "ریکامپوزیشن (کاهش چربی + حفظ عضله)",
)
/** گروه‌های عضلات هدف وب (MG_MUSCLE_GROUPS در app_js.js:8124) — (id، نام فایل، برچسب) */
private val MG_MUSCLE_GROUPS = listOf(
    Triple("full_body", "full-body", "کل بدن (عمومی)"),
    Triple("legs", "legs", "پا (چهارسر و همسترینگ)"),
    Triple("forearms", "forearms", "ساعد"),
    Triple("upper_back", "upper-back", "پشت بالا / ذوزنقه"),
    Triple("chest", "chest", "سینه"),
    Triple("abs", "abs", "شکم"),
)

/**
 * «درخواست برنامه» — فرم یکپارچه‌ی وب (RENDERERS.request در app_js.js:8957):
 * ورزشکار نوع درخواست (تمرینی و/یا غذایی و/یا آنالیز بدن) را انتخاب می‌کند و فرم
 * ارسال می‌شود؛ تاریخچه‌ی درخواست‌های خودش را هم همان‌جا می‌بیند. مربی/مدیر لیست
 * همه‌ی درخواست‌ها را با جزئیات کامل می‌بینند و می‌توانند «بررسی‌شده» کنند
 * (حذف فقط مدیر). بخش آنالیز بدن (تجهیزات، فرم بدن، اندازه‌گیری‌ها، حرکات اصلاحی
 * و «محاسبه و نمایش آنالیز بدن») هم داخل همین فرم است، مثل وب.
 */
@Composable
fun RequestScreen(factory: ViewModelFactory, navigator: Navigator, role: String?) {
    val vm: RequestsViewModel = viewModel(factory = factory)
    val ui by vm.ui.collectAsStateWithLifecycle()
    val isStaff = role == RoleTabs.COACH || role == RoleTabs.ADMIN
    if (isStaff) StaffRequestsList(factory, vm, ui.requests, role) else AthleteRequestForm(factory, navigator, vm, ui.requests)
}

@Composable
private fun AthleteRequestForm(
    factory: ViewModelFactory,
    navigator: Navigator,
    vm: RequestsViewModel,
    history: List<ProgramRequestDto>,
) {
    // مقادیر پیش‌فرض وب (RENDERERS.request): سن ۲۵، قد ۱۷۰، وزن ۶۵، جنسیت زن، ۳ روز، باشگاه کامل.
    var wantTraining by remember { mutableStateOf(true) }
    var wantDiet by remember { mutableStateOf(false) }
    var wantBA by remember { mutableStateOf(false) }
    var age by remember { mutableStateOf(REQ_DEFAULT_AGE) }
    var height by remember { mutableStateOf(REQ_DEFAULT_HEIGHT) }
    var weight by remember { mutableStateOf(REQ_DEFAULT_WEIGHT) }
    var gender by remember { mutableStateOf(REQ_DEFAULT_GENDER) }
    var notes by remember { mutableStateOf("") }
    var goal by remember { mutableStateOf("") }
    var goalOther by remember { mutableStateOf("") }
    var experience by remember { mutableStateOf("") }
    var days by remember { mutableStateOf(REQ_DEFAULT_DAYS) }
    var equipment by remember { mutableStateOf(REQ_DEFAULT_EQUIPMENT) }
    var equipmentOther by remember { mutableStateOf("") }
    var limitations by remember { mutableStateOf(setOf<String>()) }
    var limitationsOther by remember { mutableStateOf("") }
    var sessionTime by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf("") }
    var movementPref by remember { mutableStateOf("") }
    var healthStatus by remember { mutableStateOf("") }
    var healthOther by remember { mutableStateOf("") }
    var targetMuscles by remember { mutableStateOf(setOf<String>()) }
    var activity by remember { mutableStateOf("") }
    var dietGoal by remember { mutableStateOf("") }
    var isAthlete by remember { mutableStateOf(false) }
    var thyroid by remember { mutableStateOf("healthy") }
    // بخش آنالیز بدن وب (rqBodyAnalysisSection).
    var baEquipment by remember { mutableStateOf(REQ_DEFAULT_EQUIPMENT) }
    var baEquipmentOther by remember { mutableStateOf("") }
    var baSessionTime by remember { mutableStateOf("") }
    var bodyType by remember { mutableStateOf("") }
    var waist by remember { mutableStateOf(REQ_DEFAULT_WAIST) }
    var neck by remember { mutableStateOf(REQ_DEFAULT_NECK) }
    var hip by remember { mutableStateOf(REQ_DEFAULT_HIP) }
    var baCalculating by remember { mutableStateOf(false) }
    var baResult by remember { mutableStateOf<BodyAnalysisDto?>(null) }
    var baError by remember { mutableStateOf<String?>(null) }
    // حرکات اصلاحی وب (rq_want_corrective — داخل بخش آنالیز بدن).
    var needsCorrective by remember { mutableStateOf(false) }
    var problems by remember { mutableStateOf(emptySet<String>()) }
    var pain by remember { mutableStateOf("none") }
    var picksSaving by remember { mutableStateOf(false) }
    var picksSaved by remember { mutableStateOf(false) }
    var picksError by remember { mutableStateOf<String?>(null) }
    var showCorrectiveSuggest by remember { mutableStateOf(false) }
    val suggestVm: SuggestViewModel = viewModel(factory = factory)
    val baVm: BodyAnalysisViewModel = viewModel(factory = factory)
    var error by remember { mutableStateOf<String?>(null) }
    var success by remember { mutableStateOf<String?>(null) }
    var submitting by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val meUser by vm.meUser.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { vm.refreshMe() }

    if (showCorrectiveSuggest) {
        SuggestPlanScreen(
            factory, factory.appContainer.sessionStore.ownerUserId, "شما",
            corrective = true, onBack = { showCorrectiveSuggest = false },
        )
        return
    }

    // تجهیزات/زمان جلسه‌ی مؤثر برای آنالیز بدن و حرکات اصلاحی (reqEquipValues و reqSessionValue وب):
    // اگر برنامه‌ی تمرینی انتخاب شده، از همان استفاده می‌شود، وگرنه از بخش آنالیز بدن.
    fun baEquip(): List<String> = if (wantTraining) equipment.toList() else baEquipment.toList()
    fun baSession(): String? = (if (wantTraining) sessionTime else baSessionTime).ifBlank { null }

    fun resetForm() {
        wantTraining = true; wantDiet = false; wantBA = false
        age = REQ_DEFAULT_AGE; height = REQ_DEFAULT_HEIGHT; weight = REQ_DEFAULT_WEIGHT
        gender = REQ_DEFAULT_GENDER; notes = ""; goal = ""; goalOther = ""; experience = ""
        days = REQ_DEFAULT_DAYS; equipment = REQ_DEFAULT_EQUIPMENT; equipmentOther = ""
        limitations = emptySet(); limitationsOther = ""; sessionTime = ""; priority = ""
        movementPref = ""; healthStatus = ""; healthOther = ""; targetMuscles = emptySet()
        activity = ""; dietGoal = ""; isAthlete = false; thyroid = "healthy"
        baEquipment = REQ_DEFAULT_EQUIPMENT; baEquipmentOther = ""; baSessionTime = ""
        bodyType = ""; waist = REQ_DEFAULT_WAIST; neck = REQ_DEFAULT_NECK; hip = REQ_DEFAULT_HIP
        baResult = null; baError = null
        needsCorrective = false; problems = emptySet(); pain = "none"
        picksSaved = false; picksError = null
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                SecondaryButton(
                    "بازگشت به برنامه من", icon = "arrow-right",
                    fontSize = 12.5.sp,
                    contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp),
                    onClick = { navigator.selectTab("myprogram") },
                )
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TablerIcon("mail-plus", tint = PetroColors.Brand, size = 20.dp)
                Text("درخواست برنامه (تمرینی و غذایی)", color = PetroColors.Text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            }
            Text(
                "می‌توانید یک یا هر دو برنامه را درخواست دهید؛ فرم بر اساس انتخاب شما تنظیم می‌شود. مشخصات زیر برای مدیر/مربی ارسال می‌شود تا بر اساس آن برنامه(ها)ی شما تنظیم شود.",
                color = PetroColors.TextDim, fontSize = 13.sp,
            )
        }
        item {
            PetroCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // سه گزینه‌ی نوع درخواست وب (.req-type-row): تمرینی / غذایی / آنالیز بدن.
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ReqTypeTile("barbell", "برنامه تمرینی", wantTraining, Modifier.weight(1f)) { wantTraining = !wantTraining }
                        ReqTypeTile("apple", "برنامه غذایی", wantDiet, Modifier.weight(1f)) { wantDiet = !wantDiet }
                        ReqTypeTile("scan", "آنالیز بدن", wantBA, Modifier.weight(1f)) { wantBA = !wantBA }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ReqLabel("user-star", "مربی")
                        OutlinedTextField(
                            value = meUser?.coachName ?: "",
                            onValueChange = {},
                            readOnly = true,
                            singleLine = true,
                            colors = petroFieldColors(),
                            textStyle = TextStyle(color = PetroColors.Text, fontSize = 14.sp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    // شبکه‌ی مشخصات وب (.req-grid — در موبایل ۲ ستونه).
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ReqLabel("cake", "سن")
                            ReqStepper(age.toDouble(), step = 1.0, min = 8.0, max = 100.0) { age = it.toInt() }
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ReqLabel("ruler-2", "قد (سانتی‌متر)")
                            ReqStepper(height, step = 1.0, min = 100.0, max = 250.0) { height = it }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ReqLabel("weight", "وزن (کیلوگرم)")
                            ReqStepper(weight, step = 1.0, min = 30.0, max = 300.0) { weight = it }
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ReqLabel("gender-bigender", "جنسیت", required = true)
                            ReqGenderToggle(gender) { gender = it }
                        }
                    }
                    if (wantDiet || wantBA) {
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                ReqLabel("run", "سطح فعالیت روزانه", required = true)
                                SelectField(value = ACTIVITY_OPTS.firstOrNull { it.first == activity }?.second ?: "", options = ACTIVITY_OPTS, placeholder = "انتخاب کنید", onSelect = { activity = it })
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                ReqLabel("target-arrow", "هدف تغذیه/بدنی", required = true)
                                SelectField(value = DIET_GOAL_OPTS.firstOrNull { it.first == dietGoal }?.second ?: "", options = DIET_GOAL_OPTS, placeholder = "انتخاب کنید", onSelect = { dietGoal = it })
                            }
                        }
                    }
                    if (wantDiet) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = isAthlete, onCheckedChange = { isAthlete = it })
                            Text("ورزشکار / بدنساز هستم", color = PetroColors.Text, fontSize = 14.sp)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ReqLabel("droplet", "وضعیت تیروئید")
                            SelectField(value = if (thyroid == "hypothyroid") "کم‌کاری تیروئید" else "سالم", options = listOf("healthy" to "سالم", "hypothyroid" to "کم‌کاری تیروئید"), onSelect = { thyroid = it })
                        }
                    }
                    if (wantTraining) {
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                ReqLabel("calendar", "روزهای تمرین در هفته")
                                ReqStepper(days.toDouble(), step = 1.0, min = 1.0, max = 7.0) { days = it.toInt() }
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                ReqLabel("stars", "سابقه تمرینی")
                                SelectField(value = EXPERIENCE_OPTS.firstOrNull { it.first == experience }?.second ?: "", options = EXPERIENCE_OPTS, placeholder = "انتخاب کنید", onSelect = { experience = it })
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ReqLabel("target", "هدف تمرینی", required = true)
                            SelectField(value = GOAL_OPTS.firstOrNull { it.first == goal }?.second ?: "", options = GOAL_OPTS, placeholder = "هدف را انتخاب کنید", onSelect = { goal = it })
                            if (goal == "other") ReqOtherField(goalOther, "توضیح کوتاه درباره هدف") { goalOther = it }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ReqLabel("tools", "تجهیزات در دسترس")
                            ReqCheckGroup(EQUIPMENT_OPTS, equipment, fullWidth = setOf("full_gym")) {
                                equipment = if (equipment.contains(it)) equipment - it else equipment + it
                            }
                            if (equipment.contains("other")) ReqOtherField(equipmentOther, "توضیح کوتاه درباره تجهیزات") { equipmentOther = it }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ReqLabel("anatomy", "انتخاب عضلات هدف برنامه تمرینی (اختیاری — می‌توانید چند مورد انتخاب کنید)")
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                for ((id, file, label) in MG_MUSCLE_GROUPS) {
                                    val g = if (gender == "female") "female" else "male"
                                    BaBtCard(
                                        "/static/muscle-targets/$g/$file.webp", label, targetMuscles.contains(id),
                                    ) { targetMuscles = if (targetMuscles.contains(id)) targetMuscles - id else targetMuscles + id }
                                }
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ReqLabel("bandage", "محدودیت‌ها و آسیب‌های جسمی")
                            ReqCheckGroup(LIMITATION_OPTS, limitations) {
                                limitations = reqLimitationsToggle(limitations, it)
                            }
                            if (limitations.contains("other")) ReqOtherField(limitationsOther, "توضیح کوتاه درباره محدودیت/آسیب") { limitationsOther = it }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ReqLabel("heart-rate-monitor", "وضعیت سلامت عمومی", required = true)
                            SelectField(value = HEALTH_OPTS.firstOrNull { it.first == healthStatus }?.second ?: "", options = HEALTH_OPTS, placeholder = "انتخاب کنید", onSelect = { healthStatus = it })
                            if (healthStatus == "condition") ReqOtherField(healthOther, "توضیح کوتاه درباره بیماری زمینه‌ای") { healthOther = it }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ReqLabel("clock", "زمان در دسترس هر جلسه", required = true)
                            SelectField(value = SESSION_OPTS.firstOrNull { it.first == sessionTime }?.second ?: "", options = SESSION_OPTS, placeholder = "انتخاب کنید", onSelect = { sessionTime = it })
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                ReqLabel("bolt", "اولویت تمرینی", required = true)
                                SelectField(value = PRIORITY_OPTS.firstOrNull { it.first == priority }?.second ?: "", options = PRIORITY_OPTS, placeholder = "انتخاب کنید", onSelect = { priority = it })
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                ReqLabel("barbell", "ترجیح نوع حرکات", required = true)
                                SelectField(value = MOVEMENT_OPTS.firstOrNull { it.first == movementPref }?.second ?: "", options = MOVEMENT_OPTS, placeholder = "انتخاب کنید", onSelect = { movementPref = it })
                            }
                        }
                    }
                    if (wantBA) {
                        if (!wantTraining) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                ReqLabel("tools", "تجهیزات در دسترس", required = true)
                                Text("پیشنهادِ برنامه‌ی تمرینی بر اساسِ همین تجهیزات ساخته می‌شود؛ حرکاتِ وزنِ بدن همیشه مجازند", color = PetroColors.TextDim, fontSize = 12.sp)
                                ReqCheckGroup(EQUIPMENT_OPTS, baEquipment, fullWidth = setOf("full_gym")) {
                                    baEquipment = if (baEquipment.contains(it)) baEquipment - it else baEquipment + it
                                }
                                if (baEquipment.contains("other")) ReqOtherField(baEquipmentOther, "توضیح کوتاه درباره تجهیزات") { baEquipmentOther = it }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                ReqLabel("clock", "زمان در دسترس هر جلسه")
                                SelectField(value = SESSION_OPTS.firstOrNull { it.first == baSessionTime }?.second ?: "", options = SESSION_OPTS, placeholder = "مهم نیست / نامشخص", onSelect = { baSessionTime = it })
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ReqLabel("user-scan", "فرم بدن (اختیاری — اگر اندازه‌گیری وارد کنید اولویت با آن است)")
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                for ((key, label) in REQ_BODY_TYPES) {
                                    val id = "${gender}_$key"
                                    BaBtCard("/static/body-types/$gender/$key.webp", label, bodyType == id) {
                                        bodyType = if (bodyType == id) "" else id
                                    }
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                ReqLabel("ruler", "دور کمر (سانتی‌متر)")
                                ReqStepper(waist, step = 1.0, min = 0.0, max = 200.0) { waist = it }
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                ReqLabel("ruler", "دور گردن (سانتی‌متر)")
                                ReqStepper(neck, step = 1.0, min = 0.0, max = 80.0) { neck = it }
                            }
                        }
                        if (gender == "female") {
                            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ReqLabel("ruler", "دور باسن (سانتی‌متر)")
                                    ReqStepper(hip, step = 1.0, min = 0.0, max = 200.0) { hip = it }
                                }
                                Spacer(Modifier.weight(1f))
                            }
                        }
                        // «نیاز به حرکات اصلاحی» وب — کارت چک‌باکس تمام‌عرض در بخش آنالیز بدن.
                        ReqCheckItem(
                            label = "نیاز به حرکات اصلاحی", checked = needsCorrective, icon = "body-scan",
                            modifier = Modifier.fillMaxWidth(),
                        ) { needsCorrective = !needsCorrective }
                        if (needsCorrective) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                ReqLabel("body-scan", "مشکلات قامتی (یک یا چند مورد را انتخاب کنید)", required = true)
                                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    for ((id, file, label) in POSTURE_PROBLEMS) {
                                        val g = if (gender == "female") "female" else "male"
                                        BaBtCard("/static/posture-issues/$g/$file.webp", label, problems.contains(id)) {
                                            problems = if (problems.contains(id)) problems - id else problems + id
                                        }
                                    }
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                ReqLabel("alert-triangle", "درد یا آسیب فعلی")
                                SelectField(value = if (pain == "yes") "دارم" else "ندارم", options = listOf("none" to "ندارم", "yes" to "دارم"), onSelect = { pain = it })
                            }
                            PrimaryButton(
                                if (picksSaving) "در حال ثبت…" else "ثبت حرکات اصلاحی",
                                icon = "device-floppy", fontSize = 12.5.sp,
                                contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp),
                                enabled = !picksSaving,
                                onClick = {
                                    if (problems.isEmpty()) { picksError = "حداقل یک مشکل قامتی را انتخاب کنید"; return@PrimaryButton }
                                    if (baEquip().isEmpty()) { picksError = "تجهیزات در دسترس را انتخاب کنید"; return@PrimaryButton }
                                    picksSaving = true
                                    picksError = null
                                    scope.launch {
                                        val err = suggestVm.savePicks(
                                            CorrectivePicksRequest(
                                                issues = problems.toList(), gender = gender, pain = pain,
                                                equipment = baEquip(),
                                                sessionTime = baSession(),
                                            ),
                                        )
                                        picksSaving = false
                                        if (err == null) picksSaved = true else picksError = err
                                    }
                                },
                            )
                            if (picksSaved) {
                                Text("انتخاب‌های قامتی ثبت شد.", color = PetroColors.Green, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                            if (picksSaved && pain == "yes") {
                                Text("به‌علت درد یا آسیبِ فعلی، برنامه‌ی اصلاحیِ خودکار ساخته نمی‌شود؛ ابتدا با پزشک یا فیزیوتراپیست مشورت کنید.", color = PetroColors.Red, fontSize = 13.sp)
                            }
                            picksError?.let { Text(it, color = PetroColors.Red, fontSize = 13.sp) }
                            if (picksSaved) {
                                PrimaryButton(
                                    "درخواست برنامه پیشنهادی", fontSize = 12.5.sp,
                                    contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp),
                                    onClick = { showCorrectiveSuggest = true },
                                )
                            }
                        }
                        PrimaryButton(
                            if (baCalculating) "در حال محاسبه…" else "محاسبه و نمایش آنالیز بدن",
                            icon = "scan", fontSize = 12.5.sp,
                            contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp),
                            enabled = !baCalculating,
                            onClick = {
                                if (baEquip().isEmpty()) { baError = "تجهیزاتِ در دسترس را انتخاب کنید"; return@PrimaryButton }
                                baCalculating = true
                                baError = null
                                scope.launch {
                                    val res = baVm.calculate(
                                        BodyAnalysisCalculateRequest(
                                            gender = gender, age = age, heightCm = height, weightKg = weight,
                                            bodyTypeId = bodyType.ifBlank { null },
                                            waistCm = waist, neckCm = neck,
                                            hipCm = if (gender == "female") hip else null,
                                            activityLevel = reqActivityLevel(activity),
                                            goalType = reqGoalType(dietGoal),
                                            equipment = baEquip(), sessionTime = baSession(),
                                        ),
                                    )
                                    baCalculating = false
                                    res.onSuccess { baResult = it; baError = null }
                                        .onFailure { baError = it.message ?: "خطا در محاسبه" }
                                }
                            },
                        )
                        baResult?.let { BodyAnalysisResult(it) }
                        baError?.let { Text(it, color = PetroColors.Red, fontSize = 13.sp) }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ReqLabel("notes", "توضیحات تکمیلی")
                        OutlinedTextField(
                            value = notes, onValueChange = { notes = it },
                            placeholder = { Text("هر نکته دیگری که فکر می‌کنید به مربی/مدیر کمک می‌کند", color = PetroColors.TextMute, fontSize = 14.sp) },
                            colors = petroFieldColors(), modifier = Modifier.fillMaxWidth(),
                            textStyle = TextStyle(color = PetroColors.Text, fontSize = 14.sp),
                            minLines = 2,
                        )
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        PrimaryButton(
                            if (submitting) "در حال ارسال…" else "ثبت و ارسال درخواست",
                            icon = "send", enabled = !submitting,
                            onClick = {
                                // اعتبارسنجی سمت کاربر با همان پیام‌های وب (reqBuildTrainBody و reqBuildDietBody).
                                val err: String? = when {
                                    wantBA && needsCorrective && !picksSaved -> "ابتدا دکمه‌ی «ثبت حرکات اصلاحی» را بزنید"
                                    !wantTraining && !wantDiet -> if (wantBA) "برای آنالیز بدن از دکمه‌ی «محاسبه و نمایش آنالیز بدن» استفاده کنید" else "حداقل یکی از برنامه‌های تمرینی یا غذایی را انتخاب کنید"
                                    wantTraining && goal.isBlank() -> "هدف تمرینی را انتخاب کنید"
                                    wantTraining && goal == "other" && goalOther.isBlank() -> "برای گزینه «سایر» توضیح کوتاهی درباره هدف تمرینی بنویسید"
                                    wantTraining && experience.isBlank() -> "سابقه تمرینی را انتخاب کنید"
                                    wantTraining && (days < 1 || days > 7) -> "تعداد روزهای تمرین در هفته باید بین ۱ تا ۷ باشد"
                                    wantTraining && equipment.contains("other") && equipmentOther.isBlank() -> "برای گزینه «سایر» تجهیزات را توضیح دهید"
                                    wantTraining && limitations.contains("other") && limitationsOther.isBlank() -> "برای گزینه «سایر» محدودیت را توضیح دهید"
                                    wantTraining && sessionTime.isBlank() -> "زمان در دسترس برای هر جلسه را انتخاب کنید"
                                    wantTraining && priority.isBlank() -> "اولویت تمرینی را انتخاب کنید"
                                    wantTraining && movementPref.isBlank() -> "ترجیح نوع حرکات را انتخاب کنید"
                                    wantTraining && healthStatus.isBlank() -> "وضعیت سلامت عمومی را انتخاب کنید"
                                    wantTraining && healthStatus == "condition" && healthOther.isBlank() -> "برای «دارای بیماری زمینه‌ای» توضیح کوتاهی بنویسید"
                                    wantDiet && gender != "male" && gender != "female" -> "برای محاسبه‌ی برنامه‌ی غذایی، جنسیت را مشخص کنید"
                                    wantDiet && activity.isBlank() -> "سطح فعالیت را برای برنامه غذایی انتخاب کنید"
                                    wantDiet && dietGoal.isBlank() -> "هدف تغذیه را انتخاب کنید"
                                    else -> null
                                }
                                if (err != null) {
                                    error = err
                                    success = null
                                    return@PrimaryButton
                                }
                                error = null
                                success = null
                                submitting = true
                                scope.launch {
                                    var firstError: String? = null
                                    if (wantTraining) {
                                        firstError = vm.submitProgram(
                                            ProgramRequestCreateRequest(
                                                goal = goal, goalOther = goalOther.ifBlank { null },
                                                experience = experience, daysPerWeek = days,
                                                equipment = equipment.toList(), equipmentOther = equipmentOther.ifBlank { null },
                                                limitations = limitations.toList(), limitationsOther = limitationsOther.ifBlank { null },
                                                sessionTime = sessionTime, trainingPriority = priority,
                                                movementPreference = movementPref,
                                                gender = gender,
                                                healthStatus = healthStatus, healthStatusOther = healthOther.ifBlank { null },
                                                age = age, height = height, weight = weight,
                                                coachId = meUser?.coachId,
                                                notes = notes.ifBlank { null },
                                                targetMuscles = targetMuscles.toList(),
                                            ),
                                        )
                                    }
                                    if (firstError == null && wantDiet) {
                                        firstError = vm.submitDiet(
                                            DietRequestCreateRequest(
                                                weight = weight, height = height, age = age,
                                                gender = gender, activity = activity, goal = dietGoal,
                                                isAthlete = isAthlete, hypothyroid = thyroid == "hypothyroid",
                                                notes = notes.ifBlank { null },
                                            ),
                                        )
                                    }
                                    submitting = false
                                    if (firstError == null) {
                                        success = if (wantTraining && wantDiet) "درخواست برنامه‌ی تمرینی و غذایی شما ثبت و برای مدیر ارسال شد"
                                        else if (wantTraining) "درخواست برنامه‌ی تمرینی شما ثبت و ارسال شد"
                                        else "درخواست برنامه‌ی غذایی شما ثبت و ارسال شد"
                                        resetForm()
                                        vm.refresh()
                                    } else error = firstError
                                }
                            },
                        )
                    }
                    error?.let { Text(it, color = PetroColors.Red, fontSize = 13.sp) }
                    success?.let { Text(it, color = PetroColors.Green, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TablerIcon("history", tint = PetroColors.Brand, size = 20.dp)
                Text("درخواست‌های قبلی من", color = PetroColors.Text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            }
        }
        item {
            PetroCard {
                if (history.isEmpty()) {
                    Text("هنوز درخواستی ثبت نکرده‌اید", color = PetroColors.TextDim, fontSize = 13.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                } else {
                    ReqHistoryTable(history)
                }
            }
        }
    }
}

@Composable
private fun StaffRequestsList(factory: ViewModelFactory, vm: RequestsViewModel, requests: List<ProgramRequestDto>, role: String?) {
    var detail by remember { mutableStateOf<ProgramRequestDto?>(null) }
    var confirmDelete by remember { mutableStateOf<ProgramRequestDto?>(null) }
    var buildProgram by remember { mutableStateOf<ProgramRequestDto?>(null) }

    // ساخت برنامه از روی درخواست (openBuilder وب): عنوان و یادداشت از خلاصه‌ی درخواست پر می‌شود
    buildProgram?.let { r ->
        ProgramBuilderScreen(
            factory = factory,
            athleteId = r.athleteId,
            athleteName = r.athleteName,
            existing = null,
            prefilledTitle = "برنامه تمرینی ${r.athleteName ?: ""}",
            prefilledNotes = programRequestSummaryText(r),
            requestId = r.id,
            onDone = { buildProgram = null },
            onCancel = { buildProgram = null },
        )
        return
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                SectionTitle("درخواست‌های برنامه")
                SecondaryButton("تازه‌سازی", onClick = { vm.refresh() })
            }
        }
        if (requests.isEmpty()) {
            item { EmptyState("درخواستی ثبت نشده است.") }
        }
        items(requests, key = { it.id }) { r ->
            PetroCard(onClick = { detail = r }) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text(r.athleteName ?: "ورزشکار", color = PetroColors.Text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(
                            "${r.goalFa ?: r.goal} · ${r.daysPerWeek?.let { "$it روز در هفته" } ?: ""}",
                            color = PetroColors.TextDim, fontSize = 13.sp,
                        )
                        r.createdAt?.let { Text(Formatters.isoToJalali(it), color = PetroColors.TextMute, fontSize = 12.sp) }
                    }
                    Pill(r.statusFa ?: r.status, if (r.status == "pending") PetroColors.Yellow else PetroColors.Green)
                }
            }
        }
    }

    detail?.let { r ->
        AlertDialog(
            onDismissRequest = { detail = null },
            containerColor = PetroColors.Panel,
            title = { Text(r.athleteName ?: "جزئیات درخواست", color = PetroColors.Text) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DetailLine("هدف", r.goalFa ?: r.goal)
                    r.goalOther?.let { DetailLine("توضیح هدف", it) }
                    DetailLine("سطح تجربه", r.experienceFa ?: r.experience)
                    r.daysPerWeek?.let { DetailLine("روز در هفته", it.toString()) }
                    if (r.equipmentFa.isNotEmpty()) DetailLine("تجهیزات", r.equipmentFa.joinToString("، "))
                    r.equipmentOther?.let { DetailLine("توضیح تجهیزات", it) }
                    if (r.limitationsFa.isNotEmpty()) DetailLine("محدودیت‌ها", r.limitationsFa.joinToString("، "))
                    r.limitationsOther?.let { DetailLine("توضیح محدودیت", it) }
                    r.sessionTimeFa?.let { DetailLine("زمان جلسه", it) }
                    r.trainingPriorityFa?.let { DetailLine("اولویت تمرینی", it) }
                    r.movementPreferenceFa?.let { DetailLine("ترجیح حرکات", it) }
                    r.genderFa?.let { DetailLine("جنسیت", it) }
                    r.healthStatusFa?.let { DetailLine("سلامت عمومی", it) }
                    r.healthStatusOther?.let { DetailLine("توضیح سلامت", it) }
                    r.age?.let { DetailLine("سن", it.toString()) }
                    r.height?.let { DetailLine("قد", Formatters.weight(it) + " cm") }
                    r.weight?.let { DetailLine("وزن", Formatters.weight(it) + " kg") }
                    r.coachName?.let { DetailLine("مربی", it) }
                    r.notes?.let { DetailLine("توضیحات", it) }
                    DetailLine("وضعیت", r.statusFa ?: r.status)
                }
            },
            confirmButton = {
                Column(horizontalAlignment = Alignment.End) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { buildProgram = r; detail = null }) { Text("ساخت برنامه", color = PetroColors.Brand) }
                        if (r.status == "pending") {
                            TextButton(onClick = {
                                vm.markReviewed(r.id)
                                detail = null
                            }) { Text("بررسی‌شده", color = PetroColors.Green) }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (role == RoleTabs.ADMIN) {
                            TextButton(onClick = { confirmDelete = r }) { Text("حذف", color = PetroColors.Red) }
                        }
                        TextButton(onClick = { detail = null }) { Text("بستن", color = PetroColors.TextDim) }
                    }
                }
            },
        )
    }

    confirmDelete?.let { r ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            containerColor = PetroColors.Panel,
            title = { Text("حذف درخواست", color = PetroColors.Text) },
            text = { Text("این درخواست حذف شود؟", color = PetroColors.TextDim) },
            confirmButton = {
                TextButton(onClick = {
                    vm.delete(r.id)
                    confirmDelete = null
                    detail = null
                }) { Text("حذف", color = PetroColors.Red) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = null }) { Text("انصراف", color = PetroColors.TextDim) } },
        )
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = PetroColors.TextDim, fontSize = 13.sp)
        Text(value, color = PetroColors.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** برچسب فیلد فرم وب (.req-form label): آبیِ برند، 13.5sp، درشت، با آیکون. */
@Composable
private fun ReqLabel(icon: String, text: String, required: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        TablerIcon(icon, tint = PetroColors.Brand, size = 16.dp)
        Text(text, color = PetroColors.Brand, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
        if (required) Text("*", color = PetroColors.Red, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
    }
}

/** گزینه‌ی نوع درخواست وب (.req-type-btn): کاشی بزرگ با آیکون 38dp؛ انتخاب‌شده گرادیانی است. */
@Composable
private fun ReqTypeTile(icon: String, label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.clip(RoundedCornerShape(9.dp))
            .then(
                if (selected) Modifier.background(Brush.horizontalGradient(listOf(PetroColors.Brand, PetroColors.Brand2)))
                else Modifier.background(PetroColors.Panel2),
            )
            .border(2.dp, if (selected) Color.Transparent else PetroColors.Border, RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TablerIcon(icon, tint = if (selected) Color.White else PetroColors.TextDim, size = 38.dp)
            Text(label, color = if (selected) Color.White else PetroColors.TextDim, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/** کلید دوگزینه‌ای جنسیت وب (.req-gender-toggle): مرد | زن، ارتفاع 42dp. */
@Composable
private fun ReqGenderToggle(selected: String, onSelect: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(42.dp).clip(RoundedCornerShape(9.dp))
            .border(1.dp, PetroColors.Border, RoundedCornerShape(9.dp)),
    ) {
        ReqGenderOpt("مرد", selected == "male", Modifier.weight(1f)) { onSelect("male") }
        Box(Modifier.width(1.dp).fillMaxHeight().background(PetroColors.Border))
        ReqGenderOpt("زن", selected == "female", Modifier.weight(1f)) { onSelect("female") }
    }
}

@Composable
private fun ReqGenderOpt(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.fillMaxHeight().then(
            if (selected) Modifier.background(Brush.horizontalGradient(listOf(PetroColors.Brand, PetroColors.Brand2)))
            else Modifier.background(PetroColors.Panel2),
        ).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = if (selected) Color.White else PetroColors.TextDim, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
    }
}

/**
 * قدم‌زننده‌ی عددی وب (.req-number): دکمه‌های − و + به عرض 38dp و مقدارِ وسط
 * (قابل‌تایپ، ارقام فارسی در نمایش و لاتین در ذخیره‌سازی، مثل reqNumStep).
 */
@Composable
private fun ReqStepper(value: Double, step: Double, min: Double, max: Double, onValueChange: (Double) -> Unit) {
    fun display(v: Double): String = Formatters.fa(Formatters.weight(v))
    var text by remember { mutableStateOf(display(value)) }
    LaunchedEffect(value) {
        val d = display(value)
        if (d != text) text = d
    }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp))
            .border(1.dp, PetroColors.Border, RoundedCornerShape(9.dp))
            .background(PetroColors.Panel2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.width(38.dp).fillMaxHeight().clickable { onValueChange(reqStepperNext(value, -1, step, min, max)) },
            contentAlignment = Alignment.Center,
        ) { Text("−", color = PetroColors.TextDim, fontSize = 18.sp) }
        Box(Modifier.width(1.dp).fillMaxHeight().background(PetroColors.Border))
        BasicTextField(
            value = text,
            onValueChange = { raw ->
                val normalized = Formatters.normalizeDigits(raw).filter { it.isDigit() || it == '.' }
                text = Formatters.fa(normalized)
                normalized.toDoubleOrNull()?.let { onValueChange(minOf(max, maxOf(min, it))) }
            },
            textStyle = TextStyle(color = PetroColors.Text, fontSize = 14.sp, textAlign = TextAlign.Center),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f).padding(vertical = 9.dp),
        )
        Box(Modifier.width(1.dp).fillMaxHeight().background(PetroColors.Border))
        Box(
            Modifier.width(38.dp).fillMaxHeight().clickable { onValueChange(reqStepperNext(value, 1, step, min, max)) },
            contentAlignment = Alignment.Center,
        ) { Text("+", color = PetroColors.TextDim, fontSize = 18.sp) }
    }
}

/** گروه چک‌باکس وب (.req-check-group): شبکه‌ی ۲ ستونه از کارت‌های چک‌باکس. */
@Composable
private fun ReqCheckGroup(
    options: List<Pair<String, String>>,
    selected: Set<String>,
    fullWidth: Set<String> = emptySet(),
    onToggle: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        var i = 0
        while (i < options.size) {
            val (key, label) = options[i]
            if (key in fullWidth) {
                ReqCheckItem(label, selected.contains(key), modifier = Modifier.fillMaxWidth()) { onToggle(key) }
                i++
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReqCheckItem(label, selected.contains(key), modifier = Modifier.weight(1f)) { onToggle(key) }
                    val next = options.getOrNull(i + 1)
                    if (next != null && next.first !in fullWidth) {
                        ReqCheckItem(next.second, selected.contains(next.first), modifier = Modifier.weight(1f)) { onToggle(next.first) }
                        i += 2
                    } else {
                        Spacer(Modifier.weight(1f))
                        i++
                    }
                }
            }
        }
    }
}

/** کارت چک‌باکس وب (.req-check-item): انتخاب‌شده حاشیه‌ی آبی و پس‌زمینه‌ی لیموییِ کم‌رنگ دارد. */
@Composable
private fun ReqCheckItem(
    label: String,
    checked: Boolean,
    modifier: Modifier = Modifier,
    icon: String? = null,
    onToggle: () -> Unit,
) {
    Row(
        modifier.clip(RoundedCornerShape(9.dp))
            .background(if (checked) PetroColors.Lime.copy(alpha = 0.08f) else PetroColors.Panel2)
            .border(1.dp, if (checked) PetroColors.Brand else PetroColors.Border, RoundedCornerShape(9.dp))
            .clickable(onClick = onToggle)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Checkbox(checked = checked, onCheckedChange = { onToggle() })
        if (icon != null) TablerIcon(icon, tint = if (checked) Color.White else PetroColors.TextDim, size = 18.dp)
        Text(label, color = Color.White, fontSize = 12.5.sp)
    }
}

/** فیلد «سایر» وب (.req-other-wrap): متن‌چندخطیِ بدون برچسب که با انتخاب «سایر» باز می‌شود. */
@Composable
private fun ReqOtherField(value: String, placeholder: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value, onValueChange = onChange,
        placeholder = { Text(placeholder, color = PetroColors.TextMute, fontSize = 14.sp) },
        colors = petroFieldColors(), modifier = Modifier.fillMaxWidth(),
        textStyle = TextStyle(color = PetroColors.Text, fontSize = 14.sp),
        minLines = 2,
    )
}

/**
 * کارت اسلایدر تصویری وب (.ba-bt-card): عرض 130dp و تصویر 205dp (موبایل)؛
 * انتخاب‌شده حاشیه‌ی آبیِ 2dp و نشان تیک دارد. برای عضلات هدف، فرم بدن و مشکلات قامتی.
 */
@Composable
private fun BaBtCard(imagePath: String, label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.width(130.dp).clip(RoundedCornerShape(12.dp))
            .border(2.dp, if (selected) PetroColors.Brand2 else PetroColors.Border, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
    ) {
        Column {
            Box(Modifier.fillMaxWidth().height(205.dp), contentAlignment = Alignment.Center) {
                AssetImage(
                    imagePath,
                    Modifier.fillMaxSize(),
                    fallback = { TablerIcon("anatomy", tint = PetroColors.TextMute, size = 34.dp) },
                )
            }
            Text(
                label, fontSize = 12.5.sp, color = PetroColors.Text, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(start = 6.dp, end = 6.dp, bottom = 8.dp),
                maxLines = 2, minLines = 2,
            )
        }
        if (selected) {
            Box(
                Modifier.align(Alignment.TopEnd).padding(6.dp).size(22.dp).clip(CircleShape)
                    .background(PetroColors.Brand2),
                contentAlignment = Alignment.Center,
            ) { TablerIcon("check", tint = Color.White, size = 12.dp) }
        }
    }
}

/** جدول تاریخچه‌ی وب (reqHistory): تاریخ میلادی خام / هدف / سابقه / روز در هفته / وضعیت. */
@Composable
private fun ReqHistoryTable(history: List<ProgramRequestDto>) {
    Column {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp)) {
            Text("تاریخ", color = PetroColors.TextDim, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1.0f))
            Text("هدف", color = PetroColors.TextDim, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1.5f))
            Text("سابقه", color = PetroColors.TextDim, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1.2f))
            Text("روز/هفته", color = PetroColors.TextDim, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(0.5f), textAlign = TextAlign.Center)
            Text("وضعیت", color = PetroColors.TextDim, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(0.9f), textAlign = TextAlign.Center)
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(PetroColors.Border))
        for (r in history) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(injuryRowDate(r.createdAt ?: ""), color = PetroColors.Text, fontSize = 13.5.sp, modifier = Modifier.weight(1.0f))
                Text(
                    (r.goalFa ?: r.goal) + (if (r.goal == "other" && !r.goalOther.isNullOrBlank()) " — ${r.goalOther}" else ""),
                    color = PetroColors.Text, fontSize = 13.5.sp, modifier = Modifier.weight(1.5f),
                )
                Text(r.experienceFa ?: r.experience ?: "", color = PetroColors.Text, fontSize = 13.5.sp, modifier = Modifier.weight(1.2f))
                Text(r.daysPerWeek?.toString() ?: "", color = PetroColors.Text, fontSize = 13.5.sp, modifier = Modifier.weight(0.5f), textAlign = TextAlign.Center)
                Box(Modifier.weight(0.9f), contentAlignment = Alignment.Center) {
                    Pill(r.statusFa ?: r.status, if (r.status == "pending") PetroColors.Yellow else PetroColors.Green)
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(PetroColors.Border))
        }
    }
}
