/**
 * Logic thuần JVM: đọc khoảng ngày/hạn chót từ nội dung thông báo (NotificationDeadlines) và lập danh sách nhắc lịch còn hạn (CalendarReminderPlanner).
 */
package vn.edu.dhcnthainguyen.data

import java.time.LocalDate
import java.time.format.DateTimeParseException

/** Khoảng thời gian lấy được từ nội dung thông báo (ngày bắt đầu — ngày kết thúc). */
data class NotificationDeadline(
    val start: LocalDate,
    val end: LocalDate
)

/** Một sự kiện nhắc lịch sẽ được ghi vào lịch của thiết bị. */
data class CalendarReminder(
    val notificationId: String,
    val title: String,
    val description: String,
    val start: LocalDate,
    val end: LocalDate
)

/**
 * Portal không trả trường "hạn chót" riêng; các thông báo thường ghi mốc trong nội dung,
 * ví dụ: "Thông báo thời hạn đóng học phí ... từ 10/12/2026 đến 14/12/2026".
 * Bộ đọc này chỉ lấy ngày, không phụ thuộc Android để có thể kiểm thử trên JVM.
 */
object NotificationDeadlines {

    private val rangePattern = Regex(
        "(?iu)\\btừ\\s*(?:ngày\\s*)?(\\d{1,2})[/.](\\d{1,2})[/.](\\d{4})" +
            "\\s*(?:đến|tới|–|—|-)\\s*(?:ngày\\s*)?(\\d{1,2})[/.](\\d{1,2})[/.](\\d{4})"
    )

    private val dueKeyword = Regex(
        "(?iu)\\b(hạn|hết hạn|hạn chót|chậm nhất|deadline|trước ngày)\\b"
    )

    private val singleDate = Regex("(\\d{1,2})[/.](\\d{1,2})[/.](\\d{4})")

    fun parse(raw: String?): NotificationDeadline? {
        val text = raw
            ?.replace("&nbsp;", " ", ignoreCase = true)
            ?.replace('\u00A0', ' ')
            ?.trim()
            ?: return null
        if (text.isEmpty()) return null

        rangePattern.find(text)?.let { match ->
            val start = match.dateAt(1)
            val end = match.dateAt(4)
            if (start != null && end != null && !end.isBefore(start)) {
                return NotificationDeadline(start, end)
            }
        }

        // Không có khoảng ngày: chỉ lấy ngày khi câu có từ khoá hạn chót, tránh nhặt
        // nhầm ngày gửi hoặc các mốc khác trong nội dung.
        if (!dueKeyword.containsMatchIn(text)) return null
        val last = singleDate.findAll(text).lastOrNull() ?: return null
        val date = last.dateAt(1) ?: return null
        return NotificationDeadline(date, date)
    }

    private fun MatchResult.dateAt(group: Int): LocalDate? {
        val day = groupValues.getOrNull(group)?.toIntOrNull() ?: return null
        val month = groupValues.getOrNull(group + 1)?.toIntOrNull() ?: return null
        val year = groupValues.getOrNull(group + 2)?.toIntOrNull() ?: return null
        return try {
            LocalDate.of(year, month, day)
        } catch (_: DateTimeParseException) {
            null
        } catch (_: java.time.DateTimeException) {
            null
        }
    }
}

/**
 * Lập danh sách nhắc lịch từ thông báo:
 * - chỉ lấy thông báo có mốc ngày và ngày kết thúc chưa qua;
 * - bỏ qua id đã từng thêm (tránh trùng khi làm mới/poll định kỳ);
 * - nếu thông báo bắt đầu trước hôm nay nhưng còn hạn, sự kiện bắt đầu từ hôm nay.
 */
object CalendarReminderPlanner {

    fun plan(
        items: List<NotificationItem>,
        today: LocalDate,
        alreadySynced: Set<String>
    ): List<CalendarReminder> {
        val result = LinkedHashMap<String, CalendarReminder>()
        for (item in items) {
            val id = item.id?.takeIf { it.isNotBlank() } ?: continue
            if (id in alreadySynced || result.containsKey(id)) continue

            val deadline = NotificationDeadlines.parse(item.content) ?: continue
            if (deadline.end.isBefore(today)) continue

            val start = maxOf(deadline.start, today)
            val title = item.title?.trim().takeIf { !it.isNullOrEmpty() } ?: "Thông báo TNUT"
            result[id] = CalendarReminder(
                notificationId = id,
                title = title,
                description = item.content.orEmpty(),
                start = start,
                end = deadline.end
            )
        }
        return result.values.toList()
    }
}

