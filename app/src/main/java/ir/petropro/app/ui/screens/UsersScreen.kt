package ir.petropro.app.ui.screens

import ir.petropro.app.ui.components.PageTitle
import ir.petropro.app.ui.theme.PetroSpace
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.petropro.app.core.Formatters
import ir.petropro.app.core.fmtMembership
import ir.petropro.app.core.userRoleFilters
import ir.petropro.app.core.userRowActions
import ir.petropro.app.core.UserRowAction
import ir.petropro.app.domain.RoleTabs
import ir.petropro.app.network.UserDto
import ir.petropro.app.ui.AthletesViewModel
import ir.petropro.app.ui.Navigator
import ir.petropro.app.ui.SubscriptionViewModel
import ir.petropro.app.ui.UsersScreenViewModel
import ir.petropro.app.ui.ViewModelFactory
import ir.petropro.app.ui.components.MembershipHistoryDialog
import ir.petropro.app.ui.components.PanelPlansDialog
import ir.petropro.app.ui.components.PetroCard
import ir.petropro.app.ui.components.Pill
import ir.petropro.app.ui.components.PrimaryButton
import ir.petropro.app.ui.components.QuickCheckinConfirmDialog
import ir.petropro.app.ui.components.SelectField
import ir.petropro.app.ui.components.TablerIcon
import ir.petropro.app.ui.components.formatCheckinAt
import ir.petropro.app.ui.theme.PetroColors

/**
 * «مدیریت کاربران» (مدیر) — RENDERERS.users وب (app_js.js:3895):
 * فیلتر نقش (سمت سرور: GET /api/users?role=...)، دکمه‌ی «اشتراک‌های پنل» +
 * «کاربر جدید»، جدول کاربران با ستون‌های نام کاربری/نام/نقش/مربی/وضعیت/اشتراک
 * باشگاه/اشتراک پنل/دعوت‌شده توسط/تاریخ ثبت‌نام/تعداد دعوت‌کرده + دکمه‌های
 * ریموت/ویرایش/سوابق حضور/ثبت حضور/حذف (با قانون نقش وب). در وب جدول است؛
 * در اندروید کارت (عرض گوشی).
 * انحراف: «ابزار ریموت» در وب نشست مرورگر را به حساب کاربر عوض می‌کند؛ در موبایل
 * ورود با توکن انجام می‌شود و حساب بدون رمز عبور کاربر عوض نمی‌شود، پس دکمه‌اش
 * توضیح می‌دهد که ورود ریموت فقط از وب انجام می‌شود.
 */
