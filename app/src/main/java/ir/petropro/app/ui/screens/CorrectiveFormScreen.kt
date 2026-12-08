package ir.petropro.app.ui.screens

import ir.petropro.app.ui.theme.PetroSpace
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.petropro.app.network.CorrectivePicksRequest
import ir.petropro.app.network.PostureProblemDto
import ir.petropro.app.ui.SuggestViewModel
import ir.petropro.app.ui.ViewModelFactory
import ir.petropro.app.ui.components.AssetImage
import ir.petropro.app.ui.components.LimeButton
import ir.petropro.app.ui.components.PetroCard
import ir.petropro.app.ui.components.SecondaryButton
import ir.petropro.app.ui.components.TablerIcon
import ir.petropro.app.ui.theme.PetroColors
import kotlinx.coroutines.launch

/**
 * فرم حرکات اصلاحی — عین جریان وب (RENDERERS.request / baSuggest):
 * اسلایدر تصویری ۱۵ مشکل قامتی (تصاویر /static/posture-issues/{male|female}/) +
 * درد/آسیب فعلی + تجهیزات + زمان جلسه → POST /api/corrective/picks؛
 * اگر درد هست، به‌جای دکمه‌ی پیشنهاد بنر هشدار نشان داده می‌شود (مثل وب).
 */
