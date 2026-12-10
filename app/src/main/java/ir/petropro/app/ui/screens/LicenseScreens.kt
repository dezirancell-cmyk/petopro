package ir.petropro.app.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.petropro.app.core.Formatters
import ir.petropro.app.core.formatPanelPlanPrice
import ir.petropro.app.network.LicenseCodeDto
import ir.petropro.app.network.LicensePriceDto
import ir.petropro.app.network.LicensePriceItem
import ir.petropro.app.ui.LicenseViewModel
import ir.petropro.app.ui.ViewModelFactory
import ir.petropro.app.ui.components.ChipRow
import ir.petropro.app.ui.components.PetroCard
import ir.petropro.app.ui.components.PrimaryButton
import ir.petropro.app.ui.components.SecondaryButton
import ir.petropro.app.ui.components.TablerIcon
import ir.petropro.app.ui.components.petroFieldColors
import ir.petropro.app.ui.theme.PetroColors

private val LICENSE_ROLES = listOf("athlete" to "ورزشکار", "pro_athlete" to "ورزشکار پرو", "coach" to "مربی", "sub_admin" to "مدیر")
private val LICENSE_MONTHS = listOf(3 to "سه ماهه", 6 to "شش ماهه", 12 to "یک ساله")

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
private fun LicTitle(icon: String, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TablerIcon(icon, tint = PetroColors.Brand, size = 18.dp)
        Text(text, color = PetroColors.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun LicenseToasts(vm: LicenseViewModel) {
    val context = LocalContext.current
    val notice by vm.notice.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    LaunchedEffect(notice) { notice?.let { Toast.makeText(context, it, Toast.LENGTH_LONG).show(); vm.consumeNotice() } }
    LaunchedEffect(error) { error?.let { Toast.makeText(context, it, Toast.LENGTH_LONG).show(); vm.consumeError() } }
}

/** «لایسنس و تمدید اشتراک» برای همه‌ی نقش‌ها به‌جز مدیرکل: وضعیت اشتراک + واردکردن کد + قیمت‌ها. */
@Composable
fun LicenseUserCard(factory: ViewModelFactory) {
    val vm: LicenseViewModel = viewModel(factory = factory)
    val me by vm.meUser.collectAsStateWithLifecycle()
    val prices by vm.prices.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val roleChanged by vm.roleChanged.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var code by remember { mutableStateOf("") }
    LicenseToasts(vm)
    LaunchedEffect(Unit) { vm.loadPrices(); vm.refreshMe() }
    // با ارتقای نوع کاربری منوها باید از نو ساخته شوند
    LaunchedEffect(roleChanged) { if (roleChanged) context.findActivity()?.recreate() }

    PetroCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            LicTitle("key", "لایسنس و تمدید اشتراک")
            val u = me
            if (u != null) {
                val total = u.panelSubDays
                val rem = u.panelSubDaysRemaining ?: total
                val status = when {
                    total == null || rem == null -> "نامحدود"
                    rem <= 0 -> "تمام شده"
                    else -> "${Formatters.fa(rem.toString())} روز باقی‌مانده"
                }
                Text("اشتراک پنل: $status", color = PetroColors.TextDim, fontSize = 13.sp)
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.uppercase().take(24) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = petroFieldColors(),
                    textStyle = TextStyle(color = PetroColors.Text, fontSize = 15.sp, fontFamily = FontFamily.Monospace, textAlign = TextAlign.Center, letterSpacing = 1.sp),
                    placeholder = { Text("PP-XXXX-XXXX-XXXX", color = PetroColors.TextMute, fontSize = 14.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                )
            }
            PrimaryButton(
                if (busy) "در حال بررسی…" else "فعال‌سازی کد",
                onClick = { vm.redeem(code) { code = "" } },
                enabled = !busy && code.isNotBlank(),
                icon = "key",
                modifier = Modifier.fillMaxWidth(),
            )
            if (prices.any { it.price > 0 }) {
                Text("قیمت اشتراک‌ها", color = PetroColors.TextDim, fontSize = 12.5.sp)
                LICENSE_ROLES.forEach { (role, fa) ->
                    val rows = prices.filter { it.role == role }
                    if (rows.isNotEmpty()) {
                        Text(fa, color = PetroColors.Text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        rows.sortedBy { it.months }.forEach { p ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(LICENSE_MONTHS.firstOrNull { it.first == p.months }?.second ?: "${p.months} ماهه", color = PetroColors.TextDim, fontSize = 12.5.sp)
                                Text(if (p.price > 0) formatPanelPlanPrice(p.price) else "—", color = PetroColors.Text, fontSize = 12.5.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** تب «لایسنس» تنظیماتِ مدیرکل: قیمت‌ها، تولید کد و فهرست کدها. */
@Composable
fun LicenseAdminPanel(factory: ViewModelFactory) {
    val vm: LicenseViewModel = viewModel(factory = factory)
    val prices by vm.prices.collectAsStateWithLifecycle()
    val codes by vm.codes.collectAsStateWithLifecycle()
    val unused by vm.unused.collectAsStateWithLifecycle()
    val used by vm.used.collectAsStateWithLifecycle()
    val filter by vm.filter.collectAsStateWithLifecycle()
    val lastCodes by vm.lastCodes.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val clipboard: ClipboardManager = LocalClipboardManager.current
    val context = LocalContext.current
    LicenseToasts(vm)
    LaunchedEffect(Unit) { vm.loadPrices(); vm.loadCodes() }

    fun copy(text: String) {
        clipboard.setText(AnnotatedString(text))
        Toast.makeText(context, "کپی شد", Toast.LENGTH_SHORT).show()
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // ----- قیمت‌ها -----
        val edits = remember(prices) { mutableStateMapOf<String, String>().apply { prices.forEach { put("${it.role}|${it.months}", it.price.toString()) } } }
        PetroCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LicTitle("coin", "قیمت اشتراک‌ها")
                Text("قیمت هر اشتراک بر اساس نوع کاربری و مدت (تومان). قیمت لحظه‌ی ساخت هر کد روی خود کد ثبت می‌شود.", color = PetroColors.TextDim, fontSize = 12.5.sp)
                LICENSE_ROLES.forEach { (role, fa) ->
                    Text(fa, color = PetroColors.Brand, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LICENSE_MONTHS.forEach { (m, mFa) ->
                            val key = "$role|$m"
                            Column(Modifier.weight(1f)) {
                                Text(mFa, color = PetroColors.TextDim, fontSize = 11.5.sp)
                                OutlinedTextField(
                                    value = edits[key] ?: "0",
                                    onValueChange = { v -> edits[key] = Formatters.normalizeDigits(v).filter { it.isDigit() }.take(12) },
                                    singleLine = true,
                                    colors = petroFieldColors(),
                                    textStyle = TextStyle(color = PetroColors.Text, fontSize = 13.sp, textAlign = TextAlign.Center),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                )
                            }
                        }
                    }
                }
                PrimaryButton(
                    if (busy) "در حال ذخیره…" else "ذخیره قیمت‌ها", icon = "device-floppy", enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        vm.savePrices(LICENSE_ROLES.flatMap { (role, _) ->
                            LICENSE_MONTHS.map { (m, _) -> LicensePriceItem(role, m, edits["$role|$m"]?.toLongOrNull() ?: 0L) }
                        })
                    },
                )
            }
        }

        // ----- ساخت کد -----
        var role by remember { mutableStateOf("athlete") }
        var months by remember { mutableStateOf("3") }
        var count by remember { mutableStateOf("1") }
        var note by remember { mutableStateOf("") }
        PetroCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LicTitle("key", "ساخت کد لایسنس")
                Text("کاربر با واردکردن کد، اشتراک پنلش به‌اندازه‌ی مدت کد تمدید می‌شود (روزهای باقی‌مانده حفظ می‌شود). هر کد فقط یک‌بار قابل استفاده است. ورزشکار عادی با کد «ورزشکار پرو» به پرو ارتقا می‌یابد؛ بقیه نقش‌ها فقط کد هم‌نوع خودشان را می‌پذیرند.", color = PetroColors.TextDim, fontSize = 12.5.sp)
                Text("نوع کاربری", color = PetroColors.Brand, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                ChipRow(LICENSE_ROLES, { role == it }) { role = it }
                Text("مدت", color = PetroColors.Brand, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                ChipRow(LICENSE_MONTHS.map { it.first.toString() to it.second }, { months == it }) { months = it }
                Text("تعداد", color = PetroColors.Brand, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = count, onValueChange = { count = Formatters.normalizeDigits(it).filter { c -> c.isDigit() }.take(3) },
                    singleLine = true, colors = petroFieldColors(), modifier = Modifier.fillMaxWidth(),
                    textStyle = TextStyle(color = PetroColors.Text, fontSize = 14.sp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                Text("یادداشت (اختیاری)", color = PetroColors.Brand, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = note, onValueChange = { note = it.take(200) }, singleLine = true,
                    colors = petroFieldColors(), modifier = Modifier.fillMaxWidth(),
                    textStyle = TextStyle(color = PetroColors.Text, fontSize = 14.sp),
                    placeholder = { Text("مثلاً: فروش به آقای رضایی", color = PetroColors.TextMute, fontSize = 14.sp) },
                )
                PrimaryButton(
                    if (busy) "در حال ساخت…" else "تولید کد", icon = "wand", enabled = !busy, modifier = Modifier.fillMaxWidth(),
                    onClick = { vm.create(role, months.toInt(), (count.toIntOrNull() ?: 1).coerceIn(1, 100), note.trim()) },
                )
                if (lastCodes.isNotEmpty()) {
                    Text("کدهای ساخته‌شده", color = PetroColors.TextDim, fontSize = 12.5.sp)
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(lastCodes.joinToString("\n"), color = PetroColors.Text, fontSize = 14.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                    }
                    SecondaryButton("کپی همه", icon = "copy", onClick = { copy(lastCodes.joinToString("\n")) })
                }
            }
        }

        // ----- فهرست کدها -----
        PetroCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LicTitle("list-details", "کدها")
                Text("${Formatters.fa(unused.toString())} استفاده‌نشده · ${Formatters.fa(used.toString())} استفاده‌شده", color = PetroColors.TextDim, fontSize = 12.5.sp)
                ChipRow(listOf("all" to "همه", "unused" to "استفاده‌نشده", "used" to "استفاده‌شده"), { filter == it }) { vm.setFilter(it) }
                if (codes.isEmpty()) {
                    Text("کدی وجود ندارد", color = PetroColors.TextDim, fontSize = 13.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                }
                codes.forEach { c -> LicenseCodeRow(c, onCopy = { copy(c.code) }, onDelete = { vm.delete(c.id) }) }
            }
        }
    }
}

@Composable
private fun LicenseCodeRow(c: LicenseCodeDto, onCopy: () -> Unit, onDelete: () -> Unit) {
    val usedBy = c.redeemedBy != null
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Text(c.code, color = PetroColors.Text, fontSize = 15.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
        }
        val mFa = LICENSE_MONTHS.firstOrNull { it.first == c.months }?.second ?: "${c.months} ماهه"
        Text(
            "${c.roleFa ?: c.role} • $mFa" + (if (c.price > 0) " • ${formatPanelPlanPrice(c.price)}" else "") + (c.createdAt?.let { " • ${Formatters.isoToJalaliNumeric(it)}" } ?: ""),
            color = PetroColors.TextDim, fontSize = 12.sp,
        )
        if (!c.note.isNullOrBlank()) Text(c.note, color = PetroColors.TextDim, fontSize = 12.sp)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                if (usedBy) "استفاده‌شده: ${c.redeemedByName ?: c.redeemedBy}" + (c.redeemedAt?.let { " · ${Formatters.isoToJalaliNumeric(it)}" } ?: "") else "استفاده‌نشده",
                color = if (usedBy) PetroColors.Green else PetroColors.Brand, fontSize = 12.sp, fontWeight = FontWeight.Bold,
            )
            Row {
                TextButton(onClick = onCopy) { Text("کپی", color = PetroColors.Brand, fontSize = 12.5.sp) }
                if (!usedBy) TextButton(onClick = onDelete) { Text("حذف", color = PetroColors.Red, fontSize = 12.5.sp) }
            }
        }
    }
}
