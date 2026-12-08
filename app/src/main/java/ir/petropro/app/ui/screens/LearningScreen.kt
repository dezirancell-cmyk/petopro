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
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.petropro.app.core.formatKg
import ir.petropro.app.core.learningTierLabel
import ir.petropro.app.network.LearningHistoryRowDto
import ir.petropro.app.network.LearningInsightsDto
import ir.petropro.app.ui.LearningScreenViewModel
import ir.petropro.app.ui.ViewModelFactory
import ir.petropro.app.ui.components.PetroCard
import ir.petropro.app.ui.components.Pill
import ir.petropro.app.ui.components.PrimaryButton
import ir.petropro.app.ui.components.SecondaryButton
import ir.petropro.app.ui.components.TablerIcon
import ir.petropro.app.ui.components.petroFieldColors
import ir.petropro.app.ui.theme.PetroColors

/**
 * «یادگیریِ داده‌محور» (مدیر) — RENDERERS.learning وب (app_js.js:1803):
 * کارت «افزایشِ وزنه» (نشان وضعیت داده + آمار میانگین/میانه/انحرافِ‌معیار/Outlier +
 * مقدارِ فعلیِ سیستم + بازه + پیشنهادِ داده‌محور)، ردیف اعمالِ دستی (مقدارِ دلخواه
 * + اعمالِ دستی + بازگشت به پیش‌فرض)، جدول تصمیم‌ها (نوع/پذیرفته/ویرایش‌شده/ردشده/
 * نرخِ پذیرش)، و تاریخچه‌ی تغییراتِ Configuration (با اولین بازشدن بارگذاری می‌شود).
 * اعداد مثل وب خام (رقم لاتین) نمایش داده می‌شوند.
 */
