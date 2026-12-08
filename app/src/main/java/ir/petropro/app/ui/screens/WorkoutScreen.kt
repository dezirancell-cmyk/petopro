package ir.petropro.app.ui.screens

import ir.petropro.app.ui.theme.PetroSpace
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.petropro.app.R
import ir.petropro.app.core.AppContainer
import ir.petropro.app.core.Formatters
import ir.petropro.app.core.JsonLists
import ir.petropro.app.database.SetLogEntity
import ir.petropro.app.network.ApiService
import ir.petropro.app.network.ExerciseHistoryResponse
import ir.petropro.app.ui.ExerciseUi
import ir.petropro.app.ui.Navigator
import ir.petropro.app.ui.ViewModelFactory
import ir.petropro.app.ui.WorkoutViewModel
import ir.petropro.app.ui.components.EmptyState
import ir.petropro.app.ui.components.ExerciseDetailDialog
import ir.petropro.app.ui.components.MuscleTag
import ir.petropro.app.ui.components.exerciseDetailDto
import ir.petropro.app.ui.components.PEX_CARD_BORDER_WIDTH
import ir.petropro.app.ui.components.PEX_HIST_MARGIN_START
import ir.petropro.app.ui.components.PEX_SETTICK_GAP
import ir.petropro.app.ui.components.PEX_STATS_GAP
import ir.petropro.app.ui.components.PEX_TITLE_FONT_SIZE
import ir.petropro.app.ui.components.PexAddSetButton
import ir.petropro.app.ui.components.PexImage
import ir.petropro.app.ui.components.PexNotchShape
import ir.petropro.app.ui.components.PexSetTick
import ir.petropro.app.ui.components.PexStatTile
import ir.petropro.app.ui.components.SetRecordDialog
import ir.petropro.app.ui.components.TablerIcon
import ir.petropro.app.ui.components.WarmupBadge
import ir.petropro.app.ui.theme.PetroColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun WorkoutScreen(container: AppContainer, dayId: Int, navigator: Navigator? = null) {
    val vm: WorkoutViewModel = viewModel(key = "workout-$dayId", factory = ViewModelFactory(container, dayId))
    val ui by vm.ui.collectAsStateWithLifecycle()
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(PetroSpace.PageSide, PetroSpace.PageTop, PetroSpace.PageSide, 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                "ثبت‌ها در گوشی ذخیره می‌شوند و با اتصال اینترنت خودکار ارسال می‌شوند. روی تیک یک ست ثبت‌شده بزنید تا سوابق آن را ببینید یا آن را حذف کنید.",
                color = PetroColors.TextMute, fontSize = 12.sp,
            )
        }
        if (ui.day == null && ui.exercises.isEmpty()) {
            item { EmptyState("این روز دیگر در برنامه وجود ندارد (برنامه توسط مربی تغییر کرده است).") }
        }
        items(ui.exercises, key = { it.item.id }) { ex ->
            ExerciseCard(
                ex, container.network.api, navigator, vm::bodyWeightKg,
                onToggle = { setNumber, done, values ->
                    vm.logSet(
                        ex, setNumber, done, values?.weightKg, values?.repsDone,
                        values?.rpe, values?.setTimeSeconds, values?.calories, values?.painLevel, values?.note,
                    )
                },
            )
        }
    }
}

