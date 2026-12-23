/**
 * Đồng bộ nhắc lịch vào lịch thiết bị: kiểm tra quyền, chọn hoặc tạo lịch TNUT, thêm sự kiện cả ngày kèm nhắc trước 1 ngày và chống trùng theo id thông báo.
 */
package vn.edu.dhcnthainguyen.calendar

import android.Manifest
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import android.provider.CalendarContract.Calendars
import android.provider.CalendarContract.Events
import android.provider.CalendarContract.Reminders
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.core.text.HtmlCompat
import vn.edu.dhcnthainguyen.BuildConfig
import vn.edu.dhcnthainguyen.data.CalendarReminder
import vn.edu.dhcnthainguyen.data.CalendarReminderPlanner
import vn.edu.dhcnthainguyen.data.ExamReminder
import vn.edu.dhcnthainguyen.data.ExamReminderPlanner
import vn.edu.dhcnthainguyen.data.ExamSchedule
import vn.edu.dhcnthainguyen.data.NotificationItem
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit
import java.util.TimeZone

data class CalendarSyncResult(
    val added: Int,
    val totalSynced: Int,
    val error: String? = null
)

/**
 * Ghi các mốc "từ ... đến ..." của thông báo vào lịch chính của thiết bị.
 *
 * - Chỉ chạy khi người dùng đã bật và đã cấp quyền lịch.
 * - Ưu tiên lịch đang đồng bộ (Google Calendar); nếu máy chưa có lịch nào thì tạo lịch
 *   cục bộ "TNUT".
 * - Mỗi thông báo chỉ thêm một lần, id đã thêm lưu trong SharedPreferences.
 * - Sự kiện để cả ngày, kéo dài từ ngày bắt đầu tới ngày kết thúc; nhắc trước ngày
 *   kết thúc 1 ngày.
 */
