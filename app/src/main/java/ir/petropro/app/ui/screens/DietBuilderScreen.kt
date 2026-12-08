package ir.petropro.app.ui.screens

import ir.petropro.app.ui.theme.PetroSpace
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.petropro.app.core.DIET_ACTIVITY_LABELS
import ir.petropro.app.core.DIET_GOALS
import ir.petropro.app.core.DietGauges
import ir.petropro.app.core.Formatters
import ir.petropro.app.core.calcSuggestedTargets
import ir.petropro.app.core.dietRequestBanner
import ir.petropro.app.core.dietRequestTargets
import ir.petropro.app.network.DietRequestDto
import ir.petropro.app.network.DietItemSaveRequest
import ir.petropro.app.network.DietMealSaveRequest
import ir.petropro.app.network.DietPlanDto
import ir.petropro.app.network.DietPlanSaveRequest
import ir.petropro.app.network.FoodDto
import ir.petropro.app.ui.DietBuilderViewModel
import ir.petropro.app.ui.ViewModelFactory
import ir.petropro.app.ui.components.DietItemDeleteButton
import ir.petropro.app.ui.components.DietItemRow
import ir.petropro.app.ui.components.DietItemRowMode
import ir.petropro.app.ui.components.LimeButton
import ir.petropro.app.ui.components.MacroBars
import ir.petropro.app.ui.components.MealHeadBar
import ir.petropro.app.ui.components.SecondaryButton
import ir.petropro.app.ui.components.TablerIcon
import ir.petropro.app.ui.components.petroFieldColors
import ir.petropro.app.ui.theme.PetroColors
import kotlinx.coroutines.launch

private data class DietBuilderItemState(
    val foodId: Int,
    val foodName: String,
    val amountG: Double,
    val calPer100: Double,
    val proteinPer100: Double,
    val carbsPer100: Double,
    val fatPer100: Double,
    val defaultAmountG: Double,
) {
}

private data class DietBuilderMealState(
    val name: String,
    val items: List<DietBuilderItemState> = emptyList(),
)

/**
 * سازنده‌ی برنامه‌ی غذایی — عین فرم وب (openDietBuilder):
 * عنوان + هدف و اهداف ماکرو (فقط مربی/مدیر و ورزشکار پرو) + یادداشت (فقط مربی) +
 * وعده‌ها با جستجوی ماده‌ی غذایی از بانک کش‌شده، مقدار با گام ۵ گرم،
 * ماکروی زنده‌ی هر قلم و مجموع زنده در برابر هدف؛
 * قوانین ویرایش وب: ورزشکار روی برنامه‌ی مربی فقط عنوان را عوض می‌کند؛
 * وعده‌ها فقط وقتی قابل‌ویرایش‌اند که برنامه خودساخته باشد (created_by_role=athlete).
 */
