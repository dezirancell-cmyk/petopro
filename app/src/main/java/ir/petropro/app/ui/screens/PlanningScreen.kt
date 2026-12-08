package ir.petropro.app.ui.screens

import ir.petropro.app.ui.theme.PetroSpace
import android.content.Intent
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.petropro.app.network.ApiJson
import ir.petropro.app.network.PlanningProgramDto
import ir.petropro.app.ui.PlanningViewModel
import ir.petropro.app.ui.ViewModelFactory
import ir.petropro.app.ui.components.EmptyState
import ir.petropro.app.ui.components.LimeButton
import ir.petropro.app.ui.components.SecondaryButton
import ir.petropro.app.ui.components.SectionTitle
import ir.petropro.app.ui.components.TablerIcon
import ir.petropro.app.ui.components.petroFieldColors
import ir.petropro.app.ui.theme.PetroColors
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import org.json.JSONObject

private const val PLANNING_ASSET_URL = "file:///android_asset/planning.html"

/**
 * شنونده‌ی پیام‌های planningState صفحه: صفحه در سطح بالایی WebView است (parent === window)،
 * پس postMessageهایش به window می‌رسد؛ فقط planningState به پل اندروید فرستاده می‌شود
 * (planningReady/planningInit را خودِ صفحه نادیده می‌گیرد و planningRequestState را لازم نداریم).
 */
private const val PLANNING_BRIDGE_JS = """
    (function() {
      if (window.__planningBridgeInstalled) return;
      window.__planningBridgeInstalled = true;
      window.addEventListener('message', function(ev) {
        var msg = ev.data;
        if (msg && typeof msg === 'object' && msg.type === 'planningState') {
          window.AndroidPlanning.onState(JSON.stringify(msg));
        }
      });
    })();
"""

private enum class NameDialogKind { CREATE, RENAME, DUPLICATE }

/** پل WebView — متدها در نخِ پس‌زمینه‌ی WebView صدا می‌شوند؛ onState در ViewModel امن است */
private class PlanningBridge(private val vm: PlanningViewModel) {
    @JavascriptInterface
    fun onState(json: String) {
        vm.onState(json)
    }
}

/** state برنامه‌ی فعال را با planningInit به صفحه می‌فرستد (مثل parent در وب) */
private fun sendPlanningInit(view: WebView, program: PlanningProgramDto, vm: PlanningViewModel) {
    val stateJson = ApiJson.instance.encodeToString(JsonObject.serializer(), program.data)
    val js = "window.postMessage({type:'planningInit', state: JSON.parse(${JSONObject.quote(stateJson)})}, '*');"
    view.evaluateJavascript(js) { vm.markInitSent(program.id, program.data) }
}

/** intent:// (زنگ هشدار) و بقیه‌ی schemeهای غیر http(s) را به بیرون از WebView می‌فرستد */
private fun handlePlanningUrl(view: WebView, url: String): Boolean {
    if (url.startsWith("http://") || url.startsWith("https://") || url.startsWith("file://")) return false
    return try {
        val intent = Intent.parseUri(url, Intent.URI_INTENT_SCHEME)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        view.context.startActivity(intent)
        true
    } catch (e: Exception) {
        true
    }
}

/**
 * «برنامه روزانه» — زیرتب «برنامه من» در وب (RENDERERS.myplanning): نوار ابزار با عنوان و
 * منوی مدیریت، ردیف تب‌های برنامه، و صفحه‌ی planning.html داخل WebView که state را با
 * planningInit می‌گیرد و هر ویرایش را با planningState (دیبانس ۵۰۰ میلی‌ثانیه‌ای صفحه) برمی‌گرداند.
 * با عوض‌شدن برنامه‌ی فعال، WebView از نو ساخته و بارگذاری می‌شود (مثل iframe وب)؛
 * تازه‌شدنِ کش بعد از ذخیره‌ی state صفحه را ریست نمی‌کند.
 */
