package ir.petropro.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.petropro.app.ui.theme.PetroColors

/**
 * اندازه‌های کارت اسلایدر تصویری وب در موبایل (css.css):
 * `.ba-bt-card` عرض 130px و تصویر 185px (media query خط 712)؛
 * `.ba-bt-card.px-card` (مشکلات قامتی) عرض 130px و تصویر 205px (خط 635).
 */
val BA_BT_CARD_WIDTH: Dp = 130.dp
val BA_BT_IMAGE_HEIGHT: Dp = 185.dp
val BA_PX_IMAGE_HEIGHT: Dp = 205.dp

/**
 * کارت اسلایدر تصویری وب (.ba-bt-card): عرض 130dp؛ انتخاب‌شده حاشیه‌ی آبیِ 2dp
 * و نشان تیک دارد. برای عضلات هدف، فرم بدن و مشکلات قامتی.
 * ارتفاع تصویر پیش‌فرض 185dp است (فرم بدن و عضلات هدف)؛ برای مشکلات قامتی
 * `imageHeight = BA_PX_IMAGE_HEIGHT` (205dp) بدهید.
 */
@Composable
fun BaBtCard(
    imagePath: String,
    label: String,
    selected: Boolean,
    imageHeight: Dp = BA_BT_IMAGE_HEIGHT,
    onClick: () -> Unit,
) {
    Box(
        Modifier.width(BA_BT_CARD_WIDTH).clip(RoundedCornerShape(12.dp))
            .border(2.dp, if (selected) PetroColors.Brand2 else PetroColors.Border, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
    ) {
        Column {
            Box(Modifier.fillMaxWidth().height(imageHeight), contentAlignment = Alignment.Center) {
                AssetImage(
                    imagePath,
                    Modifier.fillMaxSize(),
                    fallback = { TablerIcon("anatomy", tint = PetroColors.TextMute, size = 34.dp) },
                )
            }
            Text(
                label, fontSize = 13.sp, color = PetroColors.Text, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(start = 6.dp, end = 6.dp, bottom = 8.dp),
                maxLines = 2, minLines = 2,
            )
        }
        if (selected) {
            Box(
                Modifier.align(Alignment.TopEnd).padding(6.dp).size(22.dp).clip(CircleShape)
                    .background(PetroColors.Brand2),
                contentAlignment = Alignment.Center,
            ) { TablerIcon("check", tint = Color.White, size = 12.dp) }
        }
    }
}
