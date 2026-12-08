package ir.petropro.app.ui.screens

import ir.petropro.app.ui.theme.PetroSpace
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.petropro.app.core.Formatters
import ir.petropro.app.core.recommendationReasons
import ir.petropro.app.core.recommendationValueLine
import ir.petropro.app.domain.RecLabels
import ir.petropro.app.network.RecItemDto
import ir.petropro.app.ui.RecommendationsViewModel
import ir.petropro.app.ui.ViewModelFactory
import ir.petropro.app.ui.components.EmptyState
import ir.petropro.app.ui.components.PetroCard
import ir.petropro.app.ui.components.Pill
import ir.petropro.app.ui.components.PrimaryButton
import ir.petropro.app.ui.components.SecondaryButton
import ir.petropro.app.ui.components.TablerIcon
import ir.petropro.app.ui.components.petroFieldColors
import ir.petropro.app.ui.theme.PetroColors
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/** برچسبِ سبدِ وب (rec-bucket): شمارنده‌ی خام + برچسب؛ سبدِ فعال پررنگ‌تر است. */
@Composable
private fun RowScope.BucketPill(bucket: String, count: Int, filter: String?, onClick: () -> Unit) {
    val color = when (bucket) {
        "ready" -> PetroColors.Green
        "maintain" -> PetroColors.Brand
        "recovery_low" -> PetroColors.Red
        "need_review" -> PetroColors.Yellow
        else -> PetroColors.Brand
    }
    Pill(
        "${RecLabels.bucket(bucket)}: $count",
        if (filter == null || filter == bucket) color else PetroColors.TextMute,
        Modifier.weight(1f).clickable(onClick = onClick),
    )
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
    // فیلتر سبد وب (rec-bucket): ضربه روی یک سبد فقط همان سبد را نشان می‌دهد؛ ضربه‌ی دوباره برمی‌گرداند
    var filter by remember { mutableStateOf<String?>(null) }
    val data = ui.data
    val visibleItems = (data?.items.orEmpty()).let { items ->
        if (filter == null) items else items.filter { it.bucket == filter }
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(PetroSpace.PageSide, PetroSpace.PageTop, PetroSpace.PageSide, 110.dp),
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
                    // شمارنده‌ها عین وب خام (لاتین)‌اند؛ ضربه سبد را فیلتر می‌کند
                    BucketPill("ready", data.counts.ready, filter) { filter = if (filter == "ready") null else "ready" }
                    BucketPill("maintain", data.counts.maintain, filter) { filter = if (filter == "maintain") null else "maintain" }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BucketPill("recovery_low", data.counts.recoveryLow, filter) { filter = if (filter == "recovery_low") null else "recovery_low" }
                    BucketPill("need_review", data.counts.needReview, filter) { filter = if (filter == "need_review") null else "need_review" }
                }
            }
        }
        items(data.deloadAlerts, key = { "dl-" + it.athleteId }) { a ->
            PetroCard(padding = 14) {
                // بنر Deload وب: «نام ورزشکار — Deload توصیه می‌شود» + پیام
                if (!a.athleteName.isNullOrBlank()) {
                    Text("${a.athleteName} — Deload توصیه می‌شود", fontWeight = FontWeight.Bold, color = PetroColors.Text)
                }
                if (!a.message.isNullOrBlank()) Text(a.message, color = PetroColors.TextDim, fontSize = 13.sp)
            }
        }
        if (visibleItems.isEmpty()) item { EmptyState("پیشنهاد بدون تصمیمی وجود ندارد.") }
        items(visibleItems, key = { it.id }) { r ->
            var showWhy by remember { mutableStateOf(false) }
            PetroCard(padding = 14) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (!r.athleteName.isNullOrBlank()) Text(r.athleteName, color = PetroColors.TextDim, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    if (r.notifyCoach) TablerIcon("flag-3", tint = PetroColors.Yellow, size = 16.dp)
                }
                Text(r.exerciseName, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = PetroColors.Text)
                Pill(RecLabels.type(r.type), bucketColor(r.bucket))
                // خط مقدار وب فقط وقتی مقدارِ قدیم و پیشنهاد فرق دارند
                recommendationValueLine(r.oldValue, r.recommendedValue)?.let {
                    Text(it, color = PetroColors.Text, fontSize = 14.sp)
                }
                val reasons = recommendationReasons(r.reason)
                if (reasons.isNotEmpty()) {
                    TextButton(onClick = { showWhy = !showWhy }) {
                        Text(if (showWhy) "پنهان‌کردن دلیل" else "چرا؟", color = PetroColors.Brand, fontSize = 13.sp)
                    }
                    if (showWhy) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            reasons.forEach { line ->
                                Text("• $line", color = PetroColors.TextDim, fontSize = 13.sp)
                            }
                        }
                    }
                }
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
