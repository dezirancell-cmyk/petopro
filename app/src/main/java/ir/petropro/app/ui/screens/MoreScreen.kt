package ir.petropro.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.petropro.app.core.MORE_CONTENT_SIDE_DP
import ir.petropro.app.core.MORE_CONTENT_TOP_DP
import ir.petropro.app.core.MORE_GRID_GAP_DP
import ir.petropro.app.core.MORE_HEADER_FONT_SP
import ir.petropro.app.core.MORE_HEADER_GAP_DP
import ir.petropro.app.core.MORE_HEADER_ICON_DP
import ir.petropro.app.core.MORE_TILE_BORDER_DP
import ir.petropro.app.core.MORE_TILE_GAP_DP
import ir.petropro.app.core.MORE_TILE_ICON_DP
import ir.petropro.app.core.MORE_TILE_LABEL_FONT_SP
import ir.petropro.app.core.MORE_TILE_LABEL_LINE_HEIGHT_FACTOR
import ir.petropro.app.core.MORE_TILE_PADDING_BOTTOM_DP
import ir.petropro.app.core.MORE_TILE_PADDING_SIDE_DP
import ir.petropro.app.core.MORE_TILE_PADDING_TOP_DP
import ir.petropro.app.core.moreScreenTiles
import ir.petropro.app.ui.DashboardViewModel
import ir.petropro.app.ui.Navigator
import ir.petropro.app.ui.ViewModelFactory
import ir.petropro.app.ui.components.PetroCard
import ir.petropro.app.ui.components.TablerIcon
import ir.petropro.app.ui.theme.PetroColors

/**
 * صفحه‌ی تبِ «بیشتر» وب (RENDERERS.more، نسخه‌ی ۵۲۰ + موزاییکِ یکسانِ ۵۲۱):
 * امکاناتِ اضافه‌ی مربی/مدیر/مدیرکل در گرید ۳تایی، با همان ترتیبِ EXTRA_TAB_KEYS وب
 * و «آنالیز بدن» بعد از «ثبت حضور»؛ ورزشکار این صفحه را ندارد (منوی شناورش «بیشتر» ندارد).
 *
 * اندازه‌ها عین وب‌اند (.dash-quicklinks در css.css:533 — نسخه‌ی ۰٫۱۳٫۴۹):
 * حاشیه‌ی محتوا ۶px کناری و ۲۲px بالا (.content)، کاشی با padding ‏16px 6px 13px‏،
 * حاشیه‌ی ۱٫۵px، آیکون ۲۵px، برچسب 11.5px با وزن ۷۰۰ و line-height 1.3، gap ۸px،
 * فاصله‌ی کاشی‌ها ۱۰px، سربرگ ۱۷px. محتوا وسط‌چین است (align-items:center وب) —
 * در ۰٫۱۳٫۴۸ آیکون و برچسب راست‌چین (شروعِ RTL) بودند.
 */
@Composable
fun MoreScreen(factory: ViewModelFactory, role: String?, navigator: Navigator) {
    val vm: DashboardViewModel = viewModel(factory = factory)
    val ui by vm.ui.collectAsStateWithLifecycle()
    val tiles = moreScreenTiles(role, ui.aiCoachEnabled)

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            MORE_CONTENT_SIDE_DP.dp, MORE_CONTENT_TOP_DP.dp, MORE_CONTENT_SIDE_DP.dp, 120.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(MORE_GRID_GAP_DP.dp),
    ) {
        item {
            Row(
                Modifier.fillMaxWidth().padding(bottom = (MORE_HEADER_GAP_DP - MORE_GRID_GAP_DP).dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TablerIcon("dots", tint = PetroColors.Brand, size = MORE_HEADER_ICON_DP.dp)
                Text(
                    "بیشتر",
                    fontSize = MORE_HEADER_FONT_SP.sp,
                    fontWeight = FontWeight.Bold,
                    color = PetroColors.Text,
                )
            }
        }
        items(tiles.chunked(3)) { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(MORE_GRID_GAP_DP.dp)) {
                for (t in row) {
                    PetroCard(
                        Modifier.weight(1f),
                        onClick = {
                            if (t.isSubtab) navigator.selectTab("myprogram", "bodyanalysis")
                            else navigator.selectTab(t.key)
                        },
                        borderWidth = MORE_TILE_BORDER_DP.dp,
                        contentPadding = PaddingValues(
                            start = MORE_TILE_PADDING_SIDE_DP.dp,
                            top = MORE_TILE_PADDING_TOP_DP.dp,
                            end = MORE_TILE_PADDING_SIDE_DP.dp,
                            bottom = MORE_TILE_PADDING_BOTTOM_DP.dp,
                        ),
                    ) {
                        Column(
                            Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(MORE_TILE_GAP_DP.dp),
                        ) {
                            TablerIcon(t.icon, tint = PetroColors.Lime, size = MORE_TILE_ICON_DP.dp)
                            Text(
                                t.label,
                                color = PetroColors.Text,
                                fontSize = MORE_TILE_LABEL_FONT_SP.sp,
                                lineHeight = MORE_TILE_LABEL_FONT_SP.sp * MORE_TILE_LABEL_LINE_HEIGHT_FACTOR,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
                repeat((3 - row.size).coerceAtLeast(0)) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
