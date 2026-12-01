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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.petropro.app.core.Formatters
import ir.petropro.app.core.POSTURE_PROBLEMS
import ir.petropro.app.domain.RoleTabs
import ir.petropro.app.network.CorrectivePicksRequest
import ir.petropro.app.network.DietRequestCreateRequest
import ir.petropro.app.network.ProgramRequestCreateRequest
import ir.petropro.app.network.ProgramRequestDto
import ir.petropro.app.ui.RequestsViewModel
import ir.petropro.app.ui.SuggestViewModel
import ir.petropro.app.ui.ViewModelFactory
import ir.petropro.app.ui.components.AssetImage
import ir.petropro.app.ui.components.EmptyState
import ir.petropro.app.ui.components.PetroCard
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
 * «درخواست برنامه» — فرم یکپارچه‌ی وب (RENDERERS.request): ورزشکار نوع درخواست
 * (تمرینی و/یا غذایی) را انتخاب می‌کند و فرم ارسال می‌شود؛ تاریخچه‌ی درخواست‌های
 * خودش را هم همان‌جا می‌بیند. مربی/مدیر لیست همه‌ی درخواست‌ها را با جزئیات کامل
 * می‌بینند و می‌توانند «بررسی‌شده» کنند (حذف فقط مدیر).
 * آنالیز بدن بخشی از همین فرم وب است، ولی در اپ از تب «آنالیز بدن» در «برنامه من» انجام می‌شود.
 */
@Composable
fun RequestScreen(factory: ViewModelFactory, role: String?) {
    val vm: RequestsViewModel = viewModel(factory = factory)
    val ui by vm.ui.collectAsStateWithLifecycle()
    val isStaff = role == RoleTabs.COACH || role == RoleTabs.ADMIN
    if (isStaff) StaffRequestsList(factory, vm, ui.requests, role) else AthleteRequestForm(factory, vm, ui.requests)
}

