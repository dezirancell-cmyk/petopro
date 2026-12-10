package ir.petropro.app.ui.screens

import ir.petropro.app.ui.components.ChipRow
import ir.petropro.app.ui.components.PageTitle
import ir.petropro.app.ui.theme.PetroSpace
import android.content.Intent
import android.graphics.BitmapFactory
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.petropro.app.core.SETTINGS_RESET_SECOND_CONFIRM
import ir.petropro.app.core.aiKeyStatusText
import ir.petropro.app.core.isBrandingLogoExtensionAllowed
import ir.petropro.app.core.settingsResetConfirmText
import ir.petropro.app.core.settingsResetCountLabel
import ir.petropro.app.network.SettingsAthleteDto
import ir.petropro.app.network.SettingsResetCategoryDto
import ir.petropro.app.ui.AdminSettingsViewModel
import ir.petropro.app.ui.LoginActivity
import ir.petropro.app.ui.ViewModelFactory
import ir.petropro.app.ui.components.AssetImage
import ir.petropro.app.ui.components.PetroCard
import ir.petropro.app.ui.components.PrimaryButton
import ir.petropro.app.ui.components.SecondaryButton
import ir.petropro.app.ui.components.TablerIcon
import ir.petropro.app.ui.components.petroFieldColors
import ir.petropro.app.ui.theme.PetroColors

/**
 * «تنظیمات» مدیر — RENDERERS.settings وب (app_js.js:2308): کارت «لوگو و نام باشگاه»
 * (آپلود لوگو با multipart به /api/settings/branding + حذف لوگو)، کارت «پیکربندی
 * AI Coach» (تاگل سراسری + وضعیت/ذخیره/حذف کلید DeepSeek)، کارت «امنیت» (خروج آنیِ
 * همه‌ی کاربران) و کارت «منطقه خطر — ریست و پاکسازی سوابق» (دامنه‌ی همه/کاربران مشخص
 * + دسته‌های پاکسازی با تعداد + تأیید دو مرحله‌ای). اعداد مثل وب خام (رقم لاتین) هستند.
 */
