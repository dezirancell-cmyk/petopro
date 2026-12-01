package ir.petropro.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import ir.petropro.app.core.Formatters
import ir.petropro.app.network.CreateFoodRequest
import ir.petropro.app.network.FoodDto
import ir.petropro.app.ui.DietBuilderViewModel
import ir.petropro.app.ui.components.PrimaryButton
import ir.petropro.app.ui.components.TablerIcon
import ir.petropro.app.ui.components.petroFieldColors
import ir.petropro.app.ui.theme.PetroColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * بانک مواد غذایی عین openFoodBankModal وب: جستجو (debounce ۲۵۰ms) + «+ افزودن» +
 * جدول (نام، دسته، وزن پیش‌فرض، کالری، پروتئین، کربوهیدرات، چربی، حذفِ غذای سفارشی) +
 * فرم افزودن (POST /api/foods) + «بستن». اعداد لاتین‌اند؛ حذف فقط برای source=custom.
 */
@Composable
fun FoodBankDialog(
    dietVm: DietBuilderViewModel,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var rows by remember { mutableStateOf<List<FoodDto>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var showAdd by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<FoodDto?>(null) }
    var nfName by remember { mutableStateOf("") }
    var nfCat by remember { mutableStateOf("") }
    var nfAmt by remember { mutableStateOf("") }
    var nfCal by remember { mutableStateOf("") }
    var nfPro by remember { mutableStateOf("") }
    var nfCarb by remember { mutableStateOf("") }
    var nfFat by remember { mutableStateOf("") }
    var addError by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    fun load(q: String) {
        scope.launch {
            rows = null
            error = null
            dietVm.searchFoods(q)
                .onSuccess { rows = it }
                .onFailure { error = it.message; rows = emptyList() }
        }
    }

    // جستجو با debounce ۲۵۰ms مثل وب؛ بار اول هم با همان تاخیر اجرا می‌شود
    LaunchedEffect(query) {
        delay(250)
        load(query.trim())
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
            color = PetroColors.Panel,
            border = androidx.compose.foundation.BorderStroke(1.dp, PetroColors.Border),
        ) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TablerIcon("apple", tint = PetroColors.Text, size = 20.dp)
                    Text("بانک مواد غذایی", color = PetroColors.Text, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                }
                OutlinedTextField(
                    value = query, onValueChange = { query = it }, singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("جستجوی ماده غذایی...") }, colors = petroFieldColors(),
                )
                Row(Modifier.fillMaxWidth()) {
                    Spacer(Modifier.weight(1f))
                    PrimaryButton("+ افزودن", onClick = { showAdd = !showAdd })
                }
                if (showAdd) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = nfName, onValueChange = { nfName = it }, singleLine = true,
                                modifier = Modifier.weight(1f), label = { Text("نام ماده غذایی") }, colors = petroFieldColors(),
                            )
                            OutlinedTextField(
                                value = nfCat, onValueChange = { nfCat = it }, singleLine = true,
                                modifier = Modifier.weight(1f), label = { Text("دسته (مثلاً پروتئین)") }, colors = petroFieldColors(),
                            )
                        }
                        OutlinedTextField(
                            value = nfAmt, onValueChange = { nfAmt = Formatters.normalizeDigits(it) }, singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("وزن معمول یک واحد (گرم) — مثلاً یک عدد تخم‌مرغ یا یک کف نان") },
                            colors = petroFieldColors(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NumField("کالری/۱۰۰g", nfCal, { nfCal = it }, Modifier.weight(1f))
                            NumField("پروتئین/۱۰۰g", nfPro, { nfPro = it }, Modifier.weight(1f))
                            NumField("کربوهیدرات/۱۰۰g", nfCarb, { nfCarb = it }, Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            NumField("چربی/۱۰۰g", nfFat, { nfFat = it }, Modifier.weight(1f))
                            PrimaryButton(
                                if (saving) "در حال ثبت…" else "ثبت",
                                enabled = !saving,
                                onClick = {
                                    if (nfName.isBlank()) {
                                        addError = "نام ماده غذایی را وارد کنید"
                                        return@PrimaryButton
                                    }
                                    addError = null
                                    saving = true
                                    scope.launch {
                                        dietVm.createFood(
                                            CreateFoodRequest(
                                                nameFa = nfName.trim(),
                                                category = nfCat.trim().ifEmpty { null },
                                                calories = Formatters.normalizeDigits(nfCal).toDoubleOrNull() ?: 0.0,
                                                protein = Formatters.normalizeDigits(nfPro).toDoubleOrNull() ?: 0.0,
                                                carbs = Formatters.normalizeDigits(nfCarb).toDoubleOrNull() ?: 0.0,
                                                fat = Formatters.normalizeDigits(nfFat).toDoubleOrNull() ?: 0.0,
                                                defaultAmountG = Formatters.normalizeDigits(nfAmt).toDoubleOrNull() ?: 100.0,
                                            ),
                                        ).onSuccess {
                                            Toast.makeText(context, "اضافه شد", Toast.LENGTH_SHORT).show()
                                            nfName = ""; nfCat = ""; nfAmt = ""; nfCal = ""; nfPro = ""; nfCarb = ""; nfFat = ""
                                            showAdd = false
                                            load(query.trim())
                                        }.onFailure { addError = it.message }
                                        saving = false
                                    }
                                },
                            )
                        }
                        addError?.let { Text(it, color = PetroColors.Red, fontSize = 13.sp) }
                    }
                }
                Box(Modifier.fillMaxWidth()) {
                    when {
                        rows == null -> Text("در حال دریافت…", color = PetroColors.TextDim, fontSize = 13.sp)
                        rows!!.isEmpty() -> Column(
                            Modifier.fillMaxWidth().padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            TablerIcon("apple", tint = PetroColors.TextMute, size = 28.dp)
                            Text(error ?: "چیزی یافت نشد", color = PetroColors.TextMute, fontSize = 13.sp)
                        }
                        else -> {
                            val hScroll = rememberScrollState()
                            Box(Modifier.fillMaxWidth().horizontalScroll(hScroll)) {
                                LazyColumn(Modifier.width(568.dp).heightIn(max = 340.dp)) {
                                    item {
                                        FoodBankRow(
                                            listOf("نام", "دسته", "پیش‌فرض", "کالری", "پروتئین", "کربوهیدرات", "چربی", ""),
                                            header = true,
                                        )
                                    }
                                    items(rows!!, key = { it.id }) { f ->
                                        FoodBankRow(
                                            listOf(
                                                f.nameFa,
                                                f.category ?: "",
                                                "${Math.round(f.defaultAmountG)} گرم",
                                                Math.round(f.calories).toString(),
                                                Formatters.weight(f.protein),
                                                Formatters.weight(f.carbs),
                                                Formatters.weight(f.fat),
                                                "",
                                            ),
                                            onDelete = if (f.source == "custom") ({ deleteTarget = f }) else null,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth()) {
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onDismiss) { Text("بستن", color = PetroColors.TextDim) }
                }
            }
        }
    }

    deleteTarget?.let { f ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = PetroColors.Panel,
            title = { Text("حذف ماده‌ی غذایی", color = PetroColors.Text) },
            text = { Text("این ماده غذایی حذف شود؟", color = PetroColors.TextDim) },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        dietVm.deleteFood(f.id)
                            .onSuccess {
                                Toast.makeText(context, "حذف شد", Toast.LENGTH_SHORT).show()
                                load(query.trim())
                            }
                            .onFailure { error = it.message }
                    }
                    deleteTarget = null
                }) { Text("حذف", color = PetroColors.Red) }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("انصراف", color = PetroColors.TextDim) } },
        )
    }
}

