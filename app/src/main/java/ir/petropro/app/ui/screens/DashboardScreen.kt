package ir.petropro.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.petropro.app.BuildConfig
import ir.petropro.app.R
import ir.petropro.app.core.AppContainer
import ir.petropro.app.core.Formatters
import ir.petropro.app.core.PanelFillVariant
import ir.petropro.app.core.adminDashboardTiles
import ir.petropro.app.core.adminStatCards
import ir.petropro.app.core.coachDashboardTiles
import ir.petropro.app.core.coachStatCards
import ir.petropro.app.core.membershipGauge
import ir.petropro.app.core.panelSubFill
import ir.petropro.app.core.readinessDashSub
import ir.petropro.app.domain.RoleTabs
import ir.petropro.app.network.ReadinessDto
import ir.petropro.app.ui.DashboardViewModel
import ir.petropro.app.ui.Navigator
import ir.petropro.app.ui.Screen
import ir.petropro.app.ui.SubscriptionViewModel
import ir.petropro.app.ui.ViewModelFactory
import ir.petropro.app.ui.components.HBar
import ir.petropro.app.ui.components.MembershipHistoryDialog
import ir.petropro.app.ui.components.PanelPlansDialog
import ir.petropro.app.ui.components.PetroCard
import ir.petropro.app.ui.components.Pill
import ir.petropro.app.ui.components.PrimaryButton
import ir.petropro.app.ui.components.QuickCheckinConfirmDialog
import ir.petropro.app.ui.components.TablerIcon
import ir.petropro.app.ui.theme.PetroColors
import kotlinx.coroutines.launch

private data class Tile(val key: String, val label: String, val icon: String)

private val mosaicShape = RoundedCornerShape(14.dp)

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
 * داشبورد هم‌شکل وب (RENDERERS.dashboard + ‎.stats-grid):
 * - ورزشکار: موزاییک ۴ ستونی وب (آمادگی ۲×۱، آنالیز بدن ۲×۲ با تصویر، برنامه من ۱×۲،
 *   اشتراک پنل ۱×۲ با گیج پرشونده، اشتراک باشگاه ۲×۲ با دو رینگ، جلسه انجام‌شده ۲×۱)؛
 *   دکمه‌های میان‌بر سه‌تایی (تمرینی/تغذیه/روزانه) و دکمه‌های اضافی بالای گرید مثل وب.
 * - مربی: بنر «اشتراک پنل» (وقتی تنظیم شده) + ردیف دکمه‌های اضافی مربی
 *   (extraBtnsHtml وب: ترتیب EXTRA_TAB_KEYS + «آنالیز بدن» در انتها) +
 *   میان‌برهای سه‌تایی + ۳ کارت آماری (ورزشکار من / برنامه فعال /
 *   گزارش آسیب بررسی‌نشده) از GET /api/dashboard.
 * - مدیر: ردیف دکمه‌های اضافی مدیر (extraBtnsHtml وب: ترتیب EXTRA_TAB_KEYS +
 *   «آنالیز بدن» بعد از «ثبت حضور») + میان‌برهای سه‌تایی + ۶ کارت آماری
 *   (stats-grid وب: «ورزشکار» بلوک بلند ۲×۲، بقیه افقی، آخری تمام‌عرض)
 *   از GET /api/dashboard.
 * آمار از GET /api/dashboard (کش آفلاین)؛ نمره‌ی آمادگی با /api/checkin/today زنده گرفته می‌شود.
 */
