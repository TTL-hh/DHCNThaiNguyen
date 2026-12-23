/**
 * Khung chính: Trang chủ là màn hình gốc; các chức năng mở dạng toàn màn hình từ phím tắt trên
 * Trang chủ và quay lại bằng nút back trên thanh tiêu đề hoặc thao tác back hệ thống.
 */
package vn.edu.dhcnthainguyen.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle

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
    // null = đang ở Trang chủ; khác null = màn hình chức năng đang mở.
    var screen by rememberSaveable { mutableStateOf<HomeTarget?>(null) }

    // Thao tác back hệ thống trên màn chức năng quay về Trang chủ.
    BackHandler(enabled = screen != null) {
        screen = null
    }

    val displayName = mainState.displayName ?: mainState.userName

    val timetableState by featuresViewModel.timetable.collectAsStateWithLifecycle()
    val examsState by featuresViewModel.exams.collectAsStateWithLifecycle()
    val tuitionState by featuresViewModel.tuition.collectAsStateWithLifecycle()
    val invoicesState by featuresViewModel.invoices.collectAsStateWithLifecycle()
    val gradesState by featuresViewModel.grades.collectAsStateWithLifecycle()
    val registrationState by featuresViewModel.registration.collectAsStateWithLifecycle()
    val certificatesState by featuresViewModel.certificates.collectAsStateWithLifecycle()
    val ktxState by featuresViewModel.ktx.collectAsStateWithLifecycle()
    val attendanceState by featuresViewModel.attendance.collectAsStateWithLifecycle()
    val trainingState by featuresViewModel.training.collectAsStateWithLifecycle()
    val graduationState by featuresViewModel.graduation.collectAsStateWithLifecycle()
    val curriculumState by featuresViewModel.curriculum.collectAsStateWithLifecycle()
    val prerequisitesState by featuresViewModel.prerequisites.collectAsStateWithLifecycle()
    val wishState by featuresViewModel.wish.collectAsStateWithLifecycle()
    val paymentReceiptsState by featuresViewModel.paymentReceipts.collectAsStateWithLifecycle()
    val feedbackState by featuresViewModel.feedback.collectAsStateWithLifecycle()
    val healthInsuranceState by featuresViewModel.healthInsurance.collectAsStateWithLifecycle()
    val profileState by featuresViewModel.profile.collectAsStateWithLifecycle()
    val surveyState by featuresViewModel.survey.collectAsStateWithLifecycle()

    when (screen) {
        null -> HomeScreen(
            state = mainState,
            refreshing = mainState.refreshing,
            onRefresh = mainViewModel::refresh,
            onNavigate = { screen = it },
            onOpenNotification = mainViewModel::openNotification,
            onCloseNotification = mainViewModel::closeNotification,
            onLogout = onLogout
        )

        HomeTarget.NOTIFICATIONS -> NotificationsScreen(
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
            onDismissCalendarNotice = mainViewModel::dismissCalendarNotice,
            onBack = { screen = null }
        )

        HomeTarget.TIMETABLE -> TimetableScreen(
            state = timetableState,
            displayName = displayName,
            onLoad = featuresViewModel::loadTimetableIfNeeded,
            onRefresh = featuresViewModel::refreshTimetable,
            onSelectSemester = featuresViewModel::selectTimetableSemester,
            onSelectWeek = featuresViewModel::selectTimetableWeek,
            onSelectMode = featuresViewModel::selectTimetableMode,
            onReloadSemester = featuresViewModel::reloadTimetableSemester,
            onBack = { screen = null }
        )

        HomeTarget.EXAMS -> ExamsScreen(
            state = examsState,
            displayName = displayName,
            onLoad = featuresViewModel::loadExamsIfNeeded,
            onRefresh = featuresViewModel::refreshExams,
            onSelectSemester = featuresViewModel::selectExamSemester,
            onSelectMidterm = featuresViewModel::setExamMidterm,
            onBack = { screen = null }
        )

        HomeTarget.TUITION -> TuitionScreen(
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
            onReportPaymentError = featuresViewModel::reportPaymentError,
            onBack = { screen = null }
        )

        HomeTarget.INVOICES -> InvoicesScreen(
            state = invoicesState,
            displayName = displayName,
            onLoad = featuresViewModel::loadInvoicesIfNeeded,
            onRefresh = featuresViewModel::refreshInvoices,
            onSelectSemester = featuresViewModel::selectInvoiceSemester,
            onSearch = featuresViewModel::searchInvoices,
            onLoadMore = featuresViewModel::loadMoreInvoices,
            onDownload = featuresViewModel::downloadInvoice,
            onDismissMessage = featuresViewModel::dismissInvoiceMessage,
            onBack = { screen = null }
        )

        HomeTarget.GRADES -> GradesScreen(
            state = gradesState,
            displayName = displayName,
            onLoad = featuresViewModel::loadGradesIfNeeded,
            onRefresh = featuresViewModel::refreshGrades,
            onBack = { screen = null }
        )

        HomeTarget.REGISTRATION -> RegistrationScreen(
            state = registrationState,
            displayName = displayName,
            onLoad = featuresViewModel::loadRegistrationIfNeeded,
            onRefresh = featuresViewModel::reloadRegistration,
            onRegister = featuresViewModel::register,
            onCancelGroup = featuresViewModel::cancelGroup,
            onCancel = featuresViewModel::cancel,
            onConfirmPending = featuresViewModel::confirmPendingRegistration,
            onDismissPending = featuresViewModel::dismissPendingRegistration,
            onDismissMessage = featuresViewModel::dismissRegistrationMessage,
            onBack = { screen = null }
        )

        HomeTarget.CERTIFICATES -> CertificateScreen(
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
            onDismissMessage = featuresViewModel::dismissCertificateMessage,
            onBack = { screen = null }
        )

        HomeTarget.KTX -> KtxScreen(
            state = ktxState,
            displayName = displayName,
            onLoad = featuresViewModel::loadKtxIfNeeded,
            onRefresh = featuresViewModel::refreshKtx,
            onSelectTab = featuresViewModel::selectKtxTab,
            onSelectRoom = featuresViewModel::selectKtxRoom,
            onSubmitRegistration = featuresViewModel::submitKtxRegistration,
            onRefreshRegisteredList = featuresViewModel::refreshKtxRegisteredList,
            onBack = { screen = null }
        )

        HomeTarget.ATTENDANCE -> AttendanceScreen(
            state = attendanceState,
            displayName = displayName,
            onLoad = featuresViewModel::loadAttendanceIfNeeded,
            onRefresh = featuresViewModel::refreshAttendance,
            onSelectSemester = featuresViewModel::selectAttendanceSemester,
            onBack = { screen = null }
        )

        HomeTarget.TRAINING -> TrainingScreen(
            state = trainingState,
            displayName = displayName,
            onLoad = featuresViewModel::loadTrainingIfNeeded,
            onRefresh = featuresViewModel::refreshTraining,
            onSelectSemester = featuresViewModel::selectTrainingSemester,
            onScoreChange = featuresViewModel::updateTrainingScore,
            onNoteChange = featuresViewModel::updateTrainingNote,
            onSave = featuresViewModel::saveTraining,
            onDismissMessage = featuresViewModel::dismissTrainingMessage,
            onBack = { screen = null }
        )

        HomeTarget.GRADUATION -> GraduationScreen(
            state = graduationState,
            displayName = displayName,
            onLoad = featuresViewModel::loadGraduationIfNeeded,
            onRefresh = featuresViewModel::refreshGraduation,
            onSelectTab = featuresViewModel::selectGraduationTab,
            onBack = { screen = null }
        )

        HomeTarget.CURRICULUM -> CurriculumScreen(
            state = curriculumState,
            displayName = displayName,
            onLoad = featuresViewModel::loadCurriculumIfNeeded,
            onRefresh = featuresViewModel::reloadCurriculum,
            onSelect = featuresViewModel::selectCurriculum,
            onBack = { screen = null }
        )

        HomeTarget.PREREQUISITES -> PrerequisiteScreen(
            state = prerequisitesState,
            displayName = displayName,
            onLoad = featuresViewModel::loadPrerequisitesIfNeeded,
            onRefresh = featuresViewModel::reloadPrerequisites,
            onSelectType = featuresViewModel::selectPrerequisiteType,
            onBack = { screen = null }
        )

        HomeTarget.WISH_REGISTRATION -> WishRegistrationScreen(
            state = wishState,
            displayName = displayName,
            onLoad = featuresViewModel::loadWishIfNeeded,
            onRefresh = featuresViewModel::reloadWish,
            onSelectSubject = featuresViewModel::selectWishSubject,
            onSelectGroup = featuresViewModel::selectWishGroup,
            onLyDoChange = featuresViewModel::updateWishLyDo,
            onThuChange = featuresViewModel::setWishThu,
            onTietBdChange = featuresViewModel::setWishTietBd,
            onSubmit = featuresViewModel::submitWish,
            onDelete = featuresViewModel::deleteWish,
            onDismissMessage = featuresViewModel::dismissWishMessage,
            onBack = { screen = null }
        )

        HomeTarget.PAYMENT_RECEIPTS -> PaymentReceiptsScreen(
            state = paymentReceiptsState,
            displayName = displayName,
            onLoad = featuresViewModel::loadPaymentReceiptsIfNeeded,
            onRefresh = featuresViewModel::reloadPaymentReceipts,
            onDownload = featuresViewModel::downloadPaymentReceiptPdf,
            onDismissMessage = featuresViewModel::dismissPaymentReceiptsMessage,
            onBack = { screen = null }
        )

        HomeTarget.FEEDBACK -> FeedbackScreen(
            state = feedbackState,
            displayName = displayName,
            onLoad = featuresViewModel::loadFeedbackIfNeeded,
            onRefresh = featuresViewModel::reloadFeedback,
            onSelectCategory = featuresViewModel::selectFeedbackCategory,
            onSubjectChange = featuresViewModel::updateFeedbackSubject,
            onContentChange = featuresViewModel::updateFeedbackContent,
            onSubmit = featuresViewModel::submitFeedback,
            onDismissMessage = featuresViewModel::dismissFeedbackMessage,
            onBack = { screen = null }
        )

        HomeTarget.HEALTH_INSURANCE -> HealthInsuranceScreen(
            state = healthInsuranceState,
            displayName = displayName,
            onLoad = featuresViewModel::loadHealthInsuranceIfNeeded,
            onRefresh = featuresViewModel::reloadHealthInsurance,
            onUpdateForm = featuresViewModel::updateHealthInsuranceForm,
            onAddMember = featuresViewModel::addInsuranceMember,
            onRemoveMember = featuresViewModel::removeInsuranceMember,
            onSave = featuresViewModel::saveHealthInsurance,
            onDismissMessage = featuresViewModel::dismissHealthInsuranceMessage,
            onBack = { screen = null }
        )

        HomeTarget.PROFILE -> StudentProfileScreen(
            state = profileState,
            displayName = displayName,
            onLoad = featuresViewModel::loadProfileIfNeeded,
            onRefresh = featuresViewModel::reloadProfile,
            onFieldChange = featuresViewModel::updateProfileField,
            onSave = featuresViewModel::saveProfile,
            onDismissMessage = featuresViewModel::dismissProfileMessage,
            onBack = { screen = null }
        )

        HomeTarget.SURVEYS -> SurveyScreen(
            state = surveyState,
            displayName = displayName,
            onLoad = featuresViewModel::loadSurveyIfNeeded,
            onRefresh = featuresViewModel::reloadSurvey,
            onOpenSurvey = featuresViewModel::openSurvey,
            onCloseDetail = featuresViewModel::closeSurveyDetail,
            onAnswerChange = featuresViewModel::updateSurveyAnswer,
            onOtherChange = featuresViewModel::updateSurveyOtherAnswer,
            onSubmit = featuresViewModel::submitSurvey,
            onDismissMessage = featuresViewModel::dismissSurveyMessage,
            onBack = { screen = null }
        )
    }
}