@Composable
fun UsersScreen(factory: ViewModelFactory, navigator: Navigator, role: String?) {
    val vm: UsersScreenViewModel = viewModel(factory = factory)
    val athletesVm: AthletesViewModel = viewModel(factory = factory)
    val users by vm.users.collectAsStateWithLifecycle()
    val coaches by vm.coaches.collectAsStateWithLifecycle()
    val managers by vm.managers.collectAsStateWithLifecycle()
    val loading by vm.loading.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val notice by vm.notice.collectAsStateWithLifecycle()
    val meUser by vm.meUser.collectAsStateWithLifecycle()
    val subVm: SubscriptionViewModel = viewModel(factory = factory)
    val subNotice by subVm.notice.collectAsStateWithLifecycle()
    val subError by subVm.error.collectAsStateWithLifecycle()
    val historyRows by subVm.history.collectAsStateWithLifecycle()
    val historyLoading by subVm.historyLoading.collectAsStateWithLifecycle()
    val historyUser by subVm.historyUser.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var roleFilter by remember { mutableStateOf<String?>(null) }
    var deleteTarget by remember { mutableStateOf<UserDto?>(null) }
    var checkinTarget by remember { mutableStateOf<UserDto?>(null) }
    var userModal by remember { mutableStateOf<UserDto?>(null) }
    var showCreateUser by remember { mutableStateOf(false) }
    var showPanelInfo by remember { mutableStateOf(false) }
    var remoteTarget by remember { mutableStateOf<UserDto?>(null) }
    var historyTarget by remember { mutableStateOf<UserDto?>(null) }

    LaunchedEffect(notice) {
        notice?.let { Toast.makeText(context, it, Toast.LENGTH_SHORT).show(); vm.consumeNotice() }
    }
    LaunchedEffect(error) {
        error?.let { Toast.makeText(context, it, Toast.LENGTH_LONG).show(); vm.consumeError() }
    }
    LaunchedEffect(subNotice) {
        subNotice?.let { Toast.makeText(context, it, Toast.LENGTH_SHORT).show(); subVm.consumeNotice() }
    }
    LaunchedEffect(subError) {
        subError?.let { Toast.makeText(context, it, Toast.LENGTH_LONG).show(); subVm.consumeError() }
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(PetroSpace.PageSide, PetroSpace.PageTop, PetroSpace.PageSide, 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TablerIcon("users", tint = PetroColors.Brand, size = 26.dp)
                PageTitle("users", "کاربران")
            }
        }
        item {
            SelectField(
                label = "نقش",
                value = userRoleFilters.first { it.key == roleFilter }.label,
                options = userRoleFilters.map { (it.key ?: "") to it.label },
                onSelect = { key ->
                    roleFilter = key.ifEmpty { null }
                    vm.refresh(roleFilter)
                },
            )
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TextButton(onClick = { showPanelInfo = true }) {
                    TablerIcon("clock-hour-8", tint = PetroColors.TextDim, size = 18.dp)
                    Spacer(Modifier.size(4.dp))
                    Text("اشتراک‌های پنل", color = PetroColors.Text)
                }
                Spacer(Modifier.weight(1f))
                PrimaryButton("کاربر جدید", onClick = { showCreateUser = true }, modifier = Modifier)
            }
        }
        if (loading && users.isEmpty()) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    CircularProgressIndicator(color = PetroColors.Brand)
                }
            }
        } else if (users.isEmpty()) {
            item {
                Column(
                    Modifier.fillMaxWidth().padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    TablerIcon("users", tint = PetroColors.TextDim, size = 32.dp)
                    Text("کاربری یافت نشد", color = PetroColors.TextDim, fontSize = 14.sp)
                }
            }
        } else {
            items(users) { u ->
                UserCard(
                    user = u,
                    onRemote = { remoteTarget = u },
                    onEdit = { userModal = u },
                    onAttendance = {
                        athletesVm.progressAthleteId = u.id
                        navigator.selectTab("athletes_progress")
                    },
                    onCheckin = { checkinTarget = u },
                    onDelete = { deleteTarget = u },
                )
            }
        }
    }

    deleteTarget?.let { u ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = PetroColors.Panel,
            title = { Text("حذف کاربر", color = PetroColors.Text) },
            text = { Text("حذف این کاربر مطمئنید؟", color = PetroColors.TextDim) },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteUser(u.id)
                    deleteTarget = null
                }) { Text("حذف", color = PetroColors.Red) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("انصراف", color = PetroColors.TextDim) }
            },
        )
    }
    checkinTarget?.let { u ->
        QuickCheckinConfirmDialog(
            user = u,
            onDismiss = { checkinTarget = null },
            onConfirm = {
                vm.quickCheckin(u.id)
                checkinTarget = null
            },
        )
    }
    if (showCreateUser || userModal != null) {
        UserFormDialog(
            existing = userModal,
            // [نسخه‌ی ۰٫۱۳٫۴۸] تغییرِ نقش فقط با مدیرکل؛ مدیرِ مجموعه هم مثل مدیرکل
            // نامِ کاربری/مربی/اشتراکِ کاربرِ مجموعه‌ی خودش را تغییر می‌دهد (وبِ ۵۲۰).
            isAdmin = role == RoleTabs.ADMIN,
            canManageUsers = role == RoleTabs.ADMIN || role == RoleTabs.SUB_ADMIN,
            coaches = coaches,
            managers = managers,
            onHistoryClick = {
                userModal?.let {
                    historyTarget = it
                    subVm.loadHistory(it.id, it)
                }
            },
            onDismiss = { showCreateUser = false; userModal = null },
            onSave = { body ->
                vm.saveUser(userModal?.id, body)
                showCreateUser = false
                userModal = null
            },
        )
    }
    historyTarget?.let { u ->
        MembershipHistoryDialog(
            userName = u.fullName?.takeIf { it.isNotBlank() } ?: u.username,
            membershipUser = historyUser ?: u,
            rows = historyRows,
            loading = historyLoading,
            // [نسخه‌ی ۰٫۱۳٫۴۸] مدیرِ مجموعه هم مثل مدیرکل می‌تواند جلساتِ اشتباه را ویرایش/حذف کند (وبِ ۵۲۰).
            isAdmin = role == RoleTabs.ADMIN || role == RoleTabs.SUB_ADMIN,
            canSelfCheckin = false,
            showBack = true,
            onSelfCheckinClick = {},
            onEditSave = { row, parts -> subVm.updateCheckin(row.id, parts) },
            onDelete = { row -> subVm.deleteCheckin(row.id) },
            onDismiss = {
                historyTarget = null
                // وب با onChange فهرست کاربران را تازه می‌کند (جلسه‌ی باقی‌مانده عوض شده).
                if (subVm.consumeHistoryChanged()) vm.refresh()
            },
        )
    }
    remoteTarget?.let { u ->
        AlertDialog(
            onDismissRequest = { remoteTarget = null },
            containerColor = PetroColors.Panel,
            title = { Text("ابزار ریموت", color = PetroColors.Text) },
            text = {
                Text(
                    "ورود ریموت در وب، نشست مرورگر را به حساب «${u.fullName?.takeIf { it.isNotBlank() } ?: u.username}» عوض می‌کند (برای پشتیبانی). در موبایل ورود با توکن انجام می‌شود و حساب بدون رمز عبور کاربر عوض نمی‌شود؛ برای ورود ریموت از نسخه‌ی وب استفاده کنید.",
                    color = PetroColors.TextDim, fontSize = 13.sp,
                )
            },
            confirmButton = {
                TextButton(onClick = { remoteTarget = null }) { Text("بستن", color = PetroColors.Brand) }
            },
        )
    }
    if (showPanelInfo) {
        PanelPlansDialog(meUser = meUser, role = role, vm = subVm, onDismiss = { showPanelInfo = false })
    }
}