class CalendarReminderSync(private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var isEnabled: Boolean
        get() = prefs.getBoolean(KEY_ENABLED, false)
        set(value) {
            prefs.edit().putBoolean(KEY_ENABLED, value).apply()
        }

    val syncedCount: Int
        get() = syncedIds.size

    val lastSyncAt: Long
        get() = prefs.getLong(KEY_LAST_SYNC_AT, 0L)

    fun hasPermission(): Boolean = hasCalendarPermission(context)

    fun sync(
        items: List<NotificationItem>,
        today: LocalDate = LocalDate.now()
    ): CalendarSyncResult = synchronized(SYNC_LOCK) {
        val current = syncedIds
        if (!isEnabled) return CalendarSyncResult(0, current.size)
        if (!hasPermission()) {
            return CalendarSyncResult(0, current.size, "Chưa được cấp quyền lịch.")
        }

        val reminders = CalendarReminderPlanner.plan(items, today, current)
        if (reminders.isEmpty()) return CalendarSyncResult(0, current.size)

        val calendarId = findWritableCalendar() ?: createLocalCalendar()
        if (calendarId == null) {
            return CalendarSyncResult(0, current.size, "Không tìm thấy lịch trên thiết bị.")
        }

        var added = 0
        val updated = current.toMutableSet()
        for (reminder in reminders) {
            if (insertEvent(calendarId, reminder)) {
                updated.add(reminder.notificationId)
                added++
            }
        }

        if (added > 0) {
            prefs.edit()
                .putStringSet(KEY_SYNCED_IDS, updated)
                .putLong(KEY_LAST_SYNC_AT, System.currentTimeMillis())
                .apply()
        }
        if (BuildConfig.LOG_RAW_FEATURES) {
            Log.d(TAG, "calendar sync: added=$added total=${updated.size}")
        }
        CalendarSyncResult(added, updated.size)
    }

    /**
     * Ghi lịch thi vào lịch thiết bị: mỗi môn thi là sự kiện vào ngày thi kèm nhắc trước 1 ngày.
     * Dùng chung tập id đã đồng bộ (id lịch thi có tiền tố "exam:") để chống trùng.
     */
    fun syncExams(
        schedule: ExamSchedule,
        today: LocalDate = LocalDate.now()
    ): CalendarSyncResult = synchronized(SYNC_LOCK) {
        val current = syncedIds
        if (!isEnabled) return CalendarSyncResult(0, current.size)
        if (!hasPermission()) {
            return CalendarSyncResult(0, current.size, "Chưa được cấp quyền lịch.")
        }

        val exams = (schedule.items + schedule.makeUpItems)
            .distinctBy { ExamReminderPlanner.examReminderId(it) }
        val reminders = ExamReminderPlanner.plan(exams, today, current)
        if (reminders.isEmpty()) return CalendarSyncResult(0, current.size)

        val calendarId = findWritableCalendar() ?: createLocalCalendar()
        if (calendarId == null) {
            return CalendarSyncResult(0, current.size, "Không tìm thấy lịch trên thiết bị.")
        }

        var added = 0
        val updated = current.toMutableSet()
        for (reminder in reminders) {
            if (insertExamEvent(calendarId, reminder)) {
                updated.add(reminder.id)
                added++
            }
        }

        if (added > 0) {
            prefs.edit()
                .putStringSet(KEY_SYNCED_IDS, updated)
                .putLong(KEY_LAST_SYNC_AT, System.currentTimeMillis())
                .apply()
        }
        if (BuildConfig.LOG_RAW_FEATURES) {
            Log.d(TAG, "exam calendar sync: added=$added total=${updated.size}")
        }
        CalendarSyncResult(added, updated.size)
    }

    private fun insertExamEvent(calendarId: Long, reminder: ExamReminder): Boolean {
        val time = reminder.startTime?.let { raw ->
            runCatching { LocalTime.parse(raw) }.getOrNull()
        }
        val values = ContentValues().apply {
            put(Events.CALENDAR_ID, calendarId)
            put(Events.TITLE, "[TNUT] ${reminder.title}")
            put(Events.DESCRIPTION, reminder.description)
            put(Events.EVENT_LOCATION, "portal.tnut.edu.vn")
            put(Events.HAS_ALARM, 1)
            if (time != null) {
                val zone = ZoneId.systemDefault()
                val start = reminder.date.atTime(time).atZone(zone).toInstant().toEpochMilli()
                val end = reminder.date.atTime(time)
                    .plusMinutes(reminder.durationMinutes.toLong())
                    .atZone(zone)
                    .toInstant()
                    .toEpochMilli()
                put(Events.ALL_DAY, 0)
                put(Events.EVENT_TIMEZONE, TimeZone.getDefault().id)
                put(Events.DTSTART, start)
                put(Events.DTEND, end)
            } else {
                val startMillis = reminder.date
                    .atStartOfDay(ZoneOffset.UTC)
                    .toInstant()
                    .toEpochMilli()
                val endMillis = reminder.date
                    .plusDays(1)
                    .atStartOfDay(ZoneOffset.UTC)
                    .toInstant()
                    .toEpochMilli()
                put(Events.ALL_DAY, 1)
                put(Events.EVENT_TIMEZONE, "UTC")
                put(Events.DTSTART, startMillis)
                put(Events.DTEND, endMillis)
            }
        }

        val eventUri = try {
            context.contentResolver.insert(Events.CONTENT_URI, values)
        } catch (_: Exception) {
            null
        } ?: return false
        val eventId = eventUri.lastPathSegment?.toLongOrNull() ?: return false

        val reminderValues = ContentValues().apply {
            put(Reminders.EVENT_ID, eventId)
            put(Reminders.MINUTES, EXAM_REMINDER_MINUTES)
            put(Reminders.METHOD, Reminders.METHOD_ALERT)
        }
        try {
            context.contentResolver.insert(Reminders.CONTENT_URI, reminderValues)
        } catch (_: Exception) {
            // Sự kiện vẫn hữu ích dù không đặt được nhắc.
        }
        return true
    }

    private val syncedIds: Set<String>
        get() = prefs.getStringSet(KEY_SYNCED_IDS, emptySet()).orEmpty().toSet()

    /** Lịch đang hiển thị và cho phép ghi; ưu tiên lịch có tài khoản đồng bộ. */
    private fun findWritableCalendar(): Long? {
        val projection = arrayOf(
            Calendars._ID,
            Calendars.CALENDAR_ACCESS_LEVEL,
            Calendars.ACCOUNT_TYPE
        )
        val selection = "${Calendars.VISIBLE}=1 AND ${Calendars.SYNC_EVENTS}=1"
        var localFallback: Long? = null
        return try {
            context.contentResolver.query(
                Calendars.CONTENT_URI,
                projection,
                selection,
                null,
                "${Calendars.CALENDAR_ACCESS_LEVEL} DESC, ${Calendars._ID} ASC"
            )?.use { cursor ->
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(0)
                    val access = cursor.getInt(1)
                    val accountType = cursor.getString(2)
                    if (access < Calendars.CAL_ACCESS_CONTRIBUTOR) continue
                    if (accountType != CalendarContract.ACCOUNT_TYPE_LOCAL) return id
                    if (localFallback == null) localFallback = id
                }
                localFallback
            }
        } catch (_: Exception) {
            localFallback
        }
    }

    private fun createLocalCalendar(): Long? {
        val uri = Calendars.CONTENT_URI.buildUpon()
            .appendQueryParameter(CalendarContract.CALLER_IS_SYNCADAPTER, "true")
            .appendQueryParameter(Calendars.ACCOUNT_NAME, LOCAL_ACCOUNT)
            .appendQueryParameter(Calendars.ACCOUNT_TYPE, CalendarContract.ACCOUNT_TYPE_LOCAL)
            .build()
        val values = ContentValues().apply {
            put(Calendars.ACCOUNT_NAME, LOCAL_ACCOUNT)
            put(Calendars.ACCOUNT_TYPE, CalendarContract.ACCOUNT_TYPE_LOCAL)
            put(Calendars.NAME, LOCAL_ACCOUNT)
            put(Calendars.CALENDAR_DISPLAY_NAME, LOCAL_ACCOUNT)
            put(Calendars.CALENDAR_COLOR, LOCAL_COLOR)
            put(Calendars.CALENDAR_ACCESS_LEVEL, Calendars.CAL_ACCESS_OWNER)
            put(Calendars.OWNER_ACCOUNT, LOCAL_ACCOUNT)
            put(Calendars.VISIBLE, 1)
            put(Calendars.SYNC_EVENTS, 1)
            put(Calendars.CALENDAR_TIME_ZONE, TimeZone.getDefault().id)
        }
        return try {
            context.contentResolver.insert(uri, values)?.lastPathSegment?.toLongOrNull()
        } catch (_: Exception) {
            null
        }
    }

    private fun insertEvent(calendarId: Long, reminder: CalendarReminder): Boolean {
        val startMillis = reminder.start
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()
        val endMillis = reminder.end
            .plusDays(1)
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()

        val description = buildString {
            val text = HtmlCompat
                .fromHtml(reminder.description, HtmlCompat.FROM_HTML_MODE_LEGACY)
                .toString()
                .replace('\u00A0', ' ')
                .trim()
            if (text.isNotEmpty()) {
                append(text)
                append("\n\n")
            }
            append("Nguồn: https://portal.tnut.edu.vn/#/home")
        }

        val values = ContentValues().apply {
            put(Events.CALENDAR_ID, calendarId)
            put(Events.TITLE, "[TNUT] ${reminder.title}")
            put(Events.DESCRIPTION, description)
            put(Events.EVENT_LOCATION, "portal.tnut.edu.vn")
            put(Events.ALL_DAY, 1)
            put(Events.EVENT_TIMEZONE, "UTC")
            put(Events.DTSTART, startMillis)
            put(Events.DTEND, endMillis)
            put(Events.HAS_ALARM, 1)
        }

        val eventUri = try {
            context.contentResolver.insert(Events.CONTENT_URI, values)
        } catch (_: Exception) {
            null
        } ?: return false
        val eventId = eventUri.lastPathSegment?.toLongOrNull() ?: return false

        val reminderValues = ContentValues().apply {
            put(Reminders.EVENT_ID, eventId)
            put(Reminders.MINUTES, minutesBeforeDeadline(reminder))
            put(Reminders.METHOD, Reminders.METHOD_ALERT)
        }
        try {
            context.contentResolver.insert(Reminders.CONTENT_URI, reminderValues)
        } catch (_: Exception) {
            // Sự kiện vẫn hữu ích dù không đặt được nhắc.
        }
        return true
    }

    /**
     * CalendarContract tính nhắc từ lúc bắt đầu sự kiện. Với sự kiện kéo dài nhiều ngày,
     * quy đổi "trước ngày kết thúc 1 ngày" thành số phút tính từ ngày bắt đầu.
     */
    private fun minutesBeforeDeadline(reminder: CalendarReminder): Int {
        val remindAt = reminder.end.minusDays(1)
        if (!remindAt.isAfter(reminder.start)) return DEFAULT_REMINDER_MINUTES
        val minutes = ChronoUnit.MINUTES.between(
            reminder.start.atStartOfDay(),
            remindAt.atStartOfDay()
        )
        return minutes.coerceIn(0, Int.MAX_VALUE.toLong()).toInt()
    }

    companion object {
        private const val TAG = "TnutPortal"
        private const val PREFS_NAME = "calendar_reminders"
        private const val KEY_ENABLED = "enabled"
        private const val KEY_SYNCED_IDS = "synced_ids"
        private const val KEY_LAST_SYNC_AT = "last_sync_at"
        private const val LOCAL_ACCOUNT = "TNUT"
        private const val LOCAL_COLOR = 0xFF1447A6.toInt()
        private const val DEFAULT_REMINDER_MINUTES = 24 * 60
        private const val EXAM_REMINDER_MINUTES = 24 * 60
        private val SYNC_LOCK = Any()

        fun hasCalendarPermission(context: Context): Boolean {
            val read = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_CALENDAR
            ) == PackageManager.PERMISSION_GRANTED
            val write = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_CALENDAR
            ) == PackageManager.PERMISSION_GRANTED
            return read && write
        }
    }
}