@Composable
fun DashboardScreen(
    container: AppContainer, factory: ViewModelFactory, role: String?, navigator: Navigator,
    online: Boolean, syncing: Boolean, pending: Int, unread: Int,
) {
    val vm: DashboardViewModel = viewModel(factory = factory)
    val ui by vm.ui.collectAsStateWithLifecycle()
    val subVm: SubscriptionViewModel = viewModel(factory = factory)
    val subNotice by subVm.notice.collectAsStateWithLifecycle()
    val subError by subVm.error.collectAsStateWithLifecycle()
    val history by subVm.history.collectAsStateWithLifecycle()
    val historyLoading by subVm.historyLoading.collectAsStateWithLifecycle()
    val historyUser by subVm.historyUser.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val store = container.sessionStore
    val scope = rememberCoroutineScope()
    val athlete = RoleTabs.isAthleteRole(role)
    val tiles = RoleTabs.extras(role).map { Tile(it.key, it.label, it.icon) }.toMutableList()
    if (!ui.aiCoachEnabled) tiles.removeAll { it.key == "ai_coach" }
    if (athlete && tiles.none { it.key == "injuries" }) tiles += Tile("injuries", "گزارش آسیب‌دیدگی", "bandage")
    // دکمه‌های اضافی بالای داشبورد در وب (extraBtnsHtml)؛ «گزارش آسیب‌دیدگی» کاشی داشبورد وب
    // نیست (ورودش از دکمه‌ی روی کارت حرکت در «برنامه من» است).
    val athleteExtras = if (athlete) tiles.filter { it.key != "injuries" } else emptyList()
    val user = ui.user
    val stats = ui.stats
    var showPanelPlans by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }
    var confirmSelfCheckin by remember { mutableStateOf(false) }

    LaunchedEffect(subNotice) {
        subNotice?.let { Toast.makeText(context, it, Toast.LENGTH_SHORT).show(); subVm.consumeNotice() }
    }
    LaunchedEffect(subError) {
        subError?.let { Toast.makeText(context, it, Toast.LENGTH_LONG).show(); subVm.consumeError() }
    }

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
        // نوار «اشتراک پنل» مربی بالای داشبورد (مثل وب: data-stat-action="panel-plans" دارد)
        if (role == RoleTabs.COACH && user?.panelSubDaysRemaining != null) {
            val rem = user.panelSubDaysRemaining!!
            val total = user.panelSubDays
            item {
                PetroCard(onClick = { showPanelPlans = true }) {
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
        // دکمه‌های اضافی (مثلاً AI Coach) بالای گرید، مثل وب
        if (athlete && athleteExtras.isNotEmpty()) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (t in athleteExtras) {
                        QuickTile(t.label, t.icon, Modifier.weight(1f)) {
                            if (t.key == "ai_coach") navigator.push(Screen.AiCoach) else navigator.selectTab(t.key)
                        }
                    }
                    repeat((3 - athleteExtras.size).coerceAtLeast(0)) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        // ردیف دکمه‌های اضافی مربی/مدیر (extraBtnsHtml وب؛ dash-quicklinks با گرید خودکار
        // minmax(96px,1fr) — در اندروید ردیف‌های ۳تایی): ترتیب EXTRA_TAB_KEYS نقش +
        // «آنالیز بدن» بعد از «ثبت حضور». بالای میان‌برها، مثل وب.
        val roleTiles = when (role) {
            RoleTabs.COACH -> coachDashboardTiles(ui.aiCoachEnabled)
            RoleTabs.ADMIN -> adminDashboardTiles(ui.aiCoachEnabled)
            else -> emptyList()
        }
        if (roleTiles.isNotEmpty()) {
            items(roleTiles.chunked(3)) { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (t in row) {
                        QuickTile(t.label, t.icon, Modifier.weight(1f)) {
                            if (t.isSubtab) navigator.selectTab("myprogram", "bodyanalysis")
                            else navigator.selectTab(t.key)
                        }
                    }
                    repeat((3 - row.size).coerceAtLeast(0)) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        // ردیف کاشی‌های میان‌بر (برنامه تمرینی / تغذیه / روزانه) — هر کدام زیرتب خودش را باز می‌کند
        if (athlete || role == RoleTabs.COACH || role == RoleTabs.ADMIN) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickTile("برنامه تمرینی", "barbell", Modifier.weight(1f)) { navigator.selectTab("myprogram", "training") }
                    QuickTile("برنامه تغذیه", "apple", Modifier.weight(1f)) { navigator.selectTab("myprogram", "diet") }
                    QuickTile("برنامه روزانه", "calendar-time", Modifier.weight(1f)) { navigator.selectTab("myprogram", "planning") }
                }
            }
        }
        // دکمه‌ی «ثبت حضور» ورزشکار — در وب هم یک دکمه‌ی میان‌بر جدا در همین ردیف است
        if (athlete && user?.selfCheckinAllowed == true) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickTile("ثبت حضور", "door-enter", Modifier.weight(1f)) { navigator.selectTab("readiness") }
                    Spacer(Modifier.weight(1f))
                    Spacer(Modifier.weight(1f))
                }
            }
        }
        if (athlete) {
            item {
                val panelDays = user?.panelSubDaysRemaining
                val panelTotal = user?.panelSubDays
                val memDays = stats?.membershipDaysRemaining ?: user?.membershipDaysRemaining
                val memDaysTotal = stats?.membershipDays ?: user?.membershipDays
                val memSessions = stats?.membershipSessions ?: user?.membershipSessions
                val memSessionsTotal = stats?.membershipSessionsTotal ?: user?.membershipSessionsTotal
                // موزاییک وب (.stats-grid، گرید ltr با ۴ ستون): در RTL، ستون راست فیزیکی
                // (آنالیز بدن + اشتراک باشگاه) اول می‌آید، ستون چپ فیزیکی دوم.
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        BodyAnalysisTile(Modifier.fillMaxWidth(), stats?.bodyAnalysesCount) {
                            navigator.selectTab("myprogram", "bodyanalysis")
                        }
                        MembershipTile(Modifier.fillMaxWidth(), memDays, memDaysTotal, memSessions, memSessionsTotal) {
                            val u = user ?: return@MembershipTile
                            subVm.loadHistory(u.id, u)
                            showHistory = true
                        }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ReadinessTile(Modifier.fillMaxWidth(), ui.readiness) { navigator.selectTab("readiness") }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PanelSubTile(Modifier.weight(1f), panelDays, panelTotal) { showPanelPlans = true }
                            ProgramsTile(Modifier.weight(1f), stats?.programs ?: ui.programsCount)
                        }
                        SessionsTile(Modifier.fillMaxWidth(), stats?.sessionsDone ?: ui.sessionsDone)
                    }
                }
            }
        } else {
            // کاشی‌های آمار نقش‌محور از /api/dashboard (مدیر/مربی)
            when (role) {
                RoleTabs.ADMIN -> {
                    // کارت‌های آماری مدیر (stats-grid وب، app_js.js:2028 — گرید ۴ستونی):
                    // «ورزشکار» بلوک بلند ۲×۲ + «برنامه تمرینی»/«حرکت در کتابخانه» افقی
                    // در ستون راست + «مربی»/«درخواست بررسی‌نشده» در ردیف سوم +
                    // «گزارش آسیب بررسی‌نشده» افقی تمام‌عرض؛ داده از GET /api/dashboard.
                    val cards = adminStatCards(stats)
                    item {
                        Row(
                            Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            val block = cards[0]
                            StatTile(
                                block.value, block.label, block.icon, Color(block.colorHex),
                                Modifier.weight(1f).fillMaxHeight(),
                                iconSize = 32.dp, centerContent = true,
                            )
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                for (card in cards.subList(1, 3)) {
                                    StatTile(
                                        card.value, card.label, card.icon, Color(card.colorHex),
                                        Modifier.fillMaxWidth(), horizontal = true,
                                    )
                                }
                            }
                        }
                    }
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            for (card in cards.subList(3, 5)) {
                                StatTile(
                                    card.value, card.label, card.icon, Color(card.colorHex),
                                    Modifier.weight(1f), horizontal = true,
                                    onClick = card.navKey?.let { key -> { navigator.selectTab(key) } },
                                )
                            }
                        }
                    }
                    item {
                        val card = cards[5]
                        StatTile(
                            card.value, card.label, card.icon, Color(card.colorHex),
                            Modifier.fillMaxWidth(), horizontal = true,
                            onClick = card.navKey?.let { key -> { navigator.selectTab(key) } },
                        )
                    }
                }
                RoleTabs.COACH -> {
                    // کارت‌های آماری مربی (stats-grid وب، app_js.js:2037): «ورزشکار من»
                    // نارنجی #FB923C، «برنامه فعال» آبی #60A5FA، «گزارش آسیب بررسی‌نشده»
                    // قرمز #FF5C5C؛ داده از GET /api/dashboard.
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            for (card in coachStatCards(stats)) {
                                StatTile(
                                    card.value, card.label, card.icon, Color(card.colorHex),
                                    Modifier.weight(1f),
                                    onClick = card.navKey?.let { key -> { navigator.selectTab(key) } },
                                )
                            }
                        }
                    }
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
    if (showPanelPlans) {
        // کاشی «اشتراک پنل» در وب مودال «تمدید اشتراک پنل» را باز می‌کند (data-stat-action="panel-plans").
        PanelPlansDialog(meUser = user, role = role, vm = subVm, onDismiss = { showPanelPlans = false })
    }
    if (showHistory) {
        // کاشی «اشتراک باشگاه» در وب تاریخچه‌ی جلسات خودِ ورزشکار را باز می‌کند (data-stat-action="membership-history").
        MembershipHistoryDialog(
            userName = null,
            membershipUser = historyUser ?: user,
            rows = history,
            loading = historyLoading,
            isAdmin = false,
            canSelfCheckin = user?.selfCheckinAllowed == true,
            showBack = false,
            onSelfCheckinClick = { confirmSelfCheckin = true },
            onEditSave = { _, _ -> },
            onDelete = {},
            onDismiss = { showHistory = false },
        )
    }
    if (confirmSelfCheckin && user != null) {
        QuickCheckinConfirmDialog(
            user = user,
            onDismiss = { confirmSelfCheckin = false },
            onConfirm = {
                subVm.selfCheckin(user.id)
                confirmSelfCheckin = false
            },
        )
    }
}

