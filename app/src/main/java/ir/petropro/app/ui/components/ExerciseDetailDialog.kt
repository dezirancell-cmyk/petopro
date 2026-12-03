package ir.petropro.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.petropro.app.core.Formatters
import ir.petropro.app.core.JsonLists
import ir.petropro.app.network.LibraryExerciseDto
import ir.petropro.app.ui.ExerciseUi
import ir.petropro.app.ui.theme.PetroColors

/**
 * جزئیات حرکت وب (ex-detail در openExerciseDetail): تصویر بزرگ، تگ‌ها و دستورالعمل
 * شماره‌دار. در وب با ضربه روی تصویرِ کارت حرکت باز می‌شود — همان‌جا دستورالعمل
 * دیده می‌شود، نه زیر کارت. در صفحه‌ی تمرین علاقمندی معنا ندارد (onFavorite = null)
 * و دکمه‌ی آن نشان داده نمی‌شود؛ در کتابخانه با همان هندلر قبلی صدا زده می‌شود.
 */
@Composable
fun ExerciseDetailDialog(
    ex: LibraryExerciseDto,
    localMediaPath: String?,
    mediaKind: String?,
    onFavorite: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PetroColors.Panel,
        title = {
            Text(
                if (!ex.nameFa.isNullOrBlank() && ex.nameFa != ex.name) "${ex.nameFa} - ${ex.name}" else ex.nameFa ?: ex.name,
                color = PetroColors.Text, fontWeight = FontWeight.Bold, fontSize = 16.sp,
            )
        },
        text = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.4f),
                ) {
                    ExerciseMedia(
                        localMediaPath = localMediaPath, mediaKind = mediaKind,
                        modifier = Modifier.fillMaxSize(), crop = false,
                        fallbackIcon = "barbell", fallbackSize = 40.dp,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ex.equipmentFa?.let { Pill(it, PetroColors.Brand) }
                    ex.categoryFa?.let { Pill(it, PetroColors.TextDim) }
                    ex.levelFa?.let { Pill(it, PetroColors.Green) }
                    ex.sourceFa?.let { Pill(it, PetroColors.TextMute) }
                }
                if (ex.primaryMusclesFa.isNotEmpty()) {
                    Text("عضلات: ${ex.primaryMusclesFa.joinToString(" • ")}", color = PetroColors.TextDim, fontSize = 13.sp)
                }
                if (ex.instructionLines.isNotEmpty()) {
                    Text("دستورالعمل", color = PetroColors.Text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    ex.instructionLines.forEachIndexed { i, line ->
                        Text("${Formatters.fa((i + 1).toString())}. $line", color = PetroColors.TextDim, fontSize = 13.sp)
                    }
                } else {
                    Text("برای این حرکت دستورالعملی ثبت نشده است.", color = PetroColors.TextMute, fontSize = 13.sp)
                }
            }
        },
        confirmButton = {
            if (onFavorite != null) {
                TextButton(onClick = onFavorite) {
                    Text(if (ex.isFavorite) "★ حذف از علاقمندی‌ها" else "☆ افزودن به علاقمندی‌ها", color = PetroColors.Yellow)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("بستن", color = PetroColors.Brand) }
        },
    )
}

/**
 * ورودیِ دیالوگ جزئیات از روی حرکتِ برنامه: نام و عضلات و دستورالعمل و تصاویر از
 * همان فیلدهای آیتم می‌آیند؛ یادداشت مربی (notes) در دیالوگ جایی ندارد و منتقل
 * نمی‌شود — مثل وب که در کارت تمرین هم نشانش نمی‌دهد.
 */
fun exerciseDetailDto(ex: ExerciseUi): LibraryExerciseDto {
    val item = ex.item
    return LibraryExerciseDto(
        id = item.exerciseId,
        name = item.name,
        nameFa = item.nameFa,
        equipmentFa = item.equipmentFa,
        primaryMusclesFa = JsonLists.decode(item.musclesFa),
        instructionsFa = JsonLists.decode(item.instructionsFa)
            .ifEmpty { JsonLists.decode(item.instructionsEn) },
        images = JsonLists.decode(item.imageUrlsJson),
    )
}
