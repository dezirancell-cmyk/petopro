package ir.petropro.app.ui.screens

import ir.petropro.app.ui.theme.PetroSpace
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.petropro.app.core.AppContainer
import ir.petropro.app.core.dayDonePct
import ir.petropro.app.core.weekEditBannerText
import ir.petropro.app.core.weekEditProgressTitle
import ir.petropro.app.database.SetLogEntity
import ir.petropro.app.ui.AthletesViewModel
import ir.petropro.app.ui.Navigator
import ir.petropro.app.ui.ViewModelFactory
import ir.petropro.app.ui.WeekEditorViewModel
import ir.petropro.app.ui.components.EmptyState
import ir.petropro.app.ui.components.MuscleHeatmapCard
import ir.petropro.app.ui.components.PetroCard
import ir.petropro.app.ui.components.SecondaryButton
import ir.petropro.app.ui.components.SetRecordDialog
import ir.petropro.app.ui.components.TablerIcon
import ir.petropro.app.ui.theme.PetroColors
import kotlinx.coroutines.launch

/** وضعیت مودال سوابق ست (کدام حرکت و کدام ست) */
private data class SetRecordState(val itemId: Int, val setNumber: Int, val log: SetLogEntity?)

/**
 * ویرایش هفته — RENDERERS._myprogramTraining در حالت editWeekId وب (app_js.js:7264):
 * ضربه روی کاشی هفته در «پیشرفت من» این صفحه را باز می‌کند (در وب همان نمای تمرین با
 * STATE.editWeekId است): بنر ویرایش، کارت «جزییات عضلانی این هفته»، همه‌ی برنامه‌های
 * فعال با همه‌ی روزها و کارت‌های تمرین، و کارت «پیشرفت هفته N». تیک‌ها و «+» با
 * POST /api/weeks/{id}/toggle ست‌های همان هفته را تغییر می‌دهند و تغییرات بلافاصله
 * ذخیره می‌شوند؛ در وب «برنامه جدید»، تب‌های برنامه، آب‌خوری، «امروز انجام شد» و
 * دکمه‌ی «ثبت پیشرفت هفته» در این حالت نیستند، پس اینجا هم نیستند.
 */
