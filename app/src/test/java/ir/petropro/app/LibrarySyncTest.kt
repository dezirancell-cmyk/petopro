package ir.petropro.app

import ir.petropro.app.data.LibraryRepository
import ir.petropro.app.network.ApiJson
import ir.petropro.app.network.ExercisesListResponse
import ir.petropro.app.network.ExercisesMetaResponse
import ir.petropro.app.network.LibraryBlob
import ir.petropro.app.network.LibraryExerciseDto
import ir.petropro.app.ui.LibraryFilters
import ir.petropro.app.ui.LibraryViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** قرارداد DTOهای کتابخانه با سرور ۵۱۳ + منطقِ خالصِ ادغام صفحات و فیلتر آفلاین. */
class LibrarySyncTest {
    private val json = ApiJson.instance
    private fun fixture(name: String): String =
        javaClass.classLoader!!.getResource("fixtures/$name.json")!!.readText(Charsets.UTF_8)

    @Test fun parsesExercisesList() {
        val r = json.decodeFromString(ExercisesListResponse.serializer(), fixture("exercises_list"))
        assertTrue(r.ok)
        assertEquals(2, r.exercises.size)
        val first = r.exercises[0]
        assertEquals(1, first.id)
        assertEquals("پرس سرشانه هالتر", first.nameFa)
        assertEquals("/static/library_cache_media/animated/0001.gif", first.mainImage)
        assertEquals("سرشانه", first.muscleLabel)
        assertTrue(first.isFavorite)
        assertEquals(2, first.instructionLines.size)
        // دستورالعملِ فارسی نیست → انگلیسی نشان داده می‌شود (مثل وب)
        assertEquals("Hinge at the hips.", r.exercises[1].instructionLines.first())
    }

    @Test fun parsesMeta() {
        val m = json.decodeFromString(ExercisesMetaResponse.serializer(), fixture("exercises_meta"))
        assertTrue(m.ok)
        assertEquals(2, m.total)
        assertEquals(listOf("shoulder", "back"), m.muscles.map { it.key })
        assertEquals(listOf("barbell", "dumbbell"), m.equipment.map { it.key })
    }

    @Test fun blobRoundTrip() {
        val r = json.decodeFromString(ExercisesListResponse.serializer(), fixture("exercises_list"))
        val blob = LibraryBlob(fetchedAt = 1_700_000_000_000, total = 2, exercises = r.exercises)
        val text = json.encodeToString(LibraryBlob.serializer(), blob)
        val back = json.decodeFromString(LibraryBlob.serializer(), text)
        assertEquals(2, back.exercises.size)
        assertEquals(1_700_000_000_000, back.fetchedAt)
        assertEquals("Barbell Shoulder Press", back.exercises[0].name)
    }

    @Test fun mergeDedupesByIdKeepingFirstSeenOrder() {
        val a = LibraryExerciseDto(id = 1, name = "A")
        val b = LibraryExerciseDto(id = 2, name = "B")
        val b2 = LibraryExerciseDto(id = 2, name = "B-new")
        val c = LibraryExerciseDto(id = 3, name = "C")
        val merged = LibraryRepository.mergeExercises(listOf(a, b), listOf(b2, c))
        assertEquals(listOf(1, 2, 3), merged.map { it.id })
        assertEquals("B", merged[1].name) // اولین دیده‌شدن می‌ماند
    }

    @Test fun filterExercises() {
        val r = json.decodeFromString(ExercisesListResponse.serializer(), fixture("exercises_list"))
        val all = r.exercises
        assertEquals(1, LibraryViewModel.filterExercises(all, LibraryFilters(query = "پرس")).size)
        assertEquals(1, LibraryViewModel.filterExercises(all, LibraryFilters(query = "dumbbell")).size)
        assertEquals(1, LibraryViewModel.filterExercises(all, LibraryFilters(muscle = "سرشانه")).size)
        assertEquals(1, LibraryViewModel.filterExercises(all, LibraryFilters(equipment = "دمبل")).size)
        assertEquals(1, LibraryViewModel.filterExercises(all, LibraryFilters(favoritesOnly = true)).size)
        assertEquals(0, LibraryViewModel.filterExercises(all, LibraryFilters(query = "چیز_نبودنی")).size)
    }

    @Test fun symmetricDifferenceFindsPendingFavorites() {
        val pending = LibraryRepository.symmetricDifference(setOf("1", "2"), setOf("2", "3"))
        assertEquals(setOf("1", "3"), pending)
    }
}
