package ir.petropro.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.petropro.app.core.setRecordShowsPendingRow
import ir.petropro.app.core.setRecordTitle
import ir.petropro.app.core.setRecordValueText
import ir.petropro.app.database.SetLogEntity
import ir.petropro.app.ui.theme.PetroColors

/**
 * مودال سوابق ست وب (openSetRecordModal در app_js.js:1003) — یک مودال مشترک برای
 * هر دو جایی که تیکِ یک ستِ ثبت‌شده زده می‌شود:
 *
 * - نمای تمرین (RENDERERS._myprogramTraining، app_js.js:7805): ضربه روی تیک،
 *   همین مودال را باز می‌کند و «حذف این ست» با submitSetChange(..., false, ...)
 *   ست را برمی‌دارد (در حالت عادی POST /api/sets/toggle، آفلاین در صف می‌رود).
 * - ویرایش هفته (همان رندرر با editWeekId): حذف با POST /api/weeks/{id}/toggle.
 *
 * ردیف‌ها عین وب‌اند: «وزنه × تکرار» + RPE + زمان ست + کالری + یادداشت، و وقتی
 * ست هنوز به سرور تأیید نشده (pending) ردیف «وضعیت: در صف همگام‌سازی»
 * (app_js.js:1023؛ در اندروید SetLogEntity.dirty).
 */
@Composable
fun SetRecordDialog(
    setNumber: Int,
    log: SetLogEntity?,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PetroColors.Panel,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TablerIcon("list-check", tint = PetroColors.Brand, size = 20.dp)
                Text(setRecordTitle(setNumber), color = PetroColors.Text)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SetRecordRow("weight", "وزنه × تکرار", setRecordValueText(log?.weightKg, log?.repsDone))
                log?.rpe?.let { SetRecordRow("gauge", "RPE", it.toString()) }
                log?.setTimeSeconds?.let { SetRecordRow("clock", "زمان ست", "$it ثانیه") }
                log?.calories?.let { SetRecordRow("flame", "کالری", "$it kcal") }
                log?.note?.let { SetRecordRow("notes", "یادداشت", it) }
                if (setRecordShowsPendingRow(log?.dirty == true)) {
                    SetRecordRow("cloud-off", "وضعیت", "در صف همگام‌سازی")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDelete) { Text("حذف این ست", color = PetroColors.Red) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("بستن", color = PetroColors.Brand) }
        },
    )
}

/** یک ردیف مودال سوابق ست وب (.setrec-row): برچسبِ آیکون‌دار + مقدار */
@Composable
private fun SetRecordRow(icon: String, label: String, value: String) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TablerIcon(icon, tint = PetroColors.TextDim, size = 16.dp)
        Text(label, color = PetroColors.TextDim, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Text(value, color = PetroColors.Text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}
