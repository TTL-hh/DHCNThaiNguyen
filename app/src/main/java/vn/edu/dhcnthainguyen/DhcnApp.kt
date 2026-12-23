/**
 * Application: khởi tạo session, repository/API, nhắc lịch, kênh thông báo và đăng ký job poll khi người dùng đã đăng nhập.
 */
package vn.edu.dhcnthainguyen

import android.app.Application
import vn.edu.dhcnthainguyen.calendar.CalendarReminderSync
import vn.edu.dhcnthainguyen.data.Network
import vn.edu.dhcnthainguyen.data.PortalRepository
import vn.edu.dhcnthainguyen.data.SessionManager
import vn.edu.dhcnthainguyen.notify.NotificationHelper
import vn.edu.dhcnthainguyen.work.WorkScheduler

class DhcnApp : Application() {

    lateinit var session: SessionManager
        private set

    lateinit var repository: PortalRepository
        private set

    lateinit var calendarReminders: CalendarReminderSync
        private set

    override fun onCreate() {
        super.onCreate()
        session = SessionManager(this)
        calendarReminders = CalendarReminderSync(this)
        val api = Network.createApi(
            session,
            BuildConfig.LOG_RAW_NOTIFICATIONS,
            BuildConfig.LOG_RAW_AUTH,
            BuildConfig.LOG_RAW_FEATURES
        )
        repository = PortalRepository(api, session, Network.gson)
        NotificationHelper.createChannel(this)

        // Đảm bảo job poll và cập nhật TKB tuần luôn được đăng ký nếu phiên còn hợp lệ.
        if (session.isLoggedIn) {
            WorkScheduler.scheduleAll(this)
        }
    }
}
