package ir.petropro.app

import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import ir.petropro.app.ui.components.PexBuilderCardPadding
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * برابری ۰٫۱۳٫۱۴ — ظرف کارت آیتم سازنده‌ی وب (.day-items .pex-card: padding 10px 6px):
 * با زوم ۰٫۹ وب می‌شود ۹dp عمودی و ۵dp افقی.
 */
class V01314ParityTest {

    @Test
    fun builderCardPaddingMatchesWeb() {
        assertEquals(5.dp, PexBuilderCardPadding.calculateLeftPadding(LayoutDirection.Ltr))
        assertEquals(5.dp, PexBuilderCardPadding.calculateRightPadding(LayoutDirection.Ltr))
        assertEquals(9.dp, PexBuilderCardPadding.calculateTopPadding())
        assertEquals(9.dp, PexBuilderCardPadding.calculateBottomPadding())
    }
}
