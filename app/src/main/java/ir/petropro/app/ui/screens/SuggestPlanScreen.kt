package ir.petropro.app.ui.screens

import ir.petropro.app.ui.theme.PetroSpace
import android.widget.Toast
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
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.petropro.app.core.BUILDER_REST_ICON_DP
import ir.petropro.app.core.BUILDER_REST_LABEL_FONT_SP
import ir.petropro.app.core.BUILDER_REST_STEPPER_WIDTH_DP
import ir.petropro.app.core.DietGauges
import ir.petropro.app.core.Formatters
import ir.petropro.app.core.builderFieldsGapDp
import ir.petropro.app.core.builderMainGapDp
import ir.petropro.app.core.builderTitleEnFontSp
import ir.petropro.app.core.builderTitleFontSp
import ir.petropro.app.core.builderTitleRowGapDp
import ir.petropro.app.core.builderTitleRowInsetDp
import ir.petropro.app.core.builderTopGapDp
import ir.petropro.app.network.SuggestDietDto
import ir.petropro.app.network.SuggestDietItemDto
import ir.petropro.app.network.SuggestTrainingDto
import ir.petropro.app.ui.SuggestViewModel
import ir.petropro.app.ui.ViewModelFactory
import ir.petropro.app.ui.components.BuilderStepper
import ir.petropro.app.ui.components.DietItemRow
import ir.petropro.app.ui.components.DietItemRowMode
import ir.petropro.app.ui.components.ItemDeleteCircleButton
import ir.petropro.app.ui.components.ItemThumbWithEditBadge
import ir.petropro.app.ui.components.LimeButton
import ir.petropro.app.ui.components.MacroBars
import ir.petropro.app.ui.components.MealHeadBar
import ir.petropro.app.ui.components.MealKcalChip
import ir.petropro.app.ui.components.PEX_LINE_HEIGHT_FACTOR
import ir.petropro.app.ui.components.PetroCard
import ir.petropro.app.ui.components.PexBuilderCardContainer
import ir.petropro.app.ui.components.SecondaryButton
import ir.petropro.app.ui.components.TablerIcon
import ir.petropro.app.ui.components.WarmupToggleButton
import ir.petropro.app.ui.components.petroFieldColors
import ir.petropro.app.ui.components.parseRepsRange
import ir.petropro.app.ui.components.shiftRepsRange
import ir.petropro.app.ui.theme.PetroColors
import kotlinx.coroutines.launch

/**
 * پیشنهاد برنامه از آنالیز بدن / حرکات اصلاحی — عین RENDERERS.baSuggest وب:
 * پیش‌نویس هیچ‌چیز ذخیره نمی‌کند تا «اعمال» زده شود؛ هر بخش «پیشنهاد بعدی»ی جداگانه دارد؛
 * پیش‌نویس تمرینی کامل قابل‌ویرایش است (عنوان، استراحت روز، حذف/تعویض حرکت، استپرها)؛
 * پیش‌نویس غذایی با مقدارهای قابل‌ویرایش (باز محاسبه با نرخ‌های per-100)؛
 * اعمال دقیقاً با همان POST /api/programs و POST /api/diet-plans معمول انجام می‌شود.
 */
