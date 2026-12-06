package ir.petropro.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.petropro.app.core.BUILDER_DAY_BLOCK_GAP_DP
import ir.petropro.app.core.BUILDER_DAY_BLOCK_PADDING_H_DP
import ir.petropro.app.core.BUILDER_DAY_BLOCK_PADDING_V_DP
import ir.petropro.app.core.BUILDER_DAY_BLOCK_RADIUS_DP
import ir.petropro.app.core.BUILDER_THUMB_ASPECT_H
import ir.petropro.app.core.BUILDER_THUMB_ASPECT_W
import ir.petropro.app.core.BUILDER_WEB_ZOOM
import ir.petropro.app.core.Formatters
import ir.petropro.app.core.builderDeleteIconDp
import ir.petropro.app.core.builderDeleteSizeDp
import ir.petropro.app.core.builderStepperBtnIconDp
import ir.petropro.app.core.builderStepperBtnPadVDp
import ir.petropro.app.core.builderStepperBtnWidthDp
import ir.petropro.app.core.builderStepperRadiusDp
import ir.petropro.app.core.builderStepperValueFontSp
import ir.petropro.app.core.builderThumbBadgeHeightDp
import ir.petropro.app.core.builderThumbBadgeWidthDp
import ir.petropro.app.core.builderThumbFallbackIconDp
import ir.petropro.app.core.builderThumbWidthDp
import ir.petropro.app.core.builderWarmupIconDp
import ir.petropro.app.core.builderWarmupNudgeDp
import ir.petropro.app.core.builderWarmupRadiusDp
import ir.petropro.app.core.builderWarmupSizeDp
import ir.petropro.app.network.UserDto
import ir.petropro.app.ui.theme.PetroColors

/** استپر عددی کوچک (±) مثل استپرهای سازنده‌ی وب؛ valueIsPlaceholder یعنی مقدار خالی است
 *  و وب به‌جای عدد، جای‌نمای خاکستری (مثل «وزنه(kg)») نشان می‌دهد */
