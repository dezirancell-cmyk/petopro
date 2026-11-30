package ir.petropro.app.ui.screens

import android.content.Intent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import ir.petropro.app.ui.LoginActivity
import ir.petropro.app.ui.SettingsViewModel
import ir.petropro.app.ui.theme.PetroColors

/** خروج امن: اگر داده‌ی ارسال‌نشده هست صریح هشدار می‌دهد و بدون تأیید چیزی حذف نمی‌شود */
@Composable
fun LogoutDialog(vm: SettingsViewModel, unsent: Int, onDismiss: () -> Unit) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PetroColors.Panel,
        title = { Text("خروج از حساب", color = PetroColors.Text) },
        text = {
            Text(
                if (unsent > 0) "$unsent مورد ثبت‌شده هنوز به سرور ارسال نشده و با خروج برای همیشه حذف می‌شود. بهتر است ابتدا همگام‌سازی کنید. ادامه می‌دهید؟"
                else "با خروج، اطلاعات ذخیره‌شده‌ی این حساب از گوشی پاک می‌شود. ادامه می‌دهید؟",
                color = PetroColors.TextDim,
            )
        },
        confirmButton = {
            TextButton(onClick = {
                onDismiss()
                vm.logout {
                    context.startActivity(Intent(context, LoginActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
                }
            }) { Text("خروج و حذف", color = PetroColors.Red) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف", color = PetroColors.TextDim) } },
    )
}
