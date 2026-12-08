package ir.petropro.app.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.petropro.app.core.AppContainer
import ir.petropro.app.data.Loaded
import ir.petropro.app.ui.AiCoachViewModel
import ir.petropro.app.ui.ViewModelFactory
import ir.petropro.app.ui.components.Banner
import ir.petropro.app.ui.components.EmptyState
import ir.petropro.app.ui.components.PetroCard
import ir.petropro.app.ui.components.PrimaryButton
import ir.petropro.app.ui.components.petroFieldColors
import ir.petropro.app.ui.theme.PetroColors
import kotlinx.coroutines.launch

/** AI Coach: **فقط آنلاین** (پاسخ را سرور می‌سازد). تاریخچه‌ی قبلی آفلاین هم نمایش داده می‌شود. */
@Composable
fun AiCoachScreen(container: AppContainer, factory: ViewModelFactory) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val vm: AiCoachViewModel = viewModel(factory = factory)
    val ui by vm.ui.collectAsStateWithLifecycle()
    val online by container.networkMonitor.isOnline.collectAsStateWithLifecycle()
    var question by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    LaunchedEffect(ui.history.size) { if (ui.history.isNotEmpty()) listState.scrollToItem(ui.history.size - 1) }

    Column(Modifier.fillMaxSize().imePadding()) {
        Banner("AI Coach فقط با اینترنت پاسخ می‌دهد؛ گفتگوهای قبلی بدون اینترنت هم نمایش داده می‌شوند.", PetroColors.Brand)
        if (!ui.enabled) {
            EmptyState("AI Coach توسط مدیر غیرفعال شده است.")
            return@Column
        }
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(), state = listState,
            contentPadding = PaddingValues(PetroSpace.PageSide, PetroSpace.PageTop, PetroSpace.PageSide, 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (ui.history.isEmpty()) item { EmptyState("هنوز گفتگویی نداشته‌اید. سؤال خود را درباره‌ی تمرین و پیشرفتتان بپرسید.") }
            items(ui.history) { h ->
                PetroCard(padding = 14) {
                    Text(h.question, color = PetroColors.Brand, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(h.response, color = PetroColors.Text, fontSize = 14.sp)
                }
            }
            if (sending) item { Text("در حال دریافت پاسخ…", color = PetroColors.TextDim, fontSize = 13.sp) }
        }
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                question, { if (it.length <= 500) question = it }, modifier = Modifier.weight(1f),
                placeholder = { Text(if (online) "سؤال شما (حداکثر ۵۰۰ نویسه)" else "برای پرسیدن به اینترنت وصل شوید") },
                enabled = online && !sending, colors = petroFieldColors(), maxLines = 4,
            )
            PrimaryButton("ارسال", enabled = online && !sending && question.isNotBlank(), onClick = {
                val q = question.trim()
                sending = true
                scope.launch {
                    when (val r = vm.ask(q)) {
                        is Loaded.Data -> question = ""
                        is Loaded.Offline -> Toast.makeText(context, "اتصال به سرور برقرار نشد", Toast.LENGTH_LONG).show()
                        is Loaded.Failure -> Toast.makeText(context, r.message, Toast.LENGTH_LONG).show()
                    }
                    sending = false
                }
            })
        }
    }
}
