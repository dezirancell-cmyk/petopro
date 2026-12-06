package ir.petropro.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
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
 */
@Composable
fun MoreScreen(factory: ViewModelFactory, role: String?, navigator: Navigator) {
    val vm: DashboardViewModel = viewModel(factory = factory)
    val ui by vm.ui.collectAsStateWithLifecycle()
    val tiles = moreScreenTiles(role, ui.aiCoachEnabled)

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TablerIcon("dots", tint = PetroColors.Brand, size = 26.dp)
                Text("بیشتر", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = PetroColors.Text)
            }
        }
        items(tiles.chunked(3)) { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (t in row) {
                    PetroCard(
                        Modifier.weight(1f),
                        onClick = {
                            if (t.isSubtab) navigator.selectTab("myprogram", "bodyanalysis")
                            else navigator.selectTab(t.key)
                        },
                        padding = 14,
                    ) {
                        TablerIcon(t.icon, tint = PetroColors.Lime, size = 26.dp)
                        Spacer(Modifier.height(6.dp))
                        Text(t.label, color = PetroColors.Text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                repeat((3 - row.size).coerceAtLeast(0)) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
