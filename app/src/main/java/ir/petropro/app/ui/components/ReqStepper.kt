package ir.petropro.app.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.petropro.app.core.Formatters
import ir.petropro.app.core.reqStepperNext
import ir.petropro.app.ui.theme.PetroColors

/** برچسب فیلد فرم وب (.req-form label): 13.5px، آبی، بولد، با آیکون؛ ستاره‌ی قرمز برای فیلد اجباری. */
@Composable
fun ReqLabel(icon: String, text: String, required: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)) {
        TablerIcon(icon, tint = PetroColors.Brand, size = 16.dp)
        Text(text, color = PetroColors.Brand, fontSize = 13.5.sp, lineHeight = 13.5.sp * PEX_LINE_HEIGHT_FACTOR, fontWeight = FontWeight.Bold)
        if (required) Text("*", color = PetroColors.Red, fontSize = 13.5.sp, lineHeight = 13.5.sp * PEX_LINE_HEIGHT_FACTOR, fontWeight = FontWeight.Bold)
    }
}

/** ارتفاع کلید دوگزینه‌ای جنسیت وب (.req-gender-toggle: ‏height:42px‏). */
val REQ_GENDER_TOGGLE_HEIGHT = 42.dp

/** کلید دوگزینه‌ای جنسیت وب (.req-gender-toggle): مرد | زن، ارتفاع 42dp، گزینه‌ی انتخاب‌شده گرادیان برند. */
@Composable
fun ReqGenderToggle(selected: String, onSelect: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(REQ_GENDER_TOGGLE_HEIGHT).clip(RoundedCornerShape(9.dp))
            .border(1.dp, PetroColors.Border, RoundedCornerShape(9.dp)),
    ) {
        ReqGenderOpt("مرد", selected == "male", Modifier.weight(1f)) { onSelect("male") }
        Box(Modifier.width(1.dp).fillMaxHeight().background(PetroColors.Border))
        ReqGenderOpt("زن", selected == "female", Modifier.weight(1f)) { onSelect("female") }
    }
}

@Composable
private fun ReqGenderOpt(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.fillMaxHeight().then(
            if (selected) Modifier.background(Brush.horizontalGradient(listOf(PetroColors.Brand, PetroColors.Brand2)))
            else Modifier.background(PetroColors.Panel2),
        ).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = if (selected) Color.White else PetroColors.TextDim, fontSize = 13.5.sp, lineHeight = 13.5.sp * PEX_LINE_HEIGHT_FACTOR, fontWeight = FontWeight.ExtraBold)
    }
}

/**
 * قدم‌زننده‌ی عددی وب (.req-number): دکمه‌های − و + به عرض 38dp و مقدارِ وسط
 * (قابل‌تایپ، ارقام فارسی در نمایش و لاتین در ذخیره‌سازی، مثل reqNumStep).
 * در فرم درخواست و فرم آنالیز بدن استفاده می‌شود.
 */
@Composable
fun ReqStepper(value: Double, step: Double, min: Double, max: Double, onValueChange: (Double) -> Unit) {
    fun display(v: Double): String = Formatters.fa(Formatters.weight(v))
    var text by remember { mutableStateOf(display(value)) }
    LaunchedEffect(value) {
        val d = display(value)
        if (d != text) text = d
    }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp))
            .border(1.dp, PetroColors.Border, RoundedCornerShape(9.dp))
            .background(PetroColors.Panel2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.width(38.dp).fillMaxHeight().clickable { onValueChange(reqStepperNext(value, -1, step, min, max)) },
            contentAlignment = Alignment.Center,
        ) { Text("−", color = PetroColors.TextDim, fontSize = 18.sp) }
        Box(Modifier.width(1.dp).fillMaxHeight().background(PetroColors.Border))
        BasicTextField(
            value = text,
            onValueChange = { raw ->
                val normalized = Formatters.normalizeDigits(raw).filter { it.isDigit() || it == '.' }
                text = Formatters.fa(normalized)
                normalized.toDoubleOrNull()?.let { onValueChange(minOf(max, maxOf(min, it))) }
            },
            textStyle = TextStyle(color = PetroColors.Text, fontSize = 14.sp, lineHeight = 14.sp * PEX_LINE_HEIGHT_FACTOR, textAlign = TextAlign.Center),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f).padding(vertical = 9.dp),
        )
        Box(Modifier.width(1.dp).fillMaxHeight().background(PetroColors.Border))
        Box(
            Modifier.width(38.dp).fillMaxHeight().clickable { onValueChange(reqStepperNext(value, 1, step, min, max)) },
            contentAlignment = Alignment.Center,
        ) { Text("+", color = PetroColors.TextDim, fontSize = 18.sp) }
    }
}


/** فیلد متنی هم‌ظاهر با input/textarea وب (.req-form input): padding ‏9×12، فونت 14، گوشه‌ی 9، حاشیه‌ی ۱dp. */
@Composable
fun ReqTextBox(
    value: String,
    onValueChange: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    placeholder: String = "",
    readOnly: Boolean = false,
    multiline: Boolean = false,
) {
    androidx.compose.foundation.text.BasicTextField(
        value = value, onValueChange = onValueChange, readOnly = readOnly,
        textStyle = TextStyle(color = if (readOnly) PetroColors.TextDim else PetroColors.Text, fontSize = 14.sp, lineHeight = 14.sp * PEX_LINE_HEIGHT_FACTOR),
        cursorBrush = androidx.compose.ui.graphics.SolidColor(PetroColors.Brand),
        singleLine = !multiline,
        modifier = modifier.fillMaxWidth(),
        decorationBox = { inner ->
            androidx.compose.foundation.layout.Box(
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(9.dp))
                    .background(PetroColors.Bg2)
                    .border(1.dp, PetroColors.Border, RoundedCornerShape(9.dp))
                    .then(if (multiline) Modifier.heightIn(min = 70.dp) else Modifier)
                    .padding(horizontal = 12.dp, vertical = 9.dp),
            ) {
                if (value.isEmpty() && placeholder.isNotEmpty()) {
                    Text(placeholder, color = PetroColors.TextMute, fontSize = 14.sp, lineHeight = 14.sp * PEX_LINE_HEIGHT_FACTOR)
                }
                inner()
            }
        },
    )
}

/** چک‌باکس کوچکِ هم‌اندازه با چک‌باکس وب (۱۸dp)، به‌جای Checkbox مواد که ۴۸dp جا می‌گیرد. */
@Composable
fun ReqCheckbox(checked: Boolean, modifier: Modifier = Modifier) {
    androidx.compose.foundation.layout.Box(
        modifier.size(18.dp).clip(RoundedCornerShape(4.dp))
            .background(if (checked) PetroColors.Brand else Color.Transparent)
            .border(1.5.dp, if (checked) PetroColors.Brand else PetroColors.TextMute, RoundedCornerShape(4.dp)),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) TablerIcon("check", tint = Color.White, size = 13.dp)
    }
}
