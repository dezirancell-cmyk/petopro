package ir.petropro.app.ui.screens

import ir.petropro.app.ui.components.PageTitle
import ir.petropro.app.ui.theme.PetroSpace
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.petropro.app.core.Formatters
import ir.petropro.app.core.PhoneFormat
import ir.petropro.app.core.defaultNewUserRole
import ir.petropro.app.core.userModalFields
import ir.petropro.app.network.CoachDto
import ir.petropro.app.network.UserDto
import ir.petropro.app.network.UserUpsertRequest
import ir.petropro.app.ui.AthletesScreenViewModel
import ir.petropro.app.ui.AthletesViewModel
import ir.petropro.app.ui.Navigator
import ir.petropro.app.ui.SubscriptionViewModel
import ir.petropro.app.ui.ViewModelFactory
import ir.petropro.app.ui.components.HBar
import ir.petropro.app.ui.components.PanelPlansDialog
import ir.petropro.app.ui.components.PetroCard
import ir.petropro.app.ui.components.Pill
import ir.petropro.app.ui.components.PrimaryButton
import ir.petropro.app.ui.components.QuickCheckinConfirmDialog
import ir.petropro.app.ui.components.SelectField
import ir.petropro.app.ui.components.TablerIcon
import ir.petropro.app.ui.components.petroFieldColors
import ir.petropro.app.ui.theme.PetroColors

/**
 * «ورزشکاران من» (مربی/مدیر) — RENDERERS.athletes وب (app_js.js:4782):
 * کارت لینک دعوت (GET /api/my-invite-link + «کپی»)، نوار ابزار («اشتراک‌های پنل» +
 * «ورزشکار جدید»)، جدول ورزشکاران (GET /api/users?role=athlete) با دکمه‌های برنامه /
 * ویرایش / ثبت حضور / حذف. در وب جدول است؛ در اندروید کارت (عرض گوشی).
 */
@Composable
fun AthletesScreen(factory: ViewModelFactory, navigator: Navigator, role: String?) {
    val vm: AthletesScreenViewModel = viewModel(factory = factory)
    val athletesVm: AthletesViewModel = viewModel(factory = factory)
    val users by vm.users.collectAsStateWithLifecycle()
    val invite by vm.invite.collectAsStateWithLifecycle()
    val loading by vm.loading.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val notice by vm.notice.collectAsStateWithLifecycle()
    val meUser by vm.meUser.collectAsStateWithLifecycle()
    val subVm: SubscriptionViewModel = viewModel(factory = factory)
    val subNotice by subVm.notice.collectAsStateWithLifecycle()
    val subError by subVm.error.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val serverUrl = factory.appContainer.sessionStore.serverUrl?.trimEnd('/') ?: "https://sport.f90.ir"

    var deleteTarget by remember { mutableStateOf<UserDto?>(null) }
    var checkinTarget by remember { mutableStateOf<UserDto?>(null) }
    var userModal by remember { mutableStateOf<UserDto?>(null) }
    var showCreateUser by remember { mutableStateOf(false) }
    var showPanelInfo by remember { mutableStateOf(false) }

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
                PageTitle("users", "ورزشکاران من")
            }
        }
        invite?.let { inv ->
            val url = serverUrl + (inv.path.orEmpty())
            item {
                PetroCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TablerIcon("link", tint = PetroColors.Brand, size = 22.dp)
                        Column(Modifier.weight(1f)) {
                            Text(
                                "لینک دعوت اختصاصی شما — ورزشکارانی که با این لینک ثبت‌نام کنند خودکار زیرمجموعه شما می‌شوند",
                                color = PetroColors.Text, fontSize = 13.sp,
                            )
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(url, color = PetroColors.TextDim, fontSize = 12.sp)
                            }
                            Text(
                                "${Formatters.fa(inv.invitedCount.toString())} ورزشکار دعوت‌شده",
                                color = PetroColors.TextDim, fontSize = 12.sp,
                            )
                        }
                        TextButton(onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("لینک دعوت", url))
                            Toast.makeText(context, "لینک کپی شد", Toast.LENGTH_SHORT).show()
                        }) { Text("کپی", color = PetroColors.Brand) }
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TextButton(onClick = { showPanelInfo = true }) {
                    TablerIcon("clock-hour-8", tint = PetroColors.TextDim, size = 18.dp)
                    Spacer(Modifier.size(4.dp))
                    Text("اشتراک‌های پنل", color = PetroColors.Text)
                }
                Spacer(Modifier.weight(1f))
                PrimaryButton("ورزشکار جدید", onClick = { showCreateUser = true }, modifier = Modifier)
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
                    TablerIcon("user", tint = PetroColors.TextDim, size = 32.dp)
                    Text("هنوز ورزشکاری اضافه نکرده‌اید", color = PetroColors.TextDim, fontSize = 14.sp)
                }
            }
        } else {
            items(users) { u ->
                AthleteCard(
                    user = u,
                    onPrograms = {
                        athletesVm.programsAthleteId = u.id
                        navigator.selectTab("programs")
                    },
                    onEdit = { userModal = u },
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
            title = { Text("حذف ورزشکار", color = PetroColors.Text) },
            text = { Text("حذف این ورزشکار مطمئنید؟", color = PetroColors.TextDim) },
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
            onDismiss = { showCreateUser = false; userModal = null },
            onSave = { body ->
                vm.saveUser(userModal?.id, body)
                showCreateUser = false
                userModal = null
            },
        )
    }
    if (showPanelInfo) {
        PanelPlansDialog(meUser = meUser, role = role, vm = subVm, onDismiss = { showPanelInfo = false })
    }
}

