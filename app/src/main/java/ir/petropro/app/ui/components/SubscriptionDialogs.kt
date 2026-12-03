package ir.petropro.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.petropro.app.core.Formatters
import ir.petropro.app.core.JALALI_MONTHS
import ir.petropro.app.core.Jalali
import ir.petropro.app.core.JalaliDateTimeParts
import ir.petropro.app.core.PANEL_PLAN_ROLES
import ir.petropro.app.core.formatCheckinRow
import ir.petropro.app.core.formatPanelPlanDays
import ir.petropro.app.core.formatPanelPlanPercent
import ir.petropro.app.core.formatPanelPlanPrice
import ir.petropro.app.core.jalaliStepperMinMax
import ir.petropro.app.core.membershipGauge
import ir.petropro.app.core.panelPlanRoleFa
import ir.petropro.app.core.panelPercentFromPrice
import ir.petropro.app.core.panelPlansNote
import ir.petropro.app.core.panelPriceFromPercent
import ir.petropro.app.core.panelSubStatus
import ir.petropro.app.core.validateCoachPlanPrice
import ir.petropro.app.core.validatePanelPlan
import ir.petropro.app.network.PanelPlanDto
import ir.petropro.app.network.PanelPlanUpsertRequest
import ir.petropro.app.network.UserCheckinRowDto
import ir.petropro.app.network.UserDto
import ir.petropro.app.ui.SubscriptionViewModel
import ir.petropro.app.ui.theme.PetroColors
import java.util.Locale

/**
 * مودال «تمدید اشتراک پنل» (openPanelPlansModal وب، app_js.js:336):
 * بلوک وضعیت اشتراک خودِ کاربر + جدول طرح‌ها؛ مدیر ایجاد/ویرایش/حذف می‌کند،
 * مربی فقط مبلغ طرح‌های ورزشکار را برای زیرمجموعه‌ی خودش تغییر می‌دهد،
 * ورزشکار فقط‌خواندنی می‌بیند. در وب جدول است؛ در اندروید کارت (عرض گوشی).
 */
