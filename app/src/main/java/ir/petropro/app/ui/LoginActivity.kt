package ir.petropro.app.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.ui.window.Dialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import ir.petropro.app.BuildConfig
import ir.petropro.app.PetroProApp
import ir.petropro.app.core.Captcha
import ir.petropro.app.core.PhoneFormat
import ir.petropro.app.ui.components.AssetImage
import ir.petropro.app.ui.components.Banner
import ir.petropro.app.ui.components.ProvideAssets
import ir.petropro.app.ui.components.SecondaryButton
import ir.petropro.app.ui.components.TablerIcon
import ir.petropro.app.ui.components.petroFieldColors
import ir.petropro.app.ui.theme.PetroColors
import ir.petropro.app.ui.theme.PetroTheme
import kotlinx.coroutines.launch

/**
 * صفحه‌ی ورود و ثبت‌نام، دقیقاً مطابق وب (index.html + style.css نسخه‌ی ۵۱۳).
 *
 * آدرس سرور ثابت است (gradle.properties → petropro.defaultServerUrl = https://sport.f90.ir)؛
 * فیلد اتصال در این صفحه وجود ندارد و همه‌ی درخواست‌ها فقط به همان آدرس می‌روند.
 */
class LoginActivity : ComponentActivity() {
    private val viewModel: LoginViewModel by viewModels {
        ViewModelFactory((application as PetroProApp).container)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = (application as PetroProApp).container.sessionStore
        val reauth = intent.getBooleanExtra(EXTRA_REAUTH, false)
        setContent {
            PetroTheme {
                ProvideAssets((application as PetroProApp).container) {
                    LoginScreen(
                        viewModel = viewModel,
                        reauth = reauth,
                        initialUser = if (reauth) store.username.orEmpty() else "",
                        brandName = store.gymNameFa,
                        logoUrl = store.logoUrl,
                        onSuccess = {
                            startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
                            finish()
                        },
                        onRegisterSuccess = {
                            Toast.makeText(this, "خوش آمدید! ثبت‌نام شما انجام شد", Toast.LENGTH_LONG).show()
                            startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
                            finish()
                        },
                    )
                }
            }
        }
        // نام/لوگوی باشگاه (عمومی) برای نمایش در همین صفحه؛ آدرس ثابت از پیش تنظیم شده است
        val c = (application as PetroProApp).container
        if (store.serverUrl.isNullOrBlank() && BuildConfig.DEFAULT_SERVER_URL.isNotBlank()) store.serverUrl = BuildConfig.DEFAULT_SERVER_URL
        lifecycleScope.launch { c.branding.refresh() }
    }

    companion object {
        const val EXTRA_REAUTH = "reauth"
    }
}

private val loginGradient = Brush.linearGradient(
    listOf(PetroColors.Brand, PetroColors.Brand2),
    start = Offset(Float.POSITIVE_INFINITY, 0f),
    end = Offset(0f, Float.POSITIVE_INFINITY),
)