/** کاشی پایه‌ی موزاییک: پس‌زمینه‌ی پنل، حاشیه و گوشه‌ی ۱۴ وب. */
@Composable
private fun MosaicCard(modifier: Modifier, onClick: (() -> Unit)? = null, content: @Composable BoxScope.() -> Unit) {
    val base = if (onClick != null) modifier.clip(mosaicShape).clickable(onClick = onClick) else modifier
    Surface(
        modifier = base, shape = mosaicShape, color = PetroColors.Panel,
        border = BorderStroke(1.dp, PetroColors.Border),
    ) {
        Box(Modifier.fillMaxSize().padding(13.dp), content = content)
    }
}

/** کاشی آمادگی (tile-h وب): نوار رنگی ۳px سمت راست + آیکن و متن؛ با ثبت، رنگ باند. */
@Composable
private fun ReadinessTile(modifier: Modifier, readiness: ReadinessDto?, onClick: () -> Unit) {
    val borderColor = parseHex(readiness?.color) ?: PetroColors.Brand
    Box(modifier.height(80.dp).clip(mosaicShape).clickable(onClick = onClick)) {
        Surface(
            shape = mosaicShape, color = PetroColors.Panel,
            border = BorderStroke(1.dp, PetroColors.Border), modifier = Modifier.fillMaxSize(),
        ) {
            Row(
                Modifier.fillMaxSize().padding(13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TablerIcon("brain", tint = Color(0xFF9B7BFF), size = 24.dp)
                Column(Modifier.weight(1f)) {
                    Text("آمادگیِ تمرینِ امروز", fontWeight = FontWeight.ExtraBold, color = PetroColors.Text, fontSize = 13.sp)
                    if (readiness != null) {
                        val bandColor = parseHex(readiness.color) ?: PetroColors.Yellow
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "${readiness.score}/100", color = bandColor,
                                fontSize = 11.5.sp, fontWeight = FontWeight.Bold,
                            )
                            readiness.bandLabel?.let { Text(" — $it", color = PetroColors.TextDim, fontSize = 11.5.sp) }
                        }
                    } else {
                        Text(readinessDashSub(null, null), color = PetroColors.TextDim, fontSize = 11.5.sp)
                    }
                }
            }
        }
        // border-right وب (در RTL سمت راست فیزیکی = Start)
        Box(Modifier.align(Alignment.CenterStart).width(3.dp).fillMaxHeight().background(borderColor))
    }
}