@Composable
fun DietBuilderScreen(
    factory: ViewModelFactory,
    athleteId: Int,
    athleteName: String?,
    existing: DietPlanDto?,
    selfMode: Boolean,
    role: String?,
    requestId: Int? = null,
    /** درخواست غذایی که برنامه از روی آن ساخته می‌شود (openDietBuilder وب) */
    dietRequest: DietRequestDto? = null,
    onDone: () -> Unit,
    onCancel: () -> Unit,
) {
    val vm: DietBuilderViewModel = viewModel(factory = factory)
    val foods by vm.foods.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val canEditMeals = !selfMode || existing?.createdByRole == null || existing.createdByRole == "athlete"
    val canEditTargets = !selfMode || role == "pro_athlete"

    // اهدافِ خودکار از روی درخواست (autoCalcFromRequest وب، app_js.js:2934)
    val prefillTargets = remember(dietRequest) { dietRequest?.let { dietRequestTargets(it) } }
    val effectiveRequestId = requestId ?: dietRequest?.id
    var title by remember { mutableStateOf(existing?.title ?: dietRequest?.let { "برنامه غذایی ${it.athleteName ?: ""}" } ?: "") }
    var goal by remember { mutableStateOf(existing?.goal ?: dietRequest?.goal ?: "cut") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var targetCalories by remember { mutableStateOf(existing?.targetCalories?.let { Formatters.faNum(it) } ?: prefillTargets?.calories?.let { Formatters.faNum(it.toDouble()) } ?: "") }
    var targetProtein by remember { mutableStateOf(existing?.targetProtein?.let { Formatters.faNum(it) } ?: prefillTargets?.protein?.let { Formatters.faNum(it.toDouble()) } ?: "") }
    var targetCarbs by remember { mutableStateOf(existing?.targetCarbs?.let { Formatters.faNum(it) } ?: prefillTargets?.carbs?.let { Formatters.faNum(it.toDouble()) } ?: "") }
    var targetFat by remember { mutableStateOf(existing?.targetFat?.let { Formatters.faNum(it) } ?: prefillTargets?.fat?.let { Formatters.faNum(it.toDouble()) } ?: "") }
    val meals = remember {
        mutableStateListOf<DietBuilderMealState>().apply {
            if (existing != null) {
                addAll(existing.meals.map { meal ->
                    DietBuilderMealState(
                        name = meal.mealName,
                        items = meal.items.map { item ->
                            val k = if (item.amountG > 0) 100.0 / item.amountG else 0.0
                            DietBuilderItemState(
                                foodId = item.foodId ?: 0,
                                foodName = item.foodName,
                                amountG = item.amountG,
                                calPer100 = item.calories * k,
                                proteinPer100 = item.protein * k,
                                carbsPer100 = item.carbs * k,
                                fatPer100 = item.fat * k,
                                defaultAmountG = 100.0,
                            )
                        },
                    )
                })
            } else {
                add(DietBuilderMealState(name = "صبحانه"))
            }
        }
    }
    var showCalculator by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    fun updateMeal(index: Int, meal: DietBuilderMealState) {
        meals[index] = meal
    }

    // مجموع زنده عین updateLiveTotals وب: جمع خامِ per-100g × مقدار/۱۰۰ (بدون گرد کردن قلم‌ها)
    val totals = remember(meals.toList()) {
        val t = DoubleArray(4)
        for (meal in meals) for (item in meal.items) {
            val k = item.amountG / 100.0
            t[0] += item.calPer100 * k
            t[1] += item.proteinPer100 * k
            t[2] += item.carbsPer100 * k
            t[3] += item.fatPer100 * k
        }
        t
    }
    val targetCal = Formatters.normalizeDigits(targetCalories).toDoubleOrNull()
    val targetPro = Formatters.normalizeDigits(targetProtein).toDoubleOrNull()
    val targetCar = Formatters.normalizeDigits(targetCarbs).toDoubleOrNull()
    val targetF = Formatters.normalizeDigits(targetFat).toDoubleOrNull()

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(PetroSpace.PageSide, PetroSpace.PageTop, PetroSpace.PageSide, 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = onCancel) { Text("بازگشت", color = PetroColors.Brand) }
                Text(
                    if (existing == null) "برنامه‌ی غذایی جدید" else "ویرایش برنامه‌ی غذایی",
                    fontWeight = FontWeight.Bold, color = PetroColors.Text, fontSize = 17.sp,
                )
            }
            athleteName?.let { Text("ورزشکار: $it", color = PetroColors.TextDim, fontSize = 13.sp) }
            // بنر درخواست وب (renderDietBuilder در app_js.js:2973) + یادداشت محاسبه‌ی خودکار
            dietRequest?.let { req ->
                Text(dietRequestBanner(req), color = PetroColors.Text, fontSize = 13.sp)
                Text(
                    "این اعداد بر اساس مشخصات ارسالی محاسبه شده‌اند؛ در صورت نیاز می‌توانید ویرایش کنید.",
                    color = PetroColors.TextDim, fontSize = 12.sp,
                )
            }
            if (selfMode && !canEditMeals) {
                Text(
                    "این برنامه را مربی ساخته است؛ شما فقط می‌توانید عنوان آن را تغییر دهید.",
                    color = PetroColors.TextDim, fontSize = 13.sp,
                )
            }
        }
        item {
            OutlinedTextField(
                value = title, onValueChange = { title = it }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                label = { Text("عنوان برنامه") }, colors = petroFieldColors(),
            )
        }
        if (canEditTargets) {
            item {
                Text("هدف", color = PetroColors.Text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for ((key, label) in DIET_GOALS) {
                        if (key == goal) androidx.compose.material3.Button(
                            onClick = {}, modifier = Modifier.weight(1f),
                        ) { Text(label, fontSize = 12.sp) }
                        else SecondaryButton(label, onClick = { goal = key }, modifier = Modifier.weight(1f))
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TargetField("کالری", targetCalories, { targetCalories = it }, Modifier.weight(1f))
                    TargetField("پروتئین", targetProtein, { targetProtein = it }, Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TargetField("کربوهیدرات", targetCarbs, { targetCarbs = it }, Modifier.weight(1f))
                    TargetField("چربی", targetFat, { targetFat = it }, Modifier.weight(1f))
                }
                SecondaryButton("محاسبه‌ی خودکار اهداف", onClick = { showCalculator = true }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
            }
        }
        if (!selfMode) {
            item {
                OutlinedTextField(
                    value = notes, onValueChange = { if (it.length <= 500) notes = it }, modifier = Modifier.fillMaxWidth(),
                    label = { Text("یادداشت (اختیاری)") }, colors = petroFieldColors(), minLines = 2,
                )
            }
        }
        itemsIndexed(meals, key = { index, _ -> index }) { mealIndex, meal ->
            MealCard(
                meal = meal,
                foods = foods,
                canEdit = canEditMeals,
                onNameChange = { updateMeal(mealIndex, meal.copy(name = it)) },
                onDelete = { meals.removeAt(mealIndex) },
                onItemsChange = { updateMeal(mealIndex, meal.copy(items = it)) },
            )
        }
        if (canEditMeals) {
            item {
                SecondaryButton(
                    "+ افزودن وعده", onClick = { meals.add(DietBuilderMealState(name = "وعده ${meals.size + 1}")) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        // مجموع زنده عین وب (.diet-live-totals): بعد از وعده‌ها، با حلقه‌های ماکرو
        item {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp)).background(PetroColors.Panel2)
                    .border(1.dp, PetroColors.Border, RoundedCornerShape(9.dp)).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TablerIcon("chart-pie", tint = PetroColors.TextDim, size = 16.dp)
                    Text("مجموع برنامه", color = PetroColors.TextDim, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                }
                MacroBars(totals, listOf(targetCal, targetPro, targetCar, targetF))
            }
        }
        error?.let { item { Text(it, color = PetroColors.Red, fontSize = 13.sp) } }
        item {
            LimeButton(
                if (saving) "در حال ذخیره…" else "ذخیره برنامه‌ی غذایی",
                modifier = Modifier.fillMaxWidth(), enabled = !saving,
                onClick = {
                    if (title.isBlank()) {
                        error = "عنوان برنامه را وارد کنید"
                        return@LimeButton
                    }
                    if (canEditMeals && meals.isEmpty()) {
                        error = "حداقل یک وعده اضافه کنید"
                        return@LimeButton
                    }
                    error = null
                    saving = true
                    scope.launch {
                        val req = if (!selfMode) {
                            DietPlanSaveRequest(
                                athleteId = athleteId,
                                title = title.trim(),
                                goal = goal,
                                notes = notes.trim().ifEmpty { null },
                                targetCalories = targetCal,
                                targetProtein = targetPro,
                                targetCarbs = targetCar,
                                targetFat = targetF,
                                meals = meals.map { meal ->
                                    DietMealSaveRequest(
                                        mealName = meal.name.ifBlank { "وعده" },
                                        items = meal.items.map { DietItemSaveRequest(it.foodId, it.amountG) },
                                    )
                                },
                                requestId = effectiveRequestId,
                            )
                        } else {
                            DietPlanSaveRequest(
                                athleteId = if (existing == null) athleteId else null,
                                title = title.trim(),
                                goal = if (canEditTargets) goal else null,
                                targetCalories = if (canEditTargets) targetCal else null,
                                targetProtein = if (canEditTargets) targetPro else null,
                                targetCarbs = if (canEditTargets) targetCar else null,
                                targetFat = if (canEditTargets) targetF else null,
                                meals = if (canEditMeals) {
                                    meals.map { meal ->
                                        DietMealSaveRequest(
                                            mealName = meal.name.ifBlank { "وعده" },
                                            items = meal.items.map { DietItemSaveRequest(it.foodId, it.amountG) },
                                        )
                                    }
                                } else null,
                            )
                        }
                        val result = vm.save(existing?.id, req)
                        saving = false
                        result.onSuccess {
                            Toast.makeText(context, "برنامه‌ی غذایی ذخیره شد", Toast.LENGTH_LONG).show()
                            onDone()
                        }.onFailure {
                            error = it.message ?: "خطا در ذخیره‌سازی برنامه‌ی غذایی"
                        }
                    }
                },
            )
        }
    }

    if (showCalculator) {
        TargetCalculatorDialog(
            currentGoal = goal,
            onApply = { cal, pro, car, fat, newGoal ->
                targetCalories = cal.toString()
                targetProtein = pro.toString()
                targetCarbs = car.toString()
                targetFat = fat.toString()
                goal = newGoal
                showCalculator = false
            },
            onDismiss = { showCalculator = false },
        )
    }
}

@Composable
private fun TargetField(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = value, onValueChange = { onChange(Formatters.normalizeDigits(it)) }, singleLine = true,
        modifier = modifier, label = { Text(label) }, colors = petroFieldColors(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
    )
}

@Composable
private fun MealCard(
    meal: DietBuilderMealState,
    foods: List<FoodDto>,
    canEdit: Boolean,
    onNameChange: (String) -> Unit,
    onDelete: () -> Unit,
    onItemsChange: (List<DietBuilderItemState>) -> Unit,
) {
    var search by remember { mutableStateOf("") }
    val suggestions = remember(search, foods) {
        if (search.isBlank()) emptyList()
        else foods.filter { it.nameFa.contains(search, ignoreCase = true) }.take(8)
    }
    // یک وعده عین .day-block وب: سربرگ + جستجو + قلم‌ها (بدون کارت جدا)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        MealHeadBar {
            if (canEdit) {
                BasicTextField(
                    value = meal.name, onValueChange = onNameChange, singleLine = true,
                    textStyle = TextStyle(color = PetroColors.Text, fontSize = 14.sp, fontWeight = FontWeight.Bold),
                    modifier = Modifier.weight(1f),
                )
            } else {
                Text(meal.name, color = PetroColors.Text, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            }
            if (canEdit) DietItemDeleteButton(onDelete)
        }
        if (canEdit) {
            OutlinedTextField(
                value = search, onValueChange = { search = it }, singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("جستجوی ماده غذایی برای افزودن...") }, colors = petroFieldColors(),
            )
            if (suggestions.isNotEmpty()) {
                Column(
                    Modifier.fillMaxWidth()
                        .shadow(10.dp, RoundedCornerShape(10.dp))
                        .background(PetroColors.Panel2, RoundedCornerShape(10.dp))
                        .border(1.dp, PetroColors.Border, RoundedCornerShape(10.dp)),
                ) {
                    for (food in suggestions) {
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                onItemsChange(
                                    meal.items + DietBuilderItemState(
                                        foodId = food.id,
                                        foodName = food.nameFa,
                                        amountG = food.defaultAmountG,
                                        calPer100 = food.calories,
                                        proteinPer100 = food.protein,
                                        carbsPer100 = food.carbs,
                                        fatPer100 = food.fat,
                                        defaultAmountG = food.defaultAmountG,
                                    ),
                                )
                                search = ""
                            }.padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(food.nameFa, color = PetroColors.Text, fontSize = 13.sp)
                            Text(
                                "${Math.round(food.calories)} kcal/100g · پیش‌فرض ${Math.round(food.defaultAmountG)}g",
                                color = PetroColors.TextMute, fontSize = 11.5.sp,
                            )
                        }
                    }
                }
            }
        }
        if (meal.items.isEmpty()) {
            Text("هنوز غذایی اضافه نشده", color = PetroColors.TextMute, fontSize = 12.sp, modifier = Modifier.padding(6.dp, 2.dp))
        }
        for ((itemIndex, item) in meal.items.withIndex()) {
            val macros = DietGauges.itemMacros(item.calPer100, item.proteinPer100, item.carbsPer100, item.fatPer100, item.amountG)
            fun updateItem(updated: DietBuilderItemState) {
                onItemsChange(meal.items.toMutableList().also { it[itemIndex] = updated })
            }
            DietItemRow(
                name = item.foodName,
                amountG = item.amountG,
                macros = macros,
                mode = if (canEdit) DietItemRowMode.Builder else DietItemRowMode.View,
                unitG = DietGauges.unitG(item.defaultAmountG),
                onAmountChange = { updateItem(item.copy(amountG = it)) },
                onQtyChange = { newQty ->
                    updateItem(item.copy(amountG = DietGauges.amountForQty(newQty, DietGauges.unitG(item.defaultAmountG))))
                },
                onDelete = if (canEdit) ({ onItemsChange(meal.items.filterIndexed { i, _ -> i != itemIndex }) }) else null,
            )
            if (itemIndex < meal.items.size - 1) HorizontalDivider(color = PetroColors.Border, thickness = 1.dp)
        }
    }
}

