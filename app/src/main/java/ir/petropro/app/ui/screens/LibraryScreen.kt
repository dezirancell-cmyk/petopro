package ir.petropro.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.petropro.app.core.Formatters
import ir.petropro.app.core.librarySyncText
import ir.petropro.app.core.visibleLibraries
import ir.petropro.app.domain.RoleTabs
import ir.petropro.app.network.LibraryDto
import ir.petropro.app.network.LibraryExerciseDto
import ir.petropro.app.ui.LibraryViewModel
import ir.petropro.app.ui.ViewModelFactory
import ir.petropro.app.ui.components.EmptyState
import ir.petropro.app.ui.components.ExerciseLibraryCard
import ir.petropro.app.ui.components.ExerciseMedia
import ir.petropro.app.ui.components.PetroCard
import ir.petropro.app.ui.components.Pill
import ir.petropro.app.ui.components.SecondaryButton
import ir.petropro.app.ui.components.petroFieldColors
import ir.petropro.app.ui.theme.PetroColors

/** نوع رسانه از روی پسوند آدرس (همان منطق MediaCacheManager). */
private fun mediaKindOf(url: String?): String? {
    if (url == null) return null
    val ext = url.substringBefore('?').substringAfterLast('.', "").lowercase()
    return when (ext) {
        "mp4", "webm", "mov" -> "video"
        "gif" -> "gif"
        else -> "image"
    }
}

/**
 * «کتابخانه حرکات» — مثل تب Library در وب (فقط مربی/مدیر): جستجو، فیلتر عضله و تجهیزات،
 * گرید دو ستونه با همان کارت ex-card وب، و جزئیات هر حرکت.
 * داده از فایلِ رمز شده‌ی گوشی خوانده می‌شود، پس آفلاین هم کامل کار می‌کند؛
 * رسانه‌ها در پس‌زمینه دانلود و رمز می‌شوند و حرکتِ بدون رسانه، جایِ عکسِ آن را نشان می‌دهد.
 */
@Composable
fun LibraryScreen(factory: ViewModelFactory, role: String? = null) {
    val vm: LibraryViewModel = viewModel(factory = factory)
    val ui by vm.ui.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var detail by remember { mutableStateOf<LibraryExerciseDto?>(null) }
    val libraries = visibleLibraries(ui.libraries, role == RoleTabs.ADMIN)

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(16.dp, 12.dp, 16.dp, 0.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    when {
                        !ui.loaded -> "در حال خواندن کتابخانه…"
                        ui.all.isEmpty() -> "کتابخانه هنوز دانلود نشده است."
                        else -> "${Formatters.fa(ui.filtered.size.toString())} حرکت از ${Formatters.fa(ui.all.size.toString())}"
                    },
                    color = PetroColors.TextDim, fontSize = 13.sp, modifier = Modifier.weight(1f),
                )
                SecondaryButton("همگام‌سازی", onClick = { vm.refresh() }, enabled = !ui.syncing)
            }
            if (ui.loaded && ui.all.isNotEmpty()) {
                Text(
                    "آخرین به‌روزرسانی: ${Formatters.jalaliDateTime(ui.lastSyncMillis)} — رسانه‌ها: ${Formatters.fa(ui.mediaDone.toString())} از ${Formatters.fa(ui.mediaTotal.toString())}",
                    color = PetroColors.TextMute, fontSize = 12.sp,
                )
            }
            ui.message?.let {
                Text(it, color = PetroColors.Yellow, fontSize = 12.sp, modifier = Modifier.clickable { vm.clearMessage() })
            }
            // انتخاب‌گر کتابخانه وب (renderLibrarySelector): کارت هر کتابخانه با تعداد حرکت؛
            // ضربه روی کارت، گرید را به همان کتابخانه محدود می‌کند (ضربه‌ی دوباره = همه)
            if (libraries.isNotEmpty()) {
                Text("انتخاب کتابخانه حرکات", color = PetroColors.Text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                libraries.forEach { lib ->
                    LibrarySelectorCard(
                        lib = lib,
                        selected = ui.filters.source == lib.key,
                        onClick = {
                            if (!lib.enabled) {
                                Toast.makeText(context, "ابتدا این کتابخانه را فعال کنید", Toast.LENGTH_SHORT).show()
                            } else {
                                vm.setSource(if (ui.filters.source == lib.key) null else lib.key)
                            }
                        },
                    )
                }
            }
            OutlinedTextField(
                value = ui.filters.query,
                onValueChange = { vm.setQuery(it) },
                label = { Text("جستجو در حرکات…") },
                singleLine = true,
                colors = petroFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip("همه", ui.filters.muscle == null && ui.filters.equipment == null && !ui.filters.favoritesOnly && !ui.filters.correctiveOnly) { vm.clearFilters() }
                FilterChip("★ علاقمندی‌ها", ui.filters.favoritesOnly, selectedColor = PetroColors.Yellow) { vm.toggleFavoritesOnly() }
                if (ui.correctiveCount > 0) {
                    FilterChip(
                        "حرکات اصلاحی (${Formatters.fa(ui.correctiveCount.toString())})",
                        ui.filters.correctiveOnly, selectedColor = PetroColors.Green,
                    ) { vm.toggleCorrectiveOnly() }
                }
                ui.muscles.forEach { m ->
                    FilterChip(m, ui.filters.muscle == m) { vm.setMuscle(if (ui.filters.muscle == m) null else m) }
                }
            }
            if (ui.equipments.isNotEmpty()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ui.equipments.forEach { e ->
                        FilterChip(e, ui.filters.equipment == e) { vm.setEquipment(if (ui.filters.equipment == e) null else e) }
                    }
                }
            }
        }
        if (!ui.loaded) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = PetroColors.Brand)
            }
        } else if (ui.all.isEmpty()) {
            EmptyState("کتابخانه هنوز دانلود نشده است. یک‌بار به اینترنت وصل شوید و «همگام‌سازی» را بزنید؛ بعد از آن همه‌ی حرکات و GIFها بدون اینترنت در دسترس‌اند.")
        } else if (ui.filtered.isEmpty()) {
            EmptyState("حرکتی با این فیلتر پیدا نشد.")
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 110.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(ui.filtered, key = { it.id }) { ex ->
                    ExerciseLibraryCard(
                        nameFa = ex.nameFa,
                        nameEn = ex.name,
                        equipmentFa = ex.equipmentFa,
                        musclesFa = ex.primaryMusclesFa,
                        localMediaPath = ui.doneMedia[ex.mainImage],
                        mediaKind = mediaKindOf(ex.mainImage),
                        isFavorite = ex.isFavorite,
                        onClick = { detail = ex },
                        onFavoriteClick = { vm.toggleFavorite(ex.id) },
                    )
                }
            }
        }
    }

    detail?.let { ex ->
        ExerciseDetailDialog(
            ex = ex,
            localMediaPath = ui.doneMedia[ex.mainImage],
            mediaKind = mediaKindOf(ex.mainImage),
            onFavorite = { vm.toggleFavorite(ex.id) },
            onDismiss = { detail = null },
        )
    }
}