@Composable
private fun AthleteCard(
    user: UserDto,
    onPrograms: () -> Unit,
    onEdit: () -> Unit,
    onCheckin: () -> Unit,
    onDelete: () -> Unit,
) {
    PetroCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    user.fullName ?: user.username, color = PetroColors.Text,
                    fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f),
                )
                Pill(if (user.active) "فعال" else "غیرفعال", if (user.active) PetroColors.Green else PetroColors.Red)
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(user.username, color = PetroColors.TextDim, fontSize = 13.sp, textAlign = TextAlign.Start)
            }
            PanelSubCell(user)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onPrograms) {
                    TablerIcon("clipboard-list", tint = PetroColors.Brand, size = 16.dp)
                    Spacer(Modifier.size(4.dp))
                    Text("برنامه", color = PetroColors.Text, fontSize = 12.sp)
                }
                TextButton(onClick = onEdit) {
                    TablerIcon("edit", tint = PetroColors.Text, size = 16.dp)
                    Spacer(Modifier.size(4.dp))
                    Text("ویرایش", color = PetroColors.Text, fontSize = 12.sp)
                }
                TextButton(onClick = onCheckin) {
                    TablerIcon("door-enter", tint = PetroColors.Text, size = 16.dp)
                    Spacer(Modifier.size(4.dp))
                    Text("ثبت حضور", color = PetroColors.Text, fontSize = 12.sp)
                }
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

/** نوار اشتراک پنل ورزشکار (panelSubBarHtml وب): سبز؛ قرمز اگر تمام شده، کهربایی اگر ≤۳ روز. */
@Composable
fun PanelSubCell(user: UserDto) {
    val total = user.panelSubDays
    val remaining = user.panelSubDaysRemaining ?: total
    if (total == null) {
        Text("—", color = PetroColors.TextDim, fontSize = 13.sp)
        return
    }
    val rem = remaining ?: total
    val pct = if (total > 0) (rem.toFloat() / total).coerceIn(0f, 1f) else 0f
    val color = when {
        rem <= 0 -> PetroColors.Red
        rem <= 3 -> PetroColors.Yellow
        else -> PetroColors.Green
    }
    val label = if (rem <= 0) "اشتراکِ پنل تمام شده" else "${Formatters.fa(rem.toString())} روزِ باقی‌مانده"
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        HBar(pct, color = color)
        Text(label, color = PetroColors.TextDim, fontSize = 12.sp)
    }
}

