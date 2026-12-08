package ir.petropro.app.ui.screens

import ir.petropro.app.ui.components.PageTitle
import ir.petropro.app.ui.theme.PetroSpace
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.petropro.app.core.aiAuditKindLabel
import ir.petropro.app.core.aiAuditResponseText
import ir.petropro.app.network.AiAuditItemDto
import ir.petropro.app.ui.AiAuditScreenViewModel
import ir.petropro.app.ui.ViewModelFactory
import ir.petropro.app.ui.components.PetroCard
import ir.petropro.app.ui.components.Pill
import ir.petropro.app.ui.components.TablerIcon
import ir.petropro.app.ui.theme.PetroColors

/**
 * «بازرسیِ AI Coach» (مدیر) — RENDERERS.ai_audit وب (app_js.js:1666):
 * فهرستِ اخیرِ تعامل‌های AI Coach (GET /api/ai-coach/audit، حداکثر ۵۰ ردیف)؛
 * هر ردیف: نام کاربر + برچسب نوع (چتِ ورزشکار / توضیحِ پیشنهاد / دستیارِ مربی) +
 * تاریخِ خام + سوال + پاسخ (پاسخِ خالی «—»). وقتی ردیفی نیست:
 * «هنوز تعاملی با AI Coach ثبت نشده.». فیلد model سرور را وب نشان نمی‌دهد، پس اینجا هم نیست.
 */
@Composable
fun AiAuditScreen(factory: ViewModelFactory) {
    val vm: AiAuditScreenViewModel = viewModel(factory = factory)
    val items by vm.items.collectAsStateWithLifecycle()
    val loading by vm.loading.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(error) {
        error?.let { Toast.makeText(context, it, Toast.LENGTH_LONG).show(); vm.consumeError() }
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(PetroSpace.PageSide, PetroSpace.PageTop, PetroSpace.PageSide, 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TablerIcon("shield-check", tint = PetroColors.Brand, size = 26.dp)
                PageTitle("shield-check", "بازرسیِ AI Coach")
            }
        }
        if (loading && items.isEmpty()) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    CircularProgressIndicator(color = PetroColors.Brand)
                }
            }
        } else if (error != null && items.isEmpty()) {
            item {
                Column(
                    Modifier.fillMaxWidth().padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    TablerIcon("alert-circle", tint = PetroColors.TextDim, size = 32.dp)
                    Text(error ?: "خطایی رخ داد", color = PetroColors.TextDim, fontSize = 14.sp)
                }
            }
        } else if (items.isEmpty()) {
            item {
                Column(
                    Modifier.fillMaxWidth().padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    TablerIcon("mood-empty", tint = PetroColors.TextDim, size = 32.dp)
                    Text("هنوز تعاملی با AI Coach ثبت نشده.", color = PetroColors.TextDim, fontSize = 14.sp)
                }
            }
        } else {
            items(items) { item -> AiAuditItemCard(item) }
        }
    }
}

/** یک ردیفِ بازرسی (.ai-audit-item وب، css.css:1184): سربرگ + سوال + پاسخ. */
@Composable
private fun AiAuditItemCard(item: AiAuditItemDto) {
    PetroCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(item.who, color = PetroColors.Text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Pill(aiAuditKindLabel(item.kind), PetroColors.Brand)
                Spacer(Modifier.weight(1f))
                Text(item.createdAt, color = PetroColors.TextDim, fontSize = 10.5.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TablerIcon("user", tint = PetroColors.TextDim, size = 16.dp)
                Text(item.question, color = PetroColors.TextDim, fontSize = 12.sp, lineHeight = 20.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TablerIcon("sparkles", tint = PetroColors.TextDim, size = 16.dp)
                Text(aiAuditResponseText(item.response), color = PetroColors.Text, fontSize = 12.sp, lineHeight = 20.sp)
            }
        }
    }
}
