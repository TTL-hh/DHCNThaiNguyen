/**
 * Unit test cho model và PortalJson: parse/serialize thông báo, đăng nhập, các kiểu field thay đổi và body w-checkotp.
 */
package vn.edu.dhcnthainguyen.data

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonElement
import com.google.gson.reflect.TypeToken
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelsTest {

    private val gson: Gson = GsonBuilder().serializeNulls().create()

    @Test
    fun `parse notification list payload from portal`() {
        val json = """
            {
              "result": true,
              "code": 200,
              "message": "ok",
              "data": {
                "ds_thong_bao": [
                  {
                    "id": "12345",
                    "tieu_de": "Thông báo lịch thi học kỳ",
                    "noi_dung": "<p>Xem lịch thi tại <b>portal</b></p>",
                    "ngay_gui": "2026-12-14T08:30:00+07:00",
                    "is_da_doc": false,
                    "is_phai_xem": true,
                    "phan_hoi": null
                  },
                  {
                    "id": "12344",
                    "tieu_de": "Thông báo cũ",
                    "noi_dung": "Nội dung",
                    "ngay_gui": "2026-12-10 09:00:00",
                    "is_da_doc": true,
                    "is_phai_xem": false
                  }
                ],
                "total_items": 120,
                "notification": 7
              }
            }
        """.trimIndent()

        val type = object : TypeToken<ApiResponse<NotificationData>>() {}.type
        val response: ApiResponse<NotificationData> = gson.fromJson(json, type)

        assertTrue(response.result == true)
        assertEquals(200, response.code)
        val data = response.data!!
        assertEquals(120, data.totalItems)
        assertEquals(7, data.notification)

        val items = data.items
        assertEquals(2, items.size)

        val first = items[0]
        assertEquals("12345", first.id)
        assertEquals("Thông báo lịch thi học kỳ", first.title)
        assertEquals("<p>Xem lịch thi tại <b>portal</b></p>", first.content)
        assertEquals("2026-12-14T08:30:00+07:00", first.sentAt)
        assertFalse(first.isRead)
        assertTrue(first.mustView)
        assertNull(first.reply)

        val second = items[1]
        assertEquals("12344", second.id)
        assertTrue(second.isRead)
        assertFalse(second.mustView)
        assertEquals("2026-12-10 09:00:00", second.sentAt)
    }

    @Test
    fun `missing ds_thong_bao yields empty list`() {
        val response: ApiResponse<NotificationData> = gson.fromJson(
            """{"result":true,"code":200,"data":{"total_items":0}}""",
            object : TypeToken<ApiResponse<NotificationData>>() {}.type
        )
        assertTrue(response.data!!.items.isEmpty())
    }

    @Test
    fun `notification request serializes nulls like portal web`() {
        val json = gson.toJson(NotificationRequest())
        val obj = gson.fromJson(json, com.google.gson.JsonObject::class.java)

        assertTrue(obj.get("filter").asJsonObject.has("id"))
        assertTrue(obj.get("filter").asJsonObject.get("id").isJsonNull)
        assertTrue(obj.get("filter").asJsonObject.get("is_noi_dung").asBoolean)
        assertTrue(obj.get("filter").asJsonObject.get("is_web").asBoolean)
        assertEquals(50, obj.get("additional").asJsonObject.get("paging").asJsonObject.get("limit").asInt)
        assertEquals(1, obj.get("additional").asJsonObject.get("paging").asJsonObject.get("page").asInt)
        val ordering = obj.get("additional").asJsonObject.get("ordering").asJsonArray[0].asJsonObject
        assertEquals("ngay_gui", ordering.get("name").asString)
        assertEquals(1, ordering.get("order_type").asInt)
    }

    @Test
    fun `mark read request keeps id and null reply`() {
        val json = gson.toJson(MarkReadRequest(filter = MarkReadRequest.MarkReadFilter(id = "abc")))
        val obj = gson.fromJson(json, com.google.gson.JsonObject::class.java)
        val filter = obj.get("filter").asJsonObject

        assertEquals("abc", filter.get("id").asString)
        assertTrue(filter.get("is_noi_dung").asBoolean)
        assertTrue(filter.get("is_danh_sach").asBoolean)
        assertTrue(filter.get("phan_hoi").isJsonNull)
        assertTrue(filter.get("is_xem_phan_hoi").asBoolean)
        assertEquals(100, obj.get("additional").asJsonObject.get("paging").asJsonObject.get("limit").asInt)
    }

    @Test
    fun `login response picks display name with fallbacks`() {
        val fullName: LoginResponse = gson.fromJson(
            """{"access_token":"a","refresh_token":"r","FullName":"Nguyễn Văn A","userName":"sv01"}""",
            LoginResponse::class.java
        )
        assertEquals("Nguyễn Văn A", fullName.displayName)

        val onlyUser: LoginResponse = gson.fromJson(
            """{"access_token":"a","userName":"sv01"}""",
            LoginResponse::class.java
        )
        assertEquals("sv01", onlyUser.displayName)

        val blankName: LoginResponse = gson.fromJson(
            """{"access_token":"a","FullName":"  ","userName":"sv01"}""",
            LoginResponse::class.java
        )
        assertEquals("sv01", blankName.displayName)

        val neither: LoginResponse = gson.fromJson("""{"access_token":"a"}""", LoginResponse::class.java)
        assertNull(neither.displayName)
    }

    @Test
    fun `retrofit converter can deserialize response with alternate full name`() {
        val defaultGson = Gson()
        val response: ApiResponse<NotificationData> = defaultGson.fromJson(
            """{"code":200,"data":{"ds_thong_bao":[{"id":"1","tieu_de":"T","is_da_doc":false}],"total_items":1}}""",
            object : TypeToken<ApiResponse<NotificationData>>() {}.type
        )
        assertEquals("T", response.data!!.items.first().title)
    }

    @Test
    fun `portal gson accepts login response with array roles and boolean error`() {
        // Portal thật có thể trả roles dạng mảng, idpc dạng số, error dạng boolean...
        // Gson mặc định ném JsonSyntaxException cho các field này.
        val json = """
            {
              "IDUser": 1001, "Session": 55, "id": 12,
              "FullName": "Trần Tùng Lâm", "userName": "k235480106039",
              "error": false, "principal": null, "result": true, "code": 200,
              "access_token": "token-a", "refresh_token": "token-r",
              "roles": ["sinhvien", "doanvien"], "idpc": 7, "email": null,
              "message": null
            }
        """.trimIndent()

        val login: LoginResponse = PortalJson.gson.fromJson(json, LoginResponse::class.java)
        assertEquals("token-a", login.accessToken)
        assertEquals("token-r", login.refreshToken)
        assertEquals("7", login.idpc)
        assertEquals("sinhvien,doanvien", login.roles)
        assertEquals("k235480106039", login.userName)
        assertEquals("Trần Tùng Lâm", login.displayName)
        assertNull(login.error)
        assertEquals(200, login.code)
    }

    @Test
    fun `portal gson accepts login response with roles string`() {
        val login: LoginResponse = PortalJson.gson.fromJson(
            """{"access_token":"a","roles":"sinhvien","code":"200","idpc":"0"}""",
            LoginResponse::class.java
        )
        assertEquals("a", login.accessToken)
        assertEquals("sinhvien", login.roles)
        assertEquals(200, login.code)
        assertEquals("0", login.idpc)
    }

    @Test
    fun `portal gson tolerates numeric flags and ids in notifications`() {
        val type = object : TypeToken<ApiResponse<NotificationData>>() {}.type
        val response: ApiResponse<NotificationData> = PortalJson.gson.fromJson(
            """
            {
              "result": true, "code": 200,
              "data": {
                "ds_thong_bao": [
                  {"id": 1001, "tieu_de": "T", "noi_dung": "<p>x</p>", "ngay_gui": "2026-12-14 08:30:00",
                   "is_da_doc": 1, "is_phai_xem": 0, "phan_hoi": null}
                ],
                "total_items": 1, "notification": 1
              }
            }
            """.trimIndent(),
            type
        )
        val item = response.data!!.items.single()
        assertEquals("1001", item.id)
        assertTrue(item.isRead)
        assertFalse(item.mustView)
        assertEquals("<p>x</p>", item.content)
    }

    @Test
    fun `portal gson accepts api result as number or string`() {
        val type = object : TypeToken<ApiResponse<JsonElement>>() {}.type
        val numeric: ApiResponse<JsonElement> = PortalJson.gson.fromJson(
            """{"result":1,"code":"200","data":"a@b.c"}""", type
        )
        assertEquals(true, numeric.result)
        assertEquals(200, numeric.code)

        val text: ApiResponse<JsonElement> = PortalJson.gson.fromJson(
            """{"result":"true","code":412}""", type
        )
        assertEquals(true, text.result)

        val zero: ApiResponse<JsonElement> = PortalJson.gson.fromJson(
            """{"result":0,"code":200}""", type
        )
        assertEquals(false, zero.result)
    }

    @Test
    fun `portal gson reads real login payload with name field and string code`() {
        // Nguyên văn phản hồi thật của auth/login (đã che token).
        val json = """
            {"access_token":"***","token_type":"bearer","expires_in":28799,
             "refresh_token":"***","userName":"K235480106039","id":"-5617193129381270041",
             "logtime":"261215214123","code":"200","result":"true","passtype":"0",
             "name":"Trần Tùng Lâm","principal":"K235480106039@tnut.edu.vn","roles":"SINHVIEN",
             "phanhe":"",".issued":"Tue, 15 Dec 2026 14:41:23 GMT","wcf":"0",
             ".expires":"Tue, 15 Dec 2026 22:41:23 GMT"}
        """.trimIndent()

        val login: LoginResponse = PortalJson.gson.fromJson(json, LoginResponse::class.java)
        assertEquals("***", login.accessToken)
        assertEquals("K235480106039", login.userName)
        assertEquals("Trần Tùng Lâm", login.fullName)
        assertEquals("Trần Tùng Lâm", login.displayName)
        assertEquals("SINHVIEN", login.roles)
        assertEquals(200, login.code)
    }

    @Test
    fun `portal gson parses w-checkotp raw otp string body`() {
        val element: JsonElement = PortalJson.gson.fromJson("\"otp\"", JsonElement::class.java)
        assertTrue(element.isJsonPrimitive)
        assertEquals("otp", element.asString)
    }

    @Test(expected = com.google.gson.JsonParseException::class)
    fun `portal gson rejects non-object login response`() {
        PortalJson.gson.fromJson("[1,2,3]", LoginResponse::class.java)
    }
}
