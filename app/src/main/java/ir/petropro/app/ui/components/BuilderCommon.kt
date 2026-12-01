package ir.petropro.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.petropro.app.core.Formatters
import ir.petropro.app.network.UserDto
import ir.petropro.app.ui.theme.PetroColors

/** استپر عددی کوچک (±) مثل استپرهای سازنده‌ی وب؛ valueIsPlaceholder یعنی مقدار خالی است
 *  و وب به‌جای عدد، جای‌نمای خاکستری (مثل «وزنه(kg)») نشان می‌دهد */
@Composable
fun StepperRow(
    label: String,
    value: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    modifier: Modifier = Modifier,
    minusEnabled: Boolean = true,
    valueIsPlaceholder: Boolean = false,
) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = PetroColors.TextDim, fontSize = 11.sp)
        Row(
            Modifier.clip(RoundedCornerShape(8.dp)).background(PetroColors.Panel2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.clickable(enabled = minusEnabled, onClick = onMinus).padding(horizontal = 10.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) { Text("−", color = if (minusEnabled) PetroColors.Text else PetroColors.TextMute, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
            Text(
                value,
                color = if (valueIsPlaceholder) PetroColors.TextMute else PetroColors.Text,
                fontSize = if (valueIsPlaceholder) 11.sp else 14.sp,
                fontWeight = if (valueIsPlaceholder) FontWeight.Normal else FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 2.dp),
            )
            Box(
                Modifier.clickable(onClick = onPlus).padding(horizontal = 10.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) { Text("+", color = PetroColors.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
        }
    }
}

/** استپر بدون برچسبِ سازنده‌ی وب (.item-req-number): «− مقدار +»؛ مقدار خالی = جای‌نمای خاکستری
 *  (مثل «وزنه(kg)»)؛ اعداد مثل ورودی‌های وب لاتین‌اند. */
@Composable
fun BuilderStepper(
    value: String,
    placeholder: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    modifier: Modifier = Modifier,
    minusEnabled: Boolean = true,
) {
    Row(
        modifier.clip(RoundedCornerShape(8.dp)).background(PetroColors.Panel2),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier.clickable(enabled = minusEnabled, onClick = onMinus).padding(horizontal = 10.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) { Text("−", color = if (minusEnabled) PetroColors.Text else PetroColors.TextMute, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
        Text(
            if (value.isBlank()) placeholder else value,
            color = if (value.isBlank()) PetroColors.TextMute else PetroColors.Text,
            fontSize = if (value.isBlank()) 11.sp else 14.sp,
            fontWeight = if (value.isBlank()) FontWeight.Normal else FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 2.dp),
        )
        Box(
            Modifier.clickable(onClick = onPlus).padding(horizontal = 10.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) { Text("+", color = PetroColors.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
    }
}

/** تصویر حرکت در کارت سازنده‌ی وب (.item-thumb-editable): نشان مداد گوشه‌ی بالا-راست تصویر؛
 *  ضربه روی تصویر = تغییر حرکت */
@Composable
fun ItemThumbWithEditBadge(
    imageUrl: String?,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier.size(56.dp, 68.dp).clip(RoundedCornerShape(13.dp)).background(Color(0xFFEEF1F6))
            .clickable(onClick = onEdit),
        contentAlignment = Alignment.Center,
    ) {
        AssetImage(
            imageUrl,
            Modifier.fillMaxWidth(),
            fallback = { TablerIcon("barbell", tint = PetroColors.TextMute, size = 24.dp) },
        )
        Box(
            Modifier.align(Alignment.TopEnd).size(28.dp, 26.dp)
                .clip(RoundedCornerShape(topStart = 0.dp, topEnd = 13.dp, bottomEnd = 0.dp, bottomStart = 11.dp))
                .background(PetroColors.Bg),
            contentAlignment = Alignment.Center,
        ) {
            TablerIcon("edit", tint = PetroColors.Brand, size = 14.dp)
        }
    }
}

/** دکمه‌ی گرم‌کردن وب (.item-warmup-toggle): ۲۸dp، فعال = شعله‌ی زرد با پس‌زمینه‌ی نارنجی */
@Composable
fun WarmupToggleButton(active: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.size(28.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (active) Color(0xFFFF8C3C).copy(alpha = 0.18f) else PetroColors.Panel2)
            .border(1.dp, if (active) PetroColors.Yellow else PetroColors.Border, RoundedCornerShape(8.dp))
            .clickable(onClick = onToggle),
        contentAlignment = Alignment.Center,
    ) {
        TablerIcon("flame", tint = if (active) PetroColors.Yellow else PetroColors.TextMute, size = 15.dp)
    }
}

/** دکمه‌ی حذف وب (.item-del): دایره‌ی قرمز ۳۴dp گوشه‌ی بالا-چپ کارت */
@Composable
fun ItemDeleteCircleButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.size(34.dp)
            .clip(RoundedCornerShape(99.dp))
            .background(PetroColors.Red.copy(alpha = 0.12f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        TablerIcon("trash", tint = PetroColors.Red, size = 16.dp)
    }
}

/** تجزیه‌ی بازه‌ی تکرار وب (parseRepsRange): "10-12" یا "10" → (شروع، پایان) */
fun parseRepsRange(reps: String?): Pair<Int, Int> {
    val parts = (reps ?: "").trim().split("-").mapNotNull { it.trim().toIntOrNull() }
    return when (parts.size) {
        0 -> 10 to 12
        1 -> parts[0] to parts[0]
        else -> parts[0] to parts[1]
    }
}

/** قالب‌بندی بازه‌ی تکرار (formatRepsRange وب): دو سر برابر → فقط یک عدد */
fun formatRepsRange(lo: Int, hi: Int): String = if (lo == hi) lo.toString() else "$lo-$hi"

/** جابه‌جایی هر دو سر بازه‌ی تکرار با هم (دکمه‌های ± وب) */
fun shiftRepsRange(reps: String?, delta: Int): String {
    val (lo, hi) = parseRepsRange(reps)
    val nlo = (lo + delta).coerceAtLeast(1)
    val nhi = (hi + delta).coerceAtLeast(nlo)
    return formatRepsRange(nlo, nhi)
}

/** انتخاب ورزشکار برای مربی/مدیر — همان select وب با پسوند (خودم)/(مربی) */
@Composable
fun AthletePicker(
    users: List<UserDto>,
    selectedId: Int?,
    myId: Int?,
    onSelect: (UserDto) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showDialog by remember { mutableStateOf(false) }
    val selected = users.firstOrNull { it.id == selectedId }
    Row(
        modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("ورزشکار:", color = PetroColors.TextDim, fontSize = 13.sp)
        Box(
            Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(PetroColors.Panel2)
                .clickable { showDialog = true }.padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Text(
                selected?.let { athleteLabel(it, myId) } ?: "انتخاب ورزشکار",
                color = PetroColors.Text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
            )
        }
    }
    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            containerColor = PetroColors.Panel,
            title = { Text("انتخاب ورزشکار", color = PetroColors.Text) },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(users, key = { it.id }) { u ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(PetroColors.Panel2)
                                .clickable { onSelect(u); showDialog = false }.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(athleteLabel(u, myId), color = PetroColors.Text, fontSize = 14.sp)
                            Text(u.roleFa ?: "", color = PetroColors.TextDim, fontSize = 12.sp)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showDialog = false }) { Text("بستن", color = PetroColors.Brand) } },
        )
    }
}

fun athleteLabel(u: UserDto, myId: Int?): String {
    val name = u.fullName?.takeIf { it.isNotBlank() } ?: u.username
    return when {
        myId != null && u.id == myId -> "$name (خودم)"
        u.role == "coach" -> "$name (مربی)"
        else -> name
    }
}

/** وزن نمایشی اعداد فارسی */
fun faNum(value: Double, digits: Int = 0): String = Formatters.faNum(value, digits)
