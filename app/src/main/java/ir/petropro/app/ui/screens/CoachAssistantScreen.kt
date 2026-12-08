package ir.petropro.app.ui.screens

import ir.petropro.app.ui.components.PageTitle
import ir.petropro.app.ui.theme.PetroSpace
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.petropro.app.core.AppContainer
import ir.petropro.app.core.COACH_ASSISTANT_DISCLAIMER
import ir.petropro.app.core.COACH_ASSISTANT_EMPTY_TEXT
import ir.petropro.app.core.COACH_ASSISTANT_MAX_QUESTION_LENGTH
import ir.petropro.app.core.COACH_ASSISTANT_PENDING_TEXT
import ir.petropro.app.core.COACH_ASSISTANT_SUGGESTED_PROMPTS
import ir.petropro.app.core.isCoachAssistantQuestionValid
import ir.petropro.app.data.Loaded
import ir.petropro.app.ui.CoachAssistantViewModel
import ir.petropro.app.ui.ViewModelFactory
import ir.petropro.app.ui.components.EmptyState
import ir.petropro.app.ui.components.PetroCard
import ir.petropro.app.ui.components.PrimaryButton
import ir.petropro.app.ui.components.TablerIcon
import ir.petropro.app.ui.components.petroFieldColors
import ir.petropro.app.ui.theme.PetroColors
import kotlinx.coroutines.launch

/**
 * «دستیارِ هوشمندِ مربی» (مربی/مدیر) — RENDERERS.ai_coach_assistant وب (app_js.js:1609):
 * همان زبانِ بصریِ چتِ ورزشکار (ai_coach) ولی رویِ خلاصه‌ی چندورزشکاری و Endpointِ جدا
 * (POST /api/ai-coach/coach-chat + GET /api/ai-coach/coach-history، app_py.py:7165/7209):
 * سربرگ + زیرعنوان وب، ۳ سوالِ پیشنهادی، ورودی (حداکثر ۵۰۰ نویسه، «سوالت را بنویس…»)،
 * حبابِ در حالِ انتظار «در حال بررسیِ ورزشکاران…»، حالتِ خالی «هنوز گفتگویی نداشتی.»،
 * و سلبِ مسئولیتِ وب در پایین. تاریخچه فقط ۲۰ ردیفِ اخیر است و — برخلاف چتِ ورزشکار —
 * کشِ آفلاین ندارد (هر بار زنده گرفته می‌شود)؛ پاسخ‌دهی فقط آنلاین است.
 */
@Composable
fun CoachAssistantScreen(container: AppContainer, factory: ViewModelFactory) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val vm: CoachAssistantViewModel = viewModel(factory = factory)
    val history by vm.history.collectAsStateWithLifecycle()
    val loading by vm.loading.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val enabled by vm.enabled.collectAsStateWithLifecycle()
    val online by container.networkMonitor.isOnline.collectAsStateWithLifecycle()
    var question by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    LaunchedEffect(history.size) { if (history.isNotEmpty()) listState.scrollToItem(history.size - 1) }
    LaunchedEffect(error) {
        error?.let { Toast.makeText(context, it, Toast.LENGTH_LONG).show(); vm.consumeError() }
    }

    fun send(q: String) {
        val trimmed = q.trim()
        if (!isCoachAssistantQuestionValid(trimmed) || sending) return
        sending = true
        scope.launch {
            when (val r = vm.ask(trimmed)) {
                is Loaded.Data -> question = ""
                is Loaded.Offline -> Toast.makeText(context, "اتصال به سرور برقرار نشد", Toast.LENGTH_LONG).show()
                is Loaded.Failure -> Toast.makeText(context, r.message, Toast.LENGTH_LONG).show()
            }
            sending = false
        }
    }

    // فاصله‌ی پایین تا منوی شناور روی کادر سؤال نیفتد
    Column(Modifier.fillMaxSize().padding(bottom = 100.dp).imePadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = PetroSpace.PageSide, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TablerIcon("sparkles", tint = PetroColors.Brand, size = 26.dp)
            PageTitle("sparkles", "دستیارِ هوشمندِ مربی")
        }
        Text(
            "سوال دربارهٔ وضعیتِ کلیِ ورزشکارانت بپرس — خلاصه از رویِ همان داده‌هایی‌ست که موتورهای اپ محاسبه کرده‌اند.",
            Modifier.fillMaxWidth().padding(horizontal = PetroSpace.PageSide),
            color = PetroColors.TextDim, fontSize = 13.sp, lineHeight = 20.sp,
        )
        if (!enabled) {
            EmptyState("AI Coach توسط مدیر غیرفعال شده است.")
            return@Column
        }
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(), state = listState,
            contentPadding = PaddingValues(PetroSpace.PageSide, PetroSpace.PageTop, PetroSpace.PageSide, 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (loading && history.isEmpty()) {
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                        CircularProgressIndicator(color = PetroColors.Brand)
                    }
                }
            } else if (history.isEmpty()) {
                item { EmptyState(COACH_ASSISTANT_EMPTY_TEXT) }
            }
            items(history) { h ->
                PetroCard(padding = 14) {
                    Text(h.question, color = PetroColors.Brand, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(h.response, color = PetroColors.Text, fontSize = 14.sp)
                }
            }
            if (sending) item { Text(COACH_ASSISTANT_PENDING_TEXT, color = PetroColors.TextDim, fontSize = 13.sp) }
        }
        LazyRow(
            Modifier.fillMaxWidth().padding(horizontal = PetroSpace.PageSide, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(COACH_ASSISTANT_SUGGESTED_PROMPTS) { prompt ->
                OutlinedButton(
                    onClick = { send(prompt) },
                    enabled = online && !sending,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(prompt, fontSize = 12.sp, color = PetroColors.Text)
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                question, { if (it.length <= COACH_ASSISTANT_MAX_QUESTION_LENGTH) question = it }, modifier = Modifier.weight(1f),
                placeholder = { Text(if (online) "سوالت را بنویس…" else "برای پرسیدن به اینترنت وصل شوید") },
                enabled = online && !sending, colors = petroFieldColors(), maxLines = 4,
            )
            PrimaryButton("ارسال", enabled = online && !sending && question.isNotBlank(), onClick = { send(question) })
        }
        Text(
            COACH_ASSISTANT_DISCLAIMER,
            Modifier.fillMaxWidth().padding(horizontal = PetroSpace.PageSide, vertical = 8.dp),
            color = PetroColors.TextDim, fontSize = 10.5.sp, textAlign = TextAlign.Center, lineHeight = 18.sp,
        )
    }
}
