/**
 * CoroutineWorker chạy nền định kỳ 15 phút: kiểm tra thông báo mới, bắn notification, đồng bộ nhắc lịch và xử lý khi phiên hết hạn.
 */
package vn.edu.dhcnthainguyen.work

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.CancellationException
import vn.edu.dhcnthainguyen.DhcnApp
import vn.edu.dhcnthainguyen.data.OtpRequiredException
import vn.edu.dhcnthainguyen.data.PortalException
import vn.edu.dhcnthainguyen.data.SessionExpiredException
import vn.edu.dhcnthainguyen.notify.NotificationHelper
import java.util.concurrent.TimeUnit

/**
 * Chạy nền định kỳ 15 phút (chu kỳ tối thiểu của WorkManager):
 * lấy thông báo mới nhất, so với seen_ids, id mới thì bắn notification và lưu lại.
 */
class NotificationWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as DhcnApp
        val session = app.session
        if (!session.isLoggedIn) return Result.success()

        return try {
            val data = app.repository.getNotifications(page = 1, limit = POLL_LIMIT)
            val items = data.items
            val ids = items.mapNotNull { item -> item.id?.takeIf { it.isNotBlank() } }
            app.repository.cacheNotifications(items, maxOf(data.totalItems, items.size))

            // Thêm nhắc lịch cho các mốc "từ ... đến ..." nếu người dùng đã bật.
            try {
                app.calendarReminders.sync(items)
            } catch (_: Exception) {
                // Lỗi lịch không được làm hỏng vòng kiểm tra thông báo.
            }
            // Thêm nhắc lịch thi (trước 1 ngày) từ cache lịch thi gần nhất nếu người dùng đã bật.
            try {
                app.repository.readCachedExams()?.data?.let { exams ->
                    app.calendarReminders.syncExams(exams)
                }
            } catch (_: Exception) {
                // Lỗi lịch không được làm hỏng vòng kiểm tra thông báo.
            }
            // Sang tuần mới (thứ 2) thì xoá TKB tuần trước và tự cập nhật TKB tuần này.
            try {
                app.repository.refreshTimetableForNewWeek()
            } catch (_: Exception) {
                // Lỗi TKB không được làm hỏng vòng kiểm tra thông báo.
            }

            if (!session.isSeeded) {
                // Lần đầu tiên: chỉ ghi nhận các id hiện có, không báo thông báo cũ.
                session.recordSeen(ids)
                return Result.success()
            }

            val seen = session.seenIds
            val fresh = items
                .filter { item ->
                    val id = item.id
                    !id.isNullOrBlank() && id !in seen
                }
                .distinctBy { it.id }

            if (fresh.isNotEmpty()) {
                NotificationHelper.showNewNotifications(applicationContext, fresh)
            }
            session.recordSeen(ids)
            Result.success()
        } catch (e: SessionExpiredException) {
            // Refresh token hết hạn: xoá phiên để UI yêu cầu đăng nhập lại.
            session.clearAuth()
            Result.success()
        } catch (e: OtpRequiredException) {
            // Không thể nhập OTP trong nền: dừng poll tới khi người dùng đăng nhập lại.
            session.clearAuth()
            Result.success()
        } catch (e: PortalException) {
            if (runAttemptCount < MAX_RETRY) Result.retry() else Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (runAttemptCount < MAX_RETRY) Result.retry() else Result.success()
        }
    }

    companion object {
        const val UNIQUE_NAME = "tnut-notification-poll"
        private const val POLL_INTERVAL_MINUTES = 15L
        private const val POLL_LIMIT = 50
        private const val MAX_RETRY = 3

        /** Đăng ký job định kỳ; nếu đã có job thì giữ nguyên (KEEP). */
        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<NotificationWorker>(
                POLL_INTERVAL_MINUTES,
                TimeUnit.MINUTES
            )
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_NAME)
        }
    }
}