@Composable
fun PlanningScreen(factory: ViewModelFactory) {
    val vm: PlanningViewModel = viewModel(factory = factory)
    val ui by vm.ui.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val activeProgram = ui.programs.firstOrNull { it.id == ui.activeId }
    val activeProgramState = rememberUpdatedState(activeProgram)

    var showManage by remember { mutableStateOf(false) }
    var nameDialog by remember { mutableStateOf<NameDialogKind?>(null) }
    var nameText by remember { mutableStateOf("") }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().padding(start = PetroSpace.PageSide, end = PetroSpace.PageSide, top = PetroSpace.PageTop, bottom = 110.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TablerIcon("calendar-time", tint = PetroColors.Brand, size = 22.dp)
                SectionTitle("برنامه روزانه")
            }
            Box {
                SecondaryButton("مدیریت برنامه‌ها", onClick = { showManage = true }, icon = "chevron-down")
                DropdownMenu(expanded = showManage, onDismissRequest = { showManage = false }) {
                    DropdownMenuItem(
                        text = { Text("ساخت برنامه جدید") },
                        onClick = { showManage = false; nameText = ""; nameDialog = NameDialogKind.CREATE },
                    )
                    DropdownMenuItem(
                        text = { Text("تغییر نام برنامه فعلی") },
                        enabled = activeProgram != null,
                        onClick = {
                            showManage = false
                            nameText = activeProgram?.name.orEmpty()
                            nameDialog = NameDialogKind.RENAME
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("کپی برنامه فعلی") },
                        enabled = activeProgram != null,
                        onClick = {
                            showManage = false
                            nameText = activeProgram?.name.orEmpty() + " (کپی)"
                            nameDialog = NameDialogKind.DUPLICATE
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("حذف برنامه فعلی") },
                        enabled = activeProgram != null && ui.programs.size > 1,
                        onClick = { showManage = false; showDeleteConfirm = true },
                    )
                }
            }
        }

        if (ui.programs.size > 1) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (p in ui.programs) {
                    val selected = p.id == ui.activeId
                    val bg = if (selected) {
                        Brush.horizontalGradient(listOf(PetroColors.Brand, PetroColors.Brand2))
                    } else {
                        SolidColor(PetroColors.Panel2)
                    }
                    Box(
                        Modifier.clip(RoundedCornerShape(99.dp)).background(bg)
                            .clickable { vm.switchProgram(p.id) }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            p.name,
                            color = if (selected) Color.White else PetroColors.TextDim,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        Box(Modifier.fillMaxWidth().weight(1f).padding(top = 12.dp)) {
            when {
                ui.programs.isEmpty() && !ui.loaded -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = PetroColors.Brand)
                    }
                }
                ui.programs.isEmpty() -> {
                    Column(
                        Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        EmptyState(ui.loadError ?: "برنامه‌ای یافت نشد")
                        LimeButton("تلاش دوباره", onClick = { vm.retry() })
                    }
                }
                activeProgram != null -> {
                    key(activeProgram.id) {
                        AndroidView(
                            factory = { ctx ->
                                WebView(ctx).apply {
                                    settings.javaScriptEnabled = true
                                    settings.domStorageEnabled = true
                                    addJavascriptInterface(PlanningBridge(vm), "AndroidPlanning")
                                    webViewClient = object : WebViewClient() {
                                        override fun onPageFinished(view: WebView, url: String) {
                                            val program = activeProgramState.value ?: return
                                            view.evaluateJavascript(PLANNING_BRIDGE_JS) {
                                                sendPlanningInit(view, program, vm)
                                            }
                                        }

                                        override fun shouldOverrideUrlLoading(
                                            view: WebView,
                                            request: WebResourceRequest,
                                        ): Boolean = handlePlanningUrl(view, request.url.toString())

                                        override fun shouldOverrideUrlLoading(view: WebView, url: String?): Boolean =
                                            handlePlanningUrl(view, url.orEmpty())
                                    }
                                    loadUrl(PLANNING_ASSET_URL)
                                }
                            },
                            onRelease = { it.stopLoading(); it.destroy() },
                            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp)),
                        )
                    }
                }
            }
        }
    }

    // دیالوگ نام (ساخت / تغییر نام / کپی) — مثل planningNamePromptModal وب
    val kind = nameDialog
    if (kind != null) {
        AlertDialog(
            onDismissRequest = { nameDialog = null },
            containerColor = PetroColors.Panel,
            title = {
                Text(
                    when (kind) {
                        NameDialogKind.CREATE -> "ایجاد برنامه جدید"
                        NameDialogKind.RENAME -> "تغییر نام برنامه"
                        NameDialogKind.DUPLICATE -> "کپی برنامه"
                    },
                    color = PetroColors.Text,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("نام برنامه (مثلاً شنبه، تعطیل، زوج، فرد)", color = PetroColors.TextDim, fontSize = 13.sp)
                    OutlinedTextField(
                        value = nameText, onValueChange = { nameText = it }, singleLine = true,
                        label = { Text("نام برنامه") }, colors = petroFieldColors(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = nameText.isNotBlank(),
                    onClick = {
                        val name = nameText.trim()
                        if (name.isBlank()) return@TextButton
                        val target = activeProgram
                        scope.launch {
                            val err = when (kind) {
                                NameDialogKind.CREATE -> vm.create(name)
                                NameDialogKind.RENAME -> if (target != null) vm.rename(target.id, name) else "برنامه‌ای انتخاب نشده است"
                                NameDialogKind.DUPLICATE -> if (target != null) vm.duplicate(target.id, name) else "برنامه‌ای انتخاب نشده است"
                            }
                            if (err == null) {
                                nameDialog = null
                                Toast.makeText(
                                    context,
                                    when (kind) {
                                        NameDialogKind.CREATE -> "برنامه جدید ایجاد شد"
                                        NameDialogKind.RENAME -> "نام برنامه بروزرسانی شد"
                                        NameDialogKind.DUPLICATE -> "برنامه کپی شد"
                                    },
                                    Toast.LENGTH_SHORT,
                                ).show()
                            } else {
                                Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                ) {
                    Text(
                        when (kind) {
                            NameDialogKind.CREATE -> "ایجاد"
                            NameDialogKind.RENAME -> "ذخیره"
                            NameDialogKind.DUPLICATE -> "کپی کن"
                        },
                        color = PetroColors.Brand,
                    )
                }
            },
            dismissButton = { TextButton(onClick = { nameDialog = null }) { Text("انصراف", color = PetroColors.TextDim) } },
        )
    }

    // تأیید حذف — مثل planningDeleteConfirm وب
    if (showDeleteConfirm && activeProgram != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = PetroColors.Panel,
            title = { Text("حذف برنامه", color = PetroColors.Text) },
            text = {
                Text(
                    "برنامه‌ی «${activeProgram.name}» حذف شود؟ این کار قابل بازگشت نیست.",
                    color = PetroColors.TextDim,
                    fontSize = 13.sp,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        val err = vm.delete(activeProgram.id)
                        if (err == null) {
                            showDeleteConfirm = false
                            Toast.makeText(context, "برنامه حذف شد", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                        }
                    }
                }) { Text("حذف", color = PetroColors.Red) }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("انصراف", color = PetroColors.TextDim) } },
        )
    }
}