@Composable
private fun NumField(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = value, onValueChange = { onChange(Formatters.normalizeDigits(it)) }, singleLine = true,
        modifier = modifier, label = { Text(label) }, colors = petroFieldColors(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
    )
}

/** یک ردیف جدول بانک غذا — عرض ثابت با اسکرول افقی، مثل جدول وب در موبایل */
@Composable
private fun FoodBankRow(cells: List<String>, header: Boolean = false, onDelete: (() -> Unit)? = null) {
    val widths = listOf(130.dp, 90.dp, 80.dp, 56.dp, 56.dp, 72.dp, 48.dp)
    Row(
        Modifier.width(568.dp).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        cells.take(7).forEachIndexed { i, text ->
            Box(Modifier.width(widths[i]), contentAlignment = Alignment.Center) {
                Text(
                    text,
                    color = if (header) PetroColors.TextDim else PetroColors.Text,
                    fontSize = if (header) 12.sp else 12.5.sp,
                    fontWeight = if (header) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 2,
                )
            }
        }
        // ستون هشتم: دکمه‌ی حذف، فقط برای غذای سفارشی (source=custom)
        Box(Modifier.width(36.dp), contentAlignment = Alignment.Center) {
            if (onDelete != null) {
                Box(
                    Modifier.size(26.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
                        .background(PetroColors.Red.copy(alpha = 0.12f))
                        .clickable { onDelete() },
                    contentAlignment = Alignment.Center,
                ) { TablerIcon("trash", tint = PetroColors.Red, size = 14.dp) }
            }
        }
    }
}
