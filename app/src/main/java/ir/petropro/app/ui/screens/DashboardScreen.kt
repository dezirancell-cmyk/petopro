package ir.petropro.app.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import ir.petropro.app.ui.components.HBar
import ir.petropro.app.ui.components.LimeButton
import ir.petropro.app.ui.components.PetroCard
import ir.petropro.app.ui.components.Pill
import ir.petropro.app.ui.components.PrimaryButton
import ir.petropro.app.ui.components.SectionTitle
import ir.petropro.app.ui.components.TablerIcon
import ir.petropro.app.ui.theme.PetroColors
import kotlinx.coroutines.launch

private data class Tile(val key: String, val label: String, val icon: String)

/** رنگ hex سرور (مثل #ffc107 نمره‌ی آمادگی) → Color؛ نامعتبر = null */
private fun parseHex(hex: String?): Color? {
    if (hex.isNullOrBlank()) return null
    return try {
        Color(android.graphics.Color.parseColor(hex.trim()))
    } catch (e: IllegalArgumentException) {
        null
    }
}

/**
 * داشبورد هم‌شکل وب: آمار از GET /api/dashboard (کش آفلاین) — مدیر ۶ کاشی، مربی ۳ کاشی،
 * ورزشکار کاشی‌های خودش؛ نمره‌ی آمادگی امروز با باند و رنگ سرور؛ گیج نیم‌دایره‌ای اشتراک باشگاه؛
 * کاشی «آنالیز بدن» با شمارنده؛ دکمه‌های AI فقط وقتی ai_coach_enabled است.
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
    if (!ui.aiCoachEnabled) tiles.removeAll { it.key == "ai_coach" }
    if (athlete && tiles.none { it.key == "injuries" }) tiles += Tile("injuries", "گزارش آسیب‌دیدگی", "bandage")
    val user = ui.user
    val stats = ui.stats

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
                Pill("نسخه ${BuildConfig.VERSION_NAME}", PetroColors.TextDim)
            }
        }
        item {
            Text("سلام، ${store.fullName ?: store.username.orEmpty()}", color = PetroColors.TextDim, fontSize = 14.sp)
        }
        // نوار «اشتراک پنل» مربی بالای داشبورد (مثل وب)
        if (role == RoleTabs.COACH && user?.panelSubDaysRemaining != null) {
            val rem = user.panelSubDaysRemaining!!
            val total = user.panelSubDays
            item {
                PetroCard {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("اشتراک پنل", color = PetroColors.Text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(
                            "$rem روز باقی‌مانده",
                            color = if (rem <= 3) PetroColors.Yellow else PetroColors.TextDim, fontWeight = FontWeight.Bold, fontSize = 13.sp,
                        )
                    }
                    if (total != null && total > 0) HBar(rem.toFloat() / total, color = PetroColors.Yellow)
                }
            }
        }
        // ردیف کاشی‌های میان‌بر (برنامه تمرینی / تغذیه) — هر کدام زیرتب خودش را باز می‌کند
        if (athlete || role == RoleTabs.COACH || role == RoleTabs.ADMIN) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    QuickTile("برنامه تمرینی", "barbell", Modifier.weight(1f)) { navigator.selectTab("myprogram", "training") }
                    QuickTile("برنامه تغذیه", "apple", Modifier.weight(1f)) { navigator.selectTab("myprogram", "diet") }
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
                            val readiness = ui.readiness
                            if (readiness != null) {
                                val bandColor = parseHex(readiness.color) ?: PetroColors.Yellow
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        "${readiness.score} از ۱۰۰",
                                        color = bandColor, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold,
                                    )
                                    readiness.bandLabel?.let { Pill(it, bandColor) }
                                }
                            } else {
                                Text(
                                    if (ui.checkinToday) "چک‌این امروز ثبت شده" else "هنوز ثبت نشده — برای ثبت لمس کنید",
                                    color = if (ui.checkinToday) PetroColors.Green else PetroColors.TextDim, fontSize = 13.sp,
                                )
                            }
                        }
                    }
                }
            }
            if (user?.selfCheckinAllowed == true) {
                item {
                    LimeButton("ثبت حضور", modifier = Modifier.fillMaxWidth(), onClick = { navigator.selectTab("readiness") })
                }
            }
            // کاشی «آنالیز بدن» با شمارنده (مثل موزاییک وب)
            item {
                PetroCard(onClick = { navigator.selectTab("myprogram", "bodyanalysis") }) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TablerIcon("scan", tint = PetroColors.Brand, size = 30.dp)
                        Column(Modifier.weight(1f)) {
                            Text("آنالیز بدن", fontWeight = FontWeight.Bold, color = PetroColors.Text, fontSize = 16.sp)
                            Text(
                                stats?.bodyAnalysesCount?.let { "$it آنالیز ثبت‌شده" } ?: "مشاهده‌ی آنالیز بدن و ثبت جدید",
                                color = PetroColors.TextDim, fontSize = 13.sp,
                            )
                        }
                    }
                }
            }
        }
        // کاشی‌های آمار نقش‌محور از /api/dashboard
        when (role) {
            RoleTabs.ADMIN -> {
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatTile(stats?.athletes, "ورزشکار", "users", PetroColors.Brand, Modifier.weight(1f))
                        StatTile(stats?.programs, "برنامه تمرینی", "clipboard-list", PetroColors.Lime, Modifier.weight(1f))
                    }
                }
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatTile(stats?.exercises, "حرکت در کتابخانه", "barbell", PetroColors.Brand2, Modifier.weight(1f))
                        StatTile(stats?.coaches, "مربی", "user", PetroColors.Yellow, Modifier.weight(1f))
                    }
                }
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatTile(stats?.pendingRequests, "درخواست بررسی‌نشده", "inbox", PetroColors.Red, Modifier.weight(1f)) { navigator.selectTab("requests") }
                        StatTile(stats?.pendingInjuries, "گزارش آسیب بررسی‌نشده", "bandage", PetroColors.Red, Modifier.weight(1f)) { navigator.selectTab("injuries") }
                    }
                }
            }
            RoleTabs.COACH -> {
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatTile(stats?.athletes, "ورزشکار من", "users", PetroColors.Brand, Modifier.weight(1f))
                        StatTile(stats?.programs, "برنامه فعال", "clipboard-list", PetroColors.Lime, Modifier.weight(1f))
                        StatTile(stats?.pendingInjuries, "آسیب بررسی‌نشده", "bandage", PetroColors.Red, Modifier.weight(1f)) { navigator.selectTab("injuries") }
                    }
                }
            }
            else -> {
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatTile(stats?.programs ?: ui.programsCount, "برنامه من", "clipboard-list", PetroColors.Brand, Modifier.weight(1f))
                        StatTile(stats?.sessionsDone ?: ui.sessionsDone, "جلسه انجام‌شده", "checks", PetroColors.Lime, Modifier.weight(1f))
                    }
                }
            }
        }
        val panelDays = user?.panelSubDaysRemaining
        val panelTotal = user?.panelSubDays
        val memDays = stats?.membershipDaysRemaining ?: user?.membershipDaysRemaining
        val memDaysTotal = stats?.membershipDays ?: user?.membershipDays
        val memSessions = stats?.membershipSessions ?: user?.membershipSessions
        val memSessionsTotal = stats?.membershipSessionsTotal ?: user?.membershipSessionsTotal
        if (athlete && (panelDays != null || panelTotal != null || memDays != null || memSessions != null)) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (panelDays != null || panelTotal != null) {
                        val remaining = panelDays
                        Box(
                            Modifier.weight(1f).clip(RoundedCornerShape(14.dp))
                                .background(Brush.verticalGradient(listOf(Color(0xFFFFD96A), Color(0xFFE5A93A)))).padding(16.dp),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                TablerIcon("clock", tint = Color(0xFFB3261E), size = 24.dp)
                                Spacer(Modifier.height(18.dp))
                                Text(
                                    remaining?.toString() ?: "∞",
                                    fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, color = Color.White,
                                )
                                Text(
                                    if (remaining == 0) "اشتراک پنل تمام شده" else "روز باقی‌مانده‌ی اشتراک پنل",
                                    color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp,
                                )
                            }
                        }
                    }
                    if (memDays != null || memSessions != null) {
                        PetroCard(Modifier.weight(1f)) {
                            TablerIcon("id-badge-2", tint = Color(0xFFFFB84D), size = 24.dp)
                            Text("اشتراک باشگاه", color = PetroColors.TextDim, fontSize = 13.sp)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                if (memDays != null && memDaysTotal != null && memDaysTotal > 0) {
                                    SemiGauge(memDays, memDaysTotal, "روز", PetroColors.Brand)
                                } else if (memDays != null) {
                                    Text(memDays.toString() + " روز", fontWeight = FontWeight.Bold, color = PetroColors.Text, fontSize = 15.sp)
                                }
                                if (memSessions != null && memSessionsTotal != null && memSessionsTotal > 0) {
                                    SemiGauge(memSessions, memSessionsTotal, "جلسه", PetroColors.Lime)
                                } else if (memSessions != null) {
                                    Text(memSessions.toString() + " جلسه", fontWeight = FontWeight.Bold, color = PetroColors.Text, fontSize = 15.sp)
                                }
                            }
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

/** گیج نیم‌دایره‌ای ۱۸۰ درجه‌ی وب (اشتراک باشگاه: روز/جلسه‌ی باقی‌مانده از کل) */
@Composable
private fun SemiGauge(value: Int, max: Int, label: String, color: Color) {
    val frac = if (max > 0) (value.toFloat() / max).coerceIn(0f, 1f) else 0f
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Canvas(Modifier.size(84.dp, 48.dp)) {
            val stroke = 8.dp.toPx()
            val diameter = size.width - stroke
            val topLeft = Offset(stroke / 2, size.height - diameter / 2 - stroke / 2)
            val arcSize = Size(diameter, diameter)
            drawArc(Color(0xFF2A3550), 180f, 180f, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            if (frac > 0f) drawArc(color, 180f, 180f * frac, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        Text("$value از $max", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PetroColors.Text)
        Text(label, fontSize = 11.sp, color = PetroColors.TextDim)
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
private fun StatTile(value: Int?, label: String, icon: String, tint: Color, modifier: Modifier, onClick: (() -> Unit)? = null) {
    PetroCard(modifier, onClick = onClick, padding = 14) {
        TablerIcon(icon, tint = tint, size = 24.dp)
        Spacer(Modifier.height(10.dp))
        Text(value?.toString() ?: "—", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = PetroColors.Text)
        Text(label, color = PetroColors.TextDim, fontSize = 13.sp)
    }
}