@Composable
private fun UserCard(
    user: UserDto,
    onRemote: () -> Unit,
    onEdit: () -> Unit,
    onAttendance: () -> Unit,
    onCheckin: () -> Unit,
    onDelete: () -> Unit,
) {
    val actions = userRowActions(user.role)
    val isAthleteRole = user.role == "athlete" || user.role == "pro_athlete"
    PetroCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    user.fullName?.takeIf { it.isNotBlank() } ?: user.username, color = PetroColors.Text,
                    fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f),
                )
                RoleBadge(user.role, user.roleFa ?: user.role)
                Pill(if (user.active) "فعال" else "غیرفعال", if (user.active) PetroColors.Green else PetroColors.Red)
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(user.username, color = PetroColors.TextDim, fontSize = 13.sp, textAlign = TextAlign.Start)
            }
            if (isAthleteRole) {
                InfoRow("مربی", user.coachName ?: "—")
                InfoRow("اشتراک باشگاه", fmtMembership(user))
            }
            if (user.role != "admin") {
                Text("اشتراک پنل", color = PetroColors.TextDim, fontSize = 12.sp)
                PanelSubCell(user)
            }
            InfoRow("دعوت شده توسط", user.invitedByName ?: "—")
            InfoRow(
                "تاریخ و ساعت ثبت‌نام",
                user.createdAt?.let { formatCheckinAt(it) } ?: "—",
            )
            InfoRow("تعداد دعوت کرده", Formatters.fa((user.invitedCount ?: 0).toString()))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (UserRowAction.REMOTE in actions) {
                    TextButton(onClick = onRemote) {
                        TablerIcon("device-desktop-share", tint = PetroColors.Text, size = 16.dp)
                        Spacer(Modifier.size(4.dp))
                        Text("ریموت", color = PetroColors.Text, fontSize = 12.sp)
                    }
                }
                TextButton(onClick = onEdit) {
                    TablerIcon("edit", tint = PetroColors.Text, size = 16.dp)
                    Spacer(Modifier.size(4.dp))
                    Text("ویرایش", color = PetroColors.Text, fontSize = 12.sp)
                }
                if (UserRowAction.ATTENDANCE in actions) {
                    TextButton(onClick = onAttendance) {
                        TablerIcon("calendar-stats", tint = PetroColors.Text, size = 16.dp)
                        Spacer(Modifier.size(4.dp))
                        Text("سوابق حضور", color = PetroColors.Text, fontSize = 12.sp)
                    }
                }
                if (UserRowAction.CHECKIN in actions) {
                    TextButton(onClick = onCheckin) {
                        TablerIcon("door-enter", tint = PetroColors.Text, size = 16.dp)
                        Spacer(Modifier.size(4.dp))
                        Text("ثبت حضور", color = PetroColors.Text, fontSize = 12.sp)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDelete) {
                    TablerIcon("trash", tint = PetroColors.Red, size = 16.dp)
                    Spacer(Modifier.size(4.dp))
                    Text("حذف", color = PetroColors.Red, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = PetroColors.TextDim, fontSize = 12.sp)
        Text(value, color = PetroColors.Text, fontSize = 13.sp)
    }
}

/** نشان نقش وب (.role-badge در css.css): مدیر آبی، مربی بنفش، ورزشکار سبز،
 *  ورزشکار پرو گرادیان زرد→سبز با متن تیره. */
@Composable
private fun RoleBadge(role: String, label: String) {
    if (role == "pro_athlete") {
        Box(
            Modifier.clip(RoundedCornerShape(99.dp))
                .background(Brush.horizontalGradient(listOf(PetroColors.Yellow, PetroColors.Green)))
                .padding(horizontal = 10.dp, vertical = 3.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(label, color = Color(0xFF1B2436), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    } else {
        val color = when (role) {
            "admin" -> PetroColors.Brand
            "sub_admin" -> Color(0xFF22D3EE)
            "coach" -> Color(0xFFA78BFA)
            else -> PetroColors.Green
        }
        Pill(label, color)
    }
}