@Composable
fun AdminSettingsScreen(factory: ViewModelFactory) {
    val vm: AdminSettingsViewModel = viewModel(factory = factory)
    val branding by vm.branding.collectAsStateWithLifecycle()
    val aiKey by vm.aiKey.collectAsStateWithLifecycle()
    val athletes by vm.athletes.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val loading by vm.loading.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val notice by vm.notice.collectAsStateWithLifecycle()
    val logoBytes by vm.logoFileBytes.collectAsStateWithLifecycle()
    val resetScope by vm.resetScope.collectAsStateWithLifecycle()
    val selectedAthleteIds by vm.selectedAthleteIds.collectAsStateWithLifecycle()
    val checkedCategories by vm.checkedCategories.collectAsStateWithLifecycle()
    val countsLoading by vm.countsLoading.collectAsStateWithLifecycle()
    val loggedOut by vm.loggedOut.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var nameFa by remember { mutableStateOf("") }
    var nameEn by remember { mutableStateOf("") }
    var namesSeeded by remember { mutableStateOf(false) }
    var aiKeyText by remember { mutableStateOf("") }
    var aiKeyVisible by remember { mutableStateOf(false) }
    var settingsTab by remember { mutableStateOf("general") }
    var showRemoveLogoConfirm by remember { mutableStateOf(false) }
    var showClearKeyConfirm by remember { mutableStateOf(false) }
    var showForceLogoutConfirm by remember { mutableStateOf(false) }
    var showResetConfirm1 by remember { mutableStateOf(false) }
    var showResetConfirm2 by remember { mutableStateOf(false) }

    LaunchedEffect(notice) {
        notice?.let { Toast.makeText(context, it, Toast.LENGTH_LONG).show(); vm.consumeNotice() }
    }
    LaunchedEffect(error) {
        error?.let { Toast.makeText(context, it, Toast.LENGTH_LONG).show(); vm.consumeError() }
    }
    // وب پس از خروج آنی صفحه را رفرش می‌کند و همه باید دوباره وارد شوند؛ در موبایل
    // نشست خودِ مدیر هم باطل شده، پس به صفحه‌ی ورود برمی‌گردیم.
    LaunchedEffect(loggedOut) {
        if (loggedOut) {
            context.startActivity(Intent(context, LoginActivity::class.java).putExtra(LoginActivity.EXTRA_REAUTH, true))
        }
    }

    // نام‌ها مثل وب با مقدار سرور پر می‌شوند (value در app_js.js:2345).
    val brandingLoaded = branding
    LaunchedEffect(brandingLoaded) {
        if (brandingLoaded != null && !namesSeeded) {
            nameFa = brandingLoaded.gymNameFa
            nameEn = brandingLoaded.gymNameEn
            namesSeeded = true
        }
    }

    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            val mime = context.contentResolver.getType(uri)
            val name = context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
            } ?: "logo"
            val ext = name.substringAfterLast('.', "").lowercase()
            if (!isBrandingLogoExtensionAllowed(ext)) {
                Toast.makeText(context, "فرمت فایل مجاز نیست (png، jpg، webp یا svg)", Toast.LENGTH_LONG).show()
                return@rememberLauncherForActivityResult
            }
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            if (bytes == null || bytes.isEmpty()) {
                Toast.makeText(context, "خواندن فایل انجام نشد", Toast.LENGTH_SHORT).show()
                return@rememberLauncherForActivityResult
            }
            vm.setLogoFile(bytes, name, mime)
        } catch (e: Exception) {
            Toast.makeText(context, "خواندن فایل انجام نشد", Toast.LENGTH_SHORT).show()
        }
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(PetroSpace.PageSide, PetroSpace.PageTop, PetroSpace.PageSide, 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PageTitle("settings", "تنظیمات")
            }
        }
        item {
            ChipRow(listOf("general" to "عمومی", "license" to "لایسنس"), { settingsTab == it }) { settingsTab = it }
        }
        if (settingsTab == "license") {
            item { LicenseAdminPanel(factory) }
        } else if (loading && branding == null) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    CircularProgressIndicator(color = PetroColors.Brand)
                }
            }
        } else if (branding == null) {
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
            item {
                BrandingCard(
                    branding = branding!!,
                    nameFa = nameFa,
                    nameEn = nameEn,
                    logoBytes = logoBytes,
                    onNameFaChange = { nameFa = it },
                    onNameEnChange = { nameEn = it },
                    onPickLogo = { logoPicker.launch("image/*") },
                    onRemoveLogo = { showRemoveLogoConfirm = true },
                    onSave = { vm.saveBranding(nameFa.trim(), nameEn.trim()) },
                )
            }
            item {
                AiCoachCard(
                    aiKey = aiKey,
                    aiKeyText = aiKeyText,
                    aiKeyVisible = aiKeyVisible,
                    onAiKeyTextChange = { aiKeyText = it },
                    onToggleVisible = { aiKeyVisible = !aiKeyVisible },
                    onToggleEnabled = { vm.toggleAi(it) },
                    onSaveKey = { vm.saveAiKey(aiKeyText.trim()) },
                    onClearKey = { showClearKeyConfirm = true },
                )
            }
            item {
                PetroCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        CardTitle("shield-lock", "امنیت")
                        Text(
                            "با این دکمه، نشستِ ورودِ همه‌ی کاربران (از جمله خودِ شما) بلافاصله باطل می‌شود و همه — در همه‌ی دستگاه‌ها — باید دوباره با یوزر/پسورد وارد شوند.",
                            color = PetroColors.TextDim, fontSize = 13.sp,
                        )
                        RedGradientButton(
                            "خروج آنیِ همه‌ی کاربران",
                            onClick = { showForceLogoutConfirm = true },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
            item {
                DangerCard(
                    athletes = athletes,
                    categories = categories,
                    resetScope = resetScope,
                    selectedAthleteIds = selectedAthleteIds,
                    checkedCategories = checkedCategories,
                    countsLoading = countsLoading,
                    onScopeChange = { vm.setResetScope(it) },
                    onToggleAthlete = { id, checked -> vm.toggleAthlete(id, checked) },
                    onSelectAllAthletes = { vm.selectAllAthletes(it) },
                    onToggleCategory = { key, checked -> vm.toggleCategory(key, checked) },
                    onResetClick = {
                        if (checkedCategories.isEmpty()) {
                            Toast.makeText(context, "حداقل یک مورد را برای پاکسازی انتخاب کنید", Toast.LENGTH_LONG).show()
                        } else if (resetScope == "selected" && selectedAthleteIds.isEmpty()) {
                            Toast.makeText(context, "حداقل یک ورزشکار را انتخاب کنید", Toast.LENGTH_LONG).show()
                        } else {
                            showResetConfirm1 = true
                        }
                    },
                )
            }
        }
    }

    if (showRemoveLogoConfirm) {
        AlertDialog(
            onDismissRequest = { showRemoveLogoConfirm = false },
            containerColor = PetroColors.Panel,
            title = { Text("حذف لوگو", color = PetroColors.Text) },
            text = { Text("لوگوی سفارشی حذف و آیکن پیش‌فرض جایگزین شود؟", color = PetroColors.TextDim) },
            confirmButton = {
                TextButton(onClick = {
                    showRemoveLogoConfirm = false
                    vm.saveBranding(nameFa.trim(), nameEn.trim(), removeLogo = true)
                }) { Text("حذف", color = PetroColors.Red) }
            },
            dismissButton = {
                TextButton(onClick = { showRemoveLogoConfirm = false }) { Text("انصراف", color = PetroColors.TextDim) }
            },
        )
    }
    if (showClearKeyConfirm) {
        AlertDialog(
            onDismissRequest = { showClearKeyConfirm = false },
            containerColor = PetroColors.Panel,
            title = { Text("حذف کلید", color = PetroColors.Text) },
            text = { Text("کلیدِ ذخیره‌شده حذف شود؟ (اگر متغیرِ محیطی یا فایلِ کلید هم تنظیم نباشد، AI Coach از کار می‌افتد)", color = PetroColors.TextDim) },
            confirmButton = {
                TextButton(onClick = {
                    showClearKeyConfirm = false
                    vm.clearAiKey()
                }) { Text("حذف", color = PetroColors.Red) }
            },
            dismissButton = {
                TextButton(onClick = { showClearKeyConfirm = false }) { Text("انصراف", color = PetroColors.TextDim) }
            },
        )
    }
    if (showForceLogoutConfirm) {
        AlertDialog(
            onDismissRequest = { showForceLogoutConfirm = false },
            containerColor = PetroColors.Panel,
            title = { Text("خروج آنیِ همه‌ی کاربران", color = PetroColors.Text) },
            text = { Text("نشستِ ورودِ همه‌ی کاربران (از جمله خودِ شما) بلافاصله باطل شود؟ همه باید دوباره وارد شوند.", color = PetroColors.TextDim) },
            confirmButton = {
                TextButton(onClick = {
                    showForceLogoutConfirm = false
                    vm.forceLogoutAll()
                }) { Text("تأیید", color = PetroColors.Red) }
            },
            dismissButton = {
                TextButton(onClick = { showForceLogoutConfirm = false }) { Text("انصراف", color = PetroColors.TextDim) }
            },
        )
    }
    if (showResetConfirm1) {
        val labels = categories.filter { it.key in checkedCategories }.map { it.label }
        AlertDialog(
            onDismissRequest = { showResetConfirm1 = false },
            containerColor = PetroColors.Panel,
            title = { Text("پاکسازی سوابق", color = PetroColors.Text) },
            text = { Text(settingsResetConfirmText(labels, resetScope, selectedAthleteIds.size), color = PetroColors.TextDim) },
            confirmButton = {
                TextButton(onClick = {
                    showResetConfirm1 = false
                    showResetConfirm2 = true
                }) { Text("ادامه", color = PetroColors.Red) }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm1 = false }) { Text("انصراف", color = PetroColors.TextDim) }
            },
        )
    }
    if (showResetConfirm2) {
        AlertDialog(
            onDismissRequest = { showResetConfirm2 = false },
            containerColor = PetroColors.Panel,
            title = { Text("پاکسازی سوابق", color = PetroColors.Text) },
            text = { Text(SETTINGS_RESET_SECOND_CONFIRM, color = PetroColors.TextDim) },
            confirmButton = {
                TextButton(onClick = {
                    showResetConfirm2 = false
                    vm.resetData()
                }) { Text("حذف برای همیشه", color = PetroColors.Red) }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm2 = false }) { Text("انصراف", color = PetroColors.TextDim) }
            },
        )
    }
}

