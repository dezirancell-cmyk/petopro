package ir.petropro.app.ui.screens

import ir.petropro.app.ui.components.PageTitle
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.petropro.app.core.filterUsersForCheckin
import ir.petropro.app.core.fmtMembership
import ir.petropro.app.domain.RoleTabs
import ir.petropro.app.network.UserDto
import ir.petropro.app.ui.CoachCheckinViewModel
import ir.petropro.app.ui.SubscriptionViewModel
import ir.petropro.app.ui.ViewModelFactory
import ir.petropro.app.ui.components.MembershipHistoryDialog
import ir.petropro.app.ui.components.PetroCard
import ir.petropro.app.ui.components.PrimaryButton
import ir.petropro.app.ui.components.QuickCheckinConfirmDialog
import ir.petropro.app.ui.components.TablerIcon
import ir.petropro.app.ui.components.petroFieldColors
import ir.petropro.app.ui.theme.PetroColors

/**
 * «ثبت حضور» سریع مربی/مدیر — RENDERERS.checkin وب (app_js.js:3838):
 * جستجوی زنده (نام/نام کاربری) + فهرست ورزشکاران (GET /api/users، فیلتر ورزشکار و
 * ورزشکار پرو) با «username — N روز / N جلسه» + تاریخچه جلسات + «ثبت حضور».
 * ویرایش/حذف ردیف‌های تاریخچه فقط برای مدیر است (مثل وب که دکمه‌ها را فقط وقتی
 * STATE.user.role === 'admin' نشان می‌دهد).
 */
@Composable
fun CoachCheckinScreen(factory: ViewModelFactory, role: String? = null) {
    val vm: CoachCheckinViewModel = viewModel(factory = factory)
    val users by vm.users.collectAsStateWithLifecycle()
    val loading by vm.loading.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val notice by vm.notice.collectAsStateWithLifecycle()
    val subVm: SubscriptionViewModel = viewModel(factory = factory)
    val subNotice by subVm.notice.collectAsStateWithLifecycle()
    val subError by subVm.error.collectAsStateWithLifecycle()
    val history by subVm.history.collectAsStateWithLifecycle()
    val historyLoading by subVm.historyLoading.collectAsStateWithLifecycle()
    val historyUser by subVm.historyUser.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var query by remember { mutableStateOf("") }
    var checkinTarget by remember { mutableStateOf<UserDto?>(null) }
    var historyTarget by remember { mutableStateOf<UserDto?>(null) }

    val filtered = remember(users, query) { filterUsersForCheckin(users, query) }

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
                TablerIcon("door-enter", tint = PetroColors.Brand, size = 26.dp)
                PageTitle("door-enter", "ثبت حضور")
            }
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                colors = petroFieldColors(),
                placeholder = { Text("جستجوی نام یا نام کاربری...", color = PetroColors.TextDim) },
                leadingIcon = { TablerIcon("search", tint = PetroColors.TextDim, size = 20.dp) },
            )
        }
        if (loading && users.isEmpty()) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    CircularProgressIndicator(color = PetroColors.Brand)
                }
            }
        } else if (filtered.isEmpty()) {
            item {
                Column(
                    Modifier.fillMaxWidth().padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    TablerIcon("user-x", tint = PetroColors.TextDim, size = 32.dp)
                    Text("ورزشکاری یافت نشد", color = PetroColors.TextDim, fontSize = 14.sp)
                }
            }
        } else {
            items(filtered) { u ->
                PetroCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                u.fullName ?: u.username, color = PetroColors.Text,
                                fontSize = 16.sp, fontWeight = FontWeight.Bold,
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(u.username, color = PetroColors.TextDim, fontSize = 13.sp)
                                }
                                Text(" — ${fmtMembership(u)}", color = PetroColors.TextDim, fontSize = 13.sp)
                            }
                        }
                        IconButton(onClick = {
                            historyTarget = u
                            subVm.loadHistory(u.id, u)
                        }) {
                            TablerIcon("history", tint = PetroColors.TextDim, size = 22.dp)
                        }
                        PrimaryButton("ثبت حضور", onClick = { checkinTarget = u }, modifier = Modifier)
                    }
                }
            }
        }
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
    historyTarget?.let { u ->
        MembershipHistoryDialog(
            userName = u.fullName ?: u.username,
            membershipUser = historyUser ?: u,
            rows = history,
            loading = historyLoading,
            isAdmin = role == RoleTabs.ADMIN,
            canSelfCheckin = false,
            showBack = false,
            onSelfCheckinClick = {},
            onEditSave = { row, parts -> subVm.updateCheckin(row.id, parts) },
            onDelete = { row -> subVm.deleteCheckin(row.id) },
            onDismiss = {
                historyTarget = null
                if (subVm.consumeHistoryChanged()) vm.refresh()
            },
        )
    }
}
