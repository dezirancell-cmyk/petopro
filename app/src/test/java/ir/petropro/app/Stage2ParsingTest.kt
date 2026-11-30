package ir.petropro.app

import ir.petropro.app.core.Formatters
import ir.petropro.app.network.ApiJson
import ir.petropro.app.network.DietPlansResponse
import ir.petropro.app.network.MusclesResponse
import ir.petropro.app.network.ProgressResponse
import ir.petropro.app.network.WeeksResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Stage2ParsingTest {
    private val json = ApiJson.instance
    private fun fixture(name: String) = javaClass.classLoader!!.getResource("fixtures/$name.json")!!.readText(Charsets.UTF_8)

    @Test fun progress() {
        val p = json.decodeFromString(ProgressResponse.serializer(), fixture("progress"))
        assertEquals(2, p.totalDone)
        assertEquals(2, p.byDate.size)
        assertEquals("2026-11-18", p.byDate[0].date)
    }

    @Test fun weeks() {
        val w = json.decodeFromString(WeeksResponse.serializer(), fixture("weeks")).weeks
        assertEquals(3, w.size)
        assertEquals(80, w[0].pct)
        assertEquals(30, w[0].totalSets)
        assertEquals(70.5, w[0].bodyWeightKg!!, 0.0)
        assertEquals(5200.0, w[0].totalTonnage, 0.0)
        assertEquals(6, w.sumOf { it.prCount })
    }

    @Test fun muscles() {
        val m = json.decodeFromString(MusclesResponse.serializer(), fixture("muscles"))
        assertTrue(m.ok); assertEquals(7, m.days)
    }

    @Test fun dietPlan() {
        val d = json.decodeFromString(DietPlansResponse.serializer(), fixture("diet_plans")).plans
        assertEquals(1, d.size)
        val plan = d[0]
        assertTrue(plan.active)
        assertEquals(2800.0, plan.targetCalories!!, 0.0)
        assertEquals("صبحانه", plan.meals[0].mealName)
        assertEquals(2, plan.meals[0].items.size)
        assertEquals("سینه مرغ", plan.meals[0].items[0].foodName)
        assertEquals(247.5, plan.meals[0].items[0].calories, 0.0)
        assertEquals(507.5, plan.meals[0].totals.calories, 0.0)
        assertEquals(507.5, plan.totals.calories, 0.0)
    }

    @Test fun persianDigits() {
        assertEquals("۱۲۳", Formatters.fa("123"))
        assertEquals("۷۲٫۵".replace('٫', '.'), Formatters.faNum(72.5, 1).replace('٫', '.'))
        assertEquals("۱۰۰", Formatters.faNum(100.0))
    }
}
