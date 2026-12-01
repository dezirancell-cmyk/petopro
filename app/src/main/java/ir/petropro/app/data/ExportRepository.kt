package ir.petropro.app.data

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import ir.petropro.app.network.ApiErrors
import ir.petropro.app.network.ApiService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * خروجی گزارش پیشرفت (GET /api/export/progress) — فایل باینری xlsx/pdf از سرور.
 * در وب دکمه‌ای برای آن نیست؛ فایل در پوشه‌ی Downloads گوشی ذخیره و با Intent باز می‌شود.
 * اگر سرور کتابخانه‌های Excel/PDF را نصب نکرده باشد ۵۰۱ می‌دهد و پیام سرور نشان داده می‌شود.
 */
class ExportRepository(private val api: ApiService) {
    suspend fun download(context: Context, format: String, athleteId: Int?): Result<Uri> {
        return try {
            val resp = api.exportProgress(format, athleteId)
            if (!resp.isSuccessful) {
                val msg = resp.errorBody()?.string()?.let { ApiErrors.parse(it)?.error } ?: "دریافت خروجی انجام نشد"
                return Result.failure(IllegalStateException(msg))
            }
            val bytes = resp.body()?.bytes() ?: return Result.failure(IllegalStateException("فایل خالی دریافت شد"))
            val ext = if (format == "pdf") "pdf" else "xlsx"
            val mime = if (format == "pdf") "application/pdf"
            else "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            val name = "progress-report.$ext"
            val uri = withContext(Dispatchers.IO) {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                    put(MediaStore.MediaColumns.MIME_TYPE, mime)
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                val resolver = context.contentResolver
                val outUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: throw IllegalStateException("ذخیره‌ی فایل در Downloads ممکن نشد")
                resolver.openOutputStream(outUri)?.use { it.write(bytes) }
                    ?: throw IllegalStateException("ذخیره‌ی فایل در Downloads ممکن نشد")
                outUri
            }
            Result.success(uri)
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.message ?: "دریافت خروجی انجام نشد"))
        }
    }
}
