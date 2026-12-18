/**
 * Khung chính gồm 5 tab (Thông báo, TKB, Lịch thi, Học phí, Thêm) và điều hướng phụ trong tab Thêm.
 */
package vn.edu.dhcnthainguyen.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import vn.edu.dhcnthainguyen.data.Semester

enum class MainTab(val label: String, val icon: ImageVector) {
    HOME("Trang chủ", Icons.Default.Home),
    NOTIFICATIONS("Thông báo", Icons.Default.Notifications),
    TIMETABLE("TKB", Icons.Default.DateRange),
    EXAMS("Lịch thi", Icons.AutoMirrored.Filled.List),
    TUITION("Học phí", Icons.Default.ShoppingCart),
    MORE("Thêm", Icons.Default.Menu)
}

private enum class MoreRoute { INVOICES, GRADES, REGISTRATION, CERTIFICATES }

@Composable
fun MainScaffold(
    mainState: MainUiState,
    mainViewModel: MainViewModel,
    featuresViewModel: FeaturesViewModel,
    notificationsEnabled: Boolean,
    onEnableNotifications: () -> Unit,
    onEnableCalendarSync: () -> Unit,
    onRequestCalendarPermission: () -> Unit,
    onLogout: () -> Unit
) {
    var tab by rememberSaveable { mutableStateOf(MainTab.HOME) }
    var moreRoute by rememberSaveable { mutableStateOf<MoreRoute?>(null) }

    val displayName = mainState.displayName ?: mainState.userName

    val timetableState by featuresViewModel.timetable.collectAsStateWithLifecycle()
    val examsState by featuresViewModel.exams.collectAsStateWithLifecycle()
    val tuitionState by featuresViewModel.tuition.collectAsStateWithLifecycle()
    val invoicesState by featuresViewModel.invoices.collectAsStateWithLifecycle()
    val gradesState by featuresViewModel.grades.collectAsStateWithLifecycle()
    val registrationState by featuresViewModel.registration.collectAsStateWithLifecycle()
    val certificatesState by featuresViewModel.certificates.collectAsStateWithLifecycle()

    BackHandler(enabled = tab == MainTab.MORE && moreRoute != null) {
        moreRoute = null
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        // Mỗi màn hình con đã có Scaffold/TopAppBar riêng nên tự xử lý inset thanh trạng thái;
        // tránh cộng hai lần khoảng cách phía trên.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            NavigationBar {
                MainTab.entries.forEach { item ->
                    val selected = tab == item && (item != MainTab.MORE || moreRoute == null)
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            if (tab == item) {
                                if (item == MainTab.MORE) moreRoute = null
                            } else {
                                tab = item
                                moreRoute = null
                            }
                        },
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = {
                            Text(
                                text = item.label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedTextColor = MaterialTheme.colorScheme.onSurface,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (tab) {
                MainTab.HOME -> HomeScreen(
                    state = mainState,
                    refreshing = mainState.refreshing,
                    onRefresh = mainViewModel::refresh,
                    onOpenNotification = mainViewModel::openNotification,
                    onCloseNotification = mainViewModel::closeNotification,
                    onNavigate = { target ->
                        moreRoute = null
                        when (target) {
                            HomeTarget.NOTIFICATIONS -> tab = MainTab.NOTIFICATIONS
                            HomeTarget.TIMETABLE -> tab = MainTab.TIMETABLE
                            HomeTarget.EXAMS -> tab = MainTab.EXAMS
                            HomeTarget.TUITION -> tab = MainTab.TUITION
                            HomeTarget.INVOICES -> {
                                tab = MainTab.MORE
                                moreRoute = MoreRoute.INVOICES
                            }

                            HomeTarget.GRADES -> {
                                tab = MainTab.MORE
                                moreRoute = MoreRoute.GRADES
                            }

                            HomeTarget.REGISTRATION -> {
                                tab = MainTab.MORE
                                moreRoute = MoreRoute.REGISTRATION
                            }

                            HomeTarget.CERTIFICATES -> {
                                tab = MainTab.MORE
                                moreRoute = MoreRoute.CERTIFICATES
                            }
                        }
                    }
                )

                MainTab.NOTIFICATIONS -> NotificationsScreen(
                    state = mainState,
                    notificationsEnabled = notificationsEnabled,
                    onRefresh = mainViewModel::refresh,
                    onLoadMore = mainViewModel::loadMore,
                    onOpenNotification = mainViewModel::openNotification,
                    onCloseNotification = mainViewModel::closeNotification,
                    onSetFilter = mainViewModel::setFilter,
                    onDismissError = mainViewModel::dismissError,
                    onLogout = onLogout,
                    onEnableNotifications = onEnableNotifications,
                    onEnableCalendarSync = onEnableCalendarSync,
                    onDisableCalendarSync = mainViewModel::disableCalendarSync,
                    onRequestCalendarPermission = onRequestCalendarPermission,
                    onSyncCalendar = mainViewModel::syncCalendarNow,
                    onDismissCalendarNotice = mainViewModel::dismissCalendarNotice
                )

                MainTab.TIMETABLE -> TimetableScreen(
                    state = timetableState,
                    displayName = displayName,
                    onLoad = featuresViewModel::loadTimetableIfNeeded,
                    onRefresh = featuresViewModel::refreshTimetable,
                    onSelectSemester = featuresViewModel::selectTimetableSemester,
                    onSelectWeek = featuresViewModel::selectTimetableWeek
                )

                MainTab.EXAMS -> ExamsScreen(
                    state = examsState,
                    displayName = displayName,
                    onLoad = featuresViewModel::loadExamsIfNeeded,
                    onRefresh = featuresViewModel::refreshExams,
                    onSelectSemester = featuresViewModel::selectExamSemester,
                    onSelectMidterm = featuresViewModel::setExamMidterm
                )

                MainTab.TUITION -> TuitionScreen(
                    state = tuitionState,
                    displayName = displayName,
                    onLoad = featuresViewModel::loadTuitionIfNeeded,
                    onRefresh = featuresViewModel::refreshTuition,
                    onSelectSemester = featuresViewModel::selectTuitionSemester,
                    onOpenPaymentDialog = featuresViewModel::openPaymentDialog,
                    onClosePaymentDialog = featuresViewModel::closePaymentDialog,
                    onPayBill = featuresViewModel::payBill,
                    onDismissPaymentError = featuresViewModel::dismissPaymentError,
                    onDismissBillsError = featuresViewModel::dismissBillsError,
                    onRetryBills = featuresViewModel::retryTuitionBills,
                    onReportPaymentError = featuresViewModel::reportPaymentError
                )

                MainTab.MORE -> when (moreRoute) {
                    null -> MoreScreen(
                        state = mainState,
                        onOpenInvoices = { moreRoute = MoreRoute.INVOICES },
                        onOpenGrades = { moreRoute = MoreRoute.GRADES },
                        onOpenRegistration = { moreRoute = MoreRoute.REGISTRATION },
                        onOpenCertificates = { moreRoute = MoreRoute.CERTIFICATES },
                        onLogout = onLogout
                    )

                    MoreRoute.INVOICES -> InvoicesScreen(
                        state = invoicesState,
                        displayName = displayName,
                        onLoad = featuresViewModel::loadInvoicesIfNeeded,
                        onRefresh = featuresViewModel::refreshInvoices,
                        onSelectSemester = featuresViewModel::selectInvoiceSemester,
                        onSearch = featuresViewModel::searchInvoices,
                        onLoadMore = featuresViewModel::loadMoreInvoices,
                        onDownload = featuresViewModel::downloadInvoice,
                        onDismissMessage = featuresViewModel::dismissInvoiceMessage
                    )

                    MoreRoute.GRADES -> GradesScreen(
                        state = gradesState,
                        displayName = displayName,
                        onLoad = featuresViewModel::loadGradesIfNeeded,
                        onRefresh = featuresViewModel::refreshGrades
                    )

                    MoreRoute.REGISTRATION -> RegistrationScreen(
                        state = registrationState,
                        displayName = displayName,
                        onLoad = featuresViewModel::loadRegistrationIfNeeded,
                        onRefresh = featuresViewModel::reloadRegistration,
                        onRegister = featuresViewModel::register,
                        onCancelGroup = featuresViewModel::cancelGroup,
                        onCancel = featuresViewModel::cancel,
                        onConfirmPending = featuresViewModel::confirmPendingRegistration,
                        onDismissPending = featuresViewModel::dismissPendingRegistration,
                        onDismissMessage = featuresViewModel::dismissRegistrationMessage
                    )

                    MoreRoute.CERTIFICATES -> CertificateScreen(
                        state = certificatesState,
                        displayName = displayName,
                        onLoad = featuresViewModel::loadCertificatesIfNeeded,
                        onRefresh = featuresViewModel::reloadCertificates,
                        onSelectType = featuresViewModel::selectCertificateType,
                        onReasonChange = featuresViewModel::updateCertificateReason,
                        onExtraAnswerChange = featuresViewModel::updateCertificateExtraAnswer,
                        onBangDiemCountChange = featuresViewModel::updateCertificateBangDiemCount,
                        onSelectTuHocKy = featuresViewModel::selectCertificateTuHocKy,
                        onSelectDenHocKy = featuresViewModel::selectCertificateDenHocKy,
                        onSoTienDeNghiChange = featuresViewModel::updateCertificateSoTienDeNghi,
                        onNganHangChange = featuresViewModel::updateCertificateNganHang,
                        onChiNhanhChange = featuresViewModel::updateCertificateChiNhanh,
                        onSoTaiKhoanChange = featuresViewModel::updateCertificateSoTaiKhoan,
                        onTenChuTaiKhoanChange = featuresViewModel::updateCertificateTenChuTaiKhoan,
                        onPaymentMethodChange = featuresViewModel::setCertificatePaymentMethod,
                        onPickFile = featuresViewModel::setCertificateFile,
                        onClearFile = featuresViewModel::clearCertificateFile,
                        onReportFormError = featuresViewModel::reportCertificateFormError,
                        onSubmit = featuresViewModel::submitCertificate,
                        onRequestDelete = featuresViewModel::requestDeleteCertificate,
                        onCancelDelete = featuresViewModel::cancelDeleteCertificate,
                        onConfirmDelete = featuresViewModel::confirmDeleteCertificate,
                        onDismissMessage = featuresViewModel::dismissCertificateMessage
                    )
                }
            }
        }
    }
}
