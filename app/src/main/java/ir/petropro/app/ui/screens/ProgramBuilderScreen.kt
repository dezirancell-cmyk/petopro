package ir.petropro.app.ui.screens

import ir.petropro.app.ui.theme.PetroSpace
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.petropro.app.core.BUILDER_ADD_BUTTON_FONT_SP
import ir.petropro.app.core.BUILDER_ADD_BUTTON_PADDING_H_DP
import ir.petropro.app.core.BUILDER_ADD_BUTTON_PADDING_V_DP
import ir.petropro.app.core.BUILDER_DAY_NAME_FONT_SP
import ir.petropro.app.core.BUILDER_DAY_NAME_HEIGHT_DP
import ir.petropro.app.core.BUILDER_FIELD_LABEL_FONT_SP
import ir.petropro.app.core.BUILDER_REST_ICON_DP
import ir.petropro.app.core.BUILDER_REST_LABEL_FONT_SP
import ir.petropro.app.core.BUILDER_REST_STEPPER_WIDTH_DP
import ir.petropro.app.core.BUILDER_TITLE_FIELD_FONT_SP
import ir.petropro.app.core.BUILDER_TITLE_FIELD_HEIGHT_DP
import ir.petropro.app.core.Formatters
import ir.petropro.app.core.builderTitleEnFontSp
import ir.petropro.app.core.builderTitleFontSp
import ir.petropro.app.core.builderTitleRowGapDp
import ir.petropro.app.core.builderTitleRowInsetDp
import ir.petropro.app.core.builderFieldsGapDp
import ir.petropro.app.core.builderMainGapDp
import ir.petropro.app.core.builderTopGapDp
import ir.petropro.app.network.LibraryExerciseDto
import ir.petropro.app.network.ProgramDto
import ir.petropro.app.network.ProgramSaveDayRequest
import ir.petropro.app.network.ProgramSaveItemRequest
import ir.petropro.app.network.ProgramSaveRequest
import ir.petropro.app.ui.LibraryViewModel
import ir.petropro.app.ui.ProgramBuilderViewModel
import ir.petropro.app.ui.ViewModelFactory
import ir.petropro.app.ui.components.AssetImage
import ir.petropro.app.ui.components.BuilderStepper
import ir.petropro.app.ui.components.DangerIconButton
import ir.petropro.app.ui.components.DayBlockCard
import ir.petropro.app.ui.components.EmptyState
import ir.petropro.app.ui.components.ItemDeleteCircleButton
import ir.petropro.app.ui.components.ItemThumbWithEditBadge
import ir.petropro.app.ui.components.LimeButton
import ir.petropro.app.ui.components.PEX_LINE_HEIGHT_FACTOR
import ir.petropro.app.ui.components.PexBuilderCardContainer
import ir.petropro.app.ui.components.SecondaryButton
import ir.petropro.app.ui.components.TablerIcon
import ir.petropro.app.ui.components.WarmupToggleButton
import ir.petropro.app.ui.components.WebTextField
import ir.petropro.app.ui.components.petroFieldColors
import ir.petropro.app.ui.components.parseRepsRange
import ir.petropro.app.ui.components.shiftRepsRange
import ir.petropro.app.ui.theme.PetroColors
import kotlinx.coroutines.launch

private data class BuilderItemState(
    val exerciseId: Int,
    val name: String,
    val nameFa: String?,
    val images: List<String>,
    val equipmentFa: String?,
    val musclesFa: List<String>,
    val sets: Int = 3,
    val reps: String = "10-12",
    val restSeconds: Int = 60,
    val weightKg: Double? = null,
    val setTimeSeconds: Int? = null,
    val isWarmup: Boolean = false,
)

private data class BuilderDayState(
    val name: String,
    val items: List<BuilderItemState> = emptyList(),
    val dayRest: Int = 60,
)

/**
 * سازنده‌ی برنامه‌ی تمرینی — عین فرم وب (renderBuilder):
 * عنوان + یادداشت + روزها (نام روز + استراحت روز که روی همه‌ی حرکات همان روز اعمال می‌شود) +
 * هر حرکت به‌شکل کارت با استپرهای ست/تکرار/وزنه/تایم ست و دکمه‌ی گرم‌کردن؛
 * انتخاب حرکت از کتابخانه‌ی آفلاین (جستجو + چیپ عضله/تجهیزات/علاقمندی).
 * ذخیره = یک POST/PUT با کل برنامه (سرور روزها را کامل جایگزین می‌کند)؛
 * کپی = باز کردن سازنده با کپیِ بدون id (از صفحه‌ی فهرست برنامه‌ها).
 */