@Composable
fun PanelPlansDialog(
    meUser: UserDto?,
    role: String?,
    vm: SubscriptionViewModel,
    onDismiss: () -> Unit,
) {
    val plans by vm.plans.collectAsStateWithLifecycle()
    val mode by vm.plansMode.collectAsStateWithLifecycle()
    val loading by vm.plansLoading.collectAsStateWithLifecycle()
    val notice by vm.notice.collectAsStateWithLifecycle()
    val isAdmin = mode == "admin"
    val isCoach = mode == "coach"
    /** ردیف در حال ویرایش: null = هیچ‌کدام، ‎-1 = طرح تازه (مدیر) */
    var editingId by remember { mutableStateOf<Int?>(null) }
    var deleteTarget by remember { mutableStateOf<PanelPlanDto?>(null) }
    // فیلدهای ردیف در حال ویرایش (مدیر)
    var editName by remember { mutableStateOf("") }
    var editDays by remember { mutableStateOf("") }
    var editRole by remember { mutableStateOf("athlete") }
    var editPrice by remember { mutableStateOf("") }
    // فیلدهای ردیف مربی (درصد و مبلغ به‌هم وصل‌اند مثل وب)
    var editPercent by remember { mutableStateOf("") }
    var editCoachPrice by remember { mutableStateOf("") }
    var editLast by remember { mutableStateOf("price") }

    LaunchedEffect(Unit) { vm.loadPlans() }
    // بعد از ذخیره/حذفِ موفق (Toast وب)، ردیف ویرایش بسته و فهرست تازه می‌شود.
    LaunchedEffect(notice) { if (notice != null) editingId = null }

    fun startEdit(plan: PanelPlanDto?) {
        editingId = plan?.id ?: -1
        editName = plan?.name ?: ""
        editDays = plan?.days?.toString() ?: ""
        editRole = plan?.role ?: "athlete"
        editPrice = plan?.price?.toString() ?: ""
        editPercent = plan?.customPercent?.toString() ?: ""
        editCoachPrice = plan?.price?.toString() ?: ""
        editLast = "price"
    }

    fun saveEditing() {
        val id = editingId
        if (isAdmin) {
            val err = validatePanelPlan(editName, editDays)
            if (err != null) { vm.reportError(err); return }
            val days = editDays.trim().toIntOrNull()
            if (days == null) { vm.reportError("تعدادِ روز نامعتبر است"); return }
            val priceText = editPrice.trim()
            val price = if (priceText.isEmpty()) 0L else priceText.toLongOrNull()
            if (price == null) { vm.reportError("مبلغ نامعتبر است"); return }
            vm.savePlan(
                if (id == -1) null else id,
                PanelPlanUpsertRequest(editName.trim(), days, editRole, price),
            )
        } else if (isCoach && id != null && id != -1) {
            val plan = plans.firstOrNull { it.id == id } ?: return
            val base = plan.basePrice ?: plan.price
            val err = validateCoachPlanPrice(editLast, editPercent, editCoachPrice, base)
            if (err != null) { vm.reportError(err); return }
            if (editLast == "percent") {
                vm.saveCoachPrice(id, editPercent.trim(), null)
            } else {
                vm.saveCoachPrice(id, null, editCoachPrice.trim().toLongOrNull())
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PetroColors.Panel,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TablerIcon("refresh", tint = PetroColors.Brand, size = 22.dp)
                Text("تمدید اشتراک پنل", color = PetroColors.Text, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // بلوک «اشتراکِ پنلِ شما» (panelSubStatusHtml وب)؛ برای مدیر نمایش داده نمی‌شود.
                // نقش از جلسه‌ی کاربر می‌آید (مثل u.role وب) تا پیش از رسیدن پاسخ سرور هم درست باشد.
                if (role != "admin" && meUser != null) {
                    val st = panelSubStatus(meUser.panelSubDaysRemaining, meUser.panelSubDays, meUser.panelSubDaysStart)
                    val statusColor = when (st.colorKey) {
                        "amber" -> Color(0xFFFFC857)
                        "red" -> PetroColors.Red
                        else -> PetroColors.Green
                    }
                    Column(
                        Modifier.fillMaxWidth().border(1.dp, PetroColors.Border, RoundedCornerShape(12.dp))
                            .background(PetroColors.Bg2, RoundedCornerShape(12.dp)).padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TablerIcon("clock-hour-8", tint = PetroColors.Text, size = 16.dp)
                                Text("اشتراکِ پنلِ شما", color = PetroColors.Text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            }
                            Box(
                                Modifier.border(1.dp, statusColor, RoundedCornerShape(999.dp))
                                    .padding(horizontal = 10.dp, vertical = 2.dp),
                            ) { Text(st.badge, color = statusColor, fontSize = 12.sp) }
                        }
                        HBar(st.pct, color = statusColor)
                        st.endText?.let {
                            Text("پایانِ اشتراک: $it", color = PetroColors.TextDim, fontSize = 12.sp)
                        }
                    }
                }
                when {
                    loading && plans.isEmpty() -> Column(
                        Modifier.fillMaxWidth().padding(vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) { CircularProgressIndicator(color = PetroColors.Brand) }
                    plans.isEmpty() && editingId != -1 -> Text(
                        "هنوز اشتراکی تعریف نشده است", color = PetroColors.TextDim, fontSize = 13.sp,
                        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                    )
                    else -> LazyColumn(
                        Modifier.heightIn(max = 380.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (isAdmin && editingId == -1) {
                            item {
                                AdminPlanEditRow(
                                    name = editName, onName = { editName = it.take(120) },
                                    days = editDays, onDays = { editDays = it },
                                    role = editRole, onRole = { editRole = it },
                                    price = editPrice, onPrice = { editPrice = it },
                                    onSave = ::saveEditing,
                                    onCancel = { editingId = null },
                                )
                            }
                        }
                        items(plans, key = { it.id }) { plan ->
                            when {
                                editingId == plan.id && isAdmin -> AdminPlanEditRow(
                                    name = editName, onName = { editName = it.take(120) },
                                    days = editDays, onDays = { editDays = it },
                                    role = editRole, onRole = { editRole = it },
                                    price = editPrice, onPrice = { editPrice = it },
                                    onSave = ::saveEditing,
                                    onCancel = { editingId = null },
                                )
                                editingId == plan.id && isCoach -> CoachPlanEditRow(
                                    plan = plan,
                                    percent = editPercent,
                                    onPercent = {
                                        editPercent = it
                                        editLast = "percent"
                                        val base = plan.basePrice ?: plan.price
                                        val pct = it.trim().toDoubleOrNull()
                                        editCoachPrice = if (pct != null && base > 0) panelPriceFromPercent(base, pct).toString() else ""
                                    },
                                    price = editCoachPrice,
                                    onPrice = {
                                        editCoachPrice = it
                                        editLast = "price"
                                        val base = plan.basePrice ?: plan.price
                                        val pr = it.trim().toLongOrNull()
                                        editPercent = if (pr != null && base > 0) {
                                            val pct = panelPercentFromPrice(base, pr)
                                            if (pct % 1.0 == 0.0) pct.toLong().toString() else pct.toString()
                                        } else ""
                                    },
                                    onSave = ::saveEditing,
                                    onReset = { vm.resetCoachPrice(plan.id) },
                                    onCancel = { editingId = null },
                                )
                                else -> PlanRow(
                                    plan = plan, mode = mode,
                                    onEdit = { startEdit(plan) },
                                    onDelete = { deleteTarget = plan },
                                )
                            }
                        }
                    }
                }
                Text(panelPlansNote(mode), color = PetroColors.TextDim, fontSize = 12.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("بستن", color = PetroColors.Brand) }
        },
        dismissButton = if (isAdmin) {
            {
                TextButton(
                    onClick = {
                        if (editingId == -1) saveEditing()
                        else startEdit(null)
                    },
                ) {
                    Text(
                        if (editingId == -1) "ثبت اشتراک" else "افزودن اشتراک",
                        color = PetroColors.Brand,
                    )
                }
            }
        } else null,
    )

    deleteTarget?.let { plan ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = PetroColors.Panel,
            title = { Text("حذف اشتراک", color = PetroColors.Text) },
            text = { Text("این اشتراک حذف شود؟", color = PetroColors.TextDim, fontSize = 13.sp) },
            confirmButton = {
                TextButton(onClick = { vm.deletePlan(plan.id); deleteTarget = null }) {
                    Text("حذف", color = PetroColors.Red)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("انصراف", color = PetroColors.TextDim) }
            },
        )
    }
}

/** یک ردیف طرح در حالت خواندنی (نام / روز / نقش / مبلغ + دکمه‌های ویرایش/حذف). */
@Composable
private fun PlanRow(plan: PanelPlanDto, mode: String, onEdit: () -> Unit, onDelete: () -> Unit) {
    val isAdmin = mode == "admin"
    val isCoach = mode == "coach"
    Column(
        Modifier.fillMaxWidth().background(PetroColors.Bg2, RoundedCornerShape(10.dp)).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(plan.name, color = PetroColors.Text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text(
                    "${formatPanelPlanDays(plan.days)} روز • ${panelPlanRoleFa(plan.role)}",
                    color = PetroColors.TextDim, fontSize = 12.sp,
                )
            }
            if (isAdmin) {
                IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                    TablerIcon("pencil", tint = PetroColors.TextDim, size = 18.dp)
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                    TablerIcon("trash", tint = PetroColors.Red, size = 18.dp)
                }
            } else if (isCoach && plan.canCustomize == true) {
                IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                    TablerIcon("pencil", tint = PetroColors.TextDim, size = 18.dp)
                }
            }
        }
        if (isCoach) {
            Text(
                "مبلغ پایه: ${formatPanelPlanPrice(plan.basePrice ?: plan.price)}",
                color = PetroColors.TextDim, fontSize = 13.sp,
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("مبلغ برای ورزشکارانِ شما:", color = PetroColors.TextDim, fontSize = 13.sp)
                if (plan.canCustomize == true) {
                    Text(formatPanelPlanPrice(plan.price), color = PetroColors.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    if (plan.customPrice != null && plan.customPercent != null) {
                        Text(
                            "+${formatPanelPlanPercent(plan.customPercent)}٪",
                            color = PetroColors.Brand, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                        )
                    }
                } else {
                    Text("—", color = PetroColors.TextDim, fontSize = 13.sp)
                }
            }
        } else {
            Text(formatPanelPlanPrice(plan.price), color = PetroColors.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** ردیف ویرایش مدیر (نام / روز / نقش / مبلغ) — adminEditRow وب. */
@Composable
private fun AdminPlanEditRow(
    name: String, onName: (String) -> Unit,
    days: String, onDays: (String) -> Unit,
    role: String, onRole: (String) -> Unit,
    price: String, onPrice: (String) -> Unit,
    onSave: () -> Unit, onCancel: () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth().background(PetroColors.Bg2, RoundedCornerShape(10.dp)).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = name, onValueChange = onName, label = { Text("نام اشتراک") },
            placeholder = { Text("مثلاً اشتراک ماهانه") }, singleLine = true,
            colors = petroFieldColors(), modifier = Modifier.fillMaxWidth(),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = days, onValueChange = onDays, label = { Text("روز") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = petroFieldColors(), modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = price, onValueChange = onPrice, label = { Text("مبلغ (تومان)") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = petroFieldColors(), modifier = Modifier.weight(1f),
            )
        }
        SelectField(
            label = "نقش", value = panelPlanRoleFa(role), options = PANEL_PLAN_ROLES,
            onSelect = onRole, modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onSave) { Text("ذخیره", color = PetroColors.Brand) }
            TextButton(onClick = onCancel) { Text("انصراف", color = PetroColors.TextDim) }
        }
    }
}

/** ردیف ویرایش مربی (درصد افزایش ↔ مبلغ) — coachEditRow وب. */
@Composable
private fun CoachPlanEditRow(
    plan: PanelPlanDto,
    percent: String, onPercent: (String) -> Unit,
    price: String, onPrice: (String) -> Unit,
    onSave: () -> Unit, onReset: () -> Unit, onCancel: () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth().background(PetroColors.Bg2, RoundedCornerShape(10.dp)).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(plan.name, color = PetroColors.Text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        Text(
            "${formatPanelPlanDays(plan.days)} روز • ${panelPlanRoleFa(plan.role)} • مبلغ پایه: ${formatPanelPlanPrice(plan.basePrice ?: plan.price)}",
            color = PetroColors.TextDim, fontSize = 12.sp,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = percent, onValueChange = onPercent, label = { Text("درصد افزایش") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors = petroFieldColors(), modifier = Modifier.weight(1f),
            )
            Text("٪", color = PetroColors.TextDim, fontSize = 16.sp)
            OutlinedTextField(
                value = price, onValueChange = onPrice, label = { Text("مبلغ (تومان)") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = petroFieldColors(), modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onSave) { Text("ذخیره", color = PetroColors.Brand) }
            if (plan.customPrice != null) {
                IconButton(onClick = onReset, modifier = Modifier.size(36.dp)) {
                    TablerIcon("restore", tint = PetroColors.TextDim, size = 18.dp)
                }
            }
            TextButton(onClick = onCancel) { Text("انصراف", color = PetroColors.TextDim) }
        }
    }
}

/**
 * مودال «تاریخچه جلسات» (openCheckinHistoryModal وب، app_js.js:4202):
 * رینگ‌های اشتراک بالای مودال + فهرست جلسات (جدیدترین بالاتر)؛ مدیر ردیف‌ها را
 * با استپرهای شمسی ویرایش و حذف می‌کند، ورزشکارِ دارای «اجازه‌ی ثبت حضور خود»
 * دکمه‌ی «ثبت حضور» را همین‌جا می‌بیند.
 */
@Composable
fun MembershipHistoryDialog(
    userName: String?,
    membershipUser: UserDto?,
    rows: List<UserCheckinRowDto>,
    loading: Boolean,
    isAdmin: Boolean,
    canSelfCheckin: Boolean,
    showBack: Boolean,
    onSelfCheckinClick: () -> Unit,
    onEditSave: (UserCheckinRowDto, JalaliDateTimeParts) -> Unit,
    onDelete: (UserCheckinRowDto) -> Unit,
    onDismiss: () -> Unit,
) {
    var editingRowId by remember { mutableStateOf<Int?>(null) }
    var editParts by remember { mutableStateOf<JalaliDateTimeParts?>(null) }
    var deleteTarget by remember { mutableStateOf<UserCheckinRowDto?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PetroColors.Panel,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TablerIcon("history", tint = PetroColors.Brand, size = 22.dp)
                Text(
                    "تاریخچه جلسات" + (userName?.let { " — $it" } ?: ""),
                    color = PetroColors.Text, fontWeight = FontWeight.Bold, fontSize = 17.sp,
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (membershipUser != null) MembershipRings(membershipUser)
                when {
                    loading -> Text(
                        "در حال بارگذاری...", color = PetroColors.TextDim, fontSize = 13.sp,
                        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                    )
                    rows.isEmpty() -> Text(
                        "تا کنون حضوری ثبت نشده", color = PetroColors.TextDim, fontSize = 13.sp,
                        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                    )
                    else -> LazyColumn(
                        Modifier.heightIn(max = 400.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(rows, key = { it.id }) { row ->
                            if (editingRowId == row.id && editParts != null) {
                                CheckinEditRow(
                                    parts = editParts!!,
                                    onParts = { editParts = it },
                                    onSave = { onEditSave(row, editParts!!); editingRowId = null },
                                    onCancel = { editingRowId = null },
                                )
                            } else {
                                Row(
                                    Modifier.fillMaxWidth().background(PetroColors.Bg2, RoundedCornerShape(10.dp)).padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    TablerIcon("calendar-event", tint = PetroColors.TextDim, size = 18.dp)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        formatCheckinRow(row.checkinAt) +
                                            (row.recordedByName?.let { "   ($it)" } ?: ""),
                                        color = PetroColors.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (isAdmin) {
                                        IconButton(
                                            onClick = {
                                                val parts = ir.petropro.app.core.checkinRowToJalaliParts(row.checkinAt)
                                                if (parts != null) {
                                                    editParts = parts
                                                    editingRowId = row.id
                                                }
                                            },
                                            modifier = Modifier.size(32.dp),
                                        ) { TablerIcon("edit", tint = PetroColors.TextDim, size = 18.dp) }
                                        IconButton(
                                            onClick = { deleteTarget = row },
                                            modifier = Modifier.size(32.dp),
                                        ) { TablerIcon("trash", tint = PetroColors.Red, size = 18.dp) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("بستن", color = PetroColors.Brand) }
        },
        dismissButton = if (canSelfCheckin || showBack) {
            {
                Row {
                    if (canSelfCheckin) {
                        TextButton(onClick = onSelfCheckinClick) { Text("ثبت حضور", color = PetroColors.Brand) }
                    }
                    if (showBack) {
                        TextButton(onClick = onDismiss) { Text("بازگشت", color = PetroColors.TextDim) }
                    }
                }
            }
        } else null,
    )

    deleteTarget?.let { row ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = PetroColors.Panel,
            title = { Text("حذف جلسه", color = PetroColors.Text) },
            text = { Text("این جلسه از تاریخچه حذف شود؟ (برای اصلاحِ ثبتِ اشتباه)", color = PetroColors.TextDim, fontSize = 13.sp) },
            confirmButton = {
                TextButton(onClick = { onDelete(row); deleteTarget = null }) {
                    Text("حذف", color = PetroColors.Red)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("انصراف", color = PetroColors.TextDim) }
            },
        )
    }
}

/** دو رینگ «روز» و «جلسه» بالای مودال تاریخچه (membershipGaugesHtml وب). */
@Composable
private fun MembershipRings(user: UserDto) {
    val days = user.membershipDaysRemaining
    val sessions = user.membershipSessions
    if (days == null && sessions == null) return
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        MiniRingGauge(Modifier.weight(1f), days, user.membershipDays, "روز", PetroColors.Brand)
        MiniRingGauge(Modifier.weight(1f), sessions, user.membershipSessionsTotal ?: sessions, "جلسه", PetroColors.Green)
    }
}

/** رینگ نیم‌دایره‌ای ۱۸۰ درجه‌ی وب (ringGauge180Svg) با مقدار داخل کمان. */
@Composable
private fun MiniRingGauge(modifier: Modifier, value: Int?, total: Int?, label: String, color: Color) {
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

/** ردیف ویرایش مدیر یک جلسه: استپرهای شمسی روز/ماه/سال + دقیقه/ساعت (editRowHtml وب). */
@Composable
private fun CheckinEditRow(
    parts: JalaliDateTimeParts,
    onParts: (JalaliDateTimeParts) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth().background(PetroColors.Bg2, RoundedCornerShape(10.dp)).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            JStep("d", parts.jd, Formatters.fa(parts.jd.toString()), parts.jm) { v ->
                onParts(parts.copy(jd = v))
            }
            JStep("m", parts.jm, JALALI_MONTHS[parts.jm - 1], parts.jm) { v ->
                // با تغییر ماه، اگر روز از طول ماه بیشتر شد روز کم می‌شود (wireJSteppers وب).
                val maxDay = Jalali.monthLength(v)
                onParts(parts.copy(jm = v, jd = minOf(parts.jd, maxDay)))
            }
            JStep("y", parts.jy, Formatters.fa(parts.jy.toString()), parts.jm) { v ->
                onParts(parts.copy(jy = v))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            JStep("mi", parts.mi, Formatters.fa(String.format(Locale.US, "%02d", parts.mi)), parts.jm) { v ->
                onParts(parts.copy(mi = v))
            }
            JStep("h", parts.hh, Formatters.fa(String.format(Locale.US, "%02d", parts.hh)), parts.jm) { v ->
                onParts(parts.copy(hh = v))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onSave) { Text("ثبت", color = PetroColors.Brand) }
            TextButton(onClick = onCancel) { Text("انصراف", color = PetroColors.TextDim) }
        }
    }
}

/** یک استپر وب (jstep): دکمه‌ی بالا/پایین + مقدار؛ مقدار در بازه‌ی مجازش می‌ماند. */
@Composable
private fun JStep(field: String, value: Int, display: String, month: Int, onChange: (Int) -> Unit) {
    val (min, max) = jalaliStepperMinMax(field, month)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(
            onClick = { onChange((value + 1).coerceAtMost(max)) },
            modifier = Modifier.size(28.dp),
        ) { TablerIcon("chevron-up", tint = PetroColors.TextDim, size = 16.dp) }
        Text(display, color = PetroColors.Text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        IconButton(
            onClick = { onChange((value - 1).coerceAtLeast(min)) },
            modifier = Modifier.size(28.dp),
        ) { TablerIcon("chevron-down", tint = PetroColors.TextDim, size = 16.dp) }
    }
}