@Composable
private fun LoginScreen(
    viewModel: LoginViewModel, reauth: Boolean, initialUser: String, brandName: String?, logoUrl: String?,
    onSuccess: () -> Unit, onRegisterSuccess: () -> Unit,
) {
    // آدرس سرور ثابت است؛ فیلد اتصال وجود ندارد
    val server = BuildConfig.DEFAULT_SERVER_URL
    var username by remember { mutableStateOf(PhoneFormat.format(initialUser)) }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var showRegister by remember { mutableStateOf(false) }
    var discardCount by remember { mutableIntStateOf(0) }
    var discardForRegister by remember { mutableStateOf(false) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val registerState by viewModel.registerState.collectAsStateWithLifecycle()

    // وضعیت فرم ثبت‌نام این‌جا نگه داشته می‌شود تا بعد از تأییدِ «حذف و ثبت‌نام» هم در دسترس باشد
    var regFirstName by remember { mutableStateOf("") }
    var regLastName by remember { mutableStateOf("") }
    var regUsername by remember { mutableStateOf("") }
    var regPassword by remember { mutableStateOf("") }
    var regShowPassword by remember { mutableStateOf(false) }
    var regReferral by remember { mutableStateOf("") }
    var captcha by remember { mutableStateOf(Captcha.new()) }
    var captchaAnswer by remember { mutableStateOf("") }
    var regLocalError by remember { mutableStateOf<String?>(null) }

    fun regFullName() = (regFirstName.trim() + " " + regLastName.trim()).trim()
    fun submitRegister() {
        val answer = captchaAnswer.trim().toIntOrNull()
        if (answer == null || answer != captcha.answer) {
            regLocalError = "پاسخِ کپچا صحیح نیست"
            captcha = Captcha.new()
            captchaAnswer = ""
            return
        }
        regLocalError = null
        viewModel.register(server, regFullName(), regUsername, regPassword, regReferral)
    }

    LaunchedEffect(state) {
        when (val s = state) {
            is LoginUiState.Success -> onSuccess()
            is LoginUiState.ConfirmDiscard -> {
                discardForRegister = false
                discardCount = s.count
                viewModel.consumeState()
            }
            else -> Unit
        }
    }
    LaunchedEffect(registerState) {
        when (val s = registerState) {
            is RegisterUiState.Success -> {
                showRegister = false
                onRegisterSuccess()
            }
            is RegisterUiState.ConfirmDiscard -> {
                discardForRegister = true
                discardCount = s.count
                viewModel.consumeRegisterState()
            }
            else -> Unit
        }
    }

    Box(
        Modifier.fillMaxSize().background(PetroColors.Bg),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (reauth) {
                Banner(
                    "نشست شما منقضی شده است. برای ادامه دوباره وارد شوید؛ اطلاعات ثبت‌شده‌ی آفلاین حفظ می‌شود.",
                    PetroColors.Yellow,
                    modifier = Modifier.widthIn(max = 380.dp).fillMaxWidth().padding(bottom = 12.dp),
                )
            }
            // .login-card وب: عرض ۳۸۰، پس‌زمینه‌ی panel، حاشیه، گوشه‌ی ۱۴، فاصله‌ی داخلی ۳۴×۲۸
            Surface(
                modifier = Modifier.widthIn(max = 380.dp).fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = PetroColors.Panel,
                border = androidx.compose.foundation.BorderStroke(1.dp, PetroColors.Border),
            ) {
                Column(
                    Modifier.padding(horizontal = 28.dp, vertical = 34.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // .login-logo وب: ۶۰×۶۰، گوشه‌ی ۱۶، گرادیان برند، لوگو یا آیکون هالتر
                    Box(
                        Modifier
                            .size(60.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(loginGradient),
                        contentAlignment = Alignment.Center,
                    ) {
                        AssetImage(
                            logoUrl, Modifier.fillMaxSize(),
                            fallback = {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    TablerIcon("barbell", size = 28.dp, tint = Color.White)
                                }
                            },
                            cornerRadiusDp = 16.dp,
                        )
                    }
                    Text(
                        brandName ?: "پترو پرو",
                        fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = PetroColors.Text,
                        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 2.dp),
                    )
                    Text(
                        "سامانه مدیریت برنامه‌های تمرینی",
                        fontSize = 13.sp, color = PetroColors.TextDim,
                        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(bottom = 22.dp),
                    )
                    AuthLabel("شماره موبایل")
                    PhoneField(username, { username = it })
                    AuthLabel("رمز عبور")
                    PasswordField(password, { password = it }, showPassword, { showPassword = !showPassword })
                    (state as? LoginUiState.Error)?.let {
                        Text(it.message, color = PetroColors.Red, fontSize = 12.5.sp, modifier = Modifier.fillMaxWidth().padding(top = 10.dp))
                    }
                    GradientButton(
                        text = if (state is LoginUiState.Loading) "در حال ورود..." else "ورود",
                        icon = "login", brush = loginGradient, enabled = state !is LoginUiState.Loading,
                        modifier = Modifier.fillMaxWidth().padding(top = 18.dp),
                        onClick = { viewModel.login(server, username, password) },
                    )
                    // .login-divider وب: «یا» با دو خط
                    Row(
                        Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(Modifier.weight(1f).height(1.dp).background(PetroColors.Border))
                        Text("یا", color = PetroColors.TextMute, fontSize = 11.5.sp)
                        Box(Modifier.weight(1f).height(1.dp).background(PetroColors.Border))
                    }
                    // دکمه‌ی ثبت‌نام در وبِ زنده (v511) تیره است، نه قرمز؛
                    // در CSS نسخه‌ی ۵۱۳ قرمز شده، ولی مرجع کاربر وبِ زنده است.
                    SecondaryButton(
                        text = "ثبت‌نام ورزشکار جدید",
                        icon = "user-plus",
                        modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
                        onClick = { showRegister = true },
                    )
                }
            }
        }
    }

    if (showRegister) {
        RegisterDialog(
            viewModel = viewModel,
            logoUrl = logoUrl,
            firstName = regFirstName, onFirstName = { regFirstName = it.take(50) },
            lastName = regLastName, onLastName = { regLastName = it.take(50) },
            username = regUsername, onUsername = { regUsername = it },
            password = regPassword, onPassword = { regPassword = it },
            showPassword = regShowPassword, onTogglePassword = { regShowPassword = !regShowPassword },
            referral = regReferral, onReferral = { regReferral = it },
            captcha = captcha, onNewCaptcha = { captcha = Captcha.new(); captchaAnswer = "" },
            captchaAnswer = captchaAnswer, onCaptchaAnswer = { captchaAnswer = it.filter { c -> c.isDigit() }.take(4) },
            localError = regLocalError,
            onDismiss = {
                showRegister = false
                viewModel.consumeRegisterState()
            },
            onSubmit = ::submitRegister,
        )
    }

    if (discardCount > 0) {
        AlertDialog(
            onDismissRequest = { discardCount = 0 },
            containerColor = PetroColors.Panel,
            title = { Text("اطلاعات ارسال‌نشده‌ی کاربر دیگر", color = PetroColors.Text) },
            text = {
                Text(
                    "روی این گوشی $discardCount مورد ثبت‌شده‌ی ارسال‌نشده از کاربر قبلی وجود دارد. اگر با این حساب وارد شوید، این موارد برای همیشه حذف می‌شوند. ابتدا با حساب قبلی وارد شوید و همگام‌سازی کنید.",
                    color = PetroColors.TextDim,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    discardCount = 0
                    if (discardForRegister) {
                        viewModel.discardAndRegister(server, regFullName(), regUsername, regPassword, regReferral)
                    } else {
                        viewModel.discardAndLogin(server, username, password)
                    }
                }) { Text("حذف و ورود", color = PetroColors.Red) }
            },
            dismissButton = { TextButton(onClick = { discardCount = 0 }) { Text("انصراف", color = PetroColors.TextDim) } },
        )
    }
}