@Composable
fun ProgramBuilderScreen(
    factory: ViewModelFactory,
    athleteId: Int,
    athleteName: String?,
    existing: ProgramDto?,
    prefilledTitle: String? = null,
    prefilledNotes: String? = null,
    /** کپی: داده‌ها از برنامه‌ی مبدأ می‌آیند ولی ذخیره با POST انجام می‌شود */
    asCopy: Boolean = false,
    /** شناسه‌ی درخواستِ تمرینی که این برنامه از روی آن ساخته می‌شود (وب: __request_id) */
    requestId: Int? = null,
    onDone: () -> Unit,
    onCancel: () -> Unit,
) {
    val vm: ProgramBuilderViewModel = viewModel(factory = factory)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var title by remember { mutableStateOf(existing?.title?.let { if (asCopy) "$it (کپی)" else it } ?: prefilledTitle ?: "") }
    var notes by remember { mutableStateOf(existing?.notes ?: prefilledNotes ?: "") }
    val days = remember {
        mutableStateListOf<BuilderDayState>().apply {
            if (existing != null) {
                addAll(existing.days.map { day ->
                    BuilderDayState(
                        name = day.dayName,
                        items = day.items.map { item ->
                            BuilderItemState(
                                exerciseId = item.exerciseId ?: 0,
                                name = item.name,
                                nameFa = item.nameFa,
                                images = item.images,
                                equipmentFa = item.equipmentFa,
                                musclesFa = item.primaryMusclesFa,
                                sets = item.sets ?: 3,
                                reps = item.reps ?: "10-12",
                                restSeconds = item.restSeconds ?: 60,
                                weightKg = item.weightKg,
                                setTimeSeconds = item.setTimeSeconds,
                                isWarmup = item.isWarmup,
                            )
                        },
                        dayRest = day.items.firstOrNull()?.restSeconds ?: 60,
                    )
                })
            } else {
                add(BuilderDayState(name = "روز ۱"))
            }
        }
    }
    var pickerDay by remember { mutableStateOf<Int?>(null) }
    var swapTarget by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    fun updateDay(index: Int, day: BuilderDayState) {
        days[index] = day
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(PetroSpace.PageSide, PetroSpace.PageTop, PetroSpace.PageSide, 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = onCancel) { Text("بازگشت", color = PetroColors.Brand) }
                Text(
                    if (asCopy) "کپی برنامه‌ی تمرینی" else if (existing == null) "برنامه‌ی تمرینی جدید" else "ویرایش برنامه‌ی تمرینی",
                    fontWeight = FontWeight.Bold, color = PetroColors.Text, fontSize = 16.sp,
                )
            }
            athleteName?.let { Text("ورزشکار: $it", color = PetroColors.TextDim, fontSize = 13.sp) }
        }
        item {
            // فیلدهای مودال وب (renderBuilder در app_js.js:6949): برچسب بالای فیلد ‏12.5px‏
            // + ورودیِ ساده‌ی ‏14px‏ با ارتفاع ‏42px‏ (.modal-box label/input در css.css:954)؛
            // برچسبِ شناورِ ۵۶dp ماتریال۳ در وب نیست.
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("عنوان برنامه", color = PetroColors.TextDim, fontSize = BUILDER_FIELD_LABEL_FONT_SP.sp)
                WebTextField(
                    value = title, onValueChange = { title = it }, singleLine = true,
                    placeholder = "مثلاً: برنامه ۳ روزه حجم",
                    modifier = Modifier.fillMaxWidth().height(BUILDER_TITLE_FIELD_HEIGHT_DP.dp),
                    textStyle = TextStyle(
                        fontSize = BUILDER_TITLE_FIELD_FONT_SP.sp, color = PetroColors.Text,
                    ),
                )
                Text(
                    "یادداشت (اختیاری)", color = PetroColors.TextDim,
                    fontSize = BUILDER_FIELD_LABEL_FONT_SP.sp, modifier = Modifier.padding(top = 6.dp),
                )
                WebTextField(
                    value = notes, onValueChange = { if (it.length <= 500) notes = it },
                    singleLine = false, minLines = 3, topAligned = true,
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = TextStyle(
                        fontSize = BUILDER_TITLE_FIELD_FONT_SP.sp, color = PetroColors.Text,
                    ),
                )
            }
        }
        itemsIndexed(days, key = { index, _ -> index }) { dayIndex, day ->
            DayBlockCard {
                // سربرگ روز وب (.day-head در css.css:1417): نام روز + «افزودن حرکت» + حذف روز
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    WebTextField(
                        value = day.name, onValueChange = { updateDay(dayIndex, day.copy(name = it)) },
                        singleLine = true, placeholder = "نام روز",
                        modifier = Modifier.weight(1f).height(BUILDER_DAY_NAME_HEIGHT_DP.dp),
                        textStyle = TextStyle(
                            fontSize = BUILDER_DAY_NAME_FONT_SP.sp,
                            fontWeight = FontWeight.Bold,
                            color = PetroColors.Text,
                        ),
                    )
                    SecondaryButton(
                        "+ افزودن حرکت",
                        onClick = { pickerDay = dayIndex },
                        fontSize = BUILDER_ADD_BUTTON_FONT_SP.sp,
                        contentPadding = PaddingValues(
                            horizontal = BUILDER_ADD_BUTTON_PADDING_H_DP.dp,
                            vertical = BUILDER_ADD_BUTTON_PADDING_V_DP.dp,
                        ),
                    )
                    // حذف روز وب (.btn.btn-danger): دکمه‌ی خطر مستطیلی، نه دایره‌ی حذفِ آیتم.
                    DangerIconButton(onClick = { days.removeAt(dayIndex) })
                }
                // نوار استراحت روز وب (dayRestBarHtml در app_js.js:7004): برچسب سمت راست + استپر سمت چپ، گام ۵
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TablerIcon("clock-pause", tint = PetroColors.TextDim, size = BUILDER_REST_ICON_DP.dp)
                        Text(
                            "استراحت بین ست‌ها (ث)", color = PetroColors.TextDim,
                            fontSize = BUILDER_REST_LABEL_FONT_SP.sp,
                            lineHeight = BUILDER_REST_LABEL_FONT_SP.sp * PEX_LINE_HEIGHT_FACTOR,
                        )
                    }
                    BuilderStepper(
                        value = if (day.dayRest > 0) day.dayRest.toString() else "",
                        placeholder = "استراحت(ث)",
                        onMinus = {
                            val rest = (day.dayRest - 5).coerceAtLeast(5)
                            updateDay(dayIndex, day.copy(dayRest = rest, items = day.items.map { it.copy(restSeconds = rest) }))
                        },
                        onPlus = {
                            val rest = day.dayRest + 5
                            updateDay(dayIndex, day.copy(dayRest = rest, items = day.items.map { it.copy(restSeconds = rest) }))
                        },
                        // نوار استراحت بیرونِ .pex-card-wrap است و زوم ندارد (مقیاس ۱٫۰)؛
                        // عرضِ ثابتِ وب ‏110px‏ است (.day-rest-row .item-req-number).
                        scale = 1f,
                        modifier = Modifier.width(BUILDER_REST_STEPPER_WIDTH_DP.dp),
                    )
                }
                if (day.items.isEmpty()) {
                    Text("هنوز حرکتی اضافه نشده است", color = PetroColors.TextDim, fontSize = 12.sp)
                }
                for ((itemIndex, item) in day.items.withIndex()) {
                    BuilderItemCard(
                        item = item,
                        onChange = { updated ->
                            updateDay(dayIndex, day.copy(items = day.items.toMutableList().also { it[itemIndex] = updated }))
                        },
                        onDelete = {
                            updateDay(dayIndex, day.copy(items = day.items.filterIndexed { i, _ -> i != itemIndex }))
                        },
                        onSwap = { swapTarget = dayIndex to itemIndex },
                    )
                }
            }
        }
        item {
            SecondaryButton(
                "+ افزودن روز", onClick = { days.add(BuilderDayState(name = "روز ${days.size + 1}")) },
                modifier = Modifier.fillMaxWidth(),
                fontSize = BUILDER_ADD_BUTTON_FONT_SP.sp,
                contentPadding = PaddingValues(
                    horizontal = BUILDER_ADD_BUTTON_PADDING_H_DP.dp,
                    vertical = BUILDER_ADD_BUTTON_PADDING_V_DP.dp,
                ),
            )
        }
        error?.let { item { Text(it, color = PetroColors.Red, fontSize = 12.5.sp) } }
        item {
            LimeButton(
                if (saving) "در حال ذخیره…" else "ذخیره برنامه",
                modifier = Modifier.fillMaxWidth(), enabled = !saving,
                // دکمه‌ی اصلی وب (.btn.btn-primary در css.css:67): ‏13.5px‏ با ‏padding:9px 16px‏.
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 9.dp),
                onClick = {
                    if (title.isBlank()) {
                        error = "عنوان برنامه را وارد کنید"
                        return@LimeButton
                    }
                    if (days.isEmpty()) {
                        error = "حداقل یک روز تمرینی اضافه کنید"
                        return@LimeButton
                    }
                    error = null
                    saving = true
                    scope.launch {
                        val req = ProgramSaveRequest(
                            athleteId = athleteId,
                            title = title.trim(),
                            notes = notes.trim().ifEmpty { null },
                            days = days.mapIndexed { i, day ->
                                ProgramSaveDayRequest(
                                    dayName = day.name.ifBlank { "روز ${i + 1}" },
                                    items = day.items.map { item ->
                                        ProgramSaveItemRequest(
                                            exerciseId = item.exerciseId,
                                            sets = item.sets,
                                            reps = item.reps,
                                            restSeconds = item.restSeconds,
                                            weightKg = item.weightKg,
                                            setTimeSeconds = item.setTimeSeconds,
                                            isWarmup = item.isWarmup,
                                        )
                                    },
                                )
                            },
                        )
                        val result = vm.save(req, if (asCopy) null else existing?.id)
                        saving = false
                        result.onSuccess {
                            // وب بعد از ذخیره‌ی برنامه‌ی ساخته‌شده از روی درخواست، آن را
                            // خودکار «بررسی‌شده» می‌کند (app_js.js:6899)
                            if (requestId != null) {
                                scope.launch { factory.appContainer.requests.markReviewed(requestId) }
                            }
                            Toast.makeText(context, "برنامه ذخیره شد", Toast.LENGTH_LONG).show()
                            onDone()
                        }.onFailure {
                            error = it.message ?: "خطا در ذخیره‌سازی برنامه؛ تغییری ذخیره نشد"
                        }
                    }
                },
            )
        }
    }

    (pickerDay ?: swapTarget?.first)?.let { dayIndex ->
        ExercisePickerDialog(
            factory = factory,
            onDismiss = { pickerDay = null; swapTarget = null },
            onPick = { ex ->
                val day = days[dayIndex]
                val target = swapTarget
                if (target != null && target.first == dayIndex) {
                    // تعویض حرکت وب (data-changeex): فقط مشخصات حرکت عوض می‌شود؛
                    // ست/تکرار/وزنه/تایم‌ست/گرم‌کردن همان قبلی می‌ماند
                    val old = day.items[target.second]
                    val swapped = old.copy(
                        exerciseId = ex.id,
                        name = ex.name,
                        nameFa = ex.nameFa,
                        images = ex.images,
                        equipmentFa = ex.equipmentFa,
                        musclesFa = ex.primaryMusclesFa,
                    )
                    updateDay(dayIndex, day.copy(items = day.items.toMutableList().also { it[target.second] = swapped }))
                } else {
                    val item = BuilderItemState(
                        exerciseId = ex.id,
                        name = ex.name,
                        nameFa = ex.nameFa,
                        images = ex.images,
                        equipmentFa = ex.equipmentFa,
                        musclesFa = ex.primaryMusclesFa,
                        restSeconds = day.dayRest,
                    )
                    updateDay(dayIndex, day.copy(items = day.items + item))
                }
                pickerDay = null
                swapTarget = null
            },
        )
    }
}

