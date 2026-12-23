/**
 * Activity duy nhất: host Compose, xin quyền thông báo/lịch, xử lý deep-link từ notification, mở PDF/URL hóa đơn, cổng thanh toán và điều hướng khi hết phiên.
 */
package vn.edu.dhcnthainguyen

import android.Manifest
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import vn.edu.dhcnthainguyen.calendar.CalendarReminderSync
import vn.edu.dhcnthainguyen.notify.NotificationHelper
import vn.edu.dhcnthainguyen.ui.FeaturesViewModel
import vn.edu.dhcnthainguyen.ui.InvoiceEvent
import vn.edu.dhcnthainguyen.ui.LoginScreen
import vn.edu.dhcnthainguyen.ui.MainScaffold
import vn.edu.dhcnthainguyen.ui.MainViewModel
import vn.edu.dhcnthainguyen.ui.OtpScreen
import vn.edu.dhcnthainguyen.ui.theme.DhcnTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()
    private val featuresViewModel: FeaturesViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleNotificationIntent(intent)

        setContent {
            DhcnTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                val invoicesState by featuresViewModel.invoices.collectAsStateWithLifecycle()
                val externalPdf by featuresViewModel.externalPdf.collectAsStateWithLifecycle()
                val tuitionState by featuresViewModel.tuition.collectAsStateWithLifecycle()
                val sessionLost by featuresViewModel.sessionLost.collectAsStateWithLifecycle()
                val context = LocalContext.current
                var notificationsEnabled by remember {
                    mutableStateOf(NotificationHelper.areNotificationsEnabled(context))
                }
                var permissionDeniedOnce by rememberSaveable { mutableStateOf(false) }

                val permissionLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestPermission()
                ) { granted ->
                    notificationsEnabled = NotificationHelper.areNotificationsEnabled(context)
                    if (!granted) permissionDeniedOnce = true
                }

                val calendarPermissionLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestMultiplePermissions()
                ) { result ->
                    val granted = result[Manifest.permission.READ_CALENDAR] == true &&
                        result[Manifest.permission.WRITE_CALENDAR] == true
                    viewModel.onCalendarPermissionResult(granted)
                }

                val requestCalendarPermission: () -> Unit = {
                    calendarPermissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.READ_CALENDAR,
                            Manifest.permission.WRITE_CALENDAR
                        )
                    )
                }

                LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
                    notificationsEnabled = NotificationHelper.areNotificationsEnabled(context)
                    viewModel.refreshCalendarState()
                    viewModel.onAppResumed()
                }

                val requestEnableNotifications: () -> Unit = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !permissionDeniedOnce
                    ) {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        NotificationHelper.openNotificationSettings(context)
                    }
                }

                val logoutAll: () -> Unit = {
                    featuresViewModel.resetAll()
                    viewModel.logout()
                }

                val enableCalendarSync: () -> Unit = {
                    viewModel.enableCalendarSync()
                    if (!CalendarReminderSync.hasCalendarPermission(context)) {
                        requestCalendarPermission()
                    }
                }

                // Phiên hết hạn / cần OTP ở bất kỳ màn hình tính năng nào → về màn đăng nhập.
                LaunchedEffect(sessionLost) {
                    val message = sessionLost ?: return@LaunchedEffect
                    featuresViewModel.resetAll()
                    viewModel.onSessionInvalidated(message)
                }

                // Sự kiện mở tệp PDF hóa đơn hoặc mở liên kết hóa đơn từ màn Hóa đơn điện tử.
                LaunchedEffect(invoicesState.event) {
                    val event = invoicesState.event ?: return@LaunchedEffect
                    featuresViewModel.consumeInvoiceEvent()
                    when (event) {
                        is InvoiceEvent.OpenPdf -> {
                            try {
                                val uri = FileProvider.getUriForFile(
                                    context,
                                    "${context.packageName}.fileprovider",
                                    event.file
                                )
                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                    setDataAndType(uri, "application/pdf")
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    clipData = ClipData.newRawUri("hóa đơn", uri)
                                }
                                context.startActivity(intent)
                            } catch (_: Exception) {
                                featuresViewModel.reportInvoiceMessage(
                                    "Không mở được tệp PDF. Hãy cài ứng dụng đọc PDF rồi thử lại."
                                )
                            }
                        }

                        is InvoiceEvent.OpenUrl -> {
                            if (!openExternalUrl(context, event.url)) {
                                featuresViewModel.reportInvoiceMessage(
                                    "Không mở được liên kết hóa đơn điện tử."
                                )
                            }
                        }
                    }
                }

                // Sự kiện mở tệp PDF phiếu nộp tiền từ màn Các khoản đóng nộp.
                LaunchedEffect(externalPdf) {
                    val file = externalPdf ?: return@LaunchedEffect
                    featuresViewModel.consumeExternalPdf()
                    try {
                        val uri = FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            file
                        )
                        val intent = Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(uri, "application/pdf")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            clipData = ClipData.newRawUri("phiếu nộp tiền", uri)
                        }
                        context.startActivity(intent)
                    } catch (_: Exception) {
                        Toast.makeText(
                            context,
                            "Không mở được tệp PDF. Hãy cài ứng dụng đọc PDF rồi thử lại.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }

                // Mở cổng thanh toán học phí sau khi tạo giao dịch thành công.
                LaunchedEffect(tuitionState.paymentUrl) {
                    val url = tuitionState.paymentUrl ?: return@LaunchedEffect
                    featuresViewModel.consumePaymentUrl()
                    if (!openExternalUrl(context, url)) {
                        val message = "Không mở được trang thanh toán. Vui lòng thử lại."
                        featuresViewModel.reportPaymentError(message)
                        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                    }
                }

                val otp = state.otp
                when {
                    !state.loggedIn && otp != null -> OtpScreen(
                        otp = otp,
                        onVerify = viewModel::validateOtp,
                        onResend = viewModel::resendOtp,
                        onCancel = viewModel::cancelOtp
                    )

                    !state.loggedIn -> LoginScreen(
                        state = state,
                        onLogin = viewModel::login,
                        onDismissError = viewModel::dismissError
                    )

                    else -> MainScaffold(
                        mainState = state,
                        mainViewModel = viewModel,
                        featuresViewModel = featuresViewModel,
                        notificationsEnabled = notificationsEnabled,
                        onEnableNotifications = requestEnableNotifications,
                        onEnableCalendarSync = enableCalendarSync,
                        onRequestCalendarPermission = requestCalendarPermission,
                        onLogout = logoutAll
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        val id = intent?.getStringExtra(EXTRA_NOTIFICATION_ID) ?: return
        intent.removeExtra(EXTRA_NOTIFICATION_ID)
        viewModel.onOpenNotificationRequested(id)
    }

    private fun openExternalUrl(context: Context, raw: String?): Boolean {
        val value = raw?.trim().orEmpty()
        if (value.isEmpty()) return false
        val uri = runCatching { Uri.parse(value) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase()
        if (scheme != "http" && scheme != "https") return false
        return try {
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addCategory(Intent.CATEGORY_BROWSABLE)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    companion object {
        const val EXTRA_NOTIFICATION_ID = "vn.edu.dhcnthainguyen.extra.NOTIFICATION_ID"
    }
}
