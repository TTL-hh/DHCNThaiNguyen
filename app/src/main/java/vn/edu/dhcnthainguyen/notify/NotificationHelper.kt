/**
 * Tạo kênh thông báo, kiểm tra/mở cài đặt quyền thông báo và dựng notification thông báo mới (lẻ + tổng hợp) kèm deep-link tới đúng thông báo.
 */
package vn.edu.dhcnthainguyen.notify

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.text.HtmlCompat
import vn.edu.dhcnthainguyen.MainActivity
import vn.edu.dhcnthainguyen.R
import vn.edu.dhcnthainguyen.data.NotificationItem

object NotificationHelper {

    const val CHANNEL_ID = "tnut_notifications"
    private const val GROUP_KEY = "vn.edu.dhcnthainguyen.TNUT_NOTIFICATIONS"
    private const val SUMMARY_NOTIFICATION_ID = 990_001
    private const val SUMMARY_REQUEST_CODE = 990_001
    private const val MAX_INDIVIDUAL = 5

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notification_channel_description)
            }
            context.getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }
    }

    /** Kiểm tra cả quyền runtime (Android 13+) lẫn cài đặt thông báo của hệ thống. */
    fun areNotificationsEnabled(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun openNotificationSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else {
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:${context.packageName}")
            )
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    /**
     * Bắn thông báo hệ thống cho các thông báo mới.
     * - 1 thông báo: hiển thị 1 notification.
     * - Nhiều thông báo: tối đa 5 notification lẻ + 1 notification tổng hợp.
     */
    fun showNewNotifications(context: Context, items: List<NotificationItem>) {
        if (items.isEmpty() || !areNotificationsEnabled(context)) return

        val manager = NotificationManagerCompat.from(context)
        val color = ContextCompat.getColor(context, R.color.ic_launcher_background)
        val grouped = items.size > 1

        items.take(MAX_INDIVIDUAL).forEach { item ->
            val key = item.id ?: return@forEach
            val notification = buildIndividual(context, item, color, grouped)
            runCatching { manager.notify(key.hashCode(), notification) }
        }

        if (grouped) {
            val summary = buildSummary(context, items, color)
            runCatching { manager.notify(SUMMARY_NOTIFICATION_ID, summary) }
        }
    }

    private fun buildIndividual(
        context: Context,
        item: NotificationItem,
        color: Int,
        grouped: Boolean
    ): Notification {
        val id = item.id.orEmpty()
        val title = item.title?.trim()?.takeIf { it.isNotEmpty() }
            ?: context.getString(R.string.notification_default_title)
        val content = plainText(item.content)?.takeIf { it.isNotBlank() }
            ?: context.getString(R.string.notification_default_text)

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_notification)
            .setColor(color)
            .setContentTitle(title)
            .setContentText(content)
            .setStyle(NotificationCompat.BigTextStyle().bigText(content))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent(context, id, id.hashCode()))

        if (grouped) {
            builder.setGroup(GROUP_KEY)
        }
        return builder.build()
    }

    private fun buildSummary(
        context: Context,
        items: List<NotificationItem>,
        color: Int
    ): Notification {
        val inboxStyle = NotificationCompat.InboxStyle()
        for (item in items.take(MAX_INDIVIDUAL)) {
            inboxStyle.addLine(
                item.title?.trim()?.takeIf { it.isNotEmpty() }
                    ?: context.getString(R.string.notification_default_title)
            )
        }
        if (items.size > MAX_INDIVIDUAL) {
            inboxStyle.setSummaryText("+${items.size - MAX_INDIVIDUAL}")
        }

        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_notification)
            .setColor(color)
            .setContentTitle(context.getString(R.string.notification_summary_title))
            .setContentText(
                context.resources.getQuantityString(
                    R.plurals.new_notifications_count,
                    items.size,
                    items.size
                )
            )
            .setStyle(inboxStyle)
            .setGroup(GROUP_KEY)
            .setGroupSummary(true)
            .setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_CHILDREN)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent(context, null, SUMMARY_REQUEST_CODE))
            .build()
    }

    private fun openAppIntent(context: Context, notificationId: String?, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            notificationId?.let { putExtra(MainActivity.EXTRA_NOTIFICATION_ID, it) }
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /** Chuyển HTML của portal thành text thuần để hiển thị thông báo. */
    fun plainText(html: String?): String? {
        if (html.isNullOrBlank()) return null
        val text = HtmlCompat.fromHtml(html, HtmlCompat.FROM_HTML_MODE_LEGACY).toString()
        return text.replace('\u00A0', ' ').trim().takeIf { it.isNotEmpty() }
    }
}
