package ir.petropro.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.petropro.app.core.Formatters
import ir.petropro.app.domain.RecLabels
import ir.petropro.app.network.RecItemDto
import ir.petropro.app.ui.RecommendationsViewModel
import ir.petropro.app.ui.ViewModelFactory
import ir.petropro.app.ui.components.EmptyState
import ir.petropro.app.ui.components.PetroCard
import ir.petropro.app.ui.components.Pill
import ir.petropro.app.ui.components.PrimaryButton
import ir.petropro.app.ui.components.SecondaryButton
import ir.petropro.app.ui.components.petroFieldColors
import ir.petropro.app.ui.theme.PetroColors
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

private fun show(el: JsonElement?): String {
    val p = el as? JsonPrimitive ?: return "—"
    val raw = p.contentOrNull ?: return "—"
    return raw.toDoubleOrNull()?.let { Formatters.faNum(it, 1) } ?: Formatters.fa(raw)
}

private fun bucketColor(bucket: String) = when (bucket) {
    "ready" -> PetroColors.Green
    "recovery_low" -> PetroColors.Red
    "need_review" -> PetroColors.Yellow
    else -> PetroColors.Brand
}

/** «پیشنهادهای هوشمند» — برای ورزشکار پرو (خودش)، مربی و مدیر (ورزشکاران زیرمجموعه). تصمیم‌ها آفلاین هم ثبت می‌شوند. */
@Composable
fun RecommendationsScreen(factory: ViewModelFactory) {
    val vm: RecommendationsViewModel = viewModel(factory = factory)
    val ui by vm.ui.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<RecItemDto?>(null) }
    var editText by remember { mutableStateOf("") }
    val data = ui.data

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (data == null) {
            item { EmptyState("هنوز پیشنهادی دریافت نشده است. پس از اتصال به اینترنت همگام‌سازی کنید.") }
            return@LazyColumn
        }
        ui.fetchedAt?.let { item { Text("آخرین به‌روزرسانی: ${Formatters.jalaliDateTime(it)}", color = PetroColors.TextMute, fontSize = 12.sp) } }
        item {
            PetroCard {
                Text("پیشنهادهای در انتظار تصمیم", fontWeight = FontWeight.Bold, color = PetroColors.Text)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Pill("${RecLabels.bucket("ready")}: ${Formatters.fa(data.counts.ready.toString())}", PetroColors.Green)
                    Pill("${RecLabels.bucket("maintain")}: ${Formatters.fa(data.counts.maintain.toString())}", PetroColors.Brand)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Pill("${RecLabels.bucket("recovery_low")}: ${Formatters.fa(data.counts.recoveryLow.toString())}", PetroColors.Red)
                    Pill("${RecLabels.bucket("need_review")}: ${Formatters.fa(data.counts.needReview.toString())}", PetroColors.Yellow)
                }
            }
        }
        items(data.deloadAlerts, key = { "dl-" + it.athleteId }) { a ->
            PetroCard(padding = 14) {
                Pill("هشدار ریکاوری (Deload)", PetroColors.Red)
                if (!a.athleteName.isNullOrBlank()) Text(a.athleteName, fontWeight = FontWeight.Bold, color = PetroColors.Text)
                if (!a.message.isNullOrBlank()) Text(a.message, color = PetroColors.TextDim, fontSize = 13.sp)
            }
        }
        if (data.items.isEmpty()) item { EmptyState("پیشنهاد بدون تصمیمی وجود ندارد.") }
        items(data.items, key = { it.id }) { r ->
            PetroCard(padding = 14) {
                if (!r.athleteName.isNullOrBlank()) Text(r.athleteName, color = PetroColors.TextDim, fontSize = 12.sp)
                Text(r.exerciseName, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = PetroColors.Text)
                Pill(RecLabels.type(r.type), bucketColor(r.bucket))
                Text("مقدار فعلی: ${show(r.oldValue)}  ←  پیشنهاد: ${show(r.recommendedValue)}", color = PetroColors.Text, fontSize = 14.sp)
                if (!r.reason.isNullOrBlank()) Text(r.reason, color = PetroColors.TextDim, fontSize = 13.sp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PrimaryButton("تأیید", onClick = { vm.decide(r, "accepted") }, modifier = Modifier.weight(1f))
                    SecondaryButton("ویرایش", onClick = {
                        editing = r
                        editText = (r.recommendedValue as? JsonPrimitive)?.contentOrNull?.toDoubleOrNull()?.let { Formatters.weight(it) }.orEmpty()
                    }, modifier = Modifier.weight(1f))
                    SecondaryButton("رد", onClick = { vm.decide(r, "rejected") }, modifier = Modifier.weight(1f))
                }
            }
        }
    }

    editing?.let { item ->
        AlertDialog(
            onDismissRequest = { editing = null },
            containerColor = PetroColors.Panel,
            title = { Text("ویرایش مقدار پیشنهادی", color = PetroColors.Text) },
            text = {
                OutlinedTextField(
                    editText, { editText = it }, singleLine = true, label = { Text("مقدار جدید") }, colors = petroFieldColors(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val v = Formatters.normalizeDigits(editText).toDoubleOrNull()
                    if (v != null) {
                        vm.decide(item, "modified", v)
                        editing = null
                    }
                }) { Text("ثبت", color = PetroColors.Brand) }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("انصراف", color = PetroColors.TextDim) } },
        )
    }
}
