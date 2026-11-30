package ir.petropro.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import ir.petropro.app.core.Formatters
import ir.petropro.app.ui.components.petroFieldColors
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.petropro.app.ui.Navigator
import ir.petropro.app.ui.ProgramViewModel
import ir.petropro.app.ui.Screen
import ir.petropro.app.ui.ViewModelFactory
import ir.petropro.app.ui.components.EmptyState
import ir.petropro.app.ui.components.PetroCard
import ir.petropro.app.ui.components.LimeButton
import ir.petropro.app.ui.components.TablerIcon
import ir.petropro.app.ui.theme.PetroColors

/** «برنامه من» با زیرتب‌ها مثل وب (MYPROGRAM_SUBTABS): تمرین ← فعلاً کامل؛ تغذیه ← خواندنی؛ بقیه در مرحله‌های بعد */
@Composable
fun MyProgramScreen(factory: ViewModelFactory, navigator: Navigator) {
    var sub by rememberSaveable { mutableStateOf("training") }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(16.dp, 12.dp, 16.dp, 0.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SubTabTile("برنامه تمرینی", "barbell", sub == "training", Modifier.weight(1f)) { sub = "training" }
            SubTabTile("برنامه تغذیه", "apple", sub == "diet", Modifier.weight(1f)) { sub = "diet" }
        }
        if (sub == "diet") DietScreen(factory) else TrainingContent(factory, navigator)
    }
}

/** کاشی زیرتب مثل وب: فعال = گرادیان آبی→بنفش */
@Composable
private fun SubTabTile(label: String, icon: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val bg = if (selected) Brush.horizontalGradient(listOf(PetroColors.Brand, PetroColors.Brand2)) else SolidColor(PetroColors.Panel2)
    Column(
        modifier.clip(RoundedCornerShape(14.dp)).background(bg).clickable(onClick = onClick).padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        TablerIcon(icon, tint = if (selected) Color.White else PetroColors.TextDim, size = 26.dp)
        Text(label, color = if (selected) Color.White else PetroColors.TextDim, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun TrainingContent(factory: ViewModelFactory, navigator: Navigator) {
    val vm: ProgramViewModel = viewModel(factory = factory)
    val ui by vm.ui.collectAsStateWithLifecycle()
    val program = ui.program
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showWeek by remember { mutableStateOf(false) }
    var weightText by remember { mutableStateOf("") }
    var weightError by remember { mutableStateOf<String?>(null) }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (program == null) {
            item { EmptyState("هنوز برنامه‌ای برای شما ثبت نشده است. پس از اتصال به اینترنت، همگام‌سازی کنید.") }
        } else {
            item {
                PetroCard {
                    Text(program.title, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = PetroColors.Brand)
                    if (!program.notes.isNullOrBlank()) Text(program.notes, color = PetroColors.TextDim, fontSize = 13.sp)
                }
            }
            items(ui.days, key = { it.day.id }) { row ->
                PetroCard(onClick = { navigator.push(Screen.Workout(row.day.id)) }) {
                    Text(row.day.dayName, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = PetroColors.Text)
                    Text("${row.itemCount} حرکت", color = PetroColors.TextDim, fontSize = 13.sp)
                }
            }
            item {
                PetroCard {
                    Text("پایان هفته", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = PetroColors.Text)
                    Text(
                        "وقتی چرخه‌ی تمرین این هفته تمام شد، وزن بدن را ثبت کنید تا پیشرفت هفته ذخیره و برنامه برای هفته‌ی بعد بازنشانی شود (مثل وب). بدون اینترنت هم ثبت می‌شود و پس از اتصال ارسال می‌شود.",
                        color = PetroColors.TextDim, fontSize = 13.sp,
                    )
                    LimeButton("ثبت پیشرفت هفته", modifier = Modifier.fillMaxWidth(), onClick = {
                        scope.launch {
                            weightText = vm.suggestedWeight()?.let { Formatters.weight(it) }.orEmpty()
                            weightError = null
                            showWeek = true
                        }
                    })
                }
            }
        }
    }

    if (showWeek) {
        AlertDialog(
            onDismissRequest = { showWeek = false },
            containerColor = PetroColors.Panel,
            title = { Text("وزن‌کشی پایان هفته", color = PetroColors.Text) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "با ثبت هفته، ست‌های ثبت‌شده‌ی این هفته از صفحه‌ی برنامه پاک می‌شود و در «پیشرفت» ذخیره می‌ماند.",
                        color = PetroColors.TextDim, fontSize = 13.sp,
                    )
                    OutlinedTextField(
                        value = weightText, onValueChange = { weightText = it }, singleLine = true,
                        label = { Text("وزن فعلی بدن (kg)") }, colors = petroFieldColors(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    )
                    weightError?.let { Text(it, color = PetroColors.Red, fontSize = 12.sp) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val w = Formatters.normalizeDigits(weightText).toDoubleOrNull()
                    if (w == null || w < 20.0 || w > 400.0) {
                        weightError = "وزن باید عددی بین ۲۰ تا ۴۰۰ کیلوگرم باشد"
                    } else {
                        showWeek = false
                        vm.saveWeek(w)
                        Toast.makeText(context, "پیشرفت هفته ثبت شد؛ پس از اتصال به سرور ارسال می‌شود", Toast.LENGTH_LONG).show()
                    }
                }) { Text("ثبت هفته", color = PetroColors.Brand) }
            },
            dismissButton = { TextButton(onClick = { showWeek = false }) { Text("انصراف", color = PetroColors.TextDim) } },
        )
    }
}
