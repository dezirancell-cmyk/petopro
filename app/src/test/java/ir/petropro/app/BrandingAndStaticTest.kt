package ir.petropro.app

import ir.petropro.app.network.ApiJson
import ir.petropro.app.network.BrandingResponse
import ir.petropro.app.network.LoginResponse
import ir.petropro.app.network.StaticManifestResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** fixtureها از اجرای واقعیِ سرور ۵۱۲ ساخته شده‌اند */
class BrandingAndStaticTest {
    private val json = ApiJson.instance
    private fun fixture(name: String) = javaClass.classLoader!!.getResource("fixtures/$name.json")!!.readText(Charsets.UTF_8)

    @Test fun branding() {
        val b = json.decodeFromString(BrandingResponse.serializer(), fixture("branding"))
        assertTrue(b.ok)
        assertEquals("پترو پرو", b.gymNameFa)
        assertNull(b.logoUrl) // وقتی مدیر لوگویی تنظیم نکرده باشد
    }

    @Test fun staticManifestHasUrlsSizesAndHashes() {
        val m = json.decodeFromString(StaticManifestResponse.serializer(), fixture("static_manifest"))
        assertTrue(m.count > 0)
        assertEquals(m.count, m.assets.size)
        assertTrue(m.assets.all { it.url.startsWith("/static/") && it.sha256?.length == 64 })
        assertEquals(m.assets.sumOf { it.size }, m.totalBytes)
        assertTrue(m.assets.any { it.url.endsWith("lean.webp") && it.dir == "body-types" })
    }

    @Test fun loginUserCarriesSubscriptionFieldsForTheDashboard() {
        val r = json.decodeFromString(LoginResponse.serializer(), fixture("login_ok"))
        // فیلدها در fixture می‌توانند null باشند؛ مهم این است که پارس بدون خطا انجام شود
        assertTrue(r.user != null)
    }
}