/** برچسب فیلد در فرم ورود وب (۱۲٫۵px خاکستری، فاصله‌ی ۱۲ بالا / ۶ پایین). */
@Composable
private fun AuthLabel(text: String) {
    Text(
        text, fontSize = 12.5.sp, color = PetroColors.TextDim,
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 6.dp),
    )
}

/** فیلد شماره‌موبایل وب: وسط‌چین، LTR، درشت ۲۶px، با فرمت‌دهیِ خودکار «0912  345 6789». */
@Composable
private fun PhoneField(value: String, onValueChange: (String) -> Unit, modifier: Modifier = Modifier) {
    // باگِ کرسر (گزارش‌شده: تایپِ «09169832500» به‌صورت «0916  325  0089» درمی‌آمد و ورود خطا می‌داد):
    // فیلد با value رشته‌ای، وقتی فرمت فاصله اضافه می‌کند («09169» ← «0916  9»)، کرسر را سرِ
    // جایِ قبلی نگه می‌دارد؛ رقم‌های بعدی وسطِ شماره درج می‌شوند و شماره به‌هم می‌ریزد (در
    // واقع رشته‌ی ذخیره‌شده «09163250089» می‌شد؛ یعنی شماره‌ی اشتباه، پس سرور ورود را رد می‌کرد).
    // در وب با el.value = ... کرسر خودکار به انتها می‌رود؛ اینجا با TextFieldValue و انتخابِ
    // صریحِ انتها بعد از هر فرمت، همان رفتار را می‌سازیم. این اصلاح هم برای ورود و هم برای
    // ثبت‌نام است (هر دو از همین PhoneField استفاده می‌کنند).
    var field by remember {
        mutableStateOf(TextFieldValue(PhoneFormat.format(value), TextRange(PhoneFormat.format(value).length)))
    }
    if (field.text != value) {
        field = TextFieldValue(PhoneFormat.format(value), TextRange(PhoneFormat.format(value).length))
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        OutlinedTextField(
            value = field,
            onValueChange = { new ->
                val formatted = PhoneFormat.format(new.text)
                field = TextFieldValue(formatted, TextRange(formatted.length))
                onValueChange(formatted)
            },
            modifier = modifier.fillMaxWidth(),
            singleLine = true,
            colors = petroFieldColors(),
            textStyle = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, color = PetroColors.Text),
            placeholder = {
                Text(
                    "0912  ××× ××××", fontSize = 26.sp, fontWeight = FontWeight.Bold,
                    color = PetroColors.TextMute, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                )
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        )
    }
}

