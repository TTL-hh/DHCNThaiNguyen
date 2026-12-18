/**
 * Cấu hình Gson tùy biến với deserializer chịu được field đổi kiểu (số/chuỗi/null, cờ 0/1/boolean) cho LoginResponse, NotificationItem và ApiResponse.
 */
package vn.edu.dhcnthainguyen.data

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonDeserializationContext
import com.google.gson.JsonDeserializer
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonSyntaxException
import com.google.gson.TypeAdapter
import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonToken
import com.google.gson.stream.JsonWriter
import java.lang.reflect.Type

/**
 * Gson dùng chung cho Retrofit và cache.
 *
 * Portal (Netweb) không giữ cố định kiểu dữ liệu của một số field: ví dụ `roles` có thể là chuỗi
 * hoặc mảng, `idpc` có thể là số, `is_da_doc` có thể là boolean hoặc 0/1. Gson mặc định sẽ ném
 * JsonSyntaxException khi gặp kiểu khác dự kiến, nên LoginResponse và NotificationItem được đọc
 * thủ công, chấp nhận các biến thể đó thay vì làm hỏng cả phản hồi.
 */
object PortalJson {
    val gson: Gson = GsonBuilder()
        .serializeNulls()
        .registerTypeAdapter(Boolean::class.javaObjectType, FlexibleBooleanAdapter)
        .registerTypeAdapter(LoginResponse::class.java, LoginResponseDeserializer())
        .registerTypeAdapter(NotificationItem::class.java, NotificationItemDeserializer())
        .create()
}

/**
 * Boolean đọc được từ true/false, 0/1 và chuỗi "true"/"1"/"false"/"0"... (portal có nơi trả
 * `"result":"true"`, nơi khác trả `true` hoặc `1`). Khi ghi vẫn xuất ra boolean chuẩn.
 * Nhờ vậy field `result` trong ApiResponse không làm hỏng cả phản hồi.
 */
private object FlexibleBooleanAdapter : TypeAdapter<Boolean>() {
    override fun write(out: JsonWriter, value: Boolean?) {
        if (value == null) out.nullValue() else out.value(value)
    }

    override fun read(reader: JsonReader): Boolean? = when (reader.peek()) {
        JsonToken.NULL -> {
            reader.nextNull()
            null
        }
        JsonToken.BOOLEAN -> reader.nextBoolean()
        JsonToken.NUMBER -> reader.nextDouble() != 0.0
        JsonToken.STRING -> when (reader.nextString().trim().lowercase()) {
            "true", "1", "yes", "y", "co", "có" -> true
            "false", "0", "no", "n", "khong", "không", "" -> false
            else -> null
        }
        else -> {
            reader.skipValue()
            null
        }
    }
}

/** Chuỗi/số -> String; null, boolean, object, array -> null. */
internal fun JsonElement?.primitiveText(): String? {
    if (this == null || isJsonNull || !isJsonPrimitive) return null
    val p = asJsonPrimitive
    return when {
        p.isString -> p.asString
        p.isNumber -> p.asString
        else -> null
    }
}

/** Số hoặc chuỗi số -> Int; kiểu khác -> null. */
internal fun JsonElement?.lenientInt(): Int? {
    if (this == null || isJsonNull || !isJsonPrimitive) return null
    val p = asJsonPrimitive
    return when {
        p.isNumber -> runCatching { p.asNumber.toInt() }.getOrNull()
        p.isString -> p.asString.trim().toIntOrNull()
        else -> null
    }
}

private fun JsonObject.primitiveText(name: String): String? = get(name).primitiveText()

internal class LoginResponseDeserializer : JsonDeserializer<LoginResponse> {
    override fun deserialize(
        json: JsonElement,
        typeOfT: Type,
        context: JsonDeserializationContext
    ): LoginResponse {
        if (json.isJsonNull) return LoginResponse()
        if (!json.isJsonObject) throw JsonSyntaxException("Login response must be a JSON object")
        val obj = json.asJsonObject
        return LoginResponse(
            accessToken = obj.primitiveText("access_token"),
            refreshToken = obj.primitiveText("refresh_token"),
            idpc = obj.primitiveText("idpc"),
            roles = obj.rolesText(),
            userName = obj.primitiveText("userName") ?: obj.primitiveText("username"),
            fullName = obj.primitiveText("FullName")
                ?: obj.primitiveText("fullName")
                ?: obj.primitiveText("full_name")
                ?: obj.primitiveText("name")
                ?: obj.primitiveText("ho_ten"),
            email = obj.primitiveText("email"),
            code = obj.intOrNull("code"),
            message = obj.primitiveText("message"),
            error = obj.primitiveText("error"),
            errorDescription = obj.primitiveText("error_description")
        )
    }

    private fun JsonObject.rolesText(): String? {
        val el = get("roles") ?: return null
        if (el.isJsonNull) return null
        if (el.isJsonPrimitive) return el.primitiveText()
        if (!el.isJsonArray) return null
        return el.asJsonArray
            .mapNotNull { it.primitiveText() }
            .filter { it.isNotBlank() }
            .joinToString(",")
            .ifBlank { null }
    }

    private fun JsonObject.intOrNull(name: String): Int? = get(name).lenientInt()
}

internal class NotificationItemDeserializer : JsonDeserializer<NotificationItem> {
    override fun deserialize(
        json: JsonElement,
        typeOfT: Type,
        context: JsonDeserializationContext
    ): NotificationItem {
        if (json.isJsonNull) return NotificationItem()
        if (!json.isJsonObject) throw JsonSyntaxException("Notification must be a JSON object")
        val obj = json.asJsonObject
        return NotificationItem(
            id = obj.primitiveText("id"),
            title = obj.primitiveText("tieu_de"),
            content = obj.primitiveText("noi_dung"),
            sentAt = obj.primitiveText("ngay_gui"),
            isRead = obj.flag("is_da_doc"),
            mustView = obj.flag("is_phai_xem"),
            reply = obj.primitiveText("phan_hoi")
        )
    }

    private fun JsonObject.flag(name: String): Boolean {
        val el = get(name) ?: return false
        if (el.isJsonNull || !el.isJsonPrimitive) return false
        val p = el.asJsonPrimitive
        return when {
            p.isBoolean -> p.asBoolean
            p.isNumber -> runCatching { p.asNumber.toInt() != 0 }.getOrDefault(false)
            p.isString -> p.asString.trim().lowercase() in TRUE_VALUES
            else -> false
        }
    }

    private companion object {
        val TRUE_VALUES = setOf("true", "1", "yes", "y", "co", "có")
    }
}