@Composable
fun CorrectiveFormScreen(
    factory: ViewModelFactory,
    athleteId: Int,
    athleteName: String?,
    gender: String,
    onSuggest: () -> Unit,
    onBack: () -> Unit,
) {
    val vm: SuggestViewModel = viewModel(factory = factory)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var problems by remember { mutableStateOf<List<PostureProblemDto>>(emptyList()) }
    var disclaimer by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    var selected by remember { mutableStateOf<Set<String>>(emptySet()) }
    var pain by remember { mutableStateOf("none") }
    var equipment by remember { mutableStateOf<Set<String>>(emptySet()) }
    var sessionTime by remember { mutableStateOf<String?>(null) }
    var saved by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    LaunchedEffect(athleteId) {
        loading = true
        vm.correctiveConfig()
            .onSuccess { cfg ->
                problems = cfg.problems
                disclaimer = cfg.disclaimer
            }
            .onFailure { error = it.message }
        vm.picksLatest(athleteId)
            .onSuccess { picks ->
                if (picks != null) {
                    selected = picks.issues.toSet()
                    pain = picks.pain
                    equipment = picks.equipment.toSet()
                    sessionTime = picks.sessionTime
                    saved = true
                }
            }
        loading = false
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(PetroSpace.PageSide, PetroSpace.PageTop, PetroSpace.PageSide, 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = onBack) { Text("بازگشت", color = PetroColors.Brand) }
                Text("حرکات اصلاحی", fontWeight = FontWeight.Bold, color = PetroColors.Text, fontSize = 17.sp)
            }
            athleteName?.let { Text("ورزشکار: $it", color = PetroColors.TextDim, fontSize = 13.sp) }
            disclaimer?.let { Text(it, color = PetroColors.TextDim, fontSize = 13.sp) }
        }
        if (loading) {
            item { Text("در حال دریافت مشکلات قامتی…", color = PetroColors.TextDim, fontSize = 13.sp) }
            return@LazyColumn
        }
        item {
            Text("مشکلات قامتی (یک یا چند مورد را انتخاب کنید) *", color = PetroColors.Text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                for (problem in problems) {
                    val isSelected = problem.id in selected
                    Column(
                        Modifier.clip(RoundedCornerShape(14.dp))
                            .background(if (isSelected) PetroColors.Brand.copy(alpha = 0.18f) else PetroColors.Panel2)
                            .clickable {
                                selected = if (isSelected) selected - problem.id else selected + problem.id
                            }
                            .padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        AssetImage(
                            "/static/posture-issues/$gender/${problem.file}.webp",
                            Modifier.size(110.dp, 140.dp).clip(RoundedCornerShape(12.dp)).background(PetroColors.Panel),
                            fallback = { TablerIcon("body-scan", tint = PetroColors.TextMute, size = 40.dp) },
                        )
                        Text(
                            problem.fa, color = if (isSelected) PetroColors.Brand else PetroColors.Text,
                            fontSize = 13.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        )
                        if (isSelected) Text("✓ انتخاب شد", color = PetroColors.Green, fontSize = 11.sp)
                    }
                }
            }
        }
        item {
            Text("درد یا آسیب فعلی", color = PetroColors.Text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((key, label) in listOf("none" to "ندارم", "yes" to "دارم")) {
                    if (key == pain) androidx.compose.material3.Button(onClick = {}) { Text(label) }
                    else SecondaryButton(label, onClick = { pain = key })
                }
            }
            if (pain == "yes") {
                Text(
                    "به‌علت درد یا آسیبِ فعلی، برنامه‌ی اصلاحیِ خودکار ساخته نمی‌شود؛ ابتدا با پزشک یا فیزیوتراپیست مشورت کنید.",
                    color = PetroColors.Red, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                )
            }
        }
        item {
            Text("تجهیزات در دسترس", color = PetroColors.Text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for ((key, label) in RequestEquipmentOptions) {
                    val isSelected = key in equipment
                    Text(
                        (if (isSelected) "☑ " else "☐ ") + label,
                        color = if (isSelected) PetroColors.Text else PetroColors.TextDim, fontSize = 14.sp,
                        modifier = Modifier.clickable {
                            equipment = if (isSelected) equipment - key else equipment + key
                        },
                    )
                }
            }
        }
        item {
            Text("زمان در دسترس هر جلسه", color = PetroColors.Text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for ((key, label) in RequestSessionTimeOptions) {
                    if (key == sessionTime) androidx.compose.material3.Button(onClick = {}) { Text(label, fontSize = 12.sp) }
                    else SecondaryButton(label, onClick = { sessionTime = key })
                }
            }
        }
        error?.let { item { Text(it, color = PetroColors.Red, fontSize = 13.sp) } }
        item {
            LimeButton(
                if (saving) "در حال ثبت…" else "ثبت حرکات اصلاحی",
                modifier = Modifier.fillMaxWidth(), enabled = !saving,
                onClick = {
                    if (selected.isEmpty()) {
                        error = "حداقل یک مشکل قامتی را انتخاب کنید"
                        return@LimeButton
                    }
                    if (equipment.isEmpty()) {
                        error = "تجهیزات در دسترس را انتخاب کنید"
                        return@LimeButton
                    }
                    error = null
                    saving = true
                    scope.launch {
                        val err = vm.savePicks(
                            CorrectivePicksRequest(
                                issues = selected.toList(),
                                gender = gender,
                                pain = pain,
                                equipment = equipment.toList(),
                                sessionTime = sessionTime,
                                athleteId = athleteId,
                            ),
                        )
                        saving = false
                        if (err == null) {
                            saved = true
                            Toast.makeText(context, "انتخاب‌های قامتی ثبت شد", Toast.LENGTH_LONG).show()
                        } else {
                            error = err
                        }
                    }
                },
            )
        }
        if (saved && pain != "yes") {
            item {
                PetroCard {
                    Text("انتخاب‌ها ثبت شد. حالا می‌توانید برنامه‌ی اصلاحی پیشنهادی را دریافت کنید.", color = PetroColors.Text, fontSize = 14.sp)
                    LimeButton("درخواست برنامه پیشنهادی", modifier = Modifier.fillMaxWidth().padding(top = 8.dp), onClick = onSuggest)
                }
            }
        }
    }
}

/** گزینه‌های تجهیزات فرم درخواست (REQ_EQUIPMENT_FA وب) — برای فرم اصلاحی هم استفاده می‌شود */
val RequestEquipmentOptions = listOf(
    "full_gym" to "باشگاه کامل (دستگاه، هالتر، دمبل، سیم‌کش)",
    "barbell_dumbbell" to "فقط هالتر و دمبل",
    "dumbbell_band" to "دمبل و کش",
    "band_bodyweight" to "کش و وزنه بدن",
    "bodyweight_only" to "فقط وزنه بدن",
    "home_limited" to "خانه با فضای محدود",
    "other" to "سایر",
)

/** گزینه‌های زمان جلسه (SESSION_TIME_FA وب) */
val RequestSessionTimeOptions = listOf(
    "lt30" to "کمتر از ۳۰ دقیقه",
    "t30_45" to "۳۰ تا ۴۵ دقیقه",
    "t45_60" to "۴۵ تا ۶۰ دقیقه",
    "t60_90" to "۶۰ تا ۹۰ دقیقه",
    "gt90" to "بیشتر از ۹۰ دقیقه",
)