@Composable
fun StepperRow(
    label: String,
    value: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    modifier: Modifier = Modifier,
    minusEnabled: Boolean = true,
    valueIsPlaceholder: Boolean = false,
) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = PetroColors.TextDim, fontSize = 11.sp)
        Row(
            Modifier.clip(RoundedCornerShape(8.dp)).background(PetroColors.Panel2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.clickable(enabled = minusEnabled, onClick = onMinus).padding(horizontal = 10.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) { Text("−", color = if (minusEnabled) PetroColors.Text else PetroColors.TextMute, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
            Text(
                value,
                color = if (valueIsPlaceholder) PetroColors.TextMute else PetroColors.Text,
                fontSize = if (valueIsPlaceholder) 11.sp else 14.sp,
                fontWeight = if (valueIsPlaceholder) FontWeight.Normal else FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 2.dp),
            )
            Box(
                Modifier.clickable(onClick = onPlus).padding(horizontal = 10.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) { Text("+", color = PetroColors.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
        }
    }
}

/** استپر بدون برچسبِ سازنده‌ی وب (.item-req-number در css.css:1451): «− مقدار +»؛
 *  مقدار خالی = جای‌نمای خاکستری (مثل «وزنه(kg)»)؛ اعداد مثل ورودی‌های وب لاتین‌اند.
 *
 *  اندازه‌ها عین وب‌اند (نسخه‌ی ۰٫۱۳٫۴۹): ورودی ‏16px‏ با وزن ۶۰۰ و lineHeight طبیعیِ
 *  Vazirmatn (وگرنه lineHeight ارثیِ ۲۴sp ماتریال۳ فیلد را بلند می‌کند)، دکمه‌های ±
 *  ‏24px‏ با آیکونِ ti-minus/ti-plus ‏14.5px‏، گوشه‌ی ‏8px‏، حاشیه‌ی ‏1px‏؛ مقدار با
 *  weight(1f) وسط می‌ایستد تا ±ها مثل وب دقیقاً لب‌های فیلد باشند، نه وسطِ آن.
 *  جای‌نما هم‌اندازه‌ی مقدار است (در وب همان input با همان فونت است).
 *  scale = زومِ بافتِ وب: داخل کارت سازنده ۰٫۹ است؛ نوار استراحتِ روز بیرونِ کارت
 *  است و ۱٫۰ می‌گیرد (همان کلاس، با پیکسل‌های خام). */
@Composable
fun BuilderStepper(
    value: String,
    placeholder: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    modifier: Modifier = Modifier,
    minusEnabled: Boolean = true,
    scale: Float = BUILDER_WEB_ZOOM,
) {
    val shape = RoundedCornerShape(builderStepperRadiusDp(scale).dp)
    val valueFont = builderStepperValueFontSp(scale).sp
    val btnWidth = builderStepperBtnWidthDp(scale).dp
    val btnIcon = builderStepperBtnIconDp(scale).dp
    val btnPadV = builderStepperBtnPadVDp(scale).dp
    Row(
        modifier.clip(shape).background(PetroColors.Panel2).border(1.dp, PetroColors.Border, shape),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier.width(btnWidth).padding(vertical = btnPadV)
                .clickable(enabled = minusEnabled, onClick = onMinus),
            contentAlignment = Alignment.Center,
        ) {
            TablerIcon(
                "minus",
                tint = if (minusEnabled) PetroColors.TextDim else PetroColors.TextMute,
                size = btnIcon,
            )
        }
        Text(
            if (value.isBlank()) placeholder else value,
            color = if (value.isBlank()) PetroColors.TextMute else PetroColors.Text,
            fontSize = valueFont,
            lineHeight = valueFont * PEX_LINE_HEIGHT_FACTOR,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = true).padding(horizontal = 2.dp),
        )
        Box(
            Modifier.width(btnWidth).padding(vertical = btnPadV).clickable(onClick = onPlus),
            contentAlignment = Alignment.Center,
        ) { TablerIcon("plus", tint = PetroColors.TextDim, size = btnIcon) }
    }
}

/** تصویر حرکت در کارت سازنده‌ی وب (.item-thumb-editable): نشان مداد گوشه‌ی بالا-راست تصویر؛
 *  ضربه روی تصویر = تغییر حرکت. اندازه‌ی وب ۱۲۶px با نسبت ۱۱۲/۱۳۴ است (css.css:1424)
 *  و با زوم ۰٫۹ کارت می‌شود ۱۱۳dp (core/BuilderLayout.kt)؛ نشان ویرایش هم ۲۸×۲۶px وب
 *  با همان زوم است (۲۵×۲۳dp).
 *
 *  [۰٫۱۳٫۴۹] نشان ویرایش در وب فیزیکی گوشه‌ی بالا-راست است (‏top:0; right:0‏ در
 *  css.css:1437) — نه TopEnd که در RTL به چپ می‌رود؛ گوشه‌های گردش هم فیزیکی‌اند
 *  (بالا-راست ۱۴px و پایین-چپ ۱۱px وب). آیکون جایگزینِ تصویرِ غایب هم مثل وب
 *  وسطِ تصویر است (‏42px‏ با زوم → ‏38dp‏)؛ در AssetImage جای‌نما گوشه‌ی بالا-راست
 *  (شروعِ RTL) بود. وقتی تصویری نیست، پیشنهادِ آنالیز بدن برای حرکتِ گرم‌کردن
 *  شعله نشان می‌دهد (app_js.js:8660)، نه دمبل. */

/** گوشه‌های فیزیکیِ نشانِ مداد: وب `border-radius: 0 14px 0 11px` دارد (css.css:1479)
 *  و گوشه‌های CSS فیزیکی‌اند — RoundedCornerShape فقط topStart/topEnd می‌شناسد و
 *  در RTL وارونه می‌شود، پس شکل با RoundRect ساخته می‌شود (بالا-راست ۱۴px و پایین-چپ
 *  ۱۱px وب با زوم ۰٫۹ می‌شوند ۱۳dp و ۱۰dp). */
private val EditBadgeShape = object : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val topRightPx = with(density) { 13.dp.toPx() }
        val bottomLeftPx = with(density) { 10.dp.toPx() }
        return Outline.Rounded(
            RoundRect(
                rect = Rect(0f, 0f, size.width, size.height),
                topLeft = CornerRadius.Zero,
                topRight = CornerRadius(topRightPx),
                bottomRight = CornerRadius.Zero,
                bottomLeft = CornerRadius(bottomLeftPx),
            ),
        )
    }
}

@Composable
fun ItemThumbWithEditBadge(
    imageUrl: String?,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
    fallbackIcon: String = "barbell",
) {
    Box(
        modifier
            .width(builderThumbWidthDp().dp)
            .aspectRatio(BUILDER_THUMB_ASPECT_W.toFloat() / BUILDER_THUMB_ASPECT_H)
            .clip(RoundedCornerShape(13.dp)).background(Color(0xFF0C1120))
            .clickable(onClick = onEdit),
        contentAlignment = Alignment.Center,
    ) {
        AssetImage(
            imageUrl,
            Modifier.fillMaxSize(),
            fallback = {
                TablerIcon(
                    fallbackIcon,
                    tint = PetroColors.TextMute,
                    size = builderThumbFallbackIconDp().dp,
                )
            },
        )
        Box(
            Modifier.align(AbsoluteAlignment.TopRight).size(builderThumbBadgeWidthDp().dp, builderThumbBadgeHeightDp().dp)
                .clip(EditBadgeShape)
                .background(PetroColors.Bg),
            contentAlignment = Alignment.Center,
        ) {
            TablerIcon("edit", tint = PetroColors.Brand, size = 13.dp)
        }
    }
}

