/**
 * Worker chạy nền định kỳ: phát hiện sang tuần mới (từ thứ 2) thì xoá TKB tuần trước
 * và tự tải TKB tuần này vào cache offline. Kèm WorkScheduler đăng ký/huỷ các job nền theo phiên đăng nhập.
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
import vn.edu.dhcnthainguyen.data.SessionExpiredException
import java.util.concurrent.TimeUnit

/**
 * Mỗi lần chạy (khi có mạng) gọi repository.refreshTimetableForNewWeek():
 * - nếu cache vẫn thuộc tuần hiện tại thì bỏ qua;
 * - nếu đã sang tuần mới (thứ 2) hoặc chưa có cache thì xoá dữ liệu tuần trước rồi tải TKB tuần này.
 */
class WeeklyTimetableWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as DhcnApp
        val session = app.session
        if (!session.isLoggedIn) return Result.success()

        return try {
            app.repository.refreshTimetableForNewWeek()
            // Cập nhật lịch thi mới nhất vào cache và nhắc lịch thi trước 1 ngày (nếu đang bật).
            app.repository.fetchExamSchedulesForReminders().forEach { schedule ->
                runCatching { app.calendarReminders.syncExams(schedule) }
            }
            Result.success()
        } catch (e: SessionExpiredException) {
            session.clearAuth()
            Result.success()
        } catch (e: OtpRequiredException) {
            session.clearAuth()
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (runAttemptCount < MAX_RETRY) Result.retry() else Result.success()
        }
    }

    companion object {
        const val UNIQUE_NAME = "tnut-weekly-timetable"
        private const val INTERVAL_HOURS = 12L
        private const val MAX_RETRY = 2

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<WeeklyTimetableWorker>(
                INTERVAL_HOURS,
                TimeUnit.HOURS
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

/** Đăng ký/huỷ đồng bộ toàn bộ job nền theo phiên đăng nhập (thông báo + TKB tuần). */
object WorkScheduler {
    fun scheduleAll(context: Context) {
        NotificationWorker.schedule(context)
        WeeklyTimetableWorker.schedule(context)
    }

    fun cancelAll(context: Context) {
        NotificationWorker.cancel(context)
        WeeklyTimetableWorker.cancel(context)
    }
}
