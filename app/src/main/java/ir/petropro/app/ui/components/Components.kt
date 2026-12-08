package ir.petropro.app.ui.components

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.petropro.app.ui.theme.PetroColors
import ir.petropro.app.ui.theme.PetroShapes

private val cardShape = RoundedCornerShape(PetroShapes.Radius)
private val smShape = RoundedCornerShape(PetroShapes.RadiusSm)

/** معادل .card در وب: پس‌زمینه‌ی panel، حاشیه‌ی border، گوشه‌ی ۱۴، فاصله‌ی داخلی ۱۸.
 *  [۰٫۱۳٫۴۹] کاشی «بیشتر» وب (.dash-quicklink-btn) حاشیه‌ی نامتقارن (‏16px 6px 13px‏)
 *  و حاشیه‌ی ۱٫۵px دارد — با contentPadding و borderWidth می‌آید، بی‌آنکه پیش‌فرضِ
 *  بقیه‌ی کارت‌ها عوض شود. */
@Composable
fun PetroCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    padding: Int = 18,
    centerContent: Boolean = false,
    borderWidth: Dp = 1.dp,
    contentPadding: PaddingValues? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val base = if (onClick != null) modifier.clip(cardShape).clickable(onClick = onClick) else modifier
    Surface(
        modifier = base.fillMaxWidth(),
        shape = cardShape,
        color = PetroColors.Panel,
        border = BorderStroke(borderWidth, PetroColors.Border),
    ) {
        Column(
            Modifier.padding(contentPadding ?: PaddingValues(padding.dp)).let { if (centerContent) it.fillMaxHeight() else it },
            verticalArrangement = if (centerContent) Arrangement.Center else Arrangement.spacedBy(8.dp),
            content = content,
        )
    }
}

/** فیلد انتخاب (معادل select وب): فیلد فقط‌خواندنی + منوی کشویی. */
@Composable
fun SelectField(
    label: String = "",
    value: String,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier) {
        if (label.isNotBlank()) Text(label, color = PetroColors.TextDim, fontSize = 12.sp)
        Box {
            OutlinedTextField(
                value = value,
                onValueChange = {},
                modifier = Modifier.fillMaxWidth(),
                readOnly = true,
                singleLine = true,
                colors = petroFieldColors(),
                textStyle = TextStyle(color = PetroColors.Text, fontSize = 14.sp),
                placeholder = if (placeholder.isBlank()) null else {
                    { Text(placeholder, color = PetroColors.TextMute, fontSize = 14.sp) }
                },
                trailingIcon = { TablerIcon("chevron-down", tint = PetroColors.TextDim, size = 18.dp) },
            )
            // ناحیه‌ی لمسی روی فیلد که منو را باز می‌کند (فیلد فقط‌خواندنی است).
            Box(Modifier.matchParentSize().clickable { expanded = true })
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEach { (key, optLabel) ->
                    DropdownMenuItem(
                        text = { Text(optLabel, color = PetroColors.Text) },
                        onClick = { expanded = false; onSelect(key) },
                    )
                }
            }
        }
    }
}

/** دکمه‌ی اصلی: گرادیان آبی→بنفش مثل وب */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: String? = null,
    fontSize: TextUnit = 13.5.sp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
) {
    val brush: Brush = if (enabled) Brush.horizontalGradient(listOf(PetroColors.Brand, PetroColors.Brand2)) else SolidColor(PetroColors.Panel2)
    Box(
        modifier.clip(smShape).background(brush).clickable(enabled = enabled, onClick = onClick).padding(contentPadding),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (icon != null) TablerIcon(icon, tint = if (enabled) Color.White else PetroColors.TextMute, size = 18.dp)
            Text(text, color = if (enabled) Color.White else PetroColors.TextMute, fontWeight = FontWeight.SemiBold, fontSize = fontSize)
        }
    }
}

/** دکمه‌ی لیمویی وب («+ برنامه جدید»، «ثبت پیشرفت هفته»، «پیشنهاد بعدی» در پیشنهاد) */
@Composable
/**
 * دکمه‌ی نئون وب (.btn.btn-neon): اندازه‌ی پیش‌فرض 13.5sp برابر .btn وب؛ برای دکمه‌ی
 * «+ برنامه جدید» بالای «برنامه من» وب .btn-sm است (12.5px با padding کمتر).
 */
fun LimeButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: String? = null,
    fontSize: TextUnit = 13.5.sp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
) {
    Box(
        modifier.clip(smShape).background(if (enabled) PetroColors.Lime else PetroColors.Panel2)
            .clickable(enabled = enabled, onClick = onClick).padding(contentPadding),
        contentAlignment = Alignment.Center,
    ) {
        if (icon != null) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TablerIcon(icon, tint = if (enabled) PetroColors.OnLime else PetroColors.TextMute, size = 18.dp)
                Text(text, color = if (enabled) PetroColors.OnLime else PetroColors.TextMute, fontWeight = FontWeight.Bold, fontSize = fontSize)
            }
        } else {
            Text(text, color = if (enabled) PetroColors.OnLime else PetroColors.TextMute, fontWeight = FontWeight.Bold, fontSize = fontSize)
        }
    }
}