/**
 * کارت حرکتِ ورزشکار، دقیقاً مطابق وب (.pex-card در صفحه‌ی «برنامه من»):
 * بریدگیِ گوشه‌ی بالا-چپ، ردیف عنوان با تگ عضله و نشان گرم‌کردن، تصویر ۱۱۲×۱۳۴
 * با شمارنده‌ی ست‌های انجام‌شده، کاشی‌های آمار با آیکون‌های Tabler، دکمه‌ی «+» و تیک‌های زرد.
 * منطق ثبت ست همان قبلی است (آفلاین + Outbox)؛ فقط ظاهر و تعامل عین وب شده است:
 * دکمه‌ی «+» مودال «ثبت ست» وب را باز می‌کند (وزنه/زمان ست/تکرار/کالری/RPE/درد) و
 * بعد از ثبت، تایمر استراحت وب باز می‌شود؛ ضربه روی یک تیک، مودال «سوابق ست»
 * وب را باز می‌کند (openSetRecordModal در app_js.js:1003؛ همان مودال ویرایش
 * هفته) و «حذف این ست» آن ست را برمی‌دارد — مثل وب (app_js.js:7805).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ExerciseCard(
    ex: ExerciseUi,
    api: ApiService,
    navigator: Navigator?,
    getBodyWeight: suspend () -> Double?,
    onToggle: (Int, Boolean, SetLogValues?) -> Unit,
    /** وقتی داده شود، ضربه روی تیک به‌جای برداشتنِ مستقیم، این را صدا می‌زند (مودال سوابق ست در ویرایش هفته) */
    onTickClick: ((Int, SetLogEntity?) -> Unit)? = null,
    /** در ویرایش هفته وب بعد از ثبت ست تایمر استراحت باز نمی‌شود */
    openRestAfterLog: Boolean = true,
) {
    val item = ex.item
    val muscles = remember(item.musclesFa) { JsonLists.decode(item.musclesFa).take(2) }
    val doneNums = ex.logs.filterValues { it.done }.keys.sorted()
    val pendingNums = ex.logs.filterValues { it.done && it.dirty }.keys.toSet()
    val allDone = item.sets > 0 && doneNums.size >= item.sets
    val titleText = if (!item.nameFa.isNullOrBlank() && item.nameFa != item.name) {
        "${item.nameFa} - ${item.name}"
    } else {
        item.nameFa ?: item.name
    }
    val nextSet = (1..maxOf(item.sets, 1)).firstOrNull { it !in doneNums } ?: (item.sets + 1)
    var showRest by remember { mutableStateOf(false) }
    /** دیالوگ جزئیات حرکت وب (ضربه روی تصویر کارت، openExerciseDetail) */
    var showDetail by remember { mutableStateOf(false) }
    var showSetLog by remember { mutableStateOf(false) }
    var setLogPrev by remember { mutableStateOf<SetLogEntity?>(null) }
    /** ستِ انتخاب‌شده برای مودال سوابق ست وب (ضربه روی تیک در نمای تمرین) */
    var recordDialog by remember { mutableStateOf<Pair<Int, SetLogEntity?>?>(null) }
    var showHistory by remember { mutableStateOf(false) }
    var history by remember { mutableStateOf<ExerciseHistoryResponse?>(null) }
    var historyLoading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Box(Modifier.fillMaxWidth()) {
        // بریدگی گوشه‌ی بالا-چپ وب (.pex-card + pexNotchClipPath در app.js): شکل به‌جای
        // Surface، با clip/background/border صریح اعمال می‌شود تا بریدگی حتماً دیده شود.
        Box(
            Modifier
                .fillMaxWidth()
                .clip(PexNotchShape)
                .background(PetroColors.Bg2, PexNotchShape)
                .border(1.dp, Color.White.copy(alpha = 0.14f), PexNotchShape)
        ) {
            Column(
                Modifier.fillMaxWidth().padding(start = 11.dp, end = 7.dp, top = 41.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(13.dp)) {
                    PexImage(
                        localMediaPath = ex.localMediaPath,
                        mediaKind = ex.mediaKind,
                        doneCount = doneNums.size,
                        showCount = item.sets > 0,
                        // وب (app_js.js:7629): ضربه روی تصویر کارت، مودال جزئیات حرکت
                        // را باز می‌کند (دستورالعمل همان‌جاست، نه زیر کارت).
                        onClick = { showDetail = true },
                    )
                    Column(
                        Modifier
                            .weight(1f)
                            .padding(top = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(PEX_STATS_GAP),
                        ) {
                            if (item.weightKg != null) {
                                PexStatTile("weight", "کیلوگرم", Formatters.weight(item.weightKg), Modifier.weight(1f))
                            }
                            if (!item.reps.isNullOrBlank()) {
                                PexStatTile("repeat", "تکرار", item.reps, Modifier.weight(1f))
                            }
                            if (item.setTimeSeconds != null) {
                                PexStatTile("hourglass", "ثانیه", item.setTimeSeconds.toString(), Modifier.weight(1f))
                            }
                            if (item.sets > 0) {
                                PexStatTile("barbell", "ست", item.sets.toString(), Modifier.weight(1f))
                            }
                            if (item.restSeconds != null) {
                                PexStatTile(
                                    "clock-play", "استراحت", item.restSeconds.toString(), Modifier.weight(1f),
                                ) { showRest = true }
                            }
                        }
                        // ردیف ست وب (.pex-setrow2 با .pex-setticks): دکمه‌ی «+» و تیک‌ها
                        // در وب دو فاصله‌ی جدا دارند — ست‌رو ۷px و تیک‌ها ۵px (هر دو × ۰٫۹) —
                        // پس دکمه و تیک‌ها دو ظرف جدا هستند، نه یک FlowRow با یک فاصله.
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (item.sets > 0) {
                                PexAddSetButton(onClick = {
                                    setLogPrev = doneNums.lastOrNull()?.let { ex.logs[it] }
                                    showSetLog = true
                                })
                            }
                            FlowRow(
                                Modifier.weight(1f, fill = false),
                                horizontalArrangement = Arrangement.spacedBy(PEX_SETTICK_GAP),
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                doneNums.forEach { n ->
                                    PexSetTick(pending = n in pendingNums) {
                                        // وب (app_js.js:7805): ضربه روی تیکِ ستِ ثبت‌شده، مودال
                                        // «سوابق ست» را باز می‌کند؛ «حذف این ست» آن را برمی‌دارد.
                                        // در ویرایش هفته onTickClick همین مودال را از بیرون باز
                                        // می‌کند؛ اینجا خود کارت آن را باز می‌کند.
                                        if (onTickClick != null) onTickClick(n, ex.logs[n])
                                        else recordDialog = n to ex.logs[n]
                                    }
                                }
                            }
                        }
                    }
                }
                // کارت وب (.pex-card در app_js.js:7464) زیر ردیف ست‌ها توضیحی ندارد:
                // نه یادداشت آیتم و نه دستورالعمل — دستورالعمل در دیالوگ جزئیات
                // (ضربه روی تصویر) دیده می‌شود.
            }
        }
        // ردیف بالای کارت وب (.pex-notch-content با dir=ltr): ترتیب دقیق وب —
        // دکمه‌ی آسیب، تاریخچه، تگ عضله، گرم‌کردن، عنوان.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp, end = 9.dp, top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // دکمه‌ی گزارش آسیب وب (.pex-hist-btn.pex-injury-btn): دایره‌ی قرمز ۳۸٫۴px
                // با آیکون وزنه‌بردار سفید؛ با جابه‌جایی بالا-چپ روی گوشه‌ی بریدگی کارت می‌نشیند.
                Box(
                    Modifier
                        .size(35.dp)
                        .offset((-8).dp, (-10).dp)
                        .shadow(8.dp, CircleShape, spotColor = Color(0xFFFF1744).copy(alpha = 0.6f))
                        .background(Color(0xFFFF1744), CircleShape)
                        .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                        .clickable { navigator?.selectTab("injuries") },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(R.drawable.ic_injury),
                        contentDescription = "گزارش آسیب‌دیدگی",
                        tint = Color.White,
                        modifier = Modifier.size(29.dp),
                    )
                }
                // دکمه‌ی تاریخچه‌ی وب (.pex-hist-btn): دایره‌ی ۳۲px با حاشیه و پس‌زمینه‌ی کم‌رنگ؛
                // رنگ آیکون در وب color:var(--text) است (سفید)، نه TextDim — با TextDim
                // در ۱۶dp فقط قوسِ بالای آیکون دیده می‌شد.
                // وب به این دکمه margin-left:3px هم می‌دهد (css.css:1742)، پس از دکمه‌ی
                // آسیب ۲٫۷dp فاصله‌ی اضافه دارد.
                Box(
                    Modifier
                        .padding(start = PEX_HIST_MARGIN_START)
                        .size(29.dp)
                        .background(PetroColors.TextDim.copy(alpha = 0.08f), CircleShape)
                        .border(PEX_CARD_BORDER_WIDTH, PetroColors.Border, CircleShape)
                        .clickable {
                            showHistory = true
                            historyLoading = true
                            history = null
                            scope.launch {
                                history = try {
                                    val resp = api.exerciseHistory(item.exerciseId)
                                    if (resp.isSuccessful) resp.body() else null
                                } catch (e: Exception) {
                                    null
                                }
                                historyLoading = false
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) { TablerIcon("history", tint = PetroColors.Text, size = 16.dp) }
                if (muscles.isNotEmpty()) MuscleTag(muscles.joinToString(" • "))
                if (item.isWarmup) WarmupBadge()
                // عنوان وب (.pex-title با dir=rtl): متن فارسی در ردیفِ LTR با
                // textAlign=Right تا یک حرف بریده می‌شد؛ با چیدمان RTL و Start
                // (در RTL یعنی راست) مثل وب و مثل کارت کتابخانه درست نشان داده می‌شود.
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        titleText,
                        color = if (allDone) PetroColors.TextMute else PetroColors.Text,
                        // عنوان کارت وب (.pex-title): ‏16px‏ × ۰٫۹ (زوم کارت).
                        fontSize = PEX_TITLE_FONT_SIZE,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Start,
                        textDecoration = if (allDone) TextDecoration.LineThrough else null,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

    if (showRest && item.restSeconds != null) {
        RestTimerDialog(totalSeconds = item.restSeconds) { showRest = false }
    }

    // مودال «ثبت ست» وب (openSetLogModal): دکمه‌ی «+» آن را باز می‌کند؛ بعد از ثبتِ
    // موفق، مثل وب تایمر استراحت (با استراحتِ تجویزشده‌ی برنامه) باز می‌شود.
    if (showSetLog) {
        SetLogModal(
            item = item,
            prev = setLogPrev,
            getBodyWeight = getBodyWeight,
            onDismiss = { showSetLog = false },
            onSubmit = { values ->
                showSetLog = false
                onToggle(nextSet, true, values)
                if (item.restSeconds != null && openRestAfterLog) showRest = true
            },
        )
    }

    // مودال «سوابق ست» وب (openSetRecordModal در app_js.js:1003): ضربه روی تیکِ یک
    // ستِ ثبت‌شده در نمای تمرین، رکورد آن ست را نشان می‌دهد؛ «حذف این ست» همان
    // برداشتنِ قبلی است (onToggle با done=false — مثل وب submitSetChange با
    // desiredDone=false که POST /api/sets/toggle می‌زند یا آفلاین در صف می‌رود).
    val record = recordDialog
    if (record != null) {
        SetRecordDialog(
            setNumber = record.first,
            log = record.second,
            onDelete = {
                recordDialog = null
                onToggle(record.first, false, null)
            },
            onDismiss = { recordDialog = null },
        )
    }

    // جزئیات حرکت وب (openExerciseDetail در app_js.js:7629): ضربه روی تصویر کارت.
    if (showDetail) {
        ExerciseDetailDialog(
            ex = exerciseDetailDto(ex),
            localMediaPath = ex.localMediaPath,
            mediaKind = ex.mediaKind,
            onFavorite = null,
            onDismiss = { showDetail = false },
        )
    }

    // تاریخچه‌ی حرکت وب (openExerciseHistoryModal): رکورد شخصی + ۵ جلسه‌ی اخیر
    if (showHistory) {
        AlertDialog(
            onDismissRequest = { showHistory = false },
            containerColor = PetroColors.Panel,
            title = { Text("تاریخچه‌ی $titleText", color = PetroColors.Text) },
            text = {
                Column(
                    Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (historyLoading) {
                        Text("در حال دریافت…", color = PetroColors.TextDim)
                    } else {
                        val h = history
                        if (h == null) {
                            Text("دریافت تاریخچه انجام نشد؛ اتصال اینترنت را بررسی کنید.", color = PetroColors.Red)
                        } else {
                            h.pr?.let { pr ->
                                Text(
                                    "رکورد شخصی: ${pr.weightKg?.let { Formatters.weight(it) } ?: "—"} kg × ${pr.repsDone?.toString() ?: "—"}" +
                                        (pr.est1rm?.let { " — 1RM تخمینی: ${Formatters.weight(it)} kg" } ?: "") +
                                        (pr.achievedDate?.let { " (${Formatters.isoToJalali(it)})" } ?: ""),
                                    color = PetroColors.Brand, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                                )
                            }
                            h.performance?.let { Text(it, color = PetroColors.Text, fontSize = 13.sp) }
                            h.recommendation?.let { Text(it, color = PetroColors.TextDim, fontSize = 13.sp) }
                            if (h.sessions.isEmpty()) {
                                Text("هنوز جلسه‌ای برای این حرکت ثبت نشده است.", color = PetroColors.TextDim, fontSize = 13.sp)
                            }
                            for (s in h.sessions) {
                                Text(
                                    s.date?.let { Formatters.isoToJalali(it) } ?: "",
                                    color = PetroColors.Text, fontWeight = FontWeight.Bold, fontSize = 14.sp,
                                )
                                for (set in s.sets) {
                                    Text(
                                        "ست ${set.setNumber}: ${set.weightKg?.let { Formatters.weight(it) + " kg" } ?: "—"} × ${set.repsDone?.toString() ?: "—"}" +
                                            (set.setTimeSeconds?.let { " · $it ثانیه" } ?: ""),
                                        color = PetroColors.TextDim, fontSize = 13.sp,
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showHistory = false }) { Text("بستن", color = PetroColors.Brand) } },
        )
    }
}

/** قالب زمان تایمر وب (fmtRestTime): «1:05» یا «45» — همیشه لاتین */
private fun fmtRestTime(s: Int): String {
    val v = s.coerceAtLeast(0)
    val m = v / 60
    val sec = v % 60
    return if (m > 0) "$m:${sec.toString().padStart(2, '0')}" else sec.toString()
}

/** تایمر استراحت وب (دکمه‌ی استراحت در کاشی‌های آمار، تایمر را باز می‌کند). */
@Composable
private fun RestTimerDialog(totalSeconds: Int, onDismiss: () -> Unit) {
    var remaining by remember(totalSeconds) { mutableStateOf(totalSeconds) }
    LaunchedEffect(totalSeconds) {
        while (remaining > 0) {
            delay(1000)
            remaining--
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PetroColors.Panel,
        title = { Text("استراحت", color = PetroColors.Text, fontWeight = FontWeight.Bold) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    if (remaining > 0) fmtRestTime(remaining) else "استراحت تمام شد!",
                    color = if (remaining > 0) PetroColors.Yellow else PetroColors.Green,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
                if (remaining > 0) Text("ثانیه", color = PetroColors.TextDim, fontSize = 13.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("بستن", color = PetroColors.Brand) }
        },
    )
}
