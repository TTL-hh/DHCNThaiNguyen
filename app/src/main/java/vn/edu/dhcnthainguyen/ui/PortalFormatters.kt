/**
 * Hàm format dùng chung: ngày giờ portal, HTML sang văn bản thuần, preview một dòng và thời điểm đồng bộ cuối.
 */
package vn.edu.dhcnthainguyen.ui

import androidx.core.text.HtmlCompat
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

private val OutputDateTime = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy", Locale.forLanguageTag("vi-VN"))
private val OutputDate = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.forLanguageTag("vi-VN"))
private val Whitespace = Regex("\\s+")

private val LocalDateTimePatterns = listOf(
    DateTimeFormatter.ISO_LOCAL_DATE_TIME,
    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"),
    DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"),
    DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
)

private val LocalDatePatterns = listOf(
    DateTimeFormatter.ISO_LOCAL_DATE,
    DateTimeFormatter.ofPattern("dd/MM/yyyy")
)

/**
 * Portal trả ngay_gui dạng chuỗi (thường là ISO 8601).
 * Hiển thị đẹp nếu parse được, nếu không thì giữ nguyên chuỗi gốc để không mất dữ liệu.
 */
fun formatPortalDate(raw: String?): String {
    val value = raw?.trim().orEmpty()
    if (value.isEmpty()) return ""

    val dateTime = parseDateTime(value)
    if (dateTime != null) return dateTime.format(OutputDateTime)

    val date = parseDate(value)
    if (date != null) return date.format(OutputDate)

    return value
}

private fun parseDateTime(value: String): LocalDateTime? {
    try {
        return OffsetDateTime.parse(value, DateTimeFormatter.ISO_OFFSET_DATE_TIME)
            .atZoneSameInstant(ZoneId.systemDefault())
            .toLocalDateTime()
    } catch (_: DateTimeParseException) {
        // thử các định dạng không có timezone bên dưới
    }
    for (formatter in LocalDateTimePatterns) {
        try {
            return LocalDateTime.parse(value, formatter)
        } catch (_: DateTimeParseException) {
            // thử định dạng tiếp theo
        }
    }
    return null
}

private fun parseDate(value: String): LocalDate? {
    for (formatter in LocalDatePatterns) {
        try {
            return LocalDate.parse(value, formatter)
        } catch (_: DateTimeParseException) {
            // thử định dạng tiếp theo
        }
    }
    return null
}

/** Chuyển HTML của portal thành text thuần (giữ xuống dòng). */
fun plainText(html: String?): String? {
    if (html.isNullOrBlank()) return null
    return HtmlCompat.fromHtml(html, HtmlCompat.FROM_HTML_MODE_LEGACY)
        .toString()
        .replace('\u00A0', ' ')
        .trim()
        .takeIf { it.isNotEmpty() }
}

/** Text rút gọn 1 dòng cho phần xem trước trong danh sách. */
fun previewText(html: String?): String? =
    plainText(html)?.replace(Whitespace, " ")?.trim()?.takeIf { it.isNotEmpty() }

fun formatLastSync(timestamp: Long): String {
    if (timestamp <= 0L) return "Chưa đồng bộ"
    val dateTime = LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(timestamp), ZoneId.systemDefault())
    return "Cập nhật lúc ${dateTime.format(OutputDateTime)}"
}
