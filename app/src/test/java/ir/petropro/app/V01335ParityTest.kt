package ir.petropro.app

import ir.petropro.app.database.ItemEntity
import ir.petropro.app.ui.ExerciseUi
import ir.petropro.app.ui.components.exerciseDetailDto
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * برابری ۰٫۱۳٫۳۵ — کارت حرکت وب (.pex-card در app_js.js:7464 + openExerciseDetail در
 * app_js.js:7629): زیر ردیف ست‌ها هیچ توضیحی نیست (نه یادداشت آیتم، نه دستورالعمل)؛
 * دستورالعمل در دیالوگ جزئیات است که با ضربه روی تصویر باز می‌شود. ورودیِ دیالوگ از
 * روی حرکتِ برنامه ساخته می‌شود.
 */
class V01335ParityTest {

    private fun correctiveItem(
        instructionsFa: String = "[\"خم شو\", \"نگه دار\"]",
        instructionsEn: String = "[\"Bend\", \"Hold\"]",
    ) = ItemEntity(
        id = 12,
        dayId = 5,
        exerciseId = 77,
        name = "Standing Calf Stretch",
        nameFa = "کشش گوساله ایستاده",
        equipmentFa = "نیمکت",
        musclesFa = "[\"ساق پا\", \"باسن\", \"شکم\"]",
        imageUrlsJson = "[\"https://x/a.gif\", \"https://x/b.jpg\"]",
        instructionsFa = instructionsFa,
        instructionsEn = instructionsEn,
        sets = 2,
        reps = null,
        restSeconds = 20,
        weightKg = null,
        setTimeSeconds = 30,
        notes = "یادداشت مربی",
        orderIndex = 0,
        isWarmup = false,
    )

    private fun ui(item: ItemEntity) = ExerciseUi(
        item = item,
        logs = emptyMap(),
        mediaKind = "gif",
        localMediaPath = "/local/a.gif",
        instructions = "خم شو\nنگه دار",
    )

    @Test
    fun detailDtoKeepsFullMusclesImagesAndFaInstructions() {
        // دیالوگ جزئیات: همه‌ی عضلات (نه فقط ۲ تای تگ کارت)، تصویر اول، دستورالعمل فارسی.
        val dto = exerciseDetailDto(ui(correctiveItem()))
        assertEquals(77, dto.id)
        assertEquals("Standing Calf Stretch", dto.name)
        assertEquals("کشش گوساله ایستاده", dto.nameFa)
        assertEquals("نیمکت", dto.equipmentFa)
        assertEquals(listOf("ساق پا", "باسن", "شکم"), dto.primaryMusclesFa)
        assertEquals("ساق پا • باسن", dto.muscleLabel)
        assertEquals("https://x/a.gif", dto.mainImage)
        assertEquals(listOf("خم شو", "نگه دار"), dto.instructionLines)
        // یادداشت مربی در دیالوگ جایی ندارد و به دستورالعمل هم راه پیدا نمی‌کند.
        assertEquals(false, dto.instructionLines.any { it.contains("یادداشت") })
    }

    @Test
    fun detailDtoFallsBackToEnglishInstructions() {
        // instructionLines وب: فارسی اگر هست، وگرنه انگلیسی.
        val dto = exerciseDetailDto(ui(correctiveItem(instructionsFa = "[]")))
        assertEquals(listOf("Bend", "Hold"), dto.instructionLines)
        val empty = exerciseDetailDto(ui(correctiveItem(instructionsFa = "[]", instructionsEn = "[]")))
        assertEquals(emptyList<String>(), empty.instructionLines)
    }
}
