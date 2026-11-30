package ir.petropro.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.petropro.app.core.Formatters
import ir.petropro.app.network.DietMealDto
import ir.petropro.app.network.DietPlanDto
import ir.petropro.app.ui.DietViewModel
import ir.petropro.app.ui.ViewModelFactory
import ir.petropro.app.ui.components.EmptyState
import ir.petropro.app.ui.components.HBar
import ir.petropro.app.ui.components.PetroCard
import ir.petropro.app.ui.components.Pill
import ir.petropro.app.ui.components.PrimaryButton
import ir.petropro.app.ui.components.SecondaryButton
import ir.petropro.app.ui.theme.PetroColors

/** برنامه‌ی غذایی من (فقط خواندنی؛ از کش آفلاین) — داده‌ی /api/diet-plans */
@Composable
fun DietScreen(factory: ViewModelFactory) {
    val vm: DietViewModel = viewModel(factory = factory)
    val ui by vm.ui.collectAsStateWithLifecycle()
    var selected by remember { mutableIntStateOf(0) }
    val plan: DietPlanDto? = ui.plans.getOrNull(selected.coerceIn(0, (ui.plans.size - 1).coerceAtLeast(0)))

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (plan == null) {
            item {
                EmptyState(
                    if (ui.loaded) "برنامه‌ی غذایی برای شما ثبت نشده است."
                    else "هنوز برنامه‌ی غذایی دریافت نشده است. پس از اتصال به اینترنت همگام‌سازی کنید."
                )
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
            PetroCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(plan.title, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = PetroColors.Brand, modifier = Modifier.weight(1f))
                    if (plan.active) Pill("فعال", PetroColors.Green)
                }
                if (!plan.goal.isNullOrBlank()) Text("هدف: ${plan.goal}", color = PetroColors.Text, fontSize = 14.sp)
                if (!plan.notes.isNullOrBlank()) Text(plan.notes, color = PetroColors.TextDim, fontSize = 13.sp)
                Macro("کالری", plan.totals.calories, plan.targetCalories, " kcal")
                Macro("پروتئین", plan.totals.protein, plan.targetProtein, " g")
                Macro("کربوهیدرات", plan.totals.carbs, plan.targetCarbs, " g")
                Macro("چربی", plan.totals.fat, plan.targetFat, " g")
            }
        }
        items(plan.meals, key = { it.id }) { meal -> MealCard(meal) }
        ui.fetchedAt?.let {
            item { Text("آخرین به‌روزرسانی: ${Formatters.jalaliDateTime(it)}", color = PetroColors.TextMute, fontSize = 12.sp) }
        }
    }
}

@Composable
private fun Macro(label: String, total: Double, target: Double?, unit: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = PetroColors.TextDim, fontSize = 13.sp)
        val t = if (target != null && target > 0) " از ${Formatters.faNum(target)}" else ""
        Text("${Formatters.faNum(total)}$t$unit", color = PetroColors.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
    if (target != null && target > 0) HBar((total / target).toFloat(), color = if (total > target * 1.05) PetroColors.Red else PetroColors.Green)
}

@Composable
private fun MealCard(meal: DietMealDto) {
    PetroCard(padding = 14) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(meal.mealName, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = PetroColors.Text)
            Text("${Formatters.faNum(meal.totals.calories)} kcal", color = PetroColors.Brand, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
        for (it in meal.items) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    it.foodName + if (!it.notes.isNullOrBlank()) " (${it.notes})" else "",
                    color = PetroColors.Text, fontSize = 14.sp, modifier = Modifier.weight(1f),
                )
                Text("${Formatters.faNum(it.amountG)} g", color = PetroColors.TextDim, fontSize = 13.sp)
            }
            Text(
                "کالری ${Formatters.faNum(it.calories)} • پروتئین ${Formatters.faNum(it.protein, 1)} • کربو ${Formatters.faNum(it.carbs, 1)} • چربی ${Formatters.faNum(it.fat, 1)}",
                color = PetroColors.TextMute, fontSize = 11.sp,
            )
        }
        Text(
            "جمع وعده: پروتئین ${Formatters.faNum(meal.totals.protein, 1)} • کربو ${Formatters.faNum(meal.totals.carbs, 1)} • چربی ${Formatters.faNum(meal.totals.fat, 1)}",
            color = PetroColors.TextDim, fontSize = 12.sp,
        )
    }
}
