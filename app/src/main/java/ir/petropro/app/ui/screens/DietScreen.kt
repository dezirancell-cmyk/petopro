package ir.petropro.app.ui.screens

import ir.petropro.app.ui.theme.PetroSpace
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.petropro.app.core.DIET_GOALS
import ir.petropro.app.core.Formatters
import ir.petropro.app.domain.RoleTabs
import ir.petropro.app.network.DietPlanDto
import ir.petropro.app.ui.DietBuilderViewModel
import ir.petropro.app.ui.DietViewModel
import ir.petropro.app.ui.ViewModelFactory
import ir.petropro.app.ui.components.DietItemRow
import ir.petropro.app.ui.components.DietItemRowMode
import ir.petropro.app.ui.components.EmptyState
import ir.petropro.app.ui.components.LimeButton
import ir.petropro.app.ui.components.MacroBars
import ir.petropro.app.ui.components.MealHeadBar
import ir.petropro.app.ui.components.PetroCard
import ir.petropro.app.ui.components.Pill
import ir.petropro.app.ui.components.PrimaryButton
import ir.petropro.app.ui.components.SecondaryButton
import ir.petropro.app.ui.theme.PetroColors
import kotlinx.coroutines.launch

/** برنامه‌ی غذایی من — همان دکمه‌های وب («ایجاد برنامه‌ی جدید»، «ویرایش»، «ویرایش هدف»، «کپی»، «حذف») */
@Composable
fun DietScreen(factory: ViewModelFactory, role: String? = null) {
    val vm: DietViewModel = viewModel(factory = factory)
    val dietVm: DietBuilderViewModel = viewModel(factory = factory)
    val ui by vm.ui.collectAsStateWithLifecycle()
    var selected by remember { mutableIntStateOf(0) }
    val plan: DietPlanDto? = ui.plans.getOrNull(selected.coerceIn(0, (ui.plans.size - 1).coerceAtLeast(0)))
    var showBuilder by remember { mutableStateOf(false) }
    var builderExisting by remember { mutableStateOf<DietPlanDto?>(null) }
    var confirmDelete by remember { mutableStateOf<DietPlanDto?>(null) }
    var creating by remember { mutableStateOf(false) }
    var dietError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    if (showBuilder) {
        DietBuilderScreen(
            factory, factory.appContainer.sessionStore.ownerUserId, null,
            existing = builderExisting, selfMode = true, role = role,
            onDone = { showBuilder = false; builderExisting = null },
            onCancel = { showBuilder = false; builderExisting = null },
        )
        return
    }

    /** «ایجاد برنامه‌ی جدید» وب: اگر برنامه‌ی فعالی هست اول کپیِ خالی از اهداف آن می‌گیرد */
    fun createNew() {
        val active = ui.plans.firstOrNull { it.active } ?: ui.plans.firstOrNull()
        if (active == null) {
            builderExisting = null
            showBuilder = true
            return
        }
        if (creating) return
        creating = true
        dietError = null
        scope.launch {
            val r = dietVm.duplicate(active.id, "برنامه جدید", copyMeals = false)
            creating = false
            r.onSuccess { builderExisting = it; showBuilder = true }
            r.onFailure { dietError = it.message ?: "ایجاد برنامه‌ی جدید انجام نشد" }
        }
    }

    fun copyPlan(p: DietPlanDto) {
        if (creating) return
        creating = true
        dietError = null
        scope.launch {
            val r = dietVm.duplicate(p.id, null, copyMeals = true)
            creating = false
            r.onSuccess { builderExisting = it; showBuilder = true }
            r.onFailure { dietError = it.message ?: "کپی برنامه انجام نشد" }
        }
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(PetroSpace.PageSide, PetroSpace.PageTop, PetroSpace.PageSide, 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (plan == null) {
            item {
                EmptyState(
                    if (ui.loaded) "برنامه‌ی غذایی برای شما ثبت نشده است."
                    else "هنوز برنامه‌ی غذایی دریافت نشده است. پس از اتصال به اینترنت همگام‌سازی کنید."
                )
            }
            item {
                LimeButton(
                    if (creating) "در حال آماده‌سازی…" else "ایجاد برنامه‌ی جدید",
                    enabled = !creating, modifier = Modifier.fillMaxWidth(), onClick = { createNew() },
                )
                dietError?.let { Text(it, color = PetroColors.Red, fontSize = 13.sp) }
            }
            return@LazyColumn
        }
        if (ui.plans.size > 1) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ui.plans.forEachIndexed { i, p ->
                        val label = p.title.take(14)
                        if (i == selected) PrimaryButton(label, onClick = { selected = i }, modifier = Modifier.weight(1f))
                        else SecondaryButton(label, onClick = { selected = i }, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LimeButton(
                    if (creating) "در حال آماده‌سازی…" else "ایجاد برنامه‌ی جدید",
                    enabled = !creating, modifier = Modifier.weight(1f), onClick = { createNew() },
                )
                SecondaryButton("ویرایش برنامه", modifier = Modifier.weight(1f), onClick = { builderExisting = plan; showBuilder = true })
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (role == RoleTabs.PRO_ATHLETE) {
                    SecondaryButton("ویرایش هدف", modifier = Modifier.weight(1f), onClick = { builderExisting = plan; showBuilder = true })
                }
                SecondaryButton("کپی", modifier = Modifier.weight(1f), onClick = { copyPlan(plan) })
                if (plan.createdByRole == "athlete") {
                    SecondaryButton("حذف", modifier = Modifier.weight(1f), onClick = { confirmDelete = plan })
                }
            }
            dietError?.let { Text(it, color = PetroColors.Red, fontSize = 13.sp) }
        }
        item {
            // کارت برنامه عین myDietPlanHtml وب: سربرگ (عنوان + برچسب‌ها) + یادداشت + حلقه‌های ماکرو + وعده‌ها
            PetroCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(plan.title, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = PetroColors.Brand, modifier = Modifier.weight(1f))
                    if (plan.active) Pill("فعال", PetroColors.Green)
                }
                Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (!plan.goal.isNullOrBlank()) {
                        Pill(DIET_GOALS.firstOrNull { it.first == plan.goal }?.second ?: plan.goal, PetroColors.Brand)
                    }
                    if (plan.createdByRole == "athlete") Pill("ساخته‌ی خودم", PetroColors.TextDim)
                    if (plan.sourcePlanId != null) Pill("هدف مشترک با برنامه‌ی اصلی", PetroColors.TextDim)
                }
                if (!plan.notes.isNullOrBlank()) Text(plan.notes, color = PetroColors.TextDim, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
                MacroBars(
                    doubleArrayOf(plan.totals.calories, plan.totals.protein, plan.totals.carbs, plan.totals.fat),
                    listOf(plan.targetCalories, plan.targetProtein, plan.targetCarbs, plan.targetFat),
                    modifier = Modifier.padding(top = 10.dp),
                )
                for (meal in plan.meals) {
                    Column(Modifier.fillMaxWidth().padding(top = 10.dp)) {
                        MealHeadBar {
                            Text(meal.mealName, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = PetroColors.Text, modifier = Modifier.weight(1f))
                            Text("${Math.round(meal.totals.calories)} kcal", color = PetroColors.TextDim, fontSize = 12.sp)
                        }
                        for ((itemIndex, it) in meal.items.withIndex()) {
                            DietItemRow(
                                name = it.foodName + if (!it.notes.isNullOrBlank()) " (${it.notes})" else "",
                                amountG = it.amountG,
                                macros = doubleArrayOf(it.calories, it.protein, it.carbs, it.fat),
                                mode = DietItemRowMode.View,
                            )
                            if (itemIndex < meal.items.size - 1) HorizontalDivider(color = PetroColors.Border, thickness = 1.dp)
                        }
                    }
                }
            }
        }
        ui.fetchedAt?.let {
            item { Text("آخرین به‌روزرسانی: ${Formatters.jalaliDateTime(it)}", color = PetroColors.TextMute, fontSize = 12.sp) }
        }
    }

    confirmDelete?.let { p ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            containerColor = PetroColors.Panel,
            title = { Text("حذف برنامه‌ی غذایی", color = PetroColors.Text) },
            text = { Text("برنامه‌ی «${p.title}» حذف شود؟", color = PetroColors.TextDim) },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        val err = dietVm.delete(p.id)
                        if (err != null) dietError = err
                        confirmDelete = null
                    }
                }) { Text("حذف", color = PetroColors.Red) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = null }) { Text("انصراف", color = PetroColors.TextDim) } },
        )
    }
}