/** دکمه‌ی زردِ گرادیانی وب (.btn-yellow — «ثبت پیشرفت هفته»): گرادیان ۱۳۵ درجه‌ی
 * زرد به طلایی (#d99a1f) با متن تیره‌ی #1b2436؛ در وب گرادیان قطری است ولی روی
 * دکمه‌ی تمام‌عرض تقریباً افقی دیده می‌شود (نمونه‌برداری رنگ از اسکرین‌شات وب:
 * چپ #CAE632 → راست #D8A122). */
@Composable
fun YellowGradientButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, icon: String? = null) {
    val brush: Brush = if (enabled) Brush.horizontalGradient(listOf(PetroColors.Yellow, Color(0xFFD99A1F))) else SolidColor(PetroColors.Panel2)
    Box(
        modifier.clip(smShape).background(brush)
            .clickable(enabled = enabled, onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (icon != null) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TablerIcon(icon, tint = if (enabled) Color(0xFF1B2436) else PetroColors.TextMute, size = 18.dp)
                Text(text, color = if (enabled) Color(0xFF1B2436) else PetroColors.TextMute, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
            }
        } else {
            Text(text, color = if (enabled) Color(0xFF1B2436) else PetroColors.TextMute, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
        }
    }
}

/** معادل .btn در وب — با آیکون اختیاری (مثل دکمه‌ی ثبت‌نام صفحه‌ی ورود وب) */
@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: String? = null,
    fontSize: TextUnit = 13.5.sp,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
) {
    OutlinedButton(
        onClick = onClick, enabled = enabled, modifier = modifier, shape = smShape,
        border = BorderStroke(1.dp, PetroColors.Border),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = PetroColors.Panel2, contentColor = PetroColors.Text),
        contentPadding = contentPadding,
    ) {
        if (icon != null) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TablerIcon(icon, tint = PetroColors.Text, size = 18.dp)
                Text(text, fontWeight = FontWeight.SemiBold, fontSize = fontSize)
            }
        } else {
            Text(text, fontWeight = FontWeight.SemiBold, fontSize = fontSize)
        }
    }
}

/** معادل .pill در وب */
@Composable
fun Pill(text: String, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier.clip(RoundedCornerShape(99.dp)).background(color.copy(alpha = 0.18f)).padding(horizontal = 10.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = color, fontSize = 11.5.sp, fontWeight = FontWeight.Bold) }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier = modifier, color = PetroColors.Text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
}

@Composable
fun EmptyState(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier = modifier.fillMaxWidth().padding(24.dp), color = PetroColors.TextDim, fontSize = 14.sp)
}

@Composable
fun Banner(text: String, color: Color, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val m = if (onClick != null) modifier.clickable(onClick = onClick) else modifier
    Box(m.fillMaxWidth().background(color.copy(alpha = 0.2f)).padding(horizontal = 16.dp, vertical = 10.dp)) {
        Text(text, color = PetroColors.Text, fontSize = 13.sp)
    }
}

@Composable
fun petroFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = PetroColors.Brand, unfocusedBorderColor = PetroColors.Border,
    disabledBorderColor = PetroColors.Border,
    focusedContainerColor = PetroColors.Bg2, unfocusedContainerColor = PetroColors.Bg2, disabledContainerColor = PetroColors.Bg2,
    focusedTextColor = PetroColors.Text, unfocusedTextColor = PetroColors.Text, disabledTextColor = PetroColors.TextDim,
    focusedLabelColor = PetroColors.Brand, unfocusedLabelColor = PetroColors.TextDim,
    cursorColor = PetroColors.Brand,
)

/** عنوان صفحه، معادل h2.section-title وب: ۱۷px بولد با آیکون آبی */
@Composable
fun PageTitle(icon: String, text: String, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TablerIcon(icon, tint = PetroColors.Brand, size = 17.dp)
        Text(text, color = PetroColors.Text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
    }
}

/** ردیف چیپ افقی برای انتخاب تکی یا چندتایی (مشترک بین فرم آنالیز بدن و درخواست برنامه) */
@Composable
fun ChipRow(options: List<Pair<String, String>>, isSelected: (String) -> Boolean, onClick: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for ((key, label) in options) {
            val color = if (isSelected(key)) PetroColors.Lime else PetroColors.TextMute
            Box(
                Modifier.clip(RoundedCornerShape(99.dp)).background(color.copy(alpha = 0.18f))
                    .clickable { onClick(key) }.padding(horizontal = 11.dp, vertical = 6.dp),
            ) { Text(label, color = color, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
        }
    }
}