@Composable
private fun AthleteRequestForm(factory: ViewModelFactory, vm: RequestsViewModel, history: List<ProgramRequestDto>) {
    var wantTraining by remember { mutableStateOf(true) }
    var wantDiet by remember { mutableStateOf(false) }
    var age by remember { mutableStateOf("") }
    var height by remember { mutableStateOf("") }
    var weight by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var goal by remember { mutableStateOf("") }
    var goalOther by remember { mutableStateOf("") }
    var experience by remember { mutableStateOf("") }
    var days by remember { mutableStateOf(3) }
    var equipment by remember { mutableStateOf(setOf<String>()) }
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
    var hypothyroid by remember { mutableStateOf(false) }
    var needsCorrective by remember { mutableStateOf(false) }
    var problems by remember { mutableStateOf(emptySet<String>()) }
    var pain by remember { mutableStateOf("none") }
    var picksSaving by remember { mutableStateOf(false) }
    var picksSaved by remember { mutableStateOf(false) }
    var picksError by remember { mutableStateOf<String?>(null) }
    var showCorrectiveSuggest by remember { mutableStateOf(false) }
    val suggestVm: SuggestViewModel = viewModel(factory = factory)
    var error by remember { mutableStateOf<String?>(null) }
    var success by remember { mutableStateOf<String?>(null) }
    var submitting by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun num(text: String): Double? = Formatters.normalizeDigits(text).toDoubleOrNull()

    if (showCorrectiveSuggest) {
        SuggestPlanScreen(
            factory, factory.appContainer.sessionStore.ownerUserId, "شما",
            corrective = true, onBack = { showCorrectiveSuggest = false },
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
                SectionTitle("درخواست برنامه")
                SecondaryButton("تازه‌سازی", onClick = { vm.refresh() })
            }
            Text(
                "مربی بر اساس این اطلاعات برنامه‌ی تمرینی و/یا غذایی شما را می‌سازد. آنالیز بدن را از تب «آنالیز بدن» در «برنامه من» ثبت کنید.",
                color = PetroColors.TextDim, fontSize = 13.sp,
            )
        }
        item {
            Text("نوع درخواست", color = PetroColors.Text, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReqChip("برنامه تمرینی", wantTraining) { wantTraining = !wantTraining }
                ReqChip("برنامه غذایی", wantDiet) { wantDiet = !wantDiet }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReqNumField("سن (سال)", age, Modifier.weight(1f)) { age = it }
                ReqNumField("قد (cm)", height, Modifier.weight(1f)) { height = it }
                ReqNumField("وزن (kg)", weight, Modifier.weight(1f)) { weight = it }
            }
        }
        item {
            Text("جنسیت", color = PetroColors.Text, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReqChip("مرد", gender == "male") { gender = "male" }
                ReqChip("زن", gender == "female") { gender = "female" }
            }
        }
        if (wantTraining) {
            item { FormSection("بخش تمرینی") }
            item {
                Text("هدف از دریافت برنامه", color = PetroColors.Text, fontWeight = FontWeight.Bold)
                ChipFlow(GOAL_OPTS, goal) { goal = it }
                if (goal == "other") {
                    OutlinedTextField(
                        value = goalOther, onValueChange = { goalOther = it }, label = { Text("توضیح هدف (سایر)") },
                        singleLine = true, colors = petroFieldColors(), modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            item {
                Text("سطح تجربه", color = PetroColors.Text, fontWeight = FontWeight.Bold)
                ChipFlow(EXPERIENCE_OPTS, experience) { experience = it }
            }
            item {
                Text("روزهای تمرین در هفته", color = PetroColors.Text, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { if (days > 1) days-- }) { Text("−", color = PetroColors.Brand, fontSize = 20.sp) }
                    Text("$days روز", color = PetroColors.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    TextButton(onClick = { if (days < 7) days++ }) { Text("+", color = PetroColors.Brand, fontSize = 20.sp) }
                }
            }
            item {
                Text("تجهیزات در دسترس", color = PetroColors.Text, fontWeight = FontWeight.Bold)
                MultiChipFlow(EQUIPMENT_OPTS, equipment) {
                    equipment = if (equipment.contains(it)) equipment - it else equipment + it
                }
                if (equipment.contains("other")) {
                    OutlinedTextField(
                        value = equipmentOther, onValueChange = { equipmentOther = it }, label = { Text("توضیح تجهیزات (سایر)") },
                        singleLine = true, colors = petroFieldColors(), modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            item {
                Text("محدودیت‌ها", color = PetroColors.Text, fontWeight = FontWeight.Bold)
                MultiChipFlow(LIMITATION_OPTS, limitations) {
                    limitations = if (limitations.contains(it)) limitations - it else limitations + it
                }
                if (limitations.contains("other")) {
                    OutlinedTextField(
                        value = limitationsOther, onValueChange = { limitationsOther = it }, label = { Text("توضیح محدودیت (سایر)") },
                        singleLine = true, colors = petroFieldColors(), modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            item {
                Text("زمان هر جلسه", color = PetroColors.Text, fontWeight = FontWeight.Bold)
                ChipFlow(SESSION_OPTS, sessionTime) { sessionTime = it }
            }
            item {
                Text("اولویت تمرینی", color = PetroColors.Text, fontWeight = FontWeight.Bold)
                ChipFlow(PRIORITY_OPTS, priority) { priority = it }
            }
            item {
                Text("ترجیح نوع حرکات", color = PetroColors.Text, fontWeight = FontWeight.Bold)
                ChipFlow(MOVEMENT_OPTS, movementPref) { movementPref = it }
            }
            item {
                Text("وضعیت سلامت عمومی", color = PetroColors.Text, fontWeight = FontWeight.Bold)
                ChipFlow(HEALTH_OPTS, healthStatus) { healthStatus = it }
                if (healthStatus == "condition") {
                    OutlinedTextField(
                        value = healthOther, onValueChange = { healthOther = it }, label = { Text("توضیح بیماری زمینه‌ای") },
                        singleLine = true, colors = petroFieldColors(), modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            item {
                Text("عضلات هدف", color = PetroColors.Text, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for ((id, file, label) in MG_MUSCLE_GROUPS) {
                        val selected = targetMuscles.contains(id)
                        Column(
                            Modifier.width(86.dp).clip(RoundedCornerShape(12.dp))
                                .background(if (selected) PetroColors.Brand.copy(alpha = 0.2f) else PetroColors.Panel2)
                                .border(1.dp, if (selected) PetroColors.Lime else PetroColors.Border, RoundedCornerShape(12.dp))
                                .clickable { targetMuscles = if (selected) targetMuscles - id else targetMuscles + id }
                                .padding(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            AssetImage(
                                "/static/muscle-targets/${gender.ifBlank { "male" }}/$file.webp",
                                Modifier.size(74.dp, 92.dp),
                                fallback = { Box(Modifier.size(74.dp, 92.dp), contentAlignment = Alignment.Center) { TablerIcon("user", tint = PetroColors.TextMute, size = 32.dp) } },
                            )
                            Text(label, fontSize = 12.sp, color = PetroColors.Text, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
            }
        }
        if (wantDiet) {
            item { FormSection("بخش غذایی") }
            item {
                Text("سطح فعالیت", color = PetroColors.Text, fontWeight = FontWeight.Bold)
                ChipFlow(ACTIVITY_OPTS, activity) { activity = it }
            }
            item {
                Text("هدف غذایی", color = PetroColors.Text, fontWeight = FontWeight.Bold)
                ChipFlow(DIET_GOAL_OPTS, dietGoal) { dietGoal = it }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReqChip("ورزشکار هستم", isAthlete) { isAthlete = !isAthlete }
                    ReqChip("کم‌کاری تیروئید", hypothyroid) { hypothyroid = !hypothyroid }
                }
            }
        }
        item {
            OutlinedTextField(
                value = notes, onValueChange = { notes = it }, label = { Text("توضیحات اضافه (اختیاری)") },
                colors = petroFieldColors(), modifier = Modifier.fillMaxWidth(), minLines = 2,
            )
        }
        // بخش حرکات اصلاحی وب (rq_want_corrective): اسلایدر مشکلات قامتی + درد + ثبت انتخاب‌ها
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
                                "/static/posture-issues/${gender.ifBlank { "male" }}/$file.webp",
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
                    ReqChip("ندارم", pain == "none") { pain = "none" }
                    ReqChip("دارم", pain == "yes") { pain = "yes" }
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
                        if (gender.isBlank()) { picksError = "جنسیت را انتخاب کنید"; return@SecondaryButton }
                        if (equipment.isEmpty()) { picksError = "تجهیزات در دسترس را انتخاب کنید"; return@SecondaryButton }
                        picksSaving = true
                        picksError = null
                        scope.launch {
                            val err = suggestVm.savePicks(
                                CorrectivePicksRequest(
                                    issues = problems.toList(), gender = gender, pain = pain,
                                    equipment = equipment.toList(),
                                    sessionTime = sessionTime.ifBlank { null },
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
                picksError?.let { Text(it, color = PetroColors.Red, fontSize = 13.sp) }
            }
            if (picksSaved) {
                item {
                    PrimaryButton(
                        "درخواست برنامه پیشنهادی",
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { showCorrectiveSuggest = true },
                    )
                }
            }
        }
        error?.let { item { Text(it, color = PetroColors.Red, fontSize = 13.sp) } }
        success?.let { item { Text(it, color = PetroColors.Green, fontSize = 13.sp, fontWeight = FontWeight.Bold) } }
        item {
            PrimaryButton(
                if (submitting) "در حال ارسال…" else "ارسال درخواست",
                enabled = !submitting,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    // اعتبارسنجی سمت کاربر با همان پیام‌های سرور
                    val ageInt = Formatters.normalizeDigits(age).toIntOrNull()
                    val heightD = num(height)
                    val weightD = num(weight)
                    val err: String? = when {
                        !wantTraining && !wantDiet -> "نوع درخواست را انتخاب کنید (تمرینی یا غذایی)"
                        wantTraining && goal.isBlank() -> "هدف از دریافت برنامه را انتخاب کنید"
                        wantTraining && goal == "other" && goalOther.isBlank() -> "برای گزینه «سایر» توضیح کوتاهی درباره هدف بنویسید"
                        wantTraining && experience.isBlank() -> "سطح تجربه نامعتبر است"
                        wantTraining && (days < 1 || days > 7) -> "تعداد روزهای تمرین در هفته باید بین ۱ تا ۷ باشد"
                        wantTraining && equipment.contains("other") && equipmentOther.isBlank() -> "برای گزینه «سایر» تجهیزات را توضیح دهید"
                        wantTraining && limitations.contains("other") && limitationsOther.isBlank() -> "برای گزینه «سایر» محدودیت را توضیح دهید"
                        wantTraining && sessionTime.isBlank() -> "زمان در دسترس برای هر جلسه را انتخاب کنید"
                        wantTraining && priority.isBlank() -> "اولویت تمرینی را انتخاب کنید"
                        wantTraining && movementPref.isBlank() -> "ترجیح نوع حرکات را انتخاب کنید"
                        wantTraining && healthStatus.isBlank() -> "وضعیت سلامت عمومی را انتخاب کنید"
                        wantTraining && healthStatus == "condition" && healthOther.isBlank() -> "برای «دارای بیماری زمینه‌ای» توضیح کوتاهی بنویسید"
                        wantDiet && (weightD == null || heightD == null || ageInt == null) -> "وزن، قد و سن را کامل وارد کنید"
                        wantDiet && gender != "male" && gender != "female" -> "جنسیت را انتخاب کنید"
                        wantDiet && activity.isBlank() -> "سطح فعالیت را انتخاب کنید"
                        wantDiet && dietGoal.isBlank() -> "هدف را انتخاب کنید"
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
                                    gender = gender.ifBlank { null },
                                    healthStatus = healthStatus, healthStatusOther = healthOther.ifBlank { null },
                                    age = ageInt, height = heightD, weight = weightD,
                                    notes = notes.ifBlank { null },
                                    targetMuscles = targetMuscles.toList(),
                                ),
                            )
                        }
                        if (firstError == null && wantDiet) {
                            firstError = vm.submitDiet(
                                DietRequestCreateRequest(
                                    weight = weightD!!, height = heightD!!, age = ageInt!!,
                                    gender = gender, activity = activity, goal = dietGoal,
                                    isAthlete = isAthlete, hypothyroid = hypothyroid,
                                    notes = notes.ifBlank { null },
                                ),
                            )
                        }
                        submitting = false
                        if (firstError == null) success = "درخواست شما ثبت شد؛ مربی پس از بررسی، برنامه را می‌سازد."
                        else error = firstError
                    }
                },
            )
        }
        if (history.isNotEmpty()) {
            item { SectionTitle("تاریخچه‌ی درخواست‌های من") }
            items(history, key = { it.id }) { r ->
                PetroCard {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text(r.goalFa ?: r.goal, color = PetroColors.Text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(
                                "${r.experienceFa ?: r.experience} · ${r.daysPerWeek?.let { "$it روز در هفته" } ?: ""}",
                                color = PetroColors.TextDim, fontSize = 13.sp,
                            )
                            r.createdAt?.let { Text(Formatters.isoToJalali(it), color = PetroColors.TextMute, fontSize = 12.sp) }
                        }
                        Pill(r.statusFa ?: r.status, if (r.status == "pending") PetroColors.Yellow else PetroColors.Green)
                    }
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

/** خلاصه‌ی متنی درخواست (programRequestSummaryText وب، app_js.js:6838) برای یادداشت برنامه‌ی ساخته‌شده */
private fun programRequestSummaryText(r: ProgramRequestDto): String {
    val parts = listOfNotNull(
        (r.goalFa ?: r.goal).takeIf { it.isNotBlank() }?.let { "هدف: $it" },
        (r.experienceFa ?: r.experience).takeIf { it.isNotBlank() }?.let { "سابقه: $it" },
        r.daysPerWeek?.let { "روز در هفته: $it" },
        r.sessionTimeFa?.let { "زمان جلسه: $it" },
        r.trainingPriorityFa?.let { "اولویت: $it" },
        r.movementPreferenceFa?.let { "ترجیح حرکات: $it" },
        r.equipmentFa.takeIf { it.isNotEmpty() }?.let { "تجهیزات: ${it.joinToString("، ")}" },
        r.limitationsFa.takeIf { it.isNotEmpty() }?.let { "محدودیت‌ها: ${it.joinToString("، ")}" },
        r.healthStatusFa?.let { "سلامت: $it" },
        r.notes?.takeIf { it.isNotBlank() }?.let { "توضیحات: $it" },
    )
    return parts.joinToString("\n")
}

@Composable
private fun DetailLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = PetroColors.TextDim, fontSize = 13.sp)
        Text(value, color = PetroColors.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun FormSection(title: String) {
    Text(title, color = PetroColors.Brand, fontSize = 16.sp, fontWeight = FontWeight.Bold)
}

@Composable
private fun ReqChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Pill(label, if (selected) PetroColors.Lime else PetroColors.TextMute, Modifier.clickable(onClick = onClick))
}

@Composable
private fun ChipFlow(options: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (row in options.chunked(2)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((key, label) in row) ReqChip(label, selected == key) { onSelect(if (selected == key) "" else key) }
            }
        }
    }
}

@Composable
private fun MultiChipFlow(options: List<Pair<String, String>>, selected: Set<String>, onToggle: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (row in options.chunked(2)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((key, label) in row) ReqChip(label, selected.contains(key)) { onToggle(key) }
            }
        }
    }
}

@Composable
private fun ReqNumField(label: String, value: String, modifier: Modifier, onChange: (String) -> Unit) {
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