/** فیلد رمز عبور وب: درشت ۲۶px، دکمه‌ی چشم سمت چپ (trailing در RTL). */
@Composable
private fun PasswordField(
    value: String, onValueChange: (String) -> Unit, showPassword: Boolean, onToggleShow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        colors = petroFieldColors(),
        textStyle = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Bold, color = PetroColors.Text),
        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        trailingIcon = {
            IconButton(onClick = onToggleShow) {
                TablerIcon(if (showPassword) "eye-off" else "eye", size = 20.dp, tint = PetroColors.TextDim)
            }
        },
    )
}

/** دکمه‌ی گرادیانی وب (.btn-primary / .login-register-btn) با آیکون Tabler. */
@Composable
private fun GradientButton(
    text: String, icon: String, brush: Brush, onClick: () -> Unit,
    enabled: Boolean = true, modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .clip(RoundedCornerShape(9.dp))
            .background(if (enabled) brush else SolidColor(PetroColors.Panel2))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TablerIcon(icon, size = 18.dp, tint = Color.White)
            Text(text, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        }
    }
}

/**
 * مودال ثبت‌نام وب (.modal-box.register-modal): عرض ۳۶۱، فاصله‌ی داخلی ۳۴×۲۸، لوگوی ۵۲،
 * نام/نام‌خانوادگی کنار هم، موبایل، رمز، کد دعوت (اختیاری) و کپچای ریاضی.
 */
