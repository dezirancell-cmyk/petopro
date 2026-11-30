package ir.petropro.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.petropro.app.BuildConfig
import ir.petropro.app.core.AppContainer
import ir.petropro.app.core.Formatters
import ir.petropro.app.domain.RoleTabs
import ir.petropro.app.ui.DashboardViewModel
import ir.petropro.app.ui.Navigator
import ir.petropro.app.ui.Screen
import ir.petropro.app.ui.ViewModelFactory
import ir.petropro.app.ui.components.PetroCard
import ir.petropro.app.ui.components.Pill
import ir.petropro.app.ui.components.PrimaryButton
import ir.petropro.app.ui.components.SectionTitle
import ir.petropro.app.ui.components.TablerIcon
import ir.petropro.app.ui.theme.PetroColors
import kotlinx.coroutines.launch

private data class Tile(val key: String, val label: String, val icon: String)

/**
 * داشبورد هم‌شکل وب: کاشی‌های میان‌بر با آیکون لیمویی، کارت آمادگی امروز، آمار (برنامه‌ها، جلسه‌های انجام‌شده)،
 * کاشی «روز باقی‌مانده» (زرد) و اشتراک باشگاه. همه از داده‌ی محلی/کش‌شده است.
 */
@Composable
fun DashboardScreen(
    container: AppContainer, factory: ViewModelFactory, role: String?, navigator: Navigator,
    online: Boolean, syncing: Boolean, pending: Int, unread: Int,
) {
    val vm: DashboardViewModel = viewModel(factory = factory)
    val ui by vm.ui.collectAsStateWithLifecycle()
    val store = container.sessionStore
    val scope = rememberCoroutineScope()
    val athlete = RoleTabs.isAthleteRole(role)
    val tiles = RoleTabs.extras(role).map { Tile(it.key, it.label, it.icon) }.toMutableList()
    if (athlete && tiles.none { it.key == "injuries" }) tiles += Tile("injuries", "گزارش آسیب‌دیدگی", "bandage")
    val user = ui.user

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TablerIcon("layout-dashboard", tint = PetroColors.Brand, size = 26.dp)
                    Text("داشبورد", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = PetroColors.Text)
                }
                Pill("نسخه ${Formatters.fa(BuildConfig.VERSION_NAME)}", PetroColors.TextDim)
            }
        }
        item {
            Text("سلام، ${store.fullName ?: store.username.orEmpty()}", color = PetroColors.TextDim, fontSize = 14.sp)
        }
        // ردیف کاشی‌های میان‌بر (برنامه تمرینی / تغذیه)
        if (athlete || role == RoleTabs.COACH || role == RoleTabs.ADMIN) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    QuickTile("برنامه تمرینی", "barbell", Modifier.weight(1f)) { navigator.selectTab("myprogram") }
                    QuickTile("برنامه تغذیه", "apple", Modifier.weight(1f)) { navigator.selectTab("myprogram") }
                }
            }
        }
        if (athlete) {
            item {
                PetroCard(onClick = { navigator.selectTab("readiness") }) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TablerIcon("brain", tint = Color(0xFF9B7BFF), size = 30.dp)
                        Column(Modifier.weight(1f)) {
                            Text("آمادگیِ تمرینِ امروز", fontWeight = FontWeight.Bold, color = PetroColors.Text, fontSize = 16.sp)
                            Text(
                                if (ui.checkinToday) "چک‌این امروز ثبت شده" else "هنوز ثبت نشده — برای ثبت لمس کنید",
                                color = if (ui.checkinToday) PetroColors.Green else PetroColors.TextDim, fontSize = 13.sp,
                            )
                        }
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile(Formatters.fa(ui.programsCount.toString()), "برنامه من", "clipboard-list", PetroColors.Brand, Modifier.weight(1f))
                StatTile(ui.sessionsDone?.let { Formatters.fa(it.toString()) } ?: "—", "جلسه انجام‌شده", "checks", PetroColors.Lime, Modifier.weight(1f))
            }
        }
        val panelDays = user?.panelSubDaysRemaining
        val memDays = user?.membershipDaysRemaining
        val memSessions = user?.membershipSessions
        if (panelDays != null || memDays != null || memSessions != null) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (panelDays != null) {
                        Box(
                            Modifier.weight(1f).clip(RoundedCornerShape(14.dp))
                                .background(Brush.verticalGradient(listOf(Color(0xFFFFD96A), Color(0xFFE5A93A)))).padding(16.dp),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                TablerIcon("clock", tint = Color(0xFFB3261E), size = 24.dp)
                                Spacer(Modifier.height(18.dp))
                                Text(Formatters.fa(panelDays.toString()), fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                                Text("روز باقی‌مانده", color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp)
                            }
                        }
                    }
                    if (memDays != null || memSessions != null) {
                        PetroCard(Modifier.weight(1f)) {
                            TablerIcon("id-badge-2", tint = Color(0xFFFFB84D), size = 24.dp)
                            Text("اشتراک باشگاه", color = PetroColors.TextDim, fontSize = 13.sp)
                            if (memSessions != null) {
                                val total = user?.membershipSessionsTotal
                                Text(
                                    Formatters.fa(memSessions.toString()) + (if (total != null) " از ${Formatters.fa(total.toString())}" else "") + " جلسه",
                                    fontWeight = FontWeight.Bold, color = PetroColors.Text, fontSize = 15.sp,
                                )
                            }
                            if (memDays != null) Text(Formatters.fa(memDays.toString()) + " روز", fontWeight = FontWeight.Bold, color = PetroColors.Text, fontSize = 15.sp)
                        }
                    }
                }
            }
        }
        if (tiles.isNotEmpty()) {
            item { SectionTitle("بخش‌ها") }
            items(tiles.chunked(2)) { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    for (t in pair) {
                        QuickTile(t.label, t.icon, Modifier.weight(1f)) {
                            if (t.key == "ai_coach") navigator.push(Screen.AiCoach) else navigator.selectTab(t.key)
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        if (unread > 0) {
            item {
                PetroCard(onClick = { navigator.push(Screen.Notifications) }) {
                    Text("${Formatters.fa(unread.toString())} اعلان خوانده‌نشده دارید", color = PetroColors.Text, fontWeight = FontWeight.Bold)
                }
            }
        }
        item {
            PetroCard {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("وضعیت اتصال", color = PetroColors.TextDim, fontSize = 13.sp)
                    Pill(if (online) "آنلاین" else "آفلاین", if (online) PetroColors.Green else PetroColors.Brand2)
                }
                val last = store.lastSyncMillis
                Text(
                    if (last == 0L) "هنوز همگام‌سازی نشده" else "آخرین همگام‌سازی موفق: ${Formatters.jalaliDateTime(last)}",
                    color = PetroColors.TextDim, fontSize = 13.sp,
                )
                Text("در انتظار ارسال: ${Formatters.fa(pending.toString())} مورد", color = PetroColors.TextDim, fontSize = 13.sp)
                PrimaryButton(
                    if (syncing) "در حال همگام‌سازی…" else "همگام‌سازی اکنون",
                    onClick = { scope.launch { container.syncManager.syncAll() } },
                    enabled = !syncing, modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/** کاشی میان‌بر وب: آیکون لیمویی و برچسب */
@Composable
private fun QuickTile(label: String, icon: String, modifier: Modifier, onClick: () -> Unit) {
    PetroCard(modifier, onClick = onClick, padding = 14) {
        TablerIcon(icon, tint = PetroColors.Lime, size = 30.dp)
        Spacer(Modifier.height(6.dp))
        Text(label, color = PetroColors.Text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun StatTile(value: String, label: String, icon: String, tint: Color, modifier: Modifier) {
    PetroCard(modifier, padding = 14) {
        TablerIcon(icon, tint = tint, size = 24.dp)
        Spacer(Modifier.height(10.dp))
        Text(value, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = PetroColors.Text)
        Text(label, color = PetroColors.TextDim, fontSize = 13.sp)
    }
}