@Composable
private fun FilterChip(label: String, selected: Boolean, selectedColor: androidx.compose.ui.graphics.Color = PetroColors.Brand, onClick: () -> Unit) {
    Pill(
        label, if (selected) selectedColor else PetroColors.TextMute,
        Modifier.clickable(onClick = onClick),
    )
}

/** جزئیات حرکت وب (ex-detail): تصویر بزرگ، تگ‌ها و دستورالعمل شماره‌دار. */
@Composable
private fun ExerciseDetailDialog(
    ex: LibraryExerciseDto,
    localMediaPath: String?,
    mediaKind: String?,
    onFavorite: () -> Unit,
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
            TextButton(onClick = onFavorite) {
                Text(if (ex.isFavorite) "★ حذف از علاقمندی‌ها" else "☆ افزودن به علاقمندی‌ها", color = PetroColors.Yellow)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("بستن", color = PetroColors.Brand) }
        },
    )
}

/** کارت کتابخانه در انتخاب‌گر وب (.lib-card در renderLibrarySelector). */
@Composable
private fun LibrarySelectorCard(lib: LibraryDto, selected: Boolean, onClick: () -> Unit) {
    PetroCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        lib.labelFa ?: lib.key,
                        color = if (lib.enabled) PetroColors.Text else PetroColors.TextDim,
                        fontWeight = FontWeight.Bold, fontSize = 15.sp,
                    )
                    if (lib.animated) Pill("GIF انیمیشنی", PetroColors.Brand)
                    if (lib.custom) Pill("سفارشی", PetroColors.TextDim)
                    if (selected) Pill("انتخاب‌شده", PetroColors.Green)
                    if (!lib.enabled) Pill("غیرفعال", PetroColors.Red)
                }
                lib.descFa?.takeIf { it.isNotBlank() }?.let {
                    Text(it, color = PetroColors.TextDim, fontSize = 12.sp)
                }
                Text(
                    "${lib.count} حرکت · مجوز: ${lib.license ?: "نامشخص"} · ${librarySyncText(lib.syncedAt)}",
                    color = PetroColors.TextDim, fontSize = 12.sp,
                )
            }
        }
    }
}