/** Một lịch thi sẽ được ghi vào lịch thiết bị kèm nhắc trước 1 ngày. */
data class ExamReminder(
    val id: String,
    val title: String,
    val description: String,
    val date: LocalDate,
    /** Giờ thi dạng HH:mm nếu portal có giờ; null = sự kiện cả ngày. */
    val startTime: String? = null,
    val durationMinutes: Int = 90
)

/**
 * Lập danh sách nhắc lịch thi:
 * - chỉ lấy môn thi có ngày thi đọc được và ngày thi chưa qua (tính cả lịch hoàn thi);
 * - bỏ qua môn đã từng thêm (id ổn định theo mã môn, ngày, giờ, phòng, nhóm thi);
 * - mỗi môn là một sự kiện vào đúng ngày thi, nhắc trước 1 ngày.
 */
object ExamReminderPlanner {
    private const val ID_PREFIX = "exam:"
    private const val DEFAULT_DURATION_MINUTES = 90

    fun plan(
        exams: List<ExamItem>,
        today: LocalDate,
        alreadySynced: Set<String>
    ): List<ExamReminder> {
        val result = LinkedHashMap<String, ExamReminder>()
        for (exam in exams) {
            val date = parsePortalDate(exam.ngayThi) ?: continue
            if (date.isBefore(today)) continue
            val id = examReminderId(exam)
            if (id in alreadySynced || result.containsKey(id)) continue

            val title = "Lịch thi: ${exam.subjectName}"
            val description = buildString {
                append("Môn thi: ").append(exam.subjectName)
                exam.maMon?.takeIf { it.isNotBlank() }?.let { append("\nMã môn: ").append(it) }
                val room = listOfNotNull(
                    exam.maPhong?.takeIf { it.isNotBlank() }?.let { "Phòng $it" },
                    exam.diaDiemThi?.takeIf { it.isNotBlank() }
                ).distinct().joinToString(" - ")
                if (room.isNotBlank()) append("\nĐịa điểm: ").append(room)
                exam.gioBatDau?.takeIf { it.isNotBlank() }?.let { append("\nGiờ thi: ").append(it) }
                exam.soBaoDanh?.takeIf { it.isNotBlank() }?.let { append("\nSố báo danh: ").append(it) }
                exam.hinhThucThi?.takeIf { it.isNotBlank() }?.let { append("\nHình thức: ").append(it) }
                exam.ghiChuDuThi?.takeIf { it.isNotBlank() }?.let { append("\nGhi chú: ").append(it) }
                append("\nNguồn: https://portal.tnut.edu.vn/#/home")
            }
            val duration = exam.soPhut?.trim()?.toIntOrNull()
                ?.takeIf { it > 0 }
                ?: DEFAULT_DURATION_MINUTES
            result[id] = ExamReminder(
                id = id,
                title = title,
                description = description,
                date = date,
                startTime = normalizeTime(exam.gioBatDau),
                durationMinutes = duration
            )
        }
        return result.values.toList()
    }

    /** Id ổn định để chống trùng giữa các lần đồng bộ. */
    fun examReminderId(exam: ExamItem): String = ID_PREFIX + listOf(
        exam.maMon.orEmpty().trim(),
        exam.ngayThi.orEmpty().trim(),
        exam.gioBatDau.orEmpty().trim(),
        exam.maPhong.orEmpty().trim(),
        exam.nhomThi.orEmpty().trim()
    ).joinToString("|")

    /** "7:30" / "07:30:00" -> "07:30"; không hợp lệ -> null. */
    internal fun normalizeTime(raw: String?): String? {
        val value = raw?.trim().orEmpty()
        if (value.isEmpty()) return null
        val match = Regex("^(\\d{1,2}):(\\d{2})").find(value) ?: return null
        val hour = match.groupValues[1].toIntOrNull() ?: return null
        val minute = match.groupValues[2].toIntOrNull() ?: return null
        if (hour !in 0..23 || minute !in 0..59) return null
        return "%02d:%02d".format(hour, minute)
    }
}