/** کاشی آنالیز بدن (tile-block وب): تصویر BA_TILE_ICON + آیکن اسکن + شمارنده. */
@Composable
private fun BodyAnalysisTile(modifier: Modifier, count: Int?, onClick: () -> Unit) {
    Box(modifier.height(168.dp).clip(mosaicShape).clickable(onClick = onClick)) {
        Surface(
            shape = mosaicShape, color = PetroColors.Panel,
            border = BorderStroke(1.dp, PetroColors.Border), modifier = Modifier.fillMaxSize(),
        ) {}
        Image(
            painter = painterResource(id = R.drawable.ba_tile),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            // object-position:left top وب (در RTL سمت چپ فیزیکی = End)
            alignment = Alignment.TopEnd,
            modifier = Modifier.fillMaxSize(),
        )
        Box(Modifier.fillMaxSize().padding(13.dp)) {
            TablerIcon("scan", tint = PetroColors.Green, size = 24.dp, modifier = Modifier.align(Alignment.TopStart))
            Column(Modifier.align(Alignment.BottomStart)) {
                Text(
                    (count ?: 0).toString(), fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold, color = PetroColors.Text,
                )
                Text("آنالیز بدن", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = PetroColors.Text)
            }
        }
    }
}

/** کاشی «برنامه من» (tile-v وب): آیکن بالا، عدد و برچسب پایین. */
@Composable
private fun ProgramsTile(modifier: Modifier, count: Int) {
    MosaicCard(modifier.height(168.dp)) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            TablerIcon("clipboard-list", tint = PetroColors.Brand, size = 24.dp)
            Column {
                Text(count.toString(), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = PetroColors.Text)
                Text("برنامه من", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = PetroColors.TextDim)
            }
        }
    }
}