/** دکمه‌ی گرم‌کردن وب (.item-warmup-toggle در css.css:1472): ۲۸px با زوم ۰٫۹ می‌شود
 *  ۲۵dp، آیکون ‏15px‏ می‌شود ‏13.5dp‏، گوشه‌ی ‏8px‏ می‌شود ‏7dp‏؛ وب آن را ‏5px‏
 *  به چپ می‌کشد (‏left:5px‏ در css.css:1491) — فعال = شعله‌ی زرد با پس‌زمینه‌ی نارنجی */
@Composable
fun WarmupToggleButton(active: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.size(builderWarmupSizeDp().dp)
            .offset(x = (-builderWarmupNudgeDp()).dp)
            .clip(RoundedCornerShape(builderWarmupRadiusDp().dp))
            .background(if (active) Color(0xFFFF8C3C).copy(alpha = 0.18f) else PetroColors.Panel2)
            .border(1.dp, if (active) PetroColors.Yellow else PetroColors.Border, RoundedCornerShape(builderWarmupRadiusDp().dp))
            .clickable(onClick = onToggle),
        contentAlignment = Alignment.Center,
    ) {
        TablerIcon("flame", tint = if (active) PetroColors.Yellow else PetroColors.TextMute, size = builderWarmupIconDp().dp)
    }
}

/** فاصله‌ی داخلی کارت آیتم سازنده‌ی وب (.day-items .pex-card: padding 10px 6px) — با زوم ۰٫۹ وب. */
val PexBuilderCardPadding = PaddingValues(horizontal = 5.dp, vertical = 9.dp)

/**
 * ظرف کارت آیتم سازنده‌ی وب (.day-items .pex-card): پس‌زمینه‌ی bg-2، حاشیه و بریدگیِ
 * گوشه‌ی بالا-چپ (همان PexNotchShape کارت تمرین). دکمه‌ی حذف، هم‌خانواده‌ی بریدگی است و
 * بیرونِ این ظرف می‌ماند تا بریدگی آن را نبرد.
 */
@Composable
fun PexBuilderCardContainer(content: @Composable () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(PexNotchShape)
            .background(PetroColors.Bg2, PexNotchShape)
            .border(1.dp, Color.White.copy(alpha = 0.14f), PexNotchShape)
            .padding(PexBuilderCardPadding)
    ) {
        content()
    }
}

/** دکمه‌ی حذف وب (.day-items .pex-card-wrap > .item-del در css.css:1499): دایره‌ی قرمز
 *  ‏34px‏ با زوم ۰٫۹ می‌شود ‏31dp‏، آیکون ‏15px‏ می‌شود ‏13.5dp‏ — گوشه‌ی بالا-چپ کارت */
@Composable
fun ItemDeleteCircleButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.size(builderDeleteSizeDp().dp)
            .clip(RoundedCornerShape(99.dp))
            .background(PetroColors.Red)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        TablerIcon("trash", tint = Color.White, size = builderDeleteIconDp().dp)
    }
}

/** دکمه‌ی حذف خطر وب (.btn.btn-danger.btn-sm در css.css:85): دکمه‌ی ‏34px‏ با آیکون
 *  ‏12.5px‏ — پس‌زمینه‌ی قرمز کم‌رنگ + حاشیه‌ی قرمز + آیکن قرمز */
@Composable
fun DangerIconButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.size(34.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(PetroColors.Red.copy(alpha = 0.12f))
            .border(1.dp, PetroColors.Red.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        TablerIcon("trash", tint = PetroColors.Red, size = 13.dp)
    }
}

/**
 * بلوک روز وب (.day-block در css.css:1416): پس‌زمینه‌ی panel-2، حاشیه‌ی ‏1px‏،
 * گوشه‌ی ‏9px‏، حاشیه‌ی داخلی ‏10px‏ عمودی و ‏4px‏ افقی، فاصله‌ی ردیف‌ها ‏10px‏.
 * در ۰٫۱۳٫۴۸ بلوک روز PetroCard با padding یکنواختِ ۱۸dp بود و همه‌ی فیلدها
 * ‎28dp‎ باریک‌تر از وب می‌شدند.
 */