@Composable
private fun CardTitle(icon: String, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TablerIcon(icon, tint = PetroColors.Text, size = 20.dp)
        Text(text, color = PetroColors.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

/** دکمه‌ی قرمزِ گرادیانی وب (linear-gradient(135deg, var(--red), #c81f3a) در app_js.js:2382). */
@Composable
private fun RedGradientButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Box(
        modifier.clip(RoundedCornerShape(10.dp))
            .background(
                if (enabled) androidx.compose.ui.graphics.Brush.horizontalGradient(
                    listOf(PetroColors.Red, androidx.compose.ui.graphics.Color(0xFFC81F3A)),
                ) else androidx.compose.ui.graphics.SolidColor(PetroColors.Panel2),
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = if (enabled) androidx.compose.ui.graphics.Color.White else PetroColors.TextMute, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp) }
}

@Composable
private fun BrandingCard(
    branding: ir.petropro.app.network.SettingsBrandingResponse,
    nameFa: String,
    nameEn: String,
    logoBytes: ByteArray?,
    onNameFaChange: (String) -> Unit,
    onNameEnChange: (String) -> Unit,
    onPickLogo: () -> Unit,
    onRemoveLogo: () -> Unit,
    onSave: () -> Unit,
) {
    PetroCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            CardTitle("photo", "لوگو و نام باشگاه")
            Text(
                "این لوگو و نام در صفحه ورود/ثبت‌نام، هدر برنامه، آیکن و نام میان‌بر «نصب برنامه روی صفحه اصلی» استفاده می‌شود.",
                color = PetroColors.TextDim, fontSize = 13.sp,
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                // پیش‌نمایش لوگوی انتخاب‌شده (decode بیرون از شاخه‌ی if تا ترتیب remember ثابت بماند).
                val pickedBitmap = remember(logoBytes) {
                    logoBytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
                }
                Box(
                    Modifier.size(72.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(PetroColors.Panel2)
                        .border(1.dp, PetroColors.Border, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (logoBytes != null) {
                        if (pickedBitmap != null) {
                            Image(pickedBitmap.asImageBitmap(), contentDescription = "لوگو", modifier = Modifier.fillMaxSize().padding(6.dp), contentScale = ContentScale.Fit)
                        } else {
                            TablerIcon("barbell", tint = PetroColors.TextDim, size = 32.dp)
                        }
                    } else {
                        AssetImage(
                            branding.logoUrl,
                            Modifier.fillMaxSize().padding(6.dp),
                            fallback = {
                                androidx.compose.foundation.Image(
                                    painter = androidx.compose.ui.res.painterResource(ir.petropro.app.R.drawable.logo_petropro),
                                    contentDescription = "لوگو", modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit,
                                )
                            },
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SecondaryButton("انتخاب لوگو", onClick = onPickLogo, icon = "photo")
                    if (branding.logoUrl != null) {
                        TextButton(onClick = onRemoveLogo) {
                            TablerIcon("trash", tint = PetroColors.Red, size = 16.dp)
                            Spacer(Modifier.size(4.dp))
                            Text("حذف لوگو و بازگشت به پیش‌فرض", color = PetroColors.Red, fontSize = 12.5.sp)
                        }
                    }
                }
            }
            Text("نام باشگاه (فارسی)", color = PetroColors.TextDim, fontSize = 13.sp)
            OutlinedTextField(
                value = nameFa,
                onValueChange = onNameFaChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                colors = petroFieldColors(),
                placeholder = { Text("مثلاً: باشگاه پرسان", color = PetroColors.TextDim) },
            )
            Text("نام باشگاه (انگلیسی)", color = PetroColors.TextDim, fontSize = 13.sp)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                OutlinedTextField(
                    value = nameEn,
                    onValueChange = onNameEnChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = petroFieldColors(),
                    placeholder = { Text("e.g. Persan Gym", color = PetroColors.TextDim) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                )
            }
            PrimaryButton("ذخیره تغییرات", onClick = onSave, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun AiCoachCard(
    aiKey: ir.petropro.app.network.SettingsAiKeyResponse?,
    aiKeyText: String,
    aiKeyVisible: Boolean,
    onAiKeyTextChange: (String) -> Unit,
    onToggleVisible: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onSaveKey: () -> Unit,
    onClearKey: () -> Unit,
) {
    PetroCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            CardTitle("sparkles", "پیکربندی AI Coach")
            val enabled = aiKey?.enabled ?: true
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("AI Coach برایِ کاربران فعال و قابل‌مشاهده باشد", color = PetroColors.Text, fontSize = 14.sp, modifier = Modifier.weight(1f))
                Switch(
                    checked = enabled, onCheckedChange = onToggleEnabled,
                    colors = SwitchDefaults.colors(checkedTrackColor = PetroColors.Brand, checkedThumbColor = PetroColors.Text),
                )
            }
            if (!enabled) {
                Text(
                    "غیرفعال است — تبِ AI Coach از رابطِ کاربریِ همه‌ی نقش‌ها مخفی شده و هیچ درخواستی هم پردازش نمی‌شود",
                    color = PetroColors.TextDim, fontSize = 13.sp,
                )
            }
            Text(
                "کلیدِ DeepSeek را اینجا وارد کن تا AI Coach فعال شود. حسابِ جدید مقداری اعتبارِ آزمایشیِ رایگان می‌گیرد و بعدش پرداختی (و بسیار ارزان) می‌شود؛ کلید را از platform.deepseek.com/api_keys بساز.",
                color = PetroColors.TextDim, fontSize = 13.sp,
            )
            if (aiKey != null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TablerIcon(
                        if (aiKey.configured) "circle-check" else "circle-x",
                        tint = if (aiKey.configured) PetroColors.Green else PetroColors.Red,
                        size = 18.dp,
                    )
                    Text(
                        aiKeyStatusText(aiKey.configured, aiKey.masked, aiKey.source),
                        color = if (aiKey.configured) PetroColors.Green else PetroColors.TextDim,
                        fontSize = 13.sp,
                    )
                }
                if (aiKey.source != null && aiKey.source != "settings") {
                    Text(
                        "در حالِ حاضر مقداری که از اینجا ذخیره کنی، تا وقتی " +
                            (if (aiKey.source == "env") "متغیرِ محیطیِ DEEPSEEK_API_KEY" else "فایلِ deepseek_api_key.txt") +
                            " برداشته نشود، نادیده گرفته می‌شود (اولویت با آن است).",
                        color = PetroColors.TextDim, fontSize = 13.sp,
                    )
                }
            }
            Text("کلید DeepSeek API", color = PetroColors.TextDim, fontSize = 13.sp)
            OutlinedTextField(
                value = aiKeyText,
                onValueChange = onAiKeyTextChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                colors = petroFieldColors(),
                visualTransformation = if (aiKeyVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                placeholder = {
                    Text(
                        if (aiKey?.dbConfigured == true) "برای تغییر، کلید جدید را وارد کن" else "sk-...",
                        color = PetroColors.TextDim,
                    )
                },
                trailingIcon = {
                    IconButton(onClick = onToggleVisible) {
                        TablerIcon(if (aiKeyVisible) "eye-off" else "eye", tint = PetroColors.TextDim, size = 20.dp)
                    }
                },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PrimaryButton("ذخیره کلید", onClick = onSaveKey, modifier = Modifier.weight(1f))
                if (aiKey?.dbConfigured == true) {
                    SecondaryButton("حذفِ کلیدِ ذخیره‌شده", onClick = onClearKey, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun DangerCard(
    athletes: List<SettingsAthleteDto>,
    categories: List<SettingsResetCategoryDto>,
    resetScope: String,
    selectedAthleteIds: Set<Int>,
    checkedCategories: Set<String>,
    countsLoading: Boolean,
    onScopeChange: (String) -> Unit,
    onToggleAthlete: (Int, Boolean) -> Unit,
    onSelectAllAthletes: (Boolean) -> Unit,
    onToggleCategory: (String, Boolean) -> Unit,
    onResetClick: () -> Unit,
) {
    PetroCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TablerIcon("alert-triangle", tint = PetroColors.Red, size = 20.dp)
                Text("منطقه خطر — ریست و پاکسازی سوابق", color = PetroColors.Red, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            Text(
                "ابتدا مشخص کنید پاکسازی برای همه‌ی ورزشکاران انجام شود یا فقط برای چند نفر مشخص، سپس بخش‌های موردنظر را انتخاب کنید. این کار غیرقابل بازگشت است.",
                color = PetroColors.TextDim, fontSize = 13.sp,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ScopeOption("همه‌ی ورزشکاران", resetScope == "all", Modifier.weight(1f)) { onScopeChange("all") }
                ScopeOption("کاربران مشخص", resetScope == "selected", Modifier.weight(1f)) { onScopeChange("selected") }
            }
            if (resetScope == "selected") {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${athletes.size} ورزشکار", color = PetroColors.TextDim, fontSize = 13.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = { onSelectAllAthletes(true) }) { Text("انتخاب همه", color = PetroColors.Brand, fontSize = 13.sp) }
                        Text("·", color = PetroColors.TextDim)
                        TextButton(onClick = { onSelectAllAthletes(false) }) { Text("هیچ‌کدام", color = PetroColors.TextDim, fontSize = 13.sp) }
                    }
                }
                if (athletes.isEmpty()) {
                    Text("هیچ ورزشکاری ثبت نشده است", color = PetroColors.TextDim, fontSize = 13.sp, modifier = Modifier.padding(8.dp))
                } else {
                    athletes.forEach { a ->
                        Row(
                            Modifier.fillMaxWidth().clickable { onToggleAthlete(a.id, a.id !in selectedAthleteIds) },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Checkbox(
                                checked = a.id in selectedAthleteIds,
                                onCheckedChange = { onToggleAthlete(a.id, it) },
                                colors = CheckboxDefaults.colors(checkedColor = PetroColors.Brand),
                            )
                            Text(a.fullName, color = PetroColors.Text, fontSize = 14.sp, modifier = Modifier.weight(1f))
                            Text(a.roleFa, color = PetroColors.TextDim, fontSize = 12.sp)
                        }
                    }
                }
            }
            if (countsLoading) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    CircularProgressIndicator(color = PetroColors.Brand)
                }
            }
            categories.forEach { cat ->
                Row(
                    Modifier.fillMaxWidth().clickable { onToggleCategory(cat.key, cat.key !in checkedCategories) },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Checkbox(
                        checked = cat.key in checkedCategories,
                        onCheckedChange = { onToggleCategory(cat.key, it) },
                        colors = CheckboxDefaults.colors(checkedColor = PetroColors.Brand),
                    )
                    Text(cat.label, color = PetroColors.Text, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    Text(settingsResetCountLabel(cat.count), color = PetroColors.TextDim, fontSize = 12.sp)
                }
            }
            RedGradientButton(
                "پاکسازی موارد انتخاب‌شده",
                onClick = onResetClick,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun ScopeOption(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier
            .clip(RoundedCornerShape(10.dp))
            .border(1.dp, if (selected) PetroColors.Brand else PetroColors.Border, RoundedCornerShape(10.dp))
            .background(if (selected) PetroColors.Brand.copy(alpha = 0.12f) else PetroColors.Panel2)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick,
            colors = RadioButtonDefaults.colors(selectedColor = PetroColors.Brand),
        )
        Text(label, color = PetroColors.Text, fontSize = 13.5.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
    }
}