/** کاشی «اشتراک پنل» (panelSubTileHtml وب): پرشدن از پایین + آیکن قرمز + عدد و برچسب. */
@Composable
private fun PanelSubTile(modifier: Modifier, remaining: Int?, total: Int?, onClick: () -> Unit) {
    val fill = panelSubFill(remaining, total)
    val brush = when (fill.variant) {
        PanelFillVariant.UNLIMITED -> Brush.verticalGradient(listOf(Color(0xFF8FE3AE), Color(0xFF2FAE64)))
        PanelFillVariant.EXPIRED -> Brush.verticalGradient(listOf(Color(0xFFFF9C8A), Color(0xFFE5483A)))
        PanelFillVariant.LOW -> Brush.verticalGradient(listOf(Color(0xFFFFB199), Color(0xFFE2543F)))
        PanelFillVariant.NORMAL -> Brush.verticalGradient(listOf(Color(0xFFFFD873), Color(0xFFE7A93B)))
    }
    val shadow = TextStyle(
        shadow = Shadow(color = Color.Black.copy(alpha = 0.45f), offset = Offset(0f, 1f), blurRadius = 4f),
    )
    Box(modifier.height(168.dp).clip(mosaicShape).clickable(onClick = onClick)) {
        Surface(
            shape = mosaicShape, color = PetroColors.Panel,
            border = BorderStroke(1.dp, PetroColors.Border), modifier = Modifier.fillMaxSize(),
        ) {}
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height((168f * fill.pct).dp).background(brush))
        Box(Modifier.fillMaxSize().padding(13.dp)) {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                // آیکن در وب همیشه قرمز است (نسخه‌ی ۴۸۰)
                TablerIcon("clock-hour-8", tint = PetroColors.Red, size = 24.dp)
                Column {
                    Text(
                        fill.numText, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold,
                        color = Color.White, style = shadow,
                    )
                    Text(
                        fill.label, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.9f), style = shadow,
                    )
                }
            }
        }
    }
}

