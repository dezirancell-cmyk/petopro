package ir.petropro.app.media

import android.content.Context
import androidx.security.crypto.EncryptedFile
import androidx.security.crypto.MasterKey
import java.io.File
import java.io.IOException
import java.security.KeyStore

/**
 * رمزگذاریِ فایل‌ها در حافظه‌ی داخلیِ خصوصی برنامه (AES-256-GCM، کلید داخل Android Keystore).
 *
 * چرا این لایه لازم است: حافظه‌ی داخلیِ برنامه در گوشیِ روت‌شده یا با بکاپ قابل خواندن است و
 * GIF/تصویر/ویدئوی حرکات (داراییِ اصلیِ باشگاه) به‌صورتِ متنِ ساده قابل سرقت بود. از نسخه‌ی ۰٫۱۰
 * همه‌ی رسانه‌ها و فایل کتابخانه فقط به‌صورتِ رمز شده روی دیسک می‌مانند؛ بدون کلیدِ Keystoreِ همین
 * دستگاه، فایل‌ها بایت‌های بی‌معنی‌اند.
 *
 * نکته‌های طراحی:
 *  - دانلود با Range روی فایل رمز شده ممکن نیست (جریان AEAD باید از اول نوشته شود)، پس دانلود
 *    مثل قبل روی فایل موقتِ `.part` انجام می‌شود و فقط فایلِ کامل و تأییدشده (SHA-256) رمز می‌شود.
 *  - خواندن: تصویر/GIF به‌صورتِ بایت در حافظه رمزگشایی می‌شود (Glide از byte[] پشتیبانی می‌کند)؛
 *    ویدیو چون VideoView مسیرِ فایل می‌خواهد، در cacheDir به‌صورتِ موقت رمزگشایی و بعد از پخش پاک می‌شود.
 *  - اگر کلید Keystore خراب شود (مثل SessionStore)، کلید حذف و دوباره ساخته می‌شود؛ فایل‌های قدیمی
 *    دیگر باز نمی‌شوند و [canDecrypt] آن‌ها را پیدا می‌کند تا دوباره دانلود شوند (داده از سرور برمی‌گردد).
 */
object MediaCrypto {

    private const val MASTER_KEY_ALIAS = "_androidx_security_master_key_"
    private const val PLAY_DIR = "media-play"

    @Volatile
    private var cachedKey: MasterKey? = null

    /** همان کلیدِ SessionStore (AES256_GCM)؛ یک‌بار ساخته و کش می‌شود. */
    @Synchronized
    fun masterKey(context: Context): MasterKey {
        cachedKey?.let { return it }
        val key = try {
            MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build()
        } catch (e: Exception) {
            // کلید Keystore خراب/پاک شده: ورودی را حذف و دوباره می‌سازیم (مثل SessionStore).
            try {
                KeyStore.getInstance("AndroidKeyStore").apply { load(null) }.deleteEntry(MASTER_KEY_ALIAS)
            } catch (_: Exception) {
            }
            MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build()
        }
        cachedKey = key
        return key
    }

    private fun encryptedFile(context: Context, file: File): EncryptedFile =
        EncryptedFile.Builder(
            context, file, masterKey(context),
            EncryptedFile.FileEncryptionScheme.AES256_GCM_HKDF_4KB,
        ).build()

    /** فایلِ ساده را رمز کرده و در [target] می‌نویسد. false = رمزگذاری ناموفق بود. */
    fun encryptFile(context: Context, plain: File, target: File): Boolean {
        return try {
            target.parentFile?.mkdirs()
            encryptedFile(context, target).openFileOutput().use { out ->
                plain.inputStream().use { input -> input.copyTo(out) }
            }
            true
        } catch (e: Exception) {
            target.delete()
            false
        }
    }

    /** همه‌ی بایت‌های رمزگشایی‌شده؛ null یعنی فایل نیست یا با کلیدِ فعلی باز نمی‌شود. */
    fun openBytes(context: Context, file: File): ByteArray? {
        return try {
            if (!file.isFile) return null
            encryptedFile(context, file).openFileInput().use { it.readBytes() }
        } catch (e: Exception) {
            null
        }
    }

    /** بایت‌ها را مستقیم از آرایه رمز می‌کند (برای فایل کتابخانه). false = ناموفق. */
    fun encryptBytes(context: Context, bytes: ByteArray, target: File): Boolean {
        return try {
            target.parentFile?.mkdirs()
            encryptedFile(context, target).openFileOutput().use { it.write(bytes) }
            true
        } catch (e: Exception) {
            target.delete()
            false
        }
    }

    /** آیا فایل با کلیدِ فعلی باز می‌شود؟ (بدون خواندنِ کامل؛ فقط هدر + چند بایت اول) */
    fun canDecrypt(context: Context, file: File): Boolean {
        return try {
            if (!file.isFile) return false
            encryptedFile(context, file).openFileInput().use { it.read() >= 0 }
        } catch (e: Exception) {
            false
        }
    }

    /**
     * رمزگشایی به فایلِ موقتِ خصوصی (فقط برای VideoView که مسیرِ فایل می‌خواهد).
     * فایلِ برگشتی را فراخواننده بعد از پخش پاک کند؛ فایل‌های قدیمی‌تر از یک روز هم اینجا تمیز می‌شوند.
     */
    fun decryptToTemp(context: Context, file: File, suffix: String): File? {
        return try {
            val dir = File(context.cacheDir, PLAY_DIR).also { it.mkdirs() }
            val cutoff = System.currentTimeMillis() - 24L * 60 * 60 * 1000
            dir.listFiles()?.forEach { if (it.lastModified() < cutoff) it.delete() }
            val temp = File(dir, "${file.nameWithoutExtension}-${System.nanoTime()}.$suffix")
            encryptedFile(context, file).openFileInput().use { input ->
                temp.outputStream().use { out -> input.copyTo(out) }
            }
            temp
        } catch (e: IOException) {
            null
        } catch (e: Exception) {
            null
        }
    }
}