@Composable
fun LearningScreen(factory: ViewModelFactory) {
    val vm: LearningScreenViewModel = viewModel(factory = factory)
    val insights by vm.insights.collectAsStateWithLifecycle()
    val loading by vm.loading.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val notice by vm.notice.collectAsStateWithLifecycle()
    val history by vm.history.collectAsStateWithLifecycle()
    val historyLoading by vm.historyLoading.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var manualText by remember { mutableStateOf("") }
    var historyOpen by remember { mutableStateOf(false) }

    LaunchedEffect(notice) {
        notice?.let { Toast.makeText(context, it, Toast.LENGTH_SHORT).show(); vm.consumeNotice() }
    }
    LaunchedEffect(error) {
        error?.let { Toast.makeText(context, it, Toast.LENGTH_LONG).show(); vm.consumeError() }
    }

    // مقدارِ اولیه‌ی ورودی دستی = مقدارِ فعلیِ سیستم (مثل وب که value را پر می‌کند)؛
    // پس از هر اعمال/بازگشت، با مقدارِ تازه به‌روز می‌شود.
    val currentValue = insights?.weightIncrement?.currentValue
    LaunchedEffect(currentValue) {
        if (currentValue != null) manualText = formatKg(currentValue)
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(PetroSpace.PageSide, PetroSpace.PageTop, PetroSpace.PageSide, 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TablerIcon("chart-dots", tint = PetroColors.Brand, size = 26.dp)
                PageTitle("chart-dots", "یادگیریِ داده‌محور")
            }
        }
        // insights یک StateFlow است و smart cast روی آن ممکن نیست؛ اول در متغیر محلی
        // می‌گیریم تا در شاخه‌ی else غیرnull باشد.
        val ins = insights
        if (loading && ins == null) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    CircularProgressIndicator(color = PetroColors.Brand)
                }
            }
        } else if (ins == null) {
            item {
                Column(
                    Modifier.fillMaxWidth().padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    TablerIcon("alert-circle", tint = PetroColors.TextDim, size = 32.dp)
                    Text(error ?: "خطایی رخ داد", color = PetroColors.TextDim, fontSize = 14.sp)
                }
            }
        } else {
            val wi = ins.weightIncrement
            item {
                PetroCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        val tierColor = when (wi.sampleTier) {
                            "gathering" -> PetroColors.Yellow
                            "reliable" -> PetroColors.Green
                            else -> PetroColors.TextDim
                        }
                        Pill(
                            "${learningTierLabel(wi.sampleTier)} (${wi.sampleSize} نمونه، حداقلِ لازم ${wi.reliableThreshold})",
                            tierColor,
                        )
                        if (wi.stats != null) {
                            val s = wi.stats
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                StatCell("میانگین", "${formatKg(s.mean)} kg", Modifier.weight(1f))
                                StatCell("میانه", "${formatKg(s.median)} kg", Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                StatCell("انحرافِ‌معیار", formatKg(s.std), Modifier.weight(1f))
                                StatCell("Outlierِ کنارگذاشته‌شده", "${s.outliersRemoved} از ${s.n}", Modifier.weight(1f))
                            }
                        } else {
                            Text(
                                "هنوز هیچ تصمیمِ «افزایشِ وزنه»‌ای پذیرفته/ویرایش نشده.",
                                color = PetroColors.TextDim, fontSize = 13.sp,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("مقدارِ فعلیِ سیستم:", color = PetroColors.TextDim, fontSize = 13.sp)
                            Text(
                                "${formatKg(wi.currentValue)} kg",
                                color = PetroColors.Text, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                            )
                            Text(
                                "(بازه: ${formatKg(wi.limits.min)} تا ${formatKg(wi.limits.max)}، گامِ ${formatKg(wi.limits.step)})",
                                color = PetroColors.TextDim, fontSize = 12.sp,
                            )
                        }
                        if (wi.suggestion != null) {
                            val sug = wi.suggestion
                            Box(
                                Modifier.fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(PetroColors.Yellow.copy(alpha = 0.08f))
                                    .padding(12.dp),
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        TablerIcon("bulb", tint = PetroColors.Yellow, size = 18.dp)
                                        Text("پیشنهادِ داده‌محور", color = PetroColors.Text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Text(sug.note, color = PetroColors.TextDim, fontSize = 13.sp)
                                    Text(
                                        "پیشنهادی: ${formatKg(sug.suggestedValue)} kg",
                                        color = PetroColors.Text, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                                    )
                                    PrimaryButton(
                                        "اعمالِ این مقدار",
                                        onClick = { vm.apply(sug.suggestedValue, "پذیرفتنِ پیشنهادِ داده‌محور") },
                                        modifier = Modifier,
                                    )
                                }
                            }
                        } else if (wi.sampleTier != "reliable") {
                            Text(
                                "با رسیدنِ نمونه‌ها به ${wi.reliableThreshold}، اگر اختلافِ معناداری با مقدارِ فعلی دیده شود، اینجا پیشنهاد نشان داده می‌شود.",
                                color = PetroColors.TextDim, fontSize = 13.sp,
                            )
                        }
                        OutlinedTextField(
                            value = manualText,
                            onValueChange = { manualText = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            colors = petroFieldColors(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            placeholder = { Text("مقدارِ دلخواه (kg)", color = PetroColors.TextDim) },
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            PrimaryButton(
                                "اعمالِ دستی",
                                onClick = {
                                    val v = manualText.trim().toDoubleOrNull()
                                    if (v == null) {
                                        Toast.makeText(context, "یک عددِ معتبر وارد کن", Toast.LENGTH_SHORT).show()
                                    } else {
                                        vm.apply(v, "تنظیمِ دستیِ ادمین")
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            )
                            SecondaryButton(
                                "بازگشت به پیش‌فرض",
                                onClick = { vm.reset() },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
            if (ins.totalDecisions > 0) {
                item {
                    PetroCard {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            DecisionsRow(
                                "نوعِ پیشنهاد", "پذیرفته", "ویرایش‌شده", "ردشده", "نرخِ پذیرش",
                                header = true,
                            )
                            ins.typeStats.forEach { t ->
                                DecisionsRow(
                                    t.label, t.accepted.toString(), t.modified.toString(), t.rejected.toString(),
                                    t.acceptRate?.let { "$it٪" } ?: "—",
                                )
                            }
                        }
                    }
                }
            } else {
                item {
                    Column(
                        Modifier.fillMaxWidth().padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        TablerIcon("mood-empty", tint = PetroColors.TextDim, size = 32.dp)
                        Text(
                            "هنوز هیچ تصمیمِ بسته‌شده‌ای (Accept/Modify/Reject) ثبت نشده.",
                            color = PetroColors.TextDim, fontSize = 14.sp, textAlign = TextAlign.Center,
                        )
                    }
                }
            }
            item {
                TextButton(
                    onClick = {
                        historyOpen = !historyOpen
                        if (historyOpen) vm.loadHistory()
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    TablerIcon("history", tint = PetroColors.TextDim, size = 18.dp)
                    Spacer(Modifier.size(4.dp))
                    Text("تاریخچه‌ی تغییراتِ Configuration", color = PetroColors.Text)
                    Spacer(Modifier.size(4.dp))
                    TablerIcon(if (historyOpen) "chevron-up" else "chevron-down", tint = PetroColors.TextDim, size = 16.dp)
                }
            }
            if (historyOpen) {
                if (historyLoading) {
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                            CircularProgressIndicator(color = PetroColors.Brand)
                        }
                    }
                } else if (history.isEmpty()) {
                    item {
                        Text(
                            "تاریخچه‌ای ثبت نشده",
                            color = PetroColors.TextDim, fontSize = 13.sp,
                            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                        )
                    }
                } else {
                    items(history) { h ->
                        HistoryRow(h)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(label, color = PetroColors.TextDim, fontSize = 12.sp)
        Text(value, color = PetroColors.Text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun DecisionsRow(
    type: String,
    accepted: String,
    modified: String,
    rejected: String,
    acceptRate: String,
    header: Boolean = false,
) {
    val color = if (header) PetroColors.TextDim else PetroColors.Text
    val weight = if (header) FontWeight.Normal else FontWeight.Bold
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(type, color = color, fontSize = 12.sp, fontWeight = weight, modifier = Modifier.weight(1.4f))
        Text(accepted, color = color, fontSize = 12.sp, fontWeight = weight, textAlign = TextAlign.Center, modifier = Modifier.weight(0.7f))
        Text(modified, color = color, fontSize = 12.sp, fontWeight = weight, textAlign = TextAlign.Center, modifier = Modifier.weight(0.7f))
        Text(rejected, color = color, fontSize = 12.sp, fontWeight = weight, textAlign = TextAlign.Center, modifier = Modifier.weight(0.7f))
        Text(acceptRate, color = color, fontSize = 12.sp, fontWeight = weight, textAlign = TextAlign.Center, modifier = Modifier.weight(0.8f))
    }
}

@Composable
private fun HistoryRow(h: LearningHistoryRowDto) {
    PetroCard {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                "${h.changedByName}: ${formatKg(h.oldValue ?: Double.NaN)} → ${formatKg(h.newValue ?: Double.NaN)} kg" +
                    (h.reason?.let { " — $it" } ?: "") +
                    (h.sampleSize?.let { " ($it نمونه)" } ?: ""),
                color = PetroColors.Text, fontSize = 13.sp,
            )
            if (h.changedAt.isNotBlank()) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(h.changedAt, color = PetroColors.TextDim, fontSize = 12.sp, textAlign = TextAlign.Start)
                }
            }
        }
    }
}