@Composable
private fun RegisterDialog(
    viewModel: LoginViewModel,
    logoUrl: String?,
    firstName: String, onFirstName: (String) -> Unit,
    lastName: String, onLastName: (String) -> Unit,
    username: String, onUsername: (String) -> Unit,
    password: String, onPassword: (String) -> Unit,
    showPassword: Boolean, onTogglePassword: () -> Unit,
    referral: String, onReferral: (String) -> Unit,
    captcha: Captcha, onNewCaptcha: () -> Unit,
    captchaAnswer: String, onCaptchaAnswer: (String) -> Unit,
    localError: String?,
    onDismiss: () -> Unit,
    onSubmit: () -> Unit,
) {
    val registerState by viewModel.registerState.collectAsStateWithLifecycle()
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.widthIn(max = 361.dp).fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = PetroColors.Panel,
            border = androidx.compose.foundation.BorderStroke(1.dp, PetroColors.Border),
        ) {
            Column(
                Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 28.dp, vertical = 34.dp),
            ) {
                Box(
                    Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(loginGradient)
                        .align(Alignment.CenterHorizontally),
                    contentAlignment = Alignment.Center,
                ) {
                    AssetImage(
                        logoUrl, Modifier.fillMaxSize(),
                        fallback = {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                TablerIcon("barbell", size = 24.dp, tint = Color.White)
                            }
                        },
                        cornerRadiusDp = 14.dp,
                    )
                }
                Row(
                    Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TablerIcon("user-plus", size = 18.dp, tint = PetroColors.Text)
                    Text("ثبت‌نام ورزشکار جدید", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = PetroColors.Text)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    TablerIcon("user", size = 14.dp, tint = PetroColors.TextDim)
                    Text("نام و نام خانوادگی", fontSize = 12.5.sp, color = PetroColors.TextDim, modifier = Modifier.padding(top = 7.dp, bottom = 4.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = firstName, onValueChange = onFirstName,
                        modifier = Modifier.weight(1f), singleLine = true, colors = petroFieldColors(),
                        textStyle = TextStyle(fontSize = 18.sp, color = PetroColors.Text),
                        placeholder = { Text("نام", fontSize = 18.sp, color = PetroColors.TextMute) },
                    )
                    OutlinedTextField(
                        value = lastName, onValueChange = onLastName,
                        modifier = Modifier.weight(1f), singleLine = true, colors = petroFieldColors(),
                        textStyle = TextStyle(fontSize = 18.sp, color = PetroColors.Text),
                        placeholder = { Text("نام خانوادگی", fontSize = 18.sp, color = PetroColors.TextMute) },
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    TablerIcon("at", size = 14.dp, tint = PetroColors.TextDim)
                    Text("شماره موبایل", fontSize = 12.5.sp, color = PetroColors.TextDim, modifier = Modifier.padding(top = 7.dp, bottom = 4.dp))
                }
                PhoneField(username, onUsername)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    TablerIcon("lock", size = 14.dp, tint = PetroColors.TextDim)
                    Text("رمز عبور (حداقل ۶ کاراکتر)", fontSize = 12.5.sp, color = PetroColors.TextDim, modifier = Modifier.padding(top = 7.dp, bottom = 4.dp))
                }
                PasswordField(password, onPassword, showPassword, onTogglePassword)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    TablerIcon("ticket", size = 14.dp, tint = PetroColors.TextDim)
                    Text("کد دعوت مربی (اختیاری)", fontSize = 12.5.sp, color = PetroColors.TextDim, modifier = Modifier.padding(top = 7.dp, bottom = 4.dp))
                }
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    OutlinedTextField(
                        value = referral, onValueChange = onReferral,
                        modifier = Modifier.fillMaxWidth(), singleLine = true, colors = petroFieldColors(),
                        textStyle = TextStyle(fontSize = 18.sp, color = PetroColors.Text),
                        placeholder = { Text("در صورت داشتن کد دعوت وارد کنید", fontSize = 18.sp, color = PetroColors.TextMute) },
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    TablerIcon("shield-check", size = 14.dp, tint = PetroColors.TextDim)
                    Text("کپچا", fontSize = 12.5.sp, color = PetroColors.TextDim, modifier = Modifier.padding(top = 7.dp, bottom = 4.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = captchaAnswer, onValueChange = onCaptchaAnswer,
                        modifier = Modifier.weight(1f), singleLine = true, colors = petroFieldColors(),
                        textStyle = TextStyle(fontSize = 18.sp, textAlign = TextAlign.Center, color = PetroColors.Text),
                        placeholder = { Text("جواب", fontSize = 18.sp, color = PetroColors.TextMute, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                    Box(
                        Modifier
                            .weight(1.3f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(PetroColors.Bg2)
                            .padding(vertical = 9.dp, horizontal = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(captcha.question, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = PetroColors.Text)
                    }
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(PetroColors.Bg2)
                            .clickable(onClick = onNewCaptcha),
                        contentAlignment = Alignment.Center,
                    ) {
                        TablerIcon("refresh", size = 18.dp, tint = PetroColors.TextDim)
                    }
                }
                (localError ?: (registerState as? RegisterUiState.Error)?.message)?.let {
                    Text(it, color = PetroColors.Red, fontSize = 12.5.sp, modifier = Modifier.fillMaxWidth().padding(top = 10.dp))
                }
                Row(
                    Modifier.fillMaxWidth().padding(top = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = onDismiss, shape = RoundedCornerShape(9.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, PetroColors.Border),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.Transparent, contentColor = PetroColors.Text),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                            TablerIcon("arrow-right", size = 16.dp, tint = PetroColors.Text)
                            Text("بازگشت به ورود", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    GradientButton(
                        text = if (registerState is RegisterUiState.Loading) "در حال ثبت‌نام..." else "ثبت‌نام",
                        icon = "user-plus", brush = loginGradient,
                        enabled = registerState !is RegisterUiState.Loading,
                        onClick = onSubmit,
                    )
                }
            }
        }
    }
}