/** کاشی «اشتراک باشگاه» (tile-block وب): دو رینگ روز/جلسه با مقدار داخل کمان + برچسب؛ در وب قابل‌کلیک است و تاریخچه‌ی جلسات را باز می‌کند. */
@Composable
private fun MembershipTile(
    modifier: Modifier, memDays: Int?, memDaysTotal: Int?, memSessions: Int?, memSessionsTotal: Int?,
    onClick: () -> Unit,
) {
    MosaicCard(modifier.height(168.dp), onClick = onClick) {
        TablerIcon("id-badge-2", tint = Color(0xFFFFB84D), size = 24.dp, modifier = Modifier.align(Alignment.TopStart))
        if (memDays != null || memSessions != null) {
            Row(
                Modifier.align(Alignment.Center).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RingGauge(Modifier.weight(1f), memDays, memDaysTotal, "روز", PetroColors.Brand)
                RingGauge(Modifier.weight(1f), memSessions, memSessionsTotal, "جلسه", PetroColors.Green)
            }
        }
        Text(
            "اشتراک باشگاه", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold,
            color = PetroColors.TextDim, modifier = Modifier.align(Alignment.BottomStart),
        )
    }
}

/** رینگ نیم‌دایره‌ای ۱۸۰ درجه‌ی وب (ringGauge180Svg): مقدار داخل کمان، برچسب زیر آن. */
@Composable
private fun RingGauge(modifier: Modifier, value: Int?, total: Int?, label: String, color: Color) {
    val datum = membershipGauge(value, total)
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().height(44.dp)) {
            Canvas(Modifier.fillMaxSize()) {
                val stroke = 7.dp.toPx()
                val w = size.width
                val r = minOf(w / 2f - stroke / 2f, size.height - stroke)
                val cx = w / 2f
                val cy = size.height - stroke / 2f
                val topLeft = Offset(cx - r, cy - r)
                val arcSize = Size(r * 2f, r * 2f)
                drawArc(Color(0xFF2A3550), 180f, 180f, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
                if (datum.pct > 0f) {
                    drawArc(color, 180f, 180f * datum.pct, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
                }
            }
            Text(
                datum.display, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold,
                color = PetroColors.Text, modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
        Text(label, fontSize = 11.sp, color = PetroColors.TextDim)
    }
}

/** کاشی «جلسه انجام‌شده» (tile-h وب): آیکن سمت راست، عدد و برچسب سمت چپ. */
@Composable
private fun SessionsTile(modifier: Modifier, count: Int?) {
    MosaicCard(modifier.height(80.dp)) {
        Row(
            Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            TablerIcon("checks", tint = PetroColors.Green, size = 24.dp)
            Column {
                Text(
                    (count ?: 0).toString(), fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold, color = PetroColors.Text,
                )
                Text("جلسه انجام‌شده", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = PetroColors.TextDim)
            }
        }
    }
}

/** کاشی میان‌بر وب: آیکون لیمویی و برچسب */
@Composable
private fun QuickTile(label: String, icon: String, modifier: Modifier, onClick: () -> Unit) {
    PetroCard(modifier, onClick = onClick, padding = 14) {
        TablerIcon(icon, tint = PetroColors.Lime, size = 26.dp)
        Spacer(Modifier.height(6.dp))
        Text(label, color = PetroColors.Text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun StatTile(
    value: Int?, label: String, icon: String, tint: Color, modifier: Modifier,
    onClick: (() -> Unit)? = null,
    horizontal: Boolean = false,
    centerContent: Boolean = false,
    iconSize: Dp = 24.dp,
) {
    // افقی = tile-h وب (آیکن + مقدار/برچسب کنار هم)؛ وسط‌چین = tile-block بلند وب.
    PetroCard(modifier, onClick = onClick, padding = 14, centerContent = centerContent) {
        if (horizontal) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TablerIcon(icon, tint = tint, size = iconSize)
                Column(horizontalAlignment = Alignment.End) {
                    Text(value?.toString() ?: "—", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = PetroColors.Text)
                    Text(label, color = PetroColors.TextDim, fontSize = 11.sp)
                }
            }
        } else {
            TablerIcon(icon, tint = tint, size = iconSize)
            Spacer(Modifier.height(10.dp))
            Text(value?.toString() ?: "—", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = PetroColors.Text)
            Text(label, color = PetroColors.TextDim, fontSize = 11.sp)
        }
    }
}
