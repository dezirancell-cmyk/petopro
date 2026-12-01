package ir.petropro.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ir.petropro.app.core.AppContainer
import ir.petropro.app.core.PhoneFormat
import ir.petropro.app.data.LoginResult
import ir.petropro.app.data.RegisterResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class LoginUiState {
    data object Idle : LoginUiState()
    data object Loading : LoginUiState()
    data class Error(val message: String) : LoginUiState()
    data object Success : LoginUiState()
    data class ConfirmDiscard(val count: Int) : LoginUiState()
}

sealed class RegisterUiState {
    data object Idle : RegisterUiState()
    data object Loading : RegisterUiState()
    data class Error(val message: String) : RegisterUiState()
    data object Success : RegisterUiState()
    data class ConfirmDiscard(val count: Int) : RegisterUiState()
}

class LoginViewModel(private val c: AppContainer) : ViewModel() {
    private val _state = MutableStateFlow<LoginUiState>(LoginUiState.Idle)
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    private val _registerState = MutableStateFlow<RegisterUiState>(RegisterUiState.Idle)
    val registerState: StateFlow<RegisterUiState> = _registerState.asStateFlow()

    /** کارهایی که بعد از هر ورودِ موفق (ورود یا ثبت‌نام) باید انجام شوند. */
    private fun onLoggedIn() {
        c.scheduler.schedulePeriodic()
        c.scheduler.kickOutbox()
        c.scheduler.registerDevice()
        c.reminders.rescheduleAll()
    }

    fun login(server: String, username: String, password: String) {
        if (server.isBlank() || username.isBlank() || password.isEmpty()) {
            _state.value = LoginUiState.Error("همه‌ی فیلدها را پر کنید")
            return
        }
        viewModelScope.launch {
            _state.value = LoginUiState.Loading
            _state.value = when (val r = c.authRepository.login(server, PhoneFormat.digitsOnly(username), password)) {
                is LoginResult.Success -> {
                    onLoggedIn()
                    LoginUiState.Success
                }
                is LoginResult.Failure -> LoginUiState.Error(r.message)
                is LoginResult.PendingOtherUser -> LoginUiState.ConfirmDiscard(r.count)
            }
        }
    }

    /** با تأیید صریح کاربر: داده‌های ارسال‌نشده‌ی کاربر قبلی حذف و ورود تکرار می‌شود */
    fun discardAndLogin(server: String, username: String, password: String) {
        viewModelScope.launch {
            c.authRepository.wipeLocalData()
            login(server, username, password)
        }
    }

    fun consumeState() {
        if (_state.value !is LoginUiState.Loading) _state.value = LoginUiState.Idle
    }

    /**
     * ثبت‌نام ورزشکار جدید، مثل وب: نام‌کاربری باید موبایلِ معتبر باشد و رمز حداقل ۶ کاراکتر.
     * اعتبارسنجیِ سمتِ سرور هم انجام می‌شود؛ پیامِ خطا همان پیامِ سرور است.
     */
    fun register(server: String, fullName: String, username: String, password: String, referralCode: String) {
        val mobile = PhoneFormat.digitsOnly(username)
        when {
            fullName.isBlank() -> {
                _registerState.value = RegisterUiState.Error("نام و نام خانوادگی را وارد کنید")
                return
            }
            !PhoneFormat.isValidMobile(mobile) -> {
                _registerState.value = RegisterUiState.Error("نام کاربری باید شماره موبایلِ معتبر باشد (مثال: 09123456789)")
                return
            }
            password.length < 6 -> {
                _registerState.value = RegisterUiState.Error("رمز عبور باید حداقل ۶ کاراکتر باشد")
                return
            }
        }
        viewModelScope.launch {
            _registerState.value = RegisterUiState.Loading
            _registerState.value = when (
                val r = c.authRepository.register(server, fullName.trim(), mobile, password, referralCode)
            ) {
                is RegisterResult.Success -> {
                    onLoggedIn()
                    RegisterUiState.Success
                }
                is RegisterResult.Failure -> RegisterUiState.Error(r.message)
                is RegisterResult.PendingOtherUser -> RegisterUiState.ConfirmDiscard(r.count)
            }
        }
    }

    /** با تأیید صریح کاربر: داده‌های ارسال‌نشده‌ی کاربر قبلی حذف و ثبت‌نام تکرار می‌شود */
    fun discardAndRegister(server: String, fullName: String, username: String, password: String, referralCode: String) {
        viewModelScope.launch {
            c.authRepository.wipeLocalData()
            register(server, fullName, username, password, referralCode)
        }
    }

    fun consumeRegisterState() {
        if (_registerState.value !is RegisterUiState.Loading) _registerState.value = RegisterUiState.Idle
    }
}
