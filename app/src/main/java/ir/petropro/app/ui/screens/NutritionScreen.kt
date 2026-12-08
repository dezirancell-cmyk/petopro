package ir.petropro.app.ui.screens

import ir.petropro.app.ui.theme.PetroSpace
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.petropro.app.core.DIET_GOALS
import ir.petropro.app.core.dietRequestMeta
import ir.petropro.app.network.DietPlanDto
import ir.petropro.app.network.DietRequestDto
import ir.petropro.app.network.UserDto
import ir.petropro.app.ui.AthletesViewModel
import ir.petropro.app.ui.DietBuilderViewModel
import ir.petropro.app.ui.DietRequestsViewModel
import ir.petropro.app.ui.ViewModelFactory
import ir.petropro.app.ui.components.AthletePicker
import ir.petropro.app.ui.components.EmptyState
import ir.petropro.app.ui.components.LimeButton
import ir.petropro.app.ui.components.MacroBars
import ir.petropro.app.ui.components.PetroCard
import ir.petropro.app.ui.components.Pill
import ir.petropro.app.ui.components.SecondaryButton
import ir.petropro.app.ui.theme.PetroColors
import kotlinx.coroutines.launch

/** «تغذیه ورزشکاران» (مربی/مدیر) — فهرست برنامه‌های غذایی ورزشکارِ انتخاب‌شده + ساخت/ویرایش/حذف */
@Composable
fun NutritionScreen(factory: ViewModelFactory, role: String? = null) {
    val athletesVm: AthletesViewModel = viewModel(factory = factory)
    val users by athletesVm.users.collectAsStateWithLifecycle()
    val dietVm: DietBuilderViewModel = viewModel(factory = factory)
    val dietRequestsVm: DietRequestsViewModel = viewModel(factory = factory)
    val dietRequests by dietRequestsVm.requests.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val myId = factory.appContainer.sessionStore.ownerUserId
    val scope = rememberCoroutineScope()

    var selectedAthlete by remember { mutableStateOf<UserDto?>(null) }
    var plans by remember { mutableStateOf<List<DietPlanDto>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var builderPlan by remember { mutableStateOf<DietPlanDto?>(null) }
    var showNewBuilder by remember { mutableStateOf(false) }
    var buildFromRequest by remember { mutableStateOf<DietRequestDto?>(null) }
    var deleteTarget by remember { mutableStateOf<DietPlanDto?>(null) }
    var showFoodBank by remember { mutableStateOf(false) }

    fun loadPlans() {
        val id = selectedAthlete?.id ?: return
        loading = true
        scope.launch {
            factory.appContainer.dietRepository.listPlans(id)
                .onSuccess { plans = it }
                .onFailure { error = it.message }
            loading = false
        }
    }

    LaunchedEffect(users) {
        if (selectedAthlete == null && users.isNotEmpty()) {
            selectedAthlete = users.firstOrNull { it.id == myId } ?: users.firstOrNull()
        }
    }
    LaunchedEffect(selectedAthlete) { loadPlans() }

    if (showNewBuilder || builderPlan != null || buildFromRequest != null) {
        DietBuilderScreen(
            factory = factory,
            athleteId = buildFromRequest?.athleteId ?: selectedAthlete?.id ?: myId,
            athleteName = buildFromRequest?.athleteName ?: selectedAthlete?.fullName ?: selectedAthlete?.username,
            existing = builderPlan,
            selfMode = false,
            role = role,
            dietRequest = buildFromRequest,
            onDone = { showNewBuilder = false; builderPlan = null; buildFromRequest = null; loadPlans() },
            onCancel = { showNewBuilder = false; builderPlan = null; buildFromRequest = null },
        )
        return
    }

    Column(Modifier.fillMaxSize().padding(PetroSpace.PageSide, PetroSpace.PageTop, PetroSpace.PageSide, 0.dp)) {
        AthletePicker(
            users = users, selectedId = selectedAthlete?.id, myId = myId,
            onSelect = { selectedAthlete = it },
        )
        // کارت درخواست‌های تعیین برنامه غذایی وب (بالای صفحه، فقط وقتی درخواستِ در انتظار هست)
        val pendingDietRequests = dietRequests.filter { it.status == "pending" }
        if (pendingDietRequests.isNotEmpty()) {
            PetroCard(Modifier.padding(top = 12.dp)) {
                Text(
                    "درخواست‌های تعیین برنامه غذایی (${pendingDietRequests.size})",
                    color = PetroColors.Text, fontWeight = FontWeight.Bold, fontSize = 15.sp,
                )
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 8.dp)) {
                    pendingDietRequests.forEach { r ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(r.athleteName ?: "", color = PetroColors.Text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(dietRequestMeta(r), color = PetroColors.TextDim, fontSize = 13.sp)
                            r.notes?.takeIf { it.isNotBlank() }?.let {
                                Text(it, color = PetroColors.TextDim, fontSize = 13.sp)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                SecondaryButton(
                                    "بررسی و ساخت برنامه", modifier = Modifier.weight(1f),
                                    onClick = {
                                        users.firstOrNull { it.id == r.athleteId }?.let { selectedAthlete = it }
                                        buildFromRequest = r
                                    },
                                )
                                TextButton(onClick = {
                                    dietRequestsVm.markReviewed(r.id) { ok ->
                                        if (ok) Toast.makeText(context, "درخواست بسته شد", Toast.LENGTH_SHORT).show()
                                    }
                                }) { Text("✕", color = PetroColors.TextDim, fontSize = 16.sp) }
                            }
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LimeButton(
                "+ برنامه‌ی غذایی جدید", enabled = selectedAthlete != null,
                onClick = { showNewBuilder = true }, modifier = Modifier.weight(1f),
            )
            SecondaryButton("بانک غذایی", icon = "apple", onClick = { showFoodBank = true })
            SecondaryButton("تازه‌سازی", onClick = { loadPlans() })
        }
        error?.let { Text(it, color = PetroColors.Red, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp)) }
        if (loading) {
            Text("در حال دریافت برنامه‌های غذایی…", color = PetroColors.TextDim, fontSize = 13.sp, modifier = Modifier.padding(top = 12.dp))
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(0.dp, 12.dp, 0.dp, 110.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!loading && plans.isEmpty()) {
                item { EmptyState("برای این ورزشکار برنامه‌ی غذایی ثبت نشده است.") }
            }
            items(plans, key = { it.id }) { plan ->
                // کارت برنامه‌ی غذایی وب (dietPlanCardHtml در app_js.js:2896): عنوان + برچسب هدف
                // + ۴ حلقه‌ی ماکرو (مقدار/هدف) + ویرایش/حذف؛ «فعال» و تعداد وعده را وب نشان نمی‌دهد
                PetroCard {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text(plan.title, color = PetroColors.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            plan.goal?.let { g ->
                                Pill(DIET_GOALS.firstOrNull { it.first == g }?.second ?: g, PetroColors.Green)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SecondaryButton("ویرایش", onClick = { builderPlan = plan })
                            TextButton(onClick = { deleteTarget = plan }) { Text("حذف", color = PetroColors.Red) }
                        }
                    }
                    MacroBars(
                        totals = doubleArrayOf(plan.totals.calories, plan.totals.protein, plan.totals.carbs, plan.totals.fat),
                        targets = listOf(plan.targetCalories, plan.targetProtein, plan.targetCarbs, plan.targetFat),
                        modifier = Modifier.padding(top = 10.dp),
                    )
                }
            }
        }
    }

    if (showFoodBank) {
        FoodBankDialog(dietVm = dietVm, onDismiss = { showFoodBank = false })
    }

    deleteTarget?.let { plan ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = PetroColors.Panel,
            title = { Text("حذف برنامه‌ی غذایی", color = PetroColors.Text) },
            text = { Text("برنامه‌ی «${plan.title}» حذف شود؟", color = PetroColors.TextDim) },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        dietVm.delete(plan.id)?.let { error = it } ?: loadPlans()
                    }
                    deleteTarget = null
                }) { Text("حذف", color = PetroColors.Red) }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("انصراف", color = PetroColors.TextDim) } },
        )
    }
}
