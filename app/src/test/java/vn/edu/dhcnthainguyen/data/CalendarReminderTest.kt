/**
 * Unit test cho việc đọc mốc ngày trong thông báo và lập nhắc lịch (khoảng ngày, hạn chót, lọc hết hạn, chống trùng).
 */
package vn.edu.dhcnthainguyen.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CalendarReminderTest {

    @Test
    fun `parse range from real notification content`() {
        val deadline = NotificationDeadlines.parse(
            "Thông báo thời hạn đóng học phí học kỳ 2 - năm học 2026-2027 " +
                "từ 10/12/2026 đến 14/12/2026"
        )

        assertEquals(LocalDate.of(2026, 12, 10), deadline?.start)
        assertEquals(LocalDate.of(2026, 12, 14), deadline?.end)
    }

    @Test
    fun `parse range inside html and with ngay prefix`() {
        val deadline = NotificationDeadlines.parse(
            "<p>Nộp hồ sơ <b>từ ngày 01/01/2027 đến ngày 15/01/2027</b></p>"
        )

        assertEquals(LocalDate.of(2027, 1, 1), deadline?.start)
        assertEquals(LocalDate.of(2027, 1, 15), deadline?.end)
    }

    @Test
    fun `parse single due date when keyword present`() {
        val deadline = NotificationDeadlines.parse(
            "Hạn chót nộp học phí là ngày 20/12/2026, sinh viên lưu ý."
        )

        assertEquals(LocalDate.of(2026, 12, 20), deadline?.start)
        assertEquals(LocalDate.of(2026, 12, 20), deadline?.end)
    }

    @Test
    fun `ignore content without deadline keyword or range`() {
        assertNull(
            NotificationDeadlines.parse(
                "Lịch nghỉ lễ bắt đầu 20/12/2026, sinh viên theo dõi portal."
            )
        )
        assertNull(NotificationDeadlines.parse("Thông báo chung không có ngày."))
    }

    @Test
    fun `ignore reversed range`() {
        assertNull(
            NotificationDeadlines.parse("Thời gian từ 14/12/2026 đến 10/12/2026.")
        )
    }

    @Test
    fun `planner keeps future notifications and clamps start to today`() {
        val today = LocalDate.of(2026, 12, 16)
        val items = listOf(
            notification("1", "Học phí", "từ 10/12/2026 đến 14/12/2026"),
            notification("2", "Đăng ký môn", "từ 10/12/2026 đến 20/12/2026"),
            notification("3", "Đã thêm", "từ 10/12/2026 đến 20/12/2026"),
            notification("4", "Không có hạn", "Thông báo chung.")
        )

        val planned = CalendarReminderPlanner.plan(items, today, setOf("3"))

        assertEquals(1, planned.size)
        val reminder = planned.single()
        assertEquals("2", reminder.notificationId)
        assertEquals(today, reminder.start)
        assertEquals(LocalDate.of(2026, 12, 20), reminder.end)
        assertEquals("Đăng ký môn", reminder.title)
    }

    @Test
    fun `planner uses fallback title and keeps single day deadline`() {
        val today = LocalDate.of(2026, 12, 16)
        val items = listOf(
            notification("9", null, "Hạn nộp chứng từ ngày 18/12/2026.")
        )

        val planned = CalendarReminderPlanner.plan(items, today, emptySet())

        assertEquals(1, planned.size)
        assertEquals("Thông báo TNUT", planned.single().title)
        assertEquals(LocalDate.of(2026, 12, 18), planned.single().start)
        assertEquals(LocalDate.of(2026, 12, 18), planned.single().end)
        assertTrue(planned.single().description.contains("18/12/2026"))
    }

    @Test
    fun `exam planner skips past and synced exams and builds reminder details`() {
        val today = LocalDate.of(2026, 1, 10)
        val future = ExamItem(
            maMon = "CT101",
            tenMon = "Lập trình",
            nhomThi = "1",
            ngayThi = "15/01/2026",
            gioBatDau = "8:00",
            soPhut = "120",
            maPhong = "P101",
            diaDiemThi = "Cơ sở 1",
            soBaoDanh = "SV001",
            hinhThucThi = "Tự luận"
        )
        val past = ExamItem(maMon = "CT102", tenMon = "Mạng", ngayThi = "09/01/2026")
        val synced = ExamItem(maMon = "CT103", tenMon = "Toán", ngayThi = "16/01/2026")
        val missingDate = ExamItem(maMon = "CT104", tenMon = "Lý", ngayThi = "")

        val planned = ExamReminderPlanner.plan(
            listOf(future, past, synced, missingDate),
            today,
            setOf(ExamReminderPlanner.examReminderId(synced))
        )

        val reminder = planned.single()
        assertEquals(ExamReminderPlanner.examReminderId(future), reminder.id)
        assertTrue(reminder.id.startsWith("exam:"))
        assertEquals("Lịch thi: Lập trình", reminder.title)
        assertEquals(LocalDate.of(2026, 1, 15), reminder.date)
        assertEquals("08:00", reminder.startTime)
        assertEquals(120, reminder.durationMinutes)
        assertTrue(reminder.description.contains("Phòng P101"))
        assertTrue(reminder.description.contains("Số báo danh: SV001"))
        assertTrue(reminder.description.contains("Hình thức: Tự luận"))
    }

    @Test
    fun `exam reminder time normalization handles valid and invalid values`() {
        assertEquals("07:30", ExamReminderPlanner.normalizeTime("7:30"))
        assertEquals("07:30", ExamReminderPlanner.normalizeTime("07:30:00"))
        assertNull(ExamReminderPlanner.normalizeTime(""))
        assertNull(ExamReminderPlanner.normalizeTime("24:00"))
        assertNull(ExamReminderPlanner.normalizeTime("7:5"))
    }

    @Test
    fun `timetable week policy starts week on monday and parses portal dates`() {
        val sunday = LocalDate.of(2026, 9, 13)
        val monday = LocalDate.of(2026, 9, 14)
        assertEquals(LocalDate.of(2026, 9, 7), TimetableWeekPolicy.weekStart(sunday))
        assertEquals("2026-09-07", TimetableWeekPolicy.weekKey(sunday))
        assertEquals("2026-09-14", TimetableWeekPolicy.weekKey(monday))
        assertTrue(TimetableWeekPolicy.isNewWeek("2026-09-07", monday))
        assertTrue(!TimetableWeekPolicy.isNewWeek("2026-09-14", monday))
        assertEquals(LocalDate.of(2026, 9, 8), TimetableWeekPolicy.parseDate("2026-09-08T07:00:00"))
        assertEquals(LocalDate.of(2026, 9, 8), TimetableWeekPolicy.parseDate("08/09/2026"))
        assertEquals(LocalDate.of(2026, 9, 8), TimetableWeekPolicy.parseDate("8/9/2026"))
        assertNull(TimetableWeekPolicy.parseDate("không phải ngày"))
    }

    private fun notification(id: String?, title: String?, content: String) = NotificationItem(
        id = id,
        title = title,
        content = content
    )
}
