package ir.petropro.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.petropro.app.ui.theme.PetroColors

/**
 * اندازه‌های دکمه‌های تاگل هیت‌مپ وب (css.css:342-353): هر دو 12px بولد، شعاع 9px؛
 * بازه‌ی زمانی padding عمودی 7px و افقی 6px، نما 6px در همه‌ی جهت‌ها.
 */
val HEATMAP_TOGGLE_FONT_SIZE = 12.sp
val PERIOD_TOGGLE_PADDING = PaddingValues(horizontal = 6.dp, vertical = 7.dp)
val VIEW_TOGGLE_PADDING = PaddingValues(6.dp)

/** دکمه‌ی بازه‌ی زمانی وب (.muscle-period-toggle button): فعال گرادیانی، غیرفعال Panel2. */
@Composable
fun PeriodToggleButton(label: String, active: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    ToggleButton(label, active, gradientActive = true, contentPadding = PERIOD_TOGGLE_PADDING, modifier = modifier, onClick = onClick)
}

/** دکمه‌ی نما وب (.body-view-toggle button): فعال Panel2 با حاشیه‌ی آبی، غیرفعال شفاف. */
@Composable
fun ViewToggleButton(label: String, active: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    ToggleButton(label, active, gradientActive = false, contentPadding = VIEW_TOGGLE_PADDING, modifier = modifier, onClick = onClick)
}

@Composable
private fun ToggleButton(
    label: String,
    active: Boolean,
    gradientActive: Boolean,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier.clip(RoundedCornerShape(9.dp))
            .then(
                when {
                    active && gradientActive -> Modifier.background(Brush.horizontalGradient(listOf(PetroColors.Brand, PetroColors.Brand2)))
                    active -> Modifier.background(PetroColors.Panel2)
                    gradientActive -> Modifier.background(PetroColors.Panel2)
                    else -> Modifier.background(Color.Transparent)
                },
            )
            .border(
                1.dp,
                when {
                    active && gradientActive -> Color.Transparent
                    active -> PetroColors.Brand
                    else -> PetroColors.Border
                },
                RoundedCornerShape(9.dp),
            )
            .clickable(onClick = onClick)
            .padding(contentPadding),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = when {
                active && gradientActive -> Color.White
                active -> PetroColors.Text
                else -> PetroColors.TextDim
            },
            fontSize = HEATMAP_TOGGLE_FONT_SIZE, fontWeight = FontWeight.Bold, maxLines = 1,
        )
    }
}
