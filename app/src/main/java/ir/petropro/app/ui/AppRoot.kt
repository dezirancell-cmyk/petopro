package ir.petropro.app.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.petropro.app.core.AppContainer
import ir.petropro.app.domain.RoleTabs
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.petropro.app.ui.components.AssetImage
import ir.petropro.app.ui.components.Banner
import ir.petropro.app.ui.components.TablerIcon
import ir.petropro.app.ui.screens.AiCoachScreen
import ir.petropro.app.ui.screens.AthletesScreen
import ir.petropro.app.ui.screens.BodyAnalysisScreen
import ir.petropro.app.ui.screens.CheckinScreen
import ir.petropro.app.ui.screens.CoachAssistantScreen
import ir.petropro.app.ui.screens.CoachCheckinScreen
import ir.petropro.app.ui.screens.DashboardScreen
import ir.petropro.app.ui.screens.InjuryDetailScreen
import ir.petropro.app.ui.screens.LibraryScreen
import ir.petropro.app.ui.screens.AdminSettingsScreen
import ir.petropro.app.ui.screens.AiAuditScreen
import ir.petropro.app.ui.screens.LearningScreen
import ir.petropro.app.ui.screens.LogoutDialog
import ir.petropro.app.ui.screens.MoreScreen
import ir.petropro.app.ui.screens.InjuryListScreen
import ir.petropro.app.ui.screens.MyProgramScreen
import ir.petropro.app.ui.screens.NotificationsScreen
import ir.petropro.app.ui.screens.NutritionScreen
import ir.petropro.app.ui.screens.ProgressScreen
import ir.petropro.app.ui.screens.ProgramsScreen
import ir.petropro.app.ui.screens.RecommendationsScreen
import ir.petropro.app.ui.screens.RequestScreen
import ir.petropro.app.ui.screens.SettingsScreen
import ir.petropro.app.ui.screens.UsersScreen
import ir.petropro.app.ui.screens.WeekEditorScreen
import ir.petropro.app.ui.screens.WorkoutScreen
import ir.petropro.app.ui.theme.PetroColors
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

private fun roleFa(role: String?) = when (role) {
    RoleTabs.ADMIN -> "مدیرکل"
    RoleTabs.SUB_ADMIN -> "مدیر"
    RoleTabs.COACH -> "مربی"
    RoleTabs.PRO_ATHLETE -> "ورزشکار پرو"
    else -> "ورزشکار"
}