/**
 * مودال ساخت/ویرایش کاربر (openUserModal وب، app_js.js:4413):
 * - محدوده‌ی مربی: نام کاربری (شماره موبایل؛ در ویرایش غیرقابل‌تغییر)، نام کامل،
 *   مدت اشتراک پنل (روز؛ خالی = نامحدود؛ در ساخت پیش‌فرض ۷)، رمز عبور (در ساخت
 *   اجباری، در ویرایش فقط برای تغییر)، «فعال باشد» (فقط ویرایش).
 * - محدوده‌ی مدیر (isAdmin): به‌علاوه نقش (مربی/ورزشکار/ورزشکار پرو/مدیر؛ در ساخت
 *   پیش‌فرض مربی، مثل اولین گزینه‌ی select وب؛ برای حسابِ خودِ مدیر پنهان) و
 *   «مدیرِ این مربی» (فقط وقتی نقش «مربی» است).
 * - محدوده‌ی مدیرِ مجموعه (canManageUsers = مدیرکل یا مدیر): به‌علاوه مربی
 *   (فقط برای ورزشکار؛ «بدون مربی» = پاک‌کردن)، اشتراک باشگاه (روز/جلسه) و
 *   «اجازه‌ی ثبتِ حضور توسط خودِ کاربر» (فقط برای ورزشکار)، نام کاربری در ویرایش
 *   قابل‌تغییر، و دکمه‌ی «تاریخچه جلسات» در ویرایش ورزشکار. اشتراک پنل برای حسابِ
 *   خودِ مدیر نمایش داده نمی‌شود.
 */