@Composable
fun WeekEditorScreen(
    container: AppContainer,
    weekId: Int,
    athleteId: Int?,
    navigator: Navigator,
) {
    val vm: WeekEditorViewModel = viewModel(
        key = "week-editor-$weekId",
        factory = ViewModelFactory(container, weekId = weekId, editAthleteId = athleteId),
    )
    val athletesVm: AthletesViewModel = viewModel(factory = ViewModelFactory(container))
    val ui by vm.ui.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var recordDialog by remember { mutableStateOf<SetRecordState?>(null) }

    fun toggle(itemId: Int, setNumber: Int, weightKg: Double?, repsDone: Int?) {
        scope.launch {
            Toast.makeText(context, vm.toggleSet(itemId, setNumber, weightKg, repsDone), Toast.LENGTH_SHORT).show()
        }
    }

    /** خروج از ویرایش (دکمه‌ی «بازگشت به هفته جاری» وب، app_js.js:7563) */
    fun exitEdit() {
        if (athleteId != null) {
            // وب: بازگشت به پیشرفت همان ورزشکار (RENDERERS.athletes_progress)
            athletesVm.progressAthleteId = athleteId
            navigator.selectTab("athletes_progress")
        } else {
            navigator.selectTab("myprogram", "training")
        }
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(PetroSpace.PageSide, PetroSpace.PageTop, PetroSpace.PageSide, 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (ui.loading) {
            item { EmptyState("در حال دریافت…") }
            return@LazyColumn
        }
        if (ui.loadError != null) {
            item {
                Text(ui.loadError ?: "", color = PetroColors.Red, fontSize = 13.sp)
                SecondaryButton("تلاش دوباره", onClick = { vm.reload() }, modifier = Modifier.fillMaxWidth())
            }
            return@LazyColumn
        }
        // وب وقتی برنامه‌ی فعالی نیست فقط همین حالت خالی را نشان می‌دهد (app_js.js:7389).
        if (ui.programs.isEmpty()) {
            item { EmptyState("هنوز برنامه‌ای برای شما ثبت نشده است") }
            return@LazyColumn
        }
        val weekNumber = ui.weekNumber ?: return@LazyColumn

        // بنر ویرایش هفته وب (.week-edit-banner در app_js.js:7427)
        item {
            PetroCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TablerIcon("edit", tint = PetroColors.Brand, size = 20.dp)
                    Text(
                        weekEditBannerText(weekNumber),
                        color = PetroColors.Text, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { exitEdit() }) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TablerIcon("arrow-right", tint = PetroColors.Brand, size = 16.dp)
                            Text("بازگشت به هفته جاری", color = PetroColors.Brand, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // کارت «جزییات عضلانی این هفته» وب (app_js.js:7430) — با هر تیک بلافاصله تازه می‌شود
        item {
            val muscles = ui.muscles
            val maxSets = ui.maxSets.coerceAtLeast(1)
            MuscleHeatmapCard(
                muscles = muscles.filter { it.sets > 0 },
                maxSets = maxSets,
                gender = ui.gender,
                header = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TablerIcon("stretching", tint = PetroColors.Brand, size = 20.dp)
                        Text("جزییات عضلانی این هفته", fontWeight = FontWeight.Bold, color = PetroColors.Text, fontSize = 17.sp)
                    }
                    Text(
                        "با هر تیک زدن/برداشتن، این بخش بلافاصله بر اساس ست‌های تیک‌خورده به‌روزرسانی می‌شود",
                        color = PetroColors.TextDim, fontSize = 13.sp,
                    )
                },
                footer = {
                    if (muscles.isEmpty()) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TablerIcon("mood-empty", tint = PetroColors.TextDim, size = 16.dp)
                            Text("داده‌ای ثبت نشده", color = PetroColors.TextDim, fontSize = 13.sp)
                        }
                    } else {
                        MuscleTable(
                            muscles = muscles.sortedByDescending { it.sets },
                            maxSets = maxSets,
                        )
                    }
                },
            )
        }

        // همه‌ی برنامه‌های فعال (در ویرایش هفته وب تب برنامه نیست؛ app_js.js:7401)
        for (program in ui.programs) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TablerIcon("clipboard-list", tint = PetroColors.Brand, size = 20.dp)
                    Text(program.title, fontWeight = FontWeight.Bold, color = PetroColors.Text, fontSize = 17.sp)
                }
                if (!program.notes.isNullOrBlank()) {
                    Text(program.notes, color = PetroColors.TextDim, fontSize = 13.sp)
                }
            }
            for (dayRow in ui.days.filter { it.programId == program.id }) {
                item {
                    // سرِ روز وب (.athlete-day-head): نام روز + نشان «N٪ انجام‌شده»؛
                    // در ویرایش هفته دکمه‌ی «امروز انجام شد» نیست (app_js.js:7456).
                    val total = dayRow.exercises.sumOf { if (it.item.isWarmup) 0 else it.item.sets }
                    val done = dayRow.exercises.sumOf { if (it.item.isWarmup) 0 else it.logs.size }
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            // نام روز وب (.athlete-day-head b): ‏15px‏.
                            dayRow.day.dayName, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                            color = PetroColors.Text, modifier = Modifier.weight(1f),
                        )
                        Text(
                            "${dayDonePct(total, done)}٪ انجام‌شده",
                            color = PetroColors.TextDim, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(PetroColors.Panel2)
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
                items(dayRow.exercises, key = { it.item.id }) { ex ->
                    ExerciseCard(
                        ex = ex,
                        api = container.network.api,
                        navigator = navigator,
                        getBodyWeight = vm::bodyWeightKg,
                        onToggle = { setNumber, _, values ->
                            toggle(ex.item.id, setNumber, values?.weightKg, values?.repsDone)
                        },
                        onTickClick = { setNumber, log ->
                            recordDialog = SetRecordState(ex.item.id, setNumber, log)
                        },
                        // وب در ویرایش هفته بعد از ثبت ست تایمر استراحت باز نمی‌کند (app_js.js:7673)
                        openRestAfterLog = false,
                    )
                }
            }
        }

        // کارت «پیشرفت هفته N» وب (app_js.js:7540) — بدون زیرخط «روز تکمیل‌شده»
        item {
            WeekProgressCard(
                overallPct = ui.pct, totalDone = 0, totalDays = 0,
                title = weekEditProgressTitle(weekNumber), showDaysSub = false,
            )
        }
    }

    // مودال سوابق ست وب (openSetRecordModal در app_js.js:1003): ضربه روی تیکِ یک ستِ
    // ثبت‌شده، رکورد آن ست را نشان می‌دهد و «حذف این ست» آن را از هفته برمی‌دارد.
    val record = recordDialog
    if (record != null) {
        SetRecordDialog(
            setNumber = record.setNumber,
            log = record.log,
            onDelete = {
                recordDialog = null
                toggle(record.itemId, record.setNumber, null, null)
            },
            onDismiss = { recordDialog = null },
        )
    }
}