@Composable
fun AppRoot(container: AppContainer, routeFlow: StateFlow<String?>, onRouteConsumed: () -> Unit) {
    val context = LocalContext.current
    val store = container.sessionStore
    val role = store.role
    val navigator = remember { Navigator("dashboard") }
    val factory = remember { ViewModelFactory(container) }
    val scope = rememberCoroutineScope()

    val route by routeFlow.collectAsState()
    LaunchedEffect(route) {
        route?.let {
            navigator.openRoute(it, role)
            onRouteConsumed()
        }
    }
    BackHandler(enabled = navigator.canPop) { navigator.pop() }

    val unread by container.notificationRepository.observeUnreadCount().collectAsStateWithLifecycle(initialValue = 0)
    val pending by container.database.outboxDao().observeUnsentCount().collectAsStateWithLifecycle(initialValue = 0)
    val expired by store.sessionExpired.collectAsStateWithLifecycle()
    val syncing by container.syncManager.running.collectAsStateWithLifecycle()
    val online by container.networkMonitor.isOnline.collectAsStateWithLifecycle()

    val screen = navigator.current
    val settingsVm: SettingsViewModel = viewModel(factory = factory)
    // نام و لوگوی باشگاه ناهمگام می‌رسند؛ با Flow خوانده می‌شوند تا هدر به‌محضِ رسیدن به‌روز شود.
    val logoUrl by store.logoUrlFlow.collectAsStateWithLifecycle()
    val gymName by store.gymNameFaFlow.collectAsStateWithLifecycle()
    var showLogout by remember { mutableStateOf(false) }
    var unsent by remember { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize().background(PetroColors.Bg).statusBarsPadding()) {
        TopBar(
            title = titleOf(screen, role),
            canBack = navigator.canPop,
            onBack = { navigator.pop() },
            syncing = syncing,
            unread = unread,
            roleLabel = roleFa(role),
            role = role,
            brandName = gymName ?: "پترو پرو",
            logoUrl = logoUrl,
            userName = store.fullName ?: store.username,
            onBell = { navigator.push(Screen.Notifications) },
            onSettings = { navigator.push(Screen.Settings) },
        )
        when {
            expired -> Banner(
                "نشست منقضی شده است — برای ورود مجدد لمس کنید (اطلاعات ثبت‌شده‌ی آفلاین حفظ می‌شود)", PetroColors.Red,
                onClick = {
                    context.startActivity(Intent(context, LoginActivity::class.java).putExtra(LoginActivity.EXTRA_REAUTH, true))
                },
            )
            pending > 0 -> Banner(
                "$pending مورد در انتظار ارسال به سرور" + if (online) " — برای ارسال لمس کنید" else " — پس از اتصال اینترنت ارسال می‌شود",
                PetroColors.Yellow,
                onClick = { scope.launch { container.syncManager.syncAll() } },
            )
            !online -> Banner("آفلاین هستید؛ اطلاعات ذخیره‌شده‌ی گوشی در دسترس است", PetroColors.Brand2)
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (screen) {
                is Screen.Tab -> when (screen.key) {
                    "dashboard" -> DashboardScreen(container, factory, role, navigator, online, syncing, pending, unread)
                    "more" -> MoreScreen(factory, role, navigator)
                    "myprogram" -> MyProgramScreen(factory, navigator, role)
                    "readiness" -> CheckinScreen(factory)
                    "progress" -> ProgressScreen(factory, role) { w, athleteId ->
                        navigator.push(Screen.WeekEditor(w.id, athleteId))
                    }
                    "recommendations" -> RecommendationsScreen(factory)
                    "ai_coach" -> AiCoachScreen(container, factory)
                    "injuries" -> InjuryListScreen(container, role) { navigator.push(Screen.InjuryDetail(it)) }
                    "library" -> LibraryScreen(factory, role)
                    "requests" -> RequestScreen(factory, navigator, role)
                    "athlete_analysis" -> BodyAnalysisScreen(factory, navigator, role, showAthletePicker = true)
                    "programs" -> ProgramsScreen(factory, role)
                    "nutrition" -> NutritionScreen(factory, role)
                    "athletes_progress" -> ProgressScreen(factory, role, showAthletePicker = true) { w, athleteId ->
                        navigator.push(Screen.WeekEditor(w.id, athleteId))
                    }
                    "athletes" -> AthletesScreen(factory, navigator, role)
                    "checkin" -> CoachCheckinScreen(factory, role)
                    "users" -> UsersScreen(factory, navigator, role)
                    "learning" -> LearningScreen(factory)
                    "ai_audit" -> AiAuditScreen(factory)
                    "ai_coach_assistant" -> CoachAssistantScreen(container, factory)
                    "settings" -> AdminSettingsScreen(factory)
                    else -> DashboardScreen(container, factory, role, navigator, online, syncing, pending, unread)
                }
                is Screen.Workout -> WorkoutScreen(container, screen.dayId, navigator)
                is Screen.WeekEditor -> WeekEditorScreen(container, screen.weekId, screen.athleteId, navigator)
                is Screen.InjuryList -> InjuryListScreen(container, role) { navigator.push(Screen.InjuryDetail(it)) }
                is Screen.InjuryDetail -> InjuryDetailScreen(container, screen.reportId, role)
                is Screen.AiCoach -> AiCoachScreen(container, factory)
                is Screen.Notifications -> NotificationsScreen(factory) { navigator.openRoute(it, role) }
                is Screen.Settings -> SettingsScreen(container, factory)
            }
            if (screen is Screen.Tab) {
                FloatingTabBar(
                    tabs = RoleTabs.core(role),
                    selected = screen.key,
                    onSelect = { navigator.selectTab(it) },
                    onExit = { scope.launch { unsent = settingsVm.unsentCount(); showLogout = true } },
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
        }
    }
    LogoutHost(showLogout, settingsVm, unsent) { showLogout = false }
}

@Composable
private fun LogoutHost(show: Boolean, vm: SettingsViewModel, unsent: Int, onDismiss: () -> Unit) {
    if (show) LogoutDialog(vm, unsent, onDismiss)
}

private fun titleOf(screen: Screen, role: String?): String = when (screen) {
    is Screen.Tab -> RoleTabs.find(role, screen.key)?.label ?: when (screen.key) {
        "injuries" -> "آسیب‌دیدگی"
        "requests" -> "درخواست برنامه"
        else -> "پترو پرو"
    }
    is Screen.Workout -> "تمرین"
    is Screen.WeekEditor -> "ویرایش هفته"
    is Screen.InjuryList -> "آسیب‌دیدگی"
    is Screen.InjuryDetail -> "گفتگوی گزارش"
    is Screen.AiCoach -> "AI Coach"
    is Screen.Notifications -> "اعلان‌ها"
    is Screen.Settings -> "تنظیمات برنامه"
}

/** معادل هدر وب: لوگو و نام باشگاه سمت راست؛ نام کاربر، زنگ اعلان، نقش کاربر و تنظیمات سمت چپ. در صفحه‌های داخلی: دکمه‌ی برگشت + عنوان. */
@Composable
private fun TopBar(
    title: String, canBack: Boolean, onBack: () -> Unit, syncing: Boolean, unread: Int,
    roleLabel: String, role: String?, brandName: String, logoUrl: String?, userName: String?, onBell: () -> Unit, onSettings: () -> Unit,
) {
    Surface(color = Color(0xD9141A2A), border = BorderStroke(1.dp, PetroColors.Border)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (canBack) {
                IconAction(onClick = onBack) { TablerIcon("arrow-right", fallback = "›") }
                Text(title, color = PetroColors.Text, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f).padding(horizontal = 6.dp))
            } else {
                AssetImage(
                    logoUrl,
                    Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(Color.White),
                    fallback = { Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) { TablerIcon("barbell", tint = PetroColors.OnLime, fallback = "P") } },
                    cornerRadiusDp = 10.dp,
                )
                Text(brandName, color = PetroColors.Text, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f).padding(horizontal = 8.dp))
            }
            if (syncing) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = PetroColors.Lime)
            IconAction(onClick = onBell) {
                Box {
                    TablerIcon("bell", fallback = "🔔")
                    if (unread > 0) Box(Modifier.align(Alignment.TopEnd).size(10.dp).clip(CircleShape).background(PetroColors.Red))
                }
            }
            if (!canBack) {
                // رنگ نشان نقش در وب: ورزشکار معمولی خاکستری، ورزشکار پرو سبز (تأیید با ورود زنده‌ی سینا).
                // نشان نقش وب: ورزشکار معمولی خاکستری، مدیر آبی (role-badge)، بقیه سبز.
                // [نسخه‌ی ۰٫۱۳٫۴۸] مدیرکل آبی، «مدیر» فیروزه‌ای (#22d3ee، role-badge.sub_admin وب).
                val badgeColor = when (role) {
                    RoleTabs.ATHLETE -> PetroColors.TextDim
                    RoleTabs.ADMIN -> PetroColors.Brand
                    RoleTabs.SUB_ADMIN -> Color(0xFF22D3EE)
                    else -> PetroColors.Green
                }
                Box(
                    Modifier.clip(RoundedCornerShape(99.dp)).background(badgeColor.copy(alpha = 0.18f)).padding(horizontal = 12.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center,
                ) { Text(roleLabel, color = badgeColor, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
            }
            IconAction(onClick = onSettings) { TablerIcon("settings", fallback = "⚙") }
            // نام کاربر مثل هدر وب (در سمت چپ، پیش از بقیه)؛ فقط در صفحه‌ی اصلی.
            if (!canBack && !userName.isNullOrBlank()) {
                Text(userName, color = PetroColors.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun IconAction(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) { content() }
}

/** معادل .tabbar وب: منوی شناور پایین؛ تب فعال لیمویی و در انتها «خروج» قرمز */
@Composable
private fun FloatingTabBar(
    tabs: List<ir.petropro.app.domain.TabDef>, selected: String, onSelect: (String) -> Unit, onExit: () -> Unit, modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.navigationBarsPadding().padding(bottom = 16.dp, start = 12.dp, end = 12.dp),
        shape = RoundedCornerShape(24.dp),
        color = PetroColors.TabBar,
        border = BorderStroke(1.dp, PetroColors.Border),
        shadowElevation = 12.dp,
    ) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            for (t in tabs) {
                val active = t.key == selected
                val tint = if (active) PetroColors.Lime else PetroColors.TextDim
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(14.dp))
                        .background(if (active) PetroColors.Lime.copy(alpha = 0.14f) else Color.Transparent)
                        .clickable { onSelect(t.key) }
                        .padding(horizontal = 4.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    TablerIcon(t.icon, tint = tint, size = 22.dp)
                    Text(t.label, color = tint, fontSize = 11.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal, maxLines = 1)
                }
            }
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).clickable(onClick = onExit).padding(horizontal = 4.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                TablerIcon("logout", tint = PetroColors.Red, size = 22.dp, fallback = "⎋")
                Text("خروج", color = PetroColors.Red, fontSize = 11.sp, maxLines = 1)
            }
        }
    }
}