@Composable
fun DayBlockCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(BUILDER_DAY_BLOCK_RADIUS_DP.dp),
        color = PetroColors.Panel2,
        border = BorderStroke(1.dp, PetroColors.Border),
    ) {
        Column(
            Modifier.padding(
                horizontal = BUILDER_DAY_BLOCK_PADDING_H_DP.dp,
                vertical = BUILDER_DAY_BLOCK_PADDING_V_DP.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(BUILDER_DAY_BLOCK_GAP_DP.dp),
            content = content,
        )
    }
}

/**
 * ورودیِ ساده‌ی وب (.modal-box input در css.css:954): ‏14px‏، ‏padding:9px 12px‏،
 * گوشه‌ی ‏9px‏، پس‌زمینه‌ی bg-2، حاشیه‌ی ‏1px‏ — بدون برچسبِ شناورِ ماتریال۳
 * (برچسبِ وب بالای فیلد است، نه روی آن) و بدون حداقل ارتفاعِ ۵۶dp آن؛
 * ورودیِ وب ‏42px‏ ارتفاع دارد. برای فیلدهای عنوان/یادداشت/نامِ روزِ سازنده‌ی برنامه.
 */
@Composable
fun WebTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    textStyle: TextStyle = TextStyle(fontSize = 14.sp, color = PetroColors.Text),
    topAligned: Boolean = false,
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = singleLine,
        minLines = minLines,
        textStyle = textStyle,
        cursorBrush = SolidColor(PetroColors.Brand),
        modifier = modifier,
        decorationBox = { inner ->
            Box(
                Modifier
                    .background(PetroColors.Bg2, RoundedCornerShape(9.dp))
                    .border(1.dp, PetroColors.Border, RoundedCornerShape(9.dp))
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                contentAlignment = if (topAligned) Alignment.TopStart else Alignment.CenterStart,
            ) {
                if (value.isEmpty() && placeholder != null) {
                    Text(placeholder, color = PetroColors.TextMute, fontSize = textStyle.fontSize)
                }
                inner()
            }
        },
    )
}

/** تجزیه‌ی بازه‌ی تکرار وب (parseRepsRange): "10-12" یا "10" → (شروع، پایان) */
fun parseRepsRange(reps: String?): Pair<Int, Int> {
    val parts = (reps ?: "").trim().split("-").mapNotNull { it.trim().toIntOrNull() }
    return when (parts.size) {
        0 -> 10 to 12
        1 -> parts[0] to parts[0]
        else -> parts[0] to parts[1]
    }
}

/** قالب‌بندی بازه‌ی تکرار (formatRepsRange وب): دو سر برابر → فقط یک عدد */
fun formatRepsRange(lo: Int, hi: Int): String = if (lo == hi) lo.toString() else "$lo-$hi"

/** جابه‌جایی هر دو سر بازه‌ی تکرار با هم (دکمه‌های ± وب) */
fun shiftRepsRange(reps: String?, delta: Int): String {
    val (lo, hi) = parseRepsRange(reps)
    val nlo = (lo + delta).coerceAtLeast(1)
    val nhi = (hi + delta).coerceAtLeast(nlo)
    return formatRepsRange(nlo, nhi)
}

/** انتخاب ورزشکار برای مربی/مدیر — همان select وب با پسوند (خودم)/(مربی) */
@Composable
fun AthletePicker(
    users: List<UserDto>,
    selectedId: Int?,
    myId: Int?,
    onSelect: (UserDto) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showDialog by remember { mutableStateOf(false) }
    val selected = users.firstOrNull { it.id == selectedId }
    Row(
        modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("ورزشکار:", color = PetroColors.TextDim, fontSize = 13.sp)
        Box(
            Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(PetroColors.Panel2)
                .clickable { showDialog = true }.padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Text(
                selected?.let { athleteLabel(it, myId) } ?: "انتخاب ورزشکار",
                color = PetroColors.Text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
            )
        }
    }
    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            containerColor = PetroColors.Panel,
            title = { Text("انتخاب ورزشکار", color = PetroColors.Text) },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(users, key = { it.id }) { u ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(PetroColors.Panel2)
                                .clickable { onSelect(u); showDialog = false }.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(athleteLabel(u, myId), color = PetroColors.Text, fontSize = 14.sp)
                            Text(u.roleFa ?: "", color = PetroColors.TextDim, fontSize = 12.sp)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showDialog = false }) { Text("بستن", color = PetroColors.Brand) } },
        )
    }
}

fun athleteLabel(u: UserDto, myId: Int?): String {
    val name = u.fullName?.takeIf { it.isNotBlank() } ?: u.username
    return when {
        myId != null && u.id == myId -> "$name (خودم)"
        u.role == "coach" -> "$name (مربی)"
        else -> name
    }
}

/** وزن نمایشی اعداد فارسی */
fun faNum(value: Double, digits: Int = 0): String = Formatters.faNum(value, digits)