@Composable
fun UserFormDialog(
    existing: UserDto?,
    onDismiss: () -> Unit,
    onSave: (UserUpsertRequest) -> Unit,
    isAdmin: Boolean = false,
    coaches: List<CoachDto> = emptyList(),
    // [نسخه‌ی ۰٫۱۳٫۴۸] مدیرِ مجموعه هم می‌تواند کاربرِ مجموعه‌ی خودش را ویرایش کند
    // (نامِ کاربری/مربی/اشتراک)؛ تغییرِ نقش فقط با مدیرکل است (isAdmin).
    canManageUsers: Boolean = false,
    managers: List<CoachDto> = emptyList(),
    onHistoryClick: (() -> Unit)? = null,
) {
    val isEdit = existing != null
    var usernameField by remember {
        mutableStateOf(
            TextFieldValue(
                PhoneFormat.format(existing?.username.orEmpty()),
                TextRange(PhoneFormat.format(existing?.username.orEmpty()).length),
            ),
        )
    }
    var fullName by remember { mutableStateOf(existing?.fullName.orEmpty()) }
    var selectedRole by remember {
        mutableStateOf(
            existing?.role?.takeIf { it == "coach" || it == "athlete" || it == "pro_athlete" || it == "sub_admin" }
                ?: defaultNewUserRole(isAdmin),
        )
    }
    var coachId by remember { mutableStateOf(existing?.coachId) }
    // [نسخه‌ی ۰٫۱۳٫۴۸] مدیرِ این مربی (از invited_by وب).
    var managerId by remember { mutableStateOf(existing?.invitedBy) }
    var membershipDays by remember { mutableStateOf(existing?.membershipDays?.toString().orEmpty()) }
    var membershipSessions by remember { mutableStateOf(existing?.membershipSessions?.toString().orEmpty()) }
    var selfCheckin by remember { mutableStateOf(existing?.selfCheckinAllowed ?: false) }
    var panelSubDays by remember {
        mutableStateOf(existing?.panelSubDays?.toString() ?: if (isEdit) "" else "7")
    }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var active by remember { mutableStateOf(existing?.active ?: true) }

    val fields = userModalFields(isAdmin, isEdit, existing?.role, selectedRole, canManageUsers)
    val username = PhoneFormat.digitsOnly(usernameField.text)
    val canSave = fullName.isNotBlank() &&
        (isEdit || (PhoneFormat.isValidMobile(username) && password.isNotBlank()))

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PetroColors.Panel,
        title = { Text(if (isEdit) "ویرایش کاربر" else "کاربر جدید", color = PetroColors.Text) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("نام کاربری (شماره موبایل)", color = PetroColors.TextDim, fontSize = 12.sp)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    OutlinedTextField(
                        value = usernameField,
                        onValueChange = { new ->
                            val formatted = PhoneFormat.format(new.text)
                            usernameField = TextFieldValue(formatted, TextRange(formatted.length))
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        enabled = fields.usernameEditable,
                        colors = petroFieldColors(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        placeholder = { Text("0912  ××× ××××", color = PetroColors.TextDim) },
                    )
                }
                if (fields.showRoleSelect) {
                    SelectField(
                        label = "نقش",
                        value = when (selectedRole) {
                            "coach" -> "مربی"
                            "pro_athlete" -> "ورزشکار پرو"
                            "sub_admin" -> "مدیر"
                            else -> "ورزشکار"
                        },
                        options = listOf(
                            "coach" to "مربی",
                            "athlete" to "ورزشکار",
                            "pro_athlete" to "ورزشکار پرو",
                            // [نسخه‌ی ۰٫۱۳٫۴۸] ارتقا به «مدیر» (sub_admin وبِ ۵۲۰) — فقط مدیرکل می‌بیند.
                            "sub_admin" to "مدیر",
                        ),
                        onSelect = { selectedRole = it },
                    )
                }
                // [نسخه‌ی ۰٫۱۳٫۴۸] «مدیرِ این مربی»: فقط مدیرکل، فقط وقتی نقش «مربی» است.
                if (fields.showManagerField) {
                    SelectField(
                        label = "مدیرِ این مربی",
                        value = managers.firstOrNull { it.id == managerId }?.fullName ?: "بدون مدیر (زیرمجموعه‌ی مدیرکل)",
                        options = listOf("" to "بدون مدیر (زیرمجموعه‌ی مدیرکل)") + managers.map { it.id.toString() to it.fullName },
                        onSelect = { managerId = it.toIntOrNull() },
                    )
                }
                if (fields.showCoachField) {
                    SelectField(
                        label = "مربی",
                        value = coaches.firstOrNull { it.id == coachId }?.fullName ?: "بدون مربی",
                        options = listOf("" to "بدون مربی") + coaches.map { it.id.toString() to it.fullName },
                        onSelect = { coachId = it.toIntOrNull() },
                    )
                }
                Text("نام کامل", color = PetroColors.TextDim, fontSize = 12.sp)
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = petroFieldColors(),
                )
                if (fields.showMembershipFields) {
                    Text("اشتراک باشگاه (روز / جلسه)", color = PetroColors.TextDim, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = membershipDays,
                            onValueChange = { membershipDays = it.filter { ch -> ch in '0'..'9' } },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            colors = petroFieldColors(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            placeholder = { Text("مثلاً 30 روز", color = PetroColors.TextDim) },
                        )
                        OutlinedTextField(
                            value = membershipSessions,
                            onValueChange = { membershipSessions = it.filter { ch -> ch in '0'..'9' } },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            colors = petroFieldColors(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            placeholder = { Text("مثلاً 12 جلسه", color = PetroColors.TextDim) },
                        )
                    }
                    Text(
                        if (isEdit && existing?.membershipDays != null) {
                            "روزِ باقی‌مانده در حال حاضر: ${Formatters.fa((existing.membershipDaysRemaining ?: 0).toString())} روز — هر روز خودکار کم می‌شود. تغییرِ عددِ «روز» شمارش را از امروز از نو شروع می‌کند."
                        } else {
                            "با ذخیره، شمارشِ خودکارِ روزها از همین امروز آغاز می‌شود."
                        },
                        color = PetroColors.TextDim, fontSize = 11.sp,
                    )
                    Text(
                        "تغییرِ عددِ «جلسه» نوارِ پیشرفتِ جلسات را دوباره صد در صد می‌کند؛ با هر حضور یک واحد از آن کم می‌شود.",
                        color = PetroColors.TextDim, fontSize = 11.sp,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = selfCheckin, onCheckedChange = { selfCheckin = it })
                        Text("اجازه‌ی ثبتِ حضور توسط خودِ کاربر", color = PetroColors.Text, fontSize = 14.sp)
                    }
                    Text(
                        "در صورتِ فعال بودن، کاربر می‌تواند از پنلِ خودش حضورِ امروزش را ثبت کند.",
                        color = PetroColors.TextDim, fontSize = 11.sp,
                    )
                }
                if (fields.showPanelSub) {
                    Text("مدتِ اشتراکِ پنل (روز)", color = PetroColors.TextDim, fontSize = 12.sp)
                    OutlinedTextField(
                        value = panelSubDays,
                        onValueChange = { panelSubDays = it.filter { ch -> ch in '0'..'9' } },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = petroFieldColors(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        placeholder = { Text("پیش‌فرض ۷ روز", color = PetroColors.TextDim) },
                    )
                    Text(
                        if (isEdit && existing?.panelSubDays != null) {
                            "روزِ باقی‌مانده در حال حاضر: ${Formatters.fa((existing.panelSubDaysRemaining ?: 0).toString())} روز — هر روز خودکار کم می‌شود. تغییرِ این عدد شمارش را از امروز از نو شروع می‌کند."
                        } else if (isEdit) {
                            "خالی‌گذاشتن به‌معنیِ نامحدود است."
                        } else {
                            "با ذخیره، شمارشِ خودکار از همین امروز آغاز می‌شود؛ خالی‌گذاشتن به‌معنیِ نامحدود است."
                        },
                        color = PetroColors.TextDim, fontSize = 11.sp,
                    )
                }
                Text("رمز عبور${if (isEdit) " (برای تغییر پر کنید)" else ""}", color = PetroColors.TextDim, fontSize = 12.sp)
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = petroFieldColors(),
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        TextButton(onClick = { showPassword = !showPassword }) {
                            Text(if (showPassword) "پنهان" else "نمایش", color = PetroColors.TextDim, fontSize = 12.sp)
                        }
                    },
                )
                if (isEdit) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = active, onCheckedChange = { active = it })
                        Text("فعال باشد", color = PetroColors.Text, fontSize = 14.sp)
                    }
                }
                if (fields.showHistoryButton && onHistoryClick != null) {
                    TextButton(
                        onClick = onHistoryClick,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        TablerIcon("history", tint = PetroColors.TextDim, size = 18.dp)
                        Spacer(Modifier.size(4.dp))
                        Text("تاریخچه جلسات", color = PetroColors.Text)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = canSave,
                onClick = {
                    val panelDays = panelSubDays.toIntOrNull()
                    val athleteRoleNow = fields.showMembershipFields
                    // فیلدهای خالیِ فرم باید صراحتاً null فرستاده شوند (سرور «کلید نیست»
                    // را با «null» فرق می‌گذارد؛ app_py.py).
                    val explicitNulls = buildSet {
                        if (fields.showPanelSub && panelDays == null) add("panel_sub_days")
                        if (athleteRoleNow) {
                            if (coachId == null) add("coach_id")
                            if (membershipDays.toIntOrNull() == null) add("membership_days")
                            if (membershipSessions.toIntOrNull() == null) add("membership_sessions")
                        }
                        // [نسخه‌ی ۰٫۱۳٫۴۸] پاک‌کردنِ «مدیرِ این مربی» = null صریح (فقط وقتی فیلد دیده می‌شود).
                        if (fields.showManagerField && managerId == null) add("manager_id")
                    }
                    val body = if (isEdit) {
                        UserUpsertRequest(
                            fullName = fullName.trim(),
                            active = active,
                            role = if (fields.showRoleSelect) selectedRole else null,
                            username = if (canManageUsers) username else null,
                            coachId = if (athleteRoleNow) coachId else null,
                            managerId = if (fields.showManagerField) managerId else null,
                            membershipDays = if (athleteRoleNow) membershipDays.toIntOrNull() else null,
                            membershipSessions = if (athleteRoleNow) membershipSessions.toIntOrNull() else null,
                            selfCheckinAllowed = if (athleteRoleNow) selfCheckin else null,
                            panelSubDays = if (fields.showPanelSub) panelDays else null,
                            password = password.ifBlank { null },
                            explicitNulls = explicitNulls,
                        )
                    } else {
                        UserUpsertRequest(
                            username = username,
                            role = if (fields.showRoleSelect) selectedRole else "athlete",
                            fullName = fullName.trim(),
                            panelSubDays = if (fields.showPanelSub) panelDays else null,
                            password = password,
                            coachId = if (athleteRoleNow) coachId else null,
                            managerId = if (fields.showManagerField) managerId else null,
                            membershipDays = if (athleteRoleNow) membershipDays.toIntOrNull() else null,
                            membershipSessions = if (athleteRoleNow) membershipSessions.toIntOrNull() else null,
                            selfCheckinAllowed = if (athleteRoleNow) selfCheckin else null,
                            explicitNulls = explicitNulls,
                        )
                    }
                    onSave(body)
                },
            ) { Text("ذخیره", color = PetroColors.Brand) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف", color = PetroColors.TextDim) }
        },
    )
}