/** ماشین‌حساب هدف وب (openTargetCalculator) — ورودی‌ها + پیش‌نمایش زنده + اعمال روی برنامه */
@Composable
private fun TargetCalculatorDialog(currentGoal: String, onApply: (Int, Int, Int, Int, String) -> Unit, onDismiss: () -> Unit) {
    var weight by remember { mutableStateOf("70") }
    var height by remember { mutableStateOf("170") }
    var age by remember { mutableStateOf("30") }
    var gender by remember { mutableStateOf("male") }
    var activity by remember { mutableStateOf(3) }
    var goal by remember { mutableStateOf(currentGoal) }
    var isAthlete by remember { mutableStateOf(false) }
    var hypothyroid by remember { mutableStateOf(false) }

    val w = Formatters.normalizeDigits(weight).toDoubleOrNull()
    val h = Formatters.normalizeDigits(height).toDoubleOrNull()
    val a = Formatters.normalizeDigits(age).toIntOrNull()
    val targets = if (w != null && h != null && a != null && w > 0 && h > 0 && a > 0) {
        calcSuggestedTargets(w, h, a, gender, activity, goal, isAthlete, hypothyroid)
    } else null

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PetroColors.Panel,
        title = { Text("محاسبه‌ی اهداف غذایی", color = PetroColors.Text) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TargetField("وزن (kg)", weight, { weight = it }, Modifier.weight(1f))
                    TargetField("قد (cm)", height, { height = it }, Modifier.weight(1f))
                    TargetField("سن", age, { age = it }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for ((key, label) in listOf("male" to "مرد", "female" to "زن")) {
                        if (key == gender) androidx.compose.material3.Button(onClick = {}) { Text(label) }
                        else SecondaryButton(label, onClick = { gender = key })
                    }
                }
                Text("سطح فعالیت", color = PetroColors.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (i in 1..5) {
                        Text(
                            DIET_ACTIVITY_LABELS[i - 1],
                            color = if (i == activity) PetroColors.Brand else PetroColors.TextDim, fontSize = 13.sp,
                            modifier = Modifier.clickable { activity = i },
                        )
                    }
                }
                Text("هدف", color = PetroColors.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for ((key, label) in DIET_GOALS) {
                        if (key == goal) androidx.compose.material3.Button(onClick = {}) { Text(label, fontSize = 12.sp) }
                        else SecondaryButton(label, onClick = { goal = key })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(
                        if (isAthlete) "☑ ورزشکار هستم" else "☐ ورزشکار هستم",
                        color = PetroColors.Text, fontSize = 13.sp,
                        modifier = Modifier.clickable { isAthlete = !isAthlete },
                    )
                    Text(
                        if (hypothyroid) "☑ کم‌کاری تیروئید" else "☐ کم‌کاری تیروئید",
                        color = PetroColors.Text, fontSize = 13.sp,
                        modifier = Modifier.clickable { hypothyroid = !hypothyroid },
                    )
                }
                if (targets != null) {
                    Text(
                        "BMR ${Formatters.fa(targets.bmr.toString())} • TDEE ${Formatters.fa(targets.tdee.toString())}\n" +
                            "کالری ${Formatters.fa(targets.calories.toString())} • پروتئین ${Formatters.fa(targets.protein.toString())}g • " +
                            "کربوهیدرات ${Formatters.fa(targets.carbs.toString())}g • چربی ${Formatters.fa(targets.fat.toString())}g",
                        color = PetroColors.Brand, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                    )
                } else {
                    Text("وزن، قد و سن معتبر وارد کنید", color = PetroColors.TextDim, fontSize = 13.sp)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = targets != null,
                onClick = {
                    targets?.let { onApply(it.calories, it.protein, it.carbs, it.fat, goal) }
                },
            ) { Text("اعمال روی برنامه", color = PetroColors.Brand) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف", color = PetroColors.TextDim) } },
    )
}