@Composable
private fun BuilderItemCard(item: BuilderItemState, onChange: (BuilderItemState) -> Unit, onDelete: () -> Unit, onSwap: () -> Unit) {
    // کارت آیتم وب (.pex-card در drawItems): تصویر با نشان مداد، نام + دکمه‌ی شعله،
    // نام انگلیسی، شبکه‌ی ۲×۲ استپرها (ست/تکرار، وزنه/تایم‌ست) و حذف دایره‌ای قرمز.
    // فاصله‌ی کارت‌ها از spacedBy بلوک روز می‌آید (‏10px‏ وب)، نه padding جدا.
    Box(Modifier.fillMaxWidth()) {
        // ظرف کارت وب (.day-items .pex-card): پس‌زمینه + حاشیه + بریدگی گوشه‌ی بالا-چپ.
        // دکمه‌ی حذف بیرونِ ظرف می‌ماند تا بریدگی آن را نبرد.
        PexBuilderCardContainer {
            // چیدمان وب (.day-items .pex-top در css.css:1487 + .item-main در css.css:1488):
            // تصویر و ستون اصلی کنار هم‌اند (Row با gap 10px) و شبکه‌ی ۲×۲ استپرها
            // (.item-fields) داخل همان ستون، زیر عنوان است — نه زیر ردیف تصویر.
            // ترتیب استپرها هم عین وب است (app_js.js:7053): ردیف اول ست/تکرار و
            // ردیف دوم وزنه/تایم‌ست (در RTL فرزند اول راست است).
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(builderTopGapDp().dp),
            ) {
                ItemThumbWithEditBadge(imageUrl = item.images.firstOrNull(), onEdit = onSwap)
                Column(
                    Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(builderMainGapDp().dp),
                ) {
                    // ردیف عنوان وب (.item-title-row در css.css:1491): عنوان ‏14px‏ با وزن ۷۰۰،
                    // تک‌خط با «…» (با زوم ‏12.6sp‏)؛ تورفتگیِ ۴۴px وب فقط این ردیف را از
                    // چپ (زیر دکمه‌ی حذف) عقب می‌کشد، نه فیلدها را.
                    Row(
                        Modifier.padding(end = builderTitleRowInsetDp().dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(builderTitleRowGapDp().dp),
                    ) {
                        val titleFont = builderTitleFontSp().sp
                        Text(
                            item.nameFa?.takeIf { it.isNotBlank() } ?: item.name,
                            color = PetroColors.Text, fontSize = titleFont,
                            lineHeight = titleFont * PEX_LINE_HEIGHT_FACTOR,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        WarmupToggleButton(
                            active = item.isWarmup,
                            onToggle = { onChange(item.copy(isWarmup = !item.isWarmup)) },
                        )
                    }
                    // نام انگلیسی وب (.ex-title-en): همیشه رندر می‌شود (حتی وقتی نام فارسی
                    // نیست و عنوان همان نام انگلیسی است)، ‏11px‏ با زوم ‏9.9sp‏، تک‌خط با «…».
                    if (item.name.isNotBlank()) {
                        val enFont = builderTitleEnFontSp().sp
                        Text(
                            item.name, color = PetroColors.TextDim, fontSize = enFont,
                            lineHeight = enFont * PEX_LINE_HEIGHT_FACTOR,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                    // شبکه‌ی ۲×۲ وب (.item-fields): ردیف اول ست/تکرار، ردیف دوم وزنه/تایم‌ست
                    val (lo, hi) = parseRepsRange(item.reps)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(builderFieldsGapDp().dp)) {
                        BuilderStepper(
                            value = item.sets.toString(),
                            placeholder = "ست",
                            onMinus = { if (item.sets > 1) onChange(item.copy(sets = item.sets - 1)) },
                            onPlus = { onChange(item.copy(sets = item.sets + 1)) },
                            modifier = Modifier.weight(1f),
                        )
                        BuilderStepper(
                            value = if (lo == hi) lo.toString() else "$lo-$hi",
                            placeholder = "تکرار",
                            onMinus = { onChange(item.copy(reps = shiftRepsRange(item.reps, -1))) },
                            onPlus = { onChange(item.copy(reps = shiftRepsRange(item.reps, 1))) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(builderFieldsGapDp().dp)) {
                        BuilderStepper(
                            value = item.weightKg?.let { Formatters.weight(it) } ?: "",
                            placeholder = "وزنه(kg)",
                            onMinus = {
                                val w = item.weightKg ?: return@BuilderStepper
                                onChange(item.copy(weightKg = if (w <= 5) null else w - 5))
                            },
                            onPlus = { onChange(item.copy(weightKg = (item.weightKg ?: 0.0) + 5)) },
                            modifier = Modifier.weight(1f),
                        )
                        BuilderStepper(
                            value = item.setTimeSeconds?.toString() ?: "",
                            placeholder = "تایم ست",
                            onMinus = {
                                val t = item.setTimeSeconds ?: return@BuilderStepper
                                onChange(item.copy(setTimeSeconds = if (t <= 60) null else t - 60))
                            },
                            onPlus = { onChange(item.copy(setTimeSeconds = (item.setTimeSeconds ?: 0) + 60)) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
        ItemDeleteCircleButton(
            onClick = onDelete,
            modifier = Modifier.align(Alignment.TopEnd).padding(top = 4.dp, end = 2.dp),
        )
    }
}

/** انتخاب حرکت از کتابخانه‌ی آفلاین — جستجو + چیپ عضله/تجهیزات/علاقمندی (مثل مودال وب) */
@Composable
fun ExercisePickerDialog(factory: ViewModelFactory, onDismiss: () -> Unit, onPick: (LibraryExerciseDto) -> Unit) {
    val libVm: LibraryViewModel = viewModel(factory = factory)
    val libUi by libVm.ui.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var muscle by remember { mutableStateOf<String?>(null) }
    var equipment by remember { mutableStateOf<String?>(null) }
    var favoritesOnly by remember { mutableStateOf(false) }

    val filtered = remember(libUi.all, query, muscle, equipment, favoritesOnly) {
        libUi.all.filter { ex ->
            (query.isBlank() || ex.nameFa?.contains(query, ignoreCase = true) == true || ex.name.contains(query, ignoreCase = true)) &&
                (muscle == null || ex.primaryMusclesFa.contains(muscle) || ex.primaryMuscles.contains(muscle)) &&
                (equipment == null || ex.equipmentFa == equipment || ex.equipment == equipment) &&
                (!favoritesOnly || ex.isFavorite)
        }.take(200)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PetroColors.Panel,
        title = { Text("انتخاب حرکت", color = PetroColors.Text) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query, onValueChange = { query = it }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    label = { Text("جستجوی حرکت…") }, colors = petroFieldColors(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                )
                if (libUi.muscles.isNotEmpty()) {
                    androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(libUi.muscles) { m ->
                            val selected = muscle == m
                            Text(
                                m, color = if (selected) PetroColors.OnLime else PetroColors.Text,
                                modifier = Modifier.clickable { muscle = if (selected) null else m }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
                if (libUi.equipments.isNotEmpty()) {
                    androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(libUi.equipments) { e ->
                            val selected = equipment == e
                            Text(
                                e, color = if (selected) PetroColors.OnLime else PetroColors.Text,
                                modifier = Modifier.clickable { equipment = if (selected) null else e }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
                Text(
                    if (favoritesOnly) "★ فقط علاقمندی‌ها (فعال)" else "☆ فقط علاقمندی‌ها",
                    color = if (favoritesOnly) PetroColors.Yellow else PetroColors.TextDim, fontSize = 13.sp,
                    modifier = Modifier.clickable { favoritesOnly = !favoritesOnly },
                )
                if (!libUi.loaded) {
                    Text("در حال دریافت کتابخانه…", color = PetroColors.TextDim, fontSize = 13.sp)
                } else if (filtered.isEmpty()) {
                    EmptyState("حرکتی پیدا نشد")
                } else {
                    LazyColumn(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(filtered, key = { it.id }) { ex ->
                            Row(
                                Modifier.fillMaxWidth().clickable { onPick(ex) }.padding(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                AssetImage(
                                    ex.images.firstOrNull(),
                                    Modifier.size(44.dp, 52.dp),
                                    fallback = { TablerIcon("barbell", tint = PetroColors.TextMute, size = 22.dp) },
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(ex.nameFa?.takeIf { it.isNotBlank() } ?: ex.name, color = PetroColors.Text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                    Text(ex.name, color = PetroColors.TextMute, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("بستن", color = PetroColors.Brand) } },
    )
}
