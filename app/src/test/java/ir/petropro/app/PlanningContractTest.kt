package ir.petropro.app

import ir.petropro.app.network.ApiJson
import ir.petropro.app.network.PlanningCreateRequest
import ir.petropro.app.network.PlanningListResponse
import ir.petropro.app.network.PlanningSaveRequest
import ir.petropro.app.ui.parseBridgeState
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** قرارداد برنامه‌ی روزانه (GET /api/myplanning و PUT بدنه‌ی state پل WebView) */
class PlanningContractTest {
    private val json = ApiJson.instance

    private val listJson = """
        {"ok":true,"programs":[
          {"id":3,"name":"برنامه اصلی","data":{
            "nightStart":"19:00","nightEnd":"05:00",
            "activities":[
              {"name":"خواب","start":"00:00","end":"07:00","color":"#2d3a7c","alarmOn":false,"rowId":"1"},
              {"name":"ورزش","start":"10:00","end":"10:30","color":"#f5b942","alarmOn":true,"rowId":"2"}
            ]},"order_index":0},
          {"id":4,"name":"تعطیل","data":{},"order_index":1}
        ]}
    """.trimIndent()

    private val stateJson = """
        {"nightStart":"19:00","nightEnd":"05:00",
         "activities":[
           {"name":"خواب","start":"00:00","end":"07:00","color":"#2d3a7c","alarmOn":false,"rowId":"1"},
           {"name":"ورزش","start":"10:00","end":"10:30","color":"#f5b942","alarmOn":true,"rowId":"2"}
         ]}
    """.trimIndent()

    @Test fun planningListParses() {
        val r = json.decodeFromString(PlanningListResponse.serializer(), listJson)
        assertTrue(r.ok)
        assertEquals(2, r.programs.size)
        val first = r.programs[0]
        assertEquals(3, first.id)
        assertEquals("برنامه اصلی", first.name)
        assertEquals(0, first.orderIndex)
        assertEquals("19:00", first.data["nightStart"]?.jsonPrimitive?.content)
        assertEquals("05:00", first.data["nightEnd"]?.jsonPrimitive?.content)
        val acts = first.data["activities"]?.jsonArray
        assertEquals(2, acts?.size)
        assertEquals("خواب", acts?.get(0)?.jsonObject?.get("name")?.jsonPrimitive?.content)
        assertEquals("07:00", acts?.get(0)?.jsonObject?.get("end")?.jsonPrimitive?.content)
        assertEquals(false, acts?.get(0)?.jsonObject?.get("alarmOn")?.jsonPrimitive?.content?.toBoolean())
        assertEquals(true, acts?.get(1)?.jsonObject?.get("alarmOn")?.jsonPrimitive?.content?.toBoolean())
        assertEquals("2", acts?.get(1)?.jsonObject?.get("rowId")?.jsonPrimitive?.content)
        // برنامه‌ی خالی data خالی دارد (نه null)
        assertTrue(r.programs[1].data.isEmpty())
    }

    @Test fun bridgeStateRoundTripsIntoPutBody() {
        val data = parseBridgeState(stateJson)
        assertNotNull(data)
        // بدنه‌ی PUT وب: {data: {nightStart, nightEnd, activities}}
        val body = json.encodeToString(PlanningSaveRequest.serializer(), PlanningSaveRequest(data = data))
        assertTrue(body.contains("\"nightStart\":\"19:00\""))
        assertTrue(body.contains("\"nightEnd\":\"05:00\""))
        assertTrue(body.contains("\"activities\":["))
        assertTrue(body.contains("\"name\":\"خواب\""))
        assertTrue(body.contains("\"alarmOn\":true"))
        assertTrue(body.contains("\"rowId\":\"2\""))
        // بازگشت‌پذیری: همان state از روی بدنه خوانده می‌شود
        val decoded = json.decodeFromString(PlanningSaveRequest.serializer(), body)
        assertEquals(data, decoded.data)
        assertEquals("19:00", decoded.data?.get("nightStart")?.jsonPrimitive?.content)
        assertEquals(2, decoded.data?.get("activities")?.jsonArray?.size)
    }

    @Test fun bridgeStateRejectsInvalidJson() {
        assertNull(parseBridgeState("not json"))
        assertNull(parseBridgeState(""))
        assertNull(parseBridgeState("[1,2]"))
    }

    @Test fun nameOnlyUpdateOmitsDataAndCreateIncludesEmptyData() {
        // PUT {name} وب: فیلد data نباید ارسال شود (explicitNulls=false)
        val rename = json.encodeToString(PlanningSaveRequest.serializer(), PlanningSaveRequest(name = "برنامه جدید"))
        assertTrue(rename.contains("\"name\":\"برنامه جدید\""))
        assertFalse(rename.contains("\"data\""))
        // POST وب: data همیشه فرستاده می‌شود، حتی خالی
        val create = json.encodeToString(PlanningCreateRequest.serializer(), PlanningCreateRequest("برنامه جدید"))
        assertTrue(create.contains("\"name\":\"برنامه جدید\""))
        assertTrue(create.contains("\"data\":{}"))
    }
}
