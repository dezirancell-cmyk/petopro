package ir.petropro.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.petropro.app.core.Formatters
import ir.petropro.app.core.fmtMembership
import ir.petropro.app.network.UserDto
import ir.petropro.app.ui.theme.PetroColors

/**
 * مودال تایید ثبت حضور سریع (openCheckinConfirm در app_js.js:4385):
 * اشتراکِ باقی‌مانده + تاریخ و ساعت تهران + «با تایید، یک جلسه کسر می‌شود»؛
 * تایید → POST /api/users/{id}/checkin.
 */
@Composable
fun QuickCheckinConfirmDialog(user: UserDto, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PetroColors.Panel,
        title = { Text("ثبت حضور — ${user.fullName ?: user.username}", color = PetroColors.Text) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text("اشتراکِ باقی‌مانده", color = PetroColors.TextDim, fontSize = 12.sp)
                    Text(
                        fmtMembership(user), color = PetroColors.Brand,
                        fontSize = 16.sp, fontWeight = FontWeight.Bold,
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text("تاریخ و ساعت (تهران)", color = PetroColors.TextDim, fontSize = 12.sp)
                    Text(
                        Formatters.jalaliDateTime(System.currentTimeMillis()),
                        color = PetroColors.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    "با تایید، یک جلسه از اشتراکِ باقی‌مانده‌ی «${user.fullName ?: user.username}» کسر می‌شود.",
                    color = PetroColors.TextDim, fontSize = 12.sp, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text("تایید", color = PetroColors.Brand) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف", color = PetroColors.TextDim) }
        },
    )
}

/**
 * تاریخچه‌ی جلسات یک ورزشکار (openCheckinHistoryModal در app_js.js:4202؛ فقط
 * فهرست خواندنی — ویرایش/حذف ردیف‌ها فقط برای مدیر است).
 * checkin_at وب «YYYY-MM-DD HH:mm:ss» به‌وقت UTC است (fmtCheckinRow).
 */
fun formatCheckinAt(raw: String): String {
    // وب: «YYYY-MM-DD HH:mm:ss» به‌وقت UTC (fmtCheckinRow: replace(' ','T')+'Z').
    val normalized = raw.trim().replace(' ', 'T').let {
        if (it.endsWith('Z') || it.matches(Regex(".*[+-]\\d{2}:?\\d{2}$"))) it else "${it}Z"
    }
    val millis = runCatching { java.time.Instant.parse(normalized).toEpochMilli() }.getOrElse { null }
    return millis?.let { Formatters.jalaliDateTime(it) } ?: raw
}