@Composable
fun SuggestPlanScreen(
    factory: ViewModelFactory,
    athleteId: Int,
    athleteName: String?,
    corrective: Boolean,
    onBack: () -> Unit,
) {
    val vm: SuggestViewModel = viewModel(factory = factory)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var training by remember { mutableStateOf<SuggestTrainingDto?>(null) }
    var trainingError by remember { mutableStateOf<String?>(null) }
    var diet by remember { mutableStateOf<SuggestDietDto?>(null) }
    var dietError by remember { mutableStateOf<String?>(null) }
    var trainingApplied by remember { mutableStateOf(false) }
    var dietApplied by remember { mutableStateOf(false) }
    var applyingTraining by remember { mutableStateOf(false) }
    var applyingDiet by remember { mutableStateOf(false) }
    var swapTarget by remember { mutableStateOf<Triple<Int, Int, Int>?>(null) } // day, item, unused

    suspend fun loadKind(kind: String) {
        vm.suggest(athleteId, kind, corrective)
            .onSuccess { res ->
                if (kind == "training" || kind == "both") {
                    training = res.training
                    trainingError = res.trainingError
                    trainingApplied = false
                }
                if (!corrective && (kind == "diet" || kind == "both")) {
                    diet = res.diet
                    dietError = res.dietError
                    dietApplied = false
                }
            }
            .onFailure { error = it.message }
    }

    LaunchedEffect(athleteId, corrective) {
        loading = true
        error = null
        loadKind("both")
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
                Text(
                    if (corrective) "پیشنهاد حرکات اصلاحی" else "پیشنهاد برنامه",
                    fontWeight = FontWeight.Bold, color = PetroColors.Text, fontSize = 17.sp,
                )
            }
            athleteName?.let { Text("ورزشکار: $it", color = PetroColors.TextDim, fontSize = 13.sp) }
            Text(
                if (corrective) "این یک پیشنهادِ اولیه از بانکِ حرکاتِ انیمیشنی بر اساسِ مشکلاتِ انتخاب‌شده است؛ قبل از اعمال قابل ویرایش است."
                else "این یک پیشنهادِ اولیه بر اساس آخرین آنالیز بدن است؛ قبل از اعمال قابل ویرایش است.",
                color = PetroColors.TextDim, fontSize = 13.sp,
            )
        }
        if (loading) {
            item { Text("در حال تولید پیشنهاد…", color = PetroColors.TextDim, fontSize = 13.sp) }
            return@LazyColumn
        }
        error?.let { item { Text(it, color = PetroColors.Red, fontSize = 13.sp) } }

        // ---- بخش تمرینی ----
        item {
            PetroCard {
                trainingError?.let { Text(it, color = PetroColors.Red, fontSize = 13.sp) }
                val draft = training
                if (draft == null && trainingError == null) {
                    Text("پیشنهاد تمرینی در دسترس نیست", color = PetroColors.TextDim, fontSize = 13.sp)
                } else if (draft != null) {
                    // سربرگ وب (.ba-suggest-head): عنوان قابل‌ویرایش + «پیشنهاد بعدی» و «اعمال» لیمویی
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TablerIcon("barbell", tint = PetroColors.Text, size = 20.dp)
                        OutlinedTextField(
                            value = draft.title, onValueChange = { training = draft.copy(title = it) },
                            singleLine = true, modifier = Modifier.weight(1f),
                            label = { Text("عنوان برنامه") }, colors = petroFieldColors(),
                        )
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LimeButton(
                            "پیشنهاد بعدی", icon = "refresh", modifier = Modifier.weight(1f),
                            onClick = { scope.launch { loadKind("training") } },
                        )
                        if (trainingApplied) {
                            SecondaryButton("اعمال شد", icon = "check", enabled = false, onClick = {}, modifier = Modifier.weight(1f))
                        } else {
                            LimeButton(
                                if (applyingTraining) "در حال اعمال…" else "اعمال در برنامه تمرینی",
                                icon = "download", modifier = Modifier.weight(1f), enabled = !applyingTraining,
                                onClick = {
                                    applyingTraining = true
                                    scope.launch {
                                        vm.applyTraining(athleteId, draft)
                                            .onSuccess {
                                                trainingApplied = true
                                                Toast.makeText(context, "برنامه‌ی تمرینی در تب برنامه تمرینی اعمال شد", Toast.LENGTH_LONG).show()
                                            }
                                            .onFailure { error = it.message }
                                        applyingTraining = false
                                    }
                                },
                            )
                        }
                    }
                    draft.notes?.let { Text(it, color = PetroColors.TextDim, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp)) }
                    for ((dayIndex, day) in draft.days.withIndex()) {
                        Column(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                            // عنوان روز وب (.ba-suggest-day-title در css.css:712): ‏13.5px‏ با وزن ۸۰۰، رنگ text-dim.
                            Text(
                                day.dayName, color = PetroColors.TextDim,
                                fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp,
                            )
                            // نوار استراحت روز وب (dayRestBarHtml): برچسب سمت راست + استپر سمت چپ، گام ۵
                            Row(
                                Modifier.fillMaxWidth().padding(top = 6.dp),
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
                                    value = if (day.restSeconds > 0) day.restSeconds.toString() else "",
                                    placeholder = "استراحت(ث)",
                                    onMinus = {
                                        val rest = (day.restSeconds - 5).coerceAtLeast(5)
                                        val newDays = draft.days.toMutableList()
                                        newDays[dayIndex] = day.copy(
                                            restSeconds = rest,
                                            items = day.items.map { it.copy(restSeconds = rest) },
                                        )
                                        training = draft.copy(days = newDays)
                                    },
                                    onPlus = {
                                        val rest = day.restSeconds + 5
                                        val newDays = draft.days.toMutableList()
                                        newDays[dayIndex] = day.copy(
                                            restSeconds = rest,
                                            items = day.items.map { it.copy(restSeconds = rest) },
                                        )
                                        training = draft.copy(days = newDays)
                                    },
                                    // نوار استراحت بیرونِ .pex-card-wrap است و زوم ندارد (مقیاس ۱٫۰)؛
                                    // عرضِ ثابتِ وب ‏110px‏ است (.day-rest-row .item-req-number).
                                    scale = 1f,
                                    modifier = Modifier.width(BUILDER_REST_STEPPER_WIDTH_DP.dp),
                                )
                            }
                            for ((itemIndex, item) in day.items.withIndex()) {
                                fun updateItem(updated: ir.petropro.app.network.SuggestTrainingItemDto) {
                                    val newDays = draft.days.toMutableList()
                                    val newItems = day.items.toMutableList()
                                    newItems[itemIndex] = updated
                                    newDays[dayIndex] = day.copy(items = newItems)
                                    training = draft.copy(days = newDays)
                                }
                                // کارت آیتم وب (.pex-card در baSuggest): تصویر با نشان مداد،
                                // نام + دکمه‌ی شعله، نام انگلیسی، شبکه‌ی ۲×۲ استپرها (ست/تکرار، وزنه/تایم‌ست)
                                // و دکمه‌ی حذف دایره‌ای قرمز گوشه‌ی بالا-چپ کارت
                                Box(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                                    // ظرف کارت وب (.pex-card در baSuggest): پس‌زمینه + حاشیه + بریدگی.
                                    PexBuilderCardContainer {
                                        // چیدمان وب (.day-items .pex-top در css.css:1487): تصویر و
                                        // ستون اصلی کنار هم‌اند و شبکه‌ی ۲×۲ استپرها (.item-fields)
                                        // داخل همان ستون، زیر عنوان است — نه زیر ردیف تصویر.
                                        // ترتیب استپرها عین وب است (app_js.js:8617): ست/تکرار، وزنه/تایم‌ست.
                                        Row(
                                            Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.Top,
                                            horizontalArrangement = Arrangement.spacedBy(builderTopGapDp().dp),
                                        ) {
                                            ItemThumbWithEditBadge(
                                                imageUrl = item.images.firstOrNull(),
                                                onEdit = { swapTarget = Triple(dayIndex, itemIndex, 0) },
                                                // وقتی تصویری نیست، وب برای حرکتِ گرم‌کردن شعله
                                                // نشان می‌دهد، نه دمبل (app_js.js:8660).
                                                fallbackIcon = if (item.isWarmup) "flame" else "barbell",
                                            )
                                            Column(
                                                Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(builderMainGapDp().dp),
                                            ) {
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
                                                        onToggle = { updateItem(item.copy(isWarmup = !item.isWarmup)) },
                                                    )
                                                }
                                                val enFont = builderTitleEnFontSp().sp
                                                Text(
                                                    item.name, color = PetroColors.TextDim, fontSize = enFont,
                                                    lineHeight = enFont * PEX_LINE_HEIGHT_FACTOR,
                                                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                                                )
                                                item.muscleFa?.let { Text(it, color = PetroColors.TextDim, fontSize = 12.sp) }
                                                // شبکه‌ی ۲×۲ وب (.item-fields): ردیف اول ست/تکرار، ردیف دوم وزنه/تایم‌ست
                                                val (lo, hi) = parseRepsRange(item.reps)
                                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(builderFieldsGapDp().dp)) {
                                                    BuilderStepper(
                                                        value = item.sets.toString(),
                                                        placeholder = "ست",
                                                        onMinus = { if (item.sets > 1) updateItem(item.copy(sets = item.sets - 1)) },
                                                        onPlus = { updateItem(item.copy(sets = item.sets + 1)) },
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                    BuilderStepper(
                                                        value = if (lo == hi) lo.toString() else "$lo-$hi",
                                                        placeholder = "تکرار",
                                                        onMinus = { updateItem(item.copy(reps = shiftRepsRange(item.reps, -1))) },
                                                        onPlus = { updateItem(item.copy(reps = shiftRepsRange(item.reps, 1))) },
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                }
                                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(builderFieldsGapDp().dp)) {
                                                    BuilderStepper(
                                                        value = item.weightKg?.let { Formatters.weight(it) } ?: "",
                                                        placeholder = "وزنه(kg)",
                                                        onMinus = {
                                                            val w = item.weightKg ?: return@BuilderStepper
                                                            updateItem(item.copy(weightKg = if (w <= 5) null else w - 5))
                                                        },
                                                        onPlus = { updateItem(item.copy(weightKg = (item.weightKg ?: 0.0) + 5)) },
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                    BuilderStepper(
                                                        value = item.setTimeSeconds?.toString() ?: "",
                                                        placeholder = "تایم ست",
                                                        onMinus = {
                                                            val t = item.setTimeSeconds ?: return@BuilderStepper
                                                            updateItem(item.copy(setTimeSeconds = if (t <= 60) null else t - 60))
                                                        },
                                                        onPlus = { updateItem(item.copy(setTimeSeconds = (item.setTimeSeconds ?: 0) + 60)) },
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    ItemDeleteCircleButton(
                                        onClick = {
                                            val newDays = draft.days.toMutableList()
                                            newDays[dayIndex] = day.copy(items = day.items.filterIndexed { i, _ -> i != itemIndex })
                                            training = draft.copy(days = newDays)
                                        },
                                        modifier = Modifier.align(Alignment.TopEnd).padding(top = 4.dp, end = 2.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // ---- بخش غذایی ----
        if (!corrective) {
            item {
                PetroCard {
                    dietError?.let { Text(it, color = PetroColors.Red, fontSize = 13.sp) }
                    val draft = diet
                    if (draft == null && dietError == null) {
                        Text("پیشنهاد غذایی در دسترس نیست", color = PetroColors.TextDim, fontSize = 13.sp)
                    } else if (draft != null) {
                        // سربرگ وب (.ba-suggest-head): عنوان پیش‌نویس + «پیشنهاد بعدی» و «اعمال» لیمویی
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TablerIcon("apple", tint = PetroColors.Text, size = 20.dp)
                            Text(draft.title, color = PetroColors.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        }
                        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LimeButton(
                                "پیشنهاد بعدی", icon = "refresh", modifier = Modifier.weight(1f),
                                onClick = { scope.launch { loadKind("diet") } },
                            )
                            if (dietApplied) {
                                SecondaryButton("اعمال شد", icon = "check", enabled = false, onClick = {}, modifier = Modifier.weight(1f))
                            } else {
                                LimeButton(
                                    if (applyingDiet) "در حال اعمال…" else "اعمال در برنامه تغذیه",
                                    icon = "download", modifier = Modifier.weight(1f), enabled = !applyingDiet,
                                    onClick = {
                                        applyingDiet = true
                                        scope.launch {
                                            vm.applyDiet(athleteId, draft)
                                                .onSuccess {
                                                    dietApplied = true
                                                    Toast.makeText(context, "برنامه‌ی غذایی اعمال شد", Toast.LENGTH_LONG).show()
                                                }
                                                .onFailure { error = it.message }
                                            applyingDiet = false
                                        }
                                    },
                                )
                            }
                        }
                        // حلقه‌های ماکرو عین macroBarHtml وب (مجموع = جمع مقادیر قلم‌ها)
                        val totals = DoubleArray(4)
                        for (meal in draft.meals) for (item in meal.items) {
                            totals[0] += item.calories
                            totals[1] += item.protein
                            totals[2] += item.carbs
                            totals[3] += item.fat
                        }
                        MacroBars(
                            totals,
                            listOf(draft.targetCalories, draft.targetProtein, draft.targetCarbs, draft.targetFat),
                            modifier = Modifier.padding(top = 10.dp),
                        )
                        for ((mealIndex, meal) in draft.meals.withIndex()) {
                            Column(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                                MealHeadBar {
                                    Text(meal.mealName, color = PetroColors.Text, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.weight(1f))
                                    MealKcalChip("${DietGauges.mealKcal(meal.items.map { it.calories })} kcal")
                                }
                                if (meal.items.isEmpty()) {
                                    Text("موردی برای این وعده پیدا نشد", color = PetroColors.TextMute, fontSize = 12.sp, modifier = Modifier.padding(6.dp, 2.dp))
                                }
                                for ((itemIndex, item) in meal.items.withIndex()) {
                                    fun updateItem(updated: SuggestDietItemDto) {
                                        val newMeals = draft.meals.toMutableList()
                                        val newItems = meal.items.toMutableList()
                                        newItems[itemIndex] = updated
                                        newMeals[mealIndex] = meal.copy(items = newItems)
                                        diet = draft.copy(meals = newMeals)
                                    }
                                    DietItemRow(
                                        name = item.foodName,
                                        amountG = item.amountG,
                                        macros = doubleArrayOf(item.calories, item.protein, item.carbs, item.fat),
                                        mode = DietItemRowMode.Suggest,
                                        onAmountChange = { newAmount ->
                                            val m = DietGauges.itemMacros(item.calPer100, item.proteinPer100, item.carbsPer100, item.fatPer100, newAmount)
                                            updateItem(item.copy(amountG = newAmount, calories = m[0], protein = m[1], carbs = m[2], fat = m[3]))
                                        },
                                        onDelete = {
                                            val newMeals = draft.meals.toMutableList()
                                            newMeals[mealIndex] = meal.copy(items = meal.items.filterIndexed { i, _ -> i != itemIndex })
                                            diet = draft.copy(meals = newMeals)
                                        },
                                    )
                                    if (itemIndex < meal.items.size - 1) HorizontalDivider(color = PetroColors.Border, thickness = 1.dp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    swapTarget?.let { (dayIndex, itemIndex, _) ->
        val draft = training ?: return@let
        ExercisePickerDialog(
            factory = factory,
            onDismiss = { swapTarget = null },
            onPick = { ex ->
                val newDays = draft.days.toMutableList()
                val day = draft.days[dayIndex]
                val old = day.items[itemIndex]
                val newItems = day.items.toMutableList()
                newItems[itemIndex] = old.copy(
                    exerciseId = ex.id,
                    name = ex.name,
                    nameFa = ex.nameFa,
                    images = ex.images,
                    equipmentFa = ex.equipmentFa,
                    primaryMusclesFa = ex.primaryMusclesFa,
                )
                newDays[dayIndex] = day.copy(items = newItems)
                training = draft.copy(days = newDays)
                swapTarget = null
            },
        )
    }
}
